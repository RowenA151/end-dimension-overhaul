package io.github.rowena151.endoverhaul.skylife;

import io.github.rowena151.endoverhaul.config.SkyFlyersConfig;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * One school of skyfish: a point that swims a loop of its own patch of air, which every member keeps station on. It
 * turns away from islands ahead, forms up round a player gliding through its patch, and scatters from what skyfish
 * flee. Server only and never saved: it is made again from its members' homes. Moved once a tick by whichever member
 * ticks first.
 */
final class School {
    /** Directions tried, in turn, when something solid is ahead: straight on, over, then round and under. */
    private static final double[][] TURNS = {{0, 0}, {0, 0.9}, {0.9, 0.3}, {-0.9, 0.3}, {1.7, 0.4}, {-1.7, 0.4}, {0, -0.9}, {Math.PI, 0.3}};

    /** Seconds ahead on its loop that a school aims. */
    private static final double LEAD = 4;

    final SkyHome home;
    final Skyfish.Species species;
    private final double phase;
    private final List<Skyfish> members = new ArrayList<>();
    private Vec3 point, heading;
    private long ticked = Long.MIN_VALUE, scaredUntil = Long.MIN_VALUE;
    @Nullable
    private Vec3 threat;
    @Nullable
    private ServerPlayer glider;
    private double speed;
    private int nextSlot;

    School(SkyHome home, Skyfish.Species species, Vec3 at, double phase) {
        this.home = home;
        this.species = species;
        this.point = at;
        this.phase = phase;
        this.heading = new Vec3(Math.cos(phase), 0, Math.sin(phase));
        this.speed = species.speed();
    }

    /** Takes {@code f} in; returns its place in the school. */
    int join(Skyfish f) {
        members.add(f);
        return nextSlot++;
    }

    void leave(Skyfish f) {
        members.remove(f);
    }

    int size() {
        return members.size();
    }

    Vec3 point() {
        return point;
    }

    /** The way it swims, one long. */
    Vec3 heading() {
        return heading;
    }

    double speed() {
        return speed;
    }

    boolean scared(long now) {
        return now < scaredUntil;
    }

    /** What it last scattered from; null if nothing yet. */
    @Nullable
    Vec3 threat() {
        return threat;
    }

    void scare(Vec3 from, long now) {
        threat = from;
        scaredUntil = now + SkyFlyersConfig.scatterTicks();
    }

    void tick(ServerLevel level) {
        long now = level.getGameTime();
        if (ticked == now) return;
        ticked = now;
        if (now % 10 == Math.floorMod(hashCode(), 10)) {
            look(level, now);
            if (!clear(level, heading)) turn(level);
        }
        Vec3 want;
        double fast = species.speed();
        if (glider != null) {
            // A little ahead of the glider, so the school is round them, as far as its patch goes.
            Vec3 at = home.clamp(glider.position().add(glider.getDeltaMovement().scale(4)));
            want = at.subtract(point);
            fast = Mth.clamp(want.length() * 0.25, species.speed(), SkyFlyersConfig.escortSpeed());
        } else {
            // Where its loop will be in LEAD seconds: it swims just fast enough to be there then.
            want = home.loop(now / 20.0 + LEAD, species.spawns().lap(), phase).subtract(point);
            fast *= Mth.clamp(want.length() / (LEAD * 20 * fast), 0.5, 1.6);
        }
        speed = Mth.lerp(0.1, speed, fast);
        if (want.lengthSqr() > 1) heading = heading.lerp(want.normalize(), glider != null ? 0.25 : 0.05).normalize();
        Vec3 next = point.add(heading.scale(speed));
        // It never leads its fish into a wall or out of the loaded sky.
        if (level.isPositionEntityTicking(BlockPos.containing(next)) && SkySpawner.clear(level, AABB.ofSize(next, 1, 1, 1))) point = next;
        else turn(level);
    }

    /** Whether the way ahead along {@code dir} is open for the whole school. */
    private boolean clear(ServerLevel level, Vec3 dir) {
        for (int i = 3; i <= 9; i += 3) {
            Vec3 at = point.add(dir.scale(i));
            if (!level.isPositionEntityTicking(BlockPos.containing(at))) return false;
            if (!SkySpawner.clear(level, AABB.ofSize(at, 4, 3, 4))) return false;
        }
        return true;
    }

    private void turn(ServerLevel level) {
        double yaw = Math.atan2(heading.z, heading.x);
        for (double[] t : TURNS) {
            double c = Math.cos(t[1]);
            Vec3 dir = new Vec3(Math.cos(yaw + t[0]) * c, Math.sin(t[1]), Math.sin(yaw + t[0]) * c);
            if (!clear(level, dir)) continue;
            heading = dir;
            return;
        }
        heading = heading.scale(-1);
    }

    private void look(ServerLevel level, long now) {
        members.removeIf(f -> f.isRemoved() || !f.isAlive());
        int flee = SkyFlyersConfig.fleeRange();
        if (flee > 0)
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(point, flee * 2, flee * 2, flee * 2),
                    e -> e.isAlive() && e.getType().is(Skyfish.FLEE) && e.getBoundingBox().distanceToSqr(point) <= (double) flee * flee)) {
                scare(e.position(), now);
                break;
            }
        glider = null;
        int range = SkyFlyersConfig.escortRange();
        if (range <= 0 || scared(now)) return;
        double best = (double) range * range;
        for (ServerPlayer p : level.players()) {
            double d = p.position().distanceToSqr(point);
            if (d < best && p.isFallFlying() && !p.isSpectator() && home.out(p.position()) <= 1.2) {
                glider = p;
                best = d;
            }
        }
    }
}
