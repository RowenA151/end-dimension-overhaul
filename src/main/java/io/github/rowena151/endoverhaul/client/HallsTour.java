package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.dungeon.ArenaStyle;
import io.github.rowena151.endoverhaul.dungeon.TrialHalls;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.structure.TrialHallsPiece;
import io.github.rowena151.endoverhaul.worldgen.WildDungeonSites;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/**
 * The halls under the trial dungeons, room by room and without night vision: {@code scripts/tour.sh halls} for the nearest of
 * every look, {@code halls-chain_forge} for one look's, {@code halls-use} for only the work room, den and first chamber of each.
 */
final class HallsTour {
    private HallsTour() {}

    /** Most rooms of one dungeon looked at. */
    private static final int ROOMS = 13;
    private static List<TrialHallsPiece> halls = List.of();

    static void stops(MinecraftServer server, List<String> onlys, VisualPassTour.Sink sink) {
        ServerLevel end = server.getLevel(Level.END);
        ClusterLattice lat = EndLattice.get(server);
        sink.add("halls-go", List.of("tick unfreeze", "gamerule sendCommandFeedback false", "gamerule doMobSpawning false", "gamemode spectator @s", "effect clear @s"), 40,
                () -> Minecraft.getInstance().execute(() -> {
                    Minecraft.getInstance().options.hideGui = true;
                    Minecraft.getInstance().options.setCameraType(CameraType.FIRST_PERSON);
                }));
        // the halls behind a satellite's gate that hang over the void, from outside
        if (onlys.stream().anyMatch(o -> o.startsWith("halls-gate"))) {
            sink.add("halls-gate-find", List.of(), 200, () -> {
                halls = List.of();
                for (var s : lat.cluster(0, 0).satellites()) for (var x : io.github.rowena151.endoverhaul.rift.RiftExtraGates.plan(lat, s)) {
                    if (x.kind() != io.github.rowena151.endoverhaul.rift.RiftExtras.Kind.DUNGEON) continue;
                    var here = TrialHallsPiece.in(end, x.farX() >> 4, x.farZ() >> 4);
                    if (!here.isEmpty() && here.get(0).court().getY() - 1 == io.github.rowena151.endoverhaul.config.EndOverhaulConfig.riftExtraHangY()) halls = here;
                }
                if (!halls.isEmpty()) look(server, end, halls.get(0), 50, 14, 20, 0, -8, 30);
            });
            sink.add("halls-gate-under", List.of(), 100, () -> {
                if (!halls.isEmpty()) look(server, end, halls.get(0), -55, -28, 25, 0, -8, 30);
            });
            sink.add("halls-gate-court", List.of(), 100, () -> {
                if (!halls.isEmpty()) look(server, end, halls.get(0), 1.5, 6, -17, 0, 0, 3);
            });
        }
        for (ArenaStyle style : ArenaStyle.values()) {
            String n = (onlys.stream().anyMatch(o -> o.startsWith("halls-use")) ? "halls-use-" : "halls-") + style.name().toLowerCase(Locale.ROOT);
            if (onlys.stream().noneMatch(o -> o.startsWith(n) || n.startsWith(o))) continue;
            sink.add(n + "-find", List.of(), 160, () -> {
                halls = List.of();
                Cluster c0 = lat.cluster(0, 0);
                double e = lat.settings().endScale();
                for (var s : WildDungeonSites.near(lat, c0.centerX() * e, c0.centerZ() * e, 40_000)) {
                    if (s.style() != style || (halls = TrialHallsPiece.in(end, s.chunkX(), s.chunkZ())).isEmpty()) continue;
                    break;
                }
                EndOverhaul.LOGGER.info("TOUR {} {}", n, halls.stream().map(p -> p.chamber() == null ? p.kind().name() : p.chamber().name()).toList());
                if (!halls.isEmpty()) look(server, end, halls.get(0), 9, 9, -17, 0, 0, 0);
            });
            if (onlys.stream().anyMatch(o -> o.startsWith("halls-use"))) {
                // what it was made for and who lives there: its work room, its den and its first chamber
                for (String what : new String[] {"work", "den", "voice", "chamber"}) for (boolean far : new boolean[] {false, true})
                    sink.add("halls-use-" + style.name().toLowerCase(Locale.ROOT) + "-" + what + (far ? "2" : "1"), List.of(), 50, () -> {
                        for (TrialHallsPiece p : halls) if (what.equals(p.chamber() != null ? "chamber" : p.kind().name().toLowerCase(Locale.ROOT))) {
                            room(server, end, p, far);
                            return;
                        }
                    });
                // the tune played on its bars: two notes heard, all of them, the wall coming down, the store open
                if (style == ArenaStyle.CHIME_WARREN) for (int step = 0; step < 4; step++) {
                    int at = step;
                    sink.add("halls-use-chime_warren-tune" + step, List.of(), new int[] {16, 45, 32, 40}[step], () -> {
                        for (TrialHallsPiece p : halls) if (p.voice() != null && end.getBlockEntity(p.voice()) instanceof io.github.rowena151.endoverhaul.block.CrackedVaultBlockEntity v) {
                            if (at == 0) room(server, end, p, false);
                            if (v.tune() == null || at > 1) continue;
                            int[] notes = v.tune().notes();
                            var out = v.getBlockState().getValue(io.github.rowena151.endoverhaul.block.CrackedVaultBlock.FACING);
                            for (int i = at == 0 ? 0 : 2; i < (at == 0 ? 2 : notes.length); i++)
                                io.github.rowena151.endoverhaul.under.AmethystHush.ring(end, io.github.rowena151.endoverhaul.dungeon.WarrenTune.bar(p.voice(), out, notes[i]));
                        }
                    });
                }
                continue;
            }
            sink.add(n + "-court", List.of(), 60, () -> {
                if (!halls.isEmpty()) look(server, end, halls.get(0), 0.8, 2.6, -11.5, 0, 1, 3);
            });
            for (int i = 0; i < ROOMS; i++) {
                int k = i;
                sink.add(n + "-r" + (i < 10 ? "0" : "") + i, List.of(), 60, () -> {
                    if (k < halls.size()) room(server, end, halls.get(k), false);
                });
                sink.add(n + "-s" + (i < 10 ? "0" : "") + i, List.of(), 50, () -> {
                    if (k < halls.size()) room(server, end, halls.get(k), true);
                });
                // what is overhead, back toward the way in
                sink.add(n + "-u" + (i < 10 ? "0" : "") + i, List.of(), 40, () -> {
                    if (k < halls.size() && (halls.get(k).chamber() != null || halls.get(k).kind() == TrialHalls.Kind.WORK)) over(server, end, halls.get(k));
                });
            }
        }
    }

    /** From the way in, or ({@code far}) from a corner across it. */
    private static void room(MinecraftServer server, ServerLevel end, TrialHallsPiece p, boolean far) {
        TrialHalls.Chamber c = p.chamber();
        if (c != null) {
            if (far) look(server, end, p, c.half - 2.6, 5.4, c.len - 4.5, -3, TrialHalls.coreFloor(c) + 1, c.coreV() - 3);
            else look(server, end, p, 0.3, 2.9, 0.5, 0, TrialHalls.coreFloor(c) + 1.5, c.coreV());
            return;
        }
        TrialHalls.Kind k = p.kind();
        double down = k == TrialHalls.Kind.FLIGHT ? -9 : k == TrialHalls.Kind.STEPS ? -3 : 1.4;
        if (k == TrialHalls.Kind.WELL) look(server, end, p, far ? 2.6 : 1.5, far ? -10.6 : 5.5, far ? 0.6 : -2.5, far ? 1 : 0, far ? -13.5 : -3, far ? 6 : 4);
        else if (k == TrialHalls.Kind.VOICE) look(server, end, p, far ? 1.2 : -1.2, 2.8, far ? 0.6 : -7.6, far ? -0.4 : 0, far ? 1.4 : 3.3, far ? 4 : -1); // its bars and chimes from across the work room, and inside
        else if (far) look(server, end, p, k == TrialHalls.Kind.WORK ? 1.4 : k.half - 0.4, 2.6 + Math.min(0, down - 1.4) * 0.9, k.len - 1.2, 0, 2.5, 0);
        else look(server, end, p, 0.4, 2.7, k == TrialHalls.Kind.FLIGHT ? 0 : -0.6, 0, down, Math.min(k.len, 10));
    }

    /** From the far end of a room, up at its ceiling and the wall over its way in. */
    private static void over(MinecraftServer server, ServerLevel end, TrialHallsPiece p) {
        TrialHalls.Chamber c = p.chamber();
        look(server, end, p, 2.4, 1.4, c == null ? p.kind().len - 1.5 : c.coreV() - 3.5, -0.5, c == null ? 5 : c.high - 1, -1);
    }

    private static void look(MinecraftServer server, ServerLevel end, TrialHallsPiece p, double u, double y, double v, double fu, double fy, double fv) {
        double[] a = p.spot(u, y, v), b = p.spot(fu, fy, fv);
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) end.getChunk((BlockPos.containing(a[0], a[1], a[2]).getX() >> 4) + x, (BlockPos.containing(a[0], a[1], a[2]).getZ() >> 4) + z);
        double dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2];
        server.getPlayerList().getPlayers().get(0).teleportTo(end, a[0], a[1] - 1.62, a[2], (float) Math.toDegrees(Math.atan2(-dx, dz)), (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))));
    }
}
