package io.github.rowena151.endoverhaul.dragon;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * The shape of a Ragwing's nest (2026-12-22): what a wild dragon with no Eyrie builds for itself. A rim of whole chorus
 * boughs and long bones dragged together and laid round and over each other, a few ends sticking out and up; one side
 * trodden low, where it comes and goes; litter packed against the inside; and opposite the way in what it carried off
 * from the cities. Pure: a list of cells round the nest's middle from the seed alone, y 0 being the first air over
 * the ground there. {@link WildNest} lays it on the land.
 */
public final class RagwingNest {
    private RagwingNest() {}

    public enum Kind { BOUGH, BONE, LITTER, SCALES, HOARD, PILLAR, LAMP, URN }

    /** The way a bough, a bone or a pillar lies. */
    public enum Axis { X, Y, Z }

    /** {@code stands}: it lies on what is under it, so it goes where the ground is, not at a height of its own. */
    public record Cell(int x, int y, int z, Kind kind, Axis axis, boolean stands) {}

    /** {@code way}: the angle of the low side. */
    public record Plan(List<Cell> cells, double way) {}

    /** Columns this near the middle stay bare for the dragon. */
    public static final int BARE = 3;
    /** How far past its radius the nest's farthest ends reach. */
    public static final int SPREAD = 7;
    /** Half the angle of the low side: over it only one course of the rim lies. */
    static final double WAY = 0.55;
    /** Past this angle from the way in the rim is a course higher: the dragon's back is to it. */
    private static final double BACK = 1.9;
    /** The rim's courses, from the ground up: how high each lies, and how far out from the rim's middle. */
    private static final int[][] COURSES = {{0, 0}, {0, 2}, {1, 0}, {1, 1}, {2, 0}, {3, 1}};

    /** The angle of the low side of the nest {@link #plan} makes from {@code seed}. */
    public static double way(long seed) {
        Random r = new Random(seed);
        r.nextInt();
        return r.nextDouble() * Math.PI * 2;
    }

    /**
     * Whether a claw tore a furrow at offset (dx, dz) from the nest's middle: the Ragwing comes down hard before the low
     * side and drags to a stop, always there, so {@code landings} sets of three furrows run in to the nest, the middle
     * toe's longest: the first straight at the way in, the others each well to one side.
     */
    public static boolean furrow(double way, int radius, int landings, double dx, double dz) {
        for (int i = 0; i < landings; i++) {
            double a = way + (i % 2 == 0 ? -1 : 1) * ((i + 1) / 2) * 0.95, cos = Math.cos(a), sin = Math.sin(a);
            double along = dx * cos + dz * sin - (radius + 6), across = -dx * sin + dz * cos;
            for (int toe = -1; toe <= 1; toe++) {
                double from = toe == 0 ? 0 : 2, to = (toe == 0 ? 17 : 13) - 3 * i;
                // each is deepest and widest where the foot came down, and runs out to a point at the nest
                if (along >= from && along <= to && Math.abs(across - toe * 4.5) < 0.55 + 0.45 * (along - from) / (to - from)) return true;
            }
        }
        return false;
    }

    public static double off(double a, double b) {
        return Math.abs(Math.IEEEremainder(a - b, Math.PI * 2));
    }

    /**
     * @param radius from the middle to the middle of the rim
     * @param bones  share of the rim's boughs that are bones
     * @param spoils how many things it carried home, 0 to 5
     */
    public static Plan plan(long seed, int radius, double bones, int spoils) {
        double way = way(seed);
        Random r = new Random(seed);
        r.nextInt();
        r.nextDouble(); // the way's
        Map<Long, Cell> rim = new LinkedHashMap<>();
        for (int k = 0; k < COURSES.length; k++) {
            int c = COURSES[k][0], from = COURSES[k][1];
            int n = (int) Math.max(5, Math.round(Math.PI * 2 * (radius + from) / (c == 0 ? 4.0 : 5.0)));
            double turn = r.nextDouble() * Math.PI * 2;
            for (int i = 0; i < n; i++) {
                double a = turn + (i + r.nextDouble() * 0.6) / n * Math.PI * 2, out = radius + from + (r.nextDouble() - 0.5) * 1.6;
                double skew = (r.nextDouble() - 0.5) * 0.9, half = 2.2 + r.nextDouble() * 1.8, rise = (r.nextDouble() - 0.35) * 0.22;
                boolean bone = r.nextDouble() < bones;
                if ((c > 0 || from > 0) && off(a, way) < WAY || c > 2 && off(a, way) < BACK) continue;
                double t = a + Math.PI / 2 + skew;
                bough(rim, Math.cos(a) * out, c, Math.sin(a) * out, Math.cos(t), rise, Math.sin(t), half, bone, radius, way);
            }
        }
        // ends that stick out: thrown over the rim from inside, pointing up and away
        int ends = Math.max(4, radius - 1);
        for (int i = 0; i < ends; i++) {
            double a = way + WAY + 0.35 + (i + r.nextDouble() * 0.7) / ends * (Math.PI * 2 - 2 * WAY - 0.7), t = a + (r.nextDouble() - 0.5) * 1.1;
            double rise = 0.25 + r.nextDouble() * 0.45, half = 1.8 + r.nextDouble() * 1.6;
            bough(rim, Math.cos(a) * (radius + 0.8) + Math.cos(t) * half * 0.6, 2 + rise * half * 0.6, Math.sin(a) * (radius + 0.8) + Math.sin(t) * half * 0.6,
                    Math.cos(t), rise, Math.sin(t), half, r.nextDouble() < bones, radius, way);
        }
        List<Cell> cells = new ArrayList<>(rim.values());
        Set<Long> taken = new HashSet<>();
        for (Cell c : cells) taken.add(key(c.x(), 0, c.z()));
        // what it carried home, heaped against the rim across from the way in
        double back = way + Math.PI;
        Kind[] things = {Kind.HOARD, Kind.PILLAR, Kind.URN, Kind.HOARD, Kind.PILLAR};
        for (int i = 0; i < Math.min(spoils, things.length); i++) {
            for (int tries = 0; tries < 12; tries++) {
                double a = back + (r.nextDouble() - 0.5) * 1.7, d = radius - 1.6 - r.nextDouble() * 1.6;
                int x = (int) Math.round(Math.cos(a) * d), z = (int) Math.round(Math.sin(a) * d);
                if (x * x + z * z <= BARE * BARE || !taken.add(key(x, 0, z))) continue;
                boolean lies = things[i] == Kind.PILLAR && i > 1;
                cells.add(new Cell(x, 0, z, things[i], lies ? Axis.X : Axis.Y, true));
                if (things[i] == Kind.PILLAR && !lies) cells.add(new Cell(x, 1, z, Kind.LAMP, Axis.Y, true));
                if (lies && x + 1 < radius && taken.add(key(x + 1, 0, z)) && (x + 1) * (x + 1) + z * z > BARE * BARE) cells.add(new Cell(x + 1, 0, z, Kind.PILLAR, Axis.X, true));
                break;
            }
        }
        // the lining: litter packed against the rim, thinning to the bare middle, and scales where it lies
        for (int x = -radius; x <= radius; x++)
            for (int z = -radius; z <= radius; z++) {
                double d = Math.hypot(x, z), u = r.nextDouble();
                if (d <= BARE || d > radius - 0.5 || taken.contains(key(x, 0, z))) continue;
                double packed = (d - BARE) / (radius - BARE);
                if (u < 0.15 + 0.7 * packed) cells.add(new Cell(x, 0, z, Kind.LITTER, Axis.Y, true));
                else if (u > 0.95) cells.add(new Cell(x, 0, z, Kind.SCALES, Axis.Y, true));
            }
        return new Plan(cells, way);
    }

    /**
     * How the ground under the rim leans, so the nest lies on a hillside instead of sinking into it: the plane through
     * {@code ground} (each {x, z, height over the middle}) as {rise per x, rise per z, height at the middle}.
     */
    public static double[] lean(List<int[]> ground) {
        double n = 0, mx = 0, mz = 0, my = 0;
        for (int[] g : ground) {
            n++;
            mx += g[0];
            mz += g[1];
            my += g[2];
        }
        if (n == 0) return new double[3];
        mx /= n;
        mz /= n;
        my /= n;
        double xx = 0, zz = 0, xz = 0, xy = 0, zy = 0;
        for (int[] g : ground) {
            double x = g[0] - mx, z = g[1] - mz, y = g[2] - my;
            xx += x * x;
            zz += z * z;
            xz += x * z;
            xy += x * y;
            zy += z * y;
        }
        double det = xx * zz - xz * xz;
        if (det < 1e-6) return new double[] {0, 0, my};
        double a = (xy * zz - zy * xz) / det, b = (zy * xx - xy * xz) / det;
        return new double[] {a, b, my - a * mx - b * mz};
    }

    /** One bough, from end to end; cells joined face to face where it steps, so it reads as one limb. */
    private static void bough(Map<Long, Cell> rim, double mx, double my, double mz, double tx, double rise, double tz, double half, boolean bone, int radius, double way) {
        Axis axis = Math.abs(tx) >= Math.abs(tz) ? Axis.X : Axis.Z;
        int px = 0, py = 0, pz = 0;
        boolean first = true;
        for (double s = -half; s <= half; s += 0.25) {
            int x = (int) Math.round(mx + tx * s), y = (int) Math.round(my + rise * s), z = (int) Math.round(mz + tz * s);
            if (!first && x == px && y == py && z == pz) continue;
            if (!first) {
                if (x != px && z != pz) lay(rim, axis == Axis.X ? x : px, py, axis == Axis.X ? pz : z, axis, bone, radius, way);
                if (y != py && (x != px || z != pz)) lay(rim, x, py, z, axis, bone, radius, way);
            }
            lay(rim, x, y, z, axis, bone, radius, way);
            px = x;
            py = y;
            pz = z;
            first = false;
        }
    }

    private static void lay(Map<Long, Cell> rim, int x, int y, int z, Axis axis, boolean bone, int radius, double way) {
        if (y < 0 || Math.hypot(x, z) < radius - 2.2) return;
        if (y > 0 && off(Math.atan2(z, x), way) < WAY * 0.8) return; // the way in stays low
        rim.putIfAbsent(key(x, y, z), new Cell(x, y, z, bone ? Kind.BONE : Kind.BOUGH, axis, false));
    }

    static long key(int x, int y, int z) {
        return (x + 512L) << 40 | (y + 512L) << 20 | z + 512L;
    }
}
