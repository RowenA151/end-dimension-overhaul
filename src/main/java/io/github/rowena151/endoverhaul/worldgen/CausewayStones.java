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

    /** Whether something {@code reach} blocks wide round (x, z) would stand on what is left of the First's road, or on the pylons beside it. */
    public static boolean onRoad(ClusterLattice l, int x, int z, double reach) {
        WellCauseways c = of(l);
        if (c == null) return false;
        int far = (int) Math.ceil(CausewayWaymarkFeature.REACH + reach);
        for (WellCauseways.Span s : c.spans(x - far, z - far, x + far, z + far, 0)) {
            double dx = x - s.stone().x(), dz = z - s.stone().z();
            if (Math.abs(dx * s.ux() + dz * s.uz()) < far && Math.abs(-dx * s.uz() + dz * s.ux()) < reach + 5) return true;
        }
        return false;
    }

    /**
     * The columns (index x + z * 16) of the chunk at (x0, z0) that lie on a stone of the First's road, or null for none: they
     * built on level ground, so nothing breaks these up later.
     */
    public static boolean[] levelled(ClusterLattice l, int x0, int z0) {
        WellCauseways c = of(l);
        if (c == null) return null;
        boolean[] out = null;
        for (WellCauseways.Span s : c.spans(x0 - 32, z0 - 32, x0 + 47, z0 + 47, 0)) {
            double r = Math.max(CausewayWaymarkFeature.REACH + 2, s.stone().r() + 3);
            for (int i = 0; i < 256; i++) {
                double dx = x0 + (i & 15) + 0.5 - s.stone().x(), dz = z0 + (i >> 4) + 0.5 - s.stone().z();
                if (dx * dx + dz * dz >= r * r) continue;
                if (out == null) out = new boolean[256];
                out[i] = true;
            }
        }
        return out;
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

    /** Forgets the causeways ({@link WorldGenCaches}). */
    static void clearCaches() {
        BY_LATTICE.clear();
    }
}
