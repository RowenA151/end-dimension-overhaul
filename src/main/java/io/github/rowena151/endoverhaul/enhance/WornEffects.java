package io.github.rowena151.endoverhaul.enhance;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EnhanceConfig;
import io.github.rowena151.endoverhaul.gear.Rebound;
import io.github.rowena151.endoverhaul.pinstone.Pinstone;
import io.github.rowena151.endoverhaul.registry.ModEnhance;
import io.github.rowena151.endoverhaul.registry.ModGear;
import io.github.rowena151.endoverhaul.registry.ModOvercharge;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.VanillaGameEvent;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** What enhancements do on armor: each piece holds one, and the same one on several pieces adds up. Also gear kept through death. */
public final class WornEffects {
    private WornEffects() {}

    private static final ResourceLocation STEADY = EndOverhaul.id("enhancement.chained");

    /** Where each player last stood on solid ground, for the way back from the void. Not saved: a fresh login is lifted. */
    private record Ground(ResourceKey<Level> dim, BlockPos pos) {}

    private static final Map<UUID, Ground> GROUND = new ConcurrentHashMap<>();
    /** Game time each player's armor may bring them back again. */
    private static final Map<UUID, Long> READY = new ConcurrentHashMap<>();
    /** Game time a shot may glance off each wearer again. Server thread only. */
    private static final Map<LivingEntity, Long> GLANCED = new WeakHashMap<>();
    /** Jumps each player has had since they last stood on something. */
    private static final Map<UUID, Integer> JUMPED = new ConcurrentHashMap<>();

    static void register() {
        NeoForge.EVENT_BUS.addListener(WornEffects::ticks);
        NeoForge.EVENT_BUS.addListener(WornEffects::changes);
        NeoForge.EVENT_BUS.addListener(WornEffects::lifts);
        NeoForge.EVENT_BUS.addListener(WornEffects::teleports);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, WornEffects::glances); // a shield or a swing that sends it back comes first
        NeoForge.EVENT_BUS.addListener(WornEffects::seen);
        NeoForge.EVENT_BUS.addListener(WornEffects::heard);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, WornEffects::dies);
        NeoForge.EVENT_BUS.addListener(WornEffects::returns);
        // a landing between two ticks, when somebody hops on at once
        NeoForge.EVENT_BUS.addListener((LivingFallEvent e) -> JUMPED.remove(e.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> forget(e.getEntity().getUUID()));
    }

    /** Clears what is remembered of a player. Public for tests. */
    public static void forget(UUID player) {
        GROUND.remove(player);
        READY.remove(player);
        JUMPED.remove(player);
    }

    private static void ticks(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        rescue(p);
        if (p.onGround() || p.isInWater() || p.isInLava() || p.onClimbable() || p.isPassenger() || p.getAbilities().flying) JUMPED.remove(p.getUUID());
        int drift = Enhancements.worn(p, Enhancement.DRIFT);
        double fell = p.getKnownMovement().y;
        // floating, by its own client's doing: a fall this slow hurts nobody
        if (drift > 0 && fell < 0 && fell >= -EnhanceConfig.FLOAT.at(drift) - 0.02) p.resetFallDistance();
    }

    // ---- Anchored: back from the void

    /** One tick of it for {@code p}: note solid ground, or bring them back if falling into the void. Returns true when it did. Public for tests. */
    public static boolean rescue(ServerPlayer p) {
        if (p.isSpectator()) return false;
        ServerLevel level = p.serverLevel();
        if (p.onGround() && !p.isInLiquid() && p.getY() >= level.getMinBuildHeight()) {
            BlockPos below = p.getOnPos();
            if (level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) GROUND.put(p.getUUID(), new Ground(level.dimension(), below.above()));
            return false;
        }
        // No motion test: a passenger's server-side motion reads zero, and nothing this deep gets out on its own.
        if (p.getY() >= level.getMinBuildHeight() - EnhanceConfig.RESCUE_BELOW.i() || p.getAbilities().flying || p.isFallFlying()) return false;
        int worn = Enhancements.worn(p, Enhancement.ANCHORED);
        if (worn <= 0) return false;
        long now = level.getGameTime();
        Long ready = READY.get(p.getUUID());
        if (ready != null && now < ready) return false;
        blink(level, p, 0.7F);
        if (p.isPassenger()) p.stopRiding();
        Ground g = GROUND.get(p.getUUID());
        int range = EnhanceConfig.RESCUE_RANGE.i();
        boolean back = g != null && g.dim() == level.dimension()
                && Math.hypot(g.pos().getX() + 0.5 - p.getX(), g.pos().getZ() + 0.5 - p.getZ()) <= range
                && level.getBlockState(g.pos().below()).isFaceSturdy(level, g.pos().below(), Direction.UP)
                && level.noCollision(p, p.getDimensions(Pose.STANDING).makeBoundingBox(Vec3.atBottomCenterOf(g.pos())));
        p.setDeltaMovement(0, 0, 0);
        if (back) {
            p.teleportTo(g.pos().getX() + 0.5, g.pos().getY(), g.pos().getZ() + 0.5);
            READY.put(p.getUUID(), now + EnhanceConfig.RESCUE_REST.ticks(worn));
        } else {
            // Up to a fixed height over the floor, not a step up: Slow Falling then gives time to pearl or build out,
            // and the armor rests only that long, so a second fall is caught too (each time still wears it).
            p.teleportTo(p.getX(), Math.min(level.getMaxBuildHeight() - 2, level.getMinBuildHeight() + EnhanceConfig.RESCUE_LIFT.i()), p.getZ());
            int slow = EnhanceConfig.RESCUE_SLOW_FALL.i();
            if (slow > 0) p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, slow, 0, false, true, true));
            READY.put(p.getUUID(), now + Math.max(20, slow));
        }
        p.resetFallDistance();
        p.hurtMarked = true;
        int wear = EnhanceConfig.RESCUE_WEAR.i();
        EquipmentSlot slot = Enhancements.wornOn(p, Enhancement.ANCHORED);
        if (wear > 0 && slot != null && !p.getAbilities().instabuild) p.getItemBySlot(slot).hurtAndBreak(wear, p, slot);
        blink(level, p, 1.2F);
        p.displayClientMessage(Component.translatable("message.endoverhaul.anchored_back"), true);
        return true;
    }

    private static void blink(ServerLevel level, ServerPlayer p, float pitch) {
        level.playSound(null, p.getX(), p.getY(), p.getZ(), ModSounds.VOID_SLIP.get(), SoundSource.PLAYERS, 1.0F, pitch);
        level.sendParticles(ModWeather.VOID_SPARK.get(), p.getX(), p.getY() + 1.0, p.getZ(), 40, 0.4, 0.8, 0.4, 0.1);
    }

    // ---- Upfall: a jump in the air

    /** {@code p}'s client asks for a jump in the air; it has made it already. Returns whether it was theirs to make. */
    public static boolean airJump(ServerPlayer p) {
        int had = JUMPED.getOrDefault(p.getUUID(), 0);
        if (had >= EnhanceConfig.JUMPS.ticks(Enhancements.worn(p, Enhancement.UPFALL)) || p.onGround() || p.isPassenger() || p.isSpectator() || p.getAbilities().flying) return false;
        JUMPED.put(p.getUUID(), had + 1);
        p.resetFallDistance();
        ServerLevel level = p.serverLevel();
        level.sendParticles(ModWeather.VOID_SPARK.get(), p.getX(), p.getY(), p.getZ(), 12, 0.25, 0.05, 0.25, 0.06);
        level.sendParticles(ModWeather.WIND_DUST.get(), p.getX(), p.getY(), p.getZ(), 8, 0.3, 0.05, 0.3, 0.03);
        level.playSound(null, p.getX(), p.getY(), p.getZ(), ModSounds.ENHANCE_AIR_JUMP.get(), SoundSource.PLAYERS, 0.7F, 0.95F + had * 0.12F);
        p.causeFoodExhaustion(0.1F);
        return true;
    }

    // ---- Chained: steady on your feet

    private static void changes(LivingEquipmentChangeEvent e) {
        if (!e.getSlot().isArmor() || e.getEntity().level().isClientSide) return;
        var resists = e.getEntity().getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (resists == null) return;
        int worn = Enhancements.worn(e.getEntity(), Enhancement.CHAINED);
        if (worn <= 0) resists.removeModifier(STEADY);
        else resists.addOrUpdateTransientModifier(new AttributeModifier(STEADY, EnhanceConfig.STEADY.at(worn), AttributeModifier.Operation.ADD_VALUE));
    }

    /** Whether nothing can lift or drag {@code who}. */
    public static boolean rooted(LivingEntity who) {
        return Enhancements.worn(who, Enhancement.CHAINED) >= Enhancement.MOST;
    }

    private static void lifts(MobEffectEvent.Applicable e) {
        if (e.getEffectInstance() != null && (e.getEffectInstance().is(MobEffects.LEVITATION) || e.getEffectInstance().is(ModEnhance.ADRIFT)) && rooted(e.getEntity()))
            e.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
    }

    // ---- Pinned: nothing blinks near you

    /** Whether somebody near {@code e} wears Pinned armor that holds it. */
    public static boolean pinned(Entity e) {
        if (e instanceof Player || !(e instanceof LivingEntity)) return false;
        for (Player p : e.level().players()) {
            if (p.distanceToSqr(e) > 4096 || p.isSpectator()) continue;
            double r = EnhanceConfig.PIN_RANGE.at(Enhancements.worn(p, Enhancement.PINNED));
            if (r > 0 && p.distanceToSqr(e) <= r * r) return true;
        }
        return false;
    }

    /** Whether anything keeps {@code e} from teleporting: a Pinstone's field, the effect or somebody's armor. For creatures that go without a teleport event. */
    public static boolean held(Entity e) {
        return Pinstone.pinned(e) || e instanceof LivingEntity l && l.hasEffect(ModOvercharge.PINNED) || pinned(e);
    }

    /** Nor does anything Pinned: by a blow, a shot, a shield or the potion. */
    private static void teleports(EntityTeleportEvent e) {
        if (e instanceof EntityTeleportEvent.TeleportCommand || e instanceof EntityTeleportEvent.SpreadPlayersCommand) return;
        if (!pinned(e.getEntity()) && !(e.getEntity() instanceof LivingEntity l && l.hasEffect(ModOvercharge.PINNED))) return;
        if (e instanceof net.neoforged.bus.api.ICancellableEvent c) c.setCanceled(true);
    }

    // ---- Rebound: shots glance off

    private static void glances(ProjectileImpactEvent e) {
        Projectile shot = e.getProjectile();
        if (e.isCanceled() || !(shot.level() instanceof ServerLevel level) || !shot.getType().is(ModGear.REBOUNDS)) return;
        if (!(e.getRayTraceResult() instanceof EntityHitResult hit) || !(hit.getEntity() instanceof LivingEntity who) || !who.isCrouching() || shot.getOwner() == who) return;
        int worn = Enhancements.worn(who, Enhancement.REBOUND);
        if (worn <= 0) return;
        long now = level.getGameTime();
        Long rest = GLANCED.get(who);
        if (rest != null && now < rest) return;
        GLANCED.remove(who);
        GLANCED.put(who, now + EnhanceConfig.GLANCE_REST.ticks(worn));
        e.setCanceled(true);
        Vec3 v = shot.getDeltaMovement(), from = shot.position().subtract(who.getBoundingBox().getCenter());
        double[] off = EnhanceMath.glance(v.x, v.y, v.z, from.x, from.y, from.z);
        AbstractArrow.Pickup pickup = shot instanceof AbstractArrow a ? a.pickup : null;
        shot.deflect((p, by, random) -> {
            p.setDeltaMovement(off[0] * 0.8, off[1] * 0.8, off[2] * 0.8);
            p.hasImpulse = true;
        }, who, who, true);
        Rebound.nobodys(shot, pickup);
        level.playSound(null, who.getX(), who.getY(), who.getZ(), ModSounds.SHIELD_REBOUND.get(), who.getSoundSource(), 0.8F, 1.2F);
        level.sendParticles(ModWeather.VOID_SPARK.get(), shot.getX(), shot.getY(), shot.getZ(), 6, 0.1, 0.1, 0.1, 0.06);
        EquipmentSlot slot = Enhancements.wornOn(who, Enhancement.REBOUND);
        if (slot != null) who.getItemBySlot(slot).hurtAndBreak(1, who, slot);
    }

    // ---- Hushed: unseen, unheard

    private static void seen(LivingEvent.LivingVisibilityEvent e) {
        int worn = Enhancements.worn(e.getEntity(), Enhancement.HUSHED);
        if (worn > 0) e.modifyVisibility(EnhanceConfig.VISIBLE.at(worn));
    }

    private static void heard(VanillaGameEvent e) {
        var what = e.getVanillaEvent();
        if (e.getCause() instanceof LivingEntity who && (what.is(GameEvent.STEP) || what.is(GameEvent.HIT_GROUND) || what.is(GameEvent.SPLASH) || what.is(GameEvent.SWIM) || what.is(GameEvent.EQUIP))
                && Enhancements.worn(who, Enhancement.HUSHED) > 0
                || (what.is(GameEvent.PROJECTILE_SHOOT) || what.is(GameEvent.PROJECTILE_LAND)) && quietShot(e.getCause())) e.setCanceled(true);
    }

    private static boolean quietShot(Entity cause) {
        if (cause instanceof Projectile p) return ShotEffects.of(p).on().level(Enhancement.HUSHED) > 0;
        return cause instanceof LivingEntity by && (Enhancements.level(by.getMainHandItem(), Enhancement.HUSHED, GearKind.RANGED) > 0
                || Enhancements.level(by.getOffhandItem(), Enhancement.HUSHED, GearKind.RANGED) > 0);
    }

    // ---- kept through death (Anchored III on anything held)

    private static boolean keeps(ItemStack s) {
        return Enhancements.on(s).level(Enhancement.ANCHORED) >= Enhancement.MOST && GearKind.of(s) != null && !net.minecraft.world.item.enchantment.EnchantmentHelper.has(s, net.minecraft.world.item.enchantment.EnchantmentEffectComponents.PREVENT_EQUIPMENT_DROP);
    }

    private static void dies(LivingDeathEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || p.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) return;
        List<ItemStack> kept = new ArrayList<>(p.getData(ModEnhance.KEPT));
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (!keeps(s)) continue;
            kept.add(s);
            p.getInventory().setItem(i, ItemStack.EMPTY);
        }
        if (!kept.isEmpty()) p.setData(ModEnhance.KEPT, List.copyOf(kept));
    }

    /** Back in the hands of whoever died with them. */
    private static void returns(PlayerEvent.PlayerRespawnEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !p.hasData(ModEnhance.KEPT)) return;
        List<ItemStack> kept = p.getData(ModEnhance.KEPT);
        p.removeData(ModEnhance.KEPT);
        for (ItemStack s : kept) {
            ItemStack back = s.copy();
            if (!p.getInventory().add(back) && !back.isEmpty()) p.drop(back, false);
        }
    }
}
