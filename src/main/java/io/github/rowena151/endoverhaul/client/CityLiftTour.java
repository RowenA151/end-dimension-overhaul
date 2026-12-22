package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.city.CityLiftPiece;
import io.github.rowena151.endoverhaul.city.CityTops;
import io.github.rowena151.endoverhaul.gravity.UpfallClusterBlock;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BuiltinStructureSets;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;

/**
 * Dev-only stops at End City gravity lifts: looks at three out to a ship and two up a tower, then rides each in survival
 * on a real client and logs where the rider ends. Run with {@code scripts/tour.sh citylift}.
 */
final class CityLiftTour {
    private CityLiftTour() {}

    static void stops(MinecraftServer server, ClusterLattice l, VisualPassTour.Sink sink) {
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientTickEvent.Pre e) -> {
            if (rider != null) rider.tick();
        });
        ServerLevel end = server.getLevel(Level.END);
        var set = end.registryAccess().registryOrThrow(Registries.STRUCTURE_SET).getOrThrow(BuiltinStructureSets.END_CITIES);
        if (!(set.placement() instanceof RandomSpreadStructurePlacement spread)) return;
        var city = set.structures().get(0).structure().value();
        var gen = end.getChunkSource().getGenerator();
        Cluster c = l.cluster(2, 1);
        int e = l.settings().endScale(), ships = 0, towers = 0;
        sink.add("citylift-go", List.of("gamerule sendCommandFeedback false", "gamerule doMobSpawning false", "gamemode spectator @s", "effect clear @s", "time set noon"), 40, null);
        for (int k = 0; k < 144 && (ships < 3 || towers < 2); k++) {
            ChunkPos at = spread.getPotentialStructureChunk(end.getSeed(), (c.centerX() * e >> 4) + (k % 12 - 6) * spread.spacing(), (c.centerZ() * e >> 4) + (k / 12 - 6) * spread.spacing());
            if (!spread.isStructureChunk(end.getChunkSource().getGeneratorState(), at.x, at.z)) continue;
            StructureStart s = city.generate(end.registryAccess(), gen, gen.getBiomeSource(), end.getChunkSource().randomState(), end.getStructureManager(), end.getSeed(), at, 0, end, h -> city.biomes().contains(h));
            if (!s.isValid()) continue;
            for (var p : s.getPieces()) {
                if (!(p instanceof CityLiftPiece lift) || (lift.toShip() ? ships >= 3 : towers >= 2)) continue;
                String n = "citylift-" + (lift.toShip() ? "ship" + ++ships : "tower" + ++towers);
                BlockPos foot = lift.foot();
                Direction way = lift.way(), side = way.getClockWise();
                var spot = CityTops.find(s.getPieces());
                BlockPos to = lift.toShip() ? lift.end().below(2) : spot == null ? foot : spot.altar();
                EndOverhaul.LOGGER.info("TOUR {} from {} to {}", n, foot, to);
                BlockPos mid = new BlockPos((foot.getX() + to.getX()) / 2, (foot.getY() + to.getY()) / 2, (foot.getZ() + to.getZ()) / 2);
                sink.add(n + "-wide", List.of(tp(mid.relative(side, 30).above(8), mid)), 500, null);
                sink.add(n + "-foot", List.of(tp(foot.relative(side, 9).relative(way, lift.toShip() ? 6 : -6).above(6), foot.above(3))), 80, null);
                sink.add(n + "-up", List.of(tp(foot.relative(way, lift.toShip() ? -4 : -3).above(1), foot.above(lift.toShip() ? 8 : 20).relative(way, 6))), 80, null);
                // stood beside the crystal; a ship's needs no steering at all, a tower's only once over the roof
                BlockPos from = foot.relative(way.getOpposite());
                Rider ride = new Rider(n, to.getX() + 0.5, to.getZ() + 0.5, to.getY(), !lift.toShip());
                sink.add(n + "-ride0", List.of("gamemode survival @s", "effect give @s minecraft:resistance 600 4 true", tp(from, to)), 18, () -> Minecraft.getInstance().execute(() -> rider = ride));
                sink.add(n + "-ride1", List.of(), 30, null);
                sink.add(n + "-ride2", List.of(), 40, null);
                sink.add(n + "-ride3", List.of(), 200, null);
                sink.add(n + "-ride4", List.of("gamemode spectator @s", "effect clear @s"), 5, () -> Minecraft.getInstance().execute(() -> {
                    rider = null;
                    Minecraft.getInstance().options.keyUp.setDown(false);
                }));
            }
        }
    }

    private static final class Rider {
        final String name;
        final double x, z;
        final int feet;
        final boolean steers;
        int ticks;
        double top = -999;

        Rider(String name, double x, double z, int feet, boolean steers) {
            this.name = name;
            this.x = x;
            this.z = z;
            this.feet = feet;
            this.steers = steers;
        }

        void tick() {
            var p = Minecraft.getInstance().player;
            if (p == null) return;
            ticks++;
            top = Math.max(top, p.getY());
            double dx = x - p.getX(), dz = z - p.getZ();
            boolean steer = steers && !p.onGround() && p.getY() > feet + 0.2 && Math.hypot(dx, dz) > 2.5;
            if (steer) p.setYRot((float) Math.toDegrees(Math.atan2(-dx, dz)));
            Minecraft.getInstance().options.keyUp.setDown(steer);
            if (ticks % 10 == 0 && ticks <= 290) EndOverhaul.LOGGER.info("TOUR ride {} t={} at {} aim {} {} {} off={} top={} ground={} health={}", name, ticks,
                    String.format(Locale.ROOT, "%.1f %.1f %.1f", p.getX(), p.getY(), p.getZ()), x, feet, z, String.format(Locale.ROOT, "%.1f", Math.hypot(dx, dz)),
                    String.format(Locale.ROOT, "%.1f", top), p.onGround(), p.getHealth());
        }
    }

    private static Rider rider;

    private static String tp(BlockPos at, BlockPos to) {
        return "execute in minecraft:the_end run tp @s " + (at.getX() + 0.5) + " " + at.getY() + " " + (at.getZ() + 0.5) + " facing " + (to.getX() + 0.5) + " " + to.getY() + " " + (to.getZ() + 0.5);
    }
}
