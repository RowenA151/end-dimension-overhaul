package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.WellAgeConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.FirstWellSites;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.status.ChunkStatus;

/**
 * Dev-only stops for the wells of three ages (w5 ticket C): the nearest border, common and old well to the spawn Eyrie,
 * each from high over the court and from beside the basin, and the old well's reliquary niche. Run with
 * {@code scripts/tour.sh well-ages}.
 */
final class StructTourWellAges {
    private StructTourWellAges() {}

    private static final Map<FirstWellSites.Age, BlockPos> FOUND = new EnumMap<>(FirstWellSites.Age.class);

    static void stops(MinecraftServer server, VisualPassTour.Sink sink) {
        sink.add("well-ages-go", List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "time set noon", "weather clear",
                "gamerule doDaylightCycle false", "effect give @s minecraft:night_vision infinite 0 true"), 20, () -> gui(false));
        for (FirstWellSites.Age age : FirstWellSites.Age.values()) {
            String n = "well-ages-" + age.name().toLowerCase(java.util.Locale.ROOT);
            sink.add(n + "-high", List.of(), 260, () -> look(server, age, 15, 11, 12, 0, 0, 0));
            sink.add(n + "-side", List.of(), 80, () -> look(server, age, -11, 4, -7, 0, 1, 0));
            sink.add(n + "-close", List.of(), 60, () -> look(server, age, -4.5, 2.6, 4.5, 0, 0.4, 0));
            if (age == FirstWellSites.Age.OLD) sink.add(n + "-vault", List.of(), 60, () -> server.execute(() -> {
                BlockPos h = FOUND.get(age);
                ServerLevel end = server.getLevel(Level.END);
                if (h == null || end == null) return;
                BlockPos v = null;
                for (BlockPos q : BlockPos.betweenClosed(h.offset(-13, -3, -13), h.offset(13, 4, 13)))
                    if (end.getBlockState(q).is(io.github.rowena151.endoverhaul.registry.ModEnchanting.CRACKED_VAULT.get())) v = q.immutable();
                EndOverhaul.LOGGER.info("TOUR well-ages: old well {} vault at {}", h, v);
                if (v == null) return;
                double fx = Integer.signum(h.getX() - v.getX()), fz = Integer.signum(h.getZ() - v.getZ());
                double x = v.getX() + 0.5 + fx * 4 + fz * 2, y = v.getY() + 2.2, z = v.getZ() + 0.5 + fz * 4 + fx * 2;
                teleport(server, end, x, y, z, v.getX() + 0.5, v.getY() + 0.5, v.getZ() + 0.5);
            }));
        }
        sink.add("well-ages-done", List.of("effect clear @s"), 5, () -> gui(true));
    }

    private static void look(MinecraftServer server, FirstWellSites.Age age, double ex, double ey, double ez, double tx, double ty, double tz) {
        server.execute(() -> {
            ServerLevel end = server.getLevel(Level.END);
            if (end == null) return;
            BlockPos c = FOUND.computeIfAbsent(age, a -> locate(server, end, a));
            if (c == null) return;
            teleport(server, end, c.getX() + 0.5 + ex, c.getY() + ey, c.getZ() + 0.5 + ez, c.getX() + 0.5 + tx, c.getY() + ty, c.getZ() + 0.5 + tz);
        });
    }

    private static void teleport(MinecraftServer server, ServerLevel end, double x, double y, double z, double tx, double ty, double tz) {
        double lx = tx - x, ly = ty - y, lz = tz - z;
        float yaw = (float) (Math.toDegrees(Math.atan2(lz, lx)) - 90), pitch = (float) -Math.toDegrees(Math.atan2(ly, Math.sqrt(lx * lx + lz * lz)));
        server.getPlayerList().getPlayers().get(0).teleportTo(end, x, y, z, yaw, pitch);
    }

    /** The nearest standing well of {@code age} to the spawn cluster's Eyrie (on the ground, not an islet, where one is near). */
    private static BlockPos locate(MinecraftServer server, ServerLevel end, FirstWellSites.Age age) {
        ClusterLattice l = EndLattice.get(server);
        int e = l.settings().endScale();
        var spawn = l.cluster(0, 0);
        var sites = EndLattice.wells(end.getSeed());
        for (var s : sites.near(spawn.centerX() * e, spawn.centerZ() * e, 16000)) {
            if (sites.age(s, WellAgeConfig.ages()) != age || !io.github.rowena151.endoverhaul.first.Wells.stands(end, s)) continue;
            for (int dx = -1; dx <= 1; dx++)
                for (int dz = -1; dz <= 1; dz++) end.getChunk(s.chunkX() + dx, s.chunkZ() + dz, ChunkStatus.FULL, true);
            for (int y = end.getMaxBuildHeight() - 1; y > end.getMinBuildHeight(); y--) {
                BlockPos p = new BlockPos(s.x(), y, s.z());
                if (end.getBlockState(p).is(ModFirst.WELL_HEART.get())) {
                    EndOverhaul.LOGGER.info("TOUR well-ages: {} well at {} ({} blocks from the spawn Eyrie)", age, p,
                            (int) Math.hypot(s.x() - spawn.centerX() * e, s.z() - spawn.centerZ() * e));
                    return p;
                }
            }
        }
        EndOverhaul.LOGGER.info("TOUR well-ages: no {} well found", age);
        return null;
    }

    private static void gui(boolean shown) {
        Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = !shown);
    }
}
