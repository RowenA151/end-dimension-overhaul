package io.github.rowena151.endoverhaul.terrain;

import io.github.rowena151.endoverhaul.ground.GroundMath;
import java.util.List;
import java.util.SplittableRandom;

/**
 * A low ridge the wind has carved out of the ground (Dec 22, the End Wastes; what deserts call a yardang): a steep blunt
 * nose into the wind, a long back that runs out to nothing downwind, and a shallow scoop worn round the nose. All of them
 * lie along the End's one wind, in loose trains. Heights come in half blocks, so a back runs out over slabs. Pure maths
 * (no Minecraft types), from the seed alone: every chunk a ridge crosses carves its own part of the same one.
 */
public record WindRidge(double x, double z, double length, double width, double height, double windX, double windZ, double bend) {
    private static final long SALT = 0x59F111F1B605D019L;
    /** The scoop round the nose reaches this far out from the ridge's side, blocks. */
    private static final double SCOOP = 2.4;
    /** Cells of the ridges' grid, along the wind and across it: a train's ridges lie one behind the other with room to walk between. */
    private static final int ALONG = 30, ACROSS = 15;

    /** How ridges lie: the share of the land in ridge fields and a field's size, a cell's chance inside one, and the ridges' height, blocks. */
    public record Settings(double cover, int scale, double chance, double minHeight, double maxHeight, double windDegrees) {}

    /** Farthest any ridge reaches from its middle. */
    public static final int REACH = 18;

    /** Adds the ridges whose middles lie within {@code range} of (x, z). */
    public static void near(Settings s, long seed, double x, double z, double range, List<WindRidge> out) {
        double wx = Math.cos(Math.toRadians(s.windDegrees)), wz = Math.sin(Math.toRadians(s.windDegrees));
        double u = x * wx + z * wz, v = -x * wz + z * wx;
        for (int i = Math.floorDiv((int) Math.floor(u - range), ALONG); i * ALONG <= u + range; i++)
            for (int j = Math.floorDiv((int) Math.floor(v - range), ACROSS); j * ACROSS <= v + range; j++) {
                SplittableRandom r = new SplittableRandom(GroundMath.hash(seed ^ SALT, i, 0, j));
                boolean stands = r.nextDouble() < s.chance;
                // every other row lies half a cell on, or the trains would line up in ranks
                double cu = (i + 0.25 + 0.5 * r.nextDouble() + ((j & 1) == 0 ? 0 : 0.5)) * ALONG, cv = (j + 0.25 + 0.5 * r.nextDouble()) * ACROSS;
                double cx = cu * wx - cv * wz, cz = cu * wz + cv * wx;
                if (!stands || Math.hypot(cx - x, cz - z) > range) continue;
                if (GroundMath.patchRank(seed ^ SALT, (int) Math.floor(cx), (int) Math.floor(cz), s.scale) <= 1 - s.cover) continue;
                double big = r.nextDouble();
                out.add(new WindRidge(cx, cz, 13 + 13 * big + 3 * r.nextDouble(), 2.2 + 1.9 * big + 0.5 * r.nextDouble(),
                        s.minHeight + (s.maxHeight - s.minHeight) * big * (0.7 + 0.3 * r.nextDouble()), wx, wz, (r.nextDouble() - 0.5) * 3));
            }
    }

    /** The ground's change at column (x, z), in half blocks: over 0 the ridge, under 0 the scoop round its nose. */
    public int halves(int x, int z) {
        double dx = x + 0.5 - this.x, dz = z + 0.5 - this.z;
        double u = dx * windX + dz * windZ + length / 2, t = u / length;
        if (t < -0.4 || t > 1) return 0;
        double v = -dx * windZ + dz * windX - bend * t * t; // the tail wanders a little
        double half = t <= 0 ? 0 : width * Math.sqrt(Math.min(1, t / 0.2)) * Math.pow(1 - Math.max(0, t - 0.2) / 0.8, 0.6);
        double side = half <= 0 ? 2 : Math.abs(v) / half;
        if (side < 1) return Math.max(0, (int) Math.round(2 * height * Math.pow(1 - t, 0.75) * (1 - side * side * side)));
        if (t > 0.35) return 0;
        double out = Math.hypot(Math.min(0, u - 0.2 * length), v) - width; // past a round nose
        if (out > SCOOP) return 0;
        double deep = (1 - Math.max(0, out) / SCOOP) * Math.min(1, (0.35 - t) / 0.2);
        return deep > 0.45 ? -2 : deep > 0.1 ? -1 : 0;
    }
}
