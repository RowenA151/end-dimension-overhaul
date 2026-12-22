package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.terrain.DeepLayer;
import io.github.rowena151.endoverhaul.under.HushedShoals;
import io.github.rowena151.endoverhaul.worldgen.EndBiomes;
import io.github.rowena151.endoverhaul.worldgen.ClusterIslandsDensity;
import io.github.rowena151.endoverhaul.worldgen.DeepLayerDensity;
import java.util.List;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.status.ChunkStatus;

/**
 * Screenshot stops for the reshaped deep layer (2026-12-21): a vista across the layer, a great shoal's terraced top, a
 * keel from below, a sea stack and a tether, and a shard. Places come
 * from the layer's own pure maths. Run with {@code scripts/tour.sh deepx} (or {@code deepx-<part>}; setup always runs).
 */
final class DeepLayerTour {
    private DeepLayerTour() {}

    private static MinecraftServer server;
    private static ServerLevel end;
    private static ClusterLattice lat;
    private static DeepLayer layer;

    static void stops(MinecraftServer srv, List<String> onlys, VisualPassTour.Sink sink) {
        server = srv;
        end = srv.getLevel(Level.END);
        lat = EndLattice.get(srv);
        layer = DeepLayerDensity.layer(lat);
        sink.add("deepx-go", List.of("gamerule sendCommandFeedback false", "gamerule doDaylightCycle false", "gamerule doMobSpawning false",
                "gamemode spectator @s", "time set noon", "weather clear", "effect clear @s minecraft:night_vision"), 40,
                () -> Minecraft.getInstance().execute(() -> {
                    Minecraft.getInstance().options.hideGui = true;
                    Minecraft.getInstance().options.setCameraType(CameraType.FIRST_PERSON);
                }));
        boolean all = onlys.stream().anyMatch(o -> o.equals("deepx"));
        for (String part : List.of("vista", "shoal", "spout", "keel", "stack", "shard", "rel", "nv")) {
            String p = "deepx-" + part;
            if (!all && onlys.stream().noneMatch(o -> o.startsWith(p) || p.startsWith(o))) continue;
            switch (part) {
                case "vista" -> vista(sink);
                case "shoal" -> shoal(sink);
                case "spout" -> spout(sink);
                case "keel" -> keel(sink);
                case "stack" -> stack(sink);
                case "shard" -> shard(sink);
                case "rel" -> reliquary(sink);
                case "nv" -> nightVision(sink);
                default -> {}
            }
        }
    }

    private static ServerPlayer player() {
        return server.getPlayerList().getPlayers().get(0);
    }

    private static void load(double x, double z, int r) {
        for (int cx = ((int) x - r) >> 4; cx <= ((int) x + r) >> 4; cx++)
            for (int cz = ((int) z - r) >> 4; cz <= ((int) z + r) >> 4; cz++) end.getChunk(cx, cz, ChunkStatus.FULL, true);
    }

    private static void eye(double x, double y, double z, double fx, double fy, double fz) {
        double dx = fx - x, dy = fy - y, dz = fz - z;
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)));
        player().teleportTo(end, x, y - 1.62, z, yaw, pitch);
        EndOverhaul.LOGGER.info("TOUR deepx eye {} {} {} looking at {} {} {}", (int) x, (int) y, (int) z, (int) fx, (int) fy, (int) fz);
    }

    // ---- finding places ----

    private static DeepLayer.Slab great, open, spouting;
    private static DeepLayer.Stack tether, free;
    private static DeepLayer.Shard shardAt;

    private static void find() {
        if (great != null || open != null) return;
        Cluster c0 = lat.cluster(0, 0);
        int e = lat.settings().endScale(), cell = layer.settings().cell();
        int ox = Math.floorDiv(c0.centerX() * e, cell), oz = Math.floorDiv(c0.centerZ() * e, cell);
        for (int r = 0; r < 60 && (great == null || open == null || spouting == null || shardAt == null); r++)
            for (int dx = -r; dx <= r; dx++)
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    DeepLayer.Slab sl = layer.slab(ox + dx, oz + dz);
                    boolean hushed = sl != null && HushedShoals.in(lat, (int) sl.x(), (int) sl.z());
                    // a running spout: one with living dragons above
                    if (spouting == null && sl != null && sl.spout() && !hushed && EndBiomes.potential(lat, sl.sx(), sl.sz()) > 0.6
                            && ClusterIslandsDensity.height(lat, sl.sx(), sl.sz()) <= 0) spouting = sl;
                    if (sl != null && !sl.spout() && !hushed && ClusterIslandsDensity.height(lat, (int) sl.x(), (int) sl.z()) <= 0) {
                        if (great == null && sl.great()) great = sl;
                        if (open == null && sl.r() >= 18) open = sl;
                    }
                    DeepLayer.Shard sh = layer.shard(ox + dx, oz + dz);
                    if (shardAt == null && sh != null && sh.r() >= 5) shardAt = sh;
                }
        if (great == null) great = open;
        int sc = layer.forms().stackCell();
        int sx = Math.floorDiv(c0.centerX() * e, sc), sz = Math.floorDiv(c0.centerZ() * e, sc);
        for (int r = 0; r < 80 && (tether == null || free == null); r++)
            for (int dx = -r; dx <= r; dx++)
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    DeepLayer.Stack st = layer.stack(sx + dx, sz + dz);
                    if (st == null || ClusterIslandsDensity.height(lat, (int) st.x(), (int) st.z()) > 0) continue;
                    if (tether == null && st.tether()) tether = st;
                    if (free == null && !st.tether() && st.top() > -40) free = st;
                }
        EndOverhaul.LOGGER.info("TOUR deepx great {} open {} tether {} free {} shard {}", great, open, tether, free, shardAt);
    }

    // ---- stops ----

    private static void vista(VisualPassTour.Sink sink) {
        sink.add("deepx-vista", List.of(), 420, () -> {
            find();
            DeepLayer.Slab s = open != null ? open : great;
            if (s == null) return;
            load(s.x(), s.z(), 120);
            // from out in the open, level with the shoals, looking across one toward the rest
            eye(s.x() + s.r() * 2.2, s.top() + 3, s.z() + s.r() * 1.2, s.x() - 40, s.top() - 10, s.z() - 25);
        });
        sink.add("deepx-vista-low", List.of(), 160, () -> {
            DeepLayer.Slab s = open != null ? open : great;
            if (s == null) return;
            int sea = io.github.rowena151.endoverhaul.fluid.VoidTearsBlock.SEA_LEVEL;
            eye(s.x() + s.r() * 2.2, sea + 6, s.z() + s.r() * 1.2, s.x(), s.top() - 8, s.z());
        });
    }

    private static void shoal(VisualPassTour.Sink sink) {
        sink.add("deepx-shoal", List.of(), 320, () -> {
            find();
            if (great == null) return;
            load(great.x(), great.z(), (int) great.r() * 2 + 32);
            eye(great.x() + great.r() * 1.3, great.top() + 14, great.z() + great.r() * 0.9, great.x(), great.top() - 2, great.z());
        });
        sink.add("deepx-shoal-top", List.of(), 140, () -> {
            if (great == null) return;
            eye(great.x() + great.r() * 0.5, great.top() + 3.2, great.z() + great.r() * 0.3, great.x() - great.r(), great.top(), great.z() - great.r() * 0.6);
        });
    }

    private static void spout(VisualPassTour.Sink sink) {
        sink.add("deepx-spout", List.of(), 320, () -> {
            find();
            if (spouting == null) return;
            load(spouting.sx(), spouting.sz(), (int) spouting.r() * 2 + 32);
            double top = layer.rimTop(spouting) + spouting.crown();
            eye(spouting.sx() + 24, top + 3, spouting.sz() + 16, spouting.sx() + 0.5, top - 4, spouting.sz() + 0.5);
        });
        sink.add("deepx-spout-crown", List.of(), 140, () -> {
            if (spouting == null) return;
            double top = layer.rimTop(spouting) + spouting.crown();
            eye(spouting.sx() + 8, top + 8, spouting.sz() + 4, spouting.sx() + 0.5, top, spouting.sz() + 0.5);
        });
        sink.add("deepx-spout-under", List.of(), 140, () -> {
            if (spouting == null) return;
            int sea = io.github.rowena151.endoverhaul.fluid.VoidTearsBlock.SEA_LEVEL;
            eye(spouting.sx() + spouting.r() * 1.5, sea + 6, spouting.sz() + spouting.r(), spouting.sx() + 0.5, spouting.top() - spouting.thick() - 4, spouting.sz() + 0.5);
        });
    }

    private static void keel(VisualPassTour.Sink sink) {
        sink.add("deepx-keel", List.of(), 220, () -> {
            find();
            if (great == null) return;
            load(great.x(), great.z(), (int) great.r() * 2 + 32);
            eye(great.x() + great.r() * 1.6, Math.max(great.top() - great.thick() - great.keel() - 6, io.github.rowena151.endoverhaul.fluid.VoidTearsBlock.SEA_LEVEL + 5), great.z() + great.r() * 0.4,
                    great.x(), great.top() - great.thick() - 2, great.z());
        });
        sink.add("deepx-keel-under", List.of(), 140, () -> {
            if (great == null) return;
            int sea = io.github.rowena151.endoverhaul.fluid.VoidTearsBlock.SEA_LEVEL;
            eye(great.x() + great.r() * 0.6, sea + 3, great.z() + great.r() * 0.6, great.x(), great.top() - great.thick() - 4, great.z());
        });
    }

    private static void stack(VisualPassTour.Sink sink) {
        sink.add("deepx-stack-tether", List.of(), 260, () -> {
            find();
            if (tether == null) return;
            load(tether.x(), tether.z(), 64);
            int sea = io.github.rowena151.endoverhaul.fluid.VoidTearsBlock.SEA_LEVEL;
            eye(tether.x() + 22, sea + 6, tether.z() + 14, tether.x(), (sea + tether.top()) / 2, tether.z());
        });
        sink.add("deepx-stack-free", List.of(), 260, () -> {
            if (free == null) return;
            load(free.x(), free.z(), 48);
            int sea = io.github.rowena151.endoverhaul.fluid.VoidTearsBlock.SEA_LEVEL;
            eye(free.x() + 16, free.top() + 3, free.z() + 11, free.x(), (sea + free.top()) / 2, free.z());
        });
    }

    private static void shard(VisualPassTour.Sink sink) {
        sink.add("deepx-shard", List.of(), 220, () -> {
            find();
            if (shardAt == null) return;
            load(shardAt.x(), shardAt.z(), 48);
            eye(shardAt.x() + shardAt.r() * 2.6, shardAt.top() - 2, shardAt.z() + shardAt.r() * 1.4, shardAt.x(), shardAt.top() - shardAt.point() * 0.5, shardAt.z());
        });
    }

    /** The Drowned Reliquary at the nearest Deep Breach's landing: from the catch pool through its door, inside, overhead, the dais. */
    private static void reliquary(VisualPassTour.Sink sink) {
        sink.add("deepx-rel-door", List.of(), 320, () -> {
            var s = io.github.rowena151.endoverhaul.gametest.DeepBreachSmoke.nearest(lat, 24);
            if (s == null) return;
            int[] c = io.github.rowena151.endoverhaul.under.DrownedReliquary.centre(s);
            int R = io.github.rowena151.endoverhaul.config.UnderConfig.reliquaryRadius();
            load(c[0], c[1], R + 24);
            double door = s.ph(), d = R + 9;
            eye(c[0] + 0.5 + Math.cos(door) * d, c[2] + 6, c[1] + 0.5 + Math.sin(door) * d, c[0] + 0.5, c[2] + 1, c[1] + 0.5);
        });
        sink.add("deepx-rel-inside", List.of(), 140, () -> {
            var s = io.github.rowena151.endoverhaul.gametest.DeepBreachSmoke.nearest(lat, 24);
            if (s == null) return;
            int[] c = io.github.rowena151.endoverhaul.under.DrownedReliquary.centre(s);
            int R = io.github.rowena151.endoverhaul.config.UnderConfig.reliquaryRadius();
            double door = s.ph(), d = R - 2;
            eye(c[0] + 0.5 + Math.cos(door) * d, c[2] + 3, c[1] + 0.5 + Math.sin(door) * d, c[0] + 0.5, c[2] + 1, c[1] + 0.5);
        });
        sink.add("deepx-rel-high", List.of(), 140, () -> {
            var s = io.github.rowena151.endoverhaul.gametest.DeepBreachSmoke.nearest(lat, 24);
            if (s == null) return;
            int[] c = io.github.rowena151.endoverhaul.under.DrownedReliquary.centre(s);
            int R = io.github.rowena151.endoverhaul.config.UnderConfig.reliquaryRadius();
            load(c[0], c[1], R + 24);
            double side = s.ph() + Math.PI / 2;
            // kept under the fog veil's lower face, which would wash the view out
            eye(c[0] + 0.5 + Math.cos(side) * R * 0.45, Math.min(c[2] + R + 6, io.github.rowena151.endoverhaul.config.UnderConfig.veilBottom() - 4), c[1] + 0.5 + Math.sin(side) * R * 0.45, c[0] + 0.5, c[2], c[1] + 0.5);
        });
        sink.add("deepx-rel-dais", List.of(), 140, () -> {
            var s = io.github.rowena151.endoverhaul.gametest.DeepBreachSmoke.nearest(lat, 24);
            if (s == null) return;
            var core = io.github.rowena151.endoverhaul.under.DrownedReliquary.core(s);
            double door = s.ph();
            eye(core.getX() + 0.5 + Math.cos(door) * 5, core.getY() + 2.5, core.getZ() + 0.5 + Math.sin(door) * 5, core.getX() + 0.5, core.getY() + 0.5,
                    core.getZ() + 0.5);
        });
    }

    private static void nightVision(VisualPassTour.Sink sink) {
        sink.add("deepx-nv-on", List.of("effect give @s minecraft:night_vision infinite 0 true"), 5, null);
        sink.add("deepx-nv-vista", List.of(), 160, () -> {
            DeepLayer.Slab s = open != null ? open : great;
            if (s == null) return;
            eye(s.x() + s.r() * 2.2, s.top() + 3, s.z() + s.r() * 1.2, s.x() - 40, s.top() - 10, s.z() - 25);
        });
        sink.add("deepx-nv-keel", List.of(), 140, () -> {
            if (great == null) return;
            eye(great.x() + great.r() * 1.6, great.top() - great.thick() - great.keel() - 6, great.z() + great.r() * 0.4, great.x(),
                    great.top() - great.thick() - 2, great.z());
        });
    }
}
