package io.github.rowena151.endoverhaul.dungeon;

/**
 * The lie of each arena's floor (Rowen's cyclic order, 2026-12-22: ground of its own, so that each is fought differently): how far
 * the floor stands over or under the core's own level at a column. Everything is walkable: no two neighbouring columns differ by
 * more than one, but for the Lantern Crypt's graves, which are walled and stepped at one end. The core, the vault, the way in
 * and the rim stay level. Pure: no Minecraft types.
 */
public final class ArenaGround {
    private ArenaGround() {}

    /** A seeded number in [0, 1) by salt. */
    @FunctionalInterface
    public interface Rand {
        double at(int salt);
    }

    /** The arena round a column: {@code bx, bz} the unit away from the way in, {@code vx, vz} the vault, {@code gx, gz} the way in. */
    public record Lay(double bx, double bz, int vx, int vz, int gx, int gz, int most, Rand rand) {}

    /** How far out the rim's level ground begins. */
    private static final double RIM = 10.2;

    /** The floor's height over the core's own floor at (x, z), blocks: 0 level, under 0 sunk. */
    public static int at(ArenaStyle style, int x, int z, Lay l) {
        int h = cut(style, x, z, l);
        if (h == 0 || style == ArenaStyle.LANTERN_CRYPT) return h;
        return eased((i, j) -> cut(style, i, j, l), x, z);
    }

    /** The height {@code cut} gives at (x, z), at most 3 either way, brought down until no step beside it is more than a block; between a rise and a hollow lies level ground. */
    public static int eased(java.util.function.IntBinaryOperator cut, int x, int z) {
        int h = cut.applyAsInt(x, z), side = Integer.signum(h), far = Math.abs(h);
        for (int dx = -3; dx <= 3; dx++)
            for (int dz = -3; dz <= 3; dz++) {
                int k = Math.abs(dx) + Math.abs(dz);
                if (k == 0 || k > far) continue;
                int there = cut.applyAsInt(x + dx, z + dz) * side;
                far = Math.min(far, side > 0 && there < 0 ? k - 1 : Math.max(0, there) + k);
            }
        return side * far;
    }

    /** {@link #at} before its steps are eased. */
    private static int cut(ArenaStyle style, int x, int z, Lay l) {
        double d = Math.hypot(x, z);
        if (d < 4 && Math.hypot(x - l.vx, z - l.vz) > 3 || d > 14) return 0;
        double along = x * l.bx + z * l.bz, across = -x * l.bz + z * l.bx;
        int h = raw(style, x, z, d, along, across, l);
        if (h == 0) return 0;
        // level round the core, the vault and the way in, and out at the rim, coming down to them a step at a time
        double free = Math.min(l.most, Math.min(d - 3, Math.hypot(x - l.vx, z - l.vz) - 1.2));
        double len = Math.max(1, Math.hypot(l.gx, l.gz));
        if (x * l.gx + z * l.gz > 0) free = Math.min(free, Math.abs(-x * l.gz + z * l.gx) / len - 1.3);
        // the trunk's wall holds its rings up; the cistern keeps a kerb between its channel and the well
        if (style != ArenaStyle.HOLLOW_PITH) free = Math.min(free, (style == ArenaStyle.DROWNED_CISTERN ? RIM - 1 : RIM) - d);
        int most = Math.max(0, (int) Math.floor(free));
        return h > 0 ? Math.min(h, most) : -Math.min(-h, most);
    }

    private static int raw(ArenaStyle style, int x, int z, double d, double along, double across, Lay l) {
        Rand r = l.rand;
        double back = Math.atan2(l.bz, l.bx);
        return switch (style) {
            // a ruin's floor slumped to one side of the way in and heaved to the other
            case WAYFARER -> {
                double a = back + (r.at(4000) < 0.5 ? 1 : -1) * Math.PI / 2 + (r.at(4001) - 0.5) * 0.7, c = a + Math.PI + (r.at(4002) - 0.5) * 0.7;
                yield mound(x, z, 6 * Math.cos(a), 6 * Math.sin(a), 4.6, 2) - mound(x, z, 6 * Math.cos(c), 6 * Math.sin(c), 4.6, 2);
            }
            // four casting plates with lanes between: fought corner to corner
            case CHAIN_FORGE -> {
                double in = Math.min(Math.min(Math.abs(x), Math.abs(z)) - 1.5, 8.5 - Math.max(Math.abs(x), Math.abs(z)));
                yield clamp((int) Math.floor(in), 2);
            }
            // a valley between two ridges of crystal: they come down at you from both sides
            case CHIME_WARREN -> clamp((int) Math.floor((Math.abs(across) - 3 + 0.8 * Math.sin(along * 0.9 + across)) * 0.9), 3);
            // a drained stepwell: the core on its island, the fight down on the wet stone round it
            case DROWNED_CISTERN -> -2;
            // the sea bed's troughs run across the arena, deep enough to keep a gust off
            case DROWNED_CURTAIN -> -clamp((int) Math.round(1.3 - 1.7 * Math.cos((along + 0.7 * Math.sin(across * 0.5)) * Math.PI * 2 / 7)), 2);
            // the falling tower cracked the floor from side to side
            case FALLEN_SPIRE -> {
                double lean = r.at(4010) < 0.5 ? 0.35 : -0.35, off = Math.abs(along + 5 + across * lean + 0.8 * Math.sin(across * 0.9)), far = Math.abs(along - 6.5 - across * lean);
                yield -Math.max(clamp((int) Math.floor(4 - off), 3), clamp((int) Math.floor(3 - far), 2));
            }
            // combs of every height
            case HIVE_SPIRE -> {
                double best = 1e9, next = 1e9;
                int cell = 0;
                int j0 = (int) Math.floor(z / 5.2), i0 = (int) Math.floor(x / 6.0);
                for (int j = j0 - 1; j <= j0 + 2; j++)
                    for (int i = i0 - 1; i <= i0 + 2; i++) {
                        double c = Math.hypot(x - (i + (Math.floorMod(j, 2) == 0 ? 0 : 0.5)) * 6.0, z - j * 5.2);
                        if (c < best) {
                            next = best;
                            best = c;
                            cell = (int) (r.at(4020 + i * 31 + j * 17) * 3);
                        } else next = Math.min(next, c);
                    }
                yield clamp((int) Math.ceil(next - best), cell); // a comb steps down to its wax
            }
            // the tree's rings, each higher than the last: a bowl, with the creatures over you
            case HOLLOW_PITH -> clamp((int) Math.floor((d - 3.4) / 2.1), 3);
            // open graves in rows, a step at the foot of each
            case LANTERN_CRYPT -> {
                double u = Math.abs(across) - 4, v = Math.floorMod((int) Math.floor(along + 50), 6);
                boolean row = u >= 0 && u < 2 || u >= 3.4 && u < 5.4;
                yield !row || v > 3 ? 0 : v == 0 ? -1 : -2;
            }
            // the road on its bank, a ditch down either side
            case LONG_ROAD -> -clamp((int) Math.floor(Math.abs(across) - 2.6), 2);
            // young caps swelling up under the floor
            case SPOREHALL -> {
                int h = 0;
                for (int i = 0; i < 5; i++) {
                    double a = back + 0.45 + i * Math.PI * 2 / 5 + r.at(4040 + i) * 0.4;
                    h = Math.max(h, mound(x, z, 6.6 * Math.cos(a), 6.6 * Math.sin(a), 3.7, 2));
                }
                yield h;
            }
            // one half of the hall has gone down, a shelf at a time
            case SUNKEN_RELIQUARY -> -clamp((int) Math.floor((across * (r.at(4050) < 0.5 ? 1 : -1) - 1.2) / 1.7), 3);
            // holes where the ground was torn up to hang overhead, and the heaps it dropped
            case UPTURNED -> {
                int h = 0;
                for (int i = 0; i < 4; i++) {
                    double a = back + Math.PI / 4 + i * Math.PI / 2 + (r.at(4060 + i) - 0.5) * 0.5;
                    int m = mound(x, z, 6.6 * Math.cos(a), 6.6 * Math.sin(a), 3.9, i % 2 == 0 ? 3 : 2);
                    if (m > Math.abs(h)) h = i % 2 == 0 ? -m : m;
                }
                yield h;
            }
        };
    }

    private static int clamp(int h, int most) {
        return Math.max(0, Math.min(most, h));
    }

    /** A round heap at (cx, cz), {@code reach} across from its middle to its foot, a step a block, at most {@code high}. */
    private static int mound(int x, int z, double cx, double cz, double reach, int high) {
        return clamp((int) Math.floor(reach - Math.hypot(x - cx, z - cz)), high);
    }
}
