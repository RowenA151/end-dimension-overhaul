package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.gametest.InvertedShelfSmoke;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.patchbiome.PatchSearch;
import io.github.rowena151.endoverhaul.terrain.InvertedShelf;
import io.github.rowena151.endoverhaul.terrain.TallTerrain;
import io.github.rowena151.endoverhaul.worldgen.EndBiomes;
import io.github.rowena151.endoverhaul.worldgen.TallTerrainDensity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Dev-only stops for the Inverted Shelf (1.0.0): the nearest big island hanging its range, from its edge looking down,
 * from the side, from below and from a shelf; and, where a patch lies in a living main domain's outer ring, the same
 * views alive and then quiet (the domain abandoned). Run with {@code scripts/tour.sh inv}.
 */
final class InvertedShelfTour {
    private InvertedShelfTour() {}

    private static final String END = "execute in minecraft:the_end run ";

    static void stops(MinecraftServer server, VisualPassTour.Sink sink) {
        ServerLevel end = server.getLevel(Level.END);
        ClusterLattice l = EndLattice.get(server);
        int e = l.settings().endScale();
        var c0 = l.cluster(0, 0);
        sink.add("inv-go", List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "time set noon", "effect clear @s"), 40,
                () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = true));
        int[] quiet = InvertedShelfSmoke.spot(l);
        int[] alive = InvertedShelfSmoke.aliveSpot(l, 120000, 0.3);
        int[] plain = plainSpot(l);
        EndOverhaul.LOGGER.info("TOUR Inverted Shelf: under an ordinary island {}", java.util.Arrays.toString(plain));
        if (plain != null) quiet = plain;
        EndOverhaul.LOGGER.info("TOUR Inverted Shelf: hanging spot {}, alive spot {}", java.util.Arrays.toString(quiet), java.util.Arrays.toString(alive));
        // First: the walk below can end in a fall, and a dead player sees nothing more.
        if (alive != null) {
            var d = EndBiomes.domainNear(l, alive[0], alive[1]);
            views(sink, end, l, alive, "inv-alive-");
            sink.add("inv-quieting", List.of("endoverhaul domain set " + d.cell().i() + " " + d.cell().j() + " abandoned"), 60, null);
            views(sink, end, l, alive, "inv-quiet-");
            sink.add("inv-restore", List.of("endoverhaul domain set " + d.cell().i() + " " + d.cell().j() + " active"), 10, null);
        }
        if (quiet != null) {
            views(sink, end, l, quiet, "inv-far-");
            walk(sink, end, l, quiet);
        }
    }

    private static void views(VisualPassTour.Sink sink, ServerLevel end, ClusterLattice l, int[] at, String p) {
        int x = at[0], z = at[1];
        for (int i = -4; i <= 4; i++)
            for (int j = -4; j <= 4; j++) end.getChunk((x >> 4) + i, (z >> 4) + j, ChunkStatus.FULL, true);
        int top = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING, x, z);
        InvertedShelf.Column col = new InvertedShelf.Column();
        double f = TallTerrainDensity.hangingColumn(l, x, z, col);
        double vb = TallTerrain.vanillaBottom(f), bottom = col.any() ? col.bottom : vb - 20;
        // the island's rim along +x from the spot, and a shelf near the spot
        int rim = x;
        while (rim < x + 160 && io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING, rim, z) > end.getMinBuildHeight() + 2) rim++;
        int[] shelf = null;
        for (int dx = -20; dx <= 20 && shelf == null; dx++)
            for (int dz = -20; dz <= 20 && shelf == null; dz++) {
                TallTerrainDensity.hangingColumn(l, x + dx, z + dz, col);
                for (int s = 0; s < col.shelves; s++)
                    if (col.shelfTop[s] + 3 < col.bottom) {
                        shelf = new int[] {x + dx, (int) Math.floor(col.shelfTop[s]), z + dz};
                        break;
                    }
            }
        List<String> arrive = new ArrayList<>();
        arrive.add(END + "tp @s " + x + " " + (top + 40) + " " + z);
        sink.add(p + "arrive", arrive, 300, null);
        double mid = (vb + bottom) / 2;
        sink.add(p + "side", List.of(tp(x - 90.5, mid + 4, z + 30.5, x, mid, z)), 160, null);
        sink.add(p + "edge", List.of(tp(rim + 14.5, top + 3, z + 0.5, rim - 12, bottom, z)), 140, null);
        sink.add(p + "below", List.of(tp(x + 28.5, bottom - 22, z - 20.5, x, bottom + 10, z)), 140, null);
        sink.add(p + "low", List.of(tp(x - 60.5, bottom - 6, z - 40.5, x, vb - 6, z)), 140, null);
        if (shelf != null) {
            // standing on the ledge, looking out past the spire it juts from
            double dx = shelf[0] - x, dz = shelf[2] - z, len = Math.max(1, Math.hypot(dx, dz));
            double ox = shelf[0] + 0.5 + dx / len * 9, oz = shelf[2] + 0.5 + dz / len * 9;
            sink.add(p + "ledge", List.of(tp(ox - dz / len * 4, shelf[1] + 3.5, oz + dx / len * 4, shelf[0] - dx / len * 3, shelf[1] - 1, shelf[2] - dz / len * 3)), 120, null);
        }
    }

    /** The nearest hanging range under a broad island at its ordinary height (not one V1-J lifted): what most of them look like. */
    static int[] plainSpot(ClusterLattice l) {
        InvertedShelf.Column col = new InvertedShelf.Column();
        var c0 = l.cluster(0, 0);
        int e = l.settings().endScale();
        return PatchSearch.nearest(l, c0.centerX() * e, c0.centerZ() * e, EndZones.Zone.INVERTED, 60000, 60, (x, z) -> {
            double[] rad = {0};
            TallTerrainDensity.quartHeight(l, x, z, rad);
            TallTerrainDensity.hangingColumn(l, x, z, col);
            return rad[0] > 50 && col.strength > 0.55 && !TallTerrainDensity.liftedIn(l, x >> 4, z >> 4) && rimHangs(l, x, z);
        });
    }

    /** Whether the shelf still hangs where the island ends along +x, which is where {@link #place} puts the player. */
    private static boolean rimHangs(ClusterLattice l, int x, int z) {
        InvertedShelf.Column col = new InvertedShelf.Column();
        double last = 0;
        for (int rim = x; rim < x + 160; rim += 4) {
            TallTerrainDensity.hangingColumn(l, rim, z, col);
            if (!(TallTerrainDensity.quartHeight(l, rim, z, new double[1]) > io.github.rowena151.endoverhaul.config.InvertedShelfConfig.shape().rimF())) return last > 0.55;
            if (col.any()) last = col.strength;
            else if (rim > x) last = 0;
        }
        return false;
    }

    private static volatile boolean watching;

    /** Logs where the player is and how it does while a walking stop runs (a real client's physics). */
    private static void watch() {
        if (watching) return;
        watching = true;
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post e) -> {
            if (e.getEntity() instanceof net.minecraft.world.entity.player.Player p) EndOverhaul.LOGGER.info("TOUR walk: hurt {} by {} at {}, eye {} up", e.getNewDamage(),
                    e.getSource().type().msgId() + " " + e.getSource().getEntity(), p.position(), p.getEyeHeight());
        });
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.tick.PlayerTickEvent.Post e) -> {
            var p = e.getEntity();
            if (p.level().isClientSide || p.isSpectator() || p.tickCount % 10 != 0) return;
            EndOverhaul.LOGGER.info("TOUR walk: {} {} {} gravity {} health {} slow {} ground {} gliding {} pose {} speed {}", String.format("%.1f", p.getX()), String.format("%.1f", p.getY()),
                    String.format("%.1f", p.getZ()), String.format("%.3f", p.getGravity()), p.getHealth(),
                    p.hasEffect(net.minecraft.world.effect.MobEffects.SLOW_FALLING), p.onGround(),
                    p.isFallFlying(), p.getPose(), String.format("%.2f", p.getKnownMovement().length()));
        });
    }

    private static Runnable keys(boolean forward, boolean back, net.minecraft.client.CameraType view) {
        return () -> {
            watch();
            Minecraft.getInstance().execute(() -> {
                var o = Minecraft.getInstance().options;
                o.keyUp.setDown(forward);
                o.keyDown.setDown(back);
                o.setCameraType(view);
            });
        };
    }

    /** Played by a survival player: flipped under the island, then off its edge, left to bob there, and back in. */
    private static void walk(VisualPassTour.Sink sink, ServerLevel end, ClusterLattice l, int[] at) {
        var first = net.minecraft.client.CameraType.FIRST_PERSON;
        var third = net.minecraft.client.CameraType.THIRD_PERSON_BACK;
        sink.add("inv-walk-arrive", List.of("gamemode survival @s", "effect clear @s"), 80, () -> {
            keys(false, false, first).run();
            place(end, at[0], at[1], 0, 0);
        });
        sink.add("inv-walk-ceiling", List.of(), 40, () -> {
            keys(false, false, first).run();
            turn(end, 0, 5);
        });
        sink.add("inv-walk-along", List.of(), 40, () -> {
            keys(false, false, first).run();
            turn(end, 90, 15);
        });
        sink.add("inv-walk-third", List.of(), 40, keys(false, false, third));
        sink.add("inv-walk-on", List.of(), 60, keys(true, false, first));
        // on an Elytra: in from the void under the edge, drawn up, landed on the ceiling and stood up; then under it nose down and out
        sink.add("inv-glide-wings", List.of("gamemode survival @s", "item replace entity @s armor.chest with minecraft:elytra", "effect give @s instant_health 1 10"), 10, null);
        sink.add("inv-glide-in", List.of("effect clear @s"), 24, () -> {
            keys(false, false, first).run();
            launch(end, at[0], at[1], 40, -22, 90, 0);
        });
        sink.add("inv-glide-lift", List.of(), 24, keys(false, false, third));
        sink.add("inv-glide-land", List.of(), 80, keys(false, false, first));
        // crouch and let go on the ceiling: the box must follow both ways
        sink.add("inv-glide-crouch", List.of(), 30, () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.keyShift.setDown(true)));
        sink.add("inv-glide-stand", List.of(), 30, () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.keyShift.setDown(false)));
        sink.add("inv-glide-climb", List.of("effect clear @s"), 30, () -> {
            keys(false, false, third).run();
            launch(end, at[0], at[1], 12, -34, -90, -50);
        });
        sink.add("inv-glide-out", List.of(), 60, keys(false, false, first));
        sink.add("inv-glide-done", List.of("item replace entity @s armor.chest with minecraft:air", "gamemode spectator @s"), 10, keys(false, false, first));
        sink.add("inv-rim-top", List.of("gamemode survival @s", "effect clear @s", "effect give @s instant_health 1 10"), 60, () -> {
            keys(false, false, first).run();
            place(end, at[0], at[1], 1, 0);
        });
        sink.add("inv-rim-off", List.of(), 26, keys(true, false, first));
        sink.add("inv-rim-loop", List.of(), 200, keys(false, false, third));
        sink.add("inv-rim-in", List.of(), 80, keys(false, true, first));
        // past the edge at the top's height, hands off: the loop
        sink.add("inv-rim-bob", List.of("gamemode survival @s", "effect clear @s", "effect give @s instant_health 1 10"), 260, () -> {
            keys(false, false, third).run();
            place(end, at[0], at[1], 2, 2);
        });
        // a long drop into the field from high over the edge
        sink.add("inv-rim-drop", List.of("effect clear @s", "effect give @s instant_health 1 10"), 300, () -> {
            keys(false, false, first).run();
            place(end, at[0], at[1], 2, 60);
        });
        sink.add("inv-rim-done", List.of("gamemode spectator @s"), 10, keys(false, false, first));
    }

    /** Sets the player gliding {@code out} blocks past the island's edge along +x and {@code up} over its top, at a cruising speed. */
    private static void launch(ServerLevel end, int x0, int z0, int out, int up, float yaw, float pitch) {
        place(end, x0, z0, 2, up);
        var p = player(end);
        p.teleportTo(end, p.getX() + out - 4, p.getY(), p.getZ(), yaw, pitch);
        p.setOnGround(false);
        p.startFallFlying();
        p.setDeltaMovement(p.getLookAngle().scale(1.2));
        p.hurtMarked = true;
    }

    private static net.minecraft.server.level.ServerPlayer player(ServerLevel end) {
        return end.getServer().getPlayerList().getPlayers().get(0);
    }

    private static void turn(ServerLevel end, float yaw, float pitch) {
        var p = player(end);
        p.teleportTo(end, p.getX(), p.getY(), p.getZ(), yaw, pitch);
    }

    /** Puts the player under the plainest ceiling near (x0, z0) ({@code how} 0), on the island's edge along +x (1) or {@code up} over the void past it (2). */
    static void place(ServerLevel end, int x0, int z0, int how, int up) {
        var l = EndLattice.get(end.getServer());
        InvertedShelf.Column col = new InvertedShelf.Column();
        if (how == 0) {
            int x = x0;
            for (int dx = 0; dx < 24; dx++) {
                TallTerrainDensity.hangingColumn(l, x0 + dx, z0, col);
                if (col.any() && col.shelves == 0 && col.bottom >= col.base - 1) {
                    x = x0 + dx;
                    break;
                }
            }
            TallTerrainDensity.hangingColumn(l, x, z0, col);
            player(end).teleportTo(end, x + 0.5, Math.floor(col.bottom) - 8, z0 + 0.5, 90, 10);
            return;
        }
        int rim = x0, top = 60;
        while (rim < x0 + 200) {
            var ch = end.getChunk(rim >> 4, z0 >> 4);
            int h = ch.getHeight(Heightmap.Types.MOTION_BLOCKING, rim & 15, z0 & 15);
            if (h < 0) break;
            top = h;
            rim++;
        }
        if (how == 1) top = end.getChunk((rim - 3) >> 4, z0 >> 4).getHeight(Heightmap.Types.MOTION_BLOCKING, (rim - 3) & 15, z0 & 15);
        EndOverhaul.LOGGER.info("TOUR walk: edge at x {} top {}", rim, top);
        player(end).teleportTo(end, how == 1 ? rim - 2.5 : rim + 4.5, top + 1 + up, z0 + 0.5, how == 1 ? -90 : 90, 35);
    }

    private static String tp(double x, double y, double z, double fx, double fy, double fz) {
        return END + "tp @s " + x + " " + y + " " + z + " facing " + fx + " " + fy + " " + fz;
    }
}
