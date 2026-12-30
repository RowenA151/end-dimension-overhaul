package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.gametest.DeepLayerSmoke;
import io.github.rowena151.endoverhaul.terrain.Crag;
import io.github.rowena151.endoverhaul.terrain.DeepLayer;
import io.github.rowena151.endoverhaul.under.FallenCrags;
import io.github.rowena151.endoverhaul.under.HushedShoals;
import io.github.rowena151.endoverhaul.worldgen.EndBiomes;
import io.github.rowena151.endoverhaul.worldgen.ClusterIslandsDensity;
import io.github.rowena151.endoverhaul.worldgen.DeepLayerDensity;
import io.github.rowena151.endoverhaul.worldgen.HangingWatersSource;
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
        for (String part : List.of("vista", "shoal", "crag", "spout", "keel", "stack", "shard", "reef", "span", "hollow", "arch", "rel", "nv")) {
            String p = "deepx-" + part;
            if (!all && onlys.stream().noneMatch(o -> o.startsWith(p) || p.startsWith(o))) continue;
            switch (part) {
                case "vista" -> vista(sink);
                case "shoal" -> shoal(sink);
                case "crag" -> crags(sink);
                case "spout" -> spout(sink);
                case "keel" -> keel(sink);
                case "stack" -> stack(sink);
                case "shard" -> shard(sink);
                case "reef" -> reef(sink);
                case "span" -> spans(sink);
                case "hollow" -> hollows(sink);
                case "arch" -> arches(sink);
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

    /** The nearest bed of the tears' crystals to the first Eyrie: from its edge at eye height over the sea, from inside and from a shoal's height. */
    private static void reef(VisualPassTour.Sink sink) {
        int[][] bed = new int[1][];
        sink.add("deepx-reef-load", List.of(), 300, () -> {
            Cluster c0 = lat.cluster(0, 0);
            int e = lat.settings().endScale();
            bed[0] = io.github.rowena151.endoverhaul.worldgen.TearSpireFeature.nearestBed(end.registryAccess(), lat, c0.centerX() * e, c0.centerZ() * e, DeepLayerTour::bare);
            if (bed[0] == null) return;
            load(bed[0][0], bed[0][1], 96);
            eye(bed[0][0] + 60, -44, bed[0][1] + 20, bed[0][0], -50, bed[0][1]);
        });
        sink.add("deepx-reef", List.of(), 100, () -> { if (bed[0] != null) eye(bed[0][0] + 60, -44, bed[0][1] + 20, bed[0][0], -50, bed[0][1]); });
        sink.add("deepx-reef-in", List.of(), 100, () -> { if (bed[0] != null) eye(bed[0][0] + 14, -52, bed[0][1] - 10, bed[0][0] - 10, -48, bed[0][1] + 8); });
        sink.add("deepx-reef-high", List.of(), 100, () -> { if (bed[0] != null) eye(bed[0][0] - 50, -20, bed[0][1] - 40, bed[0][0], -52, bed[0][1]); });
    }

    /** The spans nearest the first Eyrie, two broken ones and a whole one: from the side, from its root at eye height, and from under it. */
    private static void spans(VisualPassTour.Sink sink) {
        DeepLayer.Span[] at = new DeepLayer.Span[3];
        for (int k = 0; k < at.length; k++) {
            int n = k;
            String name = "deepx-span-" + (k == 2 ? "whole" : "broken" + (k + 1));
            sink.add(name, List.of(), 320, () -> {
                if (at[0] == null) findSpans(at);
                if (at[n] == null) return;
                double[] m = along(at[n], at[n].len() / 2, at[n].len() * 0.6 + 14);
                load(m[0], m[1], (int) at[n].len() + 40);
                eye(m[0], at[n].top(at[n].len() / 2) + 7, m[1], along(at[n], at[n].len() / 2, 0)[0], at[n].top(at[n].len() / 2), along(at[n], at[n].len() / 2, 0)[1]);
            });
            sink.add(name + "-on", List.of(), 100, () -> {
                if (at[n] == null) return;
                double[] a = along(at[n], 1, 0), b = along(at[n], at[n].len() / 2, 0);
                eye(a[0], at[n].top(1) + 2.6, a[1], b[0], at[n].top(at[n].len() / 2), b[1]);
            });
            sink.add(name + "-under", List.of(), 100, () -> {
                if (at[n] == null) return;
                double[] a = along(at[n], at[n].len() * 0.15, -18), b = along(at[n], at[n].len() * 0.6, 0);
                eye(a[0], layer.forms().seaLevel() + 5, a[1], b[0], at[n].top(at[n].len() * 0.6) - 2, b[1]);
            });
        }
    }

    /** The two arches between sea stacks nearest the first Eyrie: from the side over the sea, and from under the first stack looking through. */
    private static void arches(VisualPassTour.Sink sink) {
        DeepLayer.Span[] at = new DeepLayer.Span[2];
        for (int k = 0; k < at.length; k++) {
            int n = k;
            sink.add("deepx-arch" + (k + 1), List.of(), 320, () -> {
                if (at[0] == null) findArches(at);
                if (at[n] == null) return;
                double[] m = along(at[n], at[n].len() / 2, at[n].len() * 0.7 + 12), c = at[n].at(at[n].len() / 2);
                load(m[0], m[1], (int) at[n].len() + 48);
                eye(m[0], layer.forms().seaLevel() + 7, m[1], c[0], at[n].top(at[n].len() / 2) - 6, c[1]);
            });
            sink.add("deepx-arch" + (k + 1) + "-high", List.of(), 100, () -> {
                if (at[n] == null) return;
                double[] m = along(at[n], -8, -22), c = at[n].at(at[n].len() / 2);
                eye(m[0], at[n].top(at[n].len() / 2) + 9, m[1], c[0], at[n].top(at[n].len() / 2) - 2, c[1]);
            });
        }
    }

    private static void findArches(DeepLayer.Span[] at) {
        Cluster c0 = lat.cluster(0, 0);
        int e = lat.settings().endScale(), cell = layer.forms().stackCell(), ox = Math.floorDiv(c0.centerX() * e, cell), oz = Math.floorDiv(c0.centerZ() * e, cell), n = 0;
        for (int r = 0; r < 90; r++)
            for (int dx = -r; dx <= r; dx++)
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    for (DeepLayer.Span sp : layer.arches(ox + dx, oz + dz)) {
                        at[n++] = sp;
                        EndOverhaul.LOGGER.info("TOUR deepx arch {}", sp);
                        if (n == at.length) return;
                    }
                }
    }

    /** The two hollows nearest the first Eyrie: the cleft from above, from inside it, the chamber, and back out of it. */
    private static void hollows(VisualPassTour.Sink sink) {
        DeepLayer.Hollow[] at = new DeepLayer.Hollow[2];
        for (int k = 0; k < at.length; k++) {
            int n = k;
            String name = "deepx-hollow" + (k + 1);
            sink.add(name + "-cleft", List.of(), 320, () -> {
                if (at[0] == null) findHollows(at);
                DeepLayer.Hollow h = at[n];
                if (h == null) return;
                load(h.x(), h.z(), 64);
                double q = h.out() + 9;
                eye(h.x() + h.dx() * q - h.dz() * 5, h.floor() + h.height() + 11, h.z() + h.dz() * q + h.dx() * 5, h.x() + h.dx() * h.out() * 0.7, h.floor() + h.height(), h.z() + h.dz() * h.out() * 0.7);
            });
            sink.add(name + "-down", List.of(), 100, () -> {
                DeepLayer.Hollow h = at[n];
                if (h == null) return;
                double q = h.r() * 0.6 + (h.height() + 1) / layer.forms().hollowSlope();
                eye(h.x() + h.dx() * q, h.floor() + h.height() + 2.8, h.z() + h.dz() * q, h.x(), h.floor() + 1, h.z());
            });
            sink.add(name + "-in", List.of(), 100, () -> {
                DeepLayer.Hollow h = at[n];
                if (h == null) return;
                eye(h.x() + h.dx() * h.r() * 0.7, h.floor() + 2.6, h.z() + h.dz() * h.r() * 0.7, h.x(), h.floor() + 1.5, h.z());
            });
            sink.add(name + "-out", List.of(), 100, () -> {
                DeepLayer.Hollow h = at[n];
                if (h == null) return;
                eye(h.x() - h.dx() * h.r() * 0.5, h.floor() + 2.6, h.z() - h.dz() * h.r() * 0.5, h.x() + h.dx() * h.r(), h.floor() + 3, h.z() + h.dz() * h.r());
            });
        }
    }

    private static void findHollows(DeepLayer.Hollow[] at) {
        Cluster c0 = lat.cluster(0, 0);
        int e = lat.settings().endScale(), cell = layer.settings().cell(), ox = Math.floorDiv(c0.centerX() * e, cell), oz = Math.floorDiv(c0.centerZ() * e, cell), n = 0;
        for (int r = 0; r < 80; r++)
            for (int dx = -r; dx <= r; dx++)
                for (int dz = -r; dz <= r; dz++) {
                    DeepLayer.Hollow h = Math.max(Math.abs(dx), Math.abs(dz)) == r ? layer.hollow(ox + dx, oz + dz) : null;
                    if (h == null || HushedShoals.in(lat, (int) h.x(), (int) h.z())) continue;
                    at[n++] = h;
                    EndOverhaul.LOGGER.info("TOUR deepx hollow {}", h);
                    if (n == at.length) return;
                }
    }

    /** The spot {@code s} blocks along a span and {@code side} blocks off its middle line, as {x, z}. */
    private static double[] along(DeepLayer.Span sp, double s, double side) {
        double a = sp.side(s) + side;
        return new double[] {sp.x() + sp.dx() * s - sp.dz() * a, sp.z() + sp.dz() * s + sp.dx() * a};
    }

    private static void findSpans(DeepLayer.Span[] at) {
        Cluster c0 = lat.cluster(0, 0);
        int e = lat.settings().endScale(), cell = layer.settings().cell(), ox = Math.floorDiv(c0.centerX() * e, cell), oz = Math.floorDiv(c0.centerZ() * e, cell);
        for (int r = 0; r < 60; r++)
            for (int dx = -r; dx <= r; dx++)
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    for (DeepLayer.Span sp : layer.spansFrom(ox + dx, oz + dz)) {
                        double[] m = along(sp, sp.len() / 2, 0);
                        if (ClusterIslandsDensity.height(lat, (int) m[0], (int) m[1]) > 0) continue;
                        int k = !sp.broken() ? 2 : at[0] == null ? 0 : 1;
                        if (at[k] == null) at[k] = sp;
                    }
                    if (at[0] != null && at[1] != null && at[2] != null) return;
                }
    }

    /** Whether nothing of the deep layer hangs over the sea within 40 blocks, so the whole bed is in sight. */
    private static boolean bare(int x, int z) {
        for (int dx = -40; dx <= 40; dx += 10)
            for (int dz = -40; dz <= 40; dz += 10) {
                DeepLayer.Column col = new DeepLayer.Column();
                layer.column(x + dx, z + dz, col);
                if (col.n > 0 || ClusterIslandsDensity.height(lat, x + dx, z + dz) > 0) return false;
            }
        return true;
    }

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

    /** One fallen crag of each kind: from its side, from up its furrow, and from standing height at its foot. */
    private static void crags(VisualPassTour.Sink sink) {
        for (Crag.Kind kind : Crag.Kind.values()) {
            FallenCrags.Site[] at = new FallenCrags.Site[1];
            String name = "deepx-crag-" + kind.name().toLowerCase(java.util.Locale.ROOT);
            sink.add(name, List.of(), 420, () -> {
                at[0] = DeepLayerSmoke.nearestCrag(lat, kind, 1500);
                // rather a big one in the dry, where all of it shows
                Cluster c0 = lat.cluster(0, 0);
                int e = lat.settings().endScale();
                for (FallenCrags.Site s : FallenCrags.in(lat, c0.centerX() * e - 1500, c0.centerZ() * e - 1500, c0.centerX() * e + 1500, c0.centerZ() * e + 1500)) {
                    boolean dry = s.crag().kind() == kind && s.crag().r() > 5.4;
                    for (int k = 0; k < 8 && dry; k++)
                        dry = !HangingWatersSource.wet(lat, (int) (s.crag().x() + Math.cos(k * Math.PI / 4) * 24), (int) (s.crag().z() + Math.sin(k * Math.PI / 4) * 24));
                    if (!dry) continue;
                    at[0] = s;
                    break;
                }
                if (at[0] == null) return;
                load(at[0].crag().x(), at[0].crag().z(), 96);
                crag(at[0], 1.6, 3.2, 8);
            });
            sink.add(name + "-furrow", List.of(), 160, () -> crag(at[0], -4.2, 1.6, 8));
            sink.add(name + "-foot", List.of(), 160, () -> crag(at[0], 2.6, -0.9, 3.4));
        }
    }

    /** Looks at a crag from {@code along} its way and {@code side} of it, in its radii, {@code up} blocks over the ground. */
    private static void crag(FallenCrags.Site s, double along, double side, double up) {
        if (s == null) return;
        Crag c = s.crag();
        eye(c.x() + (c.dirX() * along - c.dirZ() * side) * c.r(), s.y() + up, c.z() + (c.dirZ() * along + c.dirX() * side) * c.r(), c.x(), s.y() + 2.5, c.z());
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

    /** The nearest Drowned Reliquary, room by room, the way someone walks it: {from u, y, v, to u, y, v} of its plan. */
    private static void reliquary(VisualPassTour.Sink sink) {
        relStop(sink, "pool", 320, p -> new double[] {1, p.sink() + 2.6, -9, 0, 2, 12});
        relStop(sink, "side", 80, p -> new double[] {-34, 17, -4, 0, 3, p.hall() - 8});
        relStop(sink, "end", 80, p -> new double[] {0, 4.6, -1, 0, 2.4, 14});
        relStop(sink, "new", 80, p -> new double[] {1.4, 2.6, 6, -3, 2.4, 13});
        relStop(sink, "carvers", 80, p -> new double[] {7.4, 3.4, p.carvers() + 1.5, 11, 1.6, p.carvers() + 8});
        relStop(sink, "carvers2", 80, p -> new double[] {7.4, 3.6, p.carvers() + 8, 10.5, 1, p.carvers() + 1});
        relStop(sink, "old", 80, p -> new double[] {-1, 2.6, p.bays() * 4 - 10, 3, 2.6, p.bays() * 4 - 2});
        relStop(sink, "hall", 80, p -> new double[] {0, 2.8, p.hall() - p.r() - 1, 0, 4, p.hall()});
        relStop(sink, "hallhigh", 80, p -> new double[] {7, 8, p.hall() - 6, -2, 1, p.hall() + 2});
        relStop(sink, "elder", 80, p -> new double[] {-2, 2.8, p.hall() - 1, -8, 3.4, p.hall() - 8});
        relStop(sink, "vault", 80, p -> new double[] {0.5, 3, p.hall() + 6, 0, 2.6, p.hall() + p.r() + 3});
        relStop(sink, "last", 80, p -> new double[] {p.last() + 5, 1.2, p.hall(), p.last() - 2, -1, p.hall()});
        relStop(sink, "door", 80, p -> new double[] {p.r() + 4, 3, p.hall() + 1, p.r() + 14, 6, p.hall()});
        relStop(sink, "nowhere", 80, p -> new double[] {p.r() + 30, 12, p.hall() + 16, p.r() + 2, 2, p.hall() - 2});
        relStop(sink, "under", 80, p -> new double[] {-32, -12, p.hall() + 26, 0, -5, p.hall() - 6});
        relStop(sink, "above", 80, p -> new double[] {-24, 19, p.hall() - 16, -4, 2, p.hall() - 2});
        for (var g : io.github.rowena151.endoverhaul.under.ReliquaryPlan.Ground.values()) {
            String n = g.name().toLowerCase(java.util.Locale.ROOT);
            relStop(sink, "floor-" + n, 260, g, p -> new double[] {7, 8, p.hall() - 6, -2, 0, p.hall() + 2});
            relStop(sink, "floor-" + n + "-door", 60, g, p -> new double[] {0, 2.8, p.hall() - p.r() - 1, 0, 1, p.hall()});
        }
    }

    private static void relStop(VisualPassTour.Sink sink, String name, int wait, java.util.function.Function<io.github.rowena151.endoverhaul.under.ReliquaryPlan, double[]> view) {
        relStop(sink, name, wait, null, view);
    }

    private static void relStop(VisualPassTour.Sink sink, String name, int wait, io.github.rowena151.endoverhaul.under.ReliquaryPlan.Ground ground, java.util.function.Function<io.github.rowena151.endoverhaul.under.ReliquaryPlan, double[]> view) {
        sink.add("deepx-rel-" + name, List.of(), wait, () -> {
            var s = io.github.rowena151.endoverhaul.gametest.DeepBreachSmoke.nearest(lat, 24, q -> io.github.rowena151.endoverhaul.under.DrownedReliquary.at(q) && (ground == null || io.github.rowena151.endoverhaul.under.DrownedReliquary.plan(q).ground() == ground));
            if (s == null) return;
            var p = io.github.rowena151.endoverhaul.under.DrownedReliquary.plan(s);
            if (name.equals("pool") || name.startsWith("floor")) load(p.wx(0, p.hall()), p.wz(0, p.hall()), 72);
            double[] e = view.apply(p);
            eye(across(p, e[0], e[2], true), p.floor() + e[1], across(p, e[0], e[2], false), across(p, e[3], e[5], true), p.floor() + e[4], across(p, e[3], e[5], false));
        });
    }

    /** The world x or z of a point of the plan's frame, in the middle of its block. */
    private static double across(io.github.rowena151.endoverhaul.under.ReliquaryPlan p, double u, double v, boolean x) {
        int o = x ? p.wx(0, 0) : p.wz(0, 0), du = (x ? p.wx(1, 0) : p.wz(1, 0)) - o, dv = (x ? p.wx(0, 1) : p.wz(0, 1)) - o;
        return o + 0.5 + du * u + dv * v;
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
