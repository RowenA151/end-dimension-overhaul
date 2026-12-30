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
        // from beside the chain, level with it: the pylons in a row and the broken arches between
        sink.add("causeway-beside", List.of(), 200, () -> look(server, 0.1, 16, 30, 0.3, 4));
        // the road close by: over the stones the link's milestones stand on, then along the road of the first
        sink.add("causeway-milestone", List.of(), 200, () -> stone(server, 0, 16, 9));
        sink.add("causeway-road", List.of(), 140, () -> stone(server, 2, 13, 20));
        sink.add("causeway-done", List.of("effect clear @s"), 5, () -> gui(true));
    }

    /** The same looks at the stone road from the spawn cluster's nearest arrival room to its dungeon, and at its stop halfway. */
    static void roadStops(MinecraftServer server, VisualPassTour.Sink sink) {
        sink.add("stoneroad-go", List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "time set noon", "weather clear", "gamerule doDaylightCycle false"), 20, () -> {
            gui(false);
            server.execute(() -> {
                ClusterLattice l = EndLattice.get(server);
                var c = l.nearestCluster(0, 0);
                for (var r : CausewayStones.roads(l).of(c.cell().i(), c.cell().j())) if (found == null || java.util.Arrays.stream(r.stones()).anyMatch(s -> s.r() >= 14) && r.stones().length > found.stones().length) found = r;
                EndOverhaul.LOGGER.info("TOUR stone road from {} {} to {} {}", found.ax(), found.az(), found.bx(), found.bz());
            });
        });
        sink.add("stoneroad-start", List.of(), 400, () -> look(server, -14, 9, 6, 0.1, 0));
        sink.add("stoneroad-along", List.of(), 300, () -> look(server, 0.12, 14, 10, 0.4, 0));
        sink.add("stoneroad-above", List.of(), 300, () -> look(server, 0.25, 130, 1, 0.27, 0));
        sink.add("stoneroad-stop", List.of(), 300, () -> atStop(server, 13, 7));
        sink.add("stoneroad-stop-near", List.of(), 100, () -> atStop(server, 6, 3));
        sink.add("stoneroad-end", List.of(), 400, () -> look(server, 0.93, 16, 12, 1, 4));
        sink.add("stoneroad-done", List.of(), 5, () -> {
            found = null;
            gui(true);
        });
    }

    private static void atStop(MinecraftServer server, double back, double up) {
        server.execute(() -> {
            ServerLevel end = server.getLevel(Level.END);
            WellCauseways.Link l = found;
            if (end == null || l == null) return;
            var s = java.util.Arrays.stream(l.stones()).max(java.util.Comparator.comparingDouble(WellCauseways.Stone::r)).orElseThrow();
            int x = (int) Math.floor(s.x()), z = (int) Math.floor(s.z());
            for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) end.getChunk((x >> 4) + i, (z >> 4) + j);
            var p = end.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, new net.minecraft.core.BlockPos(x, 0, z));
            double len = l.length(), ux = (l.bx() - l.ax()) / len, uz = (l.bz() - l.az()) / len, cx = x - ux * back + uz * 2, cz = z - uz * back - ux * 2;
            float yaw = (float) (Math.toDegrees(Math.atan2(z - cz, x - cx)) - 90), pitch = (float) Math.toDegrees(Math.atan2(up - 2.5, back));
            server.getPlayerList().getPlayers().get(0).teleportTo(end, cx, p.getY() + up, cz, yaw, pitch);
        });
    }

    /** Puts the camera {@code back} blocks off and {@code up} over the {@code n}-th stone counted on from the first milestone, looking at it. */
    private static void stone(MinecraftServer server, int n, double back, double up) {
        server.execute(() -> {
            ServerLevel end = server.getLevel(Level.END);
            WellCauseways.Link l = found;
            if (end == null || l == null) return;
            List<WellCauseways.Stone> st = java.util.Arrays.stream(l.stones()).filter(s -> !s.pebble()).toList();
            // only the stones that stand and still carry paving: the first milestone from the start, then the n-th on
            List<net.minecraft.core.BlockPos> paved = new java.util.ArrayList<>();
            int first = 0, every = io.github.rowena151.endoverhaul.config.MarginConfig.causewayWaymarkEvery();
            for (int k = 0; k < st.size(); k++) {
                int x = (int) Math.floor(st.get(k).x()), z = (int) Math.floor(st.get(k).z());
                end.getChunk(x >> 4, z >> 4);
                var p = end.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, new net.minecraft.core.BlockPos(x, 0, z)).below();
                boolean brick = net.minecraft.core.BlockPos.betweenClosedStream(p.offset(-2, -1, -2), p.offset(2, 0, 2)).anyMatch(q -> end.getBlockState(q).is(net.minecraft.world.level.block.Blocks.END_STONE_BRICKS));
                if (!brick) continue;
                if (first == 0 && every > 0 && k % every == every - 1) first = paved.size();
                paved.add(p);
            }
            EndOverhaul.LOGGER.info("TOUR causeway: {} of {} stones paved, first milestone at {}", paved.size(), st.size(), first);
            if (paved.isEmpty()) return;
            var c = paved.get(Math.min(paved.size() - 1, first + n));
            float yaw = (float) (Math.toDegrees(Math.atan2(-back, -back)) - 90), pitch = (float) Math.toDegrees(Math.atan2(up, back * Math.sqrt(2)));
            server.getPlayerList().getPlayers().get(0).teleportTo(end, c.getX() + back, c.getY() + up, c.getZ() + back, yaw, pitch);
        });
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
        var sites = EndLattice.wells(end.getSeed());
        for (var s : sites.near(0, 0, 16000)) {
            if (!io.github.rowena151.endoverhaul.first.Wells.stands(end, s)) continue;
            WellCauseways.Link best = null;
            for (WellCauseways.Link k : cw.links(s.ri(), s.rj()))
                if (k.stones().length >= 8 && (best == null || k.length() > best.length())) best = k;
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
