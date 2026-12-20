package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.WellCauseways;
import io.github.rowena151.endoverhaul.worldgen.CausewayStones;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.status.ChunkStatus;

/**
 * Dev-only stops for the First's causeways (w6 A): one link from the standing well nearest the spawn Eyrie, seen from
 * elytra height behind its first well looking along the chain, from the side, and from straight above. Run with
 * {@code scripts/tour.sh causeway}.
 */
final class StructTourCauseway {
    private StructTourCauseway() {}

    private static volatile WellCauseways.Link found;

    static void stops(MinecraftServer server, VisualPassTour.Sink sink) {
        sink.add("causeway-go", List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "time set noon", "weather clear",
                "gamerule doDaylightCycle false", "effect give @s minecraft:night_vision infinite 0 true"), 20, () -> gui(false));
        // behind the first well, at elytra height, looking along the chain to the next
        sink.add("causeway-along", List.of(), 400, () -> look(server, -30, 26, 0, 0.45, 0));
        // from the chain's first quarter, low, looking on along it
        sink.add("causeway-low", List.of(), 200, () -> look(server, 0.25, 12, 14, 0.75, 0));
        // from one side of the link's middle, high and oblique
        sink.add("causeway-side", List.of(), 200, () -> look(server, 0.5, 60, 70, 0.5, 0));
        // straight down over the middle: the chain's shape
        sink.add("causeway-above", List.of(), 200, () -> look(server, 0.5, 95, 1, 0.5, 0));
        sink.add("causeway-done", List.of("effect clear @s"), 5, () -> gui(true));
    }

    /**
     * Puts the camera at {@code along} (a share of the link when within [0, 1], else blocks before its start), {@code up}
     * above the islet height and {@code side} blocks off the line, looking at share {@code at} of the link.
     */
    private static void look(MinecraftServer server, double along, double up, double side, double at, double atUp) {
        server.execute(() -> {
            ServerLevel end = server.getLevel(Level.END);
            if (end == null) return;
            WellCauseways.Link l = found != null ? found : (found = locate(server, end));
            if (l == null) return;
            double len = l.length(), ux = (l.bx() - l.ax()) / len, uz = (l.bz() - l.az()) / len;
            double t = along >= 0 && along <= 1 ? along * len : along;
            double x = l.ax() + ux * t - uz * side, z = l.az() + uz * t + ux * side;
            double tx = l.ax() + ux * at * len, tz = l.az() + uz * at * len;
            int y0 = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.wellIsletY();
            double y = y0 + up, ty = y0 + atUp;
            double lx = tx - x, ly = ty - y, lz = tz - z;
            float yaw = (float) (Math.toDegrees(Math.atan2(lz, lx)) - 90), pitch = (float) -Math.toDegrees(Math.atan2(ly, Math.sqrt(lx * lx + lz * lz)));
            server.getPlayerList().getPlayers().get(0).teleportTo(end, x, y, z, yaw, pitch);
        });
    }

    /** The standing well nearest the spawn Eyrie with a link of five stones or more; its longest such link, chunks along it generated. */
    private static WellCauseways.Link locate(MinecraftServer server, ServerLevel end) {
        ClusterLattice l = EndLattice.get(server);
        WellCauseways cw = CausewayStones.of(l);
        if (cw == null) return null;
        int e = l.settings().endScale();
        var spawn = l.cluster(0, 0);
        var sites = EndLattice.wells(end.getSeed());
        for (var s : sites.near(spawn.centerX() * e, spawn.centerZ() * e, 16000)) {
            if (!io.github.rowena151.endoverhaul.first.Wells.stands(end, s)) continue;
            WellCauseways.Link best = null;
            for (WellCauseways.Link k : cw.links(s.ri(), s.rj()))
                if (k.stones().length >= 5 && (best == null || k.length() > best.length())) best = k;
            if (best == null) continue;
            double len = best.length();
            for (double t = -48; t <= len + 16; t += 16)
                for (int sd = -48; sd <= 48; sd += 16) {
                    double ux = (best.bx() - best.ax()) / len, uz = (best.bz() - best.az()) / len;
                    int x = (int) (best.ax() + ux * t - uz * sd), z = (int) (best.az() + uz * t + ux * sd);
                    end.getChunk(x >> 4, z >> 4, ChunkStatus.FULL, true);
                }
            EndOverhaul.LOGGER.info("TOUR causeway: link {},{} -> {},{} ({} blocks, {} stones)", best.ax(), best.az(), best.bx(), best.bz(),
                    (int) len, best.stones().length);
            return best;
        }
        EndOverhaul.LOGGER.info("TOUR causeway: no link found");
        return null;
    }

    private static void gui(boolean shown) {
        Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = !shown);
    }
}
