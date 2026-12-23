package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.city.CityState;
import io.github.rowena151.endoverhaul.command.LocateUndercrofts;
import io.github.rowena151.endoverhaul.dungeon.TrialHalls;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.structure.CityUndercroft;
import io.github.rowena151.endoverhaul.structure.CityUndercroftPiece;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Tour stops for the small dungeons under End Cities, prefix {@code st-under}: of each city state the stair down and one of
 * every kind of room and chamber, in its own light.
 */
final class StructTourUndercroft {
    private StructTourUndercroft() {}

    private static final String END = "execute in minecraft:the_end run ";

    static void stops(MinecraftServer server, ClusterLattice l, Cluster spawn, VisualPassTour.Sink sink) {
        ServerLevel end = server.getLevel(Level.END);
        int e = l.settings().endScale();
        Cluster c = l.cluster(spawn.cell().i() + 1, spawn.cell().j() + 1);
        // round a domain's middle, then halfway to the next one, where the cities have decayed
        Cluster next = l.cluster(spawn.cell().i() + 2, spawn.cell().j() + 2);
        List<CityUndercroft> all = new ArrayList<>(server.submit(() -> LocateUndercrofts.near(end, new BlockPos(c.centerX() * e, 64, c.centerZ() * e), 40)).join());
        all.addAll(server.submit(() -> LocateUndercrofts.near(end, new BlockPos((c.centerX() + next.centerX()) / 2 * e, 64, (c.centerZ() + next.centerZ()) / 2 * e), 40)).join());
        sink.add("st-under-go", List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "time set noon", "effect clear @s"), 20, null);
        for (CityState state : CityState.values()) {
            List<CityUndercroft> here = all.stream().filter(x -> x.state() == state).toList();
            if (here.isEmpty()) continue;
            String name = "st-under-" + state.name().toLowerCase(Locale.ROOT);
            // one whole undercroft, room by room, then one of every kind of room it didn't have
            java.util.Set<String> seen = new java.util.HashSet<>();
            for (CityUndercroft u : here)
                for (CityUndercroftPiece room : u.rooms()) {
                    String kind = (room.chamber() == null ? room.kind().name() : room.chamber().name()).toLowerCase(Locale.ROOT);
                    if (!seen.add(kind)) continue;
                    EndOverhaul.LOGGER.info("TOUR {}-{}: {}", name, kind, room.doorway());
                    if (room.kind() == TrialHalls.Kind.STAIR) {
                        spot(sink, name + "-stair", room, 1.4, 2.8, -1.8, 0, -0.5, 1.5, 300);
                        spot(sink, name + "-foot", room, 0.9, -10.6, 4.6, -0.6, -9.5, 0, 60);
                        continue;
                    }
                    TrialHalls.Chamber ch = room.chamber();
                    if (ch == null) {
                        spot(sink, name + "-" + kind, room, 0.4, 2.7, -0.6, 0, 1.6, Math.min(room.kind().len, 10), 200);
                        spot(sink, name + "-" + kind + "-back", room, room.kind().half - 0.6, 2.8, room.kind().len - 1.2, -1, 1.5, 0, 50);
                        continue;
                    }
                    spot(sink, name + "-" + kind, room, 0.3, 3, 0.5, 0, TrialHalls.coreFloor(ch) + 1.5, ch.coreV(), 200);
                    spot(sink, name + "-" + kind + "-corner", room, ch.half - 1.4, 5.6, ch.len - 2.5, -3, TrialHalls.coreFloor(ch) - 0.5, ch.coreV() - 3, 60);
                    spot(sink, name + "-" + kind + "-side", room, -ch.half + 1.2, 2.7, 3.5, 4, TrialHalls.coreFloor(ch), ch.coreV() + 1, 60);
                    spot(sink, name + "-" + kind + "-low", room, ch.half - 4.3, 1.7 - ch.low, 9.5, 0, 0.5, ch.coreV() + 4, 60);
                    spot(sink, name + "-" + kind + "-vault", room, 1.6, 3, ch.vaultV() - 4.5, 0, 2, ch.vaultV(), 60);
                }
        }
    }

    private static void spot(VisualPassTour.Sink sink, String name, CityUndercroftPiece room, double u, double y, double v, double tu, double ty, double tv, int wait) {
        double[] a = room.spot(u, y, v), b = room.spot(tu, ty, tv);
        shot(sink, name, new Vec3(a[0], a[1], a[2]), new Vec3(b[0], b[1], b[2]), wait);
    }

    private static void shot(VisualPassTour.Sink sink, String name, Vec3 eye, Vec3 look, int wait) {
        List<String> go = new ArrayList<>();
        go.add(String.format(Locale.ROOT, "%stp @s %.2f %.2f %.2f facing %.2f %.2f %.2f", END, eye.x, eye.y - 1.62, eye.z, look.x, look.y, look.z));
        sink.add(name, go, wait, null);
    }
}
