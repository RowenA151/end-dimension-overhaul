package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.config.CrystalTowerConfig;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.dragon.CrystalTowers;
import io.github.rowena151.endoverhaul.dragon.DragonArena;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.worldgen.EyriePillars;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Dev-only stops round the spawn Eyrie's crystal towers, one of each kind: the whole tower by night and by day, its
 * climb from the ground, and its top. Run with {@code scripts/tour.sh ctower}.
 */
final class TowerTour {
    private TowerTour() {}

    static void stops(MinecraftServer server, VisualPassTour.Sink sink) {
        ServerLevel end = server.getLevel(Level.END);
        ClusterLattice l = EndLattice.get(server);
        Cluster c = l.cluster(0, 0);
        int[] perch = DragonArena.perch(c, l.settings().endScale(), EndOverhaulConfig.perchOffset());
        List<DragonArena.Pillar> pillars = EyriePillars.of(end.getSeed(), c);
        List<CrystalTowers.Kind> kinds = CrystalTowers.kinds(end.getSeed(), c.cell().key(), pillars.stream().mapToInt(DragonArena.Pillar::height).toArray(),
                CrystalTowerConfig.keystones(), CrystalTowerConfig.ruinedShare());
        sink.add("ctower-go", List.of("gamerule sendCommandFeedback false", "gamerule doDaylightCycle false", "gamemode spectator @s", "effect clear @s",
                "time set midnight"), 40, () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = true));
        EnumSet<CrystalTowers.Kind> seen = EnumSet.noneOf(CrystalTowers.Kind.class);
        for (int i = 0; i < pillars.size(); i++) {
            DragonArena.Pillar p = pillars.get(i);
            int x = perch[0] + p.dx(), z = perch[1] + p.dz();
            int top = end.getChunk(x >> 4, z >> 4).getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
            while (top > end.getMinBuildHeight() && !end.getBlockState(new BlockPos(x, top, z)).is(Blocks.BEDROCK)) top--;
            if (top <= end.getMinBuildHeight() || !seen.add(kinds.get(i))) continue;
            int[] f = CrystalTowers.faceTowardPerch(p.dx(), p.dz());
            int sx = -f[1], sz = f[0], r = p.radius();
            int gx = x + f[0] * (r + 5) + sx * 3, gz = z + f[1] * (r + 5) + sz * 3;
            int ground = end.getChunk(gx >> 4, gz >> 4).getHeight(Heightmap.Types.WORLD_SURFACE, gx & 15, gz & 15) + 1;
            String n = "ctower-" + kinds.get(i).name().toLowerCase(Locale.ROOT).replace('_', '-');
            int mid = (ground + top) / 2, out = Math.max(22, (top - ground) * 9 / 10);
            String whole = tp(x + f[0] * out + sx * out * 0.45, mid + 6, z + f[1] * out + sz * out * 0.45, x + 0.5, mid, z + 0.5);
            sink.add(n + "-night", List.of("time set midnight", whole), 260, null);
            sink.add(n + "-day", List.of("time set noon", whole), 60, null);
            sink.add(n + "-climb", List.of(tp(gx + 0.5, ground + 1.62, gz + 0.5, x + f[0] * r + 0.5, ground + 7, z + f[1] * r + 0.5)), 80, null);
            sink.add(n + "-top", List.of("time set midnight", tp(x + f[0] * (r + 8) + sx * 5, top + 5, z + f[1] * (r + 8) + sz * 5, x + 0.5, top - 0.5, z + 0.5)), 80, null);
        }
        sink.add("ctower-far", List.of(tp(perch[0] - 110.5, 120, perch[1] - 60.5, perch[0], 95, perch[1])), 300, null);
        sink.add("ctower-done", List.of("time set noon", "gamerule doDaylightCycle true"), 10, null);
    }

    private static String tp(double x, double y, double z, double fx, double fy, double fz) {
        return "execute in minecraft:the_end run tp @s " + x + " " + y + " " + z + " facing " + fx + " " + fy + " " + fz;
    }
}
