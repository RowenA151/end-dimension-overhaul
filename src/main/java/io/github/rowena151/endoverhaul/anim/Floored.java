package io.github.rowena151.endoverhaul.anim;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.combat.WindUp;
import io.github.rowena151.endoverhaul.config.ThrownConfig;
import io.github.rowena151.endoverhaul.fray.Frays;
import io.netty.buffer.ByteBuf;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * The server's side of a blow that throws a walker. It works out how ({@link Throws}) and tells the clients, which can't: by the time
 * they see it move the ground has taken half its speed. One thrown down by a hard blow stays where it lands until it is up again
 * ({@code recover}): it neither walks nor strikes.
 */
@EventBusSubscriber(modid = EndOverhaul.MODID)
public final class Floored {
    private Floored() {}

    private static final ResourceLocation DOWN = EndOverhaul.id("floored");
    private static final Map<Mob, Fall> FALLS = new WeakHashMap<>();

    private static final class Fall {
        boolean struck;
        int thrownAt = -1, upAt = -1;
        long wentDown = Long.MIN_VALUE / 2;
    }

    private static boolean heavy(LivingEntity e) {
        return GaitController.HEAVY.contains(model(e));
    }

    static boolean ours(LivingEntity e) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getNamespace().equals(EndOverhaul.MODID);
    }

    /** Whose clips it plays: a variant ({@code gale_scutter}) those of the creature its name ends in. */
    static String model(LivingEntity e) {
        String id = BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath();
        if (GaitController.EDGES.contains(id) || GaitController.FLYERS.contains(id)) return id;
        for (String of : GaitController.EDGES) if (id.endsWith("_" + of)) return of;
        for (String of : GaitController.FLYERS) if (id.endsWith("_" + of)) return of;
        return id;
    }

    private static boolean walker(LivingEntity e) {
        return ours(e) && GaitController.EDGES.contains(model(e));
    }

    private static void struck(Mob m) {
        if (m.level().isClientSide || !m.isAlive()) return;
        if (walker(m)) FALLS.computeIfAbsent(m, k -> new Fall()).struck = true;
        else if (Tossed.flyer(m)) Tossed.struck(m);
    }

    static void tell(Mob m, Throws how, int ticks) {
        SafeGeoEntity.sendToWatchers(m, new Thrown(m.getId(), (byte) how.ordinal(), ticks));
    }

    /** How the blow that has just reached it throws it. */
    static Throws thrown(LivingEntity e, Vec3 motion, long sinceDown) {
        double yaw = Math.toRadians(e.yBodyRot);
        return Throws.of(motion.horizontalDistance(), -Math.sin(yaw) * motion.x + Math.cos(yaw) * motion.z, sinceDown,
                ThrownConfig.downFromSpeed(), ThrownConfig.restTicks());
    }

    /** On its back, or getting up. Server side. */
    public static boolean is(LivingEntity e) {
        Fall f = fall(e);
        return f != null && f.upAt >= 0;
    }

    /** A flyer or swimmer going where a blow sent it: its own mind is out of it until then, so each of them asks this in {@code isImmobile}. */
    public static boolean carried(Mob m) {
        return !m.level().isClientSide && Tossed.carried(m);
    }

    /** Thrown hard and not up again yet, tumbling through the air or on its back: no moment to begin an attack. Server side. */
    public static boolean helpless(LivingEntity e) {
        Fall f = fall(e);
        return f != null && (f.upAt >= 0 || f.thrownAt >= 0) || e instanceof Mob m && !m.level().isClientSide && Tossed.helpless(m);
    }

    private static Fall fall(LivingEntity e) {
        return !(e instanceof Mob m) || m.level().isClientSide ? null : FALLS.get(m);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void knocked(LivingKnockBackEvent event) {
        if (event.getEntity() instanceof Mob m) struck(m);
    }

    /** An explosion sends it off without a knock. */
    @SubscribeEvent
    static void blownUp(LivingDamageEvent.Post event) {
        if (event.getSource().is(DamageTypeTags.IS_EXPLOSION) && event.getEntity() instanceof Mob m) struck(m);
    }

    // ---- what the clients are told ----

    record Thrown(int id, byte how, int down) implements CustomPacketPayload {
        static final Type<Thrown> TYPE = new Type<>(EndOverhaul.id("thrown"));
        static final StreamCodec<ByteBuf, Thrown> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Thrown::id, ByteBufCodecs.BYTE, Thrown::how, ByteBufCodecs.VAR_INT, Thrown::down, Thrown::new);

        @Override
        public Type<Thrown> type() {
            return TYPE;
        }
    }

    /** {@code down}: the ticks it takes to get up, by the server's config. */
    record Told(Throws how, int down, int at) {}

    private static final Map<Entity, Told> TOLD = new WeakHashMap<>();
    /** Ticks the client may hear of a throw before it sees it go. */
    private static final int HEARD_FOR = 12;

    public static void register(IEventBus modBus) {
        modBus.addListener(RegisterPayloadHandlersEvent.class, event -> event.registrar("1").optional().playToClient(Thrown.TYPE, Thrown.STREAM_CODEC, (t, ctx) -> {
            Entity e = ctx.player().level().getEntity(t.id());
            if (e != null && t.how() >= 0 && t.how() < Throws.values().length) TOLD.put(e, new Told(Throws.values()[t.how()], Math.max(1, t.down()), e.tickCount));
        }));
    }

    /** Client side: the throw it has just been given, once; null if none. */
    static Told told(LivingEntity e) {
        Told t = TOLD.isEmpty() ? null : TOLD.remove(e);
        return t == null || e.tickCount - t.at > HEARD_FOR || t.how == Throws.NONE ? null : t;
    }

    // ---- lying there ----

    @SubscribeEvent
    static void tick(EntityTickEvent.Pre event) {
        if (!(event.getEntity() instanceof Mob m) || m.level().isClientSide) return; // the side first: the client's thread must not touch the maps
        Tossed.before(m);
        Fall f = FALLS.get(m);
        if (f == null) return;
        long now = m.level().getGameTime();
        if (f.struck) {
            f.struck = false;
            Throws how = thrown(m, m.getDeltaMovement(), f.thrownAt >= 0 || f.upAt >= 0 || WindUp.of(m) ? -1 : now - f.wentDown);
            boolean heavy = heavy(m); // what little a plain blow moves it, it takes standing
            if (how == Throws.HARD && m.isVehicle()) how = Throws.LIGHT; // not with somebody on its back
            if (how == Throws.HARD || how != Throws.NONE && !heavy && f.thrownAt < 0) tell(m, how, ThrownConfig.downTicks());
            if (how == Throws.HARD && !heavy && !m.isPassenger()) {
                f.thrownAt = m.tickCount;
                f.wentDown = now;
            }
        } else if (f.thrownAt >= 0) {
            if (m.isInFluidType() || m.isPassenger() || m.onClimbable() || m.isNoGravity() || m.tickCount - f.thrownAt > GaitController.REELS_FOR) f.thrownAt = -1;
            else if (m.onGround() && m.tickCount - f.thrownAt > 1) {
                f.thrownAt = -1;
                f.upAt = m.tickCount + ThrownConfig.downTicks();
                m.getNavigation().stop();
                hold(m, true);
            }
        } else if (f.upAt >= 0) {
            if (m.tickCount >= f.upAt || !m.onGround()) {
                f.upAt = -1;
                hold(m, false);
            }
        } else if (now - f.wentDown > ThrownConfig.restTicks()) FALLS.remove(m);
    }

    @SubscribeEvent
    static void ticked(EntityTickEvent.Post event) {
        if (event.getEntity() instanceof Mob m && !m.level().isClientSide) Tossed.after(m);
    }

    private static void hold(Mob m, boolean down) {
        AttributeInstance speed = m.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) return;
        speed.removeModifier(DOWN);
        if (down) speed.addTransientModifier(new AttributeModifier(DOWN, -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    @SubscribeEvent
    static void strikes(LivingIncomingDamageEvent event) {
        if (event.getSource().is(DamageTypes.MOB_ATTACK) && event.getSource().getDirectEntity() instanceof Mob m && (is(m) || Tossed.helpless(m)) && !Frays.crashing()) event.setCanceled(true);
    }
}
