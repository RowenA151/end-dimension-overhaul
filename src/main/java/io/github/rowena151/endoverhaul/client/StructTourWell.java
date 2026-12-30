package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.first.Cairns;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.status.ChunkStatus;

/**
 * Dev-only stops for the First's wells (V1-G): the nearest wells to a few points of the Wastes, seen fresh as
 * generated, then again after their First have built for "days" (every stack grown, crops planted). Run with {@code scripts/tour.sh st-well}.
 */
final class StructTourWell {
    @FunctionalInterface
    interface Sink {
        void add(String name, List<String> commands, int waitTicks, Runnable action);
    }

    private StructTourWell() {}

    private static final Map<Integer, BlockPos> FOUND = new HashMap<>();

    static void stops(MinecraftServer server, Sink sink) {
        int[][] from = {{3000, 0}, {0, 3200}, {-2600, -2600}};
        sink.add("st-well-setup", List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "time set noon", "weather clear",
                "gamerule doDaylightCycle false", "effect give @s minecraft:night_vision infinite 0 true"), 20, () -> gui(false));
        for (int i = 0; i < from.length; i++) {
            int k = i, fx = from[i][0], fz = from[i][1];
            String n = "st-well-" + (i + 1);
            sink.add(n + "-fresh", List.of(), 260, () -> look(server, k, fx, fz, 13, 9, 11, 0, 0, 0));
            sink.add(n + "-grown", List.of(), 200, () -> {
                grow(server, k, fx, fz);
                look(server, k, fx, fz, 13, 9, 11, 0, 0, 0);
            });
            sink.add(n + "-side", List.of(), 80, () -> look(server, k, fx, fz, -12, 4, -8, 0, 1, 0));
            sink.add(n + "-close", List.of(), 60, () -> look(server, k, fx, fz, -4.5, 2.4, 4.5, 0, 0.6, 0));
            sink.add(n + "-top", List.of(), 60, () -> look(server, k, fx, fz, 0.5, 22, 3, 0, 0, 0));
        }
        // Into the well (2026-12-20): a player steps into the first well's liquid, sinks (seen from behind), and is
        // carried through the Lattice to the next well, landing on its rim. Run with scripts/tour.sh st-wellsink.
        sink.add("st-wellsink-rim", List.of("gamerule sendCommandFeedback false", "gamemode survival @s"), 140, () -> {
            camera(net.minecraft.client.CameraType.FIRST_PERSON);
            gui(true);
            server.execute(() -> {
                ServerLevel end = server.getLevel(Level.END);
                BlockPos c = end == null ? null : FOUND.computeIfAbsent(0, key -> locate(end, from[0][0], from[0][1]));
                if (c == null) return;
                if (end.getBlockEntity(c) instanceof io.github.rowena151.endoverhaul.block.WellHeartBlockEntity be && !be.full()) {
                    be.rewind(io.github.rowena151.endoverhaul.config.EndOverhaulConfig.wellRefillTicks() + 20);
                    be.update(end);
                }
                server.getPlayerList().getPlayers().get(0).teleportTo(end, c.getX() + 3.5, c.getY() + 1, c.getZ() + 0.5, 90, 40);
            });
        });
        sink.add("st-wellsink-sinking", List.of(), 16, () -> {
            camera(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
            server.execute(() -> {
                ServerLevel end = server.getLevel(Level.END);
                BlockPos c = FOUND.get(0);
                var p = server.getPlayerList().getPlayers().get(0);
                if (c == null || end == null) return;
                p.getPersistentData().remove(io.github.rowena151.endoverhaul.first.WellSink.REST);
                for (var w : io.github.rowena151.endoverhaul.worldgen.FirstSites.wells(io.github.rowena151.endoverhaul.lattice.EndLattice.get(server)).near(c.getX(), c.getZ(), 3000)) // as one who has been to them
                    if (io.github.rowena151.endoverhaul.first.Wells.stands(end, w)) io.github.rowena151.endoverhaul.first.KnownWells.learn(p, w.x(), w.z());
                p.teleportTo(end, c.getX() + 1.5, c.getY() + 0.25, c.getZ() + 0.5, 90, 20);
            });
        });
        sink.add("st-wellsink-sinking-deeper", List.of(), 10, () -> {});
        sink.add("st-wellsink-lattice", List.of(), 70, () -> camera(net.minecraft.client.CameraType.FIRST_PERSON));
        sink.add("st-wellsink-lattice-up", List.of(), 20, () -> server.execute(() -> {
            var p = server.getPlayerList().getPlayers().get(0);
            // Facing the way the trip goes: the target's constellation at the horizon.
            var trip = p.getData(io.github.rowena151.endoverhaul.registry.ModLattice.TRIP);
            float yaw = (float) (Math.toDegrees(Math.atan2(trip.targetZ() + 0.5 - trip.z(), trip.targetX() + 0.5 - trip.x())) - 90);
            p.connection.teleport(p.getX(), p.getY(), p.getZ(), trip.active() ? yaw : p.getYRot(), -8);
        }));
        sink.add("st-wellsink-arrived", List.of(), 600, () -> {});
        sink.add("st-wellsink-arrived-look", List.of(), 40, () -> server.execute(() -> {
            ServerLevel end = server.getLevel(Level.END);
            var p = server.getPlayerList().getPlayers().get(0);
            if (end == null || p.level() != end) return;
            var be = io.github.rowena151.endoverhaul.block.WellHeartBlockEntity.near(end, p.blockPosition().below());
            BlockPos h = null;
            for (BlockPos q : BlockPos.betweenClosed(p.blockPosition().offset(-8, -3, -8), p.blockPosition().offset(8, 3, 8)))
                if (end.getBlockState(q).is(ModFirst.WELL_HEART.get())) h = q.immutable();
            if (h == null) return;
            double dx = h.getX() + 0.5 - p.getX(), dz = h.getZ() + 0.5 - p.getZ();
            float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90);
            p.connection.teleport(p.getX(), p.getY(), p.getZ(), yaw, 35);
            EndOverhaul.LOGGER.info("TOUR st-wellsink: arrived at {} beside the well at {} ({})", p.blockPosition(), h, be);
        }));
    }

    /** As if days had passed: every stack of the well grown, its crops planted. */
    private static void grow(MinecraftServer server, int k, int fx, int fz) {
        ServerLevel end = server.getLevel(Level.END);
        BlockPos h = FOUND.get(k);
        if (end == null || h == null) return;
        Cairns c = Cairns.get(end);
        c.seed(end, h);
        var rnd = end.getRandom();
        for (int i = 0; i < 6; i++) c.pick(end, h, i % 3 == 0 ? io.github.rowena151.endoverhaul.first.FirstRole.MOURNER : io.github.rowena151.endoverhaul.first.FirstRole.GATHERER, rnd);
        for (Cairns.Stack s : c.stacks(h)) for (int i = 0; i < 16 && !s.grown(); i++) if (!c.place(end, h, s, null)) break;
        for (int i = 0; i < 5; i++) c.tend(end, h, null, rnd);
        EndOverhaul.LOGGER.info("TOUR st-well: well {} has {} stacks", h, c.stacks(h).size());
    }

    /** Puts the player at the well's Heart plus (ex, ey, ez), looking at it plus (tx, ty, tz). */
    private static void look(MinecraftServer server, int k, int fx, int fz, double ex, double ey, double ez, double tx, double ty, double tz) {
        ServerLevel end = server.getLevel(Level.END);
        BlockPos c = FOUND.computeIfAbsent(k, key -> locate(end, fx, fz));
        if (c == null) return;
        double x = c.getX() + 0.5 + ex, y = c.getY() + ey, z = c.getZ() + 0.5 + ez;
        double lx = c.getX() + 0.5 + tx - x, ly = c.getY() + ty - y, lz = c.getZ() + 0.5 + tz - z;
        float yaw = (float) (Math.toDegrees(Math.atan2(lz, lx)) - 90), pitch = (float) -Math.toDegrees(Math.atan2(ly, Math.sqrt(lx * lx + lz * lz)));
        server.getPlayerList().getPlayers().get(0).teleportTo(end, x, y, z, yaw, pitch);
    }

    static BlockPos locate(ServerLevel end, int fx, int fz) {
        var site = io.github.rowena151.endoverhaul.first.Wells.nearest(end, fx, fz, 0).orElse(null);
        if (site == null) {
            EndOverhaul.LOGGER.info("TOUR st-well: no well near {} {}", fx, fz);
            return null;
        }
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) end.getChunk(site.chunkX() + dx, site.chunkZ() + dz, ChunkStatus.FULL, true);
        for (int y = end.getMaxBuildHeight() - 1; y > end.getMinBuildHeight(); y--) {
            BlockPos p = new BlockPos(site.x(), y, site.z());
            if (end.getBlockState(p).is(ModFirst.WELL_HEART.get())) {
                EndOverhaul.LOGGER.info("TOUR st-well: well at {} (from {} {})", p, fx, fz);
                return p;
            }
        }
        EndOverhaul.LOGGER.info("TOUR st-well: site {} {} has no Heart", site.x(), site.z());
        return null;
    }

    private static void camera(net.minecraft.client.CameraType t) {
        Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.setCameraType(t));
    }

    private static void gui(boolean shown) {
        Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = !shown);
    }
}
