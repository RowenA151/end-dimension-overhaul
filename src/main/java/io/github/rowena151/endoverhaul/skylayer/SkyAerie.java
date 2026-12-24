package io.github.rowena151.endoverhaul.skylayer;

import io.github.rowena151.endoverhaul.skylayer.SkyShapes.Mat;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The Elder Aerie (docs/22): the High Roost's dungeon. An elder Wyrm made it and Wyrms still brood in it (docs/23): what it
 * dug with claw and weight is round, raked and worn. The First it held carried stone up for it, and what they set is square,
 * level and lies along the world's own axes: the {@link Work#yard yard} they hauled to. One stands a short
 * causeway off a Roost's main crag, in one of three {@link Form forms}, with a Trial Core in its great nest and a Trial
 * Vault across from the way in. Pure maths like the rest of the sky: a whole Aerie is worked out once as a small volume
 * of blocks, kept a while, and each chunk takes its own share of it.
 *
 * <p>Inside, places are given as (al, h, ac): {@code al} blocks from the middle toward the main crag, {@code ac} across
 * that, {@code h} over the Aerie's {@link Aerie#base}.
 */
public final class SkyAerie {
    private SkyAerie() {}

    /** The three shapes an Aerie takes. */
    public enum Form {
        /** A hollow crag, its side torn open into a toothed mouth. */
        HOLLOW_CRAG(37, 23, 31, -24),
        /** An open nest in a crown of great claws, perches all round it. */
        CLAW_CROWN(41, 3, 24, 0),
        /** An elder's ribcage hung under a crag, its backbone winding down past two nests to a third. */
        HANGING_RIBCAGE(33, 39, 21, -39);

        /** How far it reaches from its middle; how far its base lies over the main crag's top; where the causeway comes in. */
        final int reach, rise, doorAt, doorH;

        Form(int reach, int rise, int doorAt, int doorH) {
            this.reach = reach;
            this.rise = rise;
            this.doorAt = doorAt;
            this.doorH = doorH;
        }

        public int reach() {
            return reach;
        }
    }

    /** What the layout is told of Aeries (config {@code skyLayer.elderAerie}). */
    public record Params(double chance, int gap, double hollowCrag, double clawCrown, double hangingRibcage, int eggs, int urns, int relief, double hoard, double captive) {
        public static final Params DEFAULT = new Params(1.0, 16, 1, 1, 1, 3, 2, 3, 0.75, 0.6);

        /** The form roll {@code u} in [0, 1) falls on, by the weights; the Hanging Ribcage if all are zero. */
        Form form(double u) {
            double at = u * (hollowCrag + clawCrown + hangingRibcage);
            return at < hollowCrag ? Form.HOLLOW_CRAG : at < hollowCrag + clawCrown ? Form.CLAW_CROWN : Form.HANGING_RIBCAGE;
        }
    }

    /** One Aerie: its middle, the y its heights count from, the bearing of the main crag, and what lies in its nests ({@code hoard}: a cracked vault too; {@code captive}: one of the Yoked in the yard). */
    public record Aerie(int x, int z, int base, Form form, double toward, int eggs, int urns, int relief, boolean hoard, boolean captive, long seed) {
        /** Whether anything of radius {@code r} round (px, pz) comes within {@code spare} of it. */
        boolean near(double px, double pz, double r, double spare) {
            return Math.hypot(px - x, pz - z) < form.reach + r + spare;
        }

        /** The Trial Core's block, {x, y, z}. */
        public int[] core() {
            return built(this).core;
        }

        /** The Trial Vault's block, {x, y, z}. */
        public int[] vault() {
            return built(this).vault;
        }

        /** Where the causeway steps onto it, {x, y, z} (the ground). */
        public int[] door() {
            return new int[] {x + (int) Math.round(Math.cos(toward) * form.doorAt), base + form.doorH, z + (int) Math.round(Math.sin(toward) * form.doorAt)};
        }
    }

    /**
     * The Aerie beside main crag {@code m} of a Roost centred on (cx, cz): at the first bearing round the crag that keeps it
     * between {@code inner} and {@code outer} of that centre; null when none does, or the Roost has none.
     */
    static Aerie site(Params p, long seed, SkyLayout.Crag m, int cx, int cz, int inner, int outer) {
        if (SkyLayout.unit(SkyLayout.mix(seed + 1)) >= p.chance()) return null;
        Form f = p.form(SkyLayout.unit(SkyLayout.mix(seed + 2)));
        double off = m.radius() * 1.22 + p.gap() + f.reach, first = SkyLayout.unit(SkyLayout.mix(seed + 3)) * Math.PI * 2;
        for (int k = 0; k < 48; k++) {
            double a = first + k * Math.PI / 24;
            int x = m.x() + (int) Math.round(Math.cos(a) * off), z = m.z() + (int) Math.round(Math.sin(a) * off);
            double d = Math.hypot(x - cx, z - cz);
            if (d - f.reach < inner || d + f.reach > outer) continue;
            return new Aerie(x, z, Math.min(m.top() + f.rise, 436), f, Math.atan2(m.z() - z, m.x() - x), p.eggs(), p.urns(), p.relief(),
                    SkyLayout.unit(SkyLayout.mix(seed + 5)) < p.hoard(), SkyLayout.unit(SkyLayout.mix(seed + 6)) < p.captive(), SkyLayout.mix(seed + 4));
        }
        return null;
    }

    /** The causeway from main crag {@code m} to {@code a}'s door. */
    static SkyLayout.Link way(SkyLayout.Crag m, Aerie a) {
        int[] d = a.door();
        return new SkyLayout.Link(m, new SkyLayout.Crag(d[0], d[2], d[1] + 1, 1, 0, false, a.seed()), SkyLayout.mix(a.seed() + 9));
    }

    /** An Aerie as the feature draws it, a chunk at a time. */
    public record AerieShape(Aerie a) implements SkyShapes.Shape {
        @Override
        public void fill(int x0, int z0, SkyShapes.Sink sink) {
            built(a).blocks.fill(x0, z0, sink);
        }
    }

    // ---- the volume ----

    /** The volume's half width, and its lowest and highest block over the base. */
    private static final int R = 44, LOW = -84, HIGH = 24;

    /** A finished Aerie: its blocks, and where its core and vault stand in the world. */
    private record Built(SkyVolume.Packed blocks, int[] core, int[] vault) {}

    private static final ConcurrentHashMap<Aerie, Built> BUILT = new ConcurrentHashMap<>();

    private static Built built(Aerie a) {
        Built b = BUILT.get(a);
        if (b != null) return b;
        if (BUILT.size() > 24) BUILT.clear();
        b = new Work(a).build();
        BUILT.putIfAbsent(a, b);
        return b;
    }

    /** One Aerie under construction. */
    private static final class Work {
        private final Aerie a;
        private final long s;
        private final double ux, uz;
        private final SkyVolume vol = new SkyVolume(R, LOW, HIGH);
        private int[] core, vault;

        Work(Aerie a) {
            this.a = a;
            s = a.seed();
            ux = Math.cos(a.toward());
            uz = Math.sin(a.toward());
        }

        Built build() {
            switch (a.form()) {
                case HOLLOW_CRAG -> hollowCrag();
                case CLAW_CROWN -> clawCrown();
                case HANGING_RIBCAGE -> hangingRibcage();
            }
            return new Built(vol.pack(a.x(), a.z(), a.base()), core, vault);
        }

        // ---- laying blocks ----

        private Mat get(int x, int h, int z) {
            return vol.get(x, h, z);
        }

        private void set(int x, int h, int z, Mat m) {
            vol.set(x, h, z, m);
        }

        private int gx(double al, double ac) {
            return (int) Math.round(al * ux - ac * uz);
        }

        private int gz(double al, double ac) {
            return (int) Math.round(al * uz + ac * ux);
        }

        private void put(double al, double h, double ac, Mat m) {
            set(gx(al, ac), (int) Math.round(h), gz(al, ac), m);
        }

        private Mat look(double al, double h, double ac) {
            return get(gx(al, ac), (int) Math.round(h), gz(al, ac));
        }

        private double n(int k, double x, double z) {
            return SkyShapes.noise(s + k * 7919L, x, z);
        }

        private double u(int k) {
            return SkyLayout.unit(SkyLayout.mix(s + 1000 + k));
        }

        private void ball(double al, double h, double ac, double r, Mat m) {
            int cx = gx(al, ac), cy = (int) Math.round(h), cz = gz(al, ac), q = (int) Math.ceil(r);
            for (int i = -q; i <= q; i++)
                for (int j = -q; j <= q; j++)
                    for (int k = -q; k <= q; k++) if (i * i + j * j + k * k <= r * r) set(cx + i, cy + j, cz + k, m);
        }

        /** Bone with its grain along the way (al, h, ac) runs. */
        private Mat grain(double al, double h, double ac) {
            double x = Math.abs(al * ux - ac * uz), z = Math.abs(al * uz + ac * ux);
            return Math.abs(h) >= Math.max(x, z) ? Mat.BONE : x > z ? Mat.BONE_X : Mat.BONE_Z;
        }

        private void line(double al, double h, double ac, double al2, double h2, double ac2) {
            Mat m = grain(al2 - al, h2 - h, ac2 - ac);
            int n = Math.max(1, (int) Math.ceil(Math.sqrt((al2 - al) * (al2 - al) + (h2 - h) * (h2 - h) + (ac2 - ac) * (ac2 - ac)) * 2));
            for (int i = 0; i <= n; i++) {
                double t = i / (double) n;
                put(al + (al2 - al) * t, h + (h2 - h) * t, ac + (ac2 - ac) * t, m);
            }
        }

        // ---- pieces the forms share ----

        /**
         * A floating crag, its rugged top at {@code top}: End Stone with thin obsidian bands like the
         * Roost's others (a small one goes without: a band broken up on it reads as holes), moss in patches. Its keel runs {@code depth} down under the middle; its sides stand {@code wall}
         * deep nearly out to the rim (0: it tapers from the rim on).
         */
        private void crag(int k, double al, int top, double ac, double r, double depth, double wall) {
            int ox = gx(al, ac), oz = gz(al, ac), q = (int) (r * 1.2) + 1;
            for (int x = -q; x <= q; x++)
                for (int z = -q; z <= q; z++) {
                    double b = Math.atan2(z, x), t = Math.hypot(x, z) / (r * (0.86 + 0.34 * n(k + 1, 3 + 2.2 * Math.cos(b), 3 + 2.2 * Math.sin(b))));
                    if (t > 1) continue;
                    int hi = (int) Math.round(3.5 * (n(k, (ox + x) / 7.0, (oz + z) / 7.0) - 0.4) - (t > 0.85 ? 2 : 0));
                    double rough = n(k + 2, (ox + x) / 3.5, (oz + z) / 3.5);
                    int lo = (int) Math.round(hi - 2 - Math.max(depth * Math.pow(1 - t, 1.15) * (0.6 + 0.75 * rough), wall * (1 - Math.pow(t, 4)) * (0.85 + 0.3 * rough)));
                    for (int y = lo; y <= hi; y++)
                        set(ox + x, top + y, oz + z, y < -3 && r > 10 && t > 0.4 && Math.floorMod(y + (int) (3 * n(k + 3, x / 14.0, z / 14.0)), 8) == 0 ? Mat.OBSIDIAN : Mat.END_STONE);
                    if (t < 0.8 && n(k + 4, (ox + x) / 5.0, (oz + z) / 5.0) > 0.7) set(ox + x, top + hi, oz + z, Mat.BREATH_MOSS);
                }
        }

        /** The highest block of the column at (al, ac) no higher than {@code from}; {@link #LOW} if none. */
        private int ground(double al, double ac, int from) {
            int h = from;
            while (h > LOW && look(al, h, ac) == null) h--;
            return h;
        }

        /** What a nest's rim is woven of at (x, z) from the middle: stone raked together, rubble, and long bones laid along it. */
        private Mat weave(int x, int h, int z, double b) {
            double w = n(42, b * 5 + 40, h * 1.7 + 40);
            if (w > 0.6) return Math.abs(Math.sin(b)) > 0.7071 ? Mat.BONE_X : Mat.BONE_Z;
            return n(43, (x + h) / 1.8 + 60, (z - h) / 1.8 + 60) > 0.52 ? Mat.END_COBBLE : Mat.END_STONE;
        }

        /** A nest: a bowl of radius {@code r}, its flat floor at {@code h}, a woven rim two high set with bone. */
        private void bowl(double al, int h, double ac, double r) {
            int ox = gx(al, ac), oz = gz(al, ac), q = (int) r + 2;
            for (int x = -q; x <= q; x++)
                for (int z = -q; z <= q; z++) {
                    double d = Math.hypot(x, z) + 0.7 * (n(40, (x + ox) / 2.0, (z + oz) / 2.0) - 0.5);
                    if (d > r + 0.6) continue;
                    int rise = d > r - 0.4 ? 2 : d > r - 1.5 ? 1 : 0;
                    for (int y = -1 - (int) Math.round(r * 0.3 * (1 - d / r)); y <= rise; y++) {
                        boolean floor = rise == 0 && y == 0;
                        set(ox + x, h + y, oz + z, floor ? n(41, (x + ox) / 3.0, (z + oz) / 3.0) > 0.68 ? Mat.BREATH_MOSS : Mat.END_STONE
                                : rise == 0 ? Mat.END_STONE : weave(x, y, z, Math.atan2(z, x)));
                    }
                    if (rise == 2 && Math.floorMod(x * 31 + z * 17, 6) == 0) set(ox + x, h + 3, oz + z, Mat.BONE);
                }
        }

        /** The Trial Core on its dais in the middle, on a floor at {@code h}. */
        private void core(int h) {
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) set(x, h, z, Mat.END_STONE_BRICKS);
            set(0, h + 1, 0, Mat.TRIAL_CORE);
            core = new int[] {a.x(), a.base() + h + 1, a.z()};
        }

        /** The Trial Vault at (al, ac) on a floor at {@code h}, its face to the core. */
        private void vault(double al, int h, double ac) {
            int x = gx(al, ac), z = gz(al, ac);
            set(x, h, z, Mat.END_STONE_BRICKS);
            for (int y = 2; y <= 3; y++) set(x, h + y, z, null);
            set(x, h + 1, z, Math.abs(x) >= Math.abs(z) ? x > 0 ? Mat.TRIAL_VAULT_WEST : Mat.TRIAL_VAULT_EAST : z > 0 ? Mat.TRIAL_VAULT_NORTH : Mat.TRIAL_VAULT_SOUTH);
            vault = new int[] {a.x() + x, a.base() + h + 1, a.z() + z};
        }

        /**
         * The lie of the arena's floor at {@code h}, worn by the elder that slept there in one of three ways; {@code way} is the
         * bearing of the way in, off the one to the main crag.
         */
        private void relief(int h, double reach, double way) {
            double c = Math.cos(way), d = Math.sin(way), big = reach / 11;
            java.util.function.DoubleBinaryOperator lie = switch ((int) (u(95) * 3)) {
                // two wallows, where its weight wore the ground down on either side
                case 0 -> (al, ac) -> -Math.max(0, 4.4 * big - Math.min(Math.hypot(al, ac - 6.5 * big), Math.hypot(al, ac + 6.5 * big)));
                // furrows its claws raked through the floor, in from the way in and past the core on both sides
                case 1 -> (al, ac) -> {
                    double bend = Math.abs(ac + 0.8 * Math.sin(al * 0.35)), deep = 2.8 - Math.min(Math.abs(bend - 4.6), Math.abs(bend - 9.4));
                    return -Math.max(0, Math.min(deep, Math.min(al + reach - 3, reach - 1 - al)));
                };
                // the ridge it pushed up round itself, lying coiled: once round, from beside the core out to the side
                default -> (al, ac) -> {
                    double t = Math.atan2(ac, al), out = 4.6 + 5.4 * big * (t < 0 ? t + Math.PI * 2 : t) / (Math.PI * 2), high = 2.9 - 1.1 * Math.abs(Math.hypot(al, ac) - out);
                    return Math.max(0, al > 0 ? Math.min(high, Math.abs(ac) - 1.5) : high);
                };
            };
            vol.relief(h, reach, a.relief(), Mat.END_STONE, (x, z) -> {
                double al = x * ux + z * uz, ac = z * ux - x * uz;
                return lie.applyAsDouble(al * c + ac * d, ac * c - al * d);
            });
        }

        /** The elder's hoard, if it kept one: a cracked vault on a floor at {@code h}, facing (al2, ac2). */
        private void hoard(double al, int h, double ac, double al2, double ac2) {
            if (!a.hoard()) return;
            double dal = al2 - al, dac = ac2 - ac;
            put(al, h, ac, Mat.END_STONE_BRICKS);
            put(al, h + 1, ac, SkyVolume.cracked(dal * ux - dac * uz, dal * uz + dac * ux));
            for (int y = 2; y <= 3; y++) put(al, h + y, ac, null);
        }

        /** Numbers below {@code n} in a seeded order. */
        private int[] order(int n, int k) {
            int[] out = new int[n];
            for (int i = 0; i < n; i++) {
                int j = (int) (u(k + i) * (i + 1));
                out[i] = out[j];
                out[j] = i;
            }
            return out;
        }

        /** Five spires of rock leaning out over a crag's top, from bearing {@code from} on and {@code turn} apart, {@code r} to {@code r + spread} out. */
        private void spires(double from, double turn, double r, double spread) {
            for (int k = 0; k < 5; k++) {
                double b = from + k * turn, out = r + u(k + 80) * spread, tall = 5 + u(k + 85) * 6;
                for (double h = -2; h <= tall; h += 0.5) {
                    double t = Math.max(0, h) / tall;
                    ball(Math.cos(b) * (out + 3 * t * t), h, Math.sin(b) * (out + 3 * t * t), 3 - 2.4 * t, Mat.END_STONE);
                }
            }
        }

        /** Two tusks curving in over a vault at (al, ac) on a floor at {@code h}. */
        private void tusks(double al, int h, double ac) {
            for (int side = -1; side <= 1; side += 2)
                for (double t = 0; t <= 1; t += 0.05) ball(al, h + 8 * t, ac + side * (3.8 - 2.6 * t * t), 1.4 - 0.4 * t, Mat.BONE);
        }

        /** A cluster of Stormglass standing on whatever is highest at (al, ac) up to {@code from}: a tall shard and two short ones. None grows on what is kept there. */
        private void glass(double al, double ac, int from, int tall) {
            for (int[] q : new int[][] {{0, 0, tall}, {1, 0, tall - 1}, {0, 1, tall - 2}}) {
                int x = gx(al, ac) + q[0], z = gz(al, ac) + q[1], h = from;
                while (h > LOW && get(x, h, z) == null) h--;
                if (h == LOW || from - h > 8 || SkyVolume.kept(get(x, h, z))) continue;
                for (int y = 1; y <= q[2]; y++) set(x, h + y, z, y == q[2] ? Mat.STORMGLASS_TIP : Mat.STORMGLASS);
            }
        }

        /** The first air under the solid at (al, ac) going down from {@code from}; {@link #LOW} if there is none solid within 30. */
        private int under(double al, double ac, int from) {
            int h = from;
            while (h > from - 30 && look(al, h, ac) == null) h--;
            if (look(al, h, ac) == null) return LOW;
            while (h > LOW && look(al, h, ac) != null) h--;
            return h;
        }

        /** Whether the {@code len} blocks down from {@code h} are open. */
        private boolean clear(double al, int h, double ac, int len) {
            for (int y = 0; y < len; y++) if (h - y <= LOW || look(al, h - y, ac) != null) return false;
            return true;
        }

        /** A spike of Shelf Crystal hanging from the underside over (al, ac). */
        private void spike(double al, double ac, int from, int len) {
            int h = under(al, ac, from);
            if (h == LOW || !clear(al, h, ac, len + 4)) return;
            for (int y = 0; y < len; y++) put(al, h - y, ac, Mat.SHELF_CRYSTAL);
            put(al, h - len, ac, Mat.CRYSTAL_CLUSTER_DOWN);
        }

        /** A Driftvine of {@code len} hanging from the underside over (al, ac), some of it in berry. */
        private void vine(double al, double ac, int from, int len, int k) {
            int h = under(al, ac, from);
            if (h == LOW || !clear(al, h, ac, len + 1)) return;
            for (int y = 0; y < len; y++) put(al, h - y, ac, y == len - 1 ? Mat.VINE_TIP : u(k * 31 + y) < 0.3 ? Mat.VINE_RIPE : Mat.VINE);
        }

        /** A chain from the top of what stands at (al, ac) up to what is over it, if anything is within {@code most}. */
        private void chain(double al, double ac, int from, int most) {
            int h = ground(al, ac, from) + 1, to = h;
            while (to < HIGH && to - h < most && look(al, to, ac) == null) to++;
            if (h <= LOW + 1 || look(al, to, ac) == null || to - h < 4) return;
            for (int y = h; y < to; y++) put(al, y, ac, Mat.CHAIN);
        }

        // ---- what the elder did there ----

        /** Its midden about (al, ac): long bones of what it ate, dropped across each other, and the ribs of one still standing. */
        private void midden(double al, double ac, int from, double r, double lie) {
            int bones = (int) (r * 3);
            for (int k = 0; k < bones; k++) {
                double at = u(300 + k) * 6.283, out = r * Math.sqrt(u(320 + k)), x = al + Math.cos(at) * out, z = ac + Math.sin(at) * out, way = u(340 + k) * 6.283, len = 1 + u(360 + k) * 2;
                int g = ground(x, z, from);
                if (g > LOW && from - g < 8) line(x, g + 1, z, x + Math.cos(way) * len, g + 1, z + Math.sin(way) * len);
            }
            double c = Math.cos(lie), d = Math.sin(lie);
            for (int k = -1; k <= 1; k++)
                for (int side = -1; side <= 1; side += 2) {
                    double x = al + c * k * 2, z = ac + d * k * 2;
                    int g = ground(x, z, from);
                    if (g == LOW || from - g > 8) continue;
                    int tall = k == 1 && side > 0 ? 1 : 3;
                    for (int y = 1; y <= tall; y++) put(x - d * side * (y == 3 ? 1 : 1.7), g + y, z + c * side * (y == 3 ? 1 : 1.7), Mat.BONE);
                }
        }

        /** Ground its breath has gone over, in a fan from (al, ac) toward bearing {@code b}. */
        private void scorch(double al, double ac, int from, double b, double len) {
            for (double r = 0; r <= len; r += 0.4)
                for (double t = -0.5; t <= 0.5; t += 0.04) {
                    double x = al + Math.cos(b + t) * r, z = ac + Math.sin(b + t) * r;
                    int g = ground(x, z, from);
                    if (g == LOW || from - g > 6 || look(x, g, z) != Mat.END_STONE && look(x, g, z) != Mat.BREATH_MOSS) continue;
                    if (Math.abs(t) * 2 + r / len * 0.5 + 0.8 * (n(44, x / 2 + 60, z / 2 + 60) - 0.5) < 0.85) put(x, g, z, Mat.SCORCHED);
                }
        }

        /** Its eggs, lying together in slough on a floor at {@code h}, and beside them two hollows worn by whoever lay there to keep them. */
        private void clutch(double al, int h, double ac, double b) {
            int[][] lie = {{0, 0}, {1, 0}, {0, 1}, {-1, 0}, {0, -1}, {1, 1}};
            int ox = gx(al, ac), oz = gz(al, ac);
            for (int x = -2; x <= 2; x++)
                for (int z = -2; z <= 2; z++) if (Math.abs(x) + Math.abs(z) < 4 && look2(ox + x, h, oz + z)) set(ox + x, h, oz + z, Mat.SLOUGH);
            for (int k = 0; k < a.eggs(); k++) {
                int x = ox + lie[k][0], z = oz + lie[k][1];
                set(x, h, z, Mat.SLOUGH);
                set(x, h + 1, z, Mat.WYRM_EGG);
                set(x, h + 2, z, null);
            }
            for (int side = -1; side <= 1; side += 2) cot(al + Math.cos(b + side * 0.75) * 2.7, h, ac + Math.sin(b + side * 0.75) * 2.7);
        }

        /** Whether there is bare ground at (x, h, z) with nothing on it. */
        private boolean look2(int x, int h, int z) {
            return get(x, h, z) != null && get(x, h + 1, z) == null;
        }

        /** A hollow worn a block deep into the ground about height {@code h}, the slough of whoever sleeps there in it: a Wyrm's nook. */
        private void cot(double al, int h, double ac) {
            int x = gx(al, ac), z = gz(al, ac), from = h + 3;
            while (from > h - 4 && get(x, from, z) == null) from--;
            h = from;
            if (!look2(x, h, z)) return;
            for (int[] q : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) if (get(x + q[0], h, z + q[1]) == null || get(x + q[0], h, z + q[1]) == Mat.WYRM_EGG) return;
            set(x, h, z, null);
            set(x, h - 1, z, Mat.SLOUGH);
        }

        /** What it brought home, heaped on a floor at {@code h} by the cracked vault: scales, crystal, and pieces of the cities it tore them from. */
        private void loot(double al, int h, double ac, double b) {
            Mat[] kept = {Mat.PURPUR_PILLAR, Mat.HOARD, Mat.PURPUR, Mat.SCALE_HEAP, Mat.HOARD, Mat.CRUMBLED_PURPUR};
            for (int k = 0; k < kept.length; k++) {
                double at = b + (k < 3 ? 1 : -1) * (0.95 + 0.42 * (k % 3)), r = 2.9;
                int x = gx(al + Math.cos(at) * r, ac + Math.sin(at) * r), z = gz(al + Math.cos(at) * r, ac + Math.sin(at) * r);
                if (!look2(x, h, z) || beside(x, h + 1, z)) continue;
                set(x, h + 1, z, kept[k]);
                if (kept[k] == Mat.PURPUR_PILLAR && get(x, h + 2, z) == null) set(x, h + 2, z, Mat.PURPUR);
            }
        }

        /** Whether what is kept for whoever comes stands right beside (x, h, z): its face must stay free. */
        private boolean beside(int x, int h, int z) {
            return SkyVolume.kept(get(x + 1, h, z)) || SkyVolume.kept(get(x - 1, h, z)) || SkyVolume.kept(get(x, h, z + 1)) || SkyVolume.kept(get(x, h, z - 1));
        }

        // ---- what the First it held did there ----

        /**
         * The yard the captives hauled to, square on the world's axes: seven by seven, its floor at {@code h} about (cx, cz) from
         * the middle, open toward (dx, dz), where a gantry stands over the drop with the last load still on its chain. Their
         * stone is stacked in it and their rubble heaped, their urns stand along the wall, and the one they have become is still there.
         */
        private void yard(int cx, int h, int cz, int dx, int dz) {
            for (int o = -3; o <= 3; o++)
                for (int c = -3; c <= 3; c++) {
                    for (int y = 1; y <= 5; y++) yardSet(cx, h + y, cz, dx, dz, o, c, null);
                    boolean edge = Math.max(Math.abs(o), Math.abs(c)) == 3;
                    yardSet(cx, h, cz, dx, dz, o, c, !edge && u(400 + o * 7 + c) < 0.25 ? Mat.CRACKED_BRICKS : Mat.END_STONE_BRICKS);
                    // corbelled out where there is no rock under it
                    for (int y = 1; y <= (edge ? 1 : 2); y++) if (yardGet(cx, h - y, cz, dx, dz, o, c) == null) yardSet(cx, h - y, cz, dx, dz, o, c, y == 1 ? Mat.END_STONE_BRICKS : Mat.END_COBBLE);
                }
            // the stone they brought, stacked: the top course half used
            for (int o = 0; o <= 2; o++) for (int c = 2; c <= 3; c++) for (int y = 1; y <= 3; y++) if (y < 3 && (o < 2 || c == 3) || o == 0) yardSet(cx, h + y, cz, dx, dz, o, c, Mat.END_STONE_BRICKS);
            yardSet(cx, h + 1, cz, dx, dz, -3, 3, Mat.END_COBBLE);
            // what they kept of their own, against the other side
            for (int k = 0; k < a.urns(); k++) yardSet(cx, h + 1, cz, dx, dz, k - 1, -3, Mat.URN);
            // the gantry
            for (int side = -1; side <= 1; side += 2) for (int y = 1; y <= 3; y++) yardSet(cx, h + y, cz, dx, dz, 3, 2 * side, Mat.BRICK_POST);
            for (int c = -2; c <= 2; c++) yardSet(cx, h + 4, cz, dx, dz, 3, c, Mat.END_STONE_BRICKS);
            for (int o = 4; o <= 5; o++) yardSet(cx, h + 4, cz, dx, dz, o, 0, Mat.END_STONE_BRICKS);
            int len = 0, down = 0;
            while (len < 16 && yardClear(cx, h + 3 - len, cz, dx, dz)) len++;
            while (down < 16 && h + 3 - down > LOW + 3 && yardGet(cx, h + 3 - down, cz, dx, dz, 5, 0) == null) down++;
            // the last load: hanging over the drop, or set down on the rock where that runs out under the arm
            int hang = Math.min(len - 3, 8 + (int) (u(410) * 5));
            if (hang < 7) hang = Math.max(1, Math.min(down - 1, 10));
            for (int y = 0; y < hang; y++) yardSet(cx, h + 3 - y, cz, dx, dz, 5, 0, Mat.CHAIN);
            for (int o = 4; o <= 6; o++)
                for (int c = -1; c <= 1; c++) {
                    if (yardGet(cx, h + 3 - hang, cz, dx, dz, o, c) == null) yardSet(cx, h + 3 - hang, cz, dx, dz, o, c, o == 5 && c == 0 ? Mat.END_STONE_BRICKS : Mat.PURPUR_SLAB);
                    if ((c != 0 || o == 4) && (c < 1 || o == 4) && yardGet(cx, h + 4 - hang, cz, dx, dz, o, c) == null) yardSet(cx, h + 4 - hang, cz, dx, dz, o, c, Mat.END_STONE_BRICKS);
                }
            yardSet(cx, h + 1, cz, dx, dz, -3, -3, Mat.BRICK_POST);
            yardSet(cx, h + 2, cz, dx, dz, -3, -3, Mat.END_ROD);
            if (a.captive()) yardSet(cx, h + 1, cz, dx, dz, 0, 0, Mat.YOKED);
        }

        /** Whether a load three across has room at that height under the gantry's arm. */
        private boolean yardClear(int cx, int h, int cz, int dx, int dz) {
            if (h <= LOW + 2) return false;
            for (int o = 4; o <= 6; o++) for (int c = -1; c <= 1; c++) if (yardGet(cx, h, cz, dx, dz, o, c) != null) return false;
            return true;
        }

        /** Sets a block of a yard: {@code o} out toward its open side, {@code c} across. */
        private void yardSet(int cx, int h, int cz, int dx, int dz, int o, int c, Mat m) {
            set(cx + dx * o - dz * c, h, cz + dz * o + dx * c, m);
        }

        private Mat yardGet(int cx, int h, int cz, int dx, int dz, int o, int c) {
            return get(cx + dx * o - dz * c, h, cz + dz * o + dx * c);
        }

        /** Of the four ways of the world, the one nearest to bearing (al, ac). */
        private int[] square(double al, double ac) {
            double x = al * ux - ac * uz, z = al * uz + ac * ux;
            return Math.abs(x) >= Math.abs(z) ? new int[] {x > 0 ? 1 : -1, 0} : new int[] {0, z > 0 ? 1 : -1};
        }

        // ---- C: the Hanging Ribcage ----

        /** The great nest's floor, and how the backbone winds: its radius, and radians turned for each block down. */
        private static final int NEST_FLOOR = -52;
        private static final double SPINE_R = 13, TURN = 0.169;

        private static double spineAngle(double h) {
            return (Form.HANGING_RIBCAGE.doorH - h) * TURN;
        }

        /** The backbone's distance from the middle at height {@code h}: it comes in over the rim to the nest's floor. */
        private static double spineRadius(double h) {
            return h > -46 ? SPINE_R : SPINE_R - (-46 - h) / 6 * 4.5;
        }

        private void hangingRibcage() {
            crag(1, 0, 0, 0, 26, 12, 7);
            // the ribs, two of them snapped; the way in lies between two at the causeway's height
            double door = (-4 - Form.HANGING_RIBCAGE.doorH) / 64.0;
            int snap = 1 + (int) (u(200) * 4), snap2 = 5 + (int) (u(201) * 4);
            for (int k = 0; k < 10; k++) {
                boolean snapped = k == snap || k == snap2;
                double gap = 0.3 + 0.25 * u(k);
                for (double f = 0; f <= 1; f += 0.006) {
                    if (snapped && f > gap && f < gap + 0.2) continue;
                    double b = (k + 0.5) * Math.PI / 5 + (f - door) * 0.35, r = 2 + 19 * Math.pow(Math.sin(Math.PI * (0.25 + 0.75 * f)), 0.6);
                    ball(Math.cos(b) * r, -4 - 64 * f, Math.sin(b) * r, 1.7 - 0.9 * f, Mat.BONE);
                }
            }
            // where they meet: the breastbone and what is left of the tail
            for (int h = 0; h <= 11; h++) ball(0, -68 - h, 0, Math.max(0.5, 2.6 - h * 0.2), h % 4 == 3 ? Mat.OBSIDIAN : Mat.BONE);
            // three nests, one under the other, and the throat in the crag the backbone comes down through
            int[] nests = {-23, -33};
            for (int h : nests) bowl(Math.cos(spineAngle(h)) * 4.5, h, Math.sin(spineAngle(h)) * 4.5, 5.5);
            bowl(0, NEST_FLOOR, 0, 13);
            throat(NEST_FLOOR);
            for (int h : nests) {
                double c = Math.cos(spineAngle(h)), d = Math.sin(spineAngle(h));
                for (double r = 0; r <= 4.5; r += 0.5) // clear over the nest, where the crag's keel comes low
                    for (double t = 0; t < 6.3; t += 0.1) for (int y = 1; y <= 5; y++) if (r < 4) put(c * 4.5 + Math.cos(t) * r, h + y, d * 4.5 + Math.sin(t) * r, null);
                for (double r = 7.5; r <= 12.5; r += 0.5)
                    for (double o = -1; o <= 1; o += 0.5) {
                        for (int y = 1; y <= 3; y++) if (r < 11) put(c * r - d * o, h + y, d * r + c * o, null);
                        put(c * r - d * o, h, d * r + c * o, Mat.END_STONE_BRICKS);
                    }
            }
            backbone(NEST_FLOOR);
            // the landing: the causeway steps in between the ribs onto the backbone
            for (double al = 11.5; al <= 22; al += 0.5)
                for (double ac = -1.5; ac <= 1.5; ac += 0.5) {
                    for (int y = 1; y <= 4; y++) if (al > 15) put(al, Form.HANGING_RIBCAGE.doorH + y, ac, null);
                    put(al, Form.HANGING_RIBCAGE.doorH, ac, Mat.END_STONE_BRICKS);
                }
            // tusks over the throat's mouth on the crag's top, so it is seen from the air
            double top = spineAngle(1), tc = Math.cos(top), ts = Math.sin(top);
            for (int side = -1; side <= 1; side += 2)
                for (double t = 0; t <= 1; t += 0.05) {
                    double r = SPINE_R + side * 4.2 * Math.cos(t * Math.PI / 2);
                    ball(tc * r, -1 + 9 * Math.sin(t * Math.PI / 2), ts * r, 1.1 - 0.5 * t, Mat.BONE);
                }
            glass(tc * 18 - ts * 2, ts * 18 + tc * 2, 8, 4);
            spires(top + 1.1, 1.02, 11, 7);
            throat(-12); // a spire may have grown over its mouth
            backbone(-12);
            // the great nest: core, and the vault in the elder's jaws across from where the backbone comes down
            double in = spineAngle(NEST_FLOOR) + Math.PI;
            core(NEST_FLOOR);
            skull(in, NEST_FLOOR);
            vault(Math.cos(in) * 11, NEST_FLOOR, Math.sin(in) * 11);
            // what lies in the nests over it
            double b0 = spineAngle(nests[0]), b1 = spineAngle(nests[1]);
            int store = u(202) < 0.5 ? 0 : 1; // the nest with the hoard; the other has the eggs
            for (int k = 0; k < 2; k++) {
                double b = spineAngle(nests[k]), al = Math.cos(b) * 4.5, ac = Math.sin(b) * 4.5, side = b + (u(203) < 0.5 ? 1 : -1) * Math.PI / 2;
                if (k == store) {
                    hoard(al + Math.cos(side) * 3.2, nests[k], ac + Math.sin(side) * 3.2, al, ac);
                    loot(al, nests[k], ac, side);
                } else clutch(al - Math.cos(b) * 1.2, nests[k], ac - Math.sin(b) * 1.2, b + Math.PI);
            }
            // light, chains, and what has grown
            for (int side = -1; side <= 1; side += 2) glass(Math.cos(in + side * 1.0) * 12.6, Math.sin(in + side * 1.0) * 12.6, NEST_FLOOR + 5, 4);
            glass(Math.cos(in + Math.PI - 0.7) * 12.6, Math.sin(in + Math.PI - 0.7) * 12.6, NEST_FLOOR + 5, 3);
            glass(Math.cos(b0 + Math.PI - 1.2) * 5.3 + Math.cos(b0) * 4.5, Math.sin(b0 + Math.PI - 1.2) * 5.3 + Math.sin(b0) * 4.5, nests[0] + 4, 3);
            glass(Math.cos(b1 + Math.PI + 1.2) * 5.3 + Math.cos(b1) * 4.5, Math.sin(b1 + Math.PI + 1.2) * 5.3 + Math.sin(b1) * 4.5, nests[1] + 4, 3);
            for (int k = 0; k < 4; k++) {
                double b = in + 0.5 + k * Math.PI / 2;
                chain(Math.cos(b) * 12.4, Math.sin(b) * 12.4, NEST_FLOOR + 4, 46);
                for (int q = 0; q < 2; q++) {
                    double o = spineAngle(nests[q]), t = o + Math.PI / 2 * k + 0.8;
                    chain(Math.cos(o) * 4.5 + Math.cos(t) * 5, Math.sin(o) * 4.5 + Math.sin(t) * 5, nests[q] + 4, 30);
                }
            }
            for (int k = 0; k < 14; k++) {
                double b = k * 2.4, r = 4 + k * 1.2;
                spike(Math.cos(b) * r, Math.sin(b) * r, 2, 1 + k % 3);
            }
            for (int k = 0; k < 14; k++) {
                double b = k * 2.4 + 1, r = 3 + k * 0.7;
                vine(Math.cos(b) * r, Math.sin(b) * r, k % 2 == 0 ? NEST_FLOOR : nests[k / 2 % 2], 3 + (int) (u(k + 60) * 6), k);
            }
            // the living bring their dead elder scales, and lay them at its jaws
            for (int side = -1; side <= 1; side += 2) offering(Math.cos(in + side * 0.42) * 9.5, NEST_FLOOR, Math.sin(in + side * 0.42) * 9.5);
            // the captives' yard, on the crag's top between two of its spires, over the rim
            double yb = top + 2.63;
            int[] out = square(Math.cos(yb), Math.sin(yb));
            int yx = gx(Math.cos(yb) * 18, Math.sin(yb) * 18), yz = gz(Math.cos(yb) * 18, Math.sin(yb) * 18);
            int lies = level(yx, yz);
            yard(yx, lies, yz, out[0], out[1]);
            for (int k = 1; k <= 6; k++) // where it is cut into higher ground, steps up out of it
                for (int c = -1; c <= 1; c++) for (int y = lies + k + 1; y <= lies + k + 4; y++) yardSet(yx, y, yz, out[0], out[1], -3 - k, c, null);
            track(yx - out[0] * 3, yz - out[1] * 3, gx(tc * 16, ts * 16), gz(tc * 16, ts * 16));
            midden(Math.cos(top - 1.5) * 13, Math.sin(top - 1.5) * 13, 6, 3, top);
            for (int k = 0; k < 4; k++) cot(Math.cos(top - 0.75 + k * 0.23) * (20 - k % 2 * 3), 0, Math.sin(top - 0.75 + k * 0.23) * (20 - k % 2 * 3));
            relief(NEST_FLOOR, 11, in + Math.PI);
        }

        /** The way they trod over a crag's top from (x, z) to (x2, z2), square on: paved once, and mostly still. */
        private void track(int x, int z, int x2, int z2) {
            boolean along = Math.abs(x2 - x) >= Math.abs(z2 - z);
            for (int leg = 0; leg < 2; leg++) {
                boolean ofX = along == (leg == 0);
                int n = Math.abs(ofX ? x2 - x : z2 - z), step = (int) Math.signum(ofX ? x2 - x : z2 - z);
                for (int k = 0; k <= n; k++) {
                    for (int w = 0; w <= 1; w++) {
                        int px = ofX ? x : x + w, pz = ofX ? z + w : z, h = 4;
                        while (h > -6 && get(px, h, pz) == null) h--;
                        Mat m = get(px, h, pz);
                        if (h < 4 && (m == Mat.END_STONE || m == Mat.BREATH_MOSS || m == Mat.OBSIDIAN)) {
                            double worn = SkyLayout.unit(SkyLayout.hash(s, px, pz, 0x7A));
                            if (worn > 0.22) set(px, h, pz, worn > 0.7 ? Mat.CRACKED_BRICKS : Mat.END_STONE_BRICKS);
                        }
                    }
                    if (k < n && ofX) x += step;
                    else if (k < n) z += step;
                }
            }
        }

        /** The height a yard about (cx, cz) lies at on a crag's top: about the middle of what is there. */
        private int level(int cx, int cz) {
            int sum = 0, n = 0;
            for (int x = -3; x <= 3; x++)
                for (int z = -3; z <= 3; z++) {
                    int h = 6;
                    while (h > -8 && get(cx + x, h, cz + z) == null) h--;
                    if (h == -8) continue;
                    sum += h;
                    n++;
                }
            return n == 0 ? 0 : Math.round(sum / (float) n);
        }

        /** A pile of scales set down on a floor at {@code h}. */
        private void offering(double al, int h, double ac) {
            if (look(al, h, ac) != null && look(al, h + 1, ac) == null) put(al, h + 1, ac, Mat.SCALE_PILE);
        }

        /** A block {@code y} over the backbone where it is at height {@code h}, {@code o} out from its middle. */
        private void spine(double h, double o, int y, Mat m) {
            double b = spineAngle(h), r = spineRadius(h) + o;
            put(Math.cos(b) * r, Math.round(h) + y, Math.sin(b) * r, m);
        }

        /** Clears the way down round the backbone, as far as height {@code low}. */
        private void throat(int low) {
            for (double h = 2; h >= low; h -= 0.05) for (double o = -1.5; o <= 1.5; o += 0.5) for (int y = 1; y <= 4; y++) spine(h, o, y, null);
        }

        /** The backbone: a stair of vertebrae three wide, narrow at the joints and here and there one gone, spines along its outer side. */
        private void backbone(int low) {
            for (double h = 1; h >= low; h -= 0.05) {
                int step = (int) Math.floor((1 - h) * SPINE_R * TURN), part = step % 5;
                boolean joint = part == 4 && h < -12 && h > NEST_FLOOR + 2;
                if (joint && SkyLayout.unit(SkyLayout.hash(s, step, 0, 0xB0E)) < 0.35) continue;
                double b = spineAngle(h);
                Mat m = grain(-Math.sin(b), 0, Math.cos(b));
                for (double o = joint ? 0 : -1; o <= (joint ? 0 : 1); o += 0.5) spine(h, o, 0, m);
                spine(h, 0, -1, m);
                if (part != 2 || h > -12 || h < NEST_FLOOR + 5 || Math.abs(b) < 0.35) continue;
                for (int y = 0; y <= 2; y++) spine(h, 2 + y * 0.4, y, Mat.BONE);
                for (int y = 2; y <= 3; y++) spine(h, 0, -y, Mat.BONE);
            }
        }

        /** The elder's skull at bearing {@code b} on a floor at {@code f}, facing the middle with its jaws open wide enough to walk into. */
        private void skull(double b, int f) {
            double c = Math.cos(b), d = Math.sin(b);
            Mat along = grain(c, 0, d);
            for (double r = 7; r <= 18.5; r += 0.5)
                for (double o = -5; o <= 5; o += 0.5)
                    for (int h = 0; h <= 9; h++) {
                        double w = Math.abs(o), al = c * r - d * o, ac = d * r + c * o;
                        Mat m = null;
                        boolean open = false;
                        if (r < 13) { // the snout over the open mouth
                            double half = 2.2 + (r - 7) * 0.22;
                            if (h == 5 && w <= half || h == 6 && w <= half - 1 && r > 7.6 || h == 7 && w <= 0.8 && r > 10) m = along;
                            else if ((h == 4 || h == 3 && r < 9.8) && w <= half && (w > half - 0.8 || r < 7.6 && Math.floorMod((int) Math.round(o * 2), 4) == 0) && Math.floorMod((int) Math.round(r * 2), 4) < 2) m = Mat.BONE;
                            else if (h == 1 && w > 2.6 && w <= 3.4 && r > 7.8) m = along; // the lower jaw, a tooth on every other step
                            else if (h == 2 && w > 2.6 && w <= 3.4 && r > 7.8 && Math.floorMod((int) Math.round(r * 2), 4) < 2) m = Mat.BONE;
                            else open = h >= 1 && h <= 4 && w <= 3.4;
                        } else { // the brow and the back of the mouth
                            double q = (r - 15.5) / 3.2, up = (h - 4.4) / 4.2, side = o / 4.4;
                            if (q * q + side * side * side * side + up * up * up * up <= 1 && h >= 1) m = along;
                            if ((h == 6 || h == 7) && w >= 2 && w <= 3.5 && r < 15.6) { // the eyes, sunk in and alight, over the snout
                                m = r < 13.8 ? null : r < 14.8 ? h == 6 ? Mat.STORMGLASS : Mat.STORMGLASS_TIP : Mat.OBSIDIAN;
                                open = m == null;
                            }
                        }
                        if (m != null) put(al, f + h, ac, m);
                        else if (open) put(al, f + h, ac, null);
                    }
            // swept horns, out between the ribs
            for (int side = -1; side <= 1; side += 2) {
                double r = 16, o = 3 * side, h = f + 8;
                for (int k = 0; k < 8; k++) {
                    double nr = r + 1.1 - k * 0.12, no = o + side * (0.9 - k * 0.1), nh = h + 0.35 + k * 0.22;
                    line(c * r - d * o, h, d * r + c * o, c * nr - d * no, nh, d * nr + c * no);
                    if (k < 4) line(c * r - d * o, h - 1, d * r + c * o, c * nr - d * no, nh - 1, d * nr + c * no);
                    r = nr;
                    o = no;
                    h = nh;
                }
            }
        }

        // ---- A: the Hollow Crag ----

        private void hollowCrag() {
            final int floor = Form.HOLLOW_CRAG.doorH;
            crag(1, 0, 0, 0, 29, 52, 42);
            coils(-3, -47);
            // the hall: a dome over a flat floor, and the mouth torn out of the side that faces the main crag
            for (int x = -R; x <= R; x++)
                for (int z = -R; z <= R; z++) {
                    double al = x * ux + z * uz, ac = -x * uz + z * ux;
                    for (int h = floor + 1; h <= -2; h++) {
                        double rough = 0.16 * (n(9, (x + h) / 3.5, (z - h) / 3.5) - 0.5), up = (h - floor - 1) / 16.5;
                        boolean hall = Math.sqrt(al * al / 324 + ac * ac / 306 + up * up) < 1 + rough;
                        boolean mouth = al > 6 && Math.hypot(ac / 13.5, up * 1.12) < 1 + rough;
                        if (hall || mouth) set(x, h, z, null);
                    }
                    // the floor, and the lower jaw run out before the mouth to land on
                    double t = Math.hypot(Math.max(0, al - 6) / 26, ac / (al > 6 ? 13.5 : 18.5)) + 0.14 * (n(12, x / 3.0, z / 3.0) - 0.5);
                    if (get(x, floor, z) == Mat.OBSIDIAN && get(x, floor + 1, z) == null) set(x, floor, z, Mat.END_STONE); // a band laid bare reads as a hole
                    if (al > -18 && t <= 1 && Math.hypot(Math.min(al, 0) / 19, ac / 18.5) <= 1) {
                        for (int q = 0; q <= 1 + 9 * (1 - t); q++) if (q == 0 || get(x, floor - q, z) == null) set(x, floor - q, z, q == 3 ? Mat.OBSIDIAN : Mat.END_STONE);
                        if (al > 12 && n(13, x / 4.0, z / 4.0) > 0.72) set(x, floor, z, Mat.BREATH_MOSS); // only out where there is light
                    }
                }
            spires(Math.PI, 0.72, 16, 6);
            // teeth: long ones hanging from the upper lip, shorter ones round the ledge, none in the way in
            for (int k = -4; k <= 4; k++) {
                double ac = k * 3.0, al = 23 - 0.09 * ac * ac, lip = floor + 1 + 14.7 * Math.sqrt(Math.max(0, 1 - ac * ac / 182)), len = 7.5 - Math.abs(k) * 0.8;
                for (int up = -1; up < 7; up++) if (lip + up < -1) ball(al, lip + up, ac, 1.5, Mat.END_STONE);
                for (int q = 0; q < len; q++) ball(al, lip - 1 - q, ac, 1.5 * (1 - q / len), q > len * 0.3 ? Mat.BONE : Mat.END_STONE_BRICKS);
                if (Math.abs(k) < 2) continue;
                double g = k * 0.33, tall = 2.5 + Math.abs(k) * 0.9;
                for (int q = 0; q < tall; q++) ball(6 + 22 * Math.cos(g), floor + 1 + q, 12.7 * Math.sin(g), 1.3 * (1 - q / tall), q > tall * 0.3 ? Mat.BONE : Mat.END_STONE_BRICKS);
            }
            // an elder's ribs along the hall's walls, meeting under the roof
            for (int k = -2; k <= 1; k++)
                for (int side = -1; side <= 1; side += 2) {
                    double al = k * 6.0, w = 16 * Math.sqrt(1 - al * al / 324), pc = side * w, ph = floor + 1;
                    for (int q = 1; q <= 12; q++) {
                        double b = q / 12.0 * Math.PI * 0.47, ac = side * w * Math.cos(b), h = floor + 1 + 14.5 * Math.sin(b);
                        if (!(k == 0 && side > 0 && q > 7)) { // one is broken off short
                            line(al, ph, pc, al, h, ac);
                            line(al, ph + 1, pc, al, h + 1, ac);
                        }
                        pc = ac;
                        ph = h;
                    }
                }
            // the nest's low rim round the middle, open toward the mouth and the vault
            for (double b = 0.55; b < Math.PI * 2 - 0.55; b += 0.04)
                if (Math.abs(b - Math.PI) > 0.4) put(Math.cos(b) * 10.5, floor + 1, Math.sin(b) * 10.5, weave((int) (b * 10), 1, 0, b + a.toward()));
            for (int x = -9; x <= 9; x++)
                for (int z = -9; z <= 9; z++) if (Math.hypot(x, z) < 8.5 && n(41, x / 3.0, z / 3.0) > 0.68) set(x, floor, z, Mat.BREATH_MOSS);
            core(floor);
            // the vault, on a step at the hall's back between two tusks
            for (double al = -14.5; al <= -11.5; al += 0.5) for (double ac = -2; ac <= 2; ac += 0.5) put(al, floor + 1, ac, Mat.END_STONE_BRICKS);
            vault(-13, floor + 1, 0);
            tusks(-14, floor + 1, 0);
            // the way in from the top: a shaft at the hall's side under an arch of old bone, a Driftvine down it to climb by
            int hand = u(210) < 0.5 ? 1 : -1; // which side of the hall it is on
            double sa = -4, sc = 8 * hand;
            for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) if (x * x + z * z < 7) for (int h = floor + 8; h <= 6; h++) set(gx(sa, sc) + x, h, gz(sa, sc) + z, null);
            int foot = ground(sa, sc - 5, 8);
            double pc = sc - 5, ph = foot;
            for (int q = 1; q <= 14; q++) {
                double b = q / 14.0 * Math.PI, ac = sc - 5 * Math.cos(b), h = foot + 8 * Math.sin(b);
                for (int w = -1; w <= 1; w++) line(sa + w * 0.7, ph, pc, sa + w * 0.7, h, ac);
                pc = ac;
                ph = h;
            }
            for (int h = under(sa, sc, foot + 9); h > floor + 1; h--) put(sa, h, sc, h == floor + 2 ? Mat.VINE_TIP : h % 5 == 0 ? Mat.VINE_RIPE : Mat.VINE);
            midden(18, 8.5 * -hand, floor + 3, 3.2, 0.5);
            scorch(15, 6 * hand, floor + 3, 0.25 * hand, 11);
            // two dens dug out of the hall's sides, one for the eggs and one for the hoard
            for (int side = -1; side <= 1; side += 2) den(side * (1.62 + 0.5 * u(212 + side)), floor, side == hand);
            for (int side = -1; side <= 1; side += 2) {
                glass(13, side * 11, floor + 4, 4);
                glass(-13, side * 6, floor + 4, 3);
                glass(26, side * 5.5, floor + 4, 3);
            }
            for (int k = 0; k < 16; k++) {
                double b = k * 2.4, r = 4 + k * 0.7, al = Math.cos(b) * r, ac = Math.sin(b) * r;
                int h = floor + 1;
                while (h < 0 && look(al, h, ac) == null) h++;
                Mat roof = look(al, h, ac);
                if (Math.hypot(al - sa, ac - sc) < 4 || h < floor + 9 || roof != Mat.END_STONE && roof != Mat.OBSIDIAN) continue;
                int len = 1 + k % 3;
                for (int q = 1; q <= len; q++) put(al, h - q, ac, Mat.SHELF_CRYSTAL);
                put(al, h - len - 1, ac, Mat.CRYSTAL_CLUSTER_DOWN);
            }
            for (int k = 0; k < 16; k++) {
                double b = k * 2.4, r = 5 + k * 1.3;
                vine(Math.cos(b) * r, Math.sin(b) * r, floor - 1, 3 + (int) (u(k + 60) * 6), k);
            }
            backDoor(floor);
            relief(floor, 16, 0);
        }

        /**
         * The captives' way in: a passage cut straight and square through the back of the crag, as tall as one of them, from
         * the hall to a yard in its outer face. Round that are the stalls they stood in, a shackle in each; in one somebody faded.
         */
        private void backDoor(int floor) {
            // the side and the way of the world that lie closest together, so it runs as nearly straight out as can be
            double from = 2.62, best = 9;
            int[] w = null;
            for (int side = -1; side <= 1; side += 2) {
                int[] q = square(Math.cos(2.62 * side), Math.sin(2.62 * side));
                double al = q[0] * ux + q[1] * uz, ac = q[1] * ux - q[0] * uz, miss = Math.abs(Math.IEEEremainder(Math.atan2(ac, al) - 2.62 * side, Math.PI * 2));
                if (miss >= best) continue;
                best = miss;
                from = 2.62 * side;
                w = q;
            }
            int sx = gx(Math.cos(from) * 14.5, Math.sin(from) * 14.5), sz = gz(Math.cos(from) * 14.5, Math.sin(from) * 14.5), dx = w[0], dz = w[1], end = 0;
            // to where the crag's side is, three across
            for (int o = 4; o < 24; o++) for (int c = -3; c <= 3; c++) if (yardGet(sx, floor + 2, sz, dx, dz, o, c) != null && Math.hypot(sx + dx * o - dz * c, sz + dz * o + dx * c) > 17) end = Math.max(end, o);
            end = Math.min(end, 17);
            for (int o = 0; o <= end - 5; o++)
                for (int c = -1; c <= 1; c++) {
                    boolean rock = yardGet(sx, floor + 2, sz, dx, dz, o, c) != null;
                    for (int y = 0; y <= 4; y++) {
                        if (c == 0 && y >= 1 && y <= 3) yardSet(sx, floor + y, sz, dx, dz, o, c, null);
                        else if (rock || c == 0 && y == 0) yardSet(sx, floor + y, sz, dx, dz, o, c, y == 0 && u(420 + o) < 0.3 ? Mat.CRACKED_BRICKS : Mat.END_STONE_BRICKS);
                    }
                }
            int yx = sx + dx * (end - 2), yz = sz + dz * (end - 2);
            for (int c = -4; c <= 4; c++) // its back wall, dressed
                for (int y = 0; y <= 5; y++) if (c != 0 || y == 0 || y > 3) yardSet(yx, floor + y, yz, dx, dz, -4, c, Mat.END_STONE_BRICKS);
            int gone = (int) (u(430) * 4);
            for (int k = 0; k < 4; k++) {
                int side = k % 2 * 2 - 1, o = k < 2 ? -4 : -2, c = k < 2 ? 2 * side : 4 * side, bo = k < 2 ? -1 : 0, bc = k < 2 ? 0 : side;
                for (int i = -1; i <= 1; i++) // cased in brick: the back, then the sides
                    for (int y = 0; y <= 4; y++) {
                        int so = o + (k < 2 ? 0 : i), sc = c + (k < 2 ? i : 0);
                        yardSet(yx, floor + y, yz, dx, dz, so + bo, sc + bc, Mat.END_STONE_BRICKS);
                        if (i != 0 && (so != -4 || sc != 0)) yardSet(yx, floor + y, yz, dx, dz, so, sc, Mat.END_STONE_BRICKS);
                    }
                for (int y = 1; y <= 4; y++) yardSet(yx, floor + y, yz, dx, dz, o, c, y == 4 ? Mat.END_STONE_BRICKS : y == 3 ? Mat.CHAIN : null);
                yardSet(yx, floor, yz, dx, dz, o, c, k == gone ? Mat.SCULK : Mat.END_STONE_BRICKS);
            }
            yard(yx, floor, yz, dx, dz);
            // the sculk has crept out of its stall over the floor
            int side = gone % 2 * 2 - 1;
            for (int[] q : gone < 2 ? new int[][] {{-3, 2}, {-3, 1}, {-2, 2}} : new int[][] {{-2, 3}, {-2, 2}, {-1, 3}}) yardSet(yx, floor, yz, dx, dz, q[0], q[1] * side, Mat.SCULK);
        }

        /**
         * The elder lay wound round this crag for so long that the rock has its shape: one long groove winds down the outside from
         * height {@code top} to {@code low}, and the rock between its turns stands out like a coil. A vein of obsidian lies bare in the groove.
         */
        private void coils(int top, int low) {
            final int far = 6;
            java.util.List<int[]> worn = new java.util.ArrayList<>(), swollen = new java.util.ArrayList<>(), vein = new java.util.ArrayList<>();
            for (int x = -R + 1; x < R; x++)
                for (int z = -R + 1; z < R; z++) {
                    double d = Math.hypot(x, z), b = Math.atan2(z, x);
                    if (d < 6) continue;
                    double al = x * ux + z * uz, ac = -x * uz + z * ux;
                    for (int h = low; h <= top; h++) {
                        double turn = Math.cos((h + 1.2 * n(46, x / 7.0 + 40, z / 7.0 + 40)) * Math.PI * 2 / COIL + b * coilHand());
                        double ease = Math.min(1, Math.min((top - h) / 4.0, (h - low) / 6.0));
                        if (get(x, h, z) == null) { // the coil itself: rock standing out up to three blocks, also where the hall behind lets no groove in
                            int out = (int) Math.round(SWELL * ease * Math.sqrt(Math.max(0, 0.35 - turn) / 1.35));
                            for (int k = 1; k <= out && !byYard(al, h, ac); k++) {
                                int bx = (int) Math.round(x * (d - k) / d), bz = (int) Math.round(z * (d - k) / d);
                                if (get(bx, h, bz) == null) continue;
                                swollen.add(new int[] {x, h, z, bx, bz});
                                break;
                            }
                            continue;
                        }
                        if (turn > 0.9 && ease > 0.6) vein.add(new int[] {x, h, z});
                        else if (get(x, h, z) == Mat.OBSIDIAN) set(x, h, z, Mat.END_STONE);
                        int in = 1; // how deep in the rock it lies, straight out from the middle
                        while (in <= far && get((int) Math.round(x * (d + in) / d), h, (int) Math.round(z * (d + in) / d)) != null) in++;
                        int cut = (int) Math.round(5.2 * ease * Math.pow(Math.max(0, turn * 0.6 + 0.4), 2.2));
                        if (in <= cut && !hallWall(al, h, ac)) worn.add(new int[] {x, h, z});
                    }
                }
            for (int[] q : worn) set(q[0], q[1], q[2], null);
            swollen.removeIf(q -> get(q[3], q[1], q[4]) == null); // what it stood out from is worn away
            for (int[] q : swollen) set(q[0], q[1], q[2], Mat.END_STONE);
            for (int[] q : vein) {
                if (get(q[0], q[1], q[2]) == null) continue;
                boolean open = false;
                for (int i = 0; i < 4; i++) open |= get(q[0] + (i - 1) % 2, q[1], q[2] + (i - 2) % 2) == null;
                set(q[0], q[1], q[2], open ? Mat.OBSIDIAN : Mat.END_STONE);
            }
            vol.trim(0, low / 2, 0);
        }

        /** Whether this lies in the hall of a Hollow Crag, in the three blocks of rock round it or in the rock its back door goes through. */
        private boolean hallWall(double al, int h, double ac) {
            double up = Math.max(0, h - Form.HOLLOW_CRAG.doorH - 1) / 20.0;
            if (al < -8 && h > Form.HOLLOW_CRAG.doorH - 4 && h < Form.HOLLOW_CRAG.doorH + 10) return true; // the haulers' yard is cut in from this side
            return h > Form.HOLLOW_CRAG.doorH - 4 && Math.sqrt(al * al / (22.5 * 22.5) + ac * ac / (22.0 * 22.0) + up * up) < 1;
        }

        /** Whether this lies before the crag's back where the haulers' yard may be cut in, on either side: nothing may stand out over it. */
        private boolean byYard(double al, int h, double ac) {
            return h > Form.HOLLOW_CRAG.doorH - 4 && h < Form.HOLLOW_CRAG.doorH + 10 && Math.abs(Math.abs(Math.atan2(ac, al)) - 2.62) < 0.4;
        }

        /** How far the coil stands out from the crag's side, at most. */
        private static final double SWELL = 3.4;

        /** From one turn of the coil to the next. */
        private static final double COIL = 12;

        /** Which way round it lay. */
        private int coilHand() {
            return u(260) < 0.5 ? 1 : -1;
        }

        /** A den off the hall at bearing {@code b}: a low tunnel to a round hole in the rock, with the eggs in it, or the hoard. */
        private void den(double b, int floor, boolean store) {
            double c = Math.cos(b), d = Math.sin(b), out = 21.5, r = 4.3;
            for (double q = 14; q <= out + r + 1.6; q += 0.5)
                for (double o = -r - 1.6; o <= r + 1.6; o += 0.5) {
                    double hole = Math.hypot(q - out, o), al = c * q - d * o, ac = d * q + c * o;
                    boolean in = hole <= r, way = q < out && Math.abs(o) <= 1.2;
                    if (!in && !way && hole > r + 1.6) continue;
                    int roof = dome(q - out, o, r, way);
                    // rock right round it, whatever the crag's side does here: a rounded swelling where it comes through
                    double swell = Math.sqrt(Math.max(0, 1 - hole * hole / ((r + 1.8) * (r + 1.8))));
                    int over = Math.max(3 + (int) Math.round(4.4 * swell), way ? 5 : 0);
                    for (int h = -1 - (int) Math.round(4 * swell); h <= over; h++) if (h > roof || h <= 0) if (look(al, floor + h, ac) == null && (q > 18.5 || h <= 0)) put(al, floor + h, ac, Mat.END_STONE);
                    if (!in && !way) {
                        for (int h = 1; h <= over; h++) if (q > 18.5 && look(al, floor + h, ac) == null) put(al, floor + h, ac, Mat.END_STONE);
                        continue;
                    }
                    put(al, floor, ac, in && hole < 3 && n(45, al / 1.7 + 60, ac / 1.7 + 60) > 0.5 ? Mat.END_COBBLE : Mat.END_STONE);
                }
            for (double q = 14; q <= out + r; q += 0.5)
                for (double o = -r; o <= r; o += 0.5) {
                    int roof = dome(q - out, o, r, q < out && Math.abs(o) <= 1.2);
                    for (int h = 1; h <= roof; h++) put(c * q - d * o, floor + h, d * q + c * o, null);
                }
            double al = c * out, ac = d * out;
            // round and lined like every nest of theirs: a woven rim along its wall, open to the hall, and ribs bent over it to hold the roof
            rim(al, floor, ac, r - 0.75, r + 0.4, b + Math.PI, 0.45);
            for (int k = -1; k <= 1; k += 2)
                for (int side = -1; side <= 1; side += 2) {
                    double t = b + side * (Math.PI / 2 + k * 0.62);
                    double pr = r - 0.4, ph = floor + 1;
                    for (int q = 1; q <= 6; q++) {
                        double up = q / 6.0 * Math.PI / 2, nr = (r - 0.4) * Math.cos(up * 0.8), nh = floor + 1 + 4.4 * Math.sin(up);
                        line(al + Math.cos(t) * pr, ph, ac + Math.sin(t) * pr, al + Math.cos(t) * nr, nh, ac + Math.sin(t) * nr);
                        pr = nr;
                        ph = nh;
                    }
                }
            if (store) hoard(c * (out + 2.4), floor, d * (out + 2.4), 0, 0);
            if (store) loot(al, floor, ac, b);
            else clutch(al + c * 0.6, floor, ac + d * 0.6, b + Math.PI);
            glass(c * out + d * 2.6, d * out - c * 2.6, floor + 3, 3);
        }

        /** How high the open air stands in a den of radius {@code r}, {@code q} out and {@code o} across from its middle: a dome, or its tunnel's 3. */
        private static int dome(double q, double o, double r, boolean way) {
            double hole = Math.hypot(q, o) / r;
            return Math.max(way ? 3 : 0, hole <= 1 ? 2 + (int) Math.round(3.4 * Math.sqrt(1 - hole * hole)) : 0);
        }

        /** The woven rim of a small nest about (al, ac), standing on a floor at {@code h} from {@code r} to {@code r2} out: a block high, two here and there, open {@code gap} either side of bearing {@code way}. */
        private void rim(double al, int h, double ac, double r, double r2, double way, double gap) {
            int ox = gx(al, ac), oz = gz(al, ac), q = (int) Math.ceil(r2);
            for (int x = -q; x <= q; x++)
                for (int z = -q; z <= q; z++) {
                    double d = Math.hypot(x, z), b = Math.atan2(z, x);
                    if (d < r || d > r2 || Math.abs(Math.IEEEremainder(b - way - a.toward(), Math.PI * 2)) < gap || !look2(ox + x, h, oz + z)) continue;
                    set(ox + x, h + 1, oz + z, weave(ox + x, 1, oz + z, b));
                    if (get(ox + x, h + 2, oz + z) == null && n(47, b * 3 + 40, 40) > 0.62) set(ox + x, h + 2, oz + z, weave(ox + x, 2, oz + z, b));
                }
        }

        // ---- B: the Claw Crown ----

        private void clawCrown() {
            crag(1, 0, 0, 0, 21, 36, 0);
            final int floor = 2;
            // the satellites first: perches on small crags round it, clear of the causeway
            int perches = 6;
            int[] who = order(perches, 220); // the first keeps the eggs, the second is the captives' yard, the third has the hoard; on the fourth it ate, on the rest Wyrms rest
            double[] bearing = new double[perches], size = new double[perches];
            int[] tops = new int[perches];
            for (int k = 0; k < perches; k++) {
                bearing[k] = (k + 2) * Math.PI * 2 / 9; // each faces a gap between two claws
                size[k] = 4.2 + u(k + 10) * 1.6;
                tops[k] = -4 + (int) (u(k + 20) * 9);
                double al = Math.cos(bearing[k]) * 34, ac = Math.sin(bearing[k]) * 34;
                crag(20 + k * 5, al, tops[k], ac, size[k], 9 + u(k + 30) * 8, 0);
            }
            // nine great claws lean out and close over the nest: the captives built them for the elder, course by course. Two have
            // broken since and one was never finished; a gap between two faces the causeway
            int[] claw = order(9, 230);
            for (int k = 0; k < 9; k++) {
                double b = (k + 0.5) * Math.PI * 2 / 9;
                boolean broken = k == claw[0] || k == claw[1] || k == claw[2];
                int tall = broken ? 7 + (int) (u(k) * 7) : k == claw[3] ? 23 : 18 + (int) (u(k) * 4);
                if (k == claw[0]) {
                    unfinished(b);
                    continue;
                }
                for (double h = -5; h <= tall; h += 0.5) {
                    double t = Math.max(0, h) / 23.0, r = 16 + 5.5 * Math.sin(t * Math.PI * 0.75) - 13 * Math.max(0, t - 0.5), w = 2.7 * (1 - 0.8 * t);
                    boolean tip = !broken && h > tall * 0.55;
                    ball(Math.cos(b + 0.2 * t) * r, h, Math.sin(b + 0.2 * t) * r, Math.max(0.6, w), tip ? Mat.BONE : Mat.END_STONE_BRICKS);
                }
            }
            bowl(0, floor, 0, 13);
            for (int x = -13; x <= 13; x++) for (int z = -13; z <= 13; z++) if (Math.hypot(x, z) < 11) for (int h = 1; h <= 6; h++) set(x, floor + h, z, null);
            // the way in: a paved cut through the rim, down to where the causeway comes up
            for (double al = 10; al <= 25; al += 0.5)
                for (double ac = -2; ac <= 2; ac += 0.5) {
                    int h = (int) Math.round(floor - Math.max(0, Math.min(1, (al - 13) / 9)) * floor);
                    for (int y = 1; y <= 5; y++) put(al, h + y, ac, null);
                    put(al, h, ac, Math.abs(ac) > 1.6 && Math.floorMod((int) al, 4) == 0 ? Mat.BONE : Mat.END_STONE_BRICKS);
                    if (look(al, h - 1, ac) == null) put(al, h - 1, ac, Mat.END_STONE);
                }
            core(floor);
            vault(-10.5, floor, 0);
            tusks(-11.5, floor, 0);
            // the bone bridges, two wide, and what each perch keeps
            for (int k = 0; k < perches; k++) {
                double c = Math.cos(bearing[k]), d = Math.sin(bearing[k]), al = c * 34, ac = d * 34;
                int hi = ground(al, ac, tops[k] + 6);
                boolean eggs = k == who[0], urns = k == who[1], hoard = k == who[2], nest = eggs || urns || hoard;
                if (k == who[5] && u(240) < 0.5) { // its bridge fell long ago
                    glass(al, ac, hi + 1, 5);
                    continue;
                }
                if (nest)
                    for (double b = 0; b < 6.3; b += urns ? 0.1 : 0.07) // a small nest, levelled
                        for (double r = 0; r <= (urns ? 2.6 : 4.3); r += 0.5) {
                            for (int y = 1; y <= 4; y++) put(al + Math.cos(b) * r, hi + y, ac + Math.sin(b) * r, null);
                            for (int y = 0; y <= 2; y++) if (y == 0 || look(al + Math.cos(b) * r, hi - y, ac + Math.sin(b) * r) == null) put(al + Math.cos(b) * r, hi - y, ac + Math.sin(b) * r, y == 0 && r < 2 ? Mat.BREATH_MOSS : urns ? Mat.END_STONE_BRICKS : y == 0 ? Mat.END_COBBLE : Mat.END_STONE);
                        }
                double to = nest ? 32 : 34 - size[k] * 0.6;
                int end = nest ? hi : ground(c * to, d * to, tops[k] + 6), lo = ground(c * 16, d * 16, 4);
                Mat m = urns ? Mat.END_STONE_BRICKS : grain(c, 0, d); // bone laid by the elder; the captives laid their own
                for (double r = 16; r <= to; r += 0.25) {
                    double t = (r - 16) / (to - 16), h = lo + (end - lo) * t - 1.2 * Math.sin(t * Math.PI);
                    for (double o = -0.5; o <= 0.5; o += 0.5) {
                        for (int y = 1; y <= 3; y++) put(c * r - d * o, Math.round(h) + y, d * r + c * o, null);
                        put(c * r - d * o, h, d * r + c * o, m);
                        if (Math.floorMod((int) r, 4) == 1 && look(c * r - d * o, h - 1, d * r + c * o) == null) put(c * r - d * o, h - 1, d * r + c * o, urns ? Mat.END_STONE_BRICKS : Mat.BONE);
                    }
                }
                if (hoard || eggs) { // a nest of theirs: a woven rim, and long ribs bent over it from behind
                    rim(al, hi, ac, 3.4, 4.5, bearing[k] + Math.PI, 0.5);
                    for (int q = -1; q <= 1; q++) {
                        double t = bearing[k] + q * 0.95, pr = 4.3, ph = hi + 1, tall = 7 - Math.abs(q);
                        for (int i = 1; i <= 6; i++) {
                            double up = i / 6.0, nr = 4.3 + 1.2 * Math.sin(up * Math.PI * 0.8) - 2.4 * up * up, nh = hi + 1 + tall * up;
                            line(al + Math.cos(t) * pr, ph, ac + Math.sin(t) * pr, al + Math.cos(t) * nr, nh, ac + Math.sin(t) * nr);
                            pr = nr;
                            ph = nh;
                        }
                    }
                }
                if (hoard) {
                    hoard(al + c * 1.2, hi, ac + d * 1.2, 0, 0);
                    loot(al, hi, ac, bearing[k]);
                } else if (eggs) clutch(al + c * 0.5, hi, ac + d * 0.5, bearing[k] + Math.PI);
                else if (urns) {
                    int[] out = square(c, d);
                    yard(gx(al, ac), hi, gz(al, ac), out[0], out[1]);
                } else {
                    glass(al, ac, hi + 1, 5);
                    if (k == who[3]) midden(al, ac, hi + 2, 2.6, bearing[k] + 1);
                    else for (int q = 0; q < 3; q++) {
                        double t = bearing[k] + 1.2 + q * 1.9;
                        cot(al + Math.cos(t) * 2.4, ground(al + Math.cos(t) * 2.4, ac + Math.sin(t) * 2.4, hi + 3), ac + Math.sin(t) * 2.4);
                    }
                }
            }
            scorch(Math.cos(0.7) * 14, Math.sin(0.7) * 14, floor + 4, 0.7, 7);
            for (int side = -1; side <= 1; side += 2) {
                glass(Math.cos(side * 0.42) * 14, Math.sin(side * 0.42) * 14, floor + 5, 4);
                glass(Math.cos(Math.PI + side * 0.55) * 12.8, Math.sin(Math.PI + side * 0.55) * 12.8, floor + 5, 3);
            }
            for (int k = 0; k < 16; k++) {
                double b = k * 2.4, r = 3 + k * 1.0;
                if (k % 2 == 0) spike(Math.cos(b) * r, Math.sin(b) * r, -3, 1 + k % 3);
                else vine(Math.cos(b) * r, Math.sin(b) * r, -3, 3 + (int) (u(k + 60) * 6), k);
            }
            relief(floor, 11, 0);
        }

        /** The claw at bearing {@code b} they never finished: square courses, the last half laid, poles for a scaffold and the stone for the next. */
        private void unfinished(double b) {
            int x0 = gx(Math.cos(b) * 16.5, Math.sin(b) * 16.5), z0 = gz(Math.cos(b) * 16.5, Math.sin(b) * 16.5), tall = 8 + (int) (u(250) * 3);
            for (int x = -3; x <= 3; x++)
                for (int z = -3; z <= 3; z++) {
                    boolean pole = Math.abs(x) == 3 && Math.abs(z) == 3, wall = Math.abs(x) <= 2 && Math.abs(z) <= 2;
                    if (!pole && !wall) continue;
                    int low = 4;
                    while (low > -9 && get(x0 + x, low, z0 + z) == null) low--;
                    if (low == -9 && pole) continue;
                    int top = pole ? tall + 2 : x + z < 0 ? tall : tall - 1;
                    for (int h = Math.max(low, -6) + 1; h <= top; h++) set(x0 + x, h, z0 + z, pole ? Mat.BRICK_POST : wall && Math.abs(x) < 2 && Math.abs(z) < 2 && h == top ? Mat.END_COBBLE : Mat.END_STONE_BRICKS);
                }
        }
    }
}
