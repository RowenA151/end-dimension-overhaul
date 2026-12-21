package io.github.rowena151.endoverhaul.skylayer;

/**
 * The sky islands' shapes (docs/22): pure column maths, no Minecraft types. Each shape writes the blocks it owns inside
 * one 16 x 16 chunk ({@link Shape#fill}), so the feature that draws them touches only its own chunk and never needs a
 * neighbour (C2ME safe). Same seed and chunk, same blocks.
 */
public final class SkyShapes {
    private SkyShapes() {}

    /** The blocks the sky is built of (the feature maps them to block states). */
    public enum Mat { END_STONE, OBSIDIAN, VOID_SLATE, END_STONE_BRICKS, BONE, STORMGLASS, FIXED_STAR, END_ROD, DRIFT_CRYSTAL, WYRM_EGG }

    /** Where a shape writes. */
    @FunctionalInterface
    public interface Sink {
        void set(int x, int y, int z, Mat m);
    }

    /** A sky island: writes its blocks inside the chunk at block (x0, z0). */
    public interface Shape {
        void fill(int x0, int z0, Sink sink);
    }

    /** A smooth wobble round a circle: about -1..1, from three seeded sines. */
    static double wobble(long seed, double a) {
        double p1 = SkyLayout.unit(seed) * 6.283, p2 = SkyLayout.unit(SkyLayout.mix(seed + 1)) * 6.283, p3 = SkyLayout.unit(SkyLayout.mix(seed + 2)) * 6.283;
        return 0.55 * Math.sin(3 * a + p1) + 0.3 * Math.sin(5 * a + p2) + 0.15 * Math.sin(9 * a + p3);
    }

    /** Smooth value noise in [0, 1) on a unit grid, seeded: the crags' rocky relief. */
    static double noise(long seed, double x, double z) {
        int ix = (int) Math.floor(x), iz = (int) Math.floor(z);
        double fx = x - ix, fz = z - iz;
        fx = fx * fx * (3 - 2 * fx);
        fz = fz * fz * (3 - 2 * fz);
        double a = SkyLayout.unit(SkyLayout.hash(seed, ix, iz, 0x4E01)), b = SkyLayout.unit(SkyLayout.hash(seed, ix + 1, iz, 0x4E01));
        double c = SkyLayout.unit(SkyLayout.hash(seed, ix, iz + 1, 0x4E01)), d = SkyLayout.unit(SkyLayout.hash(seed, ix + 1, iz + 1, 0x4E01));
        return (a + (b - a) * fx) * (1 - fz) + (c + (d - c) * fx) * fz;
    }

    private static boolean inChunk(int x, int z, int x0, int z0) {
        return x >= x0 && x < x0 + 16 && z >= z0 && z < z0 + 16;
    }

    // ---- crags ----

    /** Where the Elder Perch stands on a main crag: its base (x, z) and the nest's floor y, as {x, y, z} (nest centre). */
    public static int[] perchNest(SkyLayout.Crag c) {
        int[] b = perchBase(c);
        return new int[] {b[0], c.top() + PERCH_HEIGHT, b[1]};
    }

    static final int PERCH_HEIGHT = 30, NEST_R = 5;

    private static int[] perchBase(SkyLayout.Crag c) {
        double a = SkyLayout.unit(c.seed()) * Math.PI * 2;
        return new int[] {c.x() + (int) Math.round(Math.cos(a) * c.radius() * 0.4), c.z() + (int) Math.round(Math.sin(a) * c.radius() * 0.4)};
    }

    /** A floating crag: End Stone over obsidian bands, a hanging keel, wind grooves on the rims, Stormglass on the windward rim. */
    public record CragShape(SkyLayout.Crag c, SkyLayout.Roost roost) implements Shape {
        @Override
        public void fill(int x0, int z0, Sink sink) {
            int reach = (int) Math.ceil(c.radius() * 1.2) + 1;
            for (int x = Math.max(x0, c.x() - reach); x <= Math.min(x0 + 15, c.x() + reach); x++)
                for (int z = Math.max(z0, c.z() - reach); z <= Math.min(z0 + 15, c.z() + reach); z++) column(x, z, sink);
            if (c.main()) {
                perch(x0, z0, sink);
                bones(x0, z0, sink);
            }
        }

        /** The crag's top at column (x, z), or Integer.MIN_VALUE off it. */
        int top(int x, int z) {
            double dx = x - c.x(), dz = z - c.z(), d = Math.sqrt(dx * dx + dz * dz);
            double rw = c.radius() * (1 + 0.16 * wobble(c.seed(), Math.atan2(dz, dx)));
            if (d > rw) return Integer.MIN_VALUE;
            double t = d / rw;
            int dome = c.main() ? 0 : (int) Math.round(2 * (1 - t * t));
            return c.top() + dome - (t > 0.88 ? 1 : 0) + relief(x, z, t);
        }

        /**
         * Storm-cut relief on the top: low ridges and knuckles of rock in patches, up to 3 over the crag, kept low on the
         * windward-cut rim and off the main crag's middle (where the perch and the bones stand on the flat).
         */
        int relief(int x, int z, double t) {
            if (c.main() && t < 0.7) return 0;
            // ridges lie across the wind: stretch the noise along it
            double w = roost.wind(), u = x * Math.cos(w) + z * Math.sin(w), v = -x * Math.sin(w) + z * Math.cos(w);
            double n = 0.7 * noise(c.seed() + 3, u / 4.0, v / 9.0) + 0.3 * noise(c.seed() + 5, x / 2.5, z / 2.5);
            int r = n > 0.8 ? 3 : n > 0.68 ? 2 : n > 0.57 ? 1 : 0;
            if (t > 0.86) r = Math.min(r, 1);
            return r;
        }

        private void column(int x, int z, Sink sink) {
            double dx = x - c.x(), dz = z - c.z(), d = Math.sqrt(dx * dx + dz * dz);
            double a = Math.atan2(dz, dx);
            double rw = c.radius() * (1 + 0.16 * wobble(c.seed(), a));
            if (d > rw) return;
            double t = d / rw;
            int top = top(x, z);
            // the keel: an inverted mountain, lumpy, deepest under the middle
            double keel = c.depth() * Math.pow(1 - t, 1.5) * (0.8 + 0.2 * wobble(SkyLayout.mix(c.seed() + 7), a * 2 + t * 3));
            int bottom = top - Math.max(2, (int) Math.round(keel));
            for (int y = bottom; y <= top; y++) {
                // wind grooves: every fourth layer cut back on the rim
                if (t > 0.9 && Math.floorMod(y, 4) == 0 && y < top) continue;
                Mat m = y > c.top() + 1 && y < top ? Mat.VOID_SLATE // the outcrops' dark cores show at their steps
                        : y == top ? Mat.END_STONE : t > 0.45 && Math.floorMod(c.top() - y, 7) == 3 ? Mat.OBSIDIAN : Mat.END_STONE;
                sink.set(x, y, z, m);
            }
            // loose boulders on the flats: a block or two of obsidian or slate, here and there
            long bh = SkyLayout.hash(c.seed(), x, z, 0xB01D);
            if (t > (c.main() ? 0.72 : 0.2) && t < 0.85 && SkyLayout.unit(bh) < 0.012) {
                Mat bm = SkyLayout.unit(SkyLayout.mix(bh)) < 0.5 ? Mat.OBSIDIAN : Mat.VOID_SLATE;
                sink.set(x, top + 1, z, bm);
                if (SkyLayout.unit(SkyLayout.mix(bh + 1)) < 0.35) sink.set(x, top + 2, z, Mat.END_STONE);
            }
            // Stormglass on the windward rim: small clusters, 1-3 tall
            if (t > 0.7 && t < 0.9) {
                double off = Math.abs(Math.IEEEremainder(a - roost.wind(), Math.PI * 2));
                if (off < 1.1) {
                    long h = SkyLayout.hash(c.seed(), x, z, 0x57A6);
                    int want = 4 + (int) (SkyLayout.unit(c.seed() >>> 3) * 9);
                    // about `want` clusters over the arc's area
                    double area = Math.PI * c.radius() * c.radius() * 0.2 * (2.2 / (2 * Math.PI));
                    if (SkyLayout.unit(h) < want / Math.max(1, area)) {
                        int tall = 1 + (int) (SkyLayout.unit(SkyLayout.mix(h)) * 3);
                        for (int k = 1; k <= tall; k++) sink.set(x, top + k, z, Mat.STORMGLASS);
                    }
                }
            }
        }

        /** The Elder Perch: a twisted spire 30 tall, obsidian and End Stone in bands, a nest ring of End Stone Bricks on top. */
        private void perch(int x0, int z0, Sink sink) {
            int[] b = perchBase(c);
            for (int h = 0; h < PERCH_HEIGHT; h++) {
                double tw = h * 0.32;
                double cx = b[0] + Math.cos(tw) * 1.6, cz = b[1] + Math.sin(tw) * 1.6;
                double r = 3.4 - h * 0.05;
                int y = c.top() + 1 + h;
                Mat m = Math.floorMod(h, 6) < 3 ? Mat.OBSIDIAN : Mat.END_STONE;
                for (int x = (int) Math.floor(cx - r); x <= (int) Math.ceil(cx + r); x++)
                    for (int z = (int) Math.floor(cz - r); z <= (int) Math.ceil(cz + r); z++) {
                        if (!inChunk(x, z, x0, z0)) continue;
                        double dx = x - cx, dz = z - cz;
                        if (dx * dx + dz * dz <= r * r) sink.set(x, y, z, m);
                    }
            }
            // the nest: a floor and a ring two high
            int ny = c.top() + PERCH_HEIGHT;
            int nx = b[0], nz = b[1];
            for (int x = nx - NEST_R - 1; x <= nx + NEST_R + 1; x++)
                for (int z = nz - NEST_R - 1; z <= nz + NEST_R + 1; z++) {
                    if (!inChunk(x, z, x0, z0)) continue;
                    double dx = x - nx, dz = z - nz, d = Math.sqrt(dx * dx + dz * dz);
                    if (d <= NEST_R + 0.5) sink.set(x, ny, z, Mat.END_STONE_BRICKS);
                    if (d > NEST_R - 0.7 && d <= NEST_R + 0.5) {
                        sink.set(x, ny + 1, z, Mat.END_STONE_BRICKS);
                        if (Math.floorMod(x * 3 + z, 3) != 0) sink.set(x, ny + 2, z, Mat.END_STONE_BRICKS);
                    }
                }
        }

        /** Old Bones: six ribs 13 tall over a spine along the main crag, and a skull at its end; the Aerie's door. */
        private void bones(int x0, int z0, Sink sink) {
            double a = c.seed() % 2 == 0 ? 0 : Math.PI / 2;
            a += SkyLayout.unit(SkyLayout.mix(c.seed() + 9)) * 0.6;
            double ux = Math.cos(a), uz = Math.sin(a); // along the spine
            double vx = -uz, vz = ux; // across
            int[] pb = perchBase(c);
            // set the spine off the perch's side of the crag
            double sx = c.x() - (pb[0] - c.x()) * 0.9 - ux * 8, sz = c.z() - (pb[1] - c.z()) * 0.9 - uz * 8;
            int base = c.top() + 1, ribs = 6, span = 6, tall = 13;
            for (int i = 0; i < ribs; i++) {
                double s = i * 3.2;
                for (double u = -span; u <= span; u += 0.25) {
                    double v = tall * Math.sqrt(Math.max(0, 1 - (u / span) * (u / span)));
                    int x = (int) Math.round(sx + ux * s + vx * u), z = (int) Math.round(sz + uz * s + vz * u);
                    if (!inChunk(x, z, x0, z0)) continue;
                    double u2 = Math.min(span, Math.abs(u) + 0.25);
                    double v2 = tall * Math.sqrt(Math.max(0, 1 - (u2 / span) * (u2 / span)));
                    for (int y = base + (int) Math.round(Math.min(v, v2)); y <= base + (int) Math.round(Math.max(v, v2)); y++) sink.set(x, y, z, Mat.BONE);
                }
            }
            // the spine along the ribs' tops, and the skull
            for (double s = -2; s <= (ribs - 1) * 3.2 + 2; s += 0.5) {
                int x = (int) Math.round(sx + ux * s), z = (int) Math.round(sz + uz * s);
                if (inChunk(x, z, x0, z0)) sink.set(x, base + tall, z, Mat.BONE);
            }
            double ks = (ribs - 1) * 3.2 + 4;
            int kx = (int) Math.round(sx + ux * ks), kz = (int) Math.round(sz + uz * ks);
            for (int x = kx - 1; x <= kx + 1; x++)
                for (int z = kz - 1; z <= kz + 1; z++)
                    if (inChunk(x, z, x0, z0)) for (int y = base + tall - 2; y <= base + tall; y++) sink.set(x, y, z, Mat.BONE);
        }
    }

    // ---- the Halo ----

    /** The Halo's inner ring radius and spoke angle, from its seed. */
    static double innerRing(SkyLayout.Halo h) {
        return 22 + SkyLayout.unit(SkyLayout.mix(h.seed() + 10)) * 4;
    }

    static double spoke(SkyLayout.Halo h) {
        return SkyLayout.unit(SkyLayout.mix(h.seed() + 11)) * Math.PI * 2;
    }

    /** The rings' step up or down at angle {@code a}: blocky, at most 5 either way. */
    static int tilt(SkyLayout.Halo h, int ring, double a) {
        double amp = 2 + SkyLayout.unit(SkyLayout.mix(h.seed() + 20 + ring)) * 3;
        double ph = SkyLayout.unit(SkyLayout.mix(h.seed() + 30 + ring)) * Math.PI * 2;
        return (int) Math.max(-5, Math.min(5, Math.round(amp * Math.sin(a - ph))));
    }

    static final int STAR_RISE = 5;

    /** The ring spot a Fixed Star lock lands on: the inner ring where the spoke meets it, {x, y, z} (y: the ring's top). */
    public static int[] haloLanding(SkyLayout.Halo h) {
        double a = spoke(h), r = innerRing(h);
        return new int[] {h.x() + (int) Math.round(Math.cos(a) * r), h.y() + tilt(h, 0, a), h.z() + (int) Math.round(Math.sin(a) * r)};
    }

    /** The Fixed Star's block, {x, y, z}. */
    public static int[] fixedStar(SkyLayout.Halo h) {
        return new int[] {h.x(), h.y() + STAR_RISE, h.z()};
    }

    /** The Halo: two or three broken, stepped rings of End Stone over Void Slate, a spoke to a platform, the Fixed Star in an End Rod crown. */
    public record HaloShape(SkyLayout.Halo h) implements Shape {
        @Override
        public void fill(int x0, int z0, Sink sink) {
            int rings = 2 + (int) (SkyLayout.unit(SkyLayout.mix(h.seed() + 1)) * 2);
            double[] radius = new double[rings];
            double[] width = new double[rings];
            radius[0] = innerRing(h);
            for (int k = 1; k < rings; k++) radius[k] = radius[k - 1] + 9 + SkyLayout.unit(SkyLayout.mix(h.seed() + 40 + k)) * 6;
            for (int k = 0; k < rings; k++) width[k] = 1.6 + SkyLayout.unit(SkyLayout.mix(h.seed() + 50 + k)) * 1.2;
            double sp = spoke(h);
            for (int x = Math.max(x0, h.x() - 52); x <= Math.min(x0 + 15, h.x() + 52); x++)
                for (int z = Math.max(z0, h.z() - 52); z <= Math.min(z0 + 15, h.z() + 52); z++) {
                    double dx = x - h.x(), dz = z - h.z(), d = Math.sqrt(dx * dx + dz * dz), a = Math.atan2(dz, dx);
                    for (int k = 0; k < rings; k++) {
                        if (Math.abs(d - radius[k]) > width[k] / 2) continue;
                        // 20-30% of each ring is gone, in a few long gaps (never at the spoke's landing)
                        double g = wobble(SkyLayout.mix(h.seed() + 60 + k), a);
                        boolean atSpoke = k == 0 && Math.abs(Math.IEEEremainder(a - sp, Math.PI * 2)) < 0.25;
                        int y = h.y() + tilt(h, k, a);
                        long bh = SkyLayout.hash(h.seed(), x, z, 0x6A95 + k);
                        if (g > 0.42 && !atSpoke) {
                            // the gaps: the ring's broken pieces still drift where it was
                            if (SkyLayout.unit(bh) < 0.07) sink.set(x, y + (int) (SkyLayout.unit(SkyLayout.mix(bh)) * 5) - 2, z, SkyLayout.unit(bh >>> 5) < 0.5 ? Mat.END_STONE : Mat.VOID_SLATE);
                            continue;
                        }
                        sink.set(x, y, z, Mat.END_STONE);
                        // the underside: Void Slate, deepest along the ring's middle, ragged
                        double mid = 1 - Math.abs(d - radius[k]) / (width[k] / 2);
                        int under = (int) Math.round(mid * (1.5 + 2.5 * noise(h.seed() + k, d / 3.0, a * radius[k] / 5.0)));
                        for (int q = 1; q <= under; q++) sink.set(x, y - q, z, Mat.VOID_SLATE);
                        // here and there an End Rod stands on the ring's top, a lamp along the way round
                        if (mid > 0.5 && !atSpoke && SkyLayout.unit(bh >>> 9) < 0.006) sink.set(x, y + 1, z, Mat.END_ROD);
                    }
                    // the spoke: a one-block path from the inner ring to the platform under the star
                    double along = dx * Math.cos(sp) + dz * Math.sin(sp), across = -dx * Math.sin(sp) + dz * Math.cos(sp);
                    if (along > 2 && along < radius[0] && Math.abs(across) < 0.75) {
                        int y = h.y() + (int) Math.round(tilt(h, 0, sp) * along / radius[0]);
                        sink.set(x, y, z, Mat.END_STONE);
                    }
                    // the platform
                    if (d <= 2.6) {
                        sink.set(x, h.y(), z, Mat.END_STONE);
                        sink.set(x, h.y() - 1, z, Mat.VOID_SLATE);
                    }
                    // the crown of End Rods over the star: the upper half of a dotted sphere, open below
                    int sy = h.y() + STAR_RISE;
                    double cr = 4.5;
                    if (d <= cr && (Math.floorMod(x + z, 2) == 0)) {
                        int up = (int) Math.round(Math.sqrt(Math.max(0, cr * cr - d * d)));
                        if (d > 1.5 || up >= 4) sink.set(x, sy + up, z, Mat.END_ROD);
                        if (d > 3.6) sink.set(x, sy, z, Mat.END_ROD);
                    }
                    if (x == h.x() && z == h.z()) sink.set(x, sy, z, Mat.FIXED_STAR);
                }
        }
    }

    // ---- brood rocks and islets ----

    /** A small floating rock: a brood rock of the Wyrm Cradle (an obsidian nest bowl with Wyrm Eggs) or a shoal islet (maybe a Drift Crystal). */
    public record RockShape(SkyLayout.Rock r) implements Shape {
        @Override
        public void fill(int x0, int z0, Sink sink) {
            if (r.cradle()) {
                cradle(x0, z0, sink);
                return;
            }
            int reach = r.radius() + 2;
            for (int x = Math.max(x0, r.x() - reach); x <= Math.min(x0 + 15, r.x() + reach); x++)
                for (int z = Math.max(z0, r.z() - reach); z <= Math.min(z0 + 15, r.z() + reach); z++) {
                    double dx = x - r.x(), dz = z - r.z(), d = Math.sqrt(dx * dx + dz * dz), a = Math.atan2(dz, dx);
                    double rw = r.radius() * (1 + 0.2 * wobble(r.seed(), a));
                    if (d > rw) continue;
                    double t = d / rw;
                    int top = r.top() - (t > 0.8 ? 1 : 0);
                    int bottom = top - Math.max(1, (int) Math.round(r.depth() * Math.pow(1 - t, 1.3)));
                    for (int y = bottom; y <= top; y++) sink.set(x, y, z, y >= top - 1 ? Mat.END_STONE : y <= bottom + 1 ? Mat.VOID_SLATE : Mat.END_STONE);
                }
            if (r.extra() > 0 && inChunk(r.x(), r.z(), x0, z0)) sink.set(r.x(), r.top() + 1, r.z(), Mat.DRIFT_CRYSTAL);
        }

        /**
         * A brood rock: a cupped nest, its floor dipping to the clutch and its lip rising in broken obsidian crags, over a
         * keel that tapers to drips of Void Slate, with a few pebbles drifting round it.
         */
        private void cradle(int x0, int z0, Sink sink) {
            int R = r.radius(), reach = R + 2;
            for (int x = Math.max(x0, r.x() - reach); x <= Math.min(x0 + 15, r.x() + reach); x++)
                for (int z = Math.max(z0, r.z() - reach); z <= Math.min(z0 + 15, r.z() + reach); z++) {
                    double dx = x - r.x(), dz = z - r.z(), d = Math.sqrt(dx * dx + dz * dz), a = Math.atan2(dz, dx);
                    double rw = R * (1 + 0.18 * wobble(r.seed(), a));
                    if (d > rw) continue;
                    double t = d / rw;
                    // the cup: low in the middle, rising to the lip
                    int floor = r.top() - 2 + (int) Math.round(3 * t * t);
                    long cell = SkyLayout.mix(r.seed() ^ ((long) x * 341873128712L + (long) z * 132897987541L));
                    int keel = (int) Math.round(r.depth() * Math.pow(1 - t, 0.9) * (0.85 + 0.3 * SkyLayout.unit(cell)));
                    if (t < 0.35 && SkyLayout.unit(cell >>> 7) < 0.25) keel += 2 + (int) (SkyLayout.unit(cell >>> 13) * 4); // drips
                    int bottom = floor - Math.max(1, keel);
                    for (int y = bottom; y <= floor; y++) {
                        Mat m = y >= floor - 1 ? Mat.END_STONE : y <= bottom + 2 ? Mat.VOID_SLATE
                                : Math.floorMod(y + (int) (t * 3), 6) == 0 ? Mat.OBSIDIAN : Mat.END_STONE;
                        sink.set(x, y, z, m);
                    }
                    // the lip: obsidian crags with gaps, taller on one side
                    if (t > 0.72 && t <= 0.95) {
                        double w = wobble(r.seed() + 17, a * 2);
                        if (w > -0.35) {
                            int h = 1 + (int) Math.round(Math.max(0, w) * 3 + 0.5 * (1 + Math.cos(a - SkyLayout.unit(r.seed()) * 6.283)));
                            for (int y = floor + 1; y <= floor + h; y++) sink.set(x, y, z, y == floor + h && h >= 3 ? Mat.BONE : Mat.OBSIDIAN);
                        }
                    }
                }
            // the clutch: one to three Wyrm Eggs in the bowl
            int[][] spots = {{0, 0}, {1, 0}, {0, 1}, {-1, 0}, {0, -1}};
            int start = (int) (SkyLayout.unit(r.seed()) * 5);
            for (int k = 0; k < r.extra(); k++) {
                int[] s = spots[(start + k * 2) % 5];
                int x = r.x() + s[0], z = r.z() + s[1];
                if (inChunk(x, z, x0, z0)) sink.set(x, r.top() - 1, z, Mat.WYRM_EGG);
            }
            // pebbles drifting round it
            for (int k = 0; k < 3; k++) {
                long h = SkyLayout.mix(r.seed() + 101 + k);
                double a = SkyLayout.unit(h) * 6.283, dist = R + 3 + SkyLayout.unit(h >>> 9) * 5;
                int px = r.x() + (int) Math.round(Math.cos(a) * dist), pz = r.z() + (int) Math.round(Math.sin(a) * dist);
                int py = r.top() - 6 + (int) (SkyLayout.unit(h >>> 17) * 10), pr = 1 + (int) (SkyLayout.unit(h >>> 23) * 2);
                for (int x = Math.max(x0, px - pr); x <= Math.min(x0 + 15, px + pr); x++)
                    for (int z = Math.max(z0, pz - pr); z <= Math.min(z0 + 15, pz + pr); z++) {
                        int q = Math.abs(x - px) + Math.abs(z - pz);
                        if (q > pr) continue;
                        for (int y = py - (pr - q); y <= py; y++) sink.set(x, y, z, y == py ? Mat.END_STONE : Mat.VOID_SLATE);
                    }
            }
        }
    }
}
