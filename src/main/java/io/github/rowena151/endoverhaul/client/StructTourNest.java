package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.dragon.DragonArena;
import io.github.rowena151.endoverhaul.dragon.EyrieRewards;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.worldgen.EyriePillars;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/**
 * Dev-only stops for the dragon's nest and its scattered pillars (round 3): from high above (the pillars' scatter),
 * wide from the side (the hill), into the hollow (the socket, the lip, the spurs, the scales), and up the breach.
 * Three Eyries so the variants show. Run with {@code scripts/tour.sh st-nest}.
 */
final class StructTourNest {
    private StructTourNest() {}

    private static final String END = "execute in minecraft:the_end run ";

    static void stops(MinecraftServer server, VisualPassTour.Sink sink) {
        ServerLevel end = server.getLevel(Level.END);
        ClusterLattice l = EndLattice.get(server);
        int e = l.settings().endScale();
        sink.add("st-nest-go", List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "time set noon", "weather clear",
                "effect give @s minecraft:night_vision infinite 0 true"), 40, () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = true));
        nest(sink, end, l.cluster(0, 0), e, "st-nest-a-");
        nest(sink, end, l.cluster(0, 1), e, "st-nest-b-");
        nest(sink, end, l.cluster(1, 0), e, "st-nest-c-");
    }

    private static void nest(VisualPassTour.Sink sink, ServerLevel end, Cluster c, int e, String p) {
        int[] perch = DragonArena.perch(c, e, EndOverhaulConfig.perchOffset());
        BlockPos floor = EyrieRewards.floor(end, perch[0], perch[1]);
        int x = perch[0], y = floor.getY(), z = perch[1];
        var ps = EyriePillars.of(end.getSeed(), c);
        double far = 40;
        for (var pl : ps) far = Math.max(far, Math.hypot(pl.dx(), pl.dz()));
        // From high above, south of the perch: the whole scatter of pillars round the nest.
        sink.add(p + "above", List.of(tp(x + 0.5, y + Math.min(far * 0.9, 70), z + far * 0.85, x, y, z - 10)), 360, null);
        sink.add(p + "wide", List.of(tp(x - 55.5, y + 24, z + 38.5, x, y, z)), 220, null);
        sink.add(p + "side", List.of(tp(x + 34.5, y + 6, z + 6.5, x, y + 2, z)), 140, null);
        sink.add(p + "hollow", List.of(tp(x + 7.5, y + 9, z + 7.5, x, y, z)), 120, null);
        // From over the breach, down into the hollow: the ribs round it and the hoard at its back.
        sink.add(p + "crown", List.of(tp(x + 0.5, y + 17, z - 15.5, x, y + 3, z + 3)), 120, null);
        sink.add(p + "breach", List.of(tp(x + 2.5, y + 2, z - 24.5, x, y + 4, z)), 120, null);
        sink.add(p + "socket", List.of(tp(x + 2.5, y + 4, z + 2.5, x, y + 1, z)), 80, null);
    }

    private static String tp(double x, double y, double z, double fx, double fy, double fz) {
        return END + "tp @s " + x + " " + y + " " + z + " facing " + fx + " " + fy + " " + fz;
    }
}
