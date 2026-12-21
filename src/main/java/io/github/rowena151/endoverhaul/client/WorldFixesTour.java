package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.terrain.CaveSites;
import io.github.rowena151.endoverhaul.under.UnderBiomes;
import io.github.rowena151.endoverhaul.worldgen.CaveBiomeDensity;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.status.ChunkStatus;

/**
 * Dev-only stops for the world fixes (Dec 21): the nearest Lantern Hollow's roosts and garden, the nearest Heart
 * Hollow's cradle seen from the chamber floor, and the spawn Eyrie's crystal towers from 100+ blocks by day and by
 * night. Run with {@code scripts/tour.sh wfx}.
 */
final class WorldFixesTour {
    private WorldFixesTour() {}

    private static final String END = "execute in minecraft:the_end run ";

    static void stops(MinecraftServer server, VisualPassTour.Sink sink) {
        ServerLevel end = server.getLevel(Level.END);
        ClusterLattice l = EndLattice.get(server);
        int e = l.settings().endScale();
        Cluster c0 = l.cluster(0, 0);
        sink.add("wfx-go", List.of("gamerule sendCommandFeedback false", "gamerule doDaylightCycle false", "gamemode spectator @s",
                "time set noon", "effect clear @s"), 40, () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = true));
        CaveSites sites = CaveBiomeDensity.sites(l);
        CaveSites.Site lantern = nearest(sites, UnderBiomes.LANTERN_HOLLOW, c0, e), heart = nearest(sites, UnderBiomes.HEART_HOLLOW, c0, e);
        EndOverhaul.LOGGER.info("TOUR world fixes: lantern {}, heart {}", lantern, heart);
        if (lantern != null) {
            load(end, lantern);
            double[] a = CaveSites.axis(lantern, lantern.floor() + 2);
            double r = Math.min(lantern.rx(), lantern.rz()) * 0.8;
            // from the wall, high: the garden spread over the floor and the roosts hanging round
            sink.add("wfx-lantern-garden", List.of("time set midnight", tp(a[0] - r, lantern.floor() + 9, a[1] - r * 0.4, a[0], lantern.floor(), a[1])), 200, null);
            // from the floor looking up at the roof
            sink.add("wfx-lantern-roosts", List.of(tp(a[0] + 2.5, lantern.floor() + 2, a[1] + 2.5, a[0] - r * 0.6, lantern.top() - 2, a[1] - r * 0.3)), 160, null);
        }
        if (heart != null) {
            load(end, heart);
            var cradle = io.github.rowena151.endoverhaul.under.HeartHollows.cradle(heart);
            int mid = cradle.getY();
            double[] a = {cradle.getX(), cradle.getZ()};
            double r = Math.min(heart.rx(), heart.rz()) * 0.75;
            // from the chamber floor, as a player walking in would see it: the first open floor 11-14 blocks out from the
            // trunk (two blocks of air over solid ground, at the floor's level), looking at the Heart
            double fx = a[0] + r * 0.7, fz = a[1] + r * 0.3;
            int ground = heart.floor();
            var at = new net.minecraft.core.BlockPos.MutableBlockPos();
            search:
            for (int d = 11; d <= 14; d++)
                for (int i = 0; i < 16; i++) {
                    double t = i * Math.PI / 8;
                    int x = (int) Math.floor(a[0] + 0.5 + Math.cos(t) * d), z = (int) Math.floor(a[1] + 0.5 + Math.sin(t) * d);
                    for (int y = heart.floor() - 2; y <= heart.floor() + 3; y++)
                        if (!end.getBlockState(at.set(x, y - 1, z)).isAir() && end.getBlockState(at.set(x, y, z)).isAir()
                                && end.getBlockState(at.set(x, y + 1, z)).isAir() && end.getBlockState(at.set(x, y + 2, z)).isAir()) {
                            fx = x + 0.5;
                            fz = z + 0.5;
                            ground = y;
                            break search;
                        }
                }
            EndOverhaul.LOGGER.info("TOUR heart floor view from {} {} {} (cradle {})", fx, ground, fz, cradle);
            sink.add("wfx-heart-floor", List.of(tp(fx, ground + 1.62, fz, a[0] + 0.5, mid + 0.4, a[1] + 0.5)), 200, null);
            // square on through one of the basket's windows (the ribs stand at its corners)
            sink.add("wfx-heart-close", List.of(tp(a[0] + 6.5, mid + 1.2, a[1] + 0.5, a[0] + 0.5, mid + 0.4, a[1] + 0.5)), 120, null);
        }
        int ex = c0.centerX() * e, ez = c0.centerZ() * e;
        sink.add("wfx-towers-noon", List.of("time set noon", tp(ex - 110.5, 120, ez - 60.5, ex, 95, ez)), 300, null);
        sink.add("wfx-towers-night", List.of("time set midnight", tp(ex - 110.5, 120, ez - 60.5, ex, 95, ez)), 120, null);
        sink.add("wfx-towers-far", List.of(tp(ex + 150.5, 110, ez + 40.5, ex, 95, ez)), 200, null);
        sink.add("wfx-done", List.of("time set noon", "gamerule doDaylightCycle true"), 10, null);
    }

    private static CaveSites.Site nearest(CaveSites sites, String kind, Cluster c0, int e) {
        int k = CaveBiomeDensity.kindIndex(sites, kind);
        if (k < 0) return null;
        int cell = sites.kinds().get(k).cell();
        int ox = Math.floorDiv(c0.centerX() * e, cell), oz = Math.floorDiv(c0.centerZ() * e, cell);
        for (int r = 0; r < 48; r++)
            for (int dx = -r; dx <= r; dx++)
                for (int dz = -r; dz <= r; dz++)
                    if (Math.max(Math.abs(dx), Math.abs(dz)) == r) {
                        CaveSites.Site s = sites.site(k, ox + dx, oz + dz);
                        if (s != null) return s;
                    }
        return null;
    }

    private static void load(ServerLevel end, CaveSites.Site s) {
        for (int cx = (s.x() - 32) >> 4; cx <= (s.x() + 32) >> 4; cx++)
            for (int cz = (s.z() - 32) >> 4; cz <= (s.z() + 32) >> 4; cz++) end.getChunk(cx, cz, ChunkStatus.FULL, true);
    }

    private static String tp(double x, double y, double z, double fx, double fy, double fz) {
        return END + "tp @s " + x + " " + y + " " + z + " facing " + fx + " " + fy + " " + fz;
    }
}
