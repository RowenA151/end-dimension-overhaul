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

    /**
     * Island chunks looked under round one place, and how far (in chunks) round it. One chunk alone brings 528 others
     * part-made with it, so 80 of them scattered over the End loaded 43,000 chunks and the smoke server ran out of memory
     * (Dec 22); ten side by side share theirs.
     */
    private static final int PER_PLACE = 10, REACH = 3;

    /** The top tendril of a clump in each of up to {@code chunks} island chunks that has one; {@code looked} gets how many were looked under. */
    public static List<BlockPos> find(ServerLevel end, ClusterLattice l, int chunks, int[] looked) {
        var rnd = new java.util.Random(11);
        List<BlockPos> out = new ArrayList<>();
        for (int i = 0; i < 40000 && looked[0] < chunks; i++) {
            int x = rnd.nextInt(40000) - 20000, z = rnd.nextInt(40000) - 20000;
            if (ClusterIslandsDensity.height(l, x, z) < 20) continue;
            int here = 0;
            for (int cx = -REACH; cx <= REACH && here < PER_PLACE && looked[0] < chunks; cx++)
                for (int cz = -REACH; cz <= REACH && here < PER_PLACE && looked[0] < chunks; cz++) {
                    int bx = x + cx * 16, bz = z + cz * 16;
                    double ground = ClusterIslandsDensity.height(l, bx, bz);
                    if (ground < 20) continue;
                    here++; // counted before the biome is known: a place in the wrong biome is left after PER_PLACE chunks
                    var ch = end.getChunk(bx >> 4, bz >> 4);
                    if (!end.getBiome(new BlockPos(bx, (int) ground - 4, bz)).is(StrayTendrilsFeature.BIOMES)) continue;
                    looked[0]++;
                    BlockPos best = null;
                    for (BlockPos q : BlockPos.betweenClosed(ch.getPos().getMinBlockX(), 1, ch.getPos().getMinBlockZ(), ch.getPos().getMaxBlockX(), 140, ch.getPos().getMaxBlockZ()))
                        if (ch.getBlockState(q).is(ModWorldgen.VOID_TENDRIL.get()) && (best == null || q.getY() > best.getY())) best = q.immutable();
                    if (best != null) out.add(best);
                }
        }
        return out;
    }
}
