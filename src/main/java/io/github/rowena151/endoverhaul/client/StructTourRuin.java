package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.Satellite;
import io.github.rowena151.endoverhaul.registry.ModBlocks;
import io.github.rowena151.endoverhaul.structure.ThresholdRuinPiece;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.status.ChunkStatus;

/**
 * Dev-only stops for the Threshold Ruin pass: the ruins under satellites of clusters no smoke check touches (so they
 * generate fresh with the current code), from the surface, down the stair, across the Keeper's hall both ways, into
 * each side wing, the vault and the frame room. Run with {@code ENDOVERHAUL_TOUR_ONLY=st-ruin}.
 */
final class StructTourRuin {
    private StructTourRuin() {}

    private static final String OW = "execute in minecraft:overworld run ";

    static void stops(MinecraftServer server, ClusterLattice l, Cluster spawn, VisualPassTour.Sink sink) {
        ServerLevel ow = server.overworld();
        List<Satellite> picks = new ArrayList<>();
        for (int[] d : new int[][] {{2, 0}, {0, 2}, {-2, 1}}) {
            var c = l.cluster(spawn.cell().i() + d[0], spawn.cell().j() + d[1]);
            if (!c.satellites().isEmpty()) picks.add(c.satellites().get(0));
        }
        List<String> base = List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "time set noon", "weather clear",
                "effect give @s minecraft:night_vision infinite 0 true");
        int n = 0;
        for (Satellite s : picks) {
            ow.getChunk(s.x() >> 4, s.z() >> 4, ChunkStatus.FULL, true);
            int fy = -999;
            for (int y = ow.getMinBuildHeight(); y < ow.getMaxBuildHeight(); y++)
                if (ow.getBlockState(new BlockPos(s.x() - 1, y, s.z())).is(ModBlocks.THRESHOLD_FRAME.get())) {
                    fy = y;
                    break;
                }
            if (fy == -999) continue;
            int ox = s.x() - ThresholdRuinPiece.FRAME_X, oy = fy - 1, oz = s.z() - ThresholdRuinPiece.FRAME_Z;
            for (int cx = -1; cx <= 1; cx++)
                for (int cz = -1; cz <= 1; cz++) ow.getChunk(((ox + 11) >> 4) + cx, (oz >> 4) + cz, ChunkStatus.FULL, true);
            int ground = ow.getMaxBuildHeight() - 1;
            while (ground > ow.getMinBuildHeight() && !ow.getBlockState(new BlockPos(ox + 11, ground, oz - 3)).blocksMotion()) ground--;
            String name = "st-ruin-" + (++n);
            EndOverhaul.LOGGER.info("TOUR {}: ruin origin {} {} {}, entrance ground {}", name, ox, oy, oz, ground);
            List<String> go = new ArrayList<>(base);
            go.add(OW + "tp @s " + (ox + 18.5) + " " + (ground + 9) + " " + (oz - 11.5) + " facing " + (ox + 11) + " " + ground + " " + (oz + 1));
            sink.add(name + "-entrance", go, n == 1 ? 400 : 300, null);
            sink.add(name + "-entrance2", List.of(OW + "tp @s " + (ox + 3.5) + " " + (ground + 4) + " " + (oz + 9.5) + " facing " + (ox + 11) + " " + (ground + 1) + " " + oz), 60, null);
            sink.add(name + "-stair", List.of(OW + "tp @s " + (ox + 11.5) + " " + (oy + 12.5) + " " + (oz + 2.5) + " 0 30"), 80, null);
            sink.add(name + "-hall", List.of(OW + "tp @s " + (ox + 11.5) + " " + (oy + 5) + " " + (oz + 16.5) + " 0 15"), 100, null);
            sink.add(name + "-hall-back", List.of(OW + "tp @s " + (ox + 15.5) + " " + (oy + 6) + " " + (oz + 29.5) + " 150 15"), 60, null);
            sink.add(name + "-mural-w", List.of(OW + "tp @s " + (ox + 8.5) + " " + (oy + 5) + " " + (oz + 17.5) + " facing " + (ox + 0.5) + " " + (oy + 5) + " " + (oz + 16.5)), 60, null);
            sink.add(name + "-mural-e", List.of(OW + "tp @s " + (ox + 14.5) + " " + (oy + 5) + " " + (oz + 27.5) + " facing " + (ox + 22.5) + " " + (oy + 5) + " " + (oz + 28.5)), 60, null);
            sink.add(name + "-west", List.of(OW + "tp @s " + (ox - 4.5) + " " + (oy + 4) + " " + (oz + 27.5) + " facing " + (ox - 13) + " " + (oy + 2) + " " + (oz + 21)), 60, null);
            sink.add(name + "-west2", List.of(OW + "tp @s " + (ox - 12.5) + " " + (oy + 5) + " " + (oz + 18.5) + " facing " + (ox - 4) + " " + (oy + 1) + " " + (oz + 26)), 60, null);
            sink.add(name + "-east", List.of(OW + "tp @s " + (ox + 27.5) + " " + (oy + 4) + " " + (oz + 19.5) + " facing " + (ox + 36) + " " + (oy + 2) + " " + (oz + 26)), 60, null);
            sink.add(name + "-east2", List.of(OW + "tp @s " + (ox + 34.5) + " " + (oy + 5) + " " + (oz + 28.5) + " facing " + (ox + 26) + " " + (oy + 1) + " " + (oz + 20)), 60, null);
            sink.add(name + "-corridor", List.of(OW + "tp @s " + (ox + 18.5) + " " + (oy + 2.5) + " " + (oz + 23.5) + " facing " + (ox + 30) + " " + (oy + 1.5) + " " + (oz + 23.5)), 60, null);
            sink.add(name + "-vault", List.of(OW + "tp @s " + (ox + 11.5) + " " + (oy + 2.6) + " " + (oz + 32.5) + " 0 15"), 60, null);
            sink.add(name + "-frame", List.of(OW + "tp @s " + (ox + 12) + " " + (oy + 4) + " " + (oz + 39) + " 0 40"), 60, null);
            if (n >= 2) break;
        }
    }
}
