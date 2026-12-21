package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.gametest.DeepBreachSmoke;
import io.github.rowena151.endoverhaul.gametest.InvertedShelfSmoke;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.terrain.CaveSites;
import io.github.rowena151.endoverhaul.terrain.DeepLayer;
import io.github.rowena151.endoverhaul.under.HeartHollows;
import io.github.rowena151.endoverhaul.under.UnderBiomes;
import io.github.rowena151.endoverhaul.worldgen.CaveBiomeDensity;
import io.github.rowena151.endoverhaul.worldgen.ClusterIslandsDensity;
import io.github.rowena151.endoverhaul.worldgen.DeepLayerDensity;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Gallery (2026-12-21), section "underground": the deep layer and tear sea, the Inverted Shelf, the five cave biomes,
 * seam mouths and caches, the gravity set and the underground mobs and blocks. Every place is found on the server from
 * the generators' own pure lookups (cave sites, deep slabs, the Shelf's spot) and the generated blocks. Run with
 * {@code scripts/tour.sh gal-under} (or a narrower {@code gal-under-<part>} prefix; the setup stop always runs).
 */
final class GalleryTourUnderground {
    private GalleryTourUnderground() {}

    private static MinecraftServer server;
    private static ServerLevel end;
    private static ClusterLattice lat;

    static void stops(MinecraftServer srv, List<String> onlys, VisualPassTour.Sink sink) {
        server = srv;
        end = srv.getLevel(Level.END);
        lat = EndLattice.get(srv);
        sink.add("gal-under-go", List.of("gamerule sendCommandFeedback false", "gamerule doDaylightCycle false", "gamerule doMobSpawning false",
                "gamemode spectator @s", "time set noon", "weather clear", "1".equals(System.getenv("GAL_NV")) ? "effect give @s minecraft:night_vision infinite 0 true" : "effect clear @s minecraft:night_vision"), 40,
                () -> Minecraft.getInstance().execute(() -> {
                    Minecraft.getInstance().options.hideGui = true;
                    Minecraft.getInstance().options.setCameraType(CameraType.FIRST_PERSON);
                }));
        List<String> parts = List.of("deep", "shelf", "grotto", "lantern", "crystal", "breach", "heart", "seam", "gravity");
        for (String part : parts) {
            String p = "gal-under-" + part;
            if (onlys.stream().noneMatch(o -> o.startsWith(p) || p.startsWith(o))) continue;
            switch (part) {
                case "deep" -> deep(sink);
                case "shelf" -> shelf(sink);
                case "grotto" -> cave(sink, UnderBiomes.WEEPING_GROTTO, "grotto");
                case "lantern" -> cave(sink, UnderBiomes.LANTERN_HOLLOW, "lantern");
                case "crystal" -> cave(sink, UnderBiomes.CRYSTAL_HOLLOW, "crystal");
                case "breach" -> breach(sink);
                case "heart" -> cave(sink, UnderBiomes.HEART_HOLLOW, "heart");
                case "seam" -> seam(sink);
                case "gravity" -> gravity(sink);
                default -> {}
            }
        }
    }

    // ---- helpers (server thread) ----

    private static Block block(String id) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id));
    }

    private static ServerPlayer player() {
        return server.getPlayerList().getPlayers().get(0);
    }

    private static void load(double x, double z, int r) {
        for (int cx = ((int) x - r) >> 4; cx <= ((int) x + r) >> 4; cx++)
            for (int cz = ((int) z - r) >> 4; cz <= ((int) z + r) >> 4; cz++) end.getChunk(cx, cz, ChunkStatus.FULL, true);
    }

    /** Puts the camera's eye at (x, y, z), looking at (fx, fy, fz). */
    private static void eye(double x, double y, double z, double fx, double fy, double fz) {
        double dx = fx - x, dy = fy - y, dz = fz - z;
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)));
        player().teleportTo(end, x, y - 1.62, z, yaw, pitch);
        EndOverhaul.LOGGER.info("TOUR gal-under eye {} {} {} looking at {} {} {}", (int) x, (int) y, (int) z, (int) fx, (int) fy, (int) fz);
    }

    private static boolean air(double x, double y, double z) {
        BlockPos p = BlockPos.containing(x, y, z);
        BlockState s = end.getBlockState(p);
        return s.isAir() || !s.isSolidRender(end, p) && s.getCollisionShape(end, p).isEmpty();
    }

    /** Solid blocks crossed on the way from (x, y, z) to (fx, fy, fz), ends excluded. */
    private static int blocked(double x, double y, double z, double fx, double fy, double fz) {
        double len = Math.sqrt((fx - x) * (fx - x) + (fy - y) * (fy - y) + (fz - z) * (fz - z));
        int n = (int) Math.ceil(len * 2), hits = 0;
        for (int i = 2; i < n - 2; i++) {
            double t = i / (double) n;
            if (!air(x + (fx - x) * t, y + (fy - y) * t, z + (fz - z) * t)) hits++;
        }
        return hits;
    }

    /** The first open spot at {@code dist} from the target, round the compass (and a little up), with a clear view of it. */
    private static boolean around(double fx, double fy, double fz, double dist, double up, double startDeg) {
        for (double u : new double[] {up, up + 2, up - 1, up + 4})
            for (int a = 0; a < 24; a++) {
                double t = Math.toRadians(startDeg + a * 15);
                double x = fx + Math.cos(t) * dist, z = fz + Math.sin(t) * dist, y = fy + u;
                if (!air(x, y, z) || !air(x, y - 1, z) || !air(x, y + 0.8, z)) continue;
                if (blocked(x, y, z, fx, fy, fz) > 0) continue;
                eye(x, y, z, fx, fy, fz);
                return true;
            }
        return false;
    }

    /** The nearest block matching {@code what} to (x, y, z) within the box, or null. */
    private static BlockPos find(int x, int y, int z, int r, int y0, int y1, Predicate<BlockState> what) {
        BlockPos best = null;
        double bd = Double.MAX_VALUE;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dx = -r; dx <= r; dx++)
            for (int dz = -r; dz <= r; dz++)
                for (int yy = y0; yy <= y1; yy++) {
                    if (!what.test(end.getBlockState(m.set(x + dx, yy, z + dz)))) continue;
                    double d = dx * dx + dz * dz + (yy - y) * (yy - y);
                    if (d < bd) {
                        bd = d;
                        best = m.immutable();
                    }
                }
        return best;
    }

    /** All blocks matching {@code what} in the box, nearest first. */
    private static List<BlockPos> findAll(int x, int y, int z, int r, int y0, int y1, Predicate<BlockState> what) {
        List<BlockPos> out = new ArrayList<>();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dx = -r; dx <= r; dx++)
            for (int dz = -r; dz <= r; dz++)
                for (int yy = y0; yy <= y1; yy++)
                    if (what.test(end.getBlockState(m.set(x + dx, yy, z + dz)))) out.add(m.immutable());
        out.sort(java.util.Comparator.comparingDouble(p -> p.distToCenterSqr(x, y, z)));
        return out;
    }

    /** A close view of the first block in {@code list} that has an open spot {@code dist} away with a clear line to it. */
    private static boolean closeUp(List<BlockPos> list, double dist, double up, String what) {
        int tries = 0;
        for (BlockPos b : list) {
            if (++tries > 60) break;
            if (around(b.getX() + 0.5, b.getY() + 0.5, b.getZ() + 0.5, dist, up, 30 * tries)) {
                EndOverhaul.LOGGER.info("TOUR gal-under {} close-up at {}", what, b);
                return true;
            }
        }
        EndOverhaul.LOGGER.info("TOUR gal-under no {} close-up ({} candidates)", what, list.size());
        return false;
    }

    private static CaveSites.Site nearest(String kind, int rings) {
        CaveSites sites = CaveBiomeDensity.sites(lat);
        int k = CaveBiomeDensity.kindIndex(sites, kind);
        if (k < 0) return null;
        Cluster c0 = lat.cluster(0, 0);
        int e = lat.settings().endScale(), cell = sites.kinds().get(k).cell();
        int ox = Math.floorDiv(c0.centerX() * e, cell), oz = Math.floorDiv(c0.centerZ() * e, cell);
        for (int r = 0; r < rings; r++)
            for (int dx = -r; dx <= r; dx++)
                for (int dz = -r; dz <= r; dz++)
                    if (Math.max(Math.abs(dx), Math.abs(dz)) == r) {
                        CaveSites.Site s = sites.site(k, ox + dx, oz + dz);
                        if (s != null) return s;
                    }
        return null;
    }

    /** A wide view across a domed chamber from its wall, low, at the far side's lower half. */
    private static int wideTolerance = 2;

    private static boolean chamberWide(CaveSites.Site s, double frac, double hFrac, double tFrac, int startA) {
        for (double f : new double[] {frac, frac - 0.1, frac - 0.2, frac + 0.08})
            for (int a = 0; a < 16; a++) {
                double t = Math.PI * 2 * ((a + startA) % 16) / 16;
                double x = s.x() + 0.5 + Math.cos(t) * s.rx() * f, z = s.z() + 0.5 + Math.sin(t) * s.rz() * f, y = s.floor() + s.h() * hFrac;
                if (!CaveSites.inChamber(s, (int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z), 0)) continue;
                if (!air(x, y, z) || !air(x, y - 1, z)) continue;
                double fx = s.x() + 0.5 - Math.cos(t) * s.rx() * 0.35, fz = s.z() + 0.5 - Math.sin(t) * s.rz() * 0.35, fy = s.floor() + s.h() * tFrac;
                if (blocked(x, y, z, fx, fy, fz) > wideTolerance) continue;
                eye(x, y, z, fx, fy, fz);
                return true;
            }
        return false;
    }

    private static String summon(String type, double x, double y, double z, String nbt) {
        return "execute in minecraft:the_end run summon " + type + " " + x + " " + y + " " + z + " " + nbt;
    }

    private static void run(String cmd) {
        var src = player().createCommandSourceStack().withPermission(4);
        server.getCommands().performPrefixedCommand(src, cmd);
    }

    // ---- the deep layer and the tear sea ----

    private static DeepLayer.Slab slab, spout, anySlab;
    private static int[] great;

    private static void findSlabs() {
        if (slab != null) return;
        DeepLayer layer = DeepLayerDensity.layer(lat);
        Cluster c0 = lat.cluster(0, 0);
        int e = lat.settings().endScale(), cell = layer.settings().cell();
        int ox = Math.floorDiv(c0.centerX() * e, cell), oz = Math.floorDiv(c0.centerZ() * e, cell);
        for (int r = 0; r < 60 && (slab == null || spout == null); r++)
            for (int dx = -r; dx <= r; dx++)
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    DeepLayer.Slab sl = layer.slab(ox + dx, oz + dz);
                    if (sl == null) continue;
                    // a wide slab with an island hanging over it, so the view shows the undersides above
                    if (slab == null && !sl.spout() && sl.r() >= 14 && ClusterIslandsDensity.height(lat, (int) sl.x(), (int) sl.z()) > 0) slab = sl;
                    if (anySlab == null && !sl.spout() && sl.r() >= 14) anySlab = sl;
                    if (spout == null && sl.spout()) spout = sl;
                }
        if (slab == null) slab = anySlab;
        int gc = layer.settings().greatCell();
        int gx0 = Math.floorDiv(c0.centerX() * e, gc), gz0 = Math.floorDiv(c0.centerZ() * e, gc);
        for (int r = 0; r < 12 && great == null; r++)
            for (int dx = -r; dx <= r && great == null; dx++)
                for (int dz = -r; dz <= r && great == null; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    int[] g = layer.great(gx0 + dx, gz0 + dz);
                    if (g.length > 0) great = g;
                }
        EndOverhaul.LOGGER.info("TOUR gal-under slab {} spout {} great {}", slab, spout, great == null ? null : great[0] + " " + great[1]);
    }

    private static void deep(VisualPassTour.Sink sink) {
        sink.add("gal-under-deep-wide", List.of(), 320, () -> {
            findSlabs();
            if (slab == null) return;
            load(slab.x(), slab.z(), (int) slab.r() + 48);
            double x = slab.x(), z = slab.z(), top = slab.top();
            eye(x + slab.r() + 9, top + 7, z + 8, x, top - 1, z);
        });
        sink.add("gal-under-deep-moss", List.of(), 140, () -> {
            if (slab == null) return;
            int x = (int) slab.x(), z = (int) slab.z(), t = (int) Math.floor(slab.top());
            List<BlockPos> moss = findAll(x, t, z, (int) slab.r(), t - 3, t + 1, s -> s.is(block("endoverhaul:abyss_moss")));
            if (moss.isEmpty() || !around(moss.get(0).getX() + 0.5, moss.get(0).getY() + 1, moss.get(0).getZ() + 0.5, 6, 2.5, 0))
                eye(x + 4.5, slab.top() + 2.6, z + 4.5, x - 10, slab.top(), z - 10);
        });
        sink.add("gal-under-deep-up", List.of(), 140, () -> {
            if (slab == null) return;
            eye(slab.x() + slab.r() * 0.4, slab.top() + 2.2, slab.z(), slab.x() - 30, slab.top() + 50, slab.z() - 10);
        });
        sink.add("gal-under-deep-hoard", List.of(), 160, () -> {
            if (slab == null) return;
            int x = (int) slab.x(), z = (int) slab.z(), t = (int) Math.floor(slab.top());
            List<BlockPos> h = findAll(x, t, z, (int) slab.r() + 6, t - 12, t + 2, s -> s.is(block("endoverhaul:hoard_crystal")));
            if (!closeUp(h, 4.5, 0.6, "hoard crystal")) {
                // other slabs nearby
                DeepLayer layer = DeepLayerDensity.layer(lat);
                int cell = layer.settings().cell();
                outer:
                for (int i = -3; i <= 3; i++)
                    for (int j = -3; j <= 3; j++) {
                        DeepLayer.Slab o = layer.slab(Math.floorDiv(x, cell) + i, Math.floorDiv(z, cell) + j);
                        if (o == null) continue;
                        load(o.x(), o.z(), (int) o.r() + 6);
                        int ot = (int) Math.floor(o.top());
                        if (closeUp(findAll((int) o.x(), ot, (int) o.z(), (int) o.r() + 6, ot - 12, ot + 2, s -> s.is(block("endoverhaul:hoard_crystal"))), 4.5, 0.6, "hoard crystal"))
                            break outer;
                    }
            }
        });
        sink.add("gal-under-deep-spout", List.of(), 320, () -> {
            if (spout == null) return;
            load(spout.sx(), spout.sz(), 40);
            eye(spout.sx() + 0.5 + 14, spout.top() - 10, spout.sz() + 0.5 + 10, spout.sx() + 0.5, spout.top() - 4, spout.sz() + 0.5);
        });
        sink.add("gal-under-deep-spout-top", List.of(), 140, () -> {
            if (spout == null) return;
            eye(spout.sx() + 0.5 + 7, spout.top() + 4, spout.sz() + 0.5 + 5, spout.sx() + 0.5, spout.top() + 1, spout.sz() + 0.5);
        });
        sink.add("gal-under-deep-great", List.of(), 340, () -> {
            if (great == null) return;
            load(great[0], great[1], 64);
            if (!around(great[0] + 0.5, 0, great[1] + 0.5, 45, -8, 0)) around(great[0] + 0.5, 0, great[1] + 0.5, 28, -8, 0);
        });
        sink.add("gal-under-deep-sea", List.of(), 200, () -> {
            if (slab == null) return;
            int sea = io.github.rowena151.endoverhaul.fluid.VoidTearsBlock.SEA_LEVEL;
            eye(slab.x() + slab.r() + 40, sea + 5, slab.z() - 20, slab.x(), sea + 12, slab.z());
        });
        sink.add("gal-under-deep-veil", List.of("effect clear @s minecraft:night_vision"), 200, () -> {
            if (slab == null) return;
            eye(slab.x() + slab.r() + 60, 30, slab.z() + 20, slab.x(), -20, slab.z());
        });
        sink.add("gal-under-deep-nv", List.of("effect give @s minecraft:night_vision infinite 0 true"), 5, null);
    }

    // ---- the Inverted Shelf ----

    private static int[] shelf;
    private static BlockPos cluster, chandelier;

    private static void shelf(VisualPassTour.Sink sink) {
        sink.add("gal-under-shelf-below", List.of(), 360, () -> {
            shelf = InvertedShelfSmoke.spot(lat);
            EndOverhaul.LOGGER.info("TOUR gal-under shelf spot {}", shelf == null ? null : java.util.Arrays.toString(shelf));
            if (shelf == null) return;
            int x = shelf[0], z = shelf[1], bottom = shelf[2];
            load(x, z, 64);
            eye(x + 34.5, bottom - 20, z - 24.5, x, bottom + 12, z);
        });
        sink.add("gal-under-shelf-side", List.of(), 200, () -> {
            if (shelf == null) return;
            int x = shelf[0], z = shelf[1], bottom = shelf[2];
            if (!around(x + 0.5, bottom + 14, z + 0.5, 42, -6, 200)) eye(x - 40.5, bottom + 6, z + 20.5, x, bottom + 14, z);
        });
        sink.add("gal-under-shelf-chandelier", List.of(), 200, () -> {
            if (shelf == null) return;
            int x = shelf[0], z = shelf[1];
            var c = findAll(x, 0, z, 60, -40, 60, s -> s.is(block("endoverhaul:upfall_crystal")));
            if (c.isEmpty()) {
                // the feature's own placement: one per chandelierCell, at a seeded spot in the middle of its chunk
                int cell = io.github.rowena151.endoverhaul.config.InvertedShelfConfig.chandelierCell();
                long seed = end.getSeed();
                search:
                for (int r = 0; r < 40; r++)
                    for (int i = -r; i <= r; i++)
                        for (int j = -r; j <= r; j++) {
                            if (Math.max(Math.abs(i), Math.abs(j)) != r) continue;
                            int cxCell = Math.floorDiv(x, cell) + i, czCell = Math.floorDiv(z, cell) + j;
                            long h = mix(seed ^ 0x5DEECE66DL ^ (cxCell * 0x9E3779B97F4A7C15L) ^ (czCell * 0xC2B2AE3D27D4EB4FL));
                            int px = cxCell * cell + (int) Math.floorMod(h, (long) cell), pz = czCell * cell + (int) Math.floorMod(h >>> 20, (long) cell);
                            int ccx = (px & ~15) + 7, ccz = (pz & ~15) + 7;
                            double[] rad = {0};
                            io.github.rowena151.endoverhaul.worldgen.TallTerrainDensity.quartHeight(lat, ccx, ccz, rad);
                            if (rad[0] < io.github.rowena151.endoverhaul.config.InvertedShelfConfig.chandelierMinIslandRadius()) continue;
                            if (io.github.rowena151.endoverhaul.worldgen.InvertedShelfRule.top(lat, ccx, ccz) == Integer.MIN_VALUE) continue;
                            load(ccx, ccz, 24);
                            c = findAll(ccx, 0, ccz, 2, -40, 70, s -> s.is(block("endoverhaul:upfall_crystal")));
                            EndOverhaul.LOGGER.info("TOUR gal-under chandelier candidate {} {}: {} prism blocks", ccx, ccz, c.size());
                            if (!c.isEmpty()) break search;
                        }
            }
            if (!c.isEmpty()) {
                chandelier = c.get(0);
                // the lowest prism block near the first found: look at the ring from beside and below
                BlockPos b = chandelier;
                load(b.getX(), b.getZ(), 40);
                // the lowest block of the core prism
                BlockPos low = b;
                while (end.getBlockState(low.below()).is(block("endoverhaul:upfall_crystal"))) low = low.below();
                if (!around(low.getX() + 0.5, low.getY() + 2, low.getZ() + 0.5, 20, -8, 0)) around(low.getX() + 0.5, low.getY() + 2, low.getZ() + 0.5, 12, -3, 0);
            } else EndOverhaul.LOGGER.info("TOUR gal-under no chandelier within 60 of the Shelf spot");
        });
        sink.add("gal-under-shelf-cluster", List.of(), 160, () -> {
            if (shelf == null) return;
            int x = shelf[0], z = shelf[1];
            var cl = findAll(x, 0, z, 60, -40, 60, s -> s.is(block("endoverhaul:upfall_cluster"))
                    && s.getValue(io.github.rowena151.endoverhaul.gravity.UpfallClusterBlock.FACING) == Direction.DOWN);
            // prefer a lone cluster (not on a chandelier prism)
            cl.removeIf(p -> end.getBlockState(p.above()).is(block("endoverhaul:upfall_crystal")));
            if (!cl.isEmpty()) cluster = cl.get(0);
            closeUp(cl, 4.0, -1.2, "upfall cluster");
        });
        sink.add("gal-under-shelf-drifters", List.of(), 160, () -> {
            if (shelf == null) return;
            int x = shelf[0], z = shelf[1], bottom = shelf[2];
            double y = bottom - 10;
            run(summon("endoverhaul:void_drifter", x + 6.5, y, z - 4.5, "{PersistenceRequired:1b,NoAI:1b,NoGravity:1b,Large:1b,Fed:3,Rotation:[60f,0f]}"));
            run(summon("endoverhaul:void_drifter", x + 13.5, y - 3, z + 2.5, "{PersistenceRequired:1b,NoAI:1b,NoGravity:1b,Large:1b,Rotation:[80f,0f]}"));
            run(summon("endoverhaul:void_drifter", x + 2.5, y + 2, z + 5.5, "{PersistenceRequired:1b,NoAI:1b,NoGravity:1b,Large:0b,Rotation:[40f,0f]}"));
            eye(x + 16.5, y - 3, z - 9.5, x + 7, y + 1, z);
        });
        // In use: a survival tourist walks into a grown cluster's field and falls up onto the underside (camera rolled).
        sink.add("gal-under-shelf-flip-setup", List.of(), 60, () -> {
            if (cluster == null) return;
            run("gamemode survival @s");
            run("effect give @s minecraft:resistance infinite 4 true");
            run("effect give @s minecraft:regeneration infinite 4 true");
            player().teleportTo(end, cluster.getX() + 2.5, cluster.getY() - 5, cluster.getZ() + 0.5, 90, 10);
        });
        sink.add("gal-under-shelf-flip-first", List.of(), 140, () -> {
            if (cluster == null) return;
            EndOverhaul.LOGGER.info("TOUR gal-under flipped {} at {}", io.github.rowena151.endoverhaul.gravity.Upfall.flipped(player()), player().position());
        });
        sink.add("gal-under-shelf-flip-third", List.of(), 80, () -> {
            EndOverhaul.LOGGER.info("TOUR gal-under flipped {} at {}", io.github.rowena151.endoverhaul.gravity.Upfall.flipped(player()), player().position());
            Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        });
        sink.add("gal-under-shelf-flip-end", List.of("gamemode spectator @s", "effect clear @s minecraft:resistance", "effect clear @s minecraft:regeneration"), 10,
                () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.setCameraType(CameraType.FIRST_PERSON)));
    }

    // ---- the domed cave biomes ----

    private static final java.util.Map<String, CaveSites.Site> SITES = new java.util.HashMap<>();

    private static void cave(VisualPassTour.Sink sink, String kind, String n) {
        String p = "gal-under-" + n;
        sink.add(p + "-wide", List.of(), 360, () -> {
            CaveSites.Site s = nearest(kind, 64);
            EndOverhaul.LOGGER.info("TOUR gal-under {} site {}", n, s);
            if (s == null) return;
            SITES.put(n, s);
            wideTolerance = n.equals("heart") ? 0 : 2;
            load(s.x(), s.z(), 40);
            if (!chamberWide(s, 0.8, 0.35, 0.25, 0)
                    && !around(s.x() + 0.5, s.floor() + s.h() * 0.3, s.z() + 0.5, Math.min(s.rx(), s.rz()) * 0.8, 3, 0)
                    && !around(s.x() + 0.5, s.floor() + s.h() * 0.3, s.z() + 0.5, Math.min(s.rx(), s.rz()) * 0.6, 2, 0))
                EndOverhaul.LOGGER.info("TOUR gal-under no wide view in {}", n);
        });
        sink.add(p + "-wide2", List.of(), 140, () -> {
            CaveSites.Site s = SITES.get(n);
            if (s == null) return;
            if (!chamberWide(s, 0.7, 0.6, 0.2, 7)) around(s.x() + 0.5, s.floor() + s.h() * 0.25, s.z() + 0.5, Math.min(s.rx(), s.rz()) * 0.75, 6, 160);
        });
        switch (n) {
            case "grotto" -> {
                sink.add(p + "-weep", List.of(), 140, () -> {
                    CaveSites.Site s = SITES.get(n);
                    if (s == null) return;
                    // the Weep: Weeping Stone round the shaft's foot, seen from the pools
                    var w = findAll(s.sx(), s.top(), s.sz(), 26, s.floor(), s.top() + 4, b -> b.is(block("endoverhaul:weeping_stone")));
                    closeUp(w, 8, -3, "weeping stone");
                });
                sink.add(p + "-pools", List.of(), 160, () -> {
                    CaveSites.Site s = SITES.get(n);
                    if (s == null) return;
                    var pools = findAll(s.x(), s.floor(), s.z(), 26, s.floor() - 2, s.top(), b -> b.is(io.github.rowena151.endoverhaul.registry.ModFluids.VOID_TEARS_BLOCK.get()));
                    if (pools.isEmpty()) return;
                    BlockPos q = pools.get(pools.size() / 3);
                    run(summon("endoverhaul:tear_frog", q.getX() + 1.5, q.getY() + 1, q.getZ() + 0.5, "{PersistenceRequired:1b,NoAI:1b,Rotation:[200f,0f]}"));
                    run(summon("endoverhaul:tear_frog", q.getX() - 0.5, q.getY() + 1, q.getZ() + 1.5, "{PersistenceRequired:1b,NoAI:1b,Rotation:[120f,0f]}"));
                    run(summon("endoverhaul:tear_cube", q.getX() + 0.5, q.getY() + 0.2, q.getZ() - 0.5, "{PersistenceRequired:1b,NoAI:1b}"));
                    if (!around(q.getX() + 0.5, q.getY() + 1, q.getZ() + 0.5, 3.2, 0.9, 0)) closeUp(pools, 6, 2, "grotto pool");
                });
            }
            case "lantern" -> {
                sink.add(p + "-roost", List.of(), 160, () -> {
                    CaveSites.Site s = SITES.get(n);
                    if (s == null) return;
                    var r = findAll(s.x(), s.top(), s.z(), 26, s.floor(), s.top() + 3, b -> b.is(block("endoverhaul:moth_roost")));
                    if (r.isEmpty()) return;
                    BlockPos q = r.get(0);
                    run(summon("endoverhaul:chorus_moth", q.getX() + 1.5, q.getY() - 1.5, q.getZ() + 0.5, "{PersistenceRequired:1b,NoAI:1b,NoGravity:1b,Rotation:[90f,0f]}"));
                    run(summon("endoverhaul:chorus_moth", q.getX() - 0.5, q.getY() - 2.2, q.getZ() + 1.5, "{PersistenceRequired:1b,NoAI:1b,NoGravity:1b,Rotation:[200f,0f]}"));
                    closeUp(r, 5, -2.5, "moth roost");
                });
                sink.add(p + "-garden", List.of(), 140, () -> {
                    CaveSites.Site s = SITES.get(n);
                    if (s == null) return;
                    // under the flue: the chorus garden, looking up the flue
                    double[] a = CaveSites.axis(s, s.floor());
                    around(a[0], s.floor() + 2, a[1], 9, 2, 45);
                });
            }
            case "crystal" -> {
                sink.add(p + "-tree", List.of(), 160, () -> {
                    CaveSites.Site s = SITES.get(n);
                    if (s == null) return;
                    // the Choir Tree's trunk is the chamber's middle column
                    if (!around(s.x() + 0.5, s.floor() + s.h() * 0.45, s.z() + 0.5, Math.min(s.rx(), s.rz()) * 0.7, -1, 20))
                        around(s.x() + 0.5, s.floor() + 4, s.z() + 0.5, 8, 0, 20);
                });
                sink.add(p + "-crawlers", List.of(), 160, () -> {
                    CaveSites.Site s = SITES.get(n);
                    if (s == null) return;
                    // an open bit of floor in the chamber with room round it; crawlers on it, the camera low beside them
                    for (int a = 0; a < 32; a++) {
                        double t = a * Math.PI / 16, f = 0.35 + (a % 4) * 0.12;
                        int fx = (int) Math.floor(s.x() + Math.cos(t) * s.rx() * f), fz = (int) Math.floor(s.z() + Math.sin(t) * s.rz() * f);
                        int fy = s.floor() + 4;
                        while (fy > s.floor() - 3 && air(fx + 0.5, fy - 1, fz + 0.5)) fy--;
                        boolean open = true;
                        for (int i = -2; i <= 2 && open; i++)
                            for (int j = -2; j <= 2 && open; j++) open = air(fx + i + 0.5, fy + 0.5, fz + j + 0.5) && air(fx + i + 0.5, fy + 1.5, fz + j + 0.5);
                        if (!open) continue;
                        double cx = fx + 0.5 + Math.cos(t) * 5, cz = fz + 0.5 + Math.sin(t) * 5;
                        if (!air(cx, fy + 1.6, cz) || blocked(cx, fy + 1.6, cz, fx + 0.5, fy + 0.4, fz + 0.5) > 0) continue;
                        run(summon("endoverhaul:chime_crawler", fx + 0.5, fy, fz + 0.5, "{PersistenceRequired:1b,NoAI:1b,Rotation:[30f,0f]}"));
                        run(summon("endoverhaul:chime_crawler", fx + 1.8, fy, fz - 0.9, "{PersistenceRequired:1b,NoAI:1b,Rotation:[150f,0f]}"));
                        run(summon("endoverhaul:chime_crawler", fx - 0.9, fy, fz + 1.6, "{PersistenceRequired:1b,NoAI:1b,Rotation:[260f,0f]}"));
                        eye(cx, fy + 1.6, cz, fx + 0.5, fy + 0.3, fz + 0.5);
                        break;
                    }
                });
            }
            case "heart" -> {
                sink.add(p + "-cradle", List.of(), 160, () -> {
                    CaveSites.Site s = SITES.get(n);
                    if (s == null) return;
                    BlockPos c = HeartHollows.cradle(s);
                    EndOverhaul.LOGGER.info("TOUR gal-under heart cradle {} is {}", c, end.getBlockState(c));
                    if (!around(c.getX() + 0.5, c.getY() + 0.5, c.getZ() + 0.5, 6, 1, 0)) around(c.getX() + 0.5, c.getY() + 0.5, c.getZ() + 0.5, 4, 0, 0);
                });
                sink.add(p + "-tree", List.of(), 140, () -> {
                    CaveSites.Site s = SITES.get(n);
                    if (s == null) return;
                    // the whole tree from low by the wall: look at the trunk's near face, a few blocks up
                    boolean done = false;
                    for (int a = 0; a < 24 && !done; a++) {
                        double t = a * Math.PI / 12;
                        for (double f : new double[] {0.85, 0.75, 0.65}) {
                            double x = s.x() + 0.5 + Math.cos(t) * s.rx() * f, z = s.z() + 0.5 + Math.sin(t) * s.rz() * f, y = s.floor() + 3.6;
                            double tx = s.x() + 0.5 + Math.cos(t) * 3, tz = s.z() + 0.5 + Math.sin(t) * 3, ty = s.floor() + s.h() * 0.45;
                            if (!air(x, y, z) || !air(x, y - 1, z) || blocked(x, y, z, tx, ty, tz) > 0) continue;
                            eye(x, y, z, tx, ty, tz);
                            done = true;
                            break;
                        }
                    }
                });
            }
            default -> {}
        }
    }

    // ---- the Deep Breach ----

    private static CaveSites.Site breach;

    private static void breach(VisualPassTour.Sink sink) {
        String p = "gal-under-breach";
        sink.add(p + "-mouth", List.of(), 360, () -> {
            breach = DeepBreachSmoke.nearest(lat, 24);
            EndOverhaul.LOGGER.info("TOUR gal-under breach {}", breach);
            if (breach == null) return;
            load(breach.x(), breach.z(), (int) breach.kind().reach());
            int surf = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, breach.sx(), breach.sz());
            double[] a = CaveSites.axis(breach, 60);
            eye(a[0] + 16, 92, a[1] + 16, a[0], 58, a[1]);
            EndOverhaul.LOGGER.info("TOUR gal-under breach surface over axis {}", surf);
        });
        sink.add(p + "-shaft", List.of(), 160, () -> {
            if (breach == null) return;
            // halfway down the shaft, looking down past the ledges
            int y = (breach.top() + 60) / 2 + 8;
            double[] a = CaveSites.axis(breach, y), b = CaveSites.axis(breach, breach.top());
            double r = CaveSites.shaftRadius(breach, y, 0) * 0.6;
            eye(a[0] + r, y, a[1], b[0], breach.top() - 4, b[1]);
        });
        sink.add(p + "-vent", List.of(), 160, () -> {
            if (breach == null) return;
            var v = findAll(breach.sx(), breach.top() + 10, breach.sz(), 24, breach.top(), 90,
                    s -> s.is(block("endoverhaul:breathing_slate")));
            closeUp(v, 4.5, 2, "breathing slate");
        });
        sink.add(p + "-throat", List.of(), 160, () -> {
            if (breach == null) return;
            // under the lip in the drop, looking up into the bell and its fangs
            double[] a = CaveSites.axis(breach, breach.floor());
            double[] t = CaveSites.axis(breach, breach.floor() + breach.h() * 3 / 4);
            eye(a[0] + breach.rx() * 0.45, breach.floor() + 2, a[1] + breach.rx() * 0.2, t[0], breach.floor() + breach.h() * 0.75, t[1]);
        });
        sink.add(p + "-slab", List.of(), 200, () -> {
            if (breach == null) return;
            double[] c = CaveSites.slabCentre(breach);
            int t = CaveSites.slabTop(breach);
            double r = CaveSites.slabRadius(breach);
            eye(c[0] + r * 0.8, t + 9, c[1] + r * 0.5, c[0], t, c[1]);
        });
        sink.add(p + "-pool", List.of(), 140, () -> {
            if (breach == null) return;
            double[] c = CaveSites.slabCentre(breach);
            int t = CaveSites.slabTop(breach);
            eye(c[0] + 6, t + 3.5, c[1] + 4, c[0], t, c[1]);
        });
    }

    // ---- seam mouths and sealed caches ----

    private static void seam(VisualPassTour.Sink sink) {
        Cluster sc = lat.cluster(1, 0);
        int e = lat.settings().endScale();
        int fx = sc.centerX() * e, fz = sc.centerZ() * e;
        sink.add("gal-under-seam-mouth", List.of(), 320, () -> seamView(fx, fz, false));
        sink.add("gal-under-seam-cache", List.of(), 260, () -> seamView(fx, fz, true));
    }

    /** As ClientTour's seam stops: generates fresh chunks round (fx, fz) until a mouth or a cache is recorded. */
    private static void seamView(int fx, int fz, boolean cache) {
        var hm = Heightmap.Types.MOTION_BLOCKING_NO_LEAVES;
        var MOUTHS = io.github.rowena151.endoverhaul.worldgen.CaveDecorFeature.MOUTHS;
        var CACHES = io.github.rowena151.endoverhaul.worldgen.CaveDecorFeature.CACHES;
        int cx = fx >> 4, cz = fz >> 4;
        for (int ring = 0; ring <= 14; ring++) {
            for (int i = -ring; i <= ring; i++)
                for (int j = -ring; j <= ring; j++)
                    if (Math.max(Math.abs(i), Math.abs(j)) == ring) end.getChunk(cx + i, cz + j);
            if (!cache)
                for (BlockPos m : MOUTHS) {
                    int x = m.getX(), z = m.getZ(), rim = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, hm, x - 3, z);
                    if (rim < m.getY() + 6 || io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, hm, x, z) > m.getY() + 1 || !air(x - 6.5, rim + 9, z - 6.5)) continue;
                    eye(x - 6.5, rim + 9, z - 6.5, x + 0.5, rim - 4, z + 0.5);
                    return;
                }
            else
                for (BlockPos pot : CACHES) {
                    var st = end.getBlockState(pot);
                    if (!st.is(net.minecraft.world.level.block.Blocks.DECORATED_POT)) continue;
                    var facing = st.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING);
                    var side = facing.getClockWise();
                    BlockPos mark = pot.relative(facing);
                    // caches sit in tight cracks: open a viewing room in front of the mark (plain stone only, so its sacs stay)
                    for (int k = 1; k <= 5; k++)
                        for (int w = -2; w <= 2; w++)
                            for (int y = -1; y <= 3; y++) {
                                BlockPos q = mark.relative(facing, k).relative(side, w).above(y);
                                if (io.github.rowena151.endoverhaul.crawler.SeamCaches.stone(end, q)) end.setBlock(q, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
                            }
                    BlockPos at = mark.relative(facing, 4);
                    run(summon("endoverhaul:seam_crawler", mark.relative(facing, 2).relative(side, 1).getX() + 0.5, mark.getY() - 1 + 0.0 + 1,
                            mark.relative(facing, 2).relative(side, 1).getZ() + 0.5, "{PersistenceRequired:1b,NoAI:1b,Rotation:[" + facing.toYRot() + "f,0f]}"));
                    eye(at.getX() + 0.5, at.getY() + 1.2, at.getZ() + 0.5, mark.getX() + 0.5, mark.getY() + 0.3, mark.getZ() + 0.5);
                    EndOverhaul.LOGGER.info("TOUR gal-under seam cache at {} facing {}", pot, facing);
                    return;
                }
        }
        EndOverhaul.LOGGER.info("TOUR gal-under no seam {} found ({} mouths, {} caches)", cache ? "cache" : "mouth", MOUTHS.size(), CACHES.size());
    }

    // ---- the gravity set, on display ----

    private static void gravity(VisualPassTour.Sink sink) {
        sink.add("gal-under-gravity-display", List.of(), 300, () -> {
            // an open spot in the void beside the spawn domain, 100 up
            Cluster c0 = lat.cluster(0, 0);
            int e = lat.settings().endScale();
            int bx = c0.centerX() * e, bz = c0.centerZ() * e;
            outer:
            for (int d = 200; d < 3000; d += 40)
                for (int a = 0; a < 16; a++) {
                    int x = bx + (int) (Math.cos(a * Math.PI / 8) * d), z = bz + (int) (Math.sin(a * Math.PI / 8) * d);
                    boolean clear = true;
                    for (int i = -20; i <= 20 && clear; i += 10)
                        for (int j = -20; j <= 20 && clear; j += 10) if (ClusterIslandsDensity.height(lat, x + i, z + j) > 0) clear = false;
                    if (clear) {
                        bx = x;
                        bz = z;
                        break outer;
                    }
                }
            load(bx, bz, 24);
            int by = 100;
            String in = "execute in minecraft:the_end run ";
            List<String> c = new ArrayList<>();
            c.add(in + "fill " + (bx - 7) + " " + by + " " + bz + " " + (bx + 7) + " " + by + " " + (bz + 7) + " endoverhaul:polished_void_slate");
            c.add(in + "fill " + (bx - 7) + " " + (by + 1) + " " + (bz + 7) + " " + (bx + 7) + " " + (by + 7) + " " + (bz + 7) + " endoverhaul:void_slate_bricks");
            c.add(in + "fill " + (bx - 7) + " " + (by + 8) + " " + (bz + 2) + " " + (bx + 7) + " " + (by + 8) + " " + (bz + 7) + " endoverhaul:void_slate_tiles");
            // hanging Upfall Clusters and a small chandelier prism
            c.add(in + "setblock " + (bx - 5) + " " + (by + 7) + " " + (bz + 4) + " endoverhaul:upfall_cluster[facing=down]");
            c.add(in + "setblock " + (bx - 3) + " " + (by + 7) + " " + (bz + 5) + " endoverhaul:upfall_cluster[facing=down]");
            c.add(in + "fill " + (bx + 4) + " " + (by + 5) + " " + (bz + 4) + " " + (bx + 4) + " " + (by + 7) + " " + (bz + 4) + " endoverhaul:upfall_crystal");
            c.add(in + "setblock " + (bx + 4) + " " + (by + 4) + " " + (bz + 4) + " endoverhaul:upfall_cluster[facing=down]");
            // Lift Pads: one up, one turned sideways, one turned down from the roof
            c.add(in + "setblock " + (bx - 1) + " " + by + " " + (bz + 3) + " endoverhaul:lift_pad[powered=true,facing=up]{StoredXp:1000}");
            c.add(in + "setblock " + (bx + 7) + " " + (by + 1) + " " + (bz + 2) + " endoverhaul:lift_pad[powered=true,facing=west]{StoredXp:1000}");
            c.add(in + "setblock " + (bx + 1) + " " + (by + 8) + " " + (bz + 3) + " endoverhaul:lift_pad[powered=true,facing=down]{StoredXp:1000}");
            // the items in frames on the back wall
            String[] items = {"endoverhaul:gravity_crystal", "endoverhaul:upfall_shard", "endoverhaul:upfall_cluster", "endoverhaul:lift_pad"};
            for (int i = 0; i < items.length; i++)
                c.add(in + "summon minecraft:item_frame " + (bx - 3 + i * 2) + " " + (by + 3) + " " + (bz + 6) + " {Facing:2b,Fixed:1b,Item:{id:\"" + items[i] + "\",count:1}}");
            for (String s : c) run(s);
            DISPLAY[0] = bx;
            DISPLAY[1] = by;
            DISPLAY[2] = bz;
            eye(bx + 0.5, by + 4.5, bz - 9, bx + 0.5, by + 3.5, bz + 4);
        });
        sink.add("gal-under-gravity-frames", List.of(), 100, () -> {
            int bx = DISPLAY[0], by = DISPLAY[1], bz = DISPLAY[2];
            eye(bx + 0.5, by + 3.2, bz + 2.5, bx + 0.5, by + 3.3, bz + 6.5);
        });
        sink.add("gal-under-gravity-flip-setup", List.of("gamemode survival @s", "effect give @s minecraft:resistance infinite 4 true",
                "give @s endoverhaul:gravity_crystal"), 60, () -> {
                    int bx = DISPLAY[0], by = DISPLAY[1], bz = DISPLAY[2];
                    player().teleportTo(end, bx - 4.5, by + 1, bz + 2.5, 200, 20);
                });
        sink.add("gal-under-gravity-flip", List.of(), 120, () -> EndOverhaul.LOGGER.info("TOUR gal-under display flip {} at {}",
                io.github.rowena151.endoverhaul.gravity.Upfall.flipped(player()), player().position()));
        sink.add("gal-under-gravity-flip-third", List.of(), 60, () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.setCameraType(CameraType.THIRD_PERSON_FRONT)));
        sink.add("gal-under-gravity-end", List.of("gamemode spectator @s", "effect clear @s minecraft:resistance", "clear @s"), 10,
                () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.setCameraType(CameraType.FIRST_PERSON)));
    }

    private static final int[] DISPLAY = new int[3];

    private static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }
}
