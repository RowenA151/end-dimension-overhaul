package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.Satellite;
import io.github.rowena151.endoverhaul.registry.ModRift;
import io.github.rowena151.endoverhaul.rift.RiftExtraGates;
import io.github.rowena151.endoverhaul.rift.RiftExtras;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.status.ChunkStatus;

/**
 * Dev-only stops for the waystones round the arrival rooms: three ways out, two Keeper's stands and two of the First's rings nearest the spawn
 * cluster, each from where a traveller comes, from the side, up close, and by its own light. Run with {@code scripts/tour.sh st-waystone}.
 */
final class StructTourWaystones {
    private StructTourWaystones() {}

    private static final String END = "execute in minecraft:the_end run ";

    static void stops(MinecraftServer server, VisualPassTour.Sink sink) {
        ServerLevel end = server.getLevel(Level.END);
        if (end == null) return;
        ClusterLattice l = EndLattice.get(server);
        int e = l.settings().endScale();
        Cluster spawn = l.cluster(0, 0);
        sink.add("st-waystone-go", List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "time set noon", "effect clear @s",
                "effect give @s minecraft:night_vision infinite 0 true"), 40, () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = true));
        int ways = 0, keepers = 0, rings = 0;
        for (Cluster c : l.clustersAround(spawn.centerX(), spawn.centerZ(), 1))
            for (Satellite s : c.satellites())
                for (RiftExtras.Extra x : RiftExtraGates.plan(l, s)) {
                    String name;
                    if (x.kind() == RiftExtras.Kind.TARGET && keepers < 2) name = "keeper-" + ++keepers;
                    else if (x.kind() == RiftExtras.Kind.WELL && rings < 2) name = "ring-" + ++rings;
                    else if (!x.kind().setOnUse() && ways < 3) name = "way-" + ++ways;
                    else continue;
                    one(end, x, s.x() * e, s.z() * e, "st-waystone-" + name, sink);
                }
        sink.add("st-waystone-done", List.of("effect clear @s"), 5, () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = false));
    }

    private static void one(ServerLevel end, RiftExtras.Extra x, int sx, int sz, String name, VisualPassTour.Sink sink) {
        BlockPos g = gate(end, x.nearX(), x.nearZ());
        if (g == null) {
            EndOverhaul.LOGGER.warn("TOUR {}: no gate at {} {}", name, x.nearX(), x.nearZ());
            return;
        }
        EndOverhaul.LOGGER.info("TOUR {} at {} ({})", name, g, x.ref());
        double b = Math.atan2(x.farZ() - x.nearZ(), x.farX() - x.nearX());
        // the frame the piece is built in: the cardinal nearest the way it leads
        boolean alongX = Math.abs(Math.cos(b)) > Math.abs(Math.sin(b));
        int fx = alongX ? (int) Math.signum(Math.cos(b)) : 0, fz = alongX ? 0 : (int) Math.signum(Math.sin(b));
        int gx = g.getX(), gy = g.getY(), gz = g.getZ();
        sink.add(name + "-front", List.of(at(gx - fx * 11 - fz * 5, gy + 3, gz - fz * 11 + fx * 5, gx, gy + 1.5, gz)), 260, null);
        sink.add(name + "-ahead", List.of(at(gx + fx * 11 - fz * 7, gy + 4, gz + fz * 11 + fx * 7, gx, gy + 1.5, gz)), 80, null);
        sink.add(name + "-close", List.of(at(gx - fx * 5 + fz, gy, gz - fz * 5 - fx, gx, gy + 1, gz)), 60, null);
        double dx = x.nearX() - sx, dz = x.nearZ() - sz, d = Math.max(1, Math.hypot(dx, dz));
        sink.add(name + "-room", List.of("effect clear @s minecraft:night_vision", at(gx + dx / d * 24 + dz / d * 12, gy + 12, gz + dz / d * 24 - dx / d * 12, gx, gy, gz)), 100, null);
        sink.add(name + "-nv", List.of("effect give @s minecraft:night_vision infinite 0 true"), 3, null);
    }

    private static BlockPos gate(ServerLevel end, int x, int z) {
        end.getChunk(x >> 4, z >> 4, ChunkStatus.FULL, true);
        for (int y = end.getMinBuildHeight(); y < end.getMaxBuildHeight(); y++) {
            BlockPos p = new BlockPos(x, y, z);
            if (end.getBlockState(p).is(ModRift.RIFT_GATE.get())) return p;
        }
        return null;
    }

    private static String at(double x, double y, double z, double tx, double ty, double tz) {
        return END + "tp @s " + (x + 0.5) + " " + y + " " + (z + 0.5) + " facing " + (tx + 0.5) + " " + ty + " " + (tz + 0.5);
    }
}
