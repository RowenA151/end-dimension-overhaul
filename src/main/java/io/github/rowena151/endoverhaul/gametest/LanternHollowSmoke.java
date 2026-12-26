package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.registry.ModChorus;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import io.github.rowena151.endoverhaul.terrain.CaveSites;
import io.github.rowena151.endoverhaul.under.LanternHollowFeature;
import io.github.rowena151.endoverhaul.under.MothLead;
import io.github.rowena151.endoverhaul.under.UnderBiomes;
import io.github.rowena151.endoverhaul.worldgen.CaveBiomeDensity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.status.ChunkStatus;

/** The smoke test's Lantern Hollow check (plan Dec 21): the nearest hollow is a dome in its biome, with roosts, a garden and an open flue. */
public final class LanternHollowSmoke {
    private LanternHollowSmoke() {}

    private static void require(boolean ok, String message) {
        if (!ok) throw new IllegalStateException(message);
    }

    public static void check(ServerLevel end, ClusterLattice l) {
        CaveSites sites = CaveBiomeDensity.sites(l);
        int k = CaveBiomeDensity.kindIndex(sites, UnderBiomes.LANTERN_HOLLOW);
        require(k >= 0, "no lantern_hollow cave kind");
        Cluster c0 = l.cluster(0, 0);
        int e = l.settings().endScale(), cell = sites.kinds().get(k).cell();
        int ox = Math.floorDiv(c0.centerX() * e, cell), oz = Math.floorDiv(c0.centerZ() * e, cell);
        cocoons(end, sites, k, ox, oz);
        CaveSites.Site s = null;
        for (int r = 0; r < 48 && s == null; r++)
            for (int dx = -r; dx <= r && s == null; dx++)
                for (int dz = -r; dz <= r && s == null; dz++)
                    if (Math.max(Math.abs(dx), Math.abs(dz)) == r) s = sites.site(k, ox + dx, oz + dz);
        if (s == null) {
            java.util.Map<String, Integer> why = new java.util.TreeMap<>();
            for (int dx = -24; dx <= 24; dx++)
                for (int dz = -24; dz <= 24; dz++) {
                    int x = (ox + dx) * cell + cell / 2, z = (oz + dz) * cell + cell / 2;
                    var zone = io.github.rowena151.endoverhaul.worldgen.EndBiomes.zone(l, x, z);
                    String w = zone.name();
                    if (zone == io.github.rowena151.endoverhaul.lattice.EndZones.Zone.GROVE || zone == io.github.rowena151.endoverhaul.lattice.EndZones.Zone.MUSHROOM) {
                        double mask = io.github.rowena151.endoverhaul.worldgen.EndCaveDensity.mask(l, x, z);
                        w += mask < 36 ? " low(" + (int) (mask / 10) * 10 + ")" : " ok";
                    }
                    why.merge(w, 1, Integer::sum);
                }
            require(false, "no Lantern Hollow within 48 cells of the spawn Eyrie; cell centres: " + why);
        }
        for (int cx = (s.x() - 32) >> 4; cx <= (s.x() + 32) >> 4; cx++)
            for (int cz = (s.z() - 32) >> 4; cz <= (s.z() + 32) >> 4; cz++) end.getChunk(cx, cz, ChunkStatus.FULL, true);
        BlockPos mid = new BlockPos(s.x(), s.floor() + 6, s.z());
        var biome = end.getBiome(mid);
        require(biome.is(ResourceKey.create(Registries.BIOME, EndOverhaul.id("lantern_hollow"))), "the hollow at " + mid + " is in " + biome.unwrapKey().orElse(null));
        int open = 0, roosts = 0, lit = 0, garden = 0, sacs = 0;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int x = s.x() - 24; x <= s.x() + 24; x++)
            for (int z = s.z() - 24; z <= s.z() + 24; z++) {
                if (!CaveSites.inChamber(s, x, s.floor() + 2, z, 0)) continue;
                if (end.getBlockState(m.set(x, s.floor() + 3, z)).isAir()) open++;
                for (int y = s.floor() - 2; y <= s.top() + 2; y++) {
                    var b = end.getBlockState(m.set(x, y, z));
                    if (b.is(ModUnder.MOTH_ROOST.get())) {
                        roosts++;
                        if (b.getValue(io.github.rowena151.endoverhaul.under.MothRoostBlock.MOTHS) > 0) lit++;
                    } else if (b.is(io.github.rowena151.endoverhaul.registry.ModCaves.CRAWLER_SAC.get())) sacs++;
                    else if (b.is(ModChorus.PLAIN_LITTER_SET.block().get())) garden++;
                }
            }
        require(open > 100, "the hollow at " + mid + " is not hollow (" + open + " open columns)");
        // The roosts by their planned spots: each hangs from the first ceiling over open air, which can be a little over
        // the dome's maths (up to top + 3) and outside the chamber's footprint at the floor, so the scan above may miss one.
        var spots = LanternHollowFeature.roostSpots(l, s);
        int found = 0;
        String missing = null;
        for (int[] spot : spots) {
            boolean hit = false;
            // at the spot or, where the dome is uncut over it, one of its candidates toward the middle (roostCandidates)
            for (int[] c : LanternHollowFeature.roostCandidates(s, spot))
                for (int y = s.floor(); y <= s.top() + 8 && !hit; y++) hit = end.getBlockState(m.set(c[0], y, c[1])).is(ModUnder.MOTH_ROOST.get());
            if (hit) found++;
            else if (missing == null) {
                StringBuilder col = new StringBuilder();
                for (int y = s.top() + 8; y >= s.floor(); y--) {
                    var b = end.getBlockState(m.set(spot[0], y, spot[1]));
                    col.append(y).append('=').append(b.isAir() ? "air" : b.getBlock().builtInRegistryHolder().key().location().getPath()).append(' ');
                }
                missing = spot[0] + "," + spot[1] + " (roof " + (int) Math.floor(CaveSites.roofAt(s, spot[0], spot[1])) + ", floor " + s.floor() + "): " + col
                        + densities(end, l, s, spot[0], spot[1]);
            }
        }
        roosts = Math.max(roosts, found);
        require(roosts >= Math.min(spots.size(), io.github.rowena151.endoverhaul.config.UnderConfig.roostsMin()) && spots.size() >= io.github.rowena151.endoverhaul.config.UnderConfig.roostsMin(),
                "only " + found + " Moth Roosts at their " + spots.size() + " planned spots in the hollow at " + mid + " (roostsMin "
                        + io.github.rowena151.endoverhaul.config.UnderConfig.roostsMin() + "); first missing " + missing);
        // counted over a wider box than the scan above: a sac sits in the wall, just past the chamber
        for (int x = s.x() - 32; x <= s.x() + 32; x++)
            for (int z = s.z() - 32; z <= s.z() + 32; z++)
                for (int y = s.floor(); y <= s.floor() + 20 && !CaveSites.inChamber(s, x, s.floor() + 2, z, 0); y++)
                    if (end.getBlockState(m.set(x, y, z)).is(io.github.rowena151.endoverhaul.registry.ModCaves.CRAWLER_SAC.get())) {
                        boolean face = false;
                        for (var side : net.minecraft.core.Direction.Plane.HORIZONTAL) face |= !end.getBlockState(new BlockPos(x, y, z).relative(side)).isSolidRender(end, new BlockPos(x, y, z).relative(side));
                        if (face) sacs++;
                    }
        int sacsMin = Math.min(io.github.rowena151.endoverhaul.config.UnderConfig.lanternAliveSacs(), io.github.rowena151.endoverhaul.config.UnderConfig.lanternQuietSacs());
        require(sacs >= Math.min(1, sacsMin), "no Crawler Sac with an open face in the walls of the hollow at " + mid);
        int hollows = 0, living = 0;
        for (int dx = -48; dx <= 48; dx++)
            for (int dz = -48; dz <= 48; dz++) {
                var q = sites.site(k, ox + dx, oz + dz);
                if (q == null) continue;
                hollows++;
                if (io.github.rowena151.endoverhaul.worldgen.EndBiomes.potential(l, q.x(), q.z()) >= io.github.rowena151.endoverhaul.config.UnderConfig.lanternAlivePotential()) living++;
            }
        EndOverhaul.LOGGER.info("SMOKE lantern hollows in 97x97 cells: {}, {} of them alive; {} sacs in the one checked", hollows, living, sacs);
        // the garden spreads over the floor: at least a third of gardenFloorShare's disc is litter
        double share = io.github.rowena151.endoverhaul.config.UnderConfig.gardenFloorShare() * Math.min(s.rx(), s.rz());
        require(garden >= Math.PI * share * share / 3, "the chorus garden in the hollow at " + mid + " is sparse: " + garden + " litter blocks");
        double[] a = CaveSites.axis(s, s.top() + 6);
        BlockPos flue = BlockPos.containing(a[0], s.top() + 6, a[1]);
        require(end.getBlockState(flue).isAir() || end.getBlockState(flue).getCollisionShape(end, flue).isEmpty(), "the flue at " + flue + " is shut: " + end.getBlockState(flue));
        EndOverhaul.LOGGER.info("SMOKE lantern hollow at {} (r {}, floor {}, top {}): {} open columns, {} roosts ({} with moths), {} garden litter, {} dressed",
                mid, (int) s.rx(), s.floor(), s.top(), open, roosts, lit, garden, LanternHollowFeature.DRESSED.size());
        leads(end, sites, s);
        niches(end, sites, k, ox, oz);
    }

    /** Null if a player on foot gets from the hollow's floor out to the land round its mouth, else where they are stopped. */
    private static String climb(ServerLevel end, CaveSites.Site s) {
        BlockPos from = TourRoute.footing(end, new BlockPos(s.sx() + 2, s.floor() + 1, s.sz() + 2), 4);
        double r = s.kind().mouthR() * 1.3 + 4;
        double[] a = CaveSites.axis(s, s.top() + 20);
        if (from == null) return s.sx() + "," + s.sz() + " (no floor)";
        for (int i = 0; i < 8; i++) {
            int x = (int) Math.floor(a[0] + Math.cos(i * Math.PI / 4) * r), z = (int) Math.floor(a[1] + Math.sin(i * Math.PI / 4) * r);
            int y = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, x, z);
            if (y > s.top() + 4 && TourRoute.find(end, from, new BlockPos(x, y, z), 4, 4) != null) {
                double rim = io.github.rowena151.endoverhaul.under.MothFlights.rim(end, s).y - 4;
                return y > rim - 4 ? null : s.sx() + "," + s.sz() + " (out at " + y + ", but the moths wait for one at " + rim + ")";
            }
        }
        StringBuilder round = new StringBuilder();
        for (var d : net.minecraft.core.Direction.Plane.HORIZONTAL)
            for (int i = 0; i <= 2; i++) round.append(i == 0 ? "; " + d + " " : ",").append(end.getBlockState(TourRoute.highest.relative(d).above(i)).getBlock().builtInRegistryHolder().key().location().getPath());
        return s.sx() + "," + s.sz() + " (highest " + TourRoute.highest.toShortString() + round + ")";
    }

    /** Nearly every hollow has its sealed niche, and its way out on foot. */
    private static void niches(ServerLevel end, CaveSites sites, int k, int ox, int oz) {
        int hollows = 0, sealed = 0, climbs = 0;
        StringBuilder shut = new StringBuilder();
        StringBuilder without = new StringBuilder();
        for (int dx = -24; dx <= 24 && hollows < 6; dx++)
            for (int dz = -24; dz <= 24 && hollows < 6; dz++) {
                CaveSites.Site s = sites.site(k, ox + dx, oz + dz);
                if (s == null) continue;
                hollows++;
                for (int cx = (s.x() - 40) >> 4; cx <= (s.x() + 40) >> 4; cx++)
                    for (int cz = (s.z() - 40) >> 4; cz <= (s.z() + 40) >> 4; cz++) end.getChunk(cx, cz, ChunkStatus.FULL, true);
                String way = climb(end, s);
                if (way == null) climbs++;
                else shut.append(' ').append(way);
                if (MothLead.niche(end, s) != null) sealed++;
                else without.append(' ').append(s.x()).append(',').append(s.floor()).append(',').append(s.z());
            }
        EndOverhaul.LOGGER.info("SMOKE niches: sealed in {} of {} hollows; none at{}", sealed, hollows, without);
        EndOverhaul.LOGGER.info("SMOKE flues: {} of {} can be climbed from the garden to the land; not:{}", climbs, hollows, shut);
        require(climbs * 3 >= hollows * 2, "only " + climbs + " of " + hollows + " flues can be climbed; not:" + shut);
        require(sealed * 3 >= hollows * 2, "a niche in only " + sealed + " of " + hollows + " hollows; none at" + without);
    }

    /** Moths can lead from the hollow: there is another kind of cave to go on to, and wild ones know the way to a hollow. */
    private static void leads(ServerLevel end, CaveSites sites, CaveSites.Site s) {
        BlockPos niche = MothLead.niche(end, s);
        long t = System.nanoTime();
        CaveSites.Site to = MothLead.next(sites, s.x(), s.z(), s, k -> !k.id().equals(UnderBiomes.LANTERN_HOLLOW));
        long all = System.nanoTime() - t;
        CaveSites.Site home = MothLead.next(sites, s.x() + 300, s.z() + 300, null, k -> k.id().equals(UnderBiomes.LANTERN_HOLLOW));
        EndOverhaul.LOGGER.info("SMOKE moths lead from the hollow: niche {}, then {} {} blocks off (found in {} ms); from outside to {}", niche, to == null ? null : to.kind().id(),
                to == null ? -1 : (int) Math.hypot(to.x() - s.x(), to.z() - s.z()), all / 1000000, home == null ? null : home.kind().id() + " " + home.x() + " " + home.z());
        require(to != null && !to.kind().id().equals(UnderBiomes.LANTERN_HOLLOW), "the moths of the hollow at " + s.x() + " " + s.z() + " know no other kind of cave: " + to);
        require(home == null || home.kind().id().equals(UnderBiomes.LANTERN_HOLLOW), "wild moths lead to " + home);
    }

    /** The first few hollows whose seed plans a Moth Cocoon have one, hung on a wall. */
    private static void cocoons(ServerLevel end, CaveSites sites, int k, int ox, int oz) {
        int hollows = 0, planned = 0, hung = 0;
        for (int dx = -24; dx <= 24 && hollows < 6; dx++)
            for (int dz = -24; dz <= 24 && hollows < 6; dz++) {
                CaveSites.Site s = sites.site(k, ox + dx, oz + dz);
                if (s == null || LanternHollowFeature.cocoonSpots(s).isEmpty()) continue;
                hollows++;
                planned += LanternHollowFeature.cocoonSpots(s).size();
                for (int cx = (s.x() - 32) >> 4; cx <= (s.x() + 32) >> 4; cx++)
                    for (int cz = (s.z() - 32) >> 4; cz <= (s.z() + 32) >> 4; cz++) end.getChunk(cx, cz, ChunkStatus.FULL, true);
                for (BlockPos p : BlockPos.betweenClosed(s.x() - 32, s.floor(), s.z() - 32, s.x() + 32, s.floor() + 8, s.z() + 32)) {
                    var b = end.getBlockState(p);
                    if (!b.is(ModUnder.MOTH_COCOON.get())) continue;
                    require(b.canSurvive(end, p), "the cocoon at " + p + " hangs on nothing");
                    hung++;
                    EndOverhaul.LOGGER.info("SMOKE cocoon in a hollow at {}: {}", p.toShortString(), b);
                }
            }
        EndOverhaul.LOGGER.info("SMOKE cocoons: {} hung of {} planned in {} hollows", hung, planned, hollows);
        require(hollows == 0 || hung * 2 >= planned, "only " + hung + " of " + planned + " planned cocoons hang in " + hollows + " hollows");
    }

    /** The cave and island densities at a column of a hollow (diagnostics for a missing roost). */
    private static String densities(net.minecraft.server.level.ServerLevel end, io.github.rowena151.endoverhaul.lattice.ClusterLattice l, CaveSites.Site s, int x, int z) {
        io.github.rowena151.endoverhaul.worldgen.CaveBiomeDensity[] cave = {null};
        end.getChunkSource().randomState().router().finalDensity().mapAll(f -> {
            if (f instanceof io.github.rowena151.endoverhaul.worldgen.CaveBiomeDensity c && cave[0] == null) cave[0] = c;
            return f;
        });
        double h = io.github.rowena151.endoverhaul.worldgen.ClusterIslandsDensity.height(l, x, z);
        StringBuilder b = new StringBuilder("; height ").append(String.format("%.1f", h)).append(", vanilla bottom ")
                .append(String.format("%.1f", io.github.rowena151.endoverhaul.terrain.TallTerrain.vanillaBottom(h))).append(", vanilla top ")
                .append(String.format("%.1f", io.github.rowena151.endoverhaul.terrain.TallTerrain.vanillaTop(h)));
        if (cave[0] == null) return b.append(", no cave density in the router").toString();
        int roof = (int) Math.ceil(CaveSites.roofAt(s, x, z));
        int[] ys = {s.floor() - io.github.rowena151.endoverhaul.config.UnderConfig.caveFloorThickness(), s.floor() + 5, roof, roof + io.github.rowena151.endoverhaul.config.UnderConfig.caveRoofThickness()};
        for (int y : ys) {
            var ctx = new net.minecraft.world.level.levelgen.DensityFunction.SinglePointContext(x, y, z);
            b.append(String.format(", y%d cave %.2f island %.2f final %.2f", y, cave[0].compute(ctx), cave[0].island().compute(ctx),
                    end.getChunkSource().randomState().router().finalDensity().compute(ctx)));
        }
        return b.toString();
    }
}
