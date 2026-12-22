package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.gametest.InvertedShelfSmoke;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.patchbiome.PatchSearch;
import io.github.rowena151.endoverhaul.terrain.InvertedShelf;
import io.github.rowena151.endoverhaul.terrain.TallTerrain;
import io.github.rowena151.endoverhaul.worldgen.EndBiomes;
import io.github.rowena151.endoverhaul.worldgen.TallTerrainDensity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Dev-only stops for the Inverted Shelf (1.0.0): the nearest big island hanging its range, from its edge looking down,
 * from the side, from below and from a shelf; and, where a patch lies in a living main domain's outer ring, the same
 * views alive and then quiet (the domain abandoned). Run with {@code scripts/tour.sh inv}.
 */
final class InvertedShelfTour {
    private InvertedShelfTour() {}

    private static final String END = "execute in minecraft:the_end run ";

    static void stops(MinecraftServer server, VisualPassTour.Sink sink) {
        ServerLevel end = server.getLevel(Level.END);
        ClusterLattice l = EndLattice.get(server);
        int e = l.settings().endScale();
        var c0 = l.cluster(0, 0);
        sink.add("inv-go", List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "time set noon", "effect clear @s"), 40,
                () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = true));
        int[] quiet = InvertedShelfSmoke.spot(l);
        int[] alive = InvertedShelfSmoke.aliveSpot(l, 120000, 0.3);
        EndOverhaul.LOGGER.info("TOUR Inverted Shelf: hanging spot {}, alive spot {}", java.util.Arrays.toString(quiet), java.util.Arrays.toString(alive));
        if (quiet != null) {
            views(sink, end, l, quiet, "inv-far-");
            walk(sink, end, l, quiet);
        }
        if (alive != null) {
            var d = EndBiomes.domainNear(l, alive[0], alive[1]);
            views(sink, end, l, alive, "inv-alive-");
            sink.add("inv-quieting", List.of("endoverhaul domain set " + d.cell().i() + " " + d.cell().j() + " abandoned"), 60, null);
            views(sink, end, l, alive, "inv-quiet-");
            sink.add("inv-restore", List.of("endoverhaul domain set " + d.cell().i() + " " + d.cell().j() + " active"), 10, null);
        }
    }

    private static void views(VisualPassTour.Sink sink, ServerLevel end, ClusterLattice l, int[] at, String p) {
        int x = at[0], z = at[1];
        for (int i = -4; i <= 4; i++)
            for (int j = -4; j <= 4; j++) end.getChunk((x >> 4) + i, (z >> 4) + j, ChunkStatus.FULL, true);
        int top = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING, x, z);
        InvertedShelf.Column col = new InvertedShelf.Column();
        double f = TallTerrainDensity.hangingColumn(l, x, z, col);
        double vb = TallTerrain.vanillaBottom(f), bottom = col.any() ? col.bottom : vb - 20;
        // the island's rim along +x from the spot, and a shelf near the spot
        int rim = x;
        while (rim < x + 160 && io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING, rim, z) > end.getMinBuildHeight() + 2) rim++;
        int[] shelf = null;
        for (int dx = -20; dx <= 20 && shelf == null; dx++)
            for (int dz = -20; dz <= 20 && shelf == null; dz++) {
                TallTerrainDensity.hangingColumn(l, x + dx, z + dz, col);
                for (int s = 0; s < col.shelves; s++)
                    if (col.shelfTop[s] + 3 < col.bottom) {
                        shelf = new int[] {x + dx, (int) Math.floor(col.shelfTop[s]), z + dz};
                        break;
                    }
            }
        List<String> arrive = new ArrayList<>();
        arrive.add(END + "tp @s " + x + " " + (top + 40) + " " + z);
        sink.add(p + "arrive", arrive, 300, null);
        double mid = (vb + bottom) / 2;
        sink.add(p + "side", List.of(tp(x - 90.5, mid + 4, z + 30.5, x, mid, z)), 160, null);
        sink.add(p + "edge", List.of(tp(rim + 14.5, top + 3, z + 0.5, rim - 12, bottom, z)), 140, null);
        sink.add(p + "below", List.of(tp(x + 28.5, bottom - 22, z - 20.5, x, bottom + 10, z)), 140, null);
        sink.add(p + "low", List.of(tp(x - 60.5, bottom - 6, z - 40.5, x, vb - 6, z)), 140, null);
        if (shelf != null) {
            // standing on the ledge, looking out past the spire it juts from
            double dx = shelf[0] - x, dz = shelf[2] - z, len = Math.max(1, Math.hypot(dx, dz));
            double ox = shelf[0] + 0.5 + dx / len * 9, oz = shelf[2] + 0.5 + dz / len * 9;
            sink.add(p + "ledge", List.of(tp(ox - dz / len * 4, shelf[1] + 3.5, oz + dx / len * 4, shelf[0] - dx / len * 3, shelf[1] - 1, shelf[2] - dz / len * 3)), 120, null);
        }
    }

    private static volatile boolean watching;

    /** Logs where the player is and how it does while a walking stop runs (a real client's physics). */
    private static void watch() {
        if (watching) return;
        watching = true;
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.tick.PlayerTickEvent.Post e) -> {
            var p = e.getEntity();
            if (p.level().isClientSide || p.isSpectator() || p.tickCount % 10 != 0) return;
            EndOverhaul.LOGGER.info("TOUR walk: {} {} {} gravity {} health {} slow {} ground {}", String.format("%.1f", p.getX()), String.format("%.1f", p.getY()),
                    String.format("%.1f", p.getZ()), String.format("%.3f", p.getGravity()), p.getHealth(),
                    p.hasEffect(net.minecraft.world.effect.MobEffects.SLOW_FALLING), p.onGround());
        });
    }

    private static Runnable keys(boolean forward, boolean back, net.minecraft.client.CameraType view) {
        return () -> {
            watch();
            Minecraft.getInstance().execute(() -> {
                var o = Minecraft.getInstance().options;
                o.keyUp.setDown(forward);
                o.keyDown.setDown(back);
                o.setCameraType(view);
            });
        };
    }

    /** Played by a survival player: flipped under the island, then off its edge, left to bob there, and back in. */
    private static void walk(VisualPassTour.Sink sink, ServerLevel end, ClusterLattice l, int[] at) {
        var first = net.minecraft.client.CameraType.FIRST_PERSON;
        var third = net.minecraft.client.CameraType.THIRD_PERSON_BACK;
        InvertedShelf.Column col = new InvertedShelf.Column();
        // a plain bit of ceiling near the spot, and the edge past it along +x
        int x = at[0], z = at[1];
        for (int dx = 0; dx < 24; dx++) {
            TallTerrainDensity.hangingColumn(l, at[0] + dx, z, col);
            if (col.any() && col.shelves == 0 && col.bottom >= col.base - 1) {
                x = at[0] + dx;
                break;
            }
        }
        TallTerrainDensity.hangingColumn(l, x, z, col);
        double under = Math.floor(col.bottom) - 8;
        sink.add("inv-walk-arrive", List.of(END + "tp @s " + (x + 0.5) + " " + under + " " + (z + 0.5), "gamemode survival @s"), 60, keys(false, false, first));
        sink.add("inv-walk-ceiling", List.of(END + "execute as @s at @s run tp @s ~ ~ ~ -90 -5"), 60, keys(false, false, first));
        sink.add("inv-walk-third", List.of(), 40, keys(false, false, third));
        sink.add("inv-walk-on", List.of(), 40, keys(true, false, first));
        int rim = x;
        while (rim < x + 160 && io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING, rim, z) > end.getMinBuildHeight() + 2) rim++;
        int top = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING, rim - 4, z);
        sink.add("inv-rim-top", List.of("effect clear @s", END + "tp @s " + (rim - 3.5) + " " + (top + 1) + " " + (z + 0.5) + " -90 35"), 60, keys(false, false, first));
        sink.add("inv-rim-off", List.of(), 30, keys(true, false, first));
        sink.add("inv-rim-loop", List.of(), 200, keys(false, false, third));
        sink.add("inv-rim-in", List.of(), 80, keys(false, true, first));
        // a long drop into the field from high over the edge
        sink.add("inv-rim-drop", List.of("effect clear @s", END + "tp @s " + (rim + 4.5) + " " + (top + 60) + " " + (z + 0.5) + " 90 20"), 300, keys(false, false, first));
        sink.add("inv-rim-done", List.of("gamemode spectator @s"), 10, keys(false, false, first));
    }

    private static String tp(double x, double y, double z, double fx, double fy, double fz) {
        return END + "tp @s " + x + " " + y + " " + z + " facing " + fx + " " + fy + " " + fz;
    }
}
