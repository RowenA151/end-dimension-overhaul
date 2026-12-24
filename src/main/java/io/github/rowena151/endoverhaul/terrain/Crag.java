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
    /** What it carries: chorus still growing on it, a corner of a hall of the First, its door still in it, or a split heart of Hoard Crystal. */
    public enum Kind { WILD, RUIN, SPLIT }

    /** What a block of it is made of. */
    public enum Part { NONE, ROCK, SEAM, TURF, BRICK, TRIM, CRYSTAL }

    /** How deep its foot lies under the ground, and how deep it ploughed. */
    public static final int SUNK = 3, DEEP = 2;
    /** Half the split's width, and how thick the crystal lies along it. */
    private static final double SLIT = 1.05, LINING = 1.1;

    /** The flat faces it broke along, and how thick its layers are. */
    private static final int FACES = 7;
    private static final double LAYER = 2.8;

    /** How far its broken side stands from its middle in the direction {@code t}, in radii: flat faces with corners between them, each layer broken back a little further or less far than the next. */
    private double broken(double t, int layer) {
        double least = 1.28, near = kind == Kind.RUIN ? 0.94 : 0.8; // a hall's corner needs its floor
        for (int i = 0; i < FACES; i++) {
            long h = hash(i, 71, 3);
            double c = Math.cos(t - (i + 0.3 * ((h & 255) / 127.5 - 1)) * Math.PI * 2 / FACES);
            if (c > 0.2) least = Math.min(least, (near + 0.3 * ((h >>> 8 & 255) / 255.0) + (kind == Kind.RUIN ? 0 : 0.1) * ((hash(i, 72, layer) & 255) / 255.0 - 0.5)) / c);
        }
        return least;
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
        Part part = whole(bx, y, bz);
        // a hall's walls look to their own footing
        if (part == Part.NONE || y <= 0 || kind == Kind.RUIN && under(bx, y, bz) <= 0) return part;
        // no block of a broken corner that nothing under it or further in holds
        return whole(bx, y - 1, bz) != Part.NONE || whole(bx + (bx + 0.5 < x ? 1 : -1), y, bz) != Part.NONE || whole(bx, y, bz + (bz + 0.5 < z ? 1 : -1)) != Part.NONE ? part : Part.NONE;
    }

    /** How deep the block lies under its old top. */
    private double under(int bx, int y, int bz) {
        return rise() - ((bx + 0.5 - x) * dirX + (bz + 0.5 - z) * dirZ) * Math.sin(tilt) - (y + 0.5 - r * 0.3) * Math.cos(tilt);
    }

    private Part whole(int bx, int y, int bz) {
        double dx = bx + 0.5 - x, dz = bz + 0.5 - z, u = dx * dirX + dz * dirZ, v = dz * dirX - dx * dirZ, w = y + 0.5 - r * 0.3;
        if (y < -SUNK || Math.abs(u) > r * 1.7 || Math.abs(v) > r * 1.5) return Part.NONE;
        // turned back upright
        double c = Math.cos(tilt), s = Math.sin(tilt), u2 = u * c - w * s, under = under(bx, y, bz);
        if (kind == Kind.RUIN && under <= 0) {
            return hall(bx, y, bz, u, v);
        }
        if (under <= 0) return Part.NONE;
        double deep = under / (r * 1.75);
        if (deep >= 1) return Part.NONE;
        int layer = (int) (under / LAYER);
        double edge = r * broken(Math.atan2(v, u2), layer) * Math.sqrt(1 - Math.pow(deep, 1.5));
        if (u2 * u2 + v * v >= edge * edge) return Part.NONE;
        if (kind == Kind.SPLIT && y >= 0) {
            double off = Math.abs(v - 0.7 * Math.sin(u * 0.55 + (seed & 7)));
            if (off < SLIT) return Part.NONE;
            if (off < SLIT + LINING && y < r * 0.9 && (hash(bx, y, bz) & 7) < 3) return Part.CRYSTAL;
        }
        // its layers slant with it, and the ground that was its top still lies on the higher end
        if (kind == Kind.WILD && under < 1.1 && (u2 < 0 || (hash(bx, y, bz) & 3) == 0)) return Part.TURF;
        if (layer > 0 && under - layer * LAYER < 0.8) return Part.SEAM;
        if (kind != Kind.RUIN || under >= 1.1) return Part.ROCK;
        // its floor, the way out of the door laid darker
        if (Math.abs(v - door()) < 1 && u > wall() - 0.95) return Part.TRIM;
        return (hash(bx, y, bz) & 3) != 0 ? Part.BRICK : Part.ROCK;
    }

    private double door() {
        return -r * 0.2;
    }

    /** How far along its way ({@code u}) the hall's wall stands. */
    public double wall() {
        return Math.sin(tilt) * rise() - Math.cos(tilt) * r * 0.15;
    }

    /**
     * The corner of a hall that came down with it: a wall across the old top with a door in it, broken lower past it, and a stub of
     * the wall it met, running forward from their corner. The ground tipped under it, but it stands plumb: a wall of blocks that
     * leaned with the ground would lose its footing a few courses up.
     */
    private Part hall(int bx, int y, int bz, double u, double v) {
        double line = wall(), h = y + 0.5 - r * 0.3 - (rise() - line * Math.sin(tilt)) / Math.cos(tilt);
        double from = Math.abs(v - door()), rough = 0.7 * Math.sin(v * 1.7 + u * 1.3 + (seed & 7)), corner = r * 0.85 - 1.9;
        boolean wall = Math.abs(u - line) < 0.95 && Math.abs(v) < r * 0.85;
        if (wall && from < 1) return h > 2.9 && h < 4.2 && jamb(line, -1, y) && jamb(line, 1, y) ? Part.TRIM : Part.NONE;
        if (!wall && !(v > corner && v < r * 0.85 && u > line && u < line + r * 0.95)) return Part.NONE;
        double high = !wall ? r * 0.75 * (1 - (u - line) / r) + rough : from < 1.95 ? 4.2 : Math.max(r * (1.15 - 0.6 * (from - 1.95) / (r * 0.4)), v > corner ? r * 0.75 : 0) + rough;
        return h < high && at(bx, y - 1, bz) != Part.NONE ? wall && from < 1.95 ? Part.TRIM : Part.BRICK : Part.NONE;
    }

    /** Whether the door's jamb on side {@code s} still stands at height {@code y}, to carry the lintel. */
    private boolean jamb(double line, int s, int y) {
        double v = door() + s * 1.8; // far enough that no rounding lands in the opening
        return at((int) Math.floor(x + line * dirX - v * dirZ), y, (int) Math.floor(z + line * dirZ + v * dirX)) != Part.NONE;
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
