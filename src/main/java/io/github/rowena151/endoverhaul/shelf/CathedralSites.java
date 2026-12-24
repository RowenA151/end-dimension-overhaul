package io.github.rowena151.endoverhaul.shelf;

import io.github.rowena151.endoverhaul.config.CathedralConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.worldgen.CaveBiomeDensity;
import io.github.rowena151.endoverhaul.worldgen.ClusterIslandsDensity;
import io.github.rowena151.endoverhaul.worldgen.EndBiomes;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Where the Crystal Cathedrals stand (Dec 21): at most one per {@code cathedral.cell} square (about a Shelf patch), on the
 * thickest Crystal Shelf island in it, in a seeded {@code cathedral.chance} of squares, so some patches have none. Seed
 * and lattice maths only (thread safe, cached per square), so every chunk and thread agrees.
 */
public final class CathedralSites {
    private CathedralSites() {}

    private static final long SALT = 0x6A09E667BB67AE85L;
    /** Grid the search walks inside a square, and the margin it keeps from the square's edge. */
    static final int STEP = 16, MARGIN = 24;

    /** Room a city's lift, laid out beside its pieces, takes. */
    private static final int BESIDE = 12;

    /** Room it leaves round a cave biome's way in, for its own corners and the landmark that stands there. */
    private static final int MOUTH = 26;

    /** How far from a satellite its arrival room, court and waystones reach. */
    private static final int ARRIVAL = 56;

    private record Key(long seed, int ci, int cj, int cell) {}

    /** Forgets what is cached ({@link io.github.rowena151.endoverhaul.worldgen.WorldGenCaches}). */
    public static void clearCaches() {
        CACHE.clear();
    }

    private static final ConcurrentHashMap<Key, Optional<int[]>> CACHE = new ConcurrentHashMap<>();

    private static long mix(long h) {
        h ^= h >>> 33;
        h *= 0xFF51AFD7ED558CCDL;
        h ^= h >>> 33;
        h *= 0xC4CEB9FE1A85EC53L;
        return h ^ h >>> 33;
    }

    /** The Cathedral of square (ci, cj), as its middle column {x, z}, if it has one. */
    public static Optional<int[]> site(ClusterLattice l, int ci, int cj) {
        int cell = CathedralConfig.cell();
        if (CACHE.size() > 16384) CACHE.clear();
        return CACHE.computeIfAbsent(new Key(l.seed(), ci, cj, cell), k -> find(l, ci, cj, cell));
    }

    /** The Cathedral whose middle lies in End chunk (cx, cz), if any. */
    public static Optional<int[]> inChunk(ClusterLattice l, int cx, int cz) {
        int cell = CathedralConfig.cell();
        int x = (cx << 4) + 8, z = (cz << 4) + 8;
        Optional<int[]> s = site(l, Math.floorDiv(x, cell), Math.floorDiv(z, cell));
        return s.filter(p -> p[0] >> 4 == cx && p[1] >> 4 == cz);
    }

    /** Whether a Cathedral would be built into any of these pieces, or against one (a city's lift or undercroft is laid out a few blocks off). */
    public static boolean meets(long seed, java.util.List<net.minecraft.world.level.levelgen.structure.StructurePiece> pieces) {
        if (pieces.isEmpty()) return false;
        ClusterLattice l = io.github.rowena151.endoverhaul.lattice.EndLattice.forSeed(seed);
        int cell = CathedralConfig.cell(), by = CrystalCathedralFeature.REACH + BESIDE;
        var all = net.minecraft.world.level.levelgen.structure.BoundingBox.encapsulatingBoxes(pieces.stream().map(p -> p.getBoundingBox()).toList()).orElseThrow();
        for (int ci = Math.floorDiv(all.minX() - by, cell); ci <= Math.floorDiv(all.maxX() + by, cell); ci++)
            for (int cj = Math.floorDiv(all.minZ() - by, cell); cj <= Math.floorDiv(all.maxZ() + by, cell); cj++) {
                int[] s = site(l, ci, cj).orElse(null);
                if (s != null) for (var p : pieces) if (p.getBoundingBox().intersects(s[0] - by, s[1] - by, s[0] + by, s[1] + by)) return true;
            }
        return false;
    }

    /** Whether End column (x, z) lies within {@code by} blocks of a Cathedral's middle: what grows on the Shelf keeps out of its hall. */
    public static boolean near(ClusterLattice l, int x, int z, int by) {
        return !around(l, x, z, by).isEmpty();
    }

    /** The middles {x, z} of the Cathedrals within {@code by} blocks of End column (x, z), each way. */
    public static java.util.List<int[]> around(ClusterLattice l, int x, int z, int by) {
        int cell = CathedralConfig.cell();
        java.util.List<int[]> out = java.util.List.of();
        for (int ci = Math.floorDiv(x - by, cell); ci <= Math.floorDiv(x + by, cell); ci++)
            for (int cj = Math.floorDiv(z - by, cell); cj <= Math.floorDiv(z + by, cell); cj++) {
                int[] s = site(l, ci, cj).orElse(null);
                if (s == null || Math.abs(s[0] - x) > by || Math.abs(s[1] - z) > by) continue;
                if (out.isEmpty()) out = new java.util.ArrayList<>();
                out.add(s);
            }
        return out;
    }

    /** Whether a Cathedral at (x, z) would be built into a satellite's arrival room or the court before it. */
    private static boolean atArrival(ClusterLattice l, int x, int z) {
        double scale = l.settings().endScale();
        var s = l.nearestSatellite(x / scale, z / scale);
        return s != null && Math.max(Math.abs(s.x() * scale - x), Math.abs(s.z() * scale - z)) < ARRIVAL + CrystalCathedralFeature.REACH;
    }

    private static Optional<int[]> find(ClusterLattice l, int ci, int cj, int cell) {
        long h = mix(l.seed() ^ SALT ^ ci * 0x9E3779B97F4A7C15L ^ cj * 0xC2B2AE3D27D4EB4FL);
        if ((h >>> 11) * 0x1.0p-53 >= CathedralConfig.chance()) return Optional.empty();
        double need = CathedralConfig.minLand(), best = need;
        int bx = 0, bz = 0;
        boolean found = false;
        int x0 = ci * cell, z0 = cj * cell;
        for (int x = x0 + MARGIN; x <= x0 + cell - MARGIN; x += STEP)
            for (int z = z0 + MARGIN; z <= z0 + cell - MARGIN; z += STEP) {
                double hgt = ClusterIslandsDensity.height(l, x, z);
                if (hgt < best) continue;
                if (EndBiomes.zone(l, x, z) != EndZones.Zone.SHELF) continue;
                if (io.github.rowena151.endoverhaul.worldgen.EyrieGen.onWildNest(l.seed(), x, z, CrystalCathedralFeature.REACH + 4)) continue; // a Ragwing's nest is laid there
                if (atArrival(l, x, z)) continue;
                if (io.github.rowena151.endoverhaul.worldgen.CausewayStones.onRoad(l, x, z, CrystalCathedralFeature.REACH + 12)) continue; // a causeway's waymarks would be built into it
                // the middle sits 6-9 blocks into its chunk, so everything it builds stays in the chunks next door
                int mx = (x & ~15) + 7, mz = (z & ~15) + 7;
                if (CaveBiomeDensity.sites(l).nearMouth(mx, mz, CrystalCathedralFeature.REACH + MOUTH)) continue; // it would be built over a cave's or a Deep Breach's way in
                best = hgt;
                bx = mx;
                bz = mz;
                found = true;
            }
        return found ? Optional.of(new int[] {bx, bz}) : Optional.empty();
    }
}
