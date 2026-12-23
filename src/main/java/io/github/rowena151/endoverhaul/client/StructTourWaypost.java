package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.structure.WaypostLayout;
import io.github.rowena151.endoverhaul.structure.WaypostPiece;
import io.github.rowena151.endoverhaul.worldgen.WaypostSites;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.status.ChunkStatus;

/**
 * Dev-only stops for the Wayposts (Ribbons landmark, Dec 21): the nearest one to the spawn Eyrie
 * that is still lit, the nearest dark one and the nearest never finished, each from far off, at its foot, its halt, its upper door, its lantern and its bottom door. Run with {@code scripts/tour.sh waypost}.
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
        sink.add("waypost-go", List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "time set noon", "effect clear @s",
                "effect give @s minecraft:night_vision infinite 0 true"), 40, () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = true));
        String[] names = {"lit", "dark", "unfinished"};
        boolean[] seen = new boolean[names.length];
        int lift = io.github.rowena151.endoverhaul.config.WaypostConfig.lanternLift();
        for (var s : sites) {
            WaypostPiece piece = WaypostPiece.of(s, server.getWorldData().worldGenOptions().seed(), lift, l);
            if (seen[piece.form()]) continue;
            seen[piece.form()] = true;
            tower(end, s, piece, "waypost-" + names[piece.form()], sink);
        }
        sink.add("waypost-done", List.of("effect clear @s"), 5, () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = false));
    }

    /** One tower: from far off, its foot, its halt, the way from its upper door, its lantern, and in at the bottom door. */
    private static void tower(ServerLevel end, WaypostSites.Site s, WaypostPiece piece, String name, VisualPassTour.Sink sink) {
        for (int cx = s.chunkX() - 3; cx <= s.chunkX() + 3; cx++)
            for (int cz = s.chunkZ() - 3; cz <= s.chunkZ() + 3; cz++) end.getChunk(cx, cz, ChunkStatus.FULL, true);
        WaypostLayout plan = piece.layout();
        int x = s.x(), z = s.z(), y = s.floor(), top = y + plan.lantern;
        int[] lo = plan.lowerDoor(), up = plan.upperDoor(), halt = piece.haltSide();
        EndOverhaul.LOGGER.info("TOUR {} at {} {} {} (upper walk {}, lantern {})", name, x, y, z, s.upper(), top);
        // far off, level with the upper strip, the tower between both strips
        sink.add(name + "-far", List.of(at(x + lo[0] * 34 + lo[1] * 14, s.upper() + 4, z + lo[1] * 34 - lo[0] * 14, x, y + plan.lantern / 2, z)), 300, null);
        // on the lower strip, under the upper one, the bottom door and the tower's foot
        sink.add(name + "-foot", List.of(at(x + lo[0] * 15 + lo[1] * 6, y + 5, z + lo[1] * 15 - lo[0] * 6, x, y + 3, z)), 120, null);
        if (halt != null) sink.add(name + "-halt", List.of(at(x + halt[0] * 11 + halt[1] * 4, y + 3, z + halt[1] * 11 - halt[0] * 4, x + halt[0] * 3, y, z + halt[1] * 3)), 100, null);
        // from the upper strip, the upper door and what lies by it
        sink.add(name + "-upper", List.of(at(x + up[0] * 15 + up[1] * 6, s.upper() + 6, z + up[1] * 15 - up[0] * 6, x, s.upper() + 2, z)), 120, null);
        // the lantern and its anchor, close up
        sink.add(name + "-lantern", List.of(at(x + 8, top + 6, z + 8, x, top + 1, z)), 100, null);
        // at the bottom door's landing, looking in at the stair's first steps
        sink.add(name + "-door", List.of(at(x + lo[0] * 6, y + 1.6, z + lo[1] * 6, x, y + 1, z)), 80, null);
    }

    private static String at(double x, double y, double z, double tx, double ty, double tz) {
        return END + "tp @s " + (x + 0.5) + " " + y + " " + (z + 0.5) + " facing " + (tx + 0.5) + " " + ty + " " + (tz + 0.5);
    }
}
