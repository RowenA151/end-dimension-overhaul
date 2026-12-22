package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.chorus.ElderPith;
import io.github.rowena151.endoverhaul.chorus.GroveWither;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Dev-only stops at the generated Parasol grove round the Elder Pith nearest the first Eyrie: from above, from the
 * ground, the Elder, its top, and a crown withered beside living ones. Run with {@code scripts/tour.sh parasol}.
 */
final class ParasolTour {
    private ParasolTour() {}

    private static final String END = "execute in minecraft:the_end run ";

    private static String look(double x, double y, double z, double tx, double ty, double tz) {
        return END + "tp @s " + x + " " + y + " " + z + " facing " + tx + " " + ty + " " + tz;
    }

    static void stops(MinecraftServer server, VisualPassTour.Sink sink) {
        ServerLevel end = server.getLevel(Level.END);
        ClusterLattice l = EndLattice.get(server);
        Cluster c = l.cluster(0, 0);
        int e = l.settings().endScale(), cx = c.centerX() * e >> 4, cz = c.centerZ() * e >> 4;
        int[] s = null;
        int y = 0;
        search:
        for (int ring = 0; ring <= 96; ring++)
            for (int i = -ring; i <= ring; i++)
                for (int j = -ring; j <= ring; j++) {
                    if (Math.max(Math.abs(i), Math.abs(j)) != ring) continue;
                    int[] at = ElderPith.site(l, cx + i, cz + j);
                    if (at == null) continue;
                    y = end.getChunk(at[0] >> 4, at[1] >> 4).getHeight(Heightmap.Types.WORLD_SURFACE, at[0] & 15, at[1] & 15);
                    if (y < 60) continue;
                    s = at;
                    break search;
                }
        if (s == null) {
            EndOverhaul.LOGGER.info("TOUR parasol: no Elder Pith found");
            return;
        }
        int x = s[0], z = s[1], top = y, foot = top - 31;
        EndOverhaul.LOGGER.info("TOUR parasol: Elder Pith top at {} {} {}", x, top, z);
        sink.add("parasol-go", List.of("gamerule sendCommandFeedback false", "gamerule doMobSpawning false", "gamemode spectator @s", "time set 6000",
                look(x + 50, top + 14, z + 50, x, top - 14, z)), 300, () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = true));
        sink.add("parasol-above", List.of(look(x + 50, top + 14, z + 50, x, top - 14, z)), 120, null);
        sink.add("parasol-above-b", List.of(look(x - 48, top + 6, z + 40, x, top - 14, z)), 120, null);
        sink.add("parasol-elder", List.of(look(x + 30, top - 3, z + 34, x, top - 13, z)), 100, null);
        String ground = "execute in minecraft:the_end positioned ";
        int k = 0;
        for (int[] o : new int[][] {{-34, -30}, {-20, -22}, {-24, 6}, {-6, 24}})
            sink.add("parasol-eye-" + ++k, List.of(ground + (x + o[0]) + " 0 " + (z + o[1]) + " positioned over motion_blocking_no_leaves run tp @s ~ ~2 ~ facing " + x + " " + (foot + 14) + " " + z), 100, null);
        sink.add("parasol-top", List.of(look(x + 5, top + 6, z + 5, x, top, z)), 80, null);
        sink.add("parasol-wither", List.of(look(x + 30, top - 3, z + 34, x, top - 13, z)), 80,
                () -> server.execute(() -> {
                    for (BlockPos p : BlockPos.betweenClosed(x - 15, foot, z - 15, x + 15, top + 1, z + 15)) GroveWither.wither(end, p.immutable());
                }));
    }
}
