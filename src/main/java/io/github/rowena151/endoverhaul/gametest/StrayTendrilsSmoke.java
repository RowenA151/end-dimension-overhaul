package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.KelpBellConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.registry.ModWorldgen;
import io.github.rowena151.endoverhaul.worldgen.ClusterIslandsDensity;
import io.github.rowena151.endoverhaul.worldgen.StrayTendrilsFeature;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/** Smoke check for the few Void Tendrils under ordinary End islands (2026-12-22): some, never many, each one held. */
public final class StrayTendrilsSmoke {
    private StrayTendrilsSmoke() {}

    /** How many island chunks to look under. */
    private static final int CHUNKS = 80;

    static void check(ServerLevel end, ClusterLattice l) {
        int[] looked = new int[1];
        List<BlockPos> clumps = find(end, l, CHUNKS, looked);
        EndOverhaul.LOGGER.info("SMOKE stray tendrils: under {} of {} island chunks, e.g. {}", clumps.size(), looked[0], clumps.stream().limit(3).toList());
        if (KelpBellConfig.strayChance() < 0.05) return;
        if (clumps.isEmpty()) throw new IllegalStateException("no Void Tendrils under " + looked[0] + " island chunks");
        if (clumps.size() > looked[0] / 3) throw new IllegalStateException("Void Tendrils under " + clumps.size() + " of " + looked[0] + " island chunks: more than a few");
        for (BlockPos p : clumps)
            if (!end.getBlockState(p).canSurvive(end, p)) throw new IllegalStateException("a tendril holds on to nothing at " + p);
    }

    /** The top tendril of a clump in each of up to {@code chunks} island chunks that has one; {@code looked} gets how many were looked under. */
    public static List<BlockPos> find(ServerLevel end, ClusterLattice l, int chunks, int[] looked) {
        var rnd = new java.util.Random(11);
        List<BlockPos> out = new ArrayList<>();
        for (int i = 0; i < 40000 && looked[0] < chunks; i++) {
            int x = rnd.nextInt(40000) - 20000, z = rnd.nextInt(40000) - 20000;
            double ground = ClusterIslandsDensity.height(l, x, z);
            if (ground < 20) continue;
            var ch = end.getChunk(x >> 4, z >> 4);
            if (!end.getBiome(new BlockPos(x, (int) ground - 4, z)).is(StrayTendrilsFeature.BIOMES)) continue;
            looked[0]++;
            BlockPos best = null;
            for (BlockPos q : BlockPos.betweenClosed(ch.getPos().getMinBlockX(), 1, ch.getPos().getMinBlockZ(), ch.getPos().getMaxBlockX(), 140, ch.getPos().getMaxBlockZ()))
                if (ch.getBlockState(q).is(ModWorldgen.VOID_TENDRIL.get()) && (best == null || q.getY() > best.getY())) best = q.immutable();
            if (best != null) out.add(best);
        }
        return out;
    }
}
