package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.registry.ModFluids;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import io.github.rowena151.endoverhaul.terrain.CaveSites;
import io.github.rowena151.endoverhaul.under.BreathingSlateBlock;
import io.github.rowena151.endoverhaul.under.DeepBreachFeature;
import io.github.rowena151.endoverhaul.under.UnderBiomes;
import io.github.rowena151.endoverhaul.worldgen.CaveBiomeDensity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * The smoke test's Deep Breach check (plan Dec 21): the nearest breach is open from its mouth through the shaft and the
 * Throat, in its biome, with Breathing Slate vents on its ledges and a Void Tears catch pool on its landing slab.
 */
public final class DeepBreachSmoke {
    private DeepBreachSmoke() {}

    private static void require(boolean ok, String message) {
        if (!ok) throw new IllegalStateException(message);
    }

    /** The breach nearest the spawn Eyrie (by cell rings), or null. */
    public static CaveSites.Site nearest(ClusterLattice l, int rings) {
        CaveSites sites = CaveBiomeDensity.sites(l);
        int k = CaveBiomeDensity.kindIndex(sites, UnderBiomes.DEEP_BREACH);
        if (k < 0) return null;
        Cluster c0 = l.cluster(0, 0);
        int e = l.settings().endScale(), cell = sites.kinds().get(k).cell();
        int ox = Math.floorDiv(c0.centerX() * e, cell), oz = Math.floorDiv(c0.centerZ() * e, cell);
        for (int r = 0; r < rings; r++)
            for (int dx = -r; dx <= r; dx++)
                for (int dz = -r; dz <= r; dz++)
                    if (Math.max(Math.abs(dx), Math.abs(dz)) == r) {
                        CaveSites.Site s = sites.site(k, ox + dx, oz + dz);
                        if (s != null) return s;
                    }
        return null;
    }

    public static void check(ServerLevel end, ClusterLattice l) {
        CaveSites.Site s = nearest(l, 24);
        require(s != null, "no Deep Breach within 24 cells of the spawn Eyrie");
        double reach = s.kind().reach();
        for (int cx = (int) (s.x() - reach) >> 4; cx <= (int) (s.x() + reach) >> 4; cx++)
            for (int cz = (int) (s.z() - reach) >> 4; cz <= (int) (s.z() + reach) >> 4; cz++) end.getChunk(cx, cz, ChunkStatus.FULL, true);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        // the Throat and the shaft are open on their axis from the lip to the island top
        double[] a0 = CaveSites.axis(s, s.top() + 20);
        int surface = end.getHeight(Heightmap.Types.WORLD_SURFACE, (int) Math.floor(a0[0]), (int) Math.floor(a0[1]));
        int shut = 0;
        String first = null;
        for (int y = s.floor(); y < 80; y++) {
            double[] a = CaveSites.axis(s, y);
            var st = end.getBlockState(m.set(Math.floor(a[0]), y, Math.floor(a[1])));
            if (!st.isAir() && !st.is(ModUnder.BREATHING_SLATE.get()) && !st.is(net.minecraft.tags.BlockTags.REPLACEABLE)) {
                shut++;
                if (first == null) first = m.toShortString() + " " + st;
            }
        }
        require(shut <= 2, "the breach at " + s.x() + " " + s.z() + " is shut on its axis in " + shut + " places, first " + first);
        BlockPos mid = BlockPos.containing(CaveSites.axis(s, s.floor() + 4)[0], s.floor() + 4, CaveSites.axis(s, s.floor() + 4)[1]);
        require(end.getBiome(mid).is(UnderBiomes.DEEP_BREACH_KEY), "the Throat at " + mid + " is in " + end.getBiome(mid).unwrapKey().orElse(null));
        // vents on the ledges
        int vents = 0;
        for (int x = s.x() - 24; x <= s.x() + 24; x++)
            for (int z = s.z() - 24; z <= s.z() + 24; z++)
                for (int y = s.top(); y < 90; y++) {
                    var st = end.getBlockState(m.set(x, y, z));
                    if (st.is(ModUnder.BREATHING_SLATE.get()) && st.getValue(BreathingSlateBlock.NATURAL)) vents++;
                }
        require(vents >= 2, "the breach at " + s.x() + " " + s.z() + " has " + vents + " Breathing Slate vents");
        // the catch pool
        double[] c = CaveSites.slabCentre(s);
        BlockPos pool = BlockPos.containing(c[0], CaveSites.slabTop(s), c[1]);
        require(end.getFluidState(pool).getType().isSame(ModFluids.VOID_TEARS.get()) || end.getBlockState(pool).is(ModFluids.VOID_TEARS_BLOCK.get()),
                "no catch pool at " + pool + ": " + end.getBlockState(pool));
        require(end.getBlockState(pool.below(io.github.rowena151.endoverhaul.config.UnderConfig.breachPoolDepth())).isSolidRender(end, pool.below(3)),
                "the catch pool at " + pool + " is not sealed");
        EndOverhaul.LOGGER.info("SMOKE deep breach at {} {} (lip {} r {}, top {}, slab {}, surface {}): {} vents, {} dressed", s.x(), s.z(), s.floor(), (int) s.rx(),
                s.top(), CaveSites.slabTop(s), surface, vents, DeepBreachFeature.DRESSED.size());
    }
}
