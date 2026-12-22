package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.gametest.HushedShoalsSmoke;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.terrain.DeepLayer;
import java.util.List;
import net.minecraft.client.Minecraft;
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
        sink.add("hush-top", List.of(), 300, () -> eye(server, end, at[0], 0.5, 4, 0.3, -1, -1, -0.6));
        sink.add("hush-under", List.of(), 300, () -> eye(server, end, at[0], 1.4, -18, 0.5, 0, -5, 0));
    }

    /** Looks from one spot by the shoal to another: across in its radii, up and down in blocks from its top. */
    private static void eye(MinecraftServer server, ServerLevel end, DeepLayer.Slab s, double ax, double ay, double az, double bx, double by, double bz) {
        double x = s.x() + s.r() * ax, y = Math.min(-9, s.top() + ay), z = s.z() + s.r() * az, dx = s.x() + s.r() * bx - x, dy = s.top() + by - y, dz = s.z() + s.r() * bz - z;
        server.getPlayerList().getPlayers().get(0).teleportTo(end, x, y - 1.62, z, (float) Math.toDegrees(Math.atan2(-dx, dz)),
                (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))));
    }
}
