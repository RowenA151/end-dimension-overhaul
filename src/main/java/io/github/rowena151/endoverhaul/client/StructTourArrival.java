package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.Satellite;
import io.github.rowena151.endoverhaul.registry.ModBlocks;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.status.ChunkStatus;

/**
 * Dev-only stops for the arrival rooms of the spawn cluster: each from above, from the frame toward each side, and by its own light.
 * Run with {@code scripts/tour.sh st-arrival}.
 */
final class StructTourArrival {
    private StructTourArrival() {}

    private static final String END = "execute in minecraft:the_end run ";
    private static final int ROOMS = 6;

    static void stops(MinecraftServer server, VisualPassTour.Sink sink) {
        ServerLevel end = server.getLevel(Level.END);
        if (end == null) return;
        ClusterLattice l = EndLattice.get(server);
        int e = l.settings().endScale();
        Cluster spawn = l.cluster(0, 0);
        sink.add("st-arrival-go", List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "time set noon", "effect clear @s",
                "effect give @s minecraft:night_vision infinite 0 true"), 40, () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = true));
        int n = 0;
        for (Satellite s : spawn.satellites()) {
            if (n == ROOMS) break;
            int x = s.x() * e, z = s.z() * e;
            Integer y = floor(end, x, z);
            if (y == null) continue;
            String name = "st-arrival-" + ++n;
            EndOverhaul.LOGGER.info("TOUR {} at {} {} {}", name, x, y, z);
            sink.add(name + "-top", List.of(at(x - 9, y + 15, z + 13, x, y, z - 1)), 260, null);
            sink.add(name + "-west", List.of(at(x + 1, y + 3.5, z + 2, x - 4, y + 1, z + 1)), 40, null);
            sink.add(name + "-chapel-w", List.of(at(x - 4, y + 2, z, x - 8, y + 1.5, z)), 40, null);
            sink.add(name + "-chapel-e", List.of(at(x + 4, y + 2, z, x + 8, y + 1.5, z)), 40, null);
            sink.add(name + "-corner", List.of(at(x + 1, y + 2.5, z + 3, x + 5, y + 1, z + 4.5)), 40, null);
            sink.add(name + "-east", List.of(at(x - 2, y + 3, z + 4, x + 7, y + 1, z - 1)), 40, null);
            sink.add(name + "-back", List.of(at(x - 3, y + 3, z + 3, x + 1, y + 1, z - 8)), 40, null);
            sink.add(name + "-own", List.of("effect clear @s minecraft:night_vision", at(x + 3, y + 3, z + 3, x - 5, y + 1, z - 1)), 60, null);
            sink.add(name + "-nv", List.of("effect give @s minecraft:night_vision infinite 0 true"), 3, null);
        }
        sink.add("st-arrival-done", List.of("effect clear @s"), 5, () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = false));
    }

    /** The height of the room's floor at its satellite's centre: a block under its return portal; null without a room. */
    private static Integer floor(ServerLevel end, int x, int z) {
        end.getChunk(x + 2 >> 4, z - 1 >> 4, ChunkStatus.FULL, true);
        for (int y = end.getMinBuildHeight(); y < end.getMaxBuildHeight(); y++)
            if (end.getBlockState(new BlockPos(x + 2, y, z - 1)).is(ModBlocks.THRESHOLD_PORTAL.get())) return y - 1;
        return null;
    }

    private static String at(double x, double y, double z, double tx, double ty, double tz) {
        return END + "tp @s " + (x + 0.5) + " " + y + " " + (z + 0.5) + " facing " + (tx + 0.5) + " " + ty + " " + (tz + 0.5);
    }
}
