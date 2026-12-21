package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.SkyConfig;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.skylayer.SkyLayout;
import io.github.rowena151.endoverhaul.skylayer.SkyShapes;
import java.util.List;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.status.ChunkStatus;

/**
 * Screenshot stops for the sky layer (docs/22): the High Roost from out in its sky, the Elder Perch and Old Bones,
 * Stormglass on a rim, a Halo and its Fixed Star, a Wyrm Cradle brood rock, a Shoals islet, and the Starveil from below,
 * inside and above. Places come from the layer's own pure maths. Run with {@code scripts/tour.sh skyx} (or
 * {@code skyx-<part>}; setup always runs).
 */
final class SkyLayerTour {
    private SkyLayerTour() {}

    private static MinecraftServer server;
    private static ServerLevel end;
    private static ClusterLattice lat;
    private static SkyLayout.Params p;

    static void stops(MinecraftServer srv, List<String> onlys, VisualPassTour.Sink sink) {
        server = srv;
        end = srv.getLevel(Level.END);
        lat = EndLattice.get(srv);
        p = SkyConfig.layout();
        sink.add("skyx-go", List.of("gamerule sendCommandFeedback false", "gamerule doDaylightCycle false", "gamerule doMobSpawning false",
                "gamemode spectator @s", "time set noon", "weather clear", "effect clear @s minecraft:night_vision"), 40,
                () -> Minecraft.getInstance().execute(() -> {
                    Minecraft.getInstance().options.hideGui = true;
                    Minecraft.getInstance().options.setCameraType(CameraType.FIRST_PERSON);
                }));
        boolean all = onlys.stream().anyMatch(o -> o.equals("skyx"));
        for (String part : List.of("roost", "perch", "glass", "halo", "cradle", "shoal", "veil")) {
            String n = "skyx-" + part;
            if (!all && onlys.stream().noneMatch(o -> o.startsWith(n) || n.startsWith(o))) continue;
            switch (part) {
                case "roost" -> roost(sink);
                case "perch" -> perch(sink);
                case "glass" -> glass(sink);
                case "halo" -> halo(sink);
                case "cradle" -> cradle(sink);
                case "shoal" -> shoal(sink);
                case "veil" -> veil(sink);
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
        EndOverhaul.LOGGER.info("TOUR skyx eye {} {} {} looking at {} {} {}", (int) x, (int) y, (int) z, (int) fx, (int) fy, (int) fz);
    }

    private static SkyLayout.Roost roost() {
        return SkyLayout.roost(lat, p, lat.cluster(0, 0));
    }

    private static SkyLayout.Crag mainCrag() {
        return roost().crags().get(0);
    }

    // ---- stops ----

    private static void roost(VisualPassTour.Sink sink) {
        sink.add("skyx-roost", List.of(), 520, () -> {
            SkyLayout.Roost r = roost();
            load(r.x(), r.z(), r.radius() + 32);
            SkyLayout.Crag m = mainCrag();
            // from out past the main crag, a little above it, looking back across the Roost
            double a = Math.atan2(m.z() - r.z(), m.x() - r.x());
            eye(m.x() + Math.cos(a) * 90, m.top() + 30, m.z() + Math.sin(a) * 90, r.x(), m.top() - 20, r.z());
        });
        sink.add("skyx-roost-low", List.of(), 140, () -> {
            SkyLayout.Roost r = roost();
            SkyLayout.Crag m = mainCrag();
            double a = Math.atan2(m.z() - r.z(), m.x() - r.x()) + 0.9;
            eye(m.x() + Math.cos(a) * 70, m.top() - 30, m.z() + Math.sin(a) * 70, m.x(), m.top() - 10, m.z());
        });
    }

    private static void perch(VisualPassTour.Sink sink) {
        sink.add("skyx-perch", List.of(), 260, () -> {
            SkyLayout.Crag m = mainCrag();
            int[] n = roost().nest();
            load(m.x(), m.z(), 48);
            eye(m.x() + m.radius() * 1.3, m.top() + 12, m.z() - m.radius() * 1.1, n[0], m.top() + 12, n[2]);
        });
        sink.add("skyx-nest", List.of(), 120, () -> {
            int[] n = roost().nest();
            eye(n[0] + 9, n[1] + 7, n[2] + 6, n[0], n[1], n[2]);
        });
    }

    private static void glass(VisualPassTour.Sink sink) {
        sink.add("skyx-glass", List.of(), 220, () -> {
            SkyLayout.Roost r = roost();
            SkyLayout.Crag g = r.crags().size() > 1 ? r.crags().get(1) : mainCrag();
            load(g.x(), g.z(), 32);
            // the windward rim, from just over the crag's middle
            double wx = g.x() + Math.cos(r.wind()) * g.radius() * 0.8, wz = g.z() + Math.sin(r.wind()) * g.radius() * 0.8;
            eye(g.x() - Math.cos(r.wind()) * 4, g.top() + 5, g.z() - Math.sin(r.wind()) * 4, wx, g.top() + 1, wz);
        });
    }

    private static SkyLayout.Halo nearHalo() {
        Cluster c = lat.cluster(0, 0);
        int e = lat.settings().endScale();
        int ci = Math.floorDiv(c.centerX() * e, p.haloCell()), cj = Math.floorDiv(c.centerZ() * e, p.haloCell());
        for (int r = 1; r <= 10; r++)
            for (int i = ci - r; i <= ci + r; i++)
                for (int j = cj - r; j <= cj + r; j++) {
                    SkyLayout.Halo h = SkyLayout.halo(lat, p, i, j);
                    if (h != null) return h;
                }
        return null;
    }

    private static void halo(VisualPassTour.Sink sink) {
        sink.add("skyx-halo", List.of(), 360, () -> {
            SkyLayout.Halo h = nearHalo();
            if (h == null) return;
            load(h.x(), h.z(), 64);
            eye(h.x() + 58, h.y() + 22, h.z() + 40, h.x(), h.y(), h.z());
        });
        sink.add("skyx-star", List.of(), 120, () -> {
            SkyLayout.Halo h = nearHalo();
            if (h == null) return;
            int[] s = SkyShapes.fixedStar(h);
            int[] land = SkyLayout.haloLanding(h);
            eye(land[0] + (h.x() - land[0]) * 0.55, land[1] + 3.5, land[2] + (h.z() - land[2]) * 0.55, s[0], s[1], s[2]);
        });
    }

    private static SkyLayout.Rock find(boolean cradle) {
        Cluster c = lat.cluster(0, 0);
        int e = lat.settings().endScale();
        int x0 = c.centerX() * e + SkyLayout.roostRadius(lat, p, c) + (cradle ? 300 : 900), z0 = c.centerZ() * e;
        if (!cradle) {
            // out past the domain for the Shoals' islets with a crystal
            x0 = c.centerX() * e + (int) (c.domainRadius() * e * 1.2);
        }
        int cell = cradle ? p.cradleCell() : p.shoalCell();
        int ci = Math.floorDiv(x0, cell), cj = Math.floorDiv(z0, cell);
        for (int r = 0; r < 40; r++)
            for (int i = ci - r; i <= ci + r; i++)
                for (int j = cj - r; j <= cj + r; j++) {
                    if (Math.max(Math.abs(i - ci), Math.abs(j - cj)) != r) continue;
                    SkyLayout.Rock k = cradle ? SkyLayout.cradleRock(lat, p, i, j) : SkyLayout.shoal(lat, p, i, j);
                    if (k != null && (cradle ? k.extra() >= 2 : k.extra() > 0 && k.radius() >= 5)) return k;
                }
        return null;
    }

    private static void cradle(VisualPassTour.Sink sink) {
        sink.add("skyx-cradle", List.of(), 220, () -> {
            SkyLayout.Rock k = find(true);
            if (k == null) return;
            load(k.x(), k.z(), 32);
            eye(k.x() + k.radius() + 8, k.top() + 5, k.z() + k.radius() + 5, k.x(), k.top() - 2, k.z());
        });
    }

    private static void shoal(VisualPassTour.Sink sink) {
        sink.add("skyx-shoal", List.of(), 220, () -> {
            SkyLayout.Rock k = find(false);
            if (k == null) return;
            load(k.x(), k.z(), 32);
            eye(k.x() + k.radius() + 10, k.top() + 3, k.z() + k.radius() + 6, k.x(), k.top() - 3, k.z());
        });
    }

    private static void veil(VisualPassTour.Sink sink) {
        sink.add("skyx-veil-below", List.of(), 260, () -> {
            SkyLayout.Roost r = roost();
            SkyLayout.Crag m = mainCrag();
            load(m.x(), m.z(), 96);
            // from a satellite island's height under the main crag, looking up at where it hangs: the veil hides it
            eye(m.x() + 60, 120, m.z() + 40, m.x(), m.top(), m.z());
        });
        sink.add("skyx-veil-band", List.of(), 120, () -> {
            SkyLayout.Crag m = mainCrag();
            eye(m.x() + 50, SkyConfig.veilY(), m.z() + 30, m.x(), SkyConfig.veilY() + 10, m.z());
        });
        sink.add("skyx-veil-above", List.of(), 160, () -> {
            SkyLayout.Crag m = mainCrag();
            eye(m.x() + 80, m.top() - 6, m.z() + 50, m.x() - 40, 100, m.z() - 30);
        });
    }
}
