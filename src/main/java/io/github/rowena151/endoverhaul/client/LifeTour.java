package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.gametest.FenSmoke;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.Domain;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.worldgen.EndBiomes;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/**
 * Dev-only stops for life catch-up (Dec 21): an alive fen and an alive Grove pocket, the same views while their domain
 * dies (abandoned: its life gone at once) and the loaded land greys a patch at a time, then while it comes back. The
 * player hangs in the air in creative, with random ticks as fast as the pace, so blocks turning ahead of the front show. Paces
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
        EndOverhaul.LOGGER.info("TOUR life: fen focus {} in domain {}", java.util.Arrays.toString(at), d);
        sink.add("life-go", List.of("gamerule sendCommandFeedback false", "gamemode creative @s", "attribute @s minecraft:generic.gravity base set 0", "time set noon", "effect clear @s", "gamerule doMobSpawning false",
                "gamerule randomTickSpeed 30", "endoverhaul life pace 0.1"), 40, () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = true));
        views(sink, at, "life-1-alive-", 300);
        sink.add("life-2-slain", List.of("endoverhaul domain set " + d.cell().i() + " " + d.cell().j() + " abandoned"), 20, null);
        front(sink, at, "life-3-dying-");
        views(sink, at, "life-4-dead-", 1200);
        sink.add("life-5-return", List.of("endoverhaul domain set " + d.cell().i() + " " + d.cell().j() + " active"), 20, null);
        front(sink, at, "life-6-reviving-");
        views(sink, at, "life-7-revived-", 1500);
        sink.add("life-restore", List.of("endoverhaul life pace 1", "gamerule randomTickSpeed 3", "attribute @s minecraft:generic.gravity base set 0.08", "gamemode spectator @s"), 10, null);
    }

    /** The front crossing the fen: the same view from above every five seconds, then one from the ground. */
    private static void front(VisualPassTour.Sink sink, int[] at, String p) {
        int x = at[0], y = at[1], z = at[2];
        for (int i = 1; i <= 6; i++) sink.add(p + "front-" + i, List.of(tp(x - 24.5, y + 22, z - 24.5, x, y, z)), 100, null);
        sink.add(p + "fen-low", List.of(tp(x + 9.5, y + 4, z + 9.5, x - 4, y, z - 4)), 20, null);
    }

    /** Two views of the fen (from above, in the hollow), the first after {@code wait} ticks. Grove withering is covered by
     *  {@code LifeCatchupGameTests.aGroveWithersAndRecovers}; a Grove camera never framed one reliably. */
    private static void views(VisualPassTour.Sink sink, int[] at, String p, int wait) {
        int x = at[0], y = at[1], z = at[2];
        sink.add(p + "fen-above", List.of(tp(x - 24.5, y + 22, z - 24.5, x, y, z)), wait, null);
        sink.add(p + "fen-low", List.of(tp(x + 9.5, y + 4, z + 9.5, x - 4, y, z - 4)), 40, null);
    }

    private static String tp(double x, double y, double z, double fx, double fy, double fz) {
        return END + "tp @s " + x + " " + y + " " + z + " facing " + fx + " " + fy + " " + fz;
    }
}
