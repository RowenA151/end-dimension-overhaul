package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.config.CrystalTowerConfig;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.dragon.CrystalTowers;
import io.github.rowena151.endoverhaul.dragon.DragonArena;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModGravity;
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
 * Dev-only stops round the spawn Eyrie's crystal towers, one of each kind: the whole tower, its foot and lift, its
 * climb from the ground, and its top; then a survival ride up its lift, logged (did the rider end on the top?). Run with {@code scripts/tour.sh ctower}.
 */
final class TowerTour {
    private TowerTour() {}

    static void stops(MinecraftServer server, VisualPassTour.Sink sink) {
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(TowerTour::onTick);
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
            sink.add(n + "-foot", List.of(tp(x + f[0] * (r + 13) + sx * 11, ground + 5, z + f[1] * (r + 13) + sz * 11, x + f[0] * 3, ground + 7, z + f[1] * 3)), 60, null);
            sink.add(n + "-climb", List.of(tp(gx + 0.5, ground + 1.62, gz + 0.5, x + f[0] * r + 0.5, ground + 7, z + f[1] * r + 0.5)), 80, null);
            sink.add(n + "-top", List.of("time set midnight", tp(x + f[0] * (r + 8) + sx * 5, top + 5, z + f[1] * (r + 8) + sz * 5, x + 0.5, top - 0.5, z + 0.5)), 80, null);
            // the ride: into the beam at its foot, steering for the tower only once over the landing, as a player would
            int lx = x + f[0] * (r + CrystalTowers.LIFT_OUT), lz = z + f[1] * (r + CrystalTowers.LIFT_OUT);
            int foot = clusterIn(end, lx, lz, top);
            if (foot == Integer.MIN_VALUE) continue;
            ride(sink, n + "-ride", x, z, f, kinds.get(i) == CrystalTowers.Kind.RUINED_STAIR ? r - 2 : r, r, foot, kinds.get(i) == CrystalTowers.Kind.WATCHTOWER ? balcony(end, x, z, f, r, foot, top) : top);
            if (kinds.get(i) == CrystalTowers.Kind.WATCHTOWER) {
                int[] b = {-f[0], -f[1]};
                int up = clusterIn(end, x + b[0] * (r + CrystalTowers.LIFT_OUT), z + b[1] * (r + CrystalTowers.LIFT_OUT), top);
                if (up != Integer.MIN_VALUE) ride(sink, n + "-ride2", x, z, b, r, r, up, top);
            }
        }
        sink.add("ctower-far", List.of(tp(perch[0] - 110.5, 120, perch[1] - 60.5, perch[0], 95, perch[1])), 300, null);
        sink.add("ctower-done", List.of("time set noon", "gamerule doDaylightCycle true"), 10, null);
    }

    private static int clusterIn(ServerLevel end, int x, int z, int top) {
        for (int y = top; y > end.getMinBuildHeight(); y--)
            if (end.getBlockState(new BlockPos(x, y, z)).is(ModGravity.UPFALL_CLUSTER.get())) return y;
        return Integer.MIN_VALUE;
    }

    /** The feet height on the balcony: over the first solid block up the walkway's column on face {@code f}. */
    private static int balcony(ServerLevel end, int x, int z, int[] f, int r, int foot, int top) {
        for (int y = foot + 4; y < top; y++)
            if (!end.getBlockState(new BlockPos(x + f[0] * (r + 2), y, z + f[1] * (r + 2))).isAir()) return y + 1;
        return top;
    }

    private static void ride(VisualPassTour.Sink sink, String n, int x, int z, int[] f, int aim, int r, int foot, int feet) {
        int cx = x + f[0] * (r + CrystalTowers.LIFT_OUT), cz = z + f[1] * (r + CrystalTowers.LIFT_OUT);
        double sx = cx + 0.5 + f[0], sz = cz + 0.5 + f[1];
        sink.add(n + "-0", List.of("gamemode survival @s", "effect give @s minecraft:resistance 600 4 true", tp(sx, foot, sz, x + 0.5, foot + 1.62, z + 0.5)),
                18, () -> Minecraft.getInstance().execute(() -> rider = new Rider(n, x + 0.5 + f[0] * (aim + 1), z + 0.5 + f[1] * (aim + 1), feet)));
        sink.add(n + "-1", List.of(), 20, null);
        sink.add(n + "-2", List.of(), 40, null);
        sink.add(n + "-3", List.of(), 160, null);
        sink.add(n + "-4", List.of("gamemode spectator @s", "effect clear @s"), 5, () -> Minecraft.getInstance().execute(() -> {
            rider = null;
            Minecraft.getInstance().options.keyUp.setDown(false);
        }));
    }

    /** Drives the ride: forward once over the landing, until the rider stands on something by it. */
    private static final class Rider {
        final String name;
        /** The middle of the landing (a ruin has none: the edge of its top), which the rider steers for. */
        final double x, z;
        final int feet;
        int ticks;
        boolean landed;

        Rider(String name, double x, double z, int feet) {
            this.name = name;
            this.x = x;
            this.z = z;
            this.feet = feet;
        }

        void tick() {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) return;
            ticks++;
            landed |= mc.player.onGround() && Math.abs(mc.player.getY() - feet) < 1.2 && mc.player.getGravity() > 0;
            double dx = x - mc.player.getX(), dz = z - mc.player.getZ();
            boolean steer = !landed && mc.player.getY() > feet + 0.2 && Math.hypot(dx, dz) > 0.6;
            if (steer) mc.player.setYRot((float) Math.toDegrees(Math.atan2(-dx, dz)));
            mc.options.keyUp.setDown(steer);
            if (ticks % 10 == 0 && ticks <= 240) io.github.rowena151.endoverhaul.EndOverhaul.LOGGER.info(
                    "TOUR ride {} t={} feet {} y={} out={} health={} landed={}", name, ticks, feet, String.format(Locale.ROOT, "%.1f", mc.player.getY()),
                    String.format(Locale.ROOT, "%.1f", Math.hypot(mc.player.getX() - x, mc.player.getZ() - z)), mc.player.getHealth(), landed);
        }
    }

    private static Rider rider;

    private static void onTick(net.neoforged.neoforge.client.event.ClientTickEvent.Pre e) {
        if (rider != null) rider.tick();
    }

    private static String tp(double x, double y, double z, double fx, double fy, double fz) {
        return "execute in minecraft:the_end run tp @s " + x + " " + y + " " + z + " facing " + fx + " " + fy + " " + fz;
    }
}
