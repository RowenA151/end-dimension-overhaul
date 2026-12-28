package io.github.rowena151.endoverhaul.skylayer;

/**
 * The sky islands' shapes (docs/22): pure column maths, no Minecraft types. Each shape writes the blocks it owns inside
 * one 16 x 16 chunk ({@link Shape#fill}), so the feature that draws them touches only its own chunk and never needs a
 * neighbour (C2ME safe). Same seed and chunk, same blocks.
 */
public final class SkyShapes {
    private SkyShapes() {}

    /** The blocks the sky is built of (the feature maps them to block states). */
    public enum Mat {
        END_STONE, OBSIDIAN, VOID_SLATE, END_STONE_BRICKS, BONE, BONE_X, BONE_Z, STORMGLASS, STORMGLASS_TIP, FIXED_STAR, END_ROD, DRIFT_CRYSTAL, WYRM_EGG,
        BREATH_MOSS, SCALE_PILE, SCALE_HEAP, BRICK_POST,
        SCORCHED, HOARD, VINE, VINE_RIPE, VINE_TIP, SHELF_CRYSTAL, CRYSTAL_CLUSTER_DOWN, BREATHBLOOM, CHORUS, CHORUS_FLOWER, TEARS, SPORE_PUFF,
        TRIAL_CORE, TRIAL_VAULT_NORTH, TRIAL_VAULT_EAST, TRIAL_VAULT_SOUTH, TRIAL_VAULT_WEST, URN, CHAIN,
        SLOUGH, TATTERS, TATTERS_TIP, MOULT_URN,
        PURPUR, CRUMBLED_PURPUR, PURPUR_PILLAR, PURPUR_SLAB, MAGENTA_GLASS, CRACKED_BRICKS, RUIN_URN, SHULKER, OBSERVATORY_CORE, STAR_URN,
        CITY_VAULT_NORTH, CITY_VAULT_EAST, CITY_VAULT_SOUTH, CITY_VAULT_WEST,
        CRACKED_VAULT_NORTH, CRACKED_VAULT_EAST, CRACKED_VAULT_SOUTH, CRACKED_VAULT_WEST,
        END_COBBLE, CHISELED_BRICKS, SCULK, UPFALL_BEAM, YOKED, STILLED, WICK,
        SHIP_VAULT_NORTH, SHIP_VAULT_EAST, SHIP_VAULT_SOUTH, SHIP_VAULT_WEST, HEAD_NORTH, HEAD_EAST, HEAD_SOUTH, HEAD_WEST, HUSK_NORTH, HUSK_EAST, HUSK_SOUTH, HUSK_WEST,
        MAGENTA_PANE_X, MAGENTA_PANE_Z, PINK_PANE_X, PINK_PANE_Z, PURPUR_BEAM_X, PURPUR_BEAM_Z, MENDER;

        /** Whether it is somebody who stands there, not a block. */
        public boolean living() {
            return this == SHULKER || this == YOKED || this == STILLED || this == WICK || this == MENDER;
        }
    }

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

    /** Draws the line from (ax, ay, az) to (bx, by, bz) one block thick in Bone Blocks, their grain along it. */
    private static void bone(int x0, int z0, Sink sink, double ax, double ay, double az, double bx, double by, double bz) {
        double dx = bx - ax, dy = by - ay, dz = bz - az;
        double lx = Math.abs(dx), ly = Math.abs(dy), lz = Math.abs(dz);
        Mat m = ly >= lx && ly >= lz ? Mat.BONE : lx >= lz ? Mat.BONE_X : Mat.BONE_Z;
        int n = Math.max(1, (int) Math.ceil(Math.max(ly, Math.max(lx, lz)) * 1.5));
        for (int i = 0; i <= n; i++) {
            double t = i / (double) n;
            int x = (int) Math.round(ax + dx * t), z = (int) Math.round(az + dz * t);
            if (inChunk(x, z, x0, z0)) sink.set(x, (int) Math.round(ay + dy * t), z, m);
        }
    }

    private static boolean inChunk(int x, int z, int x0, int z0) {
        return x >= x0 && x < x0 + 16 && z >= z0 && z < z0 + 16;
    }

    // ---- crags ----

    /** How far a crag's rim wanders, as a share of its radius. */
    private static final double RIM = 0.22;

    /** How far crag {@code c} reaches at bearing {@code a}. */
    static double rim(SkyLayout.Crag c, double a) {
        return c.radius() * (1 + RIM * wobble(c.seed(), a));
    }

    /** Where the Elder Perch stands on a main crag: its base (x, z) and the nest's floor y, as {x, y, z} (nest centre). */
    public static int[] perchNest(SkyLayout.Crag c) {
        int[] b = perchBase(c);
        return new int[] {b[0], c.top() + PERCH_HEIGHT, b[1]};
    }

    static final int PERCH_HEIGHT = 30, NEST_R = 5;

    /** Which way (one of the four) the perch stands off the main crag's middle: the Old Bones lie across the other side. */
    private static int[] perchSide(SkyLayout.Crag c) {
        int k = (int) (SkyLayout.unit(c.seed()) * 4);
        return new int[] {k == 0 ? 1 : k == 2 ? -1 : 0, k == 1 ? 1 : k == 3 ? -1 : 0};
    }

    private static int[] perchBase(SkyLayout.Crag c) {
        int[] s = perchSide(c);
        int off = (int) Math.round(c.radius() * 0.45);
        return new int[] {c.x() + s[0] * off, c.z() + s[1] * off};
    }

    /** A floating crag: End Stone with one dark course of obsidian under its rim, a spurred, hanging keel, wind grooves on the rims, Stormglass on the windward rim. */
    public record CragShape(SkyLayout.Crag c, SkyLayout.Roost roost, SkyDressing.Params dress) implements Shape {
        @Override
        public void fill(int x0, int z0, Sink sink) {
            var fans = SkyDressing.spots(c, dress.scorchFans(), 0.3, 0.6, 400);
            var veins = SkyDressing.spots(c, dress.hoardVeins(), 0.3, 0.75, 500);
            var ways = ways();
            int reach = (int) Math.ceil(c.radius() * (1 + RIM)) + 1;
            for (int x = Math.max(x0, c.x() - reach); x <= Math.min(x0 + 15, c.x() + reach); x++)
                for (int z = Math.max(z0, c.z() - reach); z <= Math.min(z0 + 15, c.z() + reach); z++) column(x, z, fans, veins, ways, sink);
            SkyDressing.preyBones(dress, this, x0, z0, sink);
            if (c.main()) {
                perch(x0, z0, sink);
                // where a causeway has worn through under the old bones, those lying in the way are long kicked aside
                bones(x0, z0, (x, y, z, m) -> {
                    if (worn(x, z, ways) > raw(x, z) || y > c.top() + 3) sink.set(x, y, z, m);
                });
            }
        }

        /** The causeways that end on this crag. */
        private java.util.List<LinkShape> ways() {
            java.util.List<LinkShape> out = new java.util.ArrayList<>();
            for (SkyLayout.Link k : roost.links()) if (k.a().equals(c) || k.b().equals(c)) out.add(new LinkShape(k));
            if (roost.way() != null && roost.way().a().equals(c)) out.add(new LinkShape(roost.way()));
            return out;
        }

        /** The crag's top at column (x, z), or Integer.MIN_VALUE off it. */
        int top(int x, int z) {
            int top = raw(x, z);
            return top == Integer.MIN_VALUE ? top : Math.min(top, worn(x, z, ways()));
        }

        /** How high the rock may stand at (x, z) for the causeways: each has worn its way down through the rim. */
        private int worn(int x, int z, java.util.List<LinkShape> ways) {
            int most = Integer.MAX_VALUE;
            for (LinkShape w : ways) most = Math.min(most, w.worn(c, x, z));
            return most;
        }

        /** The top as the storms left it, before anyone walked there. */
        private int raw(int x, int z) {
            double dx = x - c.x(), dz = z - c.z(), d = Math.sqrt(dx * dx + dz * dz);
            double rw = rim(c, Math.atan2(dz, dx));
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

        private void column(int x, int z, java.util.List<SkyDressing.Spot> fans, java.util.List<SkyDressing.Spot> veins, java.util.List<LinkShape> ways, Sink sink) {
            double dx = x - c.x(), dz = z - c.z(), d = Math.sqrt(dx * dx + dz * dz);
            double a = Math.atan2(dz, dx);
            double rw = rim(c, a);
            if (d > rw) return;
            double t = d / rw;
            int raw = raw(x, z), worn = worn(x, z, ways), top = Math.min(raw, worn);
            // the keel: an inverted mountain, lumpy, deepest under the middle
            double keel = c.depth() * Math.pow(1 - t, 1.3) * (0.8 + 0.2 * wobble(SkyLayout.mix(c.seed() + 7), a * 2 + t * 3));
            // what tore off with it: spurs and teeth of rock under the keel, longest near the middle
            keel += c.depth() * 0.95 * Math.sqrt(1 - t) * Math.max(0, noise(c.seed() + 13, x / 3.4, z / 3.4) - 0.56);
            int bottom = Math.min(Math.max(dress.vineFloor(), raw - Math.max(2, (int) Math.round(keel))), top - 1);
            for (int y = bottom; y <= top; y++) {
                // wind grooves: every fourth layer cut back on the rim
                if (t > 0.9 && Math.floorMod(y, 4) == 0 && y < top) continue;
                Mat m = c.top() - y == 3 && y < top && t > 0.45 ? Mat.OBSIDIAN : Mat.END_STONE; // one dark course all round: more of them, half shown, read as holes
                if (y == top && SkyDressing.scorched(c, fans, x, z)) m = Mat.SCORCHED;
                else if (y < top - 2 && SkyDressing.hoard(c, veins, x, y, z, y - bottom)) m = Mat.HOARD;
                sink.set(x, y, z, m);
            }
            if (t < 0.88) SkyDressing.vine(dress, c.seed(), x, z, bottom, dress.vines(), sink); // the grooves cut the rim's own underside away
            // Breath Moss in the lee, small patches out of the wind
            if (t < 0.85 && t > (c.main() ? 0.55 : 0.0) && Math.cos(a - roost.wind()) < -0.1
                    && noise(c.seed() + 11, x / 5.0, z / 5.0) > 0.74) sink.set(x, top, z, Mat.BREATH_MOSS);
            for (LinkShape w : ways) if (w.walked(c, x, z)) return; // nothing lies or grows where feet go
            // loose boulders on the flats, a block or two high, here and there
            long bh = SkyLayout.hash(c.seed(), x, z, 0xB01D);
            if (t > (c.main() ? 0.72 : 0.2) && t < 0.85 && SkyLayout.unit(bh) < 0.012) {
                sink.set(x, top + 1, z, Mat.END_STONE);
                if (SkyLayout.unit(SkyLayout.mix(bh + 1)) < 0.35) sink.set(x, top + 2, z, Mat.END_STONE);
                return; // no Stormglass in the same spot: a boulder's upper half would hang on its tip
            }
            // Stormglass on the windward rim: small clusters, 1-3 tall
            if (t > 0.7 && t < 0.9) {
                double off = Math.abs(Math.IEEEremainder(a - roost.wind(), Math.PI * 2));
                if (off < 1.1) {
                    long h = SkyLayout.hash(c.seed(), x, z, 0x57A6);
                    int want = roost.glassMin() + (int) (SkyLayout.unit(SkyLayout.mix(c.seed() + 3)) * (roost.glassMax() - roost.glassMin() + 1));
                    // about `want` clusters over the arc's area
                    double area = Math.PI * c.radius() * c.radius() * 0.2 * (2.2 / (2 * Math.PI));
                    double share = want / Math.max(1, area);
                    int tall = 0;
                    if (SkyLayout.unit(h) < share) tall = 2 + (int) (SkyLayout.unit(SkyLayout.mix(h)) * 2);
                    else if (SkyLayout.unit(SkyLayout.mix(h + 1)) < 0.5) // a shorter shard beside a tall one, so they stand in clusters
                        for (int q = 0; q < 4 && tall == 0; q++)
                            if (SkyLayout.unit(SkyLayout.hash(c.seed(), x + (q == 0 ? 1 : q == 1 ? -1 : 0), z + (q == 2 ? 1 : q == 3 ? -1 : 0), 0x57A6)) < share) tall = 1;
                    if (tall > 0) {
                        for (int k = 1; k <= tall; k++) sink.set(x, top + k, z, k == tall ? Mat.STORMGLASS_TIP : Mat.STORMGLASS);
                    }
                }
            }
        }

        /**
         * The Elder Perch: a twisted spire 30 tall, obsidian and End Stone in bands, broad at its foot and flaring under the
         * nest: a bowl of End Stone Bricks lined with Breath Moss, tusks round its lip, shed Dragon Scales lying in it (what
         * the offering takes, so the nest shows what it wants).
         */
        private void perch(int x0, int z0, Sink sink) {
            int[] b = perchBase(c);
            int nx = b[0], nz = b[1], ny = c.top() + PERCH_HEIGHT;
            if (nx + 12 < x0 || nx - 12 > x0 + 15 || nz + 12 < z0 || nz - 12 > z0 + 15) return;
            for (int h = 0; h < PERCH_HEIGHT; h++) {
                double tw = h * 0.32, up = h / (double) PERCH_HEIGHT;
                double lean = 1.7 * Math.sin(Math.PI * up);
                double cx = nx + Math.cos(tw) * lean, cz = nz + Math.sin(tw) * lean;
                double r = 2.1 + 3.2 * Math.pow(1 - up, 3) + (h > PERCH_HEIGHT - 5 ? 0.75 * (h - PERCH_HEIGHT + 5) : 0);
                int y = c.top() + 1 + h;
                for (int x = (int) Math.floor(cx - r - 1); x <= (int) Math.ceil(cx + r + 1); x++)
                    for (int z = (int) Math.floor(cz - r - 1); z <= (int) Math.ceil(cz + r + 1); z++) {
                        if (!inChunk(x, z, x0, z0) || y >= ny) continue;
                        double dx = x - cx, dz = z - cz, a = Math.atan2(dz, dx);
                        // three buttresses wind up the spire, their obsidian showing against the End Stone between
                        double flute = Math.cos(3 * (a - tw));
                        if (dx * dx + dz * dz > (r + 0.6 * flute) * (r + 0.6 * flute)) continue;
                        sink.set(x, y, z, flute > 0.15 || Math.floorMod(h, 9) == 4 ? Mat.OBSIDIAN : Mat.END_STONE);
                    }
            }
            for (int x = nx - NEST_R - 2; x <= nx + NEST_R + 2; x++)
                for (int z = nz - NEST_R - 2; z <= nz + NEST_R + 2; z++) {
                    if (!inChunk(x, z, x0, z0)) continue;
                    double dx = x - nx, dz = z - nz, d = Math.sqrt(dx * dx + dz * dz);
                    long h = SkyLayout.hash(c.seed(), x, z, 0x4E57);
                    if (d <= NEST_R - 0.6) {
                        sink.set(x, ny, z, d < 2.6 || SkyLayout.unit(h) < 0.7 ? Mat.BREATH_MOSS : Mat.END_STONE_BRICKS);
                        if (d > 1) sink.set(x, ny - 1, z, Mat.END_STONE_BRICKS);
                    } else if (d <= NEST_R + 0.5) {
                        for (int y = ny - 1; y <= ny + 1; y++) sink.set(x, y, z, Mat.END_STONE_BRICKS);
                    } else if (d <= NEST_R + 1.5) {
                        // the lip leans out over the bowl, ragged
                        sink.set(x, ny + 1, z, Mat.END_STONE_BRICKS);
                        if (SkyLayout.unit(h) > 0.45) sink.set(x, ny + 2, z, Mat.END_STONE_BRICKS);
                    }
                }
            // tusks round the lip, leaning out and curling back in
            for (int k = 0; k < 7; k++) {
                double a = (k + 0.25 * SkyLayout.unit(SkyLayout.mix(c.seed() + 40 + k))) * Math.PI * 2 / 7, ca = Math.cos(a), sa = Math.sin(a);
                int tall = 4 + (int) (SkyLayout.unit(SkyLayout.mix(c.seed() + 50 + k)) * 3);
                tusk(x0, z0, sink, nx, nz, ca, sa, NEST_R + 1.2, ny + 1, tall, 1.4);
            }
            // what lies in it: shed scales, the thick heap in the middle
            for (int k = 0; k < roost.scalePiles(); k++) {
                double a = SkyLayout.unit(SkyLayout.mix(c.seed() + 60)) * 6.283 + k * 2.4, d = k == 0 ? 0 : 1.3 + 0.45 * k;
                int x = nx + (int) Math.round(Math.cos(a) * d), z = nz + (int) Math.round(Math.sin(a) * d);
                if (inChunk(x, z, x0, z0) && d < NEST_R - 1) sink.set(x, ny + 1, z, k % 3 == 0 ? Mat.SCALE_HEAP : Mat.SCALE_PILE);
            }
        }

        /**
         * Old Bones: a dragon that came home and lay down on the crag's other side. Its backbone rises from the tail, arches
         * over two rows of curved ribs (some broken) and comes down the neck to a horned skull resting on its jaw.
         */
        private void bones(int x0, int z0, Sink sink) {
            int[] pside = perchSide(c);
            int sx = -pside[0], sz = -pside[1]; // away from the perch
            int way = c.seed() % 2 == 0 ? 1 : -1;
            int fx = -sz * way, fz = sx * way; // tail to head
            double k = c.radius() / 24.0;
            int ox = c.x() + (int) Math.round(sx * c.radius() * 0.38), oz = c.z() + (int) Math.round(sz * c.radius() * 0.38);
            int base = c.top() + 1;
            // the backbone: along (f), across (s) and up, from the tail's tip to the back of the skull
            double[][] back = {{-19, 5, 0}, {-17, 3, 0}, {-14, 1, 1}, {-11, 0, 4}, {-7, 0, 8}, {-2, 0, 10}, {3, 0, 10}, {7, 0, 8}, {10, 0, 5}, {12, 0, 3}};
            for (int i = 0; i + 1 < back.length; i++) {
                double[] p = back[i], q = back[i + 1];
                seg(x0, z0, sink, ox, oz, base, fx, fz, sx, sz, p[0] * k, p[1], p[2], q[0] * k, q[1], q[2]);
            }
            // spines standing on it, every other bone
            for (int f = -9; f <= 8; f += 2) {
                double h = spineAt(back, f);
                seg(x0, z0, sink, ox, oz, base, fx, fz, sx, sz, f * k, 0, h, f * k, 0, h + (Math.abs(f) < 5 ? 2 : 1));
            }
            // the ribs
            double[] wide = {3.6, 5.2, 6.2, 6.4, 5.6, 4.0};
            for (int i = 0; i < wide.length; i++) {
                double f = -7.5 + i * 3.1, h = spineAt(back, f);
                for (int side = -1; side <= 1; side += 2) {
                    double roll = SkyLayout.unit(SkyLayout.mix(c.seed() + 70 + i * 2 + (side > 0 ? 1 : 0)));
                    double from = 0, to = 1;
                    if (roll < 0.14) to = 0.5; // snapped off below: it hangs from the spine
                    else if (roll < 0.28) from = 0.62; // only its foot still stands
                    double pf = 0, ps = 0, ph = 0;
                    for (int q = 0; q <= 10; q++) {
                        double t = q / 10.0, th = t * 2.35;
                        double nf = f - 2.2 * t * t, ns = side * wide[i] * Math.sin(th), nh = h * (1 - Math.pow(t, 1.7));
                        if (q > 0 && t > from && t <= to + 0.01) seg(x0, z0, sink, ox, oz, base, fx, fz, sx, sz, pf * k, ps * k, ph, nf * k, ns * k, nh);
                        pf = nf;
                        ps = ns;
                        ph = nh;
                    }
                }
            }
            skull(x0, z0, sink, ox + fx * (int) Math.round(12 * k), oz + fz * (int) Math.round(12 * k), base, fx, fz, sx, sz);
        }

        /** The backbone's height at {@code f} along it. */
        private static double spineAt(double[][] back, double f) {
            for (int i = 0; i + 1 < back.length; i++)
                if (f >= back[i][0] && f <= back[i + 1][0]) return back[i][2] + (back[i + 1][2] - back[i][2]) * (f - back[i][0]) / (back[i + 1][0] - back[i][0]);
            return 0;
        }

        /** A bone between two points given as (along, across, up) from the skeleton's middle. */
        private static void seg(int x0, int z0, Sink sink, int ox, int oz, int base, int fx, int fz, int sx, int sz, double f, double s, double h,
                double f2, double s2, double h2) {
            bone(x0, z0, sink, ox + fx * f + sx * s, base + h, oz + fz * f + sz * s, ox + fx * f2 + sx * s2, base + h2, oz + fz * f2 + sz * s2);
        }

        /** The skull, its brow at (ox, oz): a broad brow with dark eye sockets, a tapering snout over toothed jaws, two swept horns. */
        private static void skull(int x0, int z0, Sink sink, int ox, int oz, int base, int fx, int fz, int sx, int sz) {
            Mat along = fx != 0 ? Mat.BONE_X : Mat.BONE_Z;
            for (int f = 0; f <= 9; f++)
                for (int s = -2; s <= 2; s++)
                    for (int h = 0; h <= 4; h++) {
                        int as = Math.abs(s);
                        Mat m = null;
                        if (f <= 4) { // the brow
                            if (h >= 1 && !(as == 2 && (h == 4 || h == 1 || f == 0)) && !(h == 4 && (f == 0 || f == 4))) m = along;
                            if (as == 2 && f == 3 && h == 3) m = Mat.OBSIDIAN; // the eye sockets
                            if (as == 2 && f == 4 && h == 3) m = null;
                        } else if (as <= 1) { // the snout, then the teeth, then the jaw
                            if (h == 3 && f <= 7 && (as == 0 || f <= 6)) m = along;
                            if (h == 2) m = as == 1 && f == 9 ? null : along;
                            if (h == 1 && as == 1 && f % 2 == 1) m = Mat.BONE;
                        }
                        if (h == 0 && f >= 2 && f <= 8 && as <= 1 && !(as == 0 && f > 3 && f < 8)) m = along;
                        int x = ox + fx * f + sx * s, z = oz + fz * f + sz * s;
                        if (m != null && inChunk(x, z, x0, z0)) sink.set(x, base + h, z, m);
                    }
            int[][] horn = {{1, 2, 4}, {0, 3, 4}, {-1, 3, 5}, {-2, 4, 5}, {-3, 4, 6}, {-4, 4, 7}};
            for (int side = -1; side <= 1; side += 2)
                for (int[] q : horn) {
                    int x = ox + fx * q[0] + sx * q[1] * side, z = oz + fz * q[0] + sz * q[1] * side;
                    if (inChunk(x, z, x0, z0)) sink.set(x, base + q[2], z, q[2] == 7 ? Mat.BONE : along);
                }
        }
    }

    /**
     * A tusk standing at bearing (ca, sa) on a nest's lip, {@code r} from its middle: one block thick, it bows out by
     * {@code belly}, curves back in over the nest as it climbs and ends in a thin point.
     */
    static void tusk(int x0, int z0, Sink sink, int cx, int cz, double ca, double sa, double r, int y, int tall, double belly) {
        double pr = r, py = y;
        for (int q = 1; q <= 6; q++) {
            double t = q / 6.0, nr = r + belly * (1.9 * t - 3.0 * t * t), ny = y + tall * (1.15 * t - 0.15 * t * t);
            bone(x0, z0, sink, cx + ca * pr, py, cz + sa * pr, cx + ca * nr, ny, cz + sa * nr);
            pr = nr;
            py = ny;
        }
        int x = (int) Math.round(cx + ca * pr), z = (int) Math.round(cz + sa * pr);
        if (inChunk(x, z, x0, z0)) sink.set(x, (int) Math.round(py) + 1, z, Mat.BRICK_POST);
    }

    // ---- causeways ----

    /**
     * A broken causeway between two crags: End Stone slabs over ragged Void Slate, sagging in the middle, its stones two or
     * three wide with a missing step here and there (never two together, so it can be crossed on foot with a jump).
     */
    public record LinkShape(SkyLayout.Link k) implements Shape {
        @Override
        public void fill(int x0, int z0, Sink sink) {
            SkyLayout.Crag a = k.a(), b = k.b();
            double dx = b.x() - a.x(), dz = b.z() - a.z(), len = Math.sqrt(dx * dx + dz * dz), ux = dx / len, uz = dz / len;
            double s0 = a.radius() * 0.8, s1 = len - b.radius() * 0.8;
            for (int x = x0; x <= x0 + 15; x++)
                for (int z = z0; z <= z0 + 15; z++) {
                    double rx = x - a.x(), rz = z - a.z(), s = rx * ux + rz * uz, off = -rx * uz + rz * ux;
                    if (s < s0 || s > s1 || Math.abs(off) > 3) continue;
                    double t = (s - s0) / (s1 - s0), drift = drift(s, t), half = half(s, t);
                    if (Math.abs(off - drift) > half) continue;
                    int step = (int) Math.floor(s / 2);
                    if (t > 0.1 && t < 0.9 && Math.floorMod(step, 2) == 0 && SkyLayout.unit(SkyLayout.hash(k.seed(), step, 0, 0x57E9)) < 0.45
                            && Math.abs(height(step * 2 - 1.2, s0, s1) - height(step * 2 + 3.2, s0, s1)) <= 1) continue; // never where the leap would be up a wall
                    int y = height(s, s0, s1);
                    sink.set(x, y, z, Mat.END_STONE);
                    int under = (int) (2.6 * noise(k.seed() + 2, x / 2.0, z / 2.0) * (1 - Math.abs(off - drift) / (half + 0.5)) + 0.6);
                    for (int q = 1; q <= under; q++) sink.set(x, y - q, z, Mat.VOID_SLATE);
                }
        }

        /** How far its middle strays from the straight line {@code s} along, {@code t} of the way over. */
        private double drift(double s, double t) {
            return (noise(k.seed(), s / 6.0, 0.5) - 0.5) * 3 * Math.min(1, Math.min(t, 1 - t) * 4);
        }

        /** Half its width there. */
        private double half(double s, double t) {
            return 0.9 + 0.9 * noise(k.seed() + 1, s / 3.0, 0.5) + 1.2 * Math.pow(Math.abs(2 * t - 1), 4);
        }

        /**
         * How high the rock of crag {@code c}, at one of its ends, may stand at (x, z): no higher than the causeway where it
         * comes over the rim, then up a step a block toward the middle, its sides sloping; Integer.MAX_VALUE away from it.
         */
        int worn(SkyLayout.Crag c, int x, int z) {
            return worn(c, x, z, 3);
        }

        /** Whether feet go over (x, z) on crag {@code c}: the worn way and a step beside it, up to where it meets the crag's flat. */
        boolean walked(SkyLayout.Crag c, int x, int z) {
            return worn(c, x, z, 2) <= c.top() + 5; // the storms' relief never stands higher
        }

        private int worn(SkyLayout.Crag c, int x, int z, double most) {
            SkyLayout.Crag a = k.a(), b = k.b();
            double dx = b.x() - a.x(), dz = b.z() - a.z(), len = Math.sqrt(dx * dx + dz * dz), ux = dx / len, uz = dz / len;
            double s0 = a.radius() * 0.8, s1 = len - b.radius() * 0.8, rx = x - a.x(), rz = z - a.z(), s = rx * ux + rz * uz, off = -rx * uz + rz * ux;
            if (c.equals(a) ? s > s1 || s < 0 : s < s0 || s > len) return Integer.MAX_VALUE;
            double at = Math.max(s0, Math.min(s1, s)), t = (at - s0) / (s1 - s0), aside = Math.abs(off - drift(at, t)) - half(at, t);
            if (aside > most) return Integer.MAX_VALUE;
            return height(at, s0, s1) + (int) Math.floor(Math.abs(s - at)) + (aside <= 0 ? 0 : (int) Math.ceil(aside * 1.5));
        }

        /** The steepest a causeway may climb, blocks to a block: two stones corner to corner are a step apart. */
        private static final double STEEP = 0.68;

        /** Its height {@code s} along: it sags between the two crags' rims, and lies level over the crags themselves. */
        private int height(double s, double s0, double s1) {
            double r0 = Math.min(k.a().radius() * 1.22, s1), r1 = Math.max(r0 + 1, s1 - k.b().radius() * 0.42), rise = Math.abs(k.b().top() - k.a().top());
            // where the rims are too near each other for the climb, it starts further in; it never climbs two blocks in one
            while (rise > (r1 - r0) * STEEP * 0.6 && (r0 > s0 || r1 < s1)) {
                r0 = Math.max(s0, r0 - 1);
                r1 = Math.min(s1, r1 + 1);
            }
            double sag = Math.min(0.12, Math.max(0, STEEP - rise / (r1 - r0)) / 4);
            double t = Math.max(0, Math.min(1, (s - r0) / (r1 - r0)));
            return (int) Math.round(k.a().top() - 1 + (k.b().top() - k.a().top()) * t - (r1 - r0) * sag * (1 - (2 * t - 1) * (2 * t - 1)));
        }
    }

    // ---- the Halo ----

    /** The Halo's inner ring radius and spoke angle, from its seed. */
    public static double innerRing(SkyLayout.Halo h) {
        return 22 + SkyLayout.unit(SkyLayout.mix(h.seed() + 10)) * 4;
    }

    /** How much wider than its narrowest ring {@code k} is at bearing {@code a}: most halfway between two gaps, nothing by the spoke's landing. */
    static double swell(SkyLayout.Halo h, SkyDressing.Params dress, int k, double a) {
        double off = k == 0 ? (Math.abs(Math.IEEEremainder(a - spoke(h), Math.PI * 2)) - 0.35) / 0.35 : 1;
        if (off <= 0) return 0;
        off = Math.min(1, off);
        double t = Math.max(0, Math.min(1, (-0.05 - SkyDressing.gapWobble(h, k, a)) / 0.55));
        return dress.haloSwell() * t * t * (3 - 2 * t) * off * off * (3 - 2 * off) * (k == 0 ? 0.5 : 1);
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

    /** The ring spot a trip to a Fixed Star comes out on: the inner ring where the spoke meets it, {x, y, z} (y: the ring's top). */
    public static int[] haloLanding(SkyLayout.Halo h) {
        double a = spoke(h), r = innerRing(h);
        return new int[] {h.x() + (int) Math.round(Math.cos(a) * r), h.y() + tilt(h, 0, a), h.z() + (int) Math.round(Math.sin(a) * r)};
    }

    /** The Fixed Star's block, {x, y, z}. */
    public static int[] fixedStar(SkyLayout.Halo h) {
        return new int[] {h.x(), h.y() + STAR_RISE, h.z()};
    }

    /** The Halo: two or three broken, stepped rings of End Stone over Void Slate, a spoke to a platform, the Fixed Star in an End Rod crown. */
    public record HaloShape(SkyLayout.Halo h, SkyDressing.Params dress) implements Shape {
        @Override
        public void fill(int x0, int z0, Sink sink) {
            int rings = 2 + (int) (SkyLayout.unit(SkyLayout.mix(h.seed() + 1)) * 2);
            double[] radius = new double[rings];
            double[] width = new double[rings];
            radius[0] = innerRing(h);
            for (int k = 1; k < rings; k++) radius[k] = radius[k - 1] + 9 + SkyLayout.unit(SkyLayout.mix(h.seed() + 40 + k)) * 6;
            for (int k = 0; k < rings; k++) width[k] = 1.6 + SkyLayout.unit(SkyLayout.mix(h.seed() + 50 + k)) * 1.2;
            double sp = spoke(h);
            for (int x = Math.max(x0, h.x() - SkyLayout.HALO_REACH); x <= Math.min(x0 + 15, h.x() + SkyLayout.HALO_REACH); x++)
                for (int z = Math.max(z0, h.z() - SkyLayout.HALO_REACH); z <= Math.min(z0 + 15, h.z() + SkyLayout.HALO_REACH); z++) {
                    double dx = x - h.x(), dz = z - h.z(), d = Math.sqrt(dx * dx + dz * dz), a = Math.atan2(dz, dx);
                    for (int k = 0; k < rings; k++) {
                        // far from its gaps the ring swells outward into islets, strung on it like beads
                        double swell = Math.min(swell(h, dress, k, a), SkyLayout.HALO_REACH - 1 - radius[k] - width[k] / 2), wide = width[k] + swell, middle = radius[k] + swell / 2;
                        if (Math.abs(d - middle) > wide / 2) continue;
                        // 20-30% of each ring is gone, in a few long gaps (never at the spoke's landing)
                        boolean atSpoke = k == 0 && Math.abs(Math.IEEEremainder(a - sp, Math.PI * 2)) < 0.25;
                        int y = h.y() + tilt(h, k, a);
                        long bh = SkyLayout.hash(h.seed(), x, z, 0x6A95 + k);
                        if (SkyDressing.gap(h, k, a)) {
                            // the gaps: the ring's broken pieces still drift where it was
                            if (SkyLayout.unit(bh) < 0.07) sink.set(x, y + (int) (SkyLayout.unit(SkyLayout.mix(bh)) * 5) - 2, z, Mat.END_STONE); // a lone dark block reads as a hole in the sky
                            continue;
                        }
                        // the underside: Void Slate, deepest along the ring's middle, ragged
                        double mid = 1 - Math.abs(d - middle) / (wide / 2);
                        int under = (int) Math.round(mid * (1.5 + 1.1 * swell + 2.5 * noise(h.seed() + k, d / 3.0, a * radius[k] / 5.0)));
                        int back = k == 0 || swell < 2.5 ? 0 : (int) Math.round(mid * (swell - 1.5) * 0.9 * noise(h.seed() + 70 + k, x / 4.0, z / 4.0));
                        boolean moss = swell > 3 && mid > 0.25 && noise(h.seed() + 80 + k, x / 3.0, z / 3.0) > 0.62;
                        for (int q = 1; q <= under; q++) sink.set(x, y - q, z, swell > 2.5 && q <= 1 ? Mat.END_STONE : Mat.VOID_SLATE);
                        for (int q = 0; q <= back; q++) sink.set(x, y + q, z, q == back && moss ? Mat.BREATH_MOSS : Mat.END_STONE);
                        y += back;
                        double thin = width[k] / wide; // as many as on a ring that never swelled
                        if (mid > 0.4 && SkyLayout.unit(SkyLayout.mix(bh + 12)) < thin) SkyDressing.haloSpire(dress, h.seed() + k, x, z, y - back - under, sink);
                        // End Rods stand here and there on the ring, lamps enough to light the way round
                        if (mid > 0.5 && !atSpoke && SkyLayout.unit(SkyLayout.mix(bh + 9)) < 0.05 * thin) sink.set(x, y + 1, z, Mat.END_ROD);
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
            for (int k = 0; k < rings; k++) SkyDressing.haloCrystals(dress, h, k, radius[k], x0, z0, sink);
        }
    }

    // ---- brood rocks and islets ----

    /** How far an islet's rim wanders, as a share of its reach. */
    private static final double ISLET_RIM = 0.14;

    /**
     * How far out (dx, dz) from its middle lies on islet {@code r}: 0 the middle, 1 the rim. It is long and nosed toward its
     * star like a fish: blunt ahead, drawn out to a narrow tail behind.
     */
    static double isletSpread(SkyLayout.Rock r, double dx, double dz) {
        double c = Math.cos(r.head()), s = Math.sin(r.head()), u = dx * c + dz * s, v = dz * c - dx * s;
        double len = r.radius() * (u > 0 ? 1.1 : 1.6), wide = r.radius() * 0.86 * (u > 0 ? 1 : 1 - 0.5 * Math.min(1, -u / len));
        return Math.hypot(u / len, v / wide) / (1 + ISLET_RIM * wobble(r.seed(), Math.atan2(v, u)));
    }

    /** How far (x, z) lies toward the islet's star from its middle, as a share of its radius: about 1.1 at the nose, -1.6 at the tail. */
    private static double ahead(SkyLayout.Rock r, int x, int z) {
        return ((x - r.x()) * Math.cos(r.head()) + (z - r.z()) * Math.sin(r.head())) / r.radius();
    }

    /** How far (x, z) lies off an islet's middle line, as a share of its radius: up to about 0.9. */
    private static double aside(SkyLayout.Rock r, int x, int z) {
        return Math.abs((z - r.z()) * Math.cos(r.head()) - (x - r.x()) * Math.sin(r.head())) / r.radius();
    }

    /** An islet's top at (x, z): one long worn slope, up to a raised nose and down to the tail, a knuckle or two on the larger ones. */
    static int isletTop(SkyLayout.Rock r, int x, int z) {
        double u = ahead(r, x, z), v = aside(r, x, z), lift = u * Math.min(3, r.radius() * 0.36);
        lift += Math.min(4, r.radius() * 0.5) * Math.pow(Math.max(0, u - 0.25), 1.5) * (1 - 1.4 * v) - 1.2 * v * v; // the nose comes to a point, the back is rounded
        lift += 1.3 * (noise(r.seed() + 4, x / 3.0, z / 3.0) - 0.5); // so its steps wander, not run straight across
        if (r.radius() > 4) lift += 2.4 * Math.max(0, noise(r.seed() + 3, x / 3.5, z / 3.5) - 0.55) / 0.45 * Math.max(0, 1 - isletSpread(r, x - r.x(), z - r.z()));
        return r.top() + (int) Math.round(lift);
    }

    /** The farthest an islet's rim can lie from its middle. */
    static double farthest(SkyLayout.Rock r) {
        return r.radius() * 1.6 * (1 + ISLET_RIM);
    }

    /** How far islet {@code r} reaches at bearing {@code a}. */
    static double reach(SkyLayout.Rock r, double a) {
        double d = 1, c = Math.cos(a), s = Math.sin(a);
        while (d < farthest(r) && isletSpread(r, c * (d + 0.25), s * (d + 0.25)) <= 1) d += 0.25;
        return d;
    }

    /** The shortest way from islet {@code a}'s rim to {@code b}'s: its length, then the block (x, z) it leaves and the one it lands on. */
    static double[] hop(SkyLayout.Rock a, SkyLayout.Rock b) {
        int n = 24;
        double[] ra = new double[n], rb = new double[n], best = {Double.MAX_VALUE, 0, 0, 0, 0};
        for (int i = 0; i < n; i++) {
            ra[i] = reach(a, i * Math.PI * 2 / n);
            rb[i] = reach(b, i * Math.PI * 2 / n);
        }
        for (int i = 0; i < n; i++) {
            double c = Math.cos(i * Math.PI * 2 / n), s = Math.sin(i * Math.PI * 2 / n), ax = a.x() + c * ra[i], az = a.z() + s * ra[i];
            if (isletSpread(b, ax - b.x(), az - b.z()) <= 1) return new double[] {0, Math.round(ax), Math.round(az), Math.round(ax), Math.round(az)};
            for (int j = 0; j < n; j++) {
                double bx = b.x() + Math.cos(j * Math.PI * 2 / n) * rb[j], bz = b.z() + Math.sin(j * Math.PI * 2 / n) * rb[j], d = Math.hypot(ax - bx, az - bz);
                if (d < best[0]) best = new double[] {d, Math.round(ax), Math.round(az), Math.round(bx), Math.round(bz)};
            }
        }
        return best;
    }

    /** Stones that drift round each brood rock. */
    static final int PEBBLES = 3;

    /** The {@code k}th stone drifting round brood rock {@code r}: {x, y, z, about its half-width}. */
    static int[] pebble(SkyLayout.Rock r, int k) {
        long h = SkyLayout.mix(r.seed() + 101 + k);
        double a = SkyLayout.unit(h) * 6.283, dist = r.radius() + 3 + SkyLayout.unit(SkyLayout.mix(h + 9)) * 5;
        return new int[] {r.x() + (int) Math.round(Math.cos(a) * dist), r.top() - 6 + (int) (SkyLayout.unit(SkyLayout.mix(h + 17)) * 10), r.z() + (int) Math.round(Math.sin(a) * dist),
                1 + (int) (SkyLayout.unit(SkyLayout.mix(h + 23)) * 2)};
    }

    /** A small floating rock: a brood rock of the Wyrm Cradle (a nest bowl with Wyrm Eggs) or a shoal islet (maybe a Drift Crystal). */
    public record RockShape(SkyLayout.Rock r, SkyDressing.Params dress) implements Shape {
        @Override
        public void fill(int x0, int z0, Sink sink) {
            if (r.cradle()) {
                cradle(x0, z0, sink);
                SkyDressing.cots(dress, r, x0, z0, sink);
                return;
            }
            int reach = (int) Math.ceil(farthest(r));
            SkyDressing.Growth growth = SkyDressing.growth(dress, r);
            double pool = growth == SkyDressing.Growth.POOL ? SkyDressing.poolRadius(r) : 0;
            int level = pool > 0 ? poolLevel(pool) : 0;
            SkyDressing.Form form = SkyDressing.form(dress, r);
            for (int x = Math.max(x0, r.x() - reach); x <= Math.min(x0 + 15, r.x() + reach); x++)
                for (int z = Math.max(z0, r.z() - reach); z <= Math.min(z0 + 15, r.z() + reach); z++) {
                    double t = isletSpread(r, x - r.x(), z - r.z());
                    if (t > 1) continue;
                    int top = isletTop(r, x, z), bottom = isletBottom(x, z, t, top);
                    double off = Math.hypot(x - r.x(), z - r.z());
                    if (off <= pool + 1.5 && pool > 0) { // the pool's bowl: solid under it, a level bank all round it
                        top = off > pool ? level : level - (off < pool * 0.5 ? 2 : 1);
                        bottom = Math.min(bottom, level - 4);
                    }
                    double split = form == SkyDressing.Form.CLEFT ? SkyDressing.cleft(r, x, z) : 9;
                    if (split < 1.3) { // the cleft: deep in the middle, crystal grown along its floor
                        int floor = Math.max(bottom, top - 2 - (int) Math.round(4 * (1 - t)));
                        for (int y = bottom; y <= floor; y++) sink.set(x, y, z, y == floor && split < 0.8 ? Mat.SHELF_CRYSTAL : Mat.VOID_SLATE);
                        continue;
                    }
                    // End Stone, the fin's foot slate
                    int slate = r.top() - 1 - (int) Math.round(r.depth() * 0.45 + 2 * noise(r.seed() + 7, x / 3.0, z / 3.0));
                    for (int y = bottom; y <= top; y++) sink.set(x, y, z, y < slate || split <= 2.2 ? Mat.VOID_SLATE : Mat.END_STONE);
                    // Breath Moss drinks at a pool's bank, a patch here and there, never under the crystal
                    if (pool > 0 && off > pool && off <= pool + 3 && noise(r.seed() + 19, x / 3.0, z / 3.0) > 0.55 && Math.hypot(x - r.x() - pool - 1, z - r.z()) > 1.6) sink.set(x, top, z, Mat.BREATH_MOSS);
                    if (off <= pool && pool > 0) for (int y = top + 1; y <= level; y++) sink.set(x, y, z, Mat.TEARS);
                    if (t < 0.75) SkyDressing.vine(dress, r.seed(), x, z, bottom, dress.vines() * 2, sink);
                }
            java.util.function.IntBinaryOperator land = (x, z) -> isletTop(r, x, z);
            if (form == SkyDressing.Form.ARCH) SkyDressing.arch(r, land, x0, z0, sink);
            if (form == SkyDressing.Form.NEEDLES) SkyDressing.needles(r, land, x0, z0, sink);
            if (r.radius() >= 6) {
                wake(dress.pebbles(), x0, z0, sink);
                noseLight(form, land, x0, z0, sink);
            }
            if (growth == SkyDressing.Growth.CHORUS)
                for (SkyDressing.Stalk s : SkyDressing.chorus(r)) {
                    double t = isletSpread(r, s.x() - r.x(), s.z() - r.z());
                    if (t <= 0.9 && SkyDressing.clear(r, form, s)) SkyDressing.stalk(s, land, x0, z0, sink);
                }
            if (growth == SkyDressing.Growth.SPORE_PUFF && inChunk(r.x(), r.z(), x0, z0)) sink.set(r.x(), isletTop(r, r.x(), r.z()) + 1, r.z(), Mat.SPORE_PUFF);
            if (r.extra() > 0) {
                // the crystal stands in the middle, or on the bank of a pool there
                int cx = r.x() + (pool > 0 ? (int) Math.floor(pool + 1.4) : 0);
                if (inChunk(cx, r.z(), x0, z0)) sink.set(cx, (pool > 0 ? level : isletTop(r, cx, r.z())) + 1, r.z(), Mat.DRIFT_CRYSTAL);
            }
        }

        /** A light on a large islet's nose, to show the way to the star from far off: on whole ground, and none where an arch or a needle stands there. */
        private void noseLight(SkyDressing.Form form, java.util.function.IntBinaryOperator land, int x0, int z0, Sink sink) {
            for (double out = reach(r, r.head()); out > r.radius() * 0.6; out -= 0.5) {
                int x = r.x() + (int) Math.round(Math.cos(r.head()) * out), z = r.z() + (int) Math.round(Math.sin(r.head()) * out);
                if (isletSpread(r, x - r.x(), z - r.z()) > 1 || form == SkyDressing.Form.CLEFT && SkyDressing.cleft(r, x, z) < 1.3) continue;
                if (!inChunk(x, z, x0, z0)) return;
                boolean[] taken = {false};
                Sink look = (bx, by, bz, m) -> taken[0] |= bx == x && bz == z;
                if (form == SkyDressing.Form.ARCH) SkyDressing.arch(r, land, x0, z0, look);
                if (form == SkyDressing.Form.NEEDLES) SkyDressing.needles(r, land, x0, z0, look);
                if (!taken[0]) sink.set(x, land.applyAsInt(x, z) + 1, z, Mat.END_ROD);
                return;
            }
        }

        /** The height a pool of radius {@code pool} fills to: the mean of the land round it, which is levelled to it as its bank. */
        private int poolLevel(double pool) {
            int reach = (int) Math.ceil(pool + 1.5), n = 0, sum = 0;
            for (int x = r.x() - reach; x <= r.x() + reach; x++)
                for (int z = r.z() - reach; z <= r.z() + reach; z++) {
                    double off = Math.hypot(x - r.x(), z - r.z());
                    if (off <= pool || off > pool + 1.5) continue;
                    n++;
                    sum += isletTop(r, x, z);
                }
            return (int) Math.round(sum / (double) Math.max(1, n));
        }

        /** How far out (x, z) lies: 0 the middle, 1 the rim (which wobbles by {@code rough}). */
        private double spread(int x, int z, double rough) {
            double dx = x - r.x(), dz = z - r.z();
            return Math.sqrt(dx * dx + dz * dz) / (r.radius() * (1 + rough * wobble(r.seed(), Math.atan2(dz, dx))));
        }

        /** An islet's underside: a thin rim, a shallow hull, and along its middle a fin swept back toward the tail. */
        private int isletBottom(int x, int z, double t, int top) {
            double u = ahead(r, x, z), v = aside(r, x, z);
            double hull = 1 + 0.32 * r.depth() * (1 - t * t);
            double fin = u > -0.5 ? Math.max(0, 1 - (u + 0.5) / 1.1) : Math.max(0, 1 - (-0.5 - u) / 0.5);
            fin *= r.depth() * 0.6 * Math.max(0, 1 - v / 0.42) * (0.75 + 0.5 * noise(r.seed() + 5, x / 2.5, z / 2.5));
            return Math.min(top - 1, Math.max(dress.vineFloor(), top - Math.max(1, (int) Math.round(hull + fin))));
        }

        /**
         * A brood rock: a round nest bowl on a tapering keel. Its lip is a woven ring of End Stone Bricks and long bones, its
         * floor is lined with Breath Moss round the clutch, and curved tusks stand on the lip and close over the eggs.
         */
        private void cradle(int x0, int z0, Sink sink) {
            int R = r.radius(), reach = R + 3;
            double back = SkyLayout.unit(r.seed()) * 6.283;
            for (int x = Math.max(x0, r.x() - reach); x <= Math.min(x0 + 15, r.x() + reach); x++)
                for (int z = Math.max(z0, r.z() - reach); z <= Math.min(z0 + 15, r.z() + reach); z++) {
                    double t = spread(x, z, 0.12);
                    if (t > 1) continue;
                    long cell = SkyLayout.hash(r.seed(), x, z, 0xB07D);
                    // the bowl: flat in the middle, sweeping up to the lip
                    int floor = r.top() - 3 + (int) Math.round(3 * Math.pow(Math.min(1, t / 0.8), 2.6));
                    double keel = r.depth() * Math.pow(1 - t, 1.1) * (0.75 + 0.5 * noise(r.seed() + 5, x / 2.5, z / 2.5));
                    int bottom = floor - Math.max(1, (int) Math.round(keel + (t > 0.55 ? 3 * noise(r.seed() + 15, x / 1.6, z / 1.6) - 0.5 : 0))) - (t < 0.3 && SkyLayout.unit(cell) < 0.2 ? 3 : 0);
                    int skin = 1 + (int) (3.2 * noise(r.seed() + 17, x / 2.2, z / 2.2)); // a ragged edge where stone gives way to slate
                    for (int y = bottom; y <= floor; y++) {
                        Mat m = y > floor - skin ? Mat.END_STONE : Mat.VOID_SLATE;
                        sink.set(x, y, z, m);
                    }
                    if (t < 0.5 || t < 0.62 && SkyLayout.unit(SkyLayout.mix(cell + 7)) < 0.6) {
                        sink.set(x, floor, z, Mat.BREATH_MOSS);
                        if (t < 0.5 && SkyDressing.bloom(dress, r, x, z)) sink.set(x, floor + 1, z, Mat.BREATHBLOOM);
                    }
                    SkyDressing.vine(dress, r.seed(), x, z, bottom, t < 0.8 ? dress.vines() * 2 : 0, sink);
                    // the lip: a ring stepping up outward, highest behind the clutch
                    if (t > 0.64 && t <= 0.98) {
                        double a = Math.atan2(z - r.z(), x - r.x());
                        sink.set(x, floor + 1, z, Mat.END_STONE_BRICKS);
                        if (t > 0.76 && t < 0.92) sink.set(x, floor + 2, z, Mat.END_STONE_BRICKS);
                        if (t > 0.78 && t < 0.9 && Math.cos(a - back) + 0.5 * wobble(r.seed() + 13, a) > 0.35) sink.set(x, floor + 3, z, Mat.END_STONE_BRICKS);
                    }
                }
            // long bones woven into the lip, each laid along it and askew, its ends poking out
            int twigs = 6 + R / 2;
            for (int k = 0; k < twigs; k++) {
                long h = SkyLayout.mix(r.seed() + 60 + k);
                double a = (k + 0.7 * SkyLayout.unit(h)) * Math.PI * 2 / twigs, half = 2.2 + 1.8 * SkyLayout.unit(SkyLayout.mix(h + 1)), skew = (SkyLayout.unit(SkyLayout.mix(h + 2)) - 0.35) * 1.1;
                double d = R * (0.84 + 0.1 * SkyLayout.unit(SkyLayout.mix(h + 3))), y = r.top() + 2 + (k % 2), slope = (SkyLayout.unit(SkyLayout.mix(h + 4)) - 0.5) * 1.6;
                double mx = r.x() + Math.cos(a) * d, mz = r.z() + Math.sin(a) * d, ux = -Math.sin(a + skew), uz = Math.cos(a + skew);
                bone(x0, z0, sink, mx - ux * half, y - slope, mz - uz * half, mx + ux * half, y + slope, mz + uz * half);
            }
            // the tusks, tallest at the back of the nest
            int n = 6 + (int) (SkyLayout.unit(SkyLayout.mix(r.seed() + 3)) * 3);
            for (int k = 0; k < n; k++) {
                double a = back + (k + 0.3 * SkyLayout.unit(SkyLayout.mix(r.seed() + 30 + k))) * Math.PI * 2 / n;
                double lip = R * 0.86 * (1 + 0.12 * wobble(r.seed(), Math.IEEEremainder(a, Math.PI * 2)));
                int tall = 4 + (int) Math.round(R * 0.22 * (1 + Math.cos(a - back)));
                tusk(x0, z0, sink, r.x(), r.z(), Math.cos(a), Math.sin(a), lip, r.top() + 1, tall, 1.6 + R * 0.12);
            }
            // the clutch: three to five Wyrm Eggs in the bowl
            int[][] spots = {{0, 0}, {1, 1}, {-1, 1}, {1, -1}, {-1, 0}};
            int start = (int) (SkyLayout.unit(r.seed()) * 5);
            for (int k = 0; k < r.extra(); k++) {
                int[] s = spots[(start + k) % 5];
                int x = r.x() + s[0], z = r.z() + s[1];
                if (inChunk(x, z, x0, z0)) sink.set(x, r.top() - 2, z, Mat.WYRM_EGG);
            }
            pebbles(x0, z0, sink);
        }

        /** An islet's wake: stones trailing off behind its tail, the smallest last, below who lands on it and a Lith's berth. */
        private void wake(int n, int x0, int z0, Sink sink) {
            double c = Math.cos(r.head()), s = Math.sin(r.head()), from = reach(r, r.head() + Math.PI);
            for (int k = 0; k < n; k++) {
                long h = SkyLayout.mix(r.seed() + 101 + k);
                double back = from + 1.5 + 11.0 * (k + 0.5 * SkyLayout.unit(h)) / n, side = (SkyLayout.unit(SkyLayout.mix(h + 9)) - 0.5) * r.radius() * 0.9;
                double px = r.x() - c * back - s * side, pz = r.z() - s * back + c * side, size = 1.9 - 1.3 * k / n;
                int py = r.top() - 7 - k / 2 - (int) (SkyLayout.unit(SkyLayout.mix(h + 17)) * 3);
                for (int x = Math.max(x0, (int) px - 3); x <= Math.min(x0 + 15, (int) px + 3); x++)
                    for (int z = Math.max(z0, (int) pz - 3); z <= Math.min(z0 + 15, (int) pz + 3); z++) {
                        double u = (x - px) * c + (z - pz) * s, v = (z - pz) * c - (x - px) * s, q = Math.hypot(u / 1.5, v / 0.8);
                        if (q > size) continue;
                        for (int y = py - (int) Math.round((size - q) * 0.9); y <= py; y++) sink.set(x, y, z, y == py ? Mat.END_STONE : Mat.VOID_SLATE);
                    }
            }
        }

        /** Small stones drifting round a brood rock. */
        private void pebbles(int x0, int z0, Sink sink) {
            for (int k = 0; k < PEBBLES; k++) {
                long h = SkyLayout.mix(r.seed() + 101 + k);
                double a = SkyLayout.unit(h) * 6.283;
                int[] q0 = pebble(r, k);
                int px = q0[0], py = q0[1], pz = q0[2], pr = q0[3];
                for (int x = Math.max(x0, px - pr); x <= Math.min(x0 + 15, px + pr); x++)
                    for (int z = Math.max(z0, pz - pr); z <= Math.min(z0 + 15, pz + pr); z++) {
                        // ragged and longer one way, so no two are alike
                        double along = (x - px) * Math.cos(a) + (z - pz) * Math.sin(a), over = (z - pz) * Math.cos(a) - (x - px) * Math.sin(a);
                        double q = Math.hypot(along * 1.35, over * 0.85) + 0.9 * SkyLayout.unit(SkyLayout.hash(h, x, z, 0x9EB)) - 0.3;
                        if (q > pr && (x != px || z != pz)) continue;
                        for (int y = py - (int) Math.max(0, Math.round(pr - q)); y <= py; y++) sink.set(x, y, z, y == py ? Mat.END_STONE : Mat.VOID_SLATE);
                    }
            }
        }
    }
}
