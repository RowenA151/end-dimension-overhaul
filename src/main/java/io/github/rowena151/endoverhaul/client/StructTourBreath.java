package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.dragon.DragonArena;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Dev-only stops for the breath zone round a perch (T13): from high over the nest so the scoured clearing and its
 * ragged edge show against the grove, then at the edge and inside at eye height. Two Eyries, so their zones differ.
 * Run with {@code scripts/tour.sh st-breath}.
 */
final class StructTourBreath {
    private StructTourBreath() {}

    private static final String END = "execute in minecraft:the_end run ";

    static void stops(MinecraftServer server, VisualPassTour.Sink sink) {
        ServerLevel end = server.getLevel(Level.END);
        ClusterLattice l = EndLattice.get(server);
        int e = l.settings().endScale();
        sink.add("st-breath-go", List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "time set noon", "weather clear",
                "effect give @s minecraft:night_vision infinite 0 true"), 40, () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = true));
        zone(sink, end, l.cluster(0, 0), e, "st-breath-a-");
        zone(sink, end, l.cluster(1, 0), e, "st-breath-b-");
    }

    private static void zone(VisualPassTour.Sink sink, ServerLevel end, Cluster c, int e, String p) {
        int[] perch = DragonArena.perch(c, e, EndOverhaulConfig.perchOffset());
        int px = perch[0], pz = perch[1];
        end.getChunk(px >> 4, pz >> 4, ChunkStatus.FULL, true);
        int py = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING, px, pz) - 6;
        int r = EndOverhaulConfig.breathZoneAverageRadius();
        sink.add(p + "above", List.of(tp(px + 0.5, py + 80, pz - 70.5, px, py, pz + 10)), 400, null);
        sink.add(p + "wide-east", List.of(tp(px + r + 70.5, py + 55, pz + 0.5, px, py, pz)), 300, null);
        sink.add(p + "wide-west", List.of(tp(px - r - 70.5, py + 55, pz + 20.5, px, py, pz)), 300, null);
        sink.add(p + "edge", List.of(tp(px + r + 22.5, py + 10, pz + 30.5, px + r - 20, py, pz - 10)), 200, null);
        sink.add(p + "inside", List.of(tp(px + 40.5, py + 4, pz + 12.5, px, py + 3, pz)), 160, null);
    }

    private static String tp(double x, double y, double z, double fx, double fy, double fz) {
        return END + "tp @s " + x + " " + y + " " + z + " facing " + fx + " " + fy + " " + fz;
    }
}
