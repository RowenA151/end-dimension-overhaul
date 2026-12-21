package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.dragon.DragonArena;
import io.github.rowena151.endoverhaul.dragon.EyrieLayout;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModLift;
import io.github.rowena151.endoverhaul.structure.SpireBlueprint;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Dev-only stops for the Eyrie structures (Spire, nest and arena, landing and portal): wide context, front, sides, back
 * and interiors, on two Eyries so the variants show. Run with {@code scripts/tour.sh st-eyrie}.
 */
final class StructTourEyrie {
    private StructTourEyrie() {}

    private static final String END = "execute in minecraft:the_end run ";

    static void stops(MinecraftServer server, VisualPassTour.Sink sink) {
        ServerLevel end = server.getLevel(Level.END);
        ClusterLattice l = EndLattice.get(server);
        int e = l.settings().endScale();
        sink.add("st-eyrie-go", List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "time set noon", "weather clear",
                "effect give @s minecraft:night_vision infinite 0 true"), 40, () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = true));
        eyrie(sink, end, l.cluster(0, 0), e, "st-eyrie-a-");
        eyrie(sink, end, l.cluster(0, 1), e, "st-eyrie-b-");
    }

    private static void eyrie(VisualPassTour.Sink sink, ServerLevel end, Cluster c, int e, String p) {
        int ex = c.centerX() * e, ez = c.centerZ() * e;
        int[] sp = EyrieLayout.spire(ex, ez, EndOverhaulConfig.spireOffset());
        int sx = sp[0], sz = sp[1];
        int sy = spireY(end, sx, sz);
        int[] perch = DragonArena.perch(c, e, EndOverhaulConfig.perchOffset());
        end.getChunk(perch[0] >> 4, perch[1] >> 4, ChunkStatus.FULL, true);
        int py = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING, perch[0], perch[1]) - 4;
        // Wide context: the Spire, the nest and its pillars from the south-west, high.
        sink.add(p + "wide", List.of(tp(sx - 60.5, sy + 45, sz - 40.5, sx + 4, sy + 10, sz + 20)), 320, null);
        // The Spire.
        sink.add(p + "spire-front", List.of(tp(sx + 9.5, sy + 10, sz - 34.5, sx, sy + 20, sz)), 200, null);
        sink.add(p + "spire-west", List.of(tp(sx - 32.5, sy + 16, sz + 4.5, sx, sy + 20, sz)), 120, null);
        sink.add(p + "spire-east", List.of(tp(sx + 32.5, sy + 12, sz - 6.5, sx, sy + 20, sz)), 120, null);
        sink.add(p + "spire-back", List.of(tp(sx - 6.5, sy + 22, sz + 34.5, sx, sy + 18, sz)), 120, null);
        sink.add(p + "spire-close", List.of(tp(sx + 6.5, sy + 5, sz - 6.5, sx, sy + 8, sz)), 100, null);
        sink.add(p + "spire-in-lower", List.of(tp(sx + 0.5, sy + 5.6, sz - 2.5, sx, sy + 5, sz + 3)), 80, null);
        sink.add(p + "spire-in-mid", List.of(tp(sx + 0.5, sy + 11.6, sz - 2.5, sx, sy + 11, sz + 3)), 80, null);
        sink.add(p + "spire-in-upper", List.of(tp(sx + 1.5, sy + SpireBlueprint.U0 + 1.6, sz - 1.5, sx + 1, sy + SpireBlueprint.U0 + 1, sz + 3)), 80, null);
        BlockPos v = SpireBlueprint.VAULT;
        sink.add(p + "spire-pod", List.of(tp(sx + v.getX() + 2.5, sy + v.getY() + 0.6, sz + v.getZ() - 1.5, sx + v.getX(), sy + v.getY(), sz + v.getZ())), 80, null);
        sink.add(p + "spire-pod-out", List.of(tp(sx - 26.5, sy + 26, sz - 8.5, sx + v.getX(), sy + v.getY() - 2, sz + v.getZ())), 100, null);
        // The landing: the ring of chained halves round the Eyrie centre, and the portal in the forecourt.
        sink.add(p + "landing", List.of(tp(ex - 16.5, sy + 14, ez - 16.5, ex, sy, ez)), 140, null);
        sink.add(p + "portal", List.of(tp(ex + 6.5, sy + 4, ez - 9.5, ex, sy + 1, ez + 2)), 100, null);
        // The arena: the perch, its hill and stair, the pillars.
        sink.add(p + "arena", List.of(tp(perch[0] - 52.5, py + 26, perch[1] - 30.5, perch[0], py, perch[1])), 260, null);
        sink.add(p + "arena-perch", List.of(tp(perch[0] - 12.5, py + 6, perch[1] - 16.5, perch[0], py, perch[1])), 120, null);
        sink.add(p + "arena-stair", List.of(tp(perch[0] + 8.5, py - 4, perch[1] - 32.5, perch[0], py - 6, perch[1] - 10)), 120, null);
        sink.add(p + "arena-from-perch", List.of(tp(perch[0] + 0.5, py + 8, perch[1] + 0.5, perch[0] + 30, py + 10, perch[1] + 25)), 140, null);
        sink.add(p + "arena-back", List.of(tp(perch[0] + 40.5, py + 16, perch[1] + 40.5, perch[0], py, perch[1])), 160, null);
    }

    /** The Spire's ground level: the upper lift pad (the first down its column), less its height in the blueprint. */
    private static int spireY(ServerLevel end, int sx, int sz) {
        BlockPos pad = SpireBlueprint.UPPER_PAD;
        int x = sx + pad.getX(), z = sz + pad.getZ();
        end.getChunk(x >> 4, z >> 4, ChunkStatus.FULL, true);
        for (int y = end.getMaxBuildHeight() - 1; y > end.getMinBuildHeight(); y--)
            if (end.getBlockState(new BlockPos(x, y, z)).is(ModLift.LIFT_PAD.get())) return y - pad.getY();
        return io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING, sx, sz - 11);
    }

    private static String tp(double x, double y, double z, double fx, double fy, double fz) {
        return END + "tp @s " + x + " " + y + " " + z + " facing " + fx + " " + fy + " " + fz;
    }
}
