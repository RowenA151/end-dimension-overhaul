package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import io.github.rowena151.endoverhaul.terrain.CaveSites;
import io.github.rowena151.endoverhaul.under.CrystalHollowFeature;
import io.github.rowena151.endoverhaul.under.UnderBiomes;
import io.github.rowena151.endoverhaul.worldgen.CaveBiomeDensity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.status.ChunkStatus;

/** The smoke test's Crystal Hollow check (plan Dec 21): the nearest hollow is a chamber in its biome, with the Choir Tree, Chime Nests and an open vent. */
public final class CrystalHollowSmoke {
    private CrystalHollowSmoke() {}

    private static void require(boolean ok, String message) {
        if (!ok) throw new IllegalStateException(message);
    }

    public static void check(ServerLevel end, ClusterLattice l) {
        CaveSites sites = CaveBiomeDensity.sites(l);
        int k = CaveBiomeDensity.kindIndex(sites, UnderBiomes.CRYSTAL_HOLLOW);
        require(k >= 0, "no crystal_hollow cave kind");
        Cluster c0 = l.cluster(0, 0);
        int e = l.settings().endScale(), cell = sites.kinds().get(k).cell();
        int ox = Math.floorDiv(c0.centerX() * e, cell), oz = Math.floorDiv(c0.centerZ() * e, cell);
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
                    if (zone == io.github.rowena151.endoverhaul.lattice.EndZones.Zone.WASTES || zone == io.github.rowena151.endoverhaul.lattice.EndZones.Zone.OBSIDIAN) {
                        double mask = io.github.rowena151.endoverhaul.worldgen.EndCaveDensity.mask(l, x, z);
                        w += mask < 36 ? " low(" + (int) (mask / 10) * 10 + ")" : " ok";
                    }
                    why.merge(w, 1, Integer::sum);
                }
            require(false, "no Crystal Hollow within 48 cells of the spawn Eyrie; cell centres: " + why);
        }
        for (int cx = (s.x() - 32) >> 4; cx <= (s.x() + 32) >> 4; cx++)
            for (int cz = (s.z() - 32) >> 4; cz <= (s.z() + 32) >> 4; cz++) end.getChunk(cx, cz, ChunkStatus.FULL, true);
        BlockPos mid = new BlockPos(s.x(), s.floor() + 6, s.z());
        var biome = end.getBiome(mid);
        require(biome.is(ResourceKey.create(Registries.BIOME, EndOverhaul.id("crystal_hollow"))), "the hollow at " + mid + " is in " + biome.unwrapKey().orElse(null));
        int open = 0, nests = 0, trunk = 0, clusters = 0;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int x = s.x() - 24; x <= s.x() + 24; x++)
            for (int z = s.z() - 24; z <= s.z() + 24; z++) {
                if (!CaveSites.inChamber(s, x, s.floor() + 2, z, 0)) continue;
                if (end.getBlockState(m.set(x, s.floor() + 3, z)).isAir()) open++;
                for (int y = s.floor() - 2; y <= s.top() + 2; y++) {
                    var b = end.getBlockState(m.set(x, y, z));
                    if (b.is(ModUnder.CHIME_NEST.get())) nests++;
                    else if (b.is(net.minecraft.world.level.block.Blocks.AMETHYST_CLUSTER)) clusters++;
                }
            }
        for (int y = s.floor(); y <= s.top(); y++) if (end.getBlockState(m.set(s.x(), y, s.z())).is(net.minecraft.world.level.block.Blocks.AMETHYST_BLOCK)) trunk++;
        require(open > 100, "the hollow at " + mid + " is not hollow (" + open + " open columns)");
        require(trunk >= 8, "no Choir Tree trunk at " + mid + " (" + trunk + " amethyst blocks in the middle column)");
        var giants = io.github.rowena151.endoverhaul.under.CrystalHollowFeature.crystals(s);
        require(giants.size() >= 3, "only " + giants.size() + " giant crystals in the hollow at " + mid);
        for (var c : giants) {
            BlockPos half = BlockPos.containing(c.x() + c.ux() * c.length() / 2, c.y() + c.uy() * c.length() / 2, c.z() + c.uz() * c.length() / 2);
            require(!end.getBlockState(half).isAir(), "the giant crystal through " + half + " is missing");
        }
        // its voices: every crystal answers to a touch, and together they wake the Choir Tree
        var hollow = io.github.rowena151.endoverhaul.under.CrystalChoir.at(end, mid);
        require(hollow != null && hollow.size() == giants.size(), "the hollow at " + mid + " has no choir");
        int rang = 0;
        for (int i = 0; i < hollow.size(); i++) if (io.github.rowena151.endoverhaul.under.AmethystHush.ring(end, hollow.middle(i)) >= 0) rang++;
        require(hollow.singing(), "ringing " + rang + " of " + hollow.size() + " crystals did not wake the Choir Tree at " + mid);
        require(nests > 0, "no Chime Nest in the hollow at " + mid);
        long dwellers = CrystalHollowFeature.SETTLED.stream().filter(p -> p.closerThan(mid, 48)).count();
        require(dwellers > 0, "no Chime Crawler lives in the hollow at " + mid);
        double[] a = CaveSites.axis(s, s.top() + 6);
        BlockPos flue = BlockPos.containing(a[0], s.top() + 6, a[1]);
        require(end.getBlockState(flue).isAir() || end.getBlockState(flue).getBlock() instanceof net.minecraft.world.level.block.AmethystClusterBlock, "the flue at " + flue + " is shut: " + end.getBlockState(flue));
        EndOverhaul.LOGGER.info("SMOKE crystal hollow at {} (r {}, floor {}, top {}): {} open columns, trunk {}, {} nests, {} crawlers, {} clusters, {} dressed",
                mid, (int) s.rx(), s.floor(), s.top(), open, trunk, nests, dwellers, clusters, CrystalHollowFeature.DRESSED.size());
    }
}
