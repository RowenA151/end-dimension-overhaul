package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.gametest.SurfaceSurvey;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.skylayer.SkyGround;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Dev-only stops at places drawn by lot in every surface biome and on their borders ({@link SurfaceSurvey}), each from the
 * ground and from above, so the ordinary land is looked at and not only the best of it. {@code scripts/tour.sh survey}
 * ({@code survey-in}: the biomes, {@code survey-edge}: the borders; {@code -PtourJvmArgs=-Dendoverhaul.survey=2}: another draw).
 */
final class SurveyTour {
    private SurveyTour() {}

    static void stops(MinecraftServer server, List<String> onlys, VisualPassTour.Sink sink) {
        ServerLevel end = server.getLevel(Level.END);
        ClusterLattice l = EndLattice.get(server);
        sink.add("survey-go", List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "time set noon", "weather clear", "gamerule doMobSpawning false", "effect clear @s"),
                40, () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = true));
        for (boolean borders : new boolean[] {false, true}) {
            String kind = borders ? "survey-edge-" : "survey-in-";
            int n = 0;
            for (SurfaceSurvey.Spot s : SurfaceSurvey.spots(l, SurfaceSurvey.draw(), borders ? 1 : 2, borders)) {
                String name = kind + s.name() + "-" + n++;
                if (!onlys.isEmpty() && onlys.stream().noneMatch(o -> name.startsWith(o))) continue;
                server.submit(() -> stop(end, s, name, sink)).join();
            }
        }
        sink.add("survey-done", List.of("gamerule doMobSpawning true"), 5, () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = false));
    }

    private static void stop(ServerLevel end, SurfaceSurvey.Spot s, String name, VisualPassTour.Sink sink) {
        int y = top(end, s.x(), s.z());
        EndOverhaul.LOGGER.info("TOUR {} at {} {} {}", name, s.x(), y, s.z());
        // from the ground, toward the most land at about its own height
        double best = 0;
        int most = -1;
        for (int k = 0; k < 16; k++) {
            double a = k * Math.PI / 8;
            int land = 0;
            for (int d = 4; d <= 48; d += 4) if (Math.abs(top(end, s.x() + (int) (Math.cos(a) * d), s.z() + (int) (Math.sin(a) * d)) - y) < 10) land++;
            if (land <= most) continue;
            most = land;
            best = a;
        }
        double dx = Math.cos(best), dz = Math.sin(best), x = s.x() + 0.5, z = s.z() + 0.5;
        if (s.other() != null) {
            dx = s.bx() / Math.hypot(s.bx(), s.bz());
            dz = s.bz() / Math.hypot(s.bx(), s.bz());
        }
        sink.add(name + "-eye", List.of(tp(x, y + 0.1, z, x + dx * 24, y + 0.5, z + dz * 24)), 260, null);
        sink.add(name + "-high", List.of(tp(x - dx * 30, y + 26, z - dz * 30, x + dx * 12, y, z + dz * 12)), 200, null);
    }

    private static int top(ServerLevel end, int x, int z) {
        end.getChunk(x >> 4, z >> 4);
        return SkyGround.height(end, Heightmap.Types.OCEAN_FLOOR, x, z);
    }

    private static String tp(double x, double y, double z, double fx, double fy, double fz) {
        return String.format(Locale.ROOT, "execute in minecraft:the_end run tp @s %.2f %.2f %.2f facing %.2f %.2f %.2f", x, y, z, fx, fy, fz);
    }
}
