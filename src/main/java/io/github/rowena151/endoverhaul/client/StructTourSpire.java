package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.structure.EyriePortal;
import io.github.rowena151.endoverhaul.structure.SpireBlueprint;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.status.ChunkStatus;

/**
 * Dev-only stops for the Round 3 Spire rework (agent "spire3"): every variant of the Eyrie Spire's blueprint built from
 * the current code on a bare End Stone pad far out in the End (so no chunk of an old tour world is reused), seen from
 * the same angles each time, inside and out. Run with {@code scripts/tour.sh st-spire} (TOUR_KEEP_WORLD=1 is fine:
 * the pads are rebuilt on every run). {@code ENDOVERHAUL_ST_FAR} moves them (default 24000 blocks out).
 */
final class StructTourSpire {
    private StructTourSpire() {}

    private static final int Y = 70, GAP = 80;

    static void stops(MinecraftServer server, VisualPassTour.Sink sink) {
        int far = far();
        sink.add("st-spire-go", List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "time set noon", "weather clear",
                "effect give @s minecraft:night_vision infinite 0 true"), 40, () -> {
                    for (int v = 0; v < SpireBlueprint.VARIANTS; v++) build(server, far + v * GAP, v);
                    Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = true);
                });
        for (int v = 0; v < SpireBlueprint.VARIANTS; v++) {
            int x = far + v * GAP;
            String p = "st-spire-" + v + "-";
            BlockPos vault = SpireBlueprint.VAULT;
            int ox = SpireBlueprint.OX;
            shot(sink, server, p + "wide", x, -42, 34, -38, 2, 20, 6, v == 0 ? 240 : 160);
            shot(sink, server, p + "front", x, 9, 12, -34, 0, 20, 0, 80);
            shot(sink, server, p + "west", x, -34, 18, 6, 0, 22, 2, 80);
            shot(sink, server, p + "east", x, 33, 14, -6, 0, 20, 0, 80);
            shot(sink, server, p + "back", x, -8, 22, 34, 0, 20, 0, 80);
            shot(sink, server, p + "base", x, 8, 4, -12, 0, 5, 0, 60);
            shot(sink, server, p + "yard", x, -1, 3, -17, -8, 0, -11, 60);
            shot(sink, server, p + "yard2", x, -11, 4, -6, -6, 0, -12, 60);
            shot(sink, server, p + "crown", x, 12, 40, -14, ox, 34, 0, 60);
            shot(sink, server, p + "in-lower", x, 0.5, 5.6, -2.2, 0, 5, 3, 50);
            shot(sink, server, p + "in-lower-back", x, 0.5, 6.6, 2.2, -1, 5, -3, 50);
            shot(sink, server, p + "in-mid", x, -1.5, 11.6, -1.5, 2, 12, 3, 50);
            shot(sink, server, p + "in-upper", x, ox + 0.5, 21.6, -1.6, ox, 22.5, 3, 50);
            shot(sink, server, p + "in-upper-up", x, ox - 0.5, 20.6, 0.6, ox + 1, 26, -1, 50);
            shot(sink, server, p + "pod", x, vault.getX() + 2.5, vault.getY() + 0.6, vault.getZ() - 1.5, vault.getX(), vault.getY(), vault.getZ(), 50);
            shot(sink, server, p + "pod-out", x, -30, 26, -10, vault.getX(), vault.getY() - 2, vault.getZ(), 60);
        }
    }

    static void shot(VisualPassTour.Sink sink, MinecraftServer server, String name, int x0, double ex, double ey, double ez, double tx, double ty,
            double tz, int wait) {
        sink.add(name, List.of(), wait, () -> {
            ServerLevel end = server.getLevel(Level.END);
            double x = x0 + ex + .5, y = Y + ey, z = ez + .5;
            double lx = x0 + tx + .5 - x, ly = Y + ty - y, lz = tz + .5 - z;
            float yaw = (float) (Math.toDegrees(Math.atan2(lz, lx)) - 90), pitch = (float) -Math.toDegrees(Math.atan2(ly, Math.sqrt(lx * lx + lz * lz)));
            server.getPlayerList().getPlayers().get(0).teleportTo(end, x, y, z, yaw, pitch);
        });
    }

    /** Clears the ground round (x0, Y, 0), lays an End Stone pad and builds variant v of the Spire and its portal on it. */
    static void build(MinecraftServer server, int x0, int v) {
        ServerLevel end = server.getLevel(Level.END);
        for (int cx = (x0 - 40) >> 4; cx <= (x0 + 40) >> 4; cx++)
            for (int cz = -40 >> 4; cz <= 40 >> 4; cz++) end.getChunk(cx, cz, ChunkStatus.FULL, true);
        BlockState air = Blocks.AIR.defaultBlockState(), stone = Blocks.END_STONE.defaultBlockState();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int x = -36; x <= 36; x++)
            for (int z = -36; z <= 36; z++)
                for (int y = -30; y <= 60; y++) {
                    double d = Math.hypot(x, z * .9);
                    boolean pad = y < 0 && d <= 30 - (-y) * 1.4;
                    m.set(x0 + x, Y + y, z);
                    end.setBlock(m, pad ? stone : air, 2 | 16);
                }
        Map<Long, BlockState> print = new java.util.HashMap<>(SpireBlueprint.get(EndOverhaulConfig.spireDebris(), v));
        print.putAll(io.github.rowena151.endoverhaul.structure.SpireStory.yard(v, io.github.rowena151.endoverhaul.structure.SpireStory.SPOTS.get(0)));
        for (Map.Entry<Long, BlockState> e : print.entrySet()) {
            m.set(x0 + BlockPos.getX(e.getKey()), Y + BlockPos.getY(e.getKey()), BlockPos.getZ(e.getKey()));
            end.setBlock(m, e.getValue(), 2 | 16);
        }
        EyriePortal.Setter set = (x, y, z, s) -> end.setBlock(new BlockPos(x0 + x, Y + y, z), s, 2 | 16);
        EyriePortal.build(set, SpireBlueprint.PORTAL_DX, 0, SpireBlueprint.PORTAL_DZ);
        EyriePortal.surround(set, SpireBlueprint.PORTAL_DX, 0, SpireBlueprint.PORTAL_DZ);
    }

    /** Where the pads go. */
    static int far() {
        try {
            String s = System.getenv("ENDOVERHAUL_ST_FAR");
            return s == null || s.isBlank() ? 24000 : Integer.parseInt(s.trim());
        } catch (NumberFormatException e) {
            return 24000;
        }
    }
}
