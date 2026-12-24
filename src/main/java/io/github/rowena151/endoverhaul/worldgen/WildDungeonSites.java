package io.github.rowena151.endoverhaul.worldgen;

import io.github.rowena151.endoverhaul.config.DungeonConfig;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.dungeon.ArenaStyle;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.structure.DungeonIslandPiece;
import io.github.rowena151.endoverhaul.terrain.CaveSites;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.SplittableRandom;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Where the free-standing dungeon arenas lie (gallery finding 5, Dec 21: the first Lantern Crypt was 294,000 blocks
 * out). The satellites' gate dungeons take whatever ground they land on, and only a handful lie within a day's travel,
 * so most looks were never met. Here every {@code dungeons.wildSpacing} square holds one arena, and the looks are
 * dealt over the squares so that a square and the twelve round it (two steps or fewer away) hold all thirteen
 * ({@link #styleOf}). Within its square an arena looks for its own ground: land in its biome's zone, or land beside its
 * cave's mouth, or failing that in the country such caves lie under; a square with none of it builds the look on any
 * land it has.
 *
 * <p>Seed maths only (the islands, zones and cave sites as world gen builds them), cached per square, so the placement
 * on any thread, /locate and the tests agree without a chunk loaded.
 */
public final class WildDungeonSites {
    private WildDungeonSites() {}

    private static final long SALT = 0x5BE0CD19137E2179L;

    /** One arena: its square, its middle's End column, its look, whether it found its own ground, and its way in's bearing. */
    public record Site(int i, int j, int x, int z, ArenaStyle style, boolean home, double bearing) {
        public int chunkX() {
            return x >> 4;
        }

        public int chunkZ() {
            return z >> 4;
        }

        public double distance(double px, double pz) {
            return Math.hypot(px - x, pz - z);
        }
    }

    /**
     * The look of square (i, j): a perfect colouring of the grid by 13, (2i + 3j) mod 13 (a square and those within two
     * steps of it are 13 squares and take each value once), through a seeded shuffle of the looks.
     */
    public static ArenaStyle styleOf(long seed, int i, int j) {
        ArenaStyle[] deal = ArenaStyle.values();
        SplittableRandom r = new SplittableRandom(mix(seed ^ SALT));
        for (int k = deal.length - 1; k > 0; k--) {
            int o = r.nextInt(k + 1);
            ArenaStyle t = deal[k];
            deal[k] = deal[o];
            deal[o] = t;
        }
        return deal[Math.floorMod(2 * i + 3 * j, deal.length)];
    }

    private record Key(ClusterLattice lattice, int i, int j) {}

    private static final ConcurrentHashMap<Key, Optional<Site>> CACHE = new ConcurrentHashMap<>();

    /** Drops the cached squares (changed config in tests). */
    public static void clearCache() {
        CACHE.clear();
    }

    /** The arena of square (i, j) of the End, if it has one. Cached; thread safe. */
    public static Optional<Site> site(ClusterLattice l, int i, int j) {
        if (!DungeonConfig.wildEnabled()) return Optional.empty();
        if (CACHE.size() > 8192) CACHE.clear();
        Key k = new Key(l, i, j);
        Optional<Site> s = CACHE.get(k);
        // planned once: under parallel world gen a new square's first chunks all ask at the same moment, and the others wait
        // for the one that plans it (find never comes back here) rather than each planning it again
        return s != null ? s : CACHE.computeIfAbsent(k, q -> Optional.ofNullable(find(l, i, j)));
    }

    /** The arena whose middle lies in End chunk (cx, cz), if any. */
    public static Optional<Site> inChunk(ClusterLattice l, int cx, int cz) {
        int n = DungeonConfig.wildSpacingChunks();
        return site(l, Math.floorDiv(cx, n), Math.floorDiv(cz, n)).filter(s -> s.chunkX() == cx && s.chunkZ() == cz);
    }

    /** Every arena within {@code radius} End blocks of (x, z), nearest first. */
    public static List<Site> near(ClusterLattice l, double x, double z, double radius) {
        List<Site> out = new ArrayList<>();
        int span = DungeonConfig.wildSpacingChunks() * 16;
        for (int i = (int) Math.floor((x - radius) / span); i <= (int) Math.floor((x + radius) / span); i++)
            for (int j = (int) Math.floor((z - radius) / span); j <= (int) Math.floor((z + radius) / span); j++)
                site(l, i, j).filter(s -> s.distance(x, z) <= radius).ifPresent(out::add);
        out.sort(java.util.Comparator.comparingDouble(s -> s.distance(x, z)));
        return out;
    }

    /** The surface zone a look belongs to (a cave look's: the one its caves lie most under), or null for the wayfarers' ruin and the Upturned. */
    static EndZones.Zone zone(ArenaStyle s) {
        return switch (s) {
            case CHAIN_FORGE -> EndZones.Zone.OBSIDIAN;
            case DROWNED_CISTERN -> EndZones.Zone.FEN;
            case DROWNED_CURTAIN -> EndZones.Zone.DEEP;
            case FALLEN_SPIRE -> EndZones.Zone.WASTES;
            case HIVE_SPIRE -> EndZones.Zone.SHELF;
            case HOLLOW_PITH, LANTERN_CRYPT -> EndZones.Zone.GROVE;
            case CHIME_WARREN -> EndZones.Zone.WASTES;
            // the Ribbons' strips hang over the void with no island under them: their road's stretch lies out on the Wastes
            case LONG_ROAD -> EndZones.Zone.WASTES;
            case SPOREHALL -> EndZones.Zone.MUSHROOM;
            case SUNKEN_RELIQUARY -> EndZones.Zone.MARGIN;
            default -> null;
        };
    }

    private static Site find(ClusterLattice l, int i, int j) {
        ArenaStyle style = styleOf(l.seed(), i, j);
        int span = DungeonConfig.wildSpacingChunks() * 16, reach = DungeonIslandPiece.reach(DungeonConfig.islandRadius());
        int margin = reach + 16;
        long x0 = (long) i * span + margin, z0 = (long) j * span + margin;
        int room = span - 2 * margin;
        SplittableRandom r = new SplittableRandom(mix(l.seed() ^ SALT ^ (i * 0x9E3779B97F4A7C15L) ^ mix(j * 0xC2B2AE3D27D4EB4FL)));
        double bearing = r.nextDouble() * Math.PI * 2;
        if (style.cave() && style != ArenaStyle.UPTURNED) {
            Site s = besideCave(l, style, i, j, (int) x0, (int) z0, room, reach, r, bearing);
            if (s != null) return s;
        }
        EndZones.Zone zone = zone(style);
        // best a deep spot on its own ground (there is rock for halls under it), then its own ground, then a deep spot anywhere, then any land
        int[] thin = null, away = null, any = null;
        int tries = DungeonConfig.wildTries();
        for (int t = 0; t < tries; t++) {
            int x = (int) (x0 + r.nextInt(room)), z = (int) (z0 + r.nextInt(room));
            if (ClusterIslandsDensity.height(l, x, z) < EndOverhaulConfig.cavesMinIslandHeight()) continue; // open void: most of a square
            boolean home = style == ArenaStyle.UPTURNED ? EndBiomes.invertedDepth(l, x, z) > 0 : zone == null || EndBiomes.zone(l, x, z) == zone;
            boolean deep = deep(l, x, z);
            if (deep ? !home && away != null : home ? thin != null : any != null) continue;
            if (!stands(l, x, z, reach)) continue;
            if (home && deep) return new Site(i, j, x, z, style, true, bearing);
            if (home) thin = new int[] {x, z};
            else if (deep) away = new int[] {x, z};
            else any = new int[] {x, z};
        }
        int[] at = thin != null ? thin : away != null ? away : any;
        return at == null ? null : new Site(i, j, at[0], at[1], style, at == thin, bearing);
    }

    /** An arena just past the mouth of one of the square's {@code style} caves, taken in a seeded order, or null. */
    private static Site besideCave(ClusterLattice l, ArenaStyle style, int i, int j, int x0, int z0, int room, int reach, SplittableRandom r, double bearing) {
        CaveSites sites = CaveBiomeDensity.sites(l);
        int k = CaveBiomeDensity.kindIndex(sites, style.ground());
        if (k < 0) return null;
        int cell = sites.kinds().get(k).cell();
        List<int[]> cells = new ArrayList<>();
        for (int a = Math.floorDiv(x0, cell); a <= Math.floorDiv(x0 + room, cell); a++)
            for (int b = Math.floorDiv(z0, cell); b <= Math.floorDiv(z0 + room, cell); b++) cells.add(new int[] {a, b});
        for (int n = cells.size() - 1; n > 0; n--) {
            int o = r.nextInt(n + 1);
            int[] t = cells.get(n);
            cells.set(n, cells.get(o));
            cells.set(o, t);
        }
        int max = DungeonConfig.wildCaveCells();
        Site thin = null;
        for (int n = 0; n < cells.size() && n < max; n++) {
            CaveSites.Site s = sites.site(k, cells.get(n)[0], cells.get(n)[1]);
            if (s == null) continue;
            double off = Math.max(s.kind().shaftR(), s.kind().mouthR()) * 1.3 + reach + 6;
            for (int t = 0; t < 24; t++) {
                double a = bearing + t * Math.PI / 4, far = off + (t / 8) * 14;
                int x = s.sx() + (int) Math.round(Math.cos(a) * far), z = s.sz() + (int) Math.round(Math.sin(a) * far);
                if (x < x0 || z < z0 || x >= x0 + room || z >= z0 + room || !stands(l, x, z, reach)) continue;
                // its way in faces the cave's mouth
                Site here = new Site(i, j, x, z, style, true, a + Math.PI);
                if (deep(l, x, z)) return here;
                if (thin == null) thin = here;
            }
        }
        return thin;
    }

    /** Whether the island is thick enough for halls to one side of (x, z) at least: a trial dungeon's rooms lie some fifteen blocks down and up to sixty out. */
    private static boolean deep(ClusterLattice l, int x, int z) {
        double need = DungeonConfig.wildDeepIsland();
        if (need <= 0) return true;
        if (ClusterIslandsDensity.height(l, x, z) < need) return false;
        for (int k = 0; k < 4; k++) {
            int dx = k == 0 ? 1 : k == 1 ? -1 : 0, dz = k == 2 ? 1 : k == 3 ? -1 : 0;
            if (ClusterIslandsDensity.height(l, x + dx * 30, z + dz * 30) >= need && ClusterIslandsDensity.height(l, x + dx * 55, z + dz * 55) >= need) return true;
        }
        return false;
    }

    /** Blocks between a satellite's centre and an arena's middle, at least. */
    public static int satelliteClear(int reach) {
        return reach + io.github.rowena151.endoverhaul.structure.ArrivalRoomStructure.reach() + DungeonConfig.wildSatelliteClearance();
    }

    /** Whether an arena fits at End (x, z): island under its middle and most of its rim, clear of structures, satellites, wells, spires, cave mouths and Big Spires. */
    static boolean stands(ClusterLattice l, int x, int z, int reach) {
        if (Math.hypot(x, z) < DungeonConfig.wildFromCentre()) return false;
        double need = EndOverhaulConfig.cavesMinIslandHeight();
        if (ClusterIslandsDensity.height(l, x, z) < need) return false;
        int land = 0;
        for (int k = 0; k < 8; k++)
            if (ClusterIslandsDensity.height(l, x + (int) (Math.cos(k * Math.PI / 4) * reach), z + (int) (Math.sin(k * Math.PI / 4) * reach)) > 0) land++;
        if (land < 7) return false;
        int clear = reach + DungeonConfig.wildClearance();
        if (EndZones.nearEyrie(l, x, z, DungeonConfig.wildEyrieClear())) return false;
        double e = l.settings().endScale();
        var s = l.nearestSatellite(x / e, z / e);
        if (s != null && Math.hypot(s.x() * e - x, s.z() * e - z) < satelliteClear(reach)) return false;
        if (CaveBiomeDensity.sites(l).nearMouth(x, z, reach + 4)) return false; // looks only at the cells a mouth could reach from
        if (TallTerrainDensity.spireDistance(l, x, z) < Math.max(clear, EndOverhaulConfig.bigSpireClearance())) return false;
        if (TallTerrainDensity.wellDistance(l, x, z, clear) < clear) return false;
        return TallTerrainDensity.structureDistance(l, x, z, clear) >= clear;
    }

    private static long mix(long h) {
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        return h ^ (h >>> 31);
    }
}
