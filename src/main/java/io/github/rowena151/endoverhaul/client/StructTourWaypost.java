package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.structure.WaypostLayout;
import io.github.rowena151.endoverhaul.worldgen.WaypostSites;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.status.ChunkStatus;

/**
 * Dev-only stops for the Wayposts (Ribbons landmark, Dec 21): the nearest Waypost to the spawn Eyrie from far off, from the
 * lower strip at its foot, from the upper strip by its door, its lantern close up and in at its bottom door. Run with {@code scripts/tour.sh waypost}.
 */
final class StructTourWaypost {
    private StructTourWaypost() {}

    private static final String END = "execute in minecraft:the_end run ";

    static void stops(MinecraftServer server, VisualPassTour.Sink sink) {
        ServerLevel end = server.getLevel(Level.END);
        if (end == null) return;
        ClusterLattice l = EndLattice.get(server);
        int e = l.settings().endScale();
        Cluster spawn = l.cluster(0, 0);
        var sites = WaypostSites.near(l, spawn.centerX() * (double) e, spawn.centerZ() * (double) e, 9000);
        for (int reach = 14000; sites.isEmpty() && reach <= 24000; reach += 5000) sites = WaypostSites.near(l, spawn.centerX() * (double) e, spawn.centerZ() * (double) e, reach);
        if (sites.isEmpty()) return;
        var s = sites.get(0);
        for (int cx = s.chunkX() - 3; cx <= s.chunkX() + 3; cx++)
            for (int cz = s.chunkZ() - 3; cz <= s.chunkZ() + 3; cz++) end.getChunk(cx, cz, ChunkStatus.FULL, true);
        WaypostLayout plan = s.layout(io.github.rowena151.endoverhaul.config.WaypostConfig.lanternLift());
        int x = s.x(), z = s.z(), y = s.floor(), top = y + plan.lantern;
        int[] lo = plan.lowerDoor(), up = plan.upperDoor();
        EndOverhaul.LOGGER.info("TOUR waypost at {} {} {} (upper walk {}, lantern {})", x, y, z, s.upper(), top);
        sink.add("waypost-go", List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "time set noon", "effect clear @s",
                "effect give @s minecraft:night_vision infinite 0 true"), 40, () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = true));
        // far off, level with the upper strip, the tower between both strips
        sink.add("waypost-far", List.of(END + "tp @s " + (x + lo[0] * 34 + lo[1] * 14 + 0.5) + " " + (s.upper() + 4) + " " + (z + lo[1] * 34 - lo[0] * 14 + 0.5)
                + " facing " + x + " " + (y + plan.lantern / 2) + " " + z), 300, null);
        // on the lower strip, under the upper one, the bottom door and the tower's foot
        sink.add("waypost-foot", List.of(END + "tp @s " + (x + lo[0] * 13 + lo[1] * 5 + 0.5) + " " + (y + 3) + " " + (z + lo[1] * 13 - lo[0] * 5 + 0.5)
                + " facing " + x + " " + (y + 3) + " " + z), 120, null);
        // from the upper strip, the upper door
        sink.add("waypost-upper", List.of(END + "tp @s " + (x + up[0] * 10 + up[1] * 3 + 0.5) + " " + (s.upper() + 3) + " " + (z + up[1] * 10 - up[0] * 3 + 0.5)
                + " facing " + x + " " + (s.upper() + 2) + " " + z), 120, null);
        // the lantern and its anchor, close up
        sink.add("waypost-lantern", List.of(END + "tp @s " + (x + 5.5) + " " + (top + 3) + " " + (z + 5.5) + " facing " + x + " " + top + " " + z), 100, null);
        // at the bottom door's landing, looking in at the stair's first steps
        sink.add("waypost-door", List.of(END + "tp @s " + (x + lo[0] * 5 + 0.5) + " " + (y + 1.6) + " " + (z + lo[1] * 5 + 0.5) + " facing " + x + " " + (y + 1) + " " + z), 80, null);
        sink.add("waypost-done", List.of("effect clear @s"), 5, () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = false));
    }
}
