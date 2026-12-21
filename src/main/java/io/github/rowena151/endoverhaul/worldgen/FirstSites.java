package io.github.rowena151.endoverhaul.worldgen;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.lattice.FirstWellSites;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;

/**
 * Where the First live, for the biome layer (the First Margin round them): every well site of
 * {@link FirstWellSites} ({@code EndLattice.wells}) that the well structure set's exclusion zone lets stand (no
 * {@code minecraft:end_cities} placement chunk within 3 chunks, as {@code first/Wells.stands} and the set's
 * {@code exclusion_zone} check it). The well structure builds at every such site (it raises an islet where ground is
 * missing), so a Margin always rings a real well and every well has its Margin. Pure on the seed: thread safe, no
 * {@code ServerLevel}, cached per well region.
 */
public final class FirstSites {
    private FirstSites() {}

    /** The well set's exclusion zone: minecraft:end_cities' placement (vanilla's end_cities.json, triangular spread) within this many chunks. */
    static final int CITY_SPACING = 20, CITY_SEPARATION = 11, CITY_SALT = 10387313, CITY_EXCLUSION = 3;

    private record Key(long seed, int i, int j) {}

    /** Whether a region's well stands (no End City kept it off). */
    private static final ConcurrentHashMap<Key, Boolean> STANDS = new ConcurrentHashMap<>();

    /** Wells for lattices other than the seed's shared one (unit tests that build their own lattice). */
    private static final ConcurrentHashMap<ClusterLattice, FirstWellSites> OTHER = new ConcurrentHashMap<>();

    /** The last lattice's {@link EndZones.Sites}, kept so the biome layer doesn't make one per ask. */
    private static volatile Object[] lastSites = {null, null};

    /** The biome layer's {@link EndZones.Sites} for this lattice. */
    public static EndZones.Sites of(ClusterLattice l) {
        Object[] last = lastSites;
        if (last[0] == l) return (EndZones.Sites) last[1];
        EndZones.Sites s = (x, z, reach) -> nearest(l, x, z, reach);
        lastSites = new Object[] {l, s};
        return s;
    }

    /** The well sites for this lattice: {@code EndLattice.wells(seed)} for the seed's own lattice. */
    public static FirstWellSites wells(ClusterLattice l) {
        if (EndLattice.forSeed(l.seed()) == l) return EndLattice.wells(l.seed());
        if (OTHER.size() > 8) OTHER.clear();
        return OTHER.computeIfAbsent(l, k -> new FirstWellSites(k, EndOverhaulConfig.wellRegion(), EndOverhaulConfig.wellMargin(),
                EndOverhaulConfig.wellChance(), EndOverhaulConfig.villageClearance(), 29_000_000));
    }

    /** End-block distance from (x, z) to the nearest standing well within {@code reach}, or infinity. */
    public static double nearest(ClusterLattice l, double x, double z, double reach) {
        FirstWellSites w = wells(l);
        int span = w.region();
        int i0 = Math.floorDiv((int) Math.floor(x - reach), span), i1 = Math.floorDiv((int) Math.floor(x + reach), span);
        int j0 = Math.floorDiv((int) Math.floor(z - reach), span), j1 = Math.floorDiv((int) Math.floor(z + reach), span);
        double best = Double.POSITIVE_INFINITY;
        for (int i = i0; i <= i1; i++)
            for (int j = j0; j <= j1; j++) {
                Optional<FirstWellSites.Site> s = standing(l, w, i, j);
                if (s.isEmpty()) continue;
                double d = s.get().distance(x, z);
                if (d < best) best = d;
            }
        return best <= reach ? best : Double.POSITIVE_INFINITY;
    }

    /** The nearest standing well within {@code reach} of End (x, z), if any. */
    public static Optional<FirstWellSites.Site> nearestSite(ClusterLattice l, double x, double z, double reach) {
        FirstWellSites w = wells(l);
        int span = w.region();
        int i0 = Math.floorDiv((int) Math.floor(x - reach), span), i1 = Math.floorDiv((int) Math.floor(x + reach), span);
        int j0 = Math.floorDiv((int) Math.floor(z - reach), span), j1 = Math.floorDiv((int) Math.floor(z + reach), span);
        FirstWellSites.Site best = null;
        double bd = reach;
        for (int i = i0; i <= i1; i++)
            for (int j = j0; j <= j1; j++) {
                Optional<FirstWellSites.Site> s = standing(l, w, i, j);
                if (s.isPresent() && s.get().distance(x, z) <= bd) {
                    bd = s.get().distance(x, z);
                    best = s.get();
                }
            }
        return Optional.ofNullable(best);
    }

    /** The well of region (i, j) if one stands there: a site no End City kept off. */
    public static Optional<FirstWellSites.Site> standing(ClusterLattice l, int i, int j) {
        return standing(l, wells(l), i, j);
    }

    private static Optional<FirstWellSites.Site> standing(ClusterLattice l, FirstWellSites w, int i, int j) {
        Optional<FirstWellSites.Site> s = w.site(i, j);
        if (s.isEmpty()) return s;
        if (STANDS.size() > 16384) STANDS.clear();
        long seed = l.seed();
        FirstWellSites.Site site = s.get();
        boolean ok = STANDS.computeIfAbsent(new Key(seed, i, j), k -> !nearEndCity(seed, site.chunkX(), site.chunkZ()));
        return ok ? s : Optional.empty();
    }

    /** Whether site {@code s} of {@code seed} stands: the pure form of {@code first/Wells.stands}. */
    public static boolean stands(long seed, FirstWellSites.Site s) {
        return !nearEndCity(seed, s.chunkX(), s.chunkZ());
    }

    /** Whether the well set's exclusion zone forbids chunk (cx, cz): an End City placement chunk within 3 chunks. */
    static boolean nearEndCity(long seed, int cx, int cz) {
        int i0 = Math.floorDiv(cx - CITY_EXCLUSION, CITY_SPACING), i1 = Math.floorDiv(cx + CITY_EXCLUSION, CITY_SPACING);
        int j0 = Math.floorDiv(cz - CITY_EXCLUSION, CITY_SPACING), j1 = Math.floorDiv(cz + CITY_EXCLUSION, CITY_SPACING);
        WorldgenRandom r = new WorldgenRandom(new LegacyRandomSource(0L));
        int n = CITY_SPACING - CITY_SEPARATION;
        for (int i = i0; i <= i1; i++)
            for (int j = j0; j <= j1; j++) {
                // As RandomSpreadStructurePlacement.getPotentialStructureChunk (triangular spread).
                r.setLargeFeatureWithSalt(seed, i, j, CITY_SALT);
                int px = i * CITY_SPACING + (r.nextInt(n) + r.nextInt(n)) / 2;
                int pz = j * CITY_SPACING + (r.nextInt(n) + r.nextInt(n)) / 2;
                if (Math.abs(px - cx) <= CITY_EXCLUSION && Math.abs(pz - cz) <= CITY_EXCLUSION) return true;
            }
        return false;
    }
}
