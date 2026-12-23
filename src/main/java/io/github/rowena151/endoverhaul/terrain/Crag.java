package io.github.rowena151.endoverhaul.terrain;

/**
 * A piece of an island that broke off and fell: a chunk of ground with its old flat top now tipped over, sunk into the rock
 * where it stopped, the furrow it ploughed behind it and the rock it pushed up in front. Pure: no Minecraft types; heights
 * are blocks over the ground it lies on (0: the first block over it).
 *
 * @param x    the middle of the piece (block columns are asked by their own middles)
 * @param r    its radius, blocks
 * @param dirX the way it was moving when it stopped (a unit vector)
 * @param tilt how far its old top has tipped forward, radians
 */
public record Crag(double x, double z, double r, double dirX, double dirZ, double tilt, Kind kind, long seed) {
    /** What it carries: chorus still growing on it, a stump of the First's wall, or a split heart of Hoard Crystal. */
    public enum Kind { WILD, RUIN, SPLIT }

    /** What a block of it is made of. */
    public enum Part { NONE, ROCK, BRICK, CRYSTAL }

    /** How deep its foot lies under the ground, and how deep it ploughed. */
    public static final int SUNK = 3, DEEP = 2;
    /** Half the split's width, and how thick the crystal lies along it. */
    private static final double SLIT = 1.05, LINING = 1.1;

    private double wobble(double t) {
        double p = (seed & 1023) / 163.0, q = (seed >>> 10 & 1023) / 163.0;
        return 1 + 0.13 * Math.sin(2 * t + p) + 0.1 * Math.sin(3 * t + q) + 0.06 * Math.sin(7 * t - p);
    }

    /** How high the old top's middle stands over the piece's own middle. */
    private double rise() {
        return r * 0.42;
    }

    /** How far the furrow runs back from the middle. */
    public double furrow() {
        return r * 2.6 + 3;
    }

    /** No block of it, and no ground it moved, lies further from the middle than this. */
    public int reach() {
        return (int) Math.ceil(furrow()) + 1;
    }

    /** What stands at column (bx, bz), {@code y} blocks over the ground. */
    public Part at(int bx, int y, int bz) {
        double dx = bx + 0.5 - x, dz = bz + 0.5 - z, u = dx * dirX + dz * dirZ, v = dz * dirX - dx * dirZ, w = y + 0.5 - r * 0.3;
        if (y < -SUNK || Math.abs(u) > r * 1.7 || Math.abs(v) > r * 1.5) return Part.NONE;
        // turned back upright: its old top is level at w2 = rise
        double c = Math.cos(tilt), s = Math.sin(tilt), u2 = u * c - w * s, w2 = u * s + w * c, under = rise() - w2;
        if (kind == Kind.RUIN && under <= 0) {
            // a wall across the old top, thickest where it still stands, broken lower to both ends
            double high = r * 1.05 * (1 - Math.pow(Math.abs(v + r * 0.25) / r, 1.4)) + 0.7 * Math.sin(v * 1.7 + (seed & 7));
            return Math.abs(u2 + r * 0.15) < 0.95 && Math.abs(v) < r * 0.85 && -under < high && at(bx, y - 1, bz) != Part.NONE ? Part.BRICK : Part.NONE;
        }
        if (under <= 0) return Part.NONE;
        double deep = under / (r * 1.75);
        if (deep >= 1) return Part.NONE;
        double edge = r * wobble(Math.atan2(v, u2)) * Math.sqrt(1 - Math.pow(deep, 1.5));
        if (u2 * u2 + v * v >= edge * edge) return Part.NONE;
        if (kind == Kind.SPLIT && y >= 0) {
            double off = Math.abs(v - 0.7 * Math.sin(u * 0.55 + (seed & 7)));
            if (off < SLIT) return Part.NONE;
            if (off < SLIT + LINING && y < r * 0.9 && (hash(bx, y, bz) & 7) < 3) return Part.CRYSTAL;
        }
        return kind == Kind.RUIN && under < 1.1 && (hash(bx, y, bz) & 3) != 0 ? Part.BRICK : Part.ROCK;
    }

    /** The highest block of it over column (bx, bz), or below {@code -SUNK} if none. */
    public int top(int bx, int bz) {
        for (int y = (int) Math.ceil(r * 2.4); y >= -SUNK; y--) if (at(bx, y, bz) != Part.NONE) return y;
        return -SUNK - 1;
    }

    /** How the ground of column (bx, bz) moved: up (positive) or down, blocks. */
    public int shift(int bx, int bz) {
        double dx = bx + 0.5 - x, dz = bz + 0.5 - z, u = dx * dirX + dz * dirZ, v = Math.abs(dz * dirX - dx * dirZ), len = furrow();
        double rough = (hash(bx, 0, bz) & 255) / 255.0;
        if (u > 0) {
            // pushed up in front of it, in a bow
            double d = Math.sqrt(u * u + v * v) - r;
            if (d < -1 || d > 2.4) return 0;
            return d < 0.9 ? (rough < 0.55 ? 2 : 1) : rough < 0.7 ? 1 : 0;
        }
        double t = -u / len;
        if (t > 1) return 0;
        double half = r * 0.72 * (1 - 0.65 * t) + 0.5 * Math.sin(u * 0.8 + (seed & 15));
        if (v < half) return t < 0.6 && v < half - 1 ? -DEEP : -1;
        return v < half + 1.6 && rough < 0.75 - 0.5 * t ? 1 : 0;
    }

    /** Whether column (bx, bz) is within {@code more} blocks of anything it is or moved. */
    public boolean near(int bx, int bz, int more) {
        double dx = bx + 0.5 - x, dz = bz + 0.5 - z, u = dx * dirX + dz * dirZ, v = Math.abs(dz * dirX - dx * dirZ);
        return u < r * 1.7 + more && u > -furrow() - more && v < r * 1.5 + more;
    }

    /** A steady random number for one block of it. */
    public long hash(int bx, int y, int bz) {
        long h = seed ^ bx * 0x9E3779B97F4A7C15L ^ bz * 0xC2B2AE3D27D4EB4FL ^ y * 0x165667B19E3779F9L;
        h = (h ^ (h >>> 33)) * 0xFF51AFD7ED558CCDL;
        h = (h ^ (h >>> 33)) * 0xC4CEB9FE1A85EC53L;
        return h ^ (h >>> 33);
    }
}
