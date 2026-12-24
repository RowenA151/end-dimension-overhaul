package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.gametest.HushedShoalsSmoke;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.terrain.DeepLayer;
import java.util.List;
import io.github.rowena151.endoverhaul.under.HushCharge;
import io.github.rowena151.endoverhaul.under.SunkRing;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/** Screenshot stops for the Hushed Shoals, the deep layer's sculk (2026-12-22): from the air, on top, from below. Run with {@code scripts/tour.sh hush}. */
final class HushedShoalsTour {
    private HushedShoalsTour() {}

    static void stops(MinecraftServer server, VisualPassTour.Sink sink) {
        ServerLevel end = server.getLevel(Level.END);
        DeepLayer.Slab[] at = new DeepLayer.Slab[1];
        sink.add("hush-go", List.of("gamerule doDaylightCycle false", "gamerule doMobSpawning false", "gamemode spectator @s", "effect clear @s"), 40,
                () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = true));
        sink.add("hush-wide", List.of(), 700, () -> {
            at[0] = HushedShoalsSmoke.nearest(EndLattice.get(server), 18);
            eye(server, end, at[0], 1.5, 10, 1.1, 0, -4, 0);
        });
        SunkRing.Site[] ring = new SunkRing.Site[1];
        sink.add("hush-ring-far", List.of(), 700, () -> {
            ring[0] = HushedShoalsSmoke.nearestRing(EndLattice.get(server), 1500);
            ring(server, end, ring[0], 26, 9, 5);
        });
        // back along the slabs of the one that went away, from past the last of them
        sink.add("hush-ring-trail", List.of(), 160, () -> ring(server, end, ring[0], 9 + Math.min(30, ring[0].trail().size() * 2.4), 7, 1));
        sink.add("hush-ring", List.of(), 80, () -> ring(server, end, ring[0], 10, 7, 2));
        sink.add("hush-ring-in", List.of(), 80, () -> ring(server, end, ring[0], 7.5, 5, 0.8));
        sink.add("hush-ring-up", List.of(), 80, () -> ring(server, end, ring[0], 2, 2.2, 9));
        sink.add("hush-ring-top", List.of(), 80, () -> ring(server, end, ring[0], 5, 15, 0));
        sink.add("hush-charge", List.of(), 12, () -> {
            ring(server, end, ring[0], 13, 6, 2);
            for (int k = 0; k < 3; k++) HushCharge.send(end, BlockPos.containing(ring[0].x() + 11 - k * 2, ring[0].floor() + 2, ring[0].z() + 4 - k * 5), ring[0].heart());
        });
        sink.add("hush-souls", List.of(), 14, () -> {});
        sink.add("hush-souls-later", List.of(), 14, () -> {});
        sink.add("hush-top", List.of(), 300, () -> eye(server, end, at[0], 0.5, 4, 0.3, -1, -1, -0.6));
        sink.add("hush-under", List.of(), 300, () -> eye(server, end, at[0], 1.4, -18, 0.5, 0, -5, 0));
    }

    /** Looks at a ring through the gap in it from {@code out} blocks off and {@code up} over its floor, at {@code at} over it. */
    private static void ring(MinecraftServer server, ServerLevel end, SunkRing.Site s, double out, double up, double at) {
        double x = s.x() + 0.5 + out * Math.cos(s.gap() + 0.3), y = s.floor() + 1 + up, z = s.z() + 0.5 + out * Math.sin(s.gap() + 0.3), dx = s.x() + 0.5 - x, dy = s.floor() + 1 + at - y, dz = s.z() + 0.5 - z;
        server.getPlayerList().getPlayers().get(0).teleportTo(end, x, y - 1.62, z, (float) Math.toDegrees(Math.atan2(-dx, dz)),
                (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))));
    }

    /** Looks from one spot by the shoal to another: across in its radii, up and down in blocks from its top. */
    private static void eye(MinecraftServer server, ServerLevel end, DeepLayer.Slab s, double ax, double ay, double az, double bx, double by, double bz) {
        double x = s.x() + s.r() * ax, y = Math.min(-9, s.top() + ay), z = s.z() + s.r() * az, dx = s.x() + s.r() * bx - x, dy = s.top() + by - y, dz = s.z() + s.r() * bz - z;
        server.getPlayerList().getPlayers().get(0).teleportTo(end, x, y - 1.62, z, (float) Math.toDegrees(Math.atan2(-dx, dz)),
                (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))));
    }
}
