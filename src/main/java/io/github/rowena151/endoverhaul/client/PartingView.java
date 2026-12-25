package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.anim.Parting;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import software.bernie.geckolib.animatable.GeoEntity;

/**
 * The picture of a creature that has just gone ({@link Parting}): a copy of it on this client alone, as it stood and looked,
 * that plays the clip it leaves with and is then taken away. It never ticks, so it neither moves, sounds nor pushes by itself.
 */
final class PartingView {
    private PartingView() {}

    private record Going(Entity picture, Vec3 from, Vec3 by, int travel, int since, int until, long latest) {}

    private static final Int2ObjectOpenHashMap<Going> GOING = new Int2ObjectOpenHashMap<>();
    /** Client ticks so far: a picture whose chunk is gone stops ticking, but not this. */
    private static long clock;
    /** The server counts up from 1 and vanilla's own client-side entities use small negative ids. */
    private static int nextId = Integer.MIN_VALUE / 2;

    static void register() {
        Parting.client = PartingView::start;
        NeoForge.EVENT_BUS.addListener((EntityTickEvent.Pre e) -> {
            if (GOING.isEmpty() || !e.getEntity().level().isClientSide) return;
            Going g = GOING.get(e.getEntity().getId());
            if (g == null || g.picture != e.getEntity()) return;
            e.setCanceled(true);
            if (g.travel <= 0) return;
            double t = Math.clamp((double) (g.picture.tickCount - g.since) / g.travel, 0, 1);
            place(g.picture, g.from.add(g.by.scale(t * t * (3 - 2 * t))));
            if (g.by.horizontalDistance() > 0.3 && g.picture instanceof LivingEntity walker) { // it turns the way it goes
                float turned = Mth.approachDegrees(walker.yBodyRot, (float) Math.toDegrees(Math.atan2(g.by.z, g.by.x)) - 90, 24);
                walker.yBodyRotO = walker.yBodyRot;
                walker.yHeadRotO = walker.yHeadRot;
                walker.yBodyRot = walker.yHeadRot = turned;
            }
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> {
            if (!Minecraft.getInstance().isPaused()) clock++;
            GOING.values().removeIf(PartingView::over);
        });
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> GOING.clear());
    }

    private static boolean over(Going g) {
        if (g.picture.level() == Minecraft.getInstance().level && g.picture.tickCount < g.until && clock < g.latest && !g.picture.isRemoved()) return false;
        if (!g.picture.isRemoved() && g.picture.level() instanceof ClientLevel l) l.removeEntity(g.picture.getId(), Entity.RemovalReason.DISCARDED);
        return true;
    }

    /** Whether {@code e} is only such a picture. */
    static boolean is(Entity e) {
        return !GOING.isEmpty() && GOING.containsKey(e.getId());
    }

    /** Puts it there with no body to click, hit or build against: its box, whose size says from how far it is drawn, lies out of reach. */
    private static void place(Entity picture, Vec3 at) {
        picture.setPos(at);
        picture.setBoundingBox(picture.getDimensions(picture.getPose()).makeBoundingBox(at.subtract(0, 10_000, 0)));
    }

    private static void start(Parting.Leaves p) {
        ClientLevel level = Minecraft.getInstance().level;
        Entity was = level == null ? null : level.getEntity(p.entity());
        if (was == null || !(was.getType().create(level) instanceof GeoEntity geo)) return;
        Entity picture = (Entity) geo;
        var looks = was.getEntityData().getNonDefaultValues();
        if (looks != null) picture.getEntityData().assignValues(looks);
        picture.setId(nextId++);
        picture.moveTo(was.getX(), was.getY(), was.getZ(), was.getYRot(), was.getXRot());
        picture.noCulling = true; // it is looked for by its box, which place() puts away
        picture.blocksBuilding = false;
        picture.setOnGround(was.onGround());
        place(picture, picture.position());
        picture.tickCount = was.tickCount;
        if (was instanceof LivingEntity a && picture instanceof LivingEntity b) {
            b.yBodyRot = b.yBodyRotO = a.yBodyRot;
            b.yHeadRot = b.yHeadRotO = a.yHeadRot;
            for (EquipmentSlot slot : EquipmentSlot.values()) b.setItemSlot(slot, a.getItemBySlot(slot).copy());
        }
        level.addEntity(picture);
        GOING.put(picture.getId(), new Going(picture, picture.position(), new Vec3(p.x(), p.y(), p.z()), p.travel(), picture.tickCount, picture.tickCount + p.ticks(), clock + 2L * p.ticks() + 20));
        geo.triggerAnim(Anims.ACTION, p.clip());
    }
}
