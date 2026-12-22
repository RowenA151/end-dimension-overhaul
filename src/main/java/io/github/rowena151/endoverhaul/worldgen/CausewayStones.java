package io.github.rowena151.endoverhaul.worldgen;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.FirstWellSites;
import io.github.rowena151.endoverhaul.lattice.WellCauseways;
import java.util.concurrent.ConcurrentHashMap;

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
                        && !StructureSpots.nearEndCity(seed, (int) Math.floor(x) >> 4, (int) Math.floor(z) >> 4, cityClear));
    }

    /** Forgets the causeways (when the world's End City spots are read anew). */
    static void clearCaches() {
        BY_LATTICE.clear();
    }
}
