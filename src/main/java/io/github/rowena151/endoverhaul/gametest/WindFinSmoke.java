package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.terrain.WindFin;
import io.github.rowena151.endoverhaul.worldgen.RibbonEdgeFeature;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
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
        int stood = 0, built = 0;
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
            stood++;
        }
        if (stood == 0 && built == 0) throw new AssertionError("no wind fin stood");
    }
}
