package io.github.rowena151.endoverhaul.worldgen;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.FirstWellSites;
import io.github.rowena151.endoverhaul.lattice.WellCauseways;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;

/**
 * Wires {@link WellCauseways} (the First's causeways, w6 A) to the world: the standing wells of {@link FirstSites},
 * stones kept out of every domain and away from End City placements. One instance per lattice, from the seed and the
 * STARTUP config alone: thread safe (C2ME), never touches a level.
 */
public final class CausewayStones {
    private CausewayStones() {}

    private static final ConcurrentHashMap<ClusterLattice, WellCauseways> BY_LATTICE = new ConcurrentHashMap<>();

    /** The causeways of this lattice, or null when they are turned off. */
    public static WellCauseways of(ClusterLattice l) {
        if (!EndOverhaulConfig.causewaysEnabled()) return null;
        WellCauseways c = BY_LATTICE.get(l);
        if (c != null) return c;
        if (BY_LATTICE.size() > 8) BY_LATTICE.clear();
        return BY_LATTICE.computeIfAbsent(l, CausewayStones::make);
    }

    private static WellCauseways make(ClusterLattice l) {
        FirstWellSites w = FirstSites.wells(l);
        double scale = l.settings().endScale();
        int cityClear = EndOverhaulConfig.causewayCityClear();
        long seed = l.seed();
        return new WellCauseways(seed, w.region(), EndOverhaulConfig.causewayParams(),
                (i, j) -> FirstSites.standing(l, i, j).map(s -> new int[] {s.x(), s.z()}).orElse(null),
                (x, z, r) -> l.pastAnyEdge(x / scale, z / scale) * scale > r * WellCauseways.EDGE_MAX
                        && !nearEndCity(seed, (int) Math.floor(x) >> 4, (int) Math.floor(z) >> 4, cityClear));
    }

    /** Whether an End City placement chunk lies within {@code clear} chunks of chunk (cx, cz): {@link FirstSites#nearEndCity} with its reach as a parameter. */
    static boolean nearEndCity(long seed, int cx, int cz, int clear) {
        int sp = FirstSites.CITY_SPACING, n = sp - FirstSites.CITY_SEPARATION;
        int i0 = Math.floorDiv(cx - clear, sp), i1 = Math.floorDiv(cx + clear, sp);
        int j0 = Math.floorDiv(cz - clear, sp), j1 = Math.floorDiv(cz + clear, sp);
        WorldgenRandom r = new WorldgenRandom(new LegacyRandomSource(0L));
        for (int i = i0; i <= i1; i++)
            for (int j = j0; j <= j1; j++) {
                r.setLargeFeatureWithSalt(seed, i, j, FirstSites.CITY_SALT);
                int px = i * sp + (r.nextInt(n) + r.nextInt(n)) / 2;
                int pz = j * sp + (r.nextInt(n) + r.nextInt(n)) / 2;
                if (Math.abs(px - cx) <= clear && Math.abs(pz - cz) <= clear) return true;
            }
        return false;
    }
}
