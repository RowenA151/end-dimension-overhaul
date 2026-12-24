package io.github.rowena151.endoverhaul.lattice;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Where the First's wells stand (1.0.0, "The First": they live around a First Liquid well that is their portal). At
 * most one per square region of the End, at the middle of a seeded chunk of that region, only in the Wastes (at least
 * {@code clearance} End blocks outside every domain, a wild dragon's included). Pure and seeded, so world gen (the well structure), biome rules (the First Margin around a well) and
 * the Wayfinder all ask the same question and get the same answer. The structure builds a well at every site: where
 * the ground is missing it raises a small islet to stand it on, so a site here is always a well in the world.
 */
public final class FirstWellSites {
    /** A well: its region and the column of its Heart, in End blocks (always a chunk's middle). */
    public record Site(int ri, int rj, int x, int z) {
        public double distance(double px, double pz) {
            double dx = px - x, dz = pz - z;
            return Math.sqrt(dx * dx + dz * dz);
        }

        public int chunkX() {
            return x >> 4;
        }

        public int chunkZ() {
            return z >> 4;
        }
    }

    /** A starter cairn of a well: its offset from the Heart, its height in blocks and its kind (see {@link #CAIRN}). */
    public record Starter(int dx, int dz, int height, int kind) {}

    /** Kinds of stack the First raise: a plain cairn, a totem (where the rites are held), a grave cairn (a Mourner's). */
    public static final int CAIRN = 0, TOTEM = 1, GRAVE = 2;

    private final ClusterLattice lattice;
    private final int region;
    private final int margin;
    private final double chance;
    private final int clearance;
    private final int border;
    private final java.util.Map<Long, Optional<Site>> cache = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * @param region        side of one well region in End blocks (rounded down to whole chunks, at least 4)
     * @param margin        chunks at each region's far edges a site never takes, so two wells stand at least this far apart
     * @param chance        chance a region that may hold a well does
     * @param clearance     End blocks a well keeps outside every domain's edge
     * @param border        wells stay within this many End blocks of (0, 0) on each axis
     */
    public FirstWellSites(ClusterLattice lattice, int region, int margin, double chance, int clearance, int border) {
        this.lattice = lattice;
        this.region = Math.max(64, region / 16 * 16);
        this.margin = Math.max(0, Math.min(margin, this.region / 16 - 1));
        this.chance = chance;
        this.clearance = Math.max(0, clearance);
        this.border = border;
    }

    public int region() {
        return region;
    }

    /** Chunks per region side. */
    public int regionChunks() {
        return region / 16;
    }

    /** The well of region (ri, rj), if the region holds one. */
    public Optional<Site> site(int ri, int rj) {
        long key = CacheKeys.of(ri, rj);
        return cache.computeIfAbsent(key, k -> Optional.ofNullable(build(ri, rj)));
    }

    private Site build(int ri, int rj) {
        int n = regionChunks(), spread = Math.max(1, n - margin);
        if (roll(ri, rj, 0) >= chance) return null;
        int cx = ri * n + (int) (roll(ri, rj, 1) * spread), cz = rj * n + (int) (roll(ri, rj, 2) * spread);
        int x = cx * 16 + 8, z = cz * 16 + 8;
        if (Math.abs(x) > border || Math.abs(z) > border) return null;
        if (!inWastes(lattice, x, z, clearance)) return null;
        return new Site(ri, rj, x, z);
    }

    /** The well whose site lies in End chunk (cx, cz), if any. */
    public Optional<Site> siteInChunk(int cx, int cz) {
        int n = regionChunks();
        return site(Math.floorDiv(cx, n), Math.floorDiv(cz, n)).filter(s -> s.chunkX() == cx && s.chunkZ() == cz);
    }

    /** Every well within {@code radius} End blocks of (x, z), nearest first. */
    public List<Site> near(double x, double z, double radius) {
        List<Site> out = new ArrayList<>();
        int r0 = (int) Math.floor((x - radius) / region), r1 = (int) Math.floor((x + radius) / region);
        int s0 = (int) Math.floor((z - radius) / region), s1 = (int) Math.floor((z + radius) / region);
        for (int ri = r0; ri <= r1; ri++)
            for (int rj = s0; rj <= s1; rj++) site(ri, rj).filter(s -> s.distance(x, z) <= radius).ifPresent(out::add);
        out.sort(java.util.Comparator.comparingDouble(s -> s.distance(x, z)));
        return out;
    }

    /**
     * The nearest well to (x, z) within {@code max}, looked for first within {@code first} and then in widening rings
     * out to {@code max} (an arrival court's Wayfinder stone: a wide search that stays cheap where a well is near).
     * Empty if there is none within {@code max}.
     */
    public Optional<Site> nearestOutward(double x, double z, double first, double max) {
        return nearestOutward(x, z, first, max, s -> true);
    }

    /** {@link #nearestOutward(double, double, double, double)}, only of the wells {@code fit} takes. */
    public Optional<Site> nearestOutward(double x, double z, double first, double max, java.util.function.Predicate<Site> fit) {
        if (max <= 0) return Optional.empty();
        // Widening rings (first, then half as far again each time, up to max): a well found within r is the nearest.
        double r = first > 0 ? Math.min(first, max) : Math.min(max, region * 8.0);
        while (true) {
            for (Site s : near(x, z, r)) if (fit.test(s)) return Optional.of(s);
            if (r >= max) return Optional.empty();
            r = Math.min(max, r * 1.5);
        }
    }

    /** The nearest well within {@code radius} of (x, z) that is at least {@code ignoreWithin} away (a well's own Wayfinder skips its own well). */
    public Optional<Site> nearest(double x, double z, double radius, double ignoreWithin) {
        for (Site s : near(x, z, radius)) if (s.distance(x, z) >= ignoreWithin) return Optional.of(s);
        return Optional.empty();
    }

    /** Distance from (x, z) to the nearest well within {@code radius}, or {@code Double.MAX_VALUE}: the First Margin's measure. */
    public double distanceToNearest(double x, double z, double radius) {
        List<Site> n = near(x, z, radius);
        return n.isEmpty() ? Double.MAX_VALUE : n.get(0).distance(x, z);
    }

    /**
     * The one to three cairns a well starts with: seeded by the site, out between {@code minR} and {@code maxR} blocks
     * from the Heart at spread angles, two or three blocks high. The first is the well's totem.
     */
    public static List<Starter> starters(long seed, Site s, int count, int minR, int maxR) {
        List<Starter> out = new ArrayList<>();
        if (count <= 0) return out;
        double a0 = hash(seed, s.x(), s.z(), 11) * Math.PI * 2;
        for (int i = 0; i < count; i++) {
            double a = a0 + i * Math.PI * 2 / count + (hash(seed, s.x(), s.z(), 20 + i) - 0.5) * 0.6;
            double r = minR + hash(seed, s.x(), s.z(), 30 + i) * Math.max(0, maxR - minR);
            int h = 2 + (int) (hash(seed, s.x(), s.z(), 40 + i) * 2);
            out.add(new Starter((int) Math.round(Math.cos(a) * r), (int) Math.round(Math.sin(a) * r), h, i == 0 ? TOTEM : CAIRN));
        }
        return out;
    }

    /**
     * The well's plots: {@code count} seeded column offsets {dx, dz} from the Heart, between {@code minR} and
     * {@code maxR} blocks out, the only places the First ever raise a new cairn or plant a crop. Distinct columns.
     */
    public static List<int[]> plots(long seed, Site s, int count, double minR, double maxR) {
        List<int[]> out = new ArrayList<>();
        java.util.Set<Long> seen = new java.util.HashSet<>();
        for (int i = 0; out.size() < count && i < count * 4; i++) {
            double a = hash(seed, s.x(), s.z(), 100 + i * 2) * Math.PI * 2;
            double r = minR + hash(seed, s.x(), s.z(), 101 + i * 2) * Math.max(0, maxR - minR);
            int dx = (int) Math.round(Math.cos(a) * r), dz = (int) Math.round(Math.sin(a) * r);
            if (Math.hypot(dx, dz) < minR - 0.5 || Math.hypot(dx, dz) > maxR + 0.5) continue;
            if (seen.add(((long) dx << 32) ^ (dz & 0xFFFFFFFFL))) out.add(new int[] {dx, dz});
        }
        return out;
    }

    /** How many starter cairns site {@code s} has: one to {@code max}, seeded. */
    public static int starterCount(long seed, Site s, int max) {
        return max <= 0 ? 0 : 1 + (int) (hash(seed, s.x(), s.z(), 7) * max) % max;
    }

    /**
     * A well's age (w5 ticket C, docs/07 "wells degrade toward domains"): a BORDER well near a domain is half-ruined, an
     * OLD one deep in the Wastes is grand, and every other is COMMON. Every age keeps its full 3x3 basin and Heart, so
     * every well can be entered and every one is on the well roads.
     */
    public enum Age { BORDER, COMMON, OLD }

    /**
     * The age thresholds (config {@code wellAges.*}): End blocks past every domain's edge below which a well is BORDER,
     * from which it is OLD, and the seeded jitter (full width, End blocks) added to the distance first.
     */
    public record Ages(double borderPast, double oldPast, double jitter) {
        public static final Ages DEFAULT = new Ages(1250, 5500, 600);
    }

    /** The age of the well whose Heart stands at End (x, z), from the lattice and seed alone (C2ME safe, no level). */
    public static Age age(ClusterLattice l, int x, int z, Ages a) {
        return ageOf(agedPast(l, x, z, a), a);
    }

    /** The age of site {@code s}. */
    public Age age(Site s, Ages a) {
        return age(lattice, s.x(), s.z(), a);
    }

    /**
     * End blocks past the nearest domain's edge of End (x, z), plus the well's seeded jitter in
     * [-jitter/2, jitter/2): what {@link #ageOf} reads.
     */
    public static double agedPast(ClusterLattice l, int x, int z, Ages a) {
        double e = l.settings().endScale();
        return l.pastAnyEdge(x / e, z / e) * e + (hash(l.seed(), x, z, 0xA6E) - 0.5) * a.jitter();
    }

    /** The age for a jittered distance past the domains' edges. */
    public static Age ageOf(double past, Ages a) {
        return past < a.borderPast() ? Age.BORDER : past >= a.oldPast() ? Age.OLD : Age.COMMON;
    }

    /** True if End (x, z) and every point {@code clearance} around it lie outside every domain. Pure lattice maths. */
    public static boolean inWastes(ClusterLattice l, int x, int z, int clearance) {
        double e = l.settings().endScale();
        for (int[] d : new int[][] {{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}}) {
            double k = d[0] != 0 && d[1] != 0 ? 0.7071 : 1;
            double px = (x + d[0] * clearance * k) / e, pz = (z + d[1] * clearance * k) / e;
            if (l.domainAt(px, pz).isPresent()) return false; // never in any dragon's domain, a wild one's included
        }
        return true;
    }

    private double roll(int ri, int rj, int salt) {
        long h = lattice.seed() * 0x9E3779B97F4A7C15L + ri * 0xC2B2AE3D27D4EB4FL + rj * 0x165667B19E3779F9L + salt * 0x27D4EB2F165667C5L + 0x5EED_F1A5L;
        return mix(h);
    }

    private static double hash(long seed, int x, int z, int salt) {
        return mix(seed * 0x9E3779B97F4A7C15L + x * 0xC2B2AE3D27D4EB4FL + z * 0x165667B19E3779F9L + salt * 0xD6E8FEB86659FD93L);
    }

    private static double mix(long h) {
        h ^= h >>> 33;
        h *= 0xff51afd7ed558ccdL;
        h ^= h >>> 33;
        h *= 0xc4ceb9fe1a85ec53L;
        h ^= h >>> 33;
        return (h >>> 11) * 0x1.0p-53;
    }
}
