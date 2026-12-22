package io.github.rowena151.endoverhaul.stray;

import io.github.rowena151.endoverhaul.dungeon.ArenaGround;
import java.util.SplittableRandom;

/**
 * The lie of a Strayed Hall's arena floor: each cave's own, so that no two halls are fought alike. How far the floor stands over or
 * under the core's level at a column, in steps of one block. The core, the vault, the way in and the doors' own ground stay
 * level. Pure: no Minecraft types.
 */
public final class StrayGround {
    private StrayGround() {}

    /** What a cave's floor became when it was torn out. */
    public enum Lie {
        /** Weeping Grotto: rimstone, basins the drip wore down, each inside its raised lip. */
        BASINS,
        /** Crystal Hollow: a cracked geode, its plates tilted every way. */
        PLATES,
        /** Lantern Hollow: one great root that winds round the hall under the floor. */
        ROOT,
        /** Heart Hollow: the four chambers of a heart, sunk between the walls that cross it. */
        CHAMBERS,
        /** Deep Breach: torn right across, one side heaved over the other. */
        TEAR
    }

    /** Level ground kept inside the rim, where the pillars and doors stand. */
    private static final double RIM = 3.4;

    /** The floor's height at (x, z) from the arena's middle; {@code r} its radius, {@code most} the most it may rise or sink. */
    public static int at(Lie lie, int x, int z, int r, int most, long seed) {
        return Math.hypot(x, z) > r ? 0 : ArenaGround.eased((i, j) -> cut(lie, i, j, r, most, seed), x, z);
    }

    private static int cut(Lie lie, int x, int z, int r, int most, long seed) {
        double d = Math.hypot(x, z);
        // coming to level a step at a time: round the core, the rim, the vault in line behind it, the way in, and before the side doors
        double free = Math.min(d - 2, r - RIM - d + 1);
        free = Math.min(free, Math.hypot(x, z - (r - 5)) - 1.8);
        if (z < 0) free = Math.min(free, Math.abs(x) - 0.8);
        if (Math.abs(x) > r - 6) free = Math.min(free, Math.abs(z) - 1);
        int cap = Math.max(0, Math.min(most, (int) Math.floor(free))), h = raw(lie, x, z, d, r, seed);
        return Math.max(-cap, Math.min(cap, h));
    }

    private static int raw(Lie lie, int x, int z, double d, int r, long seed) {
        double turn = roll(seed, 1), mid = r * 0.52;
        return switch (lie) {
            case BASINS -> {
                int h = 0;
                for (int i = 0; i < 4; i++) {
                    double a = (i + 0.5 + (roll(seed, 10 + i) - 0.5) * 0.4) * Math.PI / 2, wide = r * (0.23 + 0.05 * roll(seed, 20 + i));
                    double in = wide - Math.hypot(x - mid * Math.cos(a), z - mid * Math.sin(a));
                    if (in > 0.6) yield -Math.min(3, (int) Math.ceil(in - 0.6));
                    if (in > -2) h = 1;
                }
                yield h;
            }
            case PLATES -> {
                double best = 1e9;
                int h = 0;
                for (int i = 0; i < 9; i++) {
                    double a = (i + roll(seed, 30 + i) * 0.7) * Math.PI * 2 / 9, out = r * (i % 2 == 0 ? 0.4 : 0.68);
                    double cx = out * Math.cos(a), cz = out * Math.sin(a), q = Math.hypot(x - cx, z - cz);
                    if (q >= best) continue;
                    best = q;
                    double way = roll(seed, 40 + i) * Math.PI * 2;
                    h = (int) Math.round(1 + ((x - cx) * Math.cos(way) + (z - cz) * Math.sin(way)) * 0.8);
                }
                yield Math.max(-1, Math.min(3, h));
            }
            case ROOT -> {
                // it comes in at the rim and winds inward once round, thinner as it goes
                double a = Math.atan2(z, x) - turn * Math.PI * 2, round = (a / (Math.PI * 2) % 1 + 1) % 1;
                double off = Math.min(Math.abs(d - r * (0.75 - 0.4 * round)), round < 0.12 ? Math.abs(d - r * (0.35 - 0.4 * round)) : 1e9);
                yield Math.max(0, (int) Math.ceil(3 - 0.8 * round - off));
            }
            case CHAMBERS -> {
                double wall = Math.min(Math.abs(x), Math.abs(z)) - 1.3;
                yield wall <= 0 ? 0 : -Math.min(3, (int) Math.ceil(wall));
            }
            case TEAR -> {
                double a = (0.25 + 0.12 * (turn - 0.5)) * Math.PI * (roll(seed, 2) < 0.5 ? 1 : 3);
                double over = x * Math.cos(a) + z * Math.sin(a), along = z * Math.cos(a) - x * Math.sin(a);
                double from = over - 1.2 * Math.sin(along * 0.7 + turn * 6);
                yield Math.abs(from) < 1.9 ? -3 : from > 0 ? Math.min(3, (int) Math.ceil((from - 1.9) / 1.4)) : 0;
            }
        };
    }

    private static double roll(long seed, int salt) {
        return new SplittableRandom(seed * 31 + salt * 0x9E3779B97F4A7C15L).nextDouble();
    }
}
