package io.github.rowena151.endoverhaul.skylayer;

import io.github.rowena151.endoverhaul.skylayer.SkyShapes.Mat;
import io.github.rowena151.endoverhaul.skylayer.SkyShapes.Sink;
import java.util.ArrayList;
import java.util.List;

/**
 * What lies and grows on the sky's bare islands (docs/22, "On the islands"; Rowen 2026-12-22: the sky biomes "need to get
 * fleshed out"). Pure, like {@link SkyShapes}: every piece is worked out from its island's seed and written inside one
 * chunk only. Each biome has its own: the Roost the marks of its dragons, the Halo crystals that carry a player over its
 * gaps, the Cradle hollows for its Wyrms, the Shoals what little grows up there.
 */
public final class SkyDressing {
    private SkyDressing() {}

    /** Every number here (config {@code skyLayer.dressing}; the vines' berries and floor are {@code driftvineGenBerries} and the sky's own bottom). */
    public record Params(int scorchFans, int hoardVeins, double preyBones, double vines, int vineLength, double vineBerries, int vineFloor, int haloCrystals, double haloSpires,
            int cotsMin, int cotsMax, double cradleBlooms, double chorusShare, double poolShare, double sporePuffs,
            double arches, double needles, double clefts, int pebbles, double haloSwell) {
        public static final Params DEFAULT = new Params(2, 3, 0.45, 0.03, 9, 0.3, 304, 10, 0.05, 2, 4, 0.12, 0.45, 0.3, 0.3, 0.35, 0.3, 0.6, 5, 6);
    }

    private static double unit(long h) {
        return SkyLayout.unit(SkyLayout.mix(h));
    }

    /** Whether (x, z) lies in the chunk at (x0, z0). */
    private static boolean in(int x, int z, int x0, int z0) {
        return x >= x0 && x < x0 + 16 && z >= z0 && z < z0 + 16;
    }

    /** Now and then a Driftvine hangs from an island's underside, its lowest block at {@code bottom}; never out of the sky's band. */
    static void vine(Params p, long seed, int x, int z, int bottom, double share, Sink sink) {
        long h = SkyLayout.hash(seed, x, z, 0xD21F);
        if (SkyLayout.unit(h) >= share || p.vineLength() < 1) return;
        int n = Math.min(1 + (int) (unit(h + 1) * p.vineLength()), bottom - p.vineFloor());
        for (int k = 1; k <= n; k++) {
            boolean ripe = unit(h + 10 + k) < p.vineBerries();
            sink.set(x, bottom - k, z, k == n ? Mat.VINE_TIP : ripe ? Mat.VINE_RIPE : Mat.VINE);
        }
    }

    // ---- the Roost ----

    /** A spot on a crag: End (x, z), and a bearing. */
    record Spot(double x, double z, double a) {}

    /** {@code n} spots on crag {@code c}, between {@code lo} and {@code hi} of the way to its rim. */
    static List<Spot> spots(SkyLayout.Crag c, int n, double lo, double hi, long salt) {
        List<Spot> out = new ArrayList<>(n);
        double turn = unit(c.seed() + salt) * Math.PI * 2;
        for (int k = 0; k < n; k++) {
            double a = turn + (k + 0.5 * unit(c.seed() + salt + 10 + k)) * Math.PI * 2 / n;
            double d = SkyShapes.rim(c, Math.IEEEremainder(a, Math.PI * 2)) * (lo + (hi - lo) * unit(c.seed() + salt + 40 + k));
            out.add(new Spot(c.x() + Math.cos(a) * d, c.z() + Math.sin(a) * d, unit(c.seed() + salt + 70 + k) * Math.PI * 2));
        }
        return out;
    }

    /** Whether dragon fire has burnt a crag's top at (x, z): ragged fans, long and narrow. */
    static boolean scorched(SkyLayout.Crag c, List<Spot> fans, int x, int z) {
        for (Spot s : fans) {
            double dx = x - s.x(), dz = z - s.z();
            double along = dx * Math.cos(s.a()) + dz * Math.sin(s.a()), across = -dx * Math.sin(s.a()) + dz * Math.cos(s.a());
            double len = Math.min(8, c.radius() * 0.45);
            if (along < 0 || along > len) continue;
            double t = along / len;
            if (Math.abs(across) <= (0.7 + 2.4 * t) * (0.6 + 0.8 * SkyShapes.noise(c.seed() + 21, x / 1.7, z / 1.7)) && unit(SkyLayout.hash(c.seed(), x, z, 0x5C02)) > 0.35 * t) return true;
        }
        return false;
    }

    /** Whether a vein of Hoard Crystal holds the keel's block (x, y, z), {@code up} blocks over its underside. */
    static boolean hoard(SkyLayout.Crag c, List<Spot> veins, int x, int y, int z, int up) {
        if (up > 2) return false;
        for (Spot s : veins) if (Math.hypot(x - s.x(), z - s.z()) < 1.8 - 0.4 * up) return SkyLayout.unit(SkyLayout.hash(c.seed() + y, x, z, 0x40A2)) < 0.65;
        return false;
    }

    /** What a dragon left of a meal: a short backbone over a few ribs, lying on a satellite crag. */
    static void preyBones(Params p, SkyShapes.CragShape shape, int x0, int z0, Sink sink) {
        SkyLayout.Crag c = shape.c();
        if (c.main() || c.radius() < 8 || unit(c.seed() + 81) >= p.preyBones()) return;
        double a = unit(c.seed() + 82) * Math.PI * 2, out = c.radius() * 0.3;
        int ox = c.x() + (int) Math.round(Math.cos(a) * out), oz = c.z() + (int) Math.round(Math.sin(a) * out);
        int base = shape.top(ox, oz) + 1;
        boolean alongX = unit(c.seed() + 83) < 0.5;
        int fx = alongX ? 1 : 0, fz = alongX ? 0 : 1;
        double[] arch = {0, 1, 2, 3, 3, 3, 2, 1};
        for (int f = 0; f < arch.length; f++) {
            int s = f - 4;
            put(x0, z0, sink, ox + fx * s, base + (int) arch[f], oz + fz * s, alongX ? Mat.BONE_X : Mat.BONE_Z);
            if (f < 2 || f > 6 || f % 2 != 0) continue;
            for (int side = -1; side <= 1; side += 2) {
                boolean snapped = unit(c.seed() + 90 + f * 2 + side) < 0.3;
                put(x0, z0, sink, ox + fx * s + fz * side, base + (int) arch[f], oz + fz * s + fx * side, alongX ? Mat.BONE_Z : Mat.BONE_X);
                if (snapped) continue;
                for (int y = base + (int) arch[f] - 1; y >= base - 2; y--) put(x0, z0, sink, ox + fx * s + fz * side * 2, y, oz + fz * s + fx * side * 2, Mat.BONE);
            }
        }
    }

    private static void put(int x0, int z0, Sink sink, int x, int y, int z, Mat m) {
        if (in(x, z, x0, z0)) sink.set(x, y, z, m);
    }

    // ---- the Halo ----

    /** Whether ring {@code k} of Halo {@code h} is broken away at bearing {@code a}. */
    static boolean gap(SkyLayout.Halo h, int k, double a) {
        boolean atSpoke = k == 0 && Math.abs(Math.IEEEremainder(a - SkyShapes.spoke(h), Math.PI * 2)) < 0.25;
        return !atSpoke && gapWobble(h, k, a) > 0.42;
    }

    /** What ring {@code k}'s gaps and swells go by: broken where it is highest, widest where it is lowest. */
    static double gapWobble(SkyLayout.Halo h, int k, double a) {
        return SkyShapes.wobble(SkyLayout.mix(h.seed() + 60 + k), a);
    }

    /** The natural Drift Crystals of ring {@code k} (mean radius {@code r}), {x, y, z} each: one on either brink of a gap, where the ring is whole enough to stand on, so a player can leap it. The most a ring carries is spent gap by gap. */
    public static List<int[]> brinks(Params p, SkyLayout.Halo h, int k, double r) {
        List<int[]> out = new ArrayList<>();
        int n = 360;
        double step = Math.PI * 2 / n, back = 2.5 / r;
        for (int i = 0; i < n && out.size() + 2 <= p.haloCrystals(); i++) {
            double a = i * step - Math.PI;
            if (gap(h, k, a) || !gap(h, k, a + step)) continue;
            int wide = 1;
            while (wide < n && gap(h, k, a + (wide + 1) * step)) wide++;
            brink(out, h, k, r, a - back);
            brink(out, h, k, r, a + (wide + 1) * step + back);
        }
        return out;
    }

    /** Adds a crystal at bearing {@code at}, unless the ring is broken there too or the spoke lands there. */
    private static void brink(List<int[]> out, SkyLayout.Halo h, int k, double r, double at) {
        if (gap(h, k, at) || k == 0 && Math.abs(Math.IEEEremainder(at - SkyShapes.spoke(h), Math.PI * 2)) < 0.2) return;
        int x = h.x() + (int) Math.round(Math.cos(at) * r), z = h.z() + (int) Math.round(Math.sin(at) * r);
        out.add(new int[] {x, h.y() + SkyShapes.tilt(h, k, Math.atan2(z - h.z(), x - h.x())) + 1, z});
    }

    /** The ring's Drift Crystals, and the Shelf Crystal that has grown up in their fields. */
    static void haloCrystals(Params p, SkyLayout.Halo h, int k, double r, int x0, int z0, Sink sink) {
        for (int[] c : brinks(p, h, k, r)) {
            put(x0, z0, sink, c[0], c[1] - 1, c[2], Mat.END_STONE);
            put(x0, z0, sink, c[0], c[1], c[2], Mat.DRIFT_CRYSTAL);
        }
    }

    /** A spire of Shelf Crystal under a ring, down from its lowest block {@code bottom}, a full cluster at its tip. */
    static void haloSpire(Params p, long seed, int x, int z, int bottom, Sink sink) {
        long q = SkyLayout.hash(seed, x, z, 0x5B12);
        if (SkyLayout.unit(q) >= p.haloSpires()) return;
        int n = 1 + (int) (unit(q + 1) * 4);
        for (int y = 1; y <= n; y++) sink.set(x, bottom - y, z, Mat.SHELF_CRYSTAL);
        sink.set(x, bottom - n - 1, z, Mat.CRYSTAL_CLUSTER_DOWN);
    }

    // ---- the Wyrm Cradle ----

    /** The cots round brood rock {@code r}: {x, y, z} of each one's hollow, where a Wyrm curls up to rest. */
    public static List<int[]> cots(Params p, SkyLayout.Rock r) {
        int n = p.cotsMin() + (int) (unit(r.seed() + 201) * (p.cotsMax() - p.cotsMin() + 1));
        List<int[]> out = new ArrayList<>(n);
        double turn = unit(r.seed() + 202) * Math.PI * 2;
        for (int k = 0; k < n; k++) {
            double a = turn + (k + 0.4 * unit(r.seed() + 210 + k)) * Math.PI * 2 / n, d = r.radius() + 6 + 3 * unit(r.seed() + 220 + k);
            out.add(new int[] {r.x() + (int) Math.round(Math.cos(a) * d), r.top() - 4 + (int) (unit(r.seed() + 230 + k) * 7), r.z() + (int) Math.round(Math.sin(a) * d)});
        }
        return out;
    }

    /** The cots of brood rock {@code r}. */
    static void cots(Params p, SkyLayout.Rock r, int x0, int z0, Sink sink) {
        int k = 0;
        for (int[] c : cots(p, r)) cot(p, SkyLayout.mix(r.seed() + 240 + k++), c, x0, z0, sink);
    }

    /** Whether the cot at {@code c} has stone at (x, z). */
    static boolean inCot(long seed, int[] c, int x, int z) {
        return Math.hypot(x - c[0], z - c[2]) <= Math.max(1.5, 3.1 + 0.8 * SkyShapes.wobble(seed, Math.atan2(z - c[2], x - c[0])));
    }

    /** A cot: a small tapering stone, a raised ring round a moss-lined hollow a Wyrm fits ({@code entity.WyrmNook}), a rib curling up over it. */
    static void cot(Params p, long seed, int[] c, int x0, int z0, Sink sink) {
        for (int x = Math.max(x0, c[0] - 4); x <= Math.min(x0 + 15, c[0] + 4); x++)
            for (int z = Math.max(z0, c[2] - 4); z <= Math.min(z0 + 15, c[2] + 4); z++) {
                if (!inCot(seed, c, x, z)) continue;
                double d = Math.hypot(x - c[0], z - c[2]);
                boolean hollow = d < 0.5, ring = !hollow && d < 1.5;
                int top = ring ? c[1] : c[1] - 1, bottom = c[1] - 1 - (int) Math.round(Math.max(0, 3.2 - d) * (1.3 + 0.9 * SkyShapes.noise(seed + 5, x / 1.5, z / 1.5)));
                long h = SkyLayout.hash(seed, x, z, 0xC07);
                for (int y = bottom; y <= top; y++)
                    sink.set(x, y, z, y == top && (hollow || !ring && SkyLayout.unit(h) < 0.35) ? Mat.BREATH_MOSS
                            : ring && y == top ? Mat.END_STONE_BRICKS : y >= c[1] - 1 ? Mat.END_STONE : Mat.VOID_SLATE);
                if (d > 1) vine(p, seed, x, z, bottom, p.vines() * 2, sink);
            }
        // the rib, from the ring's side: it never closes over the hollow, which must stay open to the sky
        int i = (int) (SkyLayout.unit(seed) * 4), sx = SIDES[i][0], sz = SIDES[i][1];
        for (int y = 0; y <= 2; y++) put(x0, z0, sink, c[0] + sx * 2, c[1] + y, c[2] + sz * 2, Mat.BONE);
        put(x0, z0, sink, c[0] + sx * 2, c[1] - 1, c[2] + sz * 2, Mat.END_STONE);
        put(x0, z0, sink, c[0] + sx, c[1] + 3, c[2] + sz, sx != 0 ? Mat.BONE_X : Mat.BONE_Z);
        put(x0, z0, sink, c[0] + sx * 2, c[1] + 3, c[2] + sz * 2, Mat.BONE);
    }

    /** Whether a Breathbloom stands on a brood rock's moss at (x, z): never among the eggs. */
    static boolean bloom(Params p, SkyLayout.Rock r, int x, int z) {
        return Math.hypot(x - r.x(), z - r.z()) > 2.2 && SkyLayout.unit(SkyLayout.hash(r.seed(), x, z, 0xB100)) < p.cradleBlooms();
    }

    // ---- the Shoals ----

    /** What an islet carries besides a Drift Crystal. */
    public enum Growth { NONE, CHORUS, POOL, SPORE_PUFF }

    /** What islet {@code r} carries: chorus or a tear pool on a large one, a Spore Puff on a stepping stone with no crystal. */
    public static Growth growth(Params p, SkyLayout.Rock r) {
        if (r.cradle()) return Growth.NONE;
        double u = unit(r.seed() + 301);
        if (r.radius() >= 6) return u < p.chorusShare() ? Growth.CHORUS : u < p.chorusShare() + p.poolShare() ? Growth.POOL : Growth.NONE;
        return r.extra() == 0 && u < p.sporePuffs() ? Growth.SPORE_PUFF : Growth.NONE;
    }

    /** What a large islet is shaped like, past its sloping back: seen from far off, no two of a chain look alike. */
    public enum Form { PLAIN, ARCH, NEEDLES, CLEFT }

    /**
     * The form of islet {@code r}: an arch may stand over anything but a pool with a crystal on its bank, needles over all
     * but a pool, a cleft only where nothing grows. Chorus comes first: where a form would leave it no room, there is none.
     */
    public static Form form(Params p, SkyLayout.Rock r) {
        if (r.cradle() || r.radius() < 6) return Form.PLAIN;
        double u = unit(r.seed() + 401);
        Growth g = growth(p, r);
        if (u < p.arches()) return g == Growth.POOL && r.extra() > 0 || g == Growth.CHORUS && !room(r, Form.ARCH) ? Form.PLAIN : Form.ARCH;
        if (g == Growth.POOL) return Form.PLAIN;
        if (u < p.arches() + p.needles()) return g == Growth.CHORUS && !room(r, Form.NEEDLES) ? Form.PLAIN : Form.NEEDLES;
        return g == Growth.NONE && unit(r.seed() + 402) < p.clefts() ? Form.CLEFT : Form.PLAIN;
    }

    /** A rough ball of rock at (x, y, z), inside the chunk only of End Stone. All of one stone: dark blotches against the sky read as holes. */
    private static void lump(int x0, int z0, Sink sink, double x, double y, double z, double r) {
        int cx = (int) Math.round(x), cy = (int) Math.round(y), cz = (int) Math.round(z), n = (int) Math.ceil(r);
        for (int i = -n; i <= n; i++)
            for (int j = -n; j <= n; j++) {
                if (!in(cx + i, cz + j, x0, z0)) continue;
                for (int k = -n; k <= n; k++)
                    if (Math.sqrt(i * i + j * j + k * k) <= r)
                        sink.set(cx + i, cy + k, cz + j, Mat.END_STONE);
            }
    }

    /** A wind-worn arch across islet {@code r}, clear of its chorus; one in three has lost its middle. Driftvines hang from a whole one. */
    static void arch(SkyLayout.Rock r, java.util.function.IntBinaryOperator land, int x0, int z0, Sink sink) {
        double b = unit(r.seed() + 310) * Math.PI * 2 + Math.PI / 2, dx = Math.cos(b), dz = Math.sin(b), span = r.radius() * 0.72;
        double tall = 6 + r.radius() * 0.3 + 3 * unit(r.seed() + 411), lean = 1.5 + 2.5 * unit(r.seed() + 412); // away from the chorus
        int one = land.applyAsInt((int) Math.round(r.x() + dx * span), (int) Math.round(r.z() + dz * span));
        int two = land.applyAsInt((int) Math.round(r.x() - dx * span), (int) Math.round(r.z() - dz * span));
        boolean broken = unit(r.seed() + 413) < 0.33;
        int n = 60;
        for (int k = 0; k <= n; k++) {
            double f = k / (double) n, a = f * Math.PI, up = Math.sin(a), along = Math.cos(a) * span;
            if (broken && f > 0.4 && f < 0.62) continue;
            double x = r.x() + dx * along - dz * lean * up, z = r.z() + dz * along + dx * lean * up, y = one + (two - one) * f - 0.5 + tall * up;
            lump(x0, z0, sink, x, y, z, 1.75 - 0.65 * up);
        }
        if (broken) return;
        for (int k = 0; k < 3; k++) {
            double f = 0.36 + 0.14 * k, a = f * Math.PI, up = Math.sin(a), along = Math.cos(a) * span;
            int x = (int) Math.round(r.x() + dx * along - dz * lean * up), z = (int) Math.round(r.z() + dz * along + dx * lean * up);
            int under = (int) Math.round(one + (two - one) * f - 0.5 + tall * up) - 1, len = 1 + (int) (unit(r.seed() + 420 + k) * 3);
            put(x0, z0, sink, x, under, z, Mat.END_STONE); // what it hangs from, whatever the rounding
            for (int q = 1; q <= len; q++) put(x0, z0, sink, x, under - q, z, q == len ? Mat.VINE_TIP : Mat.VINE);
        }
    }

    /** Two or three leaning needles of rock on the side of islet {@code r} away from its chorus, an End Rod alight on each. */
    static void needles(SkyLayout.Rock r, java.util.function.IntBinaryOperator land, int x0, int z0, Sink sink) {
        double side = unit(r.seed() + 310) * Math.PI * 2 + Math.PI;
        int n = 2 + (int) (unit(r.seed() + 431) * 2);
        for (int k = 0; k < n; k++) {
            double a = side + (k - (n - 1) / 2.0) * 0.95, d = r.radius() * (0.5 + 0.12 * unit(r.seed() + 432 + k));
            double x = r.x() + Math.cos(a) * d, z = r.z() + Math.sin(a) * d, lx = 0.16 * Math.cos(a), lz = 0.16 * Math.sin(a);
            int foot = land.applyAsInt((int) Math.round(x), (int) Math.round(z)), tall = (k == 0 ? 10 : 5) + (int) (unit(r.seed() + 436 + k) * 5);
            double wide = Math.min(2.7, d - 1.1); // its foot stays off the crystal in the middle
            for (int y = 0; y <= tall; y++) lump(x0, z0, sink, x + lx * y, foot + y, z + lz * y, wide * Math.pow(1 - y / (tall + 1.0), 0.85));
            put(x0, z0, sink, (int) Math.round(x + lx * tall), foot + tall + 1, (int) Math.round(z + lz * tall), Mat.END_ROD);
        }
    }

    /** How far (x, z) lies from the middle of the cleft through islet {@code r}, which passes beside its crystal. */
    static double cleft(SkyLayout.Rock r, int x, int z) {
        double b = unit(r.seed() + 310) * Math.PI * 2;
        return Math.abs((z - r.z()) * Math.cos(b) - (x - r.x()) * Math.sin(b) - 2.8 + 1.4 * (SkyShapes.noise(r.seed() + 71, x / 3.0, z / 3.0) - 0.5));
    }

    /** A tear pool's radius on islet {@code r}. */
    static double poolRadius(SkyLayout.Rock r) {
        return r.radius() >= 8 ? 3.2 : 2.6;
    }

    /** A chorus stalk: its foot's column, its trunk's height, and its arms (bit per side) with how far each climbs. */
    record Stalk(int x, int z, int tall, int[] arms) {}

    /** The chorus on islet {@code r}, gathered on one side of it (the other stays open to land on); each stalk keeps inside one chunk. */
    static List<Stalk> chorus(SkyLayout.Rock r) {
        List<Stalk> out = new ArrayList<>();
        double side = unit(r.seed() + 310) * Math.PI * 2;
        int n = 2 + (int) (unit(r.seed() + 311) * 3);
        for (int k = 0; k < n; k++) {
            double a = side + (unit(r.seed() + 320 + k) - 0.5) * 2.2, d = r.radius() * (0.3 + 0.3 * unit(r.seed() + 330 + k));
            Stalk s = sprout(out, r.x() + (int) Math.round(Math.cos(a) * d), r.z() + (int) Math.round(Math.sin(a) * d), r.seed() + k);
            if (s == null || Math.abs(s.x() - r.x()) < 2 && Math.abs(s.z() - r.z()) < 2) continue; // off the crystal in the middle
            out.add(s);
        }
        return out;
    }

    /** A stalk at (x, z) or a block beside it, or null where it would crowd one of {@code others}. It joins only what stands in its own chunk, so it and its arms keep off the chunk's edge. */
    static Stalk sprout(List<Stalk> others, int x, int z, long seed) {
        x = inside(x);
        z = inside(z);
        for (Stalk s : others) {
            int dx = Math.abs(s.x() - x), dz = Math.abs(s.z() - z);
            if (dx < 3 && dz < 3 || dx == 0 && dz < 4 || dz == 0 && dx < 4) return null; // on one line, arms must not meet
        }
        int[] arms = new int[4];
        int first = (int) (unit(seed + 340) * 4);
        arms[first] = 2 + (int) (unit(seed + 350) * 4);
        if (unit(seed + 360) < 0.6) arms[(first + 2) % 4] = 1 + (int) (unit(seed + 370) * 2);
        return new Stalk(x, z, 2 + (int) (unit(seed + 380) * 3), arms);
    }

    private static int inside(int v) {
        int m = Math.floorMod(v, 16);
        return m == 0 ? v + 1 : m == 15 ? v - 1 : v;
    }

    private static final int[][] SIDES = {{1, 0}, {0, 1}, {-1, 0}, {0, -1}};

    private static boolean room(SkyLayout.Rock r, Form form) {
        for (Stalk s : chorus(r)) if (clear(r, form, s)) return true;
        return false;
    }

    /** Whether stalk {@code s} stands clear of what shapes islet {@code r}: an arch or needles take the other side. */
    static boolean clear(SkyLayout.Rock r, Form form, Stalk s) {
        if (form == Form.PLAIN) return true;
        double side = unit(r.seed() + 310) * Math.PI * 2, out = (s.x() - r.x()) * Math.cos(side) + (s.z() - r.z()) * Math.sin(side);
        return out >= (form == Form.ARCH ? 3.6 : 2.2);
    }

    /** Writes a stalk standing on {@code land}: a trunk, then arms out from its top, each climbing to a flower. */
    static void stalk(Stalk s, java.util.function.IntBinaryOperator land, int x0, int z0, Sink sink) {
        if (!in(s.x(), s.z(), x0, z0)) return;
        int ground = land.applyAsInt(s.x(), s.z()), tall = s.tall();
        // an arm that starts on the ground breaks (chorus may not stand and lean at once): the trunk grows until each hangs free
        for (int i = 0; i < 4; i++) if (s.arms()[i] > 0) tall = Math.max(tall, land.applyAsInt(s.x() + SIDES[i][0], s.z() + SIDES[i][1]) + 2 - ground);
        for (int y = 1; y <= tall; y++) sink.set(s.x(), ground + y, s.z(), Mat.CHORUS);
        for (int i = 0; i < 4; i++) {
            if (s.arms()[i] == 0) continue;
            int x = s.x() + SIDES[i][0], z = s.z() + SIDES[i][1], y = ground + tall;
            for (int k = 0; k < s.arms()[i]; k++) sink.set(x, y + k, z, Mat.CHORUS);
            sink.set(x, y + s.arms()[i], z, Mat.CHORUS_FLOWER);
        }
    }
}
