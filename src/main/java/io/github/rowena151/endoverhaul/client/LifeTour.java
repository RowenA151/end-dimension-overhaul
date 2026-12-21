package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.gametest.FenSmoke;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.Domain;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.worldgen.EndBiomes;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.status.ChunkStatus;

/**
 * Dev-only stops for life catch-up (Dec 21): an alive fen and an alive Grove pocket, the same views while their domain
 * dies (abandoned: its life gone at once) and the loaded land greys a patch at a time, then while it comes back. The
 * player stays a spectator the whole time (no random ticks run near a spectator: only catch-up changes the land). Paces
 * are sped up tenfold with {@code /endoverhaul life pace 0.1}. Run with {@code scripts/tour.sh life}.
 */
final class LifeTour {
    private LifeTour() {}

    private static final String END = "execute in minecraft:the_end run ";

    static void stops(MinecraftServer server, VisualPassTour.Sink sink) {
        ServerLevel end = server.getLevel(Level.END);
        ClusterLattice l = EndLattice.get(server);
        int[] fen = FenSmoke.spot(l, 80000, true);
        EndOverhaul.LOGGER.info("TOUR life: alive fen {}", java.util.Arrays.toString(fen));
        if (fen == null) return;
        Domain d = EndBiomes.domainNear(l, fen[0], fen[1]);
        int[] at = FenTour.focus(end, fen);
        int[] grove = grove(end, l, d);
        EndOverhaul.LOGGER.info("TOUR life: fen focus {}, grove {} in domain {}", java.util.Arrays.toString(at), java.util.Arrays.toString(grove), d);
        sink.add("life-go", List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "time set noon", "effect clear @s", "gamerule doMobSpawning false",
                "gamerule randomTickSpeed 0", "endoverhaul life pace 0.1"), 40, () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = true));
        views(sink, at, grove, "life-1-alive-", 300);
        sink.add("life-2-slain", List.of("endoverhaul domain set " + d.cell().i() + " " + d.cell().j() + " abandoned"), 20, null);
        views(sink, at, grove, "life-3-dying-", 240);
        views(sink, at, grove, "life-4-dead-", 1200);
        sink.add("life-5-return", List.of("endoverhaul domain set " + d.cell().i() + " " + d.cell().j() + " active"), 20, null);
        views(sink, at, grove, "life-6-reviving-", 300);
        views(sink, at, grove, "life-7-revived-", 1500);
        sink.add("life-restore", List.of("endoverhaul life pace 1", "gamerule randomTickSpeed 3"), 10, null);
    }

    /** Two views of the fen (from above, in the hollow) and one of the Grove pocket, the first after {@code wait} ticks. */
    private static void views(VisualPassTour.Sink sink, int[] at, int[] grove, String p, int wait) {
        int x = at[0], y = at[1], z = at[2];
        sink.add(p + "fen-above", List.of(tp(x - 24.5, y + 22, z - 24.5, x, y, z)), wait, null);
        sink.add(p + "fen-low", List.of(tp(x + 9.5, y + 4, z + 9.5, x - 4, y, z - 4)), 40, null);
        if (grove != null) sink.add(p + "grove", List.of(tp(grove[0] - 18.5, grove[1] + 16, grove[2] - 18.5, grove[0], grove[1] + 4, grove[2])), 60, null);
    }

    /** A Grove pocket spot in the domain, on land, near its Eyrie's clearing: x, top y, z; or null. */
    private static int[] grove(ServerLevel end, ClusterLattice l, Domain d) {
        int e = l.settings().endScale();
        double cx = d.centerX() * e, cz = d.centerZ() * e;
        for (int r = 160; r <= d.radius() * e * 0.6; r += 48) {
            int n = Math.max(8, (int) (2 * Math.PI * r / 48));
            for (int k = 0; k < n; k++) {
                double a = k * 2 * Math.PI / n;
                int x = (int) Math.round(cx + Math.cos(a) * r), z = (int) Math.round(cz + Math.sin(a) * r);
                if (EndBiomes.zone(l, x, z) != EndZones.Zone.GROVE) continue;
                end.getChunk(x >> 4, z >> 4, ChunkStatus.FULL, true);
                int top = FenTour.topAt(end, x, z);
                if (top > 30) return new int[] {x, top, z};
            }
        }
        return null;
    }

    private static String tp(double x, double y, double z, double fx, double fy, double fz) {
        return END + "tp @s " + x + " " + y + " " + z + " facing " + fx + " " + fy + " " + fz;
    }
}
