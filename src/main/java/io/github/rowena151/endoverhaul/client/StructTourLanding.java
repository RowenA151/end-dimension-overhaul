package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.dragon.EyrieLayout;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.Satellite;
import io.github.rowena151.endoverhaul.rift.RiftLattice;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.status.ChunkStatus;

/**
 * Dev-only stops for the Eyrie landing (round 2, agent "eyrie2"): the ring of chained halves round the portal on Eyries
 * of clusters no smoke check touches (fresh chunks), one with a half due south between the portal and the Spire and
 * one with the most halves: wide, from the north, from the portal, at the Spire's front and from above. Run with
 * {@code scripts/tour.sh st-landing}; {@code ENDOVERHAUL_ST_FAR} (cells, default 4) moves the search out.
 */
final class StructTourLanding {
    private StructTourLanding() {}

    private static final String END = "execute in minecraft:the_end run ";

    static void stops(MinecraftServer server, VisualPassTour.Sink sink) {
        ServerLevel end = server.getLevel(Level.END);
        ClusterLattice l = EndLattice.get(server);
        int e = l.settings().endScale();
        int far = Integer.getInteger("endoverhaul.stFarCells", envInt("ENDOVERHAUL_ST_FAR_CELLS", 4));
        sink.add("st-landing-go", List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "time set noon", "weather clear",
                "effect give @s minecraft:night_vision infinite 0 true"), 40, () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = true));
        Cluster south = null, most = null;
        for (int r = far; r < far + 4 && (south == null || most == null); r++)
            for (int i = -r; i <= r; i++)
                for (int j = -r; j <= r; j++) {
                    if (Math.max(Math.abs(i), Math.abs(j)) != r) continue;
                    Cluster c = l.cluster(i, j);
                    boolean s = false;
                    for (Satellite sat : c.satellites()) {
                        int[] h = RiftLattice.eyrieHalf(c, sat, e);
                        int dx = h[0] - c.centerX() * e, dz = h[1] - c.centerZ() * e;
                        if (Math.abs(dx) <= 2 && dz > 0) s = true;
                    }
                    if (s && south == null) south = c;
                    else if (c != south && (most == null || c.satellites().size() > most.satellites().size())) most = c;
                }
        int n = 0;
        for (Cluster c : new Cluster[] {south, most}) {
            if (c == null) continue;
            n++;
            int ex = c.centerX() * e, ez = c.centerZ() * e;
            int[] sp = EyrieLayout.spire(ex, ez, EndOverhaulConfig.spireOffset());
            for (int cx = -2; cx <= 2; cx++)
                for (int cz = -2; cz <= 3; cz++) end.getChunk((ex >> 4) + cx, (ez >> 4) + cz, ChunkStatus.FULL, true);
            int y = ground(end, ex, ez, c, e);
            String p = "st-landing-" + n + "-";
            EndOverhaul.LOGGER.info("TOUR {}: Eyrie {} at {} {} floor {}, {} halves", p, c.cell(), ex, ez, y, c.satellites().size());
            sink.add(p + "wide", List.of(tp(ex - 24.5, y + 17, ez - 22.5, ex, y + 1, ez + 2)), n == 1 ? 260 : 200, null);
            sink.add(p + "north", List.of(tp(ex + 0.5, y + 5, ez - 21.5, ex, y + 5, ez + 12)), 100, null);
            sink.add(p + "from-portal", List.of(tp(ex + 0.5, y + 3.6, ez + 6.5, ex, y + 3, ez - 12)), 80, null);
            sink.add(p + "spire-front", List.of(tp(sp[0] + 9.5, y + 10, sp[1] - 34.5, sp[0], y + 14, sp[1])), 100, null);
            sink.add(p + "south-close", List.of(tp(ex + 9.5, y + 6, ez + 2.5, ex, y + 3, ez + 10)), 80, null);
            sink.add(p + "east", List.of(tp(ex + 24.5, y + 9, ez + 3.5, ex, y + 2, ez)), 80, null);
            int[] halves = new int[c.satellites().size() * 2];
            int i = 0;
            for (Satellite sat : c.satellites()) {
                int[] h = RiftLattice.eyrieHalf(c, sat, e);
                halves[i++] = h[0] - sp[0];
                halves[i++] = h[1] - sp[1];
            }
            var yard = io.github.rowena151.endoverhaul.structure.SpireStory.spot(halves);
            EndOverhaul.LOGGER.info("TOUR {}: Spire at {} {} yard {}", p, sp[0], sp[1], yard);
            if (yard != null) {
                double mx = sp[0] + yard.side() * (yard.near() + 2.5), mz = sp[1] + yard.north() + 3;
                sink.add(p + "yard", List.of(tp(mx + yard.side() * 7, y + 6, mz - 7, mx, y + 1, mz)), 80, null);
                sink.add(p + "yard-far", List.of(tp(mx + yard.side() * 9, y + 9, mz - 18, mx - yard.side() * 5, y + 3, mz)), 80, null);
            }
            sink.add(p + "top", List.of(tp(ex + 0.5, y + 34, ez + 0.5, ex + 0.5, y, ez + 0.6)), 80, null);
        }
    }

    /** The landing's floor: two below a half's gate (the shrine's floor), else the surface by the centre. */
    private static int ground(ServerLevel end, int ex, int ez, Cluster c, int e) {
        List<int[]> halves = new ArrayList<>();
        for (Satellite s : c.satellites()) halves.add(RiftLattice.eyrieHalf(c, s, e));
        for (int[] h : halves)
            for (int y = end.getMaxBuildHeight() - 1; y > end.getMinBuildHeight(); y--)
                if (end.getBlockState(new BlockPos(h[0], y + io.github.rowena151.endoverhaul.structure.EyrieShrine.GATE_DY, h[1])).is(io.github.rowena151.endoverhaul.registry.ModRift.RIFT_GATE.get())) return y;
        return io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, ex + 6, ez - 6);
    }

    private static String tp(double x, double y, double z, double fx, double fy, double fz) {
        return END + "tp @s " + x + " " + y + " " + z + " facing " + fx + " " + fy + " " + fz;
    }

    private static int envInt(String name, int fallback) {
        try {
            return Integer.parseInt(System.getenv().getOrDefault(name, String.valueOf(fallback)));
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }
}
