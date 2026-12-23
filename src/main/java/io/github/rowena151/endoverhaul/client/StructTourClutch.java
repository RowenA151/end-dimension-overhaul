package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.chorus.WyrmClutches;
import io.github.rowena151.endoverhaul.config.GroveConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.ClutchSites;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/** Dev-only stops for the Wyrm Clutches: the three nearest the first Eyrie, from four sides and above. Run with {@code scripts/tour.sh st-clutch}. */
final class StructTourClutch {
    private StructTourClutch() {}

    private static final int WANTED = 3, SITES = 40;

    static void stops(MinecraftServer server, VisualPassTour.Sink sink) {
        ServerLevel end = server.getLevel(Level.END);
        ClusterLattice l = EndLattice.get(server);
        int e = l.settings().endScale();
        var c = l.cluster(0, 0);
        double x0 = c.centerX() * (double) e, z0 = c.centerZ() * (double) e;
        var sites = new java.util.ArrayList<>(ClutchSites.near(l, x0, z0, 8000, GroveConfig.clutchSites()));
        sites.sort(java.util.Comparator.comparingDouble(s -> s.distance(x0, z0)));
        sink.add("st-clutch-go", List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "time set noon", "weather clear", "effect clear @s"),
                40, () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = true));
        int n = 0;
        io.github.rowena151.endoverhaul.EndOverhaul.LOGGER.info("TOUR {} clutch sites", sites.size());
        for (int i = 0; i < Math.min(SITES, sites.size()) && n < WANTED; i++) {
            ClutchSites.Site s = sites.get(i);
            BlockPos at = server.submit(() -> {
                end.getChunk(s.x() >> 4, s.z() >> 4);
                return WyrmClutches.find(end, s);
            }).join();
            io.github.rowena151.endoverhaul.EndOverhaul.LOGGER.info("TOUR clutch site {}, {}: {}", s.x(), s.z(), at);
            if (at == null) continue;
            String p = "st-clutch-" + ++n + "-";
            int x = at.getX(), y = at.getY(), z = at.getZ();
            sink.add(p + "far", List.of(tp(x + 22, y + 11, z + 14, x, y, z)), 300, null);
            sink.add(p + "back", List.of(tp(x - 20, y + 10, z - 16, x, y, z)), 60, null);
            sink.add(p + "near", List.of(tp(x + 11, y + 2.2, z - 6, x, y, z)), 60, null);
            sink.add(p + "above", List.of(tp(x + 2, y + 24, z + 1, x, y, z)), 60, null);
        }
    }

    private static String tp(double x, double y, double z, double fx, double fy, double fz) {
        return "execute in minecraft:the_end anchored eyes run tp @s " + x + " " + (y - 1.62) + " " + z + " facing " + fx + " " + fy + " " + fz;
    }
}
