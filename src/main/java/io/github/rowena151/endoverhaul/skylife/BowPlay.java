package io.github.rowena151.endoverhaul.skylife;

import io.github.rowena151.endoverhaul.config.SkyMeetingsConfig;
import io.github.rowena151.endoverhaul.lith.Lith;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A school of Skyrays before the bow of a Lith, as dolphins before a ship's: ahead of it, from side to side, for a while. Server only, never saved. */
final class BowPlay {
    /** Blocks before the Lith's nose that the school's point keeps, so the wedge behind it stays clear of the stone; how far it swings to either side, and up and down. */
    private static final double AHEAD = 20, SWING = 9, RISE = 2.5;
    /** Ticks from one side to the other and back. */
    private static final double BEAT = 150;
    /** Slower than this, blocks a tick, a Lith is lying at a shore. */
    private static final double UNDER_WAY = 0.03;

    final Lith lith;
    private final long until;
    private boolean played;
    private Vec3 was;
    private Vec3 way = Vec3.ZERO;

    private BowPlay(Lith lith, long until) {
        this.lith = lith;
        this.until = until;
        was = lith.position();
    }

    /** With the nearest whole Lith by {@code point}; null if none is near. */
    @Nullable
    static BowPlay find(ServerLevel level, Vec3 point, long now) {
        int r = SkyMeetingsConfig.bowRange();
        if (r <= 0) return null;
        Lith best = null;
        for (Lith l : level.getEntitiesOfClass(Lith.class, AABB.ofSize(point, r * 2, r * 2, r * 2), l -> l.isAlive() && l.growth() >= 1 && !l.limping()))
            if (l.distanceToSqr(point) <= (double) r * r && (best == null || l.distanceToSqr(point) < best.distanceToSqr(point))) best = l;
        return best == null ? null : new BowPlay(best, now + SkyMeetingsConfig.bowTicks());
    }

    /** Whether the Lith was ever under way. */
    boolean played() {
        return played;
    }

    /** Every ten ticks: takes its bearings. Whether they go on with it. */
    boolean goesOn(long now) {
        Vec3 at = lith.position();
        way = at.subtract(was).scale(0.1);
        was = at;
        boolean on = now < until && lith.isAlive() && !lith.limping() && way.horizontalDistance() > UNDER_WAY;
        played |= on;
        return on;
    }

    /** Where the school's point should be now; null until it knows which way the Lith goes. */
    @Nullable
    Vec3 spot(long now) {
        double flat = way.horizontalDistance();
        if (flat < 1e-4) return null;
        double x = way.x / flat, z = way.z / flat, a = now * Math.PI * 2 / BEAT, side = Math.sin(a) * SWING;
        return lith.position().add(x * AHEAD - z * side, lith.getBbHeight() * 0.7 + Math.sin(a * 2) * RISE, z * AHEAD + x * side);
    }
}
