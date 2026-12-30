package io.github.rowena151.endoverhaul.worldgen;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.StoneRoadConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.FirstWellSites;
import io.github.rowena151.endoverhaul.lattice.Satellite;
import io.github.rowena151.endoverhaul.lattice.StoneRoads;
import io.github.rowena151.endoverhaul.lattice.WellCauseways;
import io.github.rowena151.endoverhaul.rift.RiftExtraGates;
import io.github.rowena151.endoverhaul.rift.RiftExtras;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Wires {@link WellCauseways} (the First's causeways, w6 A) to the world: the standing wells of {@link FirstSites},
 * stones kept out of every domain and away from End City placements; and {@link StoneRoads} (the builders' roads from the arrival
 * rooms to their dungeons) to the gates of {@link RiftExtraGates}. One instance per lattice, from the seed and the
 * STARTUP config alone: thread safe (C2ME), never touches a level.
 */
public final class CausewayStones {
    private CausewayStones() {}

    private static final ConcurrentHashMap<ClusterLattice, WellCauseways> BY_LATTICE = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<ClusterLattice, StoneRoads> ROADS = new ConcurrentHashMap<>();

    /** The causeways of this lattice, or null when they are turned off. */
    public static WellCauseways of(ClusterLattice l) {
        if (!EndOverhaulConfig.causewaysEnabled()) return null;
        WellCauseways c = BY_LATTICE.get(l);
        if (c != null) return c;
        if (BY_LATTICE.size() > 8) BY_LATTICE.clear();
        return BY_LATTICE.computeIfAbsent(l, CausewayStones::make);
    }

    /** The stone roads of this lattice, or null when they are turned off. */
    public static StoneRoads roads(ClusterLattice l) {
        if (!StoneRoadConfig.on() || !EndOverhaulConfig.riftExtras()) return null;
        StoneRoads r = ROADS.get(l);
        if (r != null) return r;
        if (ROADS.size() > 8) ROADS.clear();
        return ROADS.computeIfAbsent(l, CausewayStones::makeRoads);
    }

    /** How much the End's lift may change the land at End (x, z), for the stone roads' sake: 0 on a road, 1 well clear of them all. */
    public static double roadClear(ClusterLattice l, double x, double z, double ramp) {
        StoneRoads r = roads(l);
        double clear = StoneRoadConfig.landClear();
        if (r == null || clear <= 0) return 1;
        double t = Math.max(0, Math.min(1, (r.distance(x, z, clear + ramp) - clear) / ramp));
        return t * t * (3 - 2 * t);
    }

    /** The spans of both, the First's causeways and the stone roads, whose stones' middles lie in the box. */
    public static List<WellCauseways.Span> spans(ClusterLattice l, int x0, int z0, int x1, int z1, int every) {
        WellCauseways c = of(l);
        StoneRoads r = roads(l);
        List<WellCauseways.Span> out = c == null ? new ArrayList<>() : new ArrayList<>(c.spans(x0, z0, x1, z1, every));
        if (r != null) out.addAll(r.spans(x0, z0, x1, z1, every));
        return out;
    }

    /** Whether something {@code reach} blocks wide round (x, z) would stand on what is left of a road, or on the pylons beside it. */
    public static boolean onRoad(ClusterLattice l, int x, int z, double reach) {
        int far = (int) Math.ceil(CausewayWaymarkFeature.REACH + reach);
        for (WellCauseways.Span s : spans(l, x - far, z - far, x + far, z + far, 0)) {
            double dx = x - s.stone().x(), dz = z - s.stone().z();
            if (Math.abs(dx * s.ux() + dz * s.uz()) < far && Math.abs(-dx * s.uz() + dz * s.ux()) < reach + 5) return true;
        }
        return false;
    }

    /**
     * The columns (index x + z * 16) of the chunk at (x0, z0) that lie on a stone of a road, or null for none: they
     * built on level ground, so nothing breaks these up later.
     */
    public static boolean[] levelled(ClusterLattice l, int x0, int z0) {
        boolean[] out = null;
        for (WellCauseways.Span s : spans(l, x0 - 32, z0 - 32, x0 + 47, z0 + 47, 0)) {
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

    private static StoneRoads makeRoads(ClusterLattice l) {
        double scale = l.settings().endScale();
        long seed = l.seed();
        var p = StoneRoadConfig.params();
        double stop = StoneRoadConfig.stopRadius();
        int cityClear = StoneRoadConfig.cityClear(), relayClear = StoneRoadConfig.relayClear(), room = StoneRoadConfig.roomClear(), well = StoneRoadConfig.wellClear();
        var gates = EndOverhaulConfig.riftExtraSettings();
        // the farthest a road's stones can lie from its cluster's middle
        double far = l.settings().satelliteMaxDistance() * scale + (gates.distance() + gates.wobble()) * (1 + p.bow()) + Math.max(stop, p.radiusMax() * p.stretch()) * WellCauseways.EDGE_MAX + 64
                + StoneRoadConfig.landClear() + io.github.rowena151.endoverhaul.config.TerrainShapeConfig.tallTerrain().clearRamp();
        FirstWellSites wells = FirstSites.wells(l);
        return new StoneRoads(seed, p, stop, (i, j) -> {
            List<int[]> out = new ArrayList<>();
            for (Satellite s : l.cluster(i, j).satellites())
                for (RiftExtras.Extra x : RiftExtraGates.plan(l, s)) if (x.kind() == RiftExtras.Kind.DUNGEON) out.add(new int[] {x.nearX(), x.nearZ(), x.farX(), x.farZ()});
            return out;
        }, (x, z) -> {
            List<int[]> out = new ArrayList<>(1);
            for (Cluster c : l.clustersAround(x / scale, z / scale, 1))
                if (Math.hypot(x - c.centerX() * scale, z - c.centerZ() * scale) < far) out.add(new int[] {c.cell().i(), c.cell().j()});
            return out;
        }, (ax, az, x, z, r) -> {
            int cx = (int) Math.floor(x) >> 4, cz = (int) Math.floor(z) >> 4;
            if (StructureSpots.nearEndCity(seed, cx, cz, cityClear) || StructureSpots.nearRelay(seed, cx, cz, relayClear)) return false;
            if (well > 0 && !wells.near((int) x, (int) z, well).isEmpty()) return false;
            Satellite s = l.nearestSatellite(x / scale, z / scale);
            double off = s == null ? Double.MAX_VALUE : Math.hypot(x - s.x() * scale, z - s.z() * scale);
            if (off > room) return true;
            // its own arrival room's stones keep only off the court
            return s == l.nearestSatellite(ax / scale, az / scale) && off > gates.ring() + p.courtGap() + r;
        });
    }

    /** Forgets the causeways ({@link WorldGenCaches}). */
    static void clearCaches() {
        BY_LATTICE.clear();
        ROADS.clear();
    }
}
