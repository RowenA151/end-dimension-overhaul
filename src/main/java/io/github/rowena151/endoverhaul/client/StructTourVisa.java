package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.dragon.DragonArena;
import io.github.rowena151.endoverhaul.dragon.EyrieRewards;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/**
 * Dev-only stops for the Eyrie and dragon-domain silhouettes (weak spots 2026-12-18, "visa"): the nest mound, the
 * breath zone's scorched ground, the Spire's back and the storm's far wall, each from far, mid and close, from above
 * and at ground level. Run with {@code scripts/tour.sh visa} (or {@code visa-nest}, {@code visa-scorch},
 * {@code visa-spire}, {@code visa-storm} for one of them).
 */
final class StructTourVisa {
    private StructTourVisa() {}

    private static final String END = "execute in minecraft:the_end run ";

    static void stops(MinecraftServer server, String only, VisualPassTour.Sink sink) {
        ServerLevel end = server.getLevel(Level.END);
        ClusterLattice l = EndLattice.get(server);
        int e = l.settings().endScale();
        sink.add("visa-go", List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "time set noon", "weather clear",
                "effect give @s minecraft:night_vision infinite 0 true"), 40, () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = true));
        boolean all = only.equals("visa") || only.equals("visa-");
        if (all || only.startsWith("visa-nest")) {
            nest(sink, end, l.cluster(0, 0), e, "visa-nest-a-");
            nest(sink, end, l.cluster(1, 0), e, "visa-nest-c-");
        }
        if (all || only.startsWith("visa-scorch")) {
            scorch(sink, end, l.cluster(0, 0), e, "visa-scorch-a-");
            scorch(sink, end, l.cluster(1, 0), e, "visa-scorch-c-");
        }
        if (all || only.startsWith("visa-pad")) pad(sink, server, l.cluster(0, 0));
        if (all || only.startsWith("visa-spire")) spire(sink, server);
        if (all || only.startsWith("visa-storm")) storm(sink, l.cluster(0, 0), e);
    }

    private static void nest(VisualPassTour.Sink sink, ServerLevel end, Cluster c, int e, String p) {
        int[] perch = DragonArena.perch(c, e, EndOverhaulConfig.perchOffset());
        BlockPos floor = EyrieRewards.floor(end, perch[0], perch[1]);
        int x = perch[0], y = floor.getY(), z = perch[1];
        sink.add(p + "far-above", List.of(tp(x - 120.5, y + 60, z - 20.5, x, y, z)), 300, null);
        sink.add(p + "mid", List.of(tp(x - 55.5, y + 24, z + 38.5, x, y, z)), 200, null);
        sink.add(p + "close-above", List.of(tp(x + 9.5, y + 14, z + 9.5, x, y, z)), 100, null);
        sink.add(p + "ground-far", List.of(ground(x + 95, z + 30, 1.8, x, y + 4, z)), 200, null);
        sink.add(p + "ground-mid", List.of(ground(x + 40, z + 12, 1.8, x, y + 3, z)), 140, null);
        sink.add(p + "ground-close", List.of(ground(x - 20, z + 14, 1.8, x, y + 2, z)), 100, null);
        // Round it at eye height, mid distance (ticket "nest"): the outline must change with the bearing.
        for (int b = 0; b < 5; b++) {
            double t = b * Math.PI * 2 / 5 + 0.4;
            sink.add(p + "ring-" + b, List.of(ground(x + Math.cos(t) * 52, z + Math.sin(t) * 52, 1.8, x, y + 4, z)), 100, null);
        }
    }

    private static void scorch(VisualPassTour.Sink sink, ServerLevel end, Cluster c, int e, String p) {
        int[] perch = DragonArena.perch(c, e, EndOverhaulConfig.perchOffset());
        BlockPos floor = EyrieRewards.floor(end, perch[0], perch[1]);
        int x = perch[0], y = floor.getY(), z = perch[1];
        int r = EndOverhaulConfig.breathZoneAverageRadius();
        // Straight down from high over the perch (a little off, so the facing is defined): the burn's radial pattern.
        sink.add(p + "top", List.of(tp(x + 0.5, y + 95, z + 4.5, x, y, z)), 360, null);
        sink.add(p + "above", List.of(tp(x + 0.5, y + 80, z - 70.5, x, y, z + 10)), 260, null);
        sink.add(p + "mid", List.of(tp(x + r + 30.5, y + 30, z + 20.5, x, y, z)), 200, null);
        sink.add(p + "ground", List.of(ground(x + r * 0.6, z + r * 0.45, 1.8, x, y + 1, z)), 140, null);
        sink.add(p + "close", List.of(ground(x + r * 0.5, z - r * 0.3, 6, x + r * 0.5 - 14, y - 2, z - r * 0.3 + 4)), 100, null);
    }

    /**
     * The nest's hill built from the current code on a flat End Stone pad far out (no smoke world needed), seen as the
     * world shots see it: quick iteration on its silhouette and skin.
     */
    private static void pad(VisualPassTour.Sink sink, MinecraftServer server, Cluster c) {
        // Four nests with four keys (ticket "nest2"): the faces and ledges must read as rock from every bearing of each.
        int[] xs = {StructTourSpire.far() + 1400, StructTourSpire.far() + 1600, StructTourSpire.far() + 1800, StructTourSpire.far() + 2000};
        int y = 70, rise = EndOverhaulConfig.perchRise();
        // Run alone (visa-pad...) the visa-go stop is filtered out: set the same scene here.
        sink.add("visa-pad-go", List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "time set noon",
                "effect give @s minecraft:night_vision infinite 0 true"), 20, () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = true));
        sink.add("visa-pad-build", List.of(), 60, () -> {
            ServerLevel end = server.getLevel(Level.END);
            for (int k = 0; k < xs.length; k++) {
                int px = xs[k];
                for (int cx = (px - 72) >> 4; cx <= (px + 72) >> 4; cx++)
                    for (int cz = -72 >> 4; cz <= 72 >> 4; cz++) end.getChunk(cx, cz, net.minecraft.world.level.chunk.status.ChunkStatus.FULL, true);
                BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
                for (int x = -70; x <= 70; x++)
                    for (int z = -70; z <= 70; z++)
                        for (int dy = -12; dy <= 40; dy++) {
                            boolean pad = dy < 0 && Math.hypot(x, z) <= 66 + dy * 0.5;
                            end.setBlock(m.set(px + x, y + dy, z), pad ? net.minecraft.world.level.block.Blocks.END_STONE.defaultBlockState()
                                    : net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2 | 16);
                        }
                BlockPos origin = new BlockPos(px, y + rise - 1, 0);
                var piece = new io.github.rowena151.endoverhaul.structure.EyrieArenaPiece(origin, end.getSeed() + k * 7919L, c.cell(), rise);
                var bb = piece.getBoundingBox();
                for (int cx = bb.minX() >> 4; cx <= bb.maxX() >> 4; cx++)
                    for (int cz = bb.minZ() >> 4; cz <= bb.maxZ() >> 4; cz++) {
                        var cp = new net.minecraft.world.level.ChunkPos(cx, cz);
                        var box = new net.minecraft.world.level.levelgen.structure.BoundingBox(cp.getMinBlockX(), end.getMinBuildHeight(), cp.getMinBlockZ(),
                                cp.getMaxBlockX(), end.getMaxBuildHeight(), cp.getMaxBlockZ());
                        piece.postProcess(end, end.structureManager(), end.getChunkSource().getGenerator(), end.getRandom(), box, cp, origin);
                    }
            }
        });
        for (int k = 0; k < xs.length; k++) {
            int x = xs[k], gy = y + rise - 1;
            String p = "visa-pad-" + k + "-";
            sink.add(p + "far", List.of(tp(x - 95.5, y + 8, 40.5, x, gy, 0)), 240, null);
            sink.add(p + "far-high", List.of(tp(x + 80.5, y + 55, 70.5, x, y, 0)), 80, null);
            sink.add(p + "mid", List.of(tp(x + 42.5, y + 3, -20.5, x, gy, 0)), 60, null);
            sink.add(p + "mid-south", List.of(tp(x + 5.5, y + 6, 48.5, x, gy, 0)), 60, null);
            sink.add(p + "close-above", List.of(tp(x + 10.5, gy + 14, 10.5, x, gy - 4, 0)), 60, null);
            // The First's stair up the scree spur, from its foot and from above.
            sink.add(p + "stair", List.of(tp(x + 3.5, y + 2, -44.5, x, gy, -8)), 60, null);
            sink.add(p + "stair-above", List.of(tp(x + 9.5, gy + 12, -36.5, x, gy - 5, -16)), 60, null);
            // Walking round it at eye height (ticket "nest": its outline must change with the bearing, never a cone).
            for (int b = 0; b < 6; b++) {
                double t = b * Math.PI / 3 + 0.3;
                sink.add(p + "ring-" + b, List.of(tp(x + Math.cos(t) * 56 + 0.5, y + 1.6, Math.sin(t) * 56 + 0.5, x, y + rise * 0.55, 0)), 40, null);
            }
        }
    }

    /** The Spire's variants on bare pads (rebuilt from the current code each run), from behind. */
    private static void spire(VisualPassTour.Sink sink, MinecraftServer server) {
        int far = StructTourSpire.far() + 400;
        sink.add("visa-spire-build", List.of(), 40, () -> {
            for (int v = 0; v < io.github.rowena151.endoverhaul.structure.SpireBlueprint.VARIANTS; v++) StructTourSpire.build(server, far + v * 80, v);
        });
        for (int v = 0; v < io.github.rowena151.endoverhaul.structure.SpireBlueprint.VARIANTS; v++) {
            int x = far + v * 80;
            String p = "visa-spire-" + v + "-";
            StructTourSpire.shot(sink, server, p + "back-far", x, -14, 30, 75, 0, 22, 0, v == 0 ? 200 : 120);
            StructTourSpire.shot(sink, server, p + "back-mid", x, -8, 18, 34, 0, 18, 0, 80);
            StructTourSpire.shot(sink, server, p + "back-quarter", x, 26, 14, 26, 0, 16, 0, 80);
            StructTourSpire.shot(sink, server, p + "back-ground", x, 5, 1.6, 18, 0, 12, 0, 60);
            StructTourSpire.shot(sink, server, p + "back-close", x, -3, 6, 11, 0, 8, 2, 60);
            StructTourSpire.shot(sink, server, p + "back-upper", x, 4, 26, 18, 1, 24, 0, 60);
            StructTourSpire.shot(sink, server, p + "front", x, 9, 12, -34, 0, 20, 0, 60);
        }
    }

    /** The storm's far wall in a full Dragon Storm, from 600 to 1600 blocks outside the domain, high and low. */
    private static void storm(VisualPassTour.Sink sink, Cluster c, int e) {
        int sx = c.centerX() * e, sz = c.centerZ() * e, dr = c.domainRadius() * e;
        String w = "endoverhaul weather " + c.cell().i() + " " + c.cell().j() + " ";
        sink.add("visa-storm-start", List.of("endoverhaul domain set " + c.cell().i() + " " + c.cell().j() + " active", "effect clear @s", "time set 18000",
                w + "dragon_storm 900", tp(sx - dr - 600.5, 80, sz + 50.5, sx, 120, sz)), 200, null);
        for (int out : new int[] {600, 1000, 1600}) {
            sink.add("visa-storm-" + out + "-low", List.of(tp(sx - dr - out + 0.5, 70, sz + 50.5, sx, 140, sz)), 160, null);
            sink.add("visa-storm-" + out + "-high", List.of(tp(sx - dr - out + 0.5, 220, sz + 50.5, sx, 160, sz)), 120, null);
        }
        sink.add("visa-storm-edge", List.of(tp(sx - dr + 60.5, 90, sz - 60.5, sx, 160, sz)), 140, null);
        sink.add("visa-storm-clear", List.of(w + "clear 1", "time set 18000", "effect give @s minecraft:night_vision infinite 0 true"), 20, null);
    }

    private static String tp(double x, double y, double z, double fx, double fy, double fz) {
        return END + "tp @s " + x + " " + y + " " + z + " facing " + fx + " " + fy + " " + fz;
    }

    /** A camera {@code up} blocks over the ground at (x, z), facing (fx, fy, fz). */
    private static String ground(double x, double z, double up, double fx, double fy, double fz) {
        return "execute in minecraft:the_end positioned " + (Math.floor(x) + 0.5) + " 0 " + (Math.floor(z) + 0.5) + " positioned over motion_blocking run tp @s ~ ~"
                + up + " ~ facing " + fx + " " + fy + " " + fz;
    }
}
