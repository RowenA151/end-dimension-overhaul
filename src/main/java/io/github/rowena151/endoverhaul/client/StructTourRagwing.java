package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import io.github.rowena151.endoverhaul.dragon.WildNest;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/**
 * Dev-only stops for the Ragwing's nest on its own island: three nests from far off, from the low side, from above and
 * inside, then a dragon posed on the last one. Run with {@code scripts/tour.sh st-ragnest}.
 */
final class StructTourRagwing {
    private StructTourRagwing() {}

    private static final String END = "execute in minecraft:the_end anchored eyes run ";

    static void stops(MinecraftServer server, VisualPassTour.Sink sink) {
        ServerLevel end = server.getLevel(Level.END);
        ClusterLattice l = EndLattice.get(server);
        int e = l.settings().endScale(), n = 0;
        sink.add("st-ragnest-go", List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "time set noon", "weather clear", "effect clear @s"),
                40, () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = true));
        for (int i = 0; i < 25 && n < 3; i++) {
            var wild = l.cluster(i % 5 - 2, i / 5 - 2).wild();
            if (wild.isEmpty()) continue;
            var w = wild.get(0);
            int x = w.centerX() * e, z = w.centerZ() * e;
            BlockPos nest = server.submit(() -> { // the level is the server thread's to change
                for (int cx = -2; cx <= 2; cx++) for (int cz = -2; cz <= 2; cz++) end.getChunk((x >> 4) + cx, (z >> 4) + cz);
                BlockPos laid = WildNest.lay(end, x, z);
                if (laid != null) io.github.rowena151.endoverhaul.home.BigHomes.ragwing(end, w.key(), laid);
                return laid;
            }).join();
            if (nest == null) continue;
            int y = nest.getY();
            double a = WildNest.plan(end.getSeed(), x, z).way(), c = Math.cos(a), s = Math.sin(a);
            String p = "st-ragnest-" + ++n + "-";
            sink.add(p + "far", List.of(tp(x + c * 46 + s * 18, y + 16, z + s * 46 - c * 18, x, y + 1, z)), 300, null);
            sink.add(p + "way", List.of(tp(x + c * 17, y + 3, z + s * 17, x, y + 1, z)), 60, null);
            sink.add(p + "side", List.of(tp(x - s * 17, y + 3, z + c * 17, x, y + 1, z)), 60, null);
            sink.add(p + "above", List.of(tp(x + c * 10, y + 17, z + s * 10, x, y, z)), 60, null);
            sink.add(p + "furrows", List.of(tp(x + c * 34, y + 9, z + s * 34, x + c * 18, y - 2, z + s * 18)), 60, null);
            sink.add(p + "furrows-above", List.of(tp(x + c * 21, y + 24, z + s * 21, x + c * 20, y - 2, z + s * 20)), 60, null);
            sink.add(p + "in", List.of(tp(x + c * 3, y + 1.7, z + s * 3, x - c * 7, y + 0.8, z - s * 7)), 60, null);
            if (n < 3) continue;
            double up = ClusterDragon.DROP * EndOverhaulConfig.wildDragonScale();
            sink.add(p + "home", List.of(YoungDragonTour.wildDragon(x + 0.5, y + up, z + 0.5, 1, "perch_idle", (float) Math.toDegrees(a) + 90), tp(x + c * 24 + s * 6, y + 6, z + s * 24 - c * 6, x, y + 3, z)), 100, null);
            sink.add(p + "home-side", List.of(tp(x - s * 22, y + 6, z + c * 22, x, y + 2, z)), 40, null);
            sink.add(p + "home-above", List.of(tp(x + c * 12, y + 22, z + s * 12, x, y, z)), 40, null);
        }
    }

    private static String tp(double x, double y, double z, double fx, double fy, double fz) {
        return END + "tp @s " + x + " " + (y - 1.62) + " " + z + " facing " + fx + " " + fy + " " + fz;
    }
}
