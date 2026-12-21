package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.gametest.FenSmoke;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModFen;
import io.github.rowena151.endoverhaul.worldgen.EndBiomes;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Dev-only stops for the Breath Fen (docs/20): the nearest alive fen from above, inside a hollow and at a pool; the same
 * spots after its domain is abandoned and random ticks have run a while (moss greyed, ash, pools dry, grey ash air);
 * then the nearest fen generated dead. Run with {@code scripts/tour.sh fen}.
 */
final class FenTour {
    private FenTour() {}

    private static final String END = "execute in minecraft:the_end run ";

    static void stops(MinecraftServer server, VisualPassTour.Sink sink) {
        ServerLevel end = server.getLevel(Level.END);
        ClusterLattice l = EndLattice.get(server);
        sink.add("fen-go", List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "time set noon", "effect clear @s", "gamerule doMobSpawning true"), 40,
                () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = true));
        int[] alive = FenSmoke.spot(l, 80000, true), dead = FenSmoke.spot(l, 60000, false);
        EndOverhaul.LOGGER.info("TOUR Breath Fen: alive spot {}, dead spot {}", java.util.Arrays.toString(alive), java.util.Arrays.toString(dead));
        if (alive != null) {
            int[] at = focus(end, alive);
            views(sink, end, at, "fen-alive-", true);
            var d = EndBiomes.domainNear(l, alive[0], alive[1]);
            List<String> quiet = new ArrayList<>();
            quiet.add("endoverhaul domain set " + d.cell().i() + " " + d.cell().j() + " abandoned");
            // Random ticks only run near a player who is not a spectator: stand in the fen a while, ticks sped up.
            quiet.add("gamerule randomTickSpeed 1024");
            quiet.add("gamemode creative @s");
            quiet.add(END + "tp @s " + at[0] + " " + (at[1] + 1) + " " + at[2]);
            sink.add("fen-dying", quiet, 400, null);
            sink.add("fen-died", List.of("gamerule randomTickSpeed 3", "gamemode spectator @s"), 40, null);
            views(sink, end, at, "fen-dead-", false);
            sink.add("fen-restore", List.of("endoverhaul domain set " + d.cell().i() + " " + d.cell().j() + " active"), 10, null);
        }
        if (dead != null) views(sink, end, focus(end, dead), "fen-gen-dead-", false);
    }

    /** The fen spot's lowest floor near it (the heart of a hollow), or a pool if one is near: x, floor y, z. */
    private static int[] focus(ServerLevel end, int[] at) {
        for (int i = -3; i <= 3; i++)
            for (int j = -3; j <= 3; j++) end.getChunk((at[0] >> 4) + i, (at[1] >> 4) + j, ChunkStatus.FULL, true);
        int[] best = null;
        int bestScore = Integer.MAX_VALUE;
        for (int x = at[0] - 32; x <= at[0] + 32; x += 2)
            for (int z = at[1] - 32; z <= at[1] + 32; z += 2) {
                int top = topAt(end, x, z);
                if (top <= 20) continue; // the void-tear sea, not the island
                boolean pool = false, floor = false;
                for (int y = top; y > top - 4; y--) {
                    var st = end.getBlockState(new BlockPos(x, y, z));
                    pool |= st.is(ModFen.FEN_SILT.get());
                    floor |= st.is(ModFen.ASHEN_MOSS.get()) || st.is(io.github.rowena151.endoverhaul.registry.ModBloom.BREATH_MOSS.get());
                }
                if (!pool && !floor) continue;
                int score = top * 4 + (pool ? -1000 : 0) + (Math.abs(x - at[0]) + Math.abs(z - at[1])) / 8;
                if (score < bestScore) {
                    bestScore = score;
                    best = new int[] {x, top, z};
                }
            }
        EndOverhaul.LOGGER.info("TOUR Breath Fen focus near {} {}: {} (height there {}, block at y 60 {})", at[0], at[1], java.util.Arrays.toString(best),
                io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING, at[0], at[1]), end.getBlockState(new BlockPos(at[0], 60, at[1])));
        return best == null ? new int[] {at[0], topAt(end, at[0], at[1]), at[1]} : best;
    }

    /** The highest solid or fluid block of a column, scanned down (the heightmaps of chunks generated on the client's call may lag). */
    private static int topAt(ServerLevel end, int x, int z) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, 0, z);
        for (int y = 127; y > end.getMinBuildHeight(); y--) {
            var st = end.getBlockState(p.setY(y));
            if (!st.isAir() && (st.isSolid() || !st.getFluidState().isEmpty())) return y;
        }
        return end.getMinBuildHeight();
    }

    private static void views(VisualPassTour.Sink sink, ServerLevel end, int[] at, String p, boolean arrive) {
        int x = at[0], y = at[1], z = at[2];
        sink.add(p + "arrive", List.of(END + "tp @s " + x + " " + (y + 60) + " " + z), arrive ? 300 : 120, null);
        sink.add(p + "above", List.of(tp(x - 30.5, y + 30, z - 30.5, x, y, z)), 160, null);
        sink.add(p + "high", List.of(tp(x + 0.5, y + 55, z - 40.5, x, y, z)), 120, null);
        // inside: stand in the hollow, in the direction where the floor stays lowest, looking back across it
        int[] cam = low(end, x, y, z, 14);
        int cy = Math.max(topAt(end, cam[0], cam[1]), y);
        sink.add(p + "inside", List.of(tp(cam[0] + 0.5, cy + 2.6, cam[1] + 0.5, x + (x - cam[0]) * 0.5, y + 1, z + (z - cam[1]) * 0.5)), 140, null);
        int[] near = low(end, x, y, z, 5);
        sink.add(p + "pool", List.of(tp(near[0] + 0.5, Math.max(topAt(end, near[0], near[1]), y) + 2.4, near[1] + 0.5, x, y, z)), 100, null);
    }

    /** Of eight spots {@code r} blocks round (x, z), the one whose floor is lowest (but over the island, not the void). */
    private static int[] low(ServerLevel end, int x, int y, int z, int r) {
        int[] best = {x - r, z};
        int bestTop = Integer.MAX_VALUE;
        for (int k = 0; k < 8; k++) {
            double a = k * Math.PI / 4;
            int cx = x + (int) Math.round(Math.cos(a) * r), cz = z + (int) Math.round(Math.sin(a) * r);
            int top = topAt(end, cx, cz);
            if (top < y - 3) continue;
            if (top < bestTop) {
                bestTop = top;
                best = new int[] {cx, cz};
            }
        }
        return best;
    }

    private static String tp(double x, double y, double z, double fx, double fy, double fz) {
        return END + "tp @s " + x + " " + y + " " + z + " facing " + fx + " " + fy + " " + fz;
    }
}
