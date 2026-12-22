package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.Satellite;
import io.github.rowena151.endoverhaul.rift.RiftExtraGates;
import io.github.rowena151.endoverhaul.rift.RiftExtras;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Dev-only stops for V1-F: a satellite's waystones round its arrival room, an extra gate's shrine and crypt (outside and
 * each room), and a placed Dragon Heart breathing clouds in the Wastes and on a domain's deck. Run with
 * {@code scripts/tour.sh st-extra} or {@code st-heart}.
 */
final class StructTourExtras {
    private StructTourExtras() {}

    private static final String END = "execute in minecraft:the_end run ";

    static void stops(MinecraftServer server, String only, VisualPassTour.Sink sink) {
        ServerLevel end = server.getLevel(Level.END);
        ClusterLattice l = EndLattice.get(server);
        int e = l.settings().endScale();
        long seed = server.overworld().getSeed();
        sink.add("st-extra-go", List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "time set noon", "weather clear",
                "effect give @s minecraft:night_vision infinite 0 true"), 40, () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = true));
        if (only.startsWith("st-heart")) {
            hearts(server, end, l, e, sink);
            return;
        }
        Cluster spawn = l.cluster(0, 0);
        boolean room = false, crypt = false;
        int shrines = 0;
        // The Keeper's waystone (gates-say-what-they-are): the first Keeper route round the spawn cluster or its neighbours.
        keeper:
        for (Cluster c : l.clustersAround(spawn.centerX(), spawn.centerZ(), 1))
            for (Satellite s : c.satellites())
                for (RiftExtras.Extra x : RiftExtraGates.plan(l, s))
                    if (x.kind() == RiftExtras.Kind.TARGET) {
                        int sx = s.x() * e, sz = s.z() * e, wy = ground(end, x.nearX(), x.nearZ());
                        double dx = x.nearX() - sx, dz = x.nearZ() - sz, d = Math.max(1, Math.hypot(dx, dz));
                        EndOverhaul.LOGGER.info("TOUR Keeper waystone {} at {} {} {}", x.ref(), x.nearX(), wy, x.nearZ());
                        sink.add("st-extra-keeper", List.of(tp(x.nearX() + dx / d * 6 + 2.5, wy + 3.5, x.nearZ() + dz / d * 6 + 0.5, x.nearX(), wy + 1, x.nearZ())), 200, null);
                        sink.add("st-extra-keeper-close", List.of(tp(x.nearX() - dz / d * 4 + 0.5, wy + 2.6, x.nearZ() + dx / d * 4 + 0.5, x.nearX(), wy + 1, x.nearZ())), 60, null);
                        sink.add("st-extra-keeper-room", List.of(tp(sx + 30.5, wy + 26, sz + 30.5, x.nearX(), wy, x.nearZ())), 120, null);
                        break keeper;
                    }
        // A dungeon waystone (Teal Void Froglights): the first dungeon route from the spawn cluster, by day and by its own light.
        dungeon:
        for (Satellite s : spawn.satellites())
            for (RiftExtras.Extra x : RiftExtraGates.plan(l, s))
                if (x.kind() == RiftExtras.Kind.DUNGEON) {
                    int wy = ground(end, x.nearX(), x.nearZ());
                    double dx = x.nearX() - s.x() * e, dz = x.nearZ() - s.z() * e, d = Math.max(1, Math.hypot(dx, dz));
                    String at = tp(x.nearX() + dx / d * 6 + 2.5, wy + 3.5, x.nearZ() + dz / d * 6 + 0.5, x.nearX(), wy + 1, x.nearZ());
                    sink.add("st-extra-dungeon", List.of(at), 200, null);
                    sink.add("st-extra-dungeon-dark", List.of("effect clear @s minecraft:night_vision", at), 60, null);
                    sink.add("st-extra-dungeon-nv", List.of("effect give @s minecraft:night_vision infinite 0 true"), 5, null);
                    break dungeon;
                }
        for (Satellite s : spawn.satellites()) {
            List<RiftExtras.Extra> xs = RiftExtraGates.plan(l, s);
            if (!room && xs.size() >= 2) {
                room = true;
                int sx = s.x() * e, sz = s.z() * e;
                int y = ground(end, sx, sz);
                sink.add("st-extra-room-high", List.of(tp(sx + 30.5, y + 26, sz + 30.5, sx, y, sz)), 300, null);
                RiftExtras.Extra x = xs.get(0);
                int wy = ground(end, x.nearX(), x.nearZ());
                double dx = x.nearX() - sx, dz = x.nearZ() - sz, d = Math.hypot(dx, dz);
                sink.add("st-extra-waystone", List.of(tp(x.nearX() + dx / d * 6 + 2.5, wy + 3.5, x.nearZ() + dz / d * 6 + 0.5, x.nearX(), wy + 1, x.nearZ())), 80, null);
            }
            for (RiftExtras.Extra x : xs) {
                if (x.kind().setOnUse()) continue;
                BlockPos g = gate(end, x.farX(), x.farZ(), x.pair(seed));
                if (g == null) {
                    EndOverhaul.LOGGER.warn("TOUR extra gate {} {}: no far half at {} {}", x.ref(), x.kind(), x.farX(), x.farZ());
                    continue;
                }
                int top = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, g.getX(), g.getZ());
                boolean under = top > g.getY() + 4;
                int gx = g.getX(), gy = g.getY(), gz = g.getZ();
                EndOverhaul.LOGGER.info("TOUR extra gate {} {} at {} ({})", x.ref(), x.kind(), g, under ? "crypt" : "shrine");
                if (x.kind() == RiftExtras.Kind.CRYPT && !crypt) {
                    crypt = true;
                    cryptStops(sink, gx, gy - 2, gz, top);
                } else if (!under && shrines < 2) {
                    shrines++;
                    String n = "st-extra-shrine-" + shrines;
                    sink.add(n + "-wide", List.of(tp(gx + 16.5, gy + 9, gz + 13.5, gx, gy - 1, gz)), 200, null);
                    sink.add(n + "-close", List.of(tp(gx + 6.5, gy + 1.5, gz - 5.5, gx, gy, gz)), 60, null);
                    // The builders' urn (and the spent altar, when it has one) on the plinth.
                    int f = gy - io.github.rowena151.endoverhaul.structure.RiftShrine.GATE_DY;
                    var u = io.github.rowena151.endoverhaul.structure.RiftWaystonePiece.URN;
                    sink.add(n + "-urn", List.of(tp(gx + u.getX() - 5.5, f + 3.5, gz + u.getZ() + 1.5, gx + u.getX() + 0.5, f + 1.3, gz + u.getZ() + 0.5)), 40, null);
                    var a = io.github.rowena151.endoverhaul.structure.RiftWaystonePiece.ALTAR;
                    sink.add(n + "-altar", List.of(tp(gx + a.getX() + 6.5, f + 3.5, gz + a.getZ() - 0.5, gx + a.getX() + 0.5, f + 1.3, gz + a.getZ() + 0.5)), 40, null);
                }
            }
        }
        if (!crypt) {
            // The dungeon islands took the crypts' place (riftExtras.dungeons), so none stands by default: one is built in the open.
            int cx = spawn.centerX() * e + 3000, cz = spawn.centerZ() * e + 40, f = 120;
            sink.add("st-extra-crypt-go", List.of(tp(cx, f + 20, cz, cx, f, cz)), 200, null);
            sink.add("st-extra-crypt-build", List.of(END + "endoverhaul spawn rift_crypt " + cx + " " + (f + 1) + " " + cz), 60, null);
            cryptStops(sink, cx, f, cz, f + 9);
        }
    }

    /** A crypt from outside and room by room: its gate chamber's floor middle at (gx, f, gz), its stair's mouth at {@code top}. */
    private static void cryptStops(VisualPassTour.Sink sink, int gx, int f, int gz, int top) {
        sink.add("st-extra-crypt-island", List.of(tp(gx + 24.5, top + 18, gz - 30.5, gx, top, gz - 8)), 200, null);
        sink.add("st-extra-crypt-mouth", List.of(tp(gx + 6.5, top + 4, gz - 22.5, gx, top, gz - 12)), 60, null);
        sink.add("st-extra-crypt-chamber", List.of(tp(gx + 3.5, f + 3.2, gz + 3.5, gx, f + 2, gz)), 60, null);
        sink.add("st-extra-crypt-chamber2", List.of(tp(gx + 0.5, f + 2.5, gz + 4.2, gx, f + 2.5, gz - 5)), 60, null);
        sink.add("st-extra-crypt-gallery", List.of(tp(gx - 5.5, f + 2.6, gz + 0.5, gx - 11, f + 1, gz)), 60, null);
        sink.add("st-extra-crypt-reliquary", List.of(tp(gx + 6.5, f + 2.6, gz + 0.5, gx + 12, f + 2, gz)), 60, null);
        // The reliquary's Cracked Vault (structure audit ticket D), close, and one opening's worth of its loot before it.
        sink.add("st-extra-crypt-vault", List.of(tp(gx + 8.5, f + 3.2, gz + 1.5, gx + 11, f + 2.5, gz)), 60, null);
        sink.add("st-extra-crypt-vault-loot", List.of(END + "loot spawn " + (gx + 9.5) + " " + (f + 1.5) + " " + (gz + 0.5) + " loot endoverhaul:vault/rift_crypt",
                END + "loot spawn " + (gx + 8.5) + " " + (f + 1.5) + " " + (gz - 1.5) + " loot endoverhaul:vault/rift_crypt",
                tp(gx + 7.5, f + 3.4, gz + 0.5, gx + 9.5, f + 1, gz)), 60, null);
        sink.add("st-extra-crypt-ossuary", List.of(tp(gx + 0.5, f + 2.6, gz + 6.5, gx, f + 1, gz + 12)), 60, null);
        sink.add("st-extra-crypt-stair", List.of(tp(gx + 0.5, f + 2.5, gz - 4.5, gx, f + 6, gz - 12)), 60, null);
        sink.add("st-extra-crypt-dark", List.of("effect clear @s minecraft:night_vision", tp(gx + 3.5, f + 3.2, gz + 3.5, gx, f + 2, gz)), 80, null);
        sink.add("st-extra-crypt-nv", List.of("effect give @s minecraft:night_vision infinite 0 true"), 5, null);
    }

    /** A Heart set in the Wastes past the spawn domain, and one on the Eyrie's ground under the deck. */
    private static void hearts(MinecraftServer server, ServerLevel end, ClusterLattice l, int e, VisualPassTour.Sink sink) {
        Cluster c = l.cluster(0, 0);
        int cx = c.centerX() * e, cz = c.centerZ() * e;
        // On the Eyrie island, a little off the Spire.
        int hx = cx + 40, hz = cz - 50, hy = ground(end, hx, hz) + 1;
        sink.add("st-heart-deck-place", List.of(END + "setblock " + hx + " " + hy + " " + hz + " endoverhaul:dragon_heart"), 60, null);
        sink.add("st-heart-deck-wide", List.of(tp(hx + 150.5, hy + 30, hz + 120.5, hx, hy + 60, hz)), 300, null);
        sink.add("st-heart-deck-under", List.of(tp(hx + 20.5, hy + 3, hz + 10.5, hx, hy + 70, hz)), 120, null);
        // The Overworld: the Heart's breath with no deck to join.
        BlockPos spawn = server.overworld().getSharedSpawnPos();
        int ox = spawn.getX() + 20, oz = spawn.getZ() + 20;
        server.overworld().getChunk(ox >> 4, oz >> 4, ChunkStatus.FULL, true);
        int oy = server.overworld().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ox, oz);
        String ow = "execute in minecraft:overworld run ";
        sink.add("st-heart-ow-place", List.of(ow + "setblock " + ox + " " + oy + " " + oz + " endoverhaul:dragon_heart",
                ow + "tp @s " + (ox + 110.5) + " " + (oy + 40) + " " + (oz + 90.5) + " facing " + ox + " " + (oy + 28) + " " + oz), 300, null);
        sink.add("st-heart-ow-close", List.of(ow + "tp @s " + (ox + 40.5) + " " + (oy + 20) + " " + (oz + 30.5) + " facing " + ox + " " + (oy + 30) + " " + oz), 120, null);
    }

    private static BlockPos gate(ServerLevel end, int x, int z, UUID pair) {
        end.getChunk(x >> 4, z >> 4, ChunkStatus.FULL, true);
        for (int y = end.getMinBuildHeight(); y < end.getMaxBuildHeight(); y++) {
            BlockPos p = new BlockPos(x, y, z);
            // Planned on the render thread, where a server level hands out no block entities: the gate block will do.
            if (end.getBlockState(p).is(io.github.rowena151.endoverhaul.registry.ModRift.RIFT_GATE.get())) return p;
        }
        return null;
    }

    private static int ground(ServerLevel end, int x, int z) {
        end.getChunk(x >> 4, z >> 4, ChunkStatus.FULL, true);
        return io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
    }

    private static String tp(double x, double y, double z, double fx, double fy, double fz) {
        return END + "tp @s " + x + " " + y + " " + z + " facing " + fx + " " + fy + " " + fz;
    }
}
