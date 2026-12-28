package io.github.rowena151.endoverhaul.dragon;

import static io.github.rowena151.endoverhaul.config.DragonAttackConfig.*;

import io.github.rowena151.endoverhaul.dragon.Footing.Blow;
import io.github.rowena151.endoverhaul.fx.Stir;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The dragon down on its feet in a fight, in reach of swords (playtest 2026-12-27): it finds flat open ground near someone
 * ({@link Footing}), lands there, stays a while, turns after whoever is near and strikes at them with its jaws, its tail and its
 * wings, and springs up again once its time is over or it has been hurt enough. It breaks and lights nothing. {@link DragonAttacks}
 * runs this as a rest, and as the end of a Starfall Dive and of a Talon Rake; on its perch only its blows are used.
 */
final class DragonGround {
    private enum Stage { OVER, FLY, SINK, STAND, LEAP }

    /** Ticks its clips take ({@code scripts/models/dragon_ground.py}, {@code eyrie_sovereign_anims.py}): a blow's length and the moment it lands. */
    private static final int[] LONG = {34, 42, 38}, LANDS = {20, 19, 22};
    /** Ticks until its four feet are down, and in its spring up until it is off the ground, and clear. */
    private static final int LANDING = 26, SPRING = 11, CLEAR = 30;
    /** Blocks over its place that it sets its feet out at. */
    private static final double FLARE = 7;

    private final ClusterDragon d;
    private final DragonAttacks a;
    private Stage stage = Stage.OVER;
    private int t, stay, blowT, rest;
    private float from;
    private Vec3 spot = Vec3.ZERO;
    @Nullable private Blow blow;
    @Nullable private ServerPlayer at;

    DragonGround(ClusterDragon d, DragonAttacks a) {
        this.d = d;
        this.a = a;
    }

    // ---- where ----

    /** Flat open ground for it near {@code p} (its floor's middle), or null. */
    @Nullable
    Vec3 place(ServerLevel level, ServerPlayer p) {
        double s = d.renderScale(), nest = GROUND_NEST.get() * s, clear = GROUND_TOWER.get();
        BlockPos home = d.getFightOrigin();
        List<EndCrystal> towers = level.getEntitiesOfClass(EndCrystal.class, p.getBoundingBox().inflate(GROUND_FAR.get() + clear, 128, GROUND_FAR.get() + clear));
        double[] at = Footing.by((x, z) -> top(level, x, z), p.getX(), p.getZ(), d.getX(), d.getZ(), GROUND_NEAR.get(), GROUND_FAR.get(), GROUND_ROOM.get() * s, GROUND_UNEVEN.i(),
                y -> Math.abs(y - p.getY()) <= GROUND_HEIGHT.get(),
                (x, z) -> Math.hypot(x - home.getX() - 0.5, z - home.getZ() - 0.5) < nest
                        || towers.stream().anyMatch(c -> Math.hypot(x - c.getX(), z - c.getZ()) < clear));
        return at == null ? null : new Vec3(at[0], at[1], at[2]);
    }

    /** Flat ground where it is now, or just ahead of it, or null. */
    @Nullable
    private Vec3 here(ServerLevel level) {
        double s = d.renderScale();
        double[] f = DragonHull.forward(d.getYRot());
        BlockPos home = d.getFightOrigin();
        for (int on = 0; on <= 12; on += 3) {
            double x = d.getX() + f[0] * on, z = d.getZ() + f[1] * on;
            int y = Footing.stand((bx, bz) -> top(level, bx, bz), x, z, GROUND_ROOM.get() * s, GROUND_UNEVEN.i());
            if (y != Footing.Ground.NONE && Math.abs(y - d.getY()) < 10 && Math.hypot(x - home.getX() - 0.5, z - home.getZ() - 0.5) >= GROUND_NEST.get() * s) return new Vec3(x, y, z);
        }
        return null;
    }

    private static int top(ServerLevel level, int x, int z) {
        if (!level.hasChunk(x >> 4, z >> 4)) return Footing.Ground.NONE;
        int y = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, Heightmap.Types.MOTION_BLOCKING, x, z);
        if (y <= level.getMinBuildHeight() + 1) return Footing.Ground.NONE;
        BlockPos under = new BlockPos(x, y - 1, z);
        return level.getFluidState(under).isEmpty() ? y : Footing.Ground.NONE;
    }

    // ---- down, and up again ----

    /** Off to {@code spot} to land and stay {@code ticks}. */
    void fly(Vec3 spot, int ticks) {
        begin(Stage.FLY, spot, ticks);
        a.pose(DragonAttacks.POSE_FLY);
    }

    /** Down where it is, low over the ground, to stay {@code ticks}; false if that is no place for it. */
    boolean setDown(ServerLevel level, int ticks) {
        Vec3 on = ticks <= 0 ? null : here(level);
        if (on == null) return false;
        begin(Stage.SINK, on, ticks);
        a.pose(DragonAttacks.POSE_LAND);
        return true;
    }

    /** It stands there already (it has just come down on {@code spot}): {@code ticks} more. */
    void stand(Vec3 spot, int ticks) {
        begin(Stage.STAND, spot, ticks);
    }

    private void begin(Stage s, Vec3 spot, int ticks) {
        stage = s;
        this.spot = spot;
        stay = ticks;
        t = 0;
        from = d.getHealth();
        blow = null;
        rest = GROUND_FIRST.i();
    }

    void drop() {
        stage = Stage.OVER;
        blow = null;
        at = null;
    }

    /** Whether it still is on its way down to its place. */
    boolean flying() {
        return stage == Stage.FLY;
    }

    /** Whether its feet are down. */
    boolean standing() {
        return stage == Stage.STAND;
    }

    Vec3 spot() {
        return spot;
    }

    /** One tick of it; false once it is up again and clear. {@code foes}: whom it may strike at. */
    boolean tick(ServerLevel level, List<ServerPlayer> foes) {
        t++;
        a.look(null);
        double low = spot.y + DragonAttacks.CRASH_HEIGHT;
        switch (stage) {
            case FLY -> {
                a.look(spot);
                Vec3 over = spot.add(0, FLARE, 0);
                a.hold(over, APPROACH_SPEED.get());
                if (t > APPROACH.i()) return false; // something is in its way: another time
                if (d.position().distanceTo(over) > 1.5) return true;
                to(Stage.SINK);
                a.look(null);
                a.pose(DragonAttacks.POSE_LAND);
                a.sound(level, ModSounds.CLUSTER_DRAGON_FLAP.get(), 8.0F, 0.75F);
            }
            case SINK -> {
                a.hold(new Vec3(spot.x, low, spot.z), 0.45);
                if (t % 4 == 0 && t < 18) Stir.blow(level, spot, 7 * d.renderScale(), 1.0);
                if (t < LANDING) return true;
                if (d.getY() > low + 1.5) return false; // it could not get down
                to(Stage.STAND);
                a.pose(DragonAttacks.POSE_STAND);
            }
            case STAND -> {
                a.hold(new Vec3(d.getX(), low, d.getZ()), 0.3);
                boolean over = t >= stay || from - d.getHealth() >= GROUND_HURT.get() * d.getMaxHealth();
                if (blow == null && over) {
                    to(Stage.LEAP);
                    a.pose(DragonAttacks.POSE_LEAP);
                    a.sound(level, ModSounds.CLUSTER_DRAGON_FLAP.get(), 8.0F, 0.85F);
                    return true;
                }
                if (blow == null && t == 1) a.pose(DragonAttacks.POSE_STAND);
                blows(level, foes, spot.y, DragonAttacks.POSE_STAND);
            }
            case LEAP -> {
                a.hold(new Vec3(d.getX(), t < SPRING ? low : spot.y + 24, d.getZ()), 0.7);
                if (t == SPRING) Stir.blow(level, spot, 8 * d.renderScale(), 1.6);
                if (t >= CLEAR) {
                    drop();
                    return false;
                }
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    private void to(Stage s) {
        stage = s;
        t = 0;
    }

    // ---- its blows ----

    /** Whether one is under way. */
    boolean striking() {
        return blow != null;
    }

    /** How far it has drawn itself up for one, 0..1. */
    double gathering() {
        return blow == null || blowT > LANDS[blow.ordinal()] ? 0 : blowT / (double) LANDS[blow.ordinal()];
    }

    /** One tick on its feet, its floor at {@code floor}: it turns after the nearest of {@code foes} and strikes whoever is in reach. {@code idle}: its pose between two blows. */
    void blows(ServerLevel level, List<ServerPlayer> foes, double floor, int idle) {
        if (blow == null) {
            at = null;
            for (ServerPlayer p : foes) if (at == null || p.distanceToSqr(d) < at.distanceToSqr(d)) at = p;
            if (at == null) return;
            if (rest-- <= 0) {
                double[] f = frame(at);
                Blow b = Math.abs(at.getY() - floor) > BLOW_HEIGHT.get() * d.renderScale() ? null : reach().blow(f[0], f[1]);
                if (b != null) {
                    blow = b;
                    blowT = 0;
                    a.pose(switch (b) { case MAUL -> DragonAttacks.POSE_MAUL; case SLAP -> DragonAttacks.POSE_SLAP; case BUFFET -> DragonAttacks.POSE_BUFFET; });
                    a.sound(level, ModSounds.CLUSTER_DRAGON_GROWL.get(), 5.0F, switch (b) { case MAUL -> 1.15F; case SLAP -> 0.85F; case BUFFET -> 1.0F; });
                    return;
                }
            }
            if (idle != DragonAttacks.POSE_NONE) d.faceSlowly(at.position(), GROUND_TURN.f());
            return;
        }
        blowT++;
        int lands = LANDS[blow.ordinal()];
        // it follows its mark a little while it draws itself up, then it is set: the moment to step aside
        if (blow == Blow.MAUL && at != null && blowT < lands - BLOW_LOCK.i()) d.faceSlowly(at.position(), GROUND_TURN.f());
        Vec3 here = new Vec3(d.getX(), floor, d.getZ());
        if (blow == Blow.BUFFET && blowT < lands && blowT % 3 == 0) Stir.pull(level, here, WING_REACH.get() * d.renderScale(), 0.3 + 0.5 * blowT / lands, d.position());
        if (blowT == lands) land(level, foes, floor, here);
        if (blowT < LONG[blow.ordinal()]) return;
        blow = null;
        rest = BLOW_REST.i();
        a.pose(idle);
    }

    private void land(ServerLevel level, List<ServerPlayer> foes, double floor, Vec3 here) {
        double s = d.renderScale();
        double[] f = DragonHull.forward(d.getYRot());
        Vec3 ahead = new Vec3(f[0], 0, f[1]);
        SoundEvent sound = blow == Blow.BUFFET ? ModSounds.CLUSTER_DRAGON_FLAP.get() : blow == Blow.SLAP ? ModSounds.CLUSTER_DRAGON_SLAM.get() : ModSounds.CLUSTER_DRAGON_GOUGE.get();
        a.sound(level, sound, 5.0F, blow == Blow.BUFFET ? 0.8F : 1.1F);
        switch (blow) {
            case MAUL -> Stir.burst(level, here.add(ahead.scale(7 * s)), 0, 2 * s, 1.2);
            case SLAP -> {
                for (int i = 4; i <= 10; i += 3) Stir.burst(level, here.subtract(ahead.scale(i * s)), 0, 2 * s, 1.4);
            }
            case BUFFET -> Stir.blow(level, here, WING_REACH.get() * s, 2.0);
        }
        for (ServerPlayer p : foes) {
            double[] at = frame(p);
            if (Math.abs(p.getY() - floor) > BLOW_HEIGHT.get() * s || !reach().struck(blow, at[0], at[1])) continue;
            a.strike(p, a.dmg((switch (blow) { case MAUL -> BITE_DAMAGE; case SLAP -> TAIL_DAMAGE; case BUFFET -> WING_DAMAGE; }).get()), d.damageSources().mobAttack(d));
            double push = (switch (blow) { case MAUL -> BITE_PUSH; case SLAP -> TAIL_PUSH; case BUFFET -> WING_PUSH; }).get();
            if (push > 0) DragonAttacks.fling(p, blow == Blow.SLAP ? p.position().add(ahead) : here, push, 0.3);
        }
    }

    private static Footing.Reach reach() {
        return new Footing.Reach(BITE_REACH.get(), TAIL_REACH.get(), WING_REACH.get(), BITE_WIDTH.get(), TAIL_WIDTH.get(), WING_BEHIND.get(), BITE_ANGLE.get(), TAIL_ANGLE.get());
    }

    /** Where {@code p} is from it: ahead and to its right, in blocks for a full-sized dragon. */
    private double[] frame(ServerPlayer p) {
        double x = p.getX() - d.getX(), z = p.getZ() - d.getZ(), s = d.renderScale();
        double[] f = DragonHull.forward(d.getYRot()), r = DragonHull.right(d.getYRot());
        return new double[] {(x * f[0] + z * f[1]) / s, (x * r[0] + z * r[1]) / s};
    }
}
