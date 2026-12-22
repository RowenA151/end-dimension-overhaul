package io.github.rowena151.endoverhaul.domain;

import java.util.ArrayList;
import java.util.List;

/**
 * The breath storm over a living domain as bodies of cloud, pure (no Minecraft types): the deck is a fixed number of
 * storm cells, each a stack of chunky boxes. Every cell is seeded at the domain's rim, drifts in toward the centre on
 * a slight spiral, grows as it goes and thins to nothing at the eye over the Eyrie, then is seeded again at the rim
 * somewhere else. Where a cell is depends only on the world's time, so the sky is the same after a rejoin and for
 * every player.
 */
public final class BreathDeck {
    private BreathDeck() {}

    /**
     * The deck's numbers (config {@code domain.deck*}).
     *
     * @param spacing  blocks between storm cells in a full storm (their count is the domain's area over spacing²)
     * @param maxCells most cells over one domain
     * @param cycle    ticks a cell takes from the rim to the eye (each cell's own is within a fifth of it)
     * @param curve    1 = the same speed all the way in; below 1 a cell speeds up as it nears the eye
     * @param spiral   sideways speed as a share of the inward speed
     * @param eye      radius of the clear eye at the centre, blocks
     * @param eyeFade  a cell thins out over this many blocks before the eye
     * @param rimFade  a cell gathers over this many blocks in from the rim
     * @param calm     the storm's strength at the lowest tide (0 = clear sky, 1 = always a full storm)
     * @param swirlCore inside this radius the spiral's turning rate stops growing (blocks): without it a cell circling
     *                 in toward the centre would whip round faster and faster
     */
    public record Params(double spacing, int maxCells, double cycle, double curve, double spiral, double eye, double eyeFade, double rimFade, double calm,
            double swirlCore) {
        // Slow (three days rim to centre), an even inward speed, no clear eye (it read as a black hole from below).
        public static final Params DEFAULT = new Params(56, 80000, 72000, 1.0, 0.35, 0, 30, 110, 0.25, 220);
    }

    /** How many storm cells hang over a domain of this radius. */
    public static int cells(double radius, Params p) {
        double s = Math.max(8, p.spacing());
        return (int) Math.max(0, Math.min(p.maxCells(), Math.round(Math.PI * radius * radius / (s * s))));
    }

    /** The storm's strength (0..1) for a tide of {@code tide} (0 lowest, 1 highest): never below the calm floor. */
    public static double strength(double tide, Params p) {
        double c = clamp(p.calm());
        return c + (1 - c) * clamp(tide);
    }

    /**
     * A storm cell at one moment: where it is from the domain's centre (blocks), how far through its life (0 at the
     * rim, 1 at the eye), how much of it is there (0..1: gathering at the rim, thinning at the eye, and fewer cells in
     * calm air) and the seed of its shape for this trip.
     */
    public record Cell(double x, double z, double life, double weight, long shape) {
        public double distance() {
            return Math.hypot(x, z);
        }
    }

    /**
     * Cell {@code index} of the domain seeded {@code seed}, at world time {@code time} (ticks, fractions welcome). Each
     * cell keeps to its own lane: it sets out from the rim at its index's share of the full turn (give or take most of a
     * lane, a new jitter every trip), so cells near a given bearing are a run of indices ({@link #lanes}).
     */
    public static Cell cell(long seed, int index, double time, double radius, double strength, Params p) {
        long id = mix(seed, index);
        double turns = turns(id, time, p);
        double trip = Math.floor(turns), life = turns - trip;
        long shape = mix(id, (long) trip);
        double r = radiusAt(life, radius, p);
        double eye = Math.min(Math.max(0, p.eye()), radius);
        int count = Math.max(1, cells(radius, p));
        // A constant pitch out in the domain (sideways speed a fixed share of the inward speed: a logarithmic spiral),
        // capped near the centre so the turn never speeds up past what it is at the swirl core.
        double angle = (index + 0.5 + 0.8 * (unit(shape, 3) - 0.5)) / count * Math.PI * 2 + twist(r, radius, p);
        double weight = smooth((radius - r) / Math.max(1, p.rimFade())) * smooth((r - eye) / Math.max(1, p.eyeFade()))
                * clamp((0.04 + 0.96 * clamp(strength) - unit(id, 4) * 0.92) / 0.08); // calm air: a sparse sky of scattered cells
        return new Cell(Math.cos(angle) * r, Math.sin(angle) * r, life, weight, shape);
    }

    /** Where cell {@code index} is from the centre now, without the rest of {@link #cell} (a cheap first check). */
    public static double distance(long seed, int index, double time, double radius, Params p) {
        double turns = turns(mix(seed, index), time, p);
        return radiusAt(turns - Math.floor(turns), radius, p);
    }

    /** How far through its life (0 rim .. 1 eye) cell {@code index} is now: {@link #distance} before the curve, a few multiplies. */
    public static double life(long seed, int index, double time, Params p) {
        double turns = turns(mix(seed, index), time, p);
        return turns - Math.floor(turns);
    }

    /**
     * 0..1: how much of cell {@code index} is kept {@code r} from the centre so that the deck there is at most {@code most}
     * times as crowded as the domain's mean. Every cell runs in to the centre, so without this they crowd to ten and more
     * times the mean over the Eyrie, where the drawn boxes ran out a hundred blocks from the eye: a storm's sky was a
     * patch overhead. The ones left out thin away one by one as they come in, the same ones for every player.
     */
    public static double uncrowd(long seed, int index, double r, double radius, double most) {
        double crowd = radius / (2 * Math.max(1, r)); // cells per ring are even in r, a ring's area grows with it
        if (crowd <= most) return 1;
        return clamp((most / crowd * 1.08 - unit(mix(seed, index), 6)) / 0.08);
    }

    /**
     * The lives {lo, hi} at which a cell is between {@code r - reach} and {@code r + reach} from the centre (the inverse of
     * {@link #radiusAt}, which falls as life grows): a cell whose {@link #life} is outside it is out of reach, so a build
     * can pass it over without working out where it is.
     */
    public static double[] lifeWindow(double r, double reach, double radius, Params p) {
        return new double[] {lifeAt(Math.min(radius, r + reach), radius, p), lifeAt(r - reach, radius, p)};
    }

    /** The life at which a cell is {@code r} from the centre (1 at the eye or inside it, 0 at the rim or beyond). */
    public static double lifeAt(double r, double radius, Params p) {
        double eye = Math.min(Math.max(0, p.eye()), radius);
        if (radius - eye < 1.0E-9 || r <= eye) return 1;
        if (r >= radius) return 0;
        return 1 - Math.pow((r - eye) / (radius - eye), 1 / Math.max(0.05, p.curve()));
    }

    private static double turns(long id, double time, Params p) {
        double period = Math.max(20, p.cycle()) * (0.8 + 0.4 * unit(id, 1));
        return time / period + unit(id, 2);
    }

    /**
     * The cells that may be within {@code reach} blocks of a point {@code r} from the centre at bearing {@code bearing}
     * (radians, as atan2(z, x)): a run of lanes {from, to} (to may pass the count: take indices modulo it), or every
     * cell when the point is near the centre.
     */
    public static int[] lanes(double r, double bearing, double reach, double radius, Params p) {
        int count = cells(radius, p);
        double lo = Math.max(1, r - reach), hi = Math.min(radius, r + reach);
        if (count <= 0 || r - reach < Math.max(1, p.eye())) return new int[] {0, count - 1};
        double half = Math.asin(Math.min(1, reach / r));
        double s1 = twist(lo, radius, p), s2 = twist(Math.max(lo, hi), radius, p);
        double from = bearing - half - Math.max(s1, s2), to = bearing + half - Math.min(s1, s2);
        double per = count / (Math.PI * 2);
        int a = (int) Math.floor(from * per) - 1, b = (int) Math.ceil(to * per) + 1;
        if (b - a + 1 >= count) return new int[] {0, count - 1};
        int start = Math.floorMod(a, count);
        return new int[] {start, start + (b - a)};
    }

    /**
     * How far round (radians) the spiral has carried a cell from the rim by the time it is {@code r} from the centre:
     * the integral of spiral / max(r, swirlCore) from r out to the rim, so its turning rate (at an even inward speed)
     * never passes spiral x inward speed / swirlCore.
     */
    public static double twist(double r, double radius, Params p) {
        double rc = Math.max(1, p.swirlCore()), outer = Math.max(1, radius), x = Math.max(1, Math.min(r, outer));
        if (outer <= rc) return p.spiral() * (outer - x) / rc;
        if (x >= rc) return p.spiral() * Math.log(outer / x);
        return p.spiral() * (Math.log(outer / rc) + (rc - x) / rc);
    }

    /** Distance from the centre at {@code life} (0 rim .. 1 eye). */
    public static double radiusAt(double life, double radius, Params p) {
        double eye = Math.min(Math.max(0, p.eye()), radius);
        return eye + (radius - eye) * Math.pow(1 - clamp(life), Math.max(0.05, p.curve()));
    }

    /**
     * The deck's drift at a point (x, z from the centre), blocks a tick: inward plus the spiral's sideways share, for a
     * cell of the mean cycle. Zero at the centre and beyond the rim.
     */
    public static double[] drift(double x, double z, double radius, Params p) {
        double r = Math.hypot(x, z), eye = Math.min(Math.max(0, p.eye()), radius);
        if (r < 1.0E-6 || r >= radius || radius - eye < 1.0E-6) return new double[] {0, 0};
        double c = Math.max(0.05, p.curve());
        double u = Math.max(1.0E-3, (r - eye) / (radius - eye));
        double inward = c * (radius - eye) * Math.pow(u, (c - 1) / c) / Math.max(20, p.cycle());
        double side = inward * p.spiral() * Math.min(1, r / Math.max(1, p.swirlCore()));
        double nx = x / r, nz = z / r;
        // Inward along -n; the angle grows as the cell comes in, which is +(-nz, nx).
        return new double[] {-nx * inward - nz * side, -nz * inward + nx * side};
    }

    /**
     * One box of a cell: its centre (x, z from the cell's centre), its bottom ({@code y} from the deck's height) and
     * its size; cores are the solid body, the rest thin wisps round the edge; {@code shade} varies box to box.
     */
    public record Box(double x, double y, double z, double sx, double sy, double sz, boolean core, float shade) {}

    /**
     * The boxes of a cell: flat slabs for its base, lumps on them, a tower over the thickest part in a strong storm,
     * and wisps at the fringe. {@code grow} (0..1) is how far it has gathered: a young cell is small and flat.
     */
    public static List<Box> shape(long seed, double grow, double strength) {
        List<Box> out = new ArrayList<>(14);
        double g = clamp(grow), st = clamp(strength), size = 0.5 + 0.5 * g;
        int k = 0;
        int slabs = 2 + (int) (unit(seed, 10) * 2);
        for (int j = 0; j < slabs; j++, k += 8) {
            out.add(new Box((unit(seed, 20 + k) - 0.5) * 34 * size, Math.round((unit(seed, 21 + k) - 0.5) * 4), (unit(seed, 22 + k) - 0.5) * 34 * size,
                    even((30 + 30 * unit(seed, 23 + k)) * size), even(4 + 4 * unit(seed, 24 + k) * size), even((30 + 30 * unit(seed, 25 + k)) * size),
                    true, (float) unit(seed, 26 + k)));
        }
        int lumps = (int) Math.round((3 + (int) (unit(seed, 11) * 3)) * (0.4 + 0.6 * st));
        for (int j = 0; j < lumps; j++, k += 8) {
            out.add(new Box((unit(seed, 20 + k) - 0.5) * 44 * size, 2 + Math.round(unit(seed, 21 + k) * 4 * size), (unit(seed, 22 + k) - 0.5) * 44 * size,
                    even((14 + 18 * unit(seed, 23 + k)) * size), even((6 + 10 * unit(seed, 24 + k)) * size * (0.6 + 0.6 * st)), even((14 + 18 * unit(seed, 25 + k)) * size),
                    true, (float) unit(seed, 26 + k)));
        }
        if (st * g > 0.4) {
            int floors = 1 + (int) (unit(seed, 12) * 2.99 * st);
            double tx = (unit(seed, 13) - 0.5) * 20 * size, tz = (unit(seed, 14) - 0.5) * 20 * size, y = 6 * size;
            for (int j = 0; j < floors; j++, k += 8) {
                double h = even((10 + 14 * unit(seed, 24 + k)) * st * (0.5 + g));
                out.add(new Box(tx + (unit(seed, 20 + k) - 0.5) * 8, Math.round(y), tz + (unit(seed, 22 + k) - 0.5) * 8,
                        even((22 - 5 * j + 8 * unit(seed, 23 + k)) * size), h, even((22 - 5 * j + 8 * unit(seed, 25 + k)) * size), true, (float) unit(seed, 26 + k)));
                y += h * 0.8;
            }
        }
        int wisps = 3 + (int) (unit(seed, 15) * 3);
        for (int j = 0; j < wisps; j++, k += 8) {
            double a = unit(seed, 20 + k) * Math.PI * 2, d = (26 + 22 * unit(seed, 21 + k)) * size;
            out.add(new Box(Math.cos(a) * d, Math.round((unit(seed, 22 + k) - 0.5) * 6), Math.sin(a) * d,
                    even((8 + 16 * unit(seed, 23 + k)) * size), 2, even((8 + 16 * unit(seed, 25 + k)) * size), false, (float) unit(seed, 26 + k)));
        }
        return out;
    }

    /**
     * One soft puff of a cell (drawn as a soft-edged sprite): its centre (x, z from the cell's centre, {@code y} from the
     * deck's height), its radius, whether it is part of the body (else a thin fringe puff), a 0..1 shade that varies
     * puff to puff, how much wider than tall it is ({@code stretch}: flat base puffs, round lumps, tall tower puffs, long
     * thin wisps) and whether it stands above the cell's top sheet ({@code upper}: lumps and towers poking through).
     */
    public record Puff(double x, double y, double z, double r, boolean core, float shade, double stretch, boolean upper) {}

    /** Height of a cell's top sheet over the deck's height (blocks, at full size): the base and the lumps' tops merge into it. */
    public static final double SHEET_Y = 10.0;

    /**
     * The flat top of a cell's base, seen from above as one cloud deck (cells overlap at their sheets' edges) and from
     * below as its dark ceiling: centre (x, z from the cell's centre), {@code y} from the deck's height, half-width, a
     * turn (radians) and how much is there (0..1: thin in calm air, a dense sheet in a storm).
     */
    public record Sheet(double x, double y, double z, double half, double turn, double density) {}

    /** The top sheets of a cell: one broad sheet and, in a stronger storm, a second offset one so the deck's edge is ragged. */
    public static List<Sheet> sheets(long seed, double grow, double strength) {
        double g = clamp(grow), st = clamp(strength), size = (0.5 + 0.5 * g) * (0.65 + 0.35 * st);
        List<Sheet> out = new ArrayList<>(2);
        double d = (0.2 + 0.8 * st) * g;
        out.add(new Sheet((unit(seed, 60) - 0.5) * 10 * size, SHEET_Y * size, (unit(seed, 61) - 0.5) * 10 * size, (30 + 12 * unit(seed, 62)) * size,
                unit(seed, 63) * Math.PI * 2, d));
        if (st > 0.5) {
            double a = unit(seed, 64) * Math.PI * 2;
            out.add(new Sheet(Math.cos(a) * 18 * size, SHEET_Y * size + 1, Math.sin(a) * 18 * size, (18 + 10 * unit(seed, 65)) * size,
                    unit(seed, 66) * Math.PI * 2, d * clamp((st - 0.5) / 0.3)));
        }
        return out;
    }

    /**
     * The puffs of a cell, in layers: a wide flat base of overlapping, flattened puffs (its tops merge into the cell's
     * sheet), rounded lumps heaped on it, a rising tower of stacked puffs over the thickest part in a strong storm, and
     * small thin wisps round the fringe. Sizes and shapes vary; {@code grow} (0..1) is how far the cell has gathered (a
     * young cell is small and flat); calm air thins the base.
     */
    public static List<Puff> puffs(long seed, double grow, double strength) {
        return puffs(seed, grow, strength, 0.4);
    }

    /**
     * As {@link #puffs(long, double, double)}, with {@code towerShare} the share of cells that raise a tower in a full
     * storm (the rest stay a flat-topped deck, so the towers stand out of it).
     */
    public static List<Puff> puffs(long seed, double grow, double strength, double towerShare) {
        List<Puff> out = new ArrayList<>(28);
        // Calm air's cells are smaller as well as fewer.
        double g = clamp(grow), st = clamp(strength), size = (0.5 + 0.5 * g) * (0.65 + 0.35 * st);
        int k = 0;
        int base = (int) Math.round((8 + (int) (unit(seed, 30) * 5)) * (0.6 + 0.4 * st));
        for (int j = 0; j < base; j++, k += 6) {
            double a = unit(seed, 40 + k) * Math.PI * 2, d = Math.sqrt(unit(seed, 41 + k)) * 24 * size;
            out.add(new Puff(Math.cos(a) * d, unit(seed, 42 + k) * 3, Math.sin(a) * d, (9 + 7 * unit(seed, 43 + k)) * size, true, (float) unit(seed, 44 + k),
                    1.3 + 0.8 * unit(seed, 45 + k), false));
        }
        int lumps = (int) Math.round((4 + (int) (unit(seed, 31) * 4)) * (0.35 + 0.65 * st));
        for (int j = 0; j < lumps; j++, k += 6) {
            double a = unit(seed, 40 + k) * Math.PI * 2, d = Math.sqrt(unit(seed, 41 + k)) * 16 * size;
            double y = (5 + 5 * unit(seed, 42 + k)) * size * (0.5 + 0.5 * st);
            out.add(new Puff(Math.cos(a) * d, y, Math.sin(a) * d, (7 + 6 * unit(seed, 43 + k)) * size, true, (float) unit(seed, 44 + k),
                    1.0 + 0.4 * unit(seed, 45 + k), y > SHEET_Y * size));
        }
        if (st * g > 0.4 && unit(seed, 36) < towerShare * st) {
            // A rising head: broad overlapping puffs, a few side by side on each floor, narrowing a little upward.
            int floors = 1 + (int) (unit(seed, 32) * 2.99 * st);
            double tx = (unit(seed, 33) - 0.5) * 16 * size, tz = (unit(seed, 34) - 0.5) * 16 * size, y = 9 * size;
            for (int j = 0; j < floors; j++) {
                double r = (13 - 2 * j + 3 * unit(seed, 50 + j)) * size * (0.6 + 0.4 * st);
                for (int q = 0; q < 3 - Math.min(j, 1); q++, k += 6) {
                    double a = unit(seed, 40 + k) * Math.PI * 2, d = r * 0.55 * unit(seed, 41 + k);
                    out.add(new Puff(tx + Math.cos(a) * d, y + (unit(seed, 42 + k) - 0.5) * r * 0.3, tz + Math.sin(a) * d,
                            r * (0.8 + 0.25 * unit(seed, 43 + k)), true, (float) unit(seed, 44 + k), 0.8 + 0.3 * unit(seed, 45 + k), true));
                }
                y += r * 0.75;
            }
        }
        int fringe = 4 + (int) (unit(seed, 35) * 4);
        for (int j = 0; j < fringe; j++, k += 6) {
            double a = unit(seed, 40 + k) * Math.PI * 2, d = (28 + 14 * unit(seed, 41 + k)) * size;
            out.add(new Puff(Math.cos(a) * d, (unit(seed, 42 + k) - 0.3) * 4, Math.sin(a) * d, (4 + 4 * unit(seed, 43 + k)) * size, false, (float) unit(seed, 44 + k),
                    1.6 + 1.2 * unit(seed, 45 + k), false));
        }
        return out;
    }

    /**
     * How bright a cell's inner glow is now (0..1): now and then, and only in a strong storm, a cell lights from
     * inside in two or three quick pulses.
     */
    public static double flash(long seed, int index, double time, double strength, double chance) {
        double strong = clamp((strength - 0.7) / 0.3);
        if (strong <= 0) return 0;
        long slot = (long) Math.floor(time / 40.0);
        long h = mix(mix(seed, index), slot ^ 0x5F1A5EEDL);
        if (unit(h, 1) >= chance * strong) return 0;
        double t = time / 40.0 - slot;
        if (t > 0.6) return 0;
        return Math.max(0, Math.sin(t / 0.6 * Math.PI * (2 + (int) (unit(h, 2) * 2)))) * (1 - t / 0.6);
    }

    /** Sizes in whole pairs of blocks, so the bodies stay chunky. */
    private static double even(double v) {
        return Math.max(2, Math.round(v / 2) * 2);
    }

    private static double clamp(double v) {
        return Math.max(0, Math.min(1, v));
    }

    private static double smooth(double v) {
        double t = clamp(v);
        return t * t * (3 - 2 * t);
    }

    public static long mix(long a, long b) {
        long h = a * 0x9E3779B97F4A7C15L ^ b * 0xC2B2AE3D27D4EB4FL;
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        return h ^ (h >>> 29);
    }

    public static double unit(long seed, int k) {
        long h = seed + k * 0x94D049BB133111EBL;
        h ^= h >>> 33;
        h *= 0xff51afd7ed558ccdL;
        h ^= h >>> 33;
        return (h >>> 11) * 0x1.0p-53;
    }
}
