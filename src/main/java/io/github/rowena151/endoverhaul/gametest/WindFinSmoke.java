package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.terrain.WindFin;
import io.github.rowena151.endoverhaul.worldgen.RibbonEdgeFeature;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.status.ChunkStatus;

/** Smoke check: the Ribbons' wind fins, drawn chunk by chunk, come out whole and rooted (Dec 22). */
final class WindFinSmoke {
    private WindFinSmoke() {}

    private static final int LOOK = 5;

    static void check(ServerLevel end, ClusterLattice l) {
        int[] at = VerticalTerrainSmoke.ribbonSpot(l);
        if (at == null) throw new AssertionError("no Ribbon region found round the spawn cluster");
        List<RibbonEdgeFeature.Fin> fins = RibbonEdgeFeature.fins(l, at[0], at[1], 40);
        if (fins.isEmpty()) throw new AssertionError("no wind fin within 40 chunks of the Ribbon at " + at[0] + "," + at[1]);
        int stood = 0, built = 0, eyes = 0, drifts = 0;
        for (RibbonEdgeFeature.Fin f : fins.subList(0, Math.min(LOOK, fins.size()))) {
            WindFin s = f.shape();
            int reach = (int) Math.ceil(s.reach());
            for (int cx = f.x() - reach >> 4; cx <= f.x() + reach >> 4; cx++)
                for (int cz = f.z() - reach >> 4; cz <= f.z() + reach >> 4; cz++) end.getChunk(cx, cz, ChunkStatus.FULL, true);
            if (RibbonEdgeFeature.built(end, f)) {
                built++;
                continue;
            }
            int missing = 0, all = 0;
            BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
            for (int dx = -reach; dx <= reach; dx++)
                for (int dz = -reach; dz <= reach; dz++)
                    for (int k = 0; k < s.height; k++) {
                        if (!s.rock(dx, k, dz)) continue;
                        all++;
                        if (end.getBlockState(m.set(f.x() + dx, f.y() + 1 + k, f.z() + dz)).isAir()) missing++;
                    }
            boolean rooted = false;
            for (int k = 0; k <= WindFin.ROOT; k++) rooted |= !end.getBlockState(m.set(f.x(), f.y() - k, f.z())).isAir();
            EndOverhaul.LOGGER.info("SMOKE wind fin at {} {} {}: {} high, {} of {} blocks missing, rooted {}", f.x(), f.y(), f.z(), s.height, missing, all, rooted);
            if (!rooted) throw new AssertionError("a wind fin hangs over air at " + f.x() + "," + f.y() + "," + f.z());
            if (missing > all / 50) throw new AssertionError("a wind fin is cut at " + f.x() + "," + f.y() + "," + f.z() + ": " + missing + " of " + all + " blocks missing");
            for (int dx = -WindFin.MAX_REACH; dx <= WindFin.MAX_REACH; dx++) // what lies in its lee, where the ground is not a step up or down
                for (int dz = -WindFin.MAX_REACH; dz <= WindFin.MAX_REACH; dz++) {
                    int d = s.drift(dx, dz);
                    if (d > 1 && end.getBlockState(m.set(f.x() + dx, f.y() + d / 2, f.z() + dz)).is(Blocks.END_STONE)) drifts++;
                }
            if (s.eye) {
                int[] e = s.eyeMiddle();
                if (!end.getBlockState(m.set(f.x() + e[0], f.y() + 1 + e[1], f.z() + e[2])).isAir()) throw new AssertionError("the eye of the wind fin at " + f.x() + "," + f.y() + "," + f.z() + " is shut");
                eyes++;
            }
            stood++;
        }
        EndOverhaul.LOGGER.info("SMOKE wind fins: {} stood, {} with an eye, {} blocks of drift", stood, eyes, drifts);
        if (stood > 1 && drifts == 0) throw new AssertionError("no drift lies behind any of " + stood + " wind fins");
        if (stood == 0 && built == 0) throw new AssertionError("no wind fin stood");
    }

    /** Every chorus plant on the nearest Ribbon, and on others until there is enough to judge by, stays up when looked at, and some of it leans. */
    static void chorus(ServerLevel end, ClusterLattice l) {
        int[] at = VerticalTerrainSmoke.ribbonSpot(l);
        if (at == null) throw new AssertionError("no Ribbon region found round the spawn cluster");
        int stems = 0, tips = 0, sideways = 0;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        java.util.List<int[]> places = new java.util.ArrayList<>(java.util.List.of(at));
        for (var s : SurfaceSurvey.spots(l, 1, 12, false)) if (s.zone() == io.github.rowena151.endoverhaul.lattice.EndZones.Zone.RIBBON) places.add(new int[] {s.x(), s.z()});
        for (int[] place : places) for (int ring = 0; ring <= (place == at ? 12 : 4) && tips < 8; ring++)
            for (int i = -ring; i <= ring; i++)
                for (int j = -ring; j <= ring; j++) {
                    if (Math.max(Math.abs(i), Math.abs(j)) != ring) continue;
                    var chunk = end.getChunk((place[0] >> 4) + i, (place[1] >> 4) + j, ChunkStatus.FULL, true);
                    for (int s = 0; s < chunk.getSectionsCount(); s++) {
                        if (!chunk.getSection(s).maybeHas(b -> b.is(Blocks.CHORUS_PLANT))) continue;
                        int y0 = chunk.getMinBuildHeight() + s * 16;
                        for (BlockPos p : BlockPos.betweenClosed(chunk.getPos().getMinBlockX(), y0, chunk.getPos().getMinBlockZ(), chunk.getPos().getMaxBlockX(), y0 + 15, chunk.getPos().getMaxBlockZ())) {
                            var b = end.getBlockState(p);
                            if (!b.is(Blocks.CHORUS_PLANT) || !end.getBiome(p).unwrapKey().orElseThrow().location().getPath().equals("ribbons")) continue;
                            stems++;
                            if (end.getBlockState(m.setWithOffset(p, 0, 1, 0)).is(Blocks.CHORUS_FLOWER)) tips++;
                            if (end.getBlockState(m.setWithOffset(p, 0, -1, 0)).isAir()) sideways++;
                            if (!b.canSurvive(end, p)) throw new AssertionError("a chorus plant at " + p.toShortString() + " would come loose");
                        }
                    }
                }
        EndOverhaul.LOGGER.info("SMOKE combed chorus: {} stems, {} tips, {} arms over air", stems, tips, sideways);
        if (tips < 8) throw new AssertionError("only " + tips + " chorus tips on " + places.size() + " Ribbons, the first at " + at[0] + "," + at[1]);
        if (sideways * 2 < tips) throw new AssertionError("the Ribbons' chorus stands straight");
    }
}
