package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.structure.FirstVillagePiece;
import io.github.rowena151.endoverhaul.structure.LatticeGatePiece;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.StructurePiece;

/**
 * Dev-only stops for the structure pass, round 2 (agent "gate2"): Lattice Gate henges and small First villages built
 * from their pieces on decks high over the Overworld (each piece built whole with the code under test), seen from the
 * avenue, the side, above and inside. Run with {@code scripts/tour.sh st-g2} (or {@code st-g2-henge}, {@code st-g2-village}).
 * The decks move with {@code ENDOVERHAUL_ST_FAR} (default 20000 blocks out), so a kept world still builds fresh.
 */
final class StructTourGate2 {
    @FunctionalInterface
    interface Sink {
        void add(String name, List<String> commands, int waitTicks, Runnable action);
    }

    private StructTourGate2() {}

    static void stops(MinecraftServer server, String only, Sink sink) {
        int far = envInt("ENDOVERHAUL_ST_FAR", 20000);
        sink.add(only + "-setup", List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "time set noon", "weather clear",
                "gamerule doDaylightCycle false", "effect give @s minecraft:night_vision infinite 0 true"), 20, () -> gui(false));
        if (only.startsWith("st-g2-henge") || only.equals("st-g2")) henges(server, far, sink);
        if (only.startsWith("st-g2-village") || only.equals("st-g2")) villages(server, far, sink);
    }

    // ---- henges ----

    /** Henge gates in a row: three alone (spans x, spans z, x again), two with the village half-ring rule. */
    private static void henges(MinecraftServer server, int far, Sink sink) {
        int bx = far, by = 240, bz = far;
        boolean[][] kinds = {{true, false}, {false, false}, {true, false}, {true, true}, {false, true}};
        BlockPos[] portals = new BlockPos[kinds.length];
        for (int i = 0; i < kinds.length; i++) portals[i] = new BlockPos(bx + i * 60, by, bz);
        sink.add("st-g2-henge-build", List.of(), 80, () -> {
            ServerLevel ow = server.overworld();
            long seed = 1;
            for (int i = 0; i < kinds.length; i++) {
                LatticeGatePiece piece = null;
                for (int found = 0; found <= i; seed++) {
                    LatticeGatePiece cand = new LatticeGatePiece(portals[i], seed, kinds[i][0], kinds[i][1]);
                    if (cand.form() == 1 && found++ == i) piece = cand;
                }
                build(ow, piece);
            }
        });
        for (int i = 0; i < kinds.length; i++) {
            BlockPos o = portals[i];
            boolean sx = kinds[i][0];
            // The gate's frame: a along the plane (1 is the portal's middle), c across it.
            String n = "st-g2-henge-" + i;
            sink.add(n + "-avenue", List.of(), 140, () -> look(server, o, sx, 1, 4.5, 16, 1, 1.5, 0));
            sink.add(n + "-oblique", List.of(), 30, () -> look(server, o, sx, -12, 7, 13, 0, 1, 0));
            sink.add(n + "-back", List.of(), 30, () -> look(server, o, sx, -14, 5, -6, 0, 1.5, 0));
            sink.add(n + "-top", List.of(), 30, () -> look(server, o, sx, 1.5, 26, 4, 1, 0, 0));
            sink.add(n + "-in", List.of(), 30, () -> look(server, o, sx, 5, 1.7, -4.5, -5, 2.5, 2));
        }
    }

    // ---- villages ----

    private static final int N = FirstVillagePiece.NO_SITE;

    /** Small villages on an end stone deck: one site (east), one site and a camp, two sites, and all four for comparison. */
    private static void villages(MinecraftServer server, int far, Sink sink) {
        int bx = far, by = 232, bz = far + 400;
        int[][][] kinds = {
                {{1, N, N, N}, {N, N, N, N}, {N, N, 1, N}},
                {{N, 1, N, N}, {N, N, 1, N}, {N, N, N, 1}},
                {{1, N, N, 1}, {N, 1, N, N}, {N, 1, 1, N}},
                {{1, 1, 1, 1}, {1, 1, 1, 1}, {N, N, N, N}},
                {{1, 1, 1, 1}, {1, 1, 1, 1}, {N, N, N, N}},
                {{1, 1, 1, 1}, {1, 1, 1, 1}, {N, N, N, N}},
        };
        BlockPos[] wells = new BlockPos[kinds.length];
        for (int i = 0; i < kinds.length; i++) wells[i] = new BlockPos(bx + i * 50, by, bz);
        sink.add("st-g2-village-build", List.of(), 100, () -> {
            ServerLevel ow = server.overworld();
            for (int i = 0; i < kinds.length; i++) {
                BlockPos w = wells[i];
                for (BlockPos q : BlockPos.betweenClosed(w.getX() - 22, by - 3, w.getZ() - 22, w.getX() + 22, by + 16, w.getZ() + 22)) {
                    double d = Math.hypot(q.getX() - w.getX(), q.getZ() - w.getZ());
                    ow.setBlock(q, q.getY() <= by && d <= 21 ? Blocks.END_STONE.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
                }
                build(ow, new FirstVillagePiece(w, 7 + i, kinds[i][0], 0, kinds[i][1], kinds[i][2], new int[] {1, 1, 1, 1, 1, 1, 1, 1}));
            }
        });
        for (int i = 0; i < kinds.length; i++) {
            BlockPos w = wells[i];
            String n = "st-g2-village-" + i;
            sink.add(n + "-wide", List.of(), 140, () -> lookXZ(server, w, 24, 16, 20, 0, 0, 0));
            sink.add(n + "-wide2", List.of(), 30, () -> lookXZ(server, w, -22, 14, -18, 0, 0, 0));
            sink.add(n + "-top", List.of(), 30, () -> lookXZ(server, w, 0.5, 38, 6, 0, 0, 0));
            sink.add(n + "-court", List.of(), 30, () -> lookXZ(server, w, -5, 3.5, 5, 6, 2, 0));
            for (int k = 0; k < 4; k++) {
                int[] o = {1, 0, -1, 0}, q = {0, 1, 0, -1};
                int ox = o[k], oz = q[k];
                // From the court, a little off the path, at each side's front.
                sink.add(n + "-front" + k, List.of(), 30, () -> lookXZ(server, w, ox * 3 - oz * 3, 4.5, oz * 3 + ox * 3, ox * 12, 4, oz * 12));
            }
        }
    }

    // ---- helpers ----

    private static void build(ServerLevel level, StructurePiece piece) {
        if (piece == null) return;
        var box = piece.getBoundingBox();
        for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++)
            for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++) level.getChunk(cx, cz);
        piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), level.getRandom(), box,
                new ChunkPos(box.getCenter()), box.getCenter());
    }

    /** Stand in the gate's frame at (a, y, c) from the portal, looking at (ta, ty, tc). */
    private static void look(MinecraftServer server, BlockPos portal, boolean spansX, double a, double y, double c, double ta, double ty, double tc) {
        double[] e = spansX ? new double[] {a - 0.5, c} : new double[] {c, a - 0.5}, t = spansX ? new double[] {ta - 0.5, tc} : new double[] {tc, ta - 0.5};
        lookXZ(server, portal, e[0], y, e[1], t[0], ty, t[1]);
    }

    private static void lookXZ(MinecraftServer server, BlockPos o, double ex, double ey, double ez, double tx, double ty, double tz) {
        ServerLevel ow = server.overworld();
        double x = o.getX() + 0.5 + ex, y = o.getY() + ey, z = o.getZ() + 0.5 + ez;
        double lx = o.getX() + 0.5 + tx - x, ly = o.getY() + ty - y, lz = o.getZ() + 0.5 + tz - z;
        float yaw = (float) (Math.toDegrees(Math.atan2(lz, lx)) - 90), pitch = (float) -Math.toDegrees(Math.atan2(ly, Math.sqrt(lx * lx + lz * lz)));
        server.getPlayerList().getPlayers().get(0).teleportTo(ow, x, y, z, yaw, pitch);
    }

    private static void gui(boolean shown) {
        Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = !shown);
    }

    private static int envInt(String name, int def) {
        try {
            String v = System.getenv(name);
            return v == null || v.isBlank() ? def : Integer.parseInt(v.trim());
        } catch (NumberFormatException e) {
            return def;
        }
    }
}
