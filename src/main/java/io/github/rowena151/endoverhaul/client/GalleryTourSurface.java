package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.lattice.Satellite;
import io.github.rowena151.endoverhaul.patchbiome.PatchSearch;
import io.github.rowena151.endoverhaul.worldgen.EndBiomes;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Dev-only stops for the picture gallery's surface section (2026-12-21): the arrival court, each surface biome wide and
 * close with its usual mob held beside it, a Waymark Arch, a dragon domain from outside, a First village and its well,
 * and a Lith. Every place is found by lookups (zone maths, structure search), never guessed. Run with
 * {@code scripts/tour.sh gal-surface} (or a narrower {@code gal-surface-<name>} prefix).
 */
final class GalleryTourSurface {
    private GalleryTourSurface() {}

    private static final String END = "execute in minecraft:the_end run ";
    private static final String P = "gal-surface-";

    private record Added(String name, List<String> commands, int waitTicks, Runnable action) {}

    static void stops(MinecraftServer server, VisualPassTour.Sink sink) {
        List<Added> out = new ArrayList<>();
        server.submit(() -> build(server, (n, c, w, a) -> out.add(new Added(n, c, w, a)))).join();
        for (Added a : out) sink.add(a.name(), a.commands(), a.waitTicks(), a.action());
    }

    private static void build(MinecraftServer server, VisualPassTour.Sink sink) {
        ServerLevel end = server.getLevel(Level.END);
        ClusterLattice l = EndLattice.get(server);
        int e = l.settings().endScale();
        Cluster c0 = l.cluster(0, 0);
        String only = System.getenv("ENDOVERHAUL_TOUR_ONLY");
        java.util.function.Predicate<String> want = n -> only == null || java.util.Arrays.stream(only.split(",")).map(String::strip)
                .anyMatch(o -> o.equals("gal-surface") || n.startsWith(o) || o.startsWith(n));
        sink.add(P + "go", List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "time set noon", "weather clear", "gamerule doDaylightCycle false",
                "gamerule doMobSpawning false", "effect clear @s"), 40, () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = true));
        if (want.test(P + "court")) court(sink, end, l, c0, e);
        // the domain from outside: the storm deck over the whole cluster
        int dr = c0.domainRadius() * e, sx = c0.centerX() * e, sz = c0.centerZ() * e;
        sink.add(P + "domain-far", List.of(END + "tp @s " + (sx - 700) + " 300 " + (sz - 500) + " facing " + (sx - 300) + " 170 " + (sz - 200)), 400, null);
        sink.add(P + "domain-outside", List.of(END + "tp @s " + (sx - dr - 700) + " 150 " + sz + " facing " + sx + " 170 " + sz), 300, null);
        java.util.function.BiPredicate<Integer, Integer> alive = (x, z) -> !EndBiomes.domainNear(l, x, z).isWild() && EndBiomes.potential(l, x, z) > 0.6;
        java.util.function.BiPredicate<Integer, Integer> wild = (x, z) -> !EndBiomes.inDomain(l, x, z);
        Object[][] biomes = {
                {"end_wastes", EndZones.Zone.WASTES, "endoverhaul:scutter", wild},
                {"obsidian_wastes", EndZones.Zone.OBSIDIAN, "endoverhaul:shardmole", alive},
                {"ribbons", EndZones.Zone.RIBBON, "endoverhaul:peeled", null},
                {"chorus_grove", EndZones.Zone.GROVE, "endoverhaul:chorus_moth", null},
                {"breath_fen", EndZones.Zone.FEN, "endoverhaul:tear_frog", null},
                {"duskcap_forest", EndZones.Zone.MUSHROOM, "endoverhaul:seam_crawler", alive},
                {"crystal_shelf", EndZones.Zone.SHELF, "endoverhaul:shellless_shulker", null},
                {"void_kelp_forest", EndZones.Zone.DEEP, "endoverhaul:tear_cube", null},
                {"first_margin", EndZones.Zone.MARGIN, "endoverhaul:aberrant_enderman", null}};
        for (Object[] b : biomes) {
            String name = (String) b[0];
            String n = P + name.replace('_', '-');
            if (!want.test(n)) continue;
            @SuppressWarnings("unchecked")
            var also = (java.util.function.BiPredicate<Integer, Integer>) b[3];
            int[] at;
            if (name.equals("breath_fen")) at = fenSpot(end, l);
            else if (name.equals("ribbons")) {
                int[] r = io.github.rowena151.endoverhaul.gametest.VerticalTerrainSmoke.ribbonSpot(l);
                at = r == null ? null : new int[] {r[0], r[1]};
            } else at = spot(end, l, (EndZones.Zone) b[1], name, also);
            EndOverhaul.LOGGER.info("TOUR gal {} at {}", name, at == null ? "none" : at[0] + "," + at[1]);
            if (at == null) continue;
            int x = at[0], z = at[1];
            ground(end, x, z, 4);
            int y = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            // wide: high and off to the side, looking down across the biome to its horizon
            sink.add(n + "-wide", List.of("kill @e[tag=gal]", view(end, x + 0.5, y + 2, z + 0.5, 55, 30, 225)), 300, null);
            // low: eye height off the ground, looking across the biome (fog, water and sky colour)
            sink.add(n + "-low", List.of(view(end, x + 0.5, y + 3, z + 0.5, 22, 3, 45)), 140, null);
            // close: the biome's mob held still on the ground, seen up close
            BlockPos m = stand(end, x, z, y);
            boolean flies = b[2].equals("endoverhaul:chorus_moth");
            double my = m.getY() + (flies ? 1.5 : 0);
            List<String> cmds = new ArrayList<>();
            cmds.add(END + "summon " + b[2] + " " + (m.getX() + 0.5) + " " + my + " " + (m.getZ() + 0.5)
                    + " {NoAI:1b,PersistenceRequired:1b,NoGravity:1b,Tags:[\"gal\"],Rotation:[225f,0f]}");
            cmds.add(view(end, m.getX() + 0.5, my + 0.7, m.getZ() + 0.5, 5, 1.2, 225));
            sink.add(n + "-close", cmds, 160, null);
            if (name.equals("void_kelp_forest")) {
                sink.add(n + "-under", List.of(tp(x - 45.5, y - 32, z - 20.5, x, y - 18, z)), 160, null);
                sink.add(n + "-side", List.of(tp(x - 60.5, y - 12, z + 0.5, x, y - 16, z)), 140, null);
            }
            if (name.equals("chorus_grove")) elderPith(sink, end, l, x, z);
            if (name.equals("obsidian_wastes")) shardCrown(sink, end, l, x, z);
            if (name.equals("crystal_shelf")) cathedral(sink, end, l, x, z);
        }
        if (want.test(P + "arch")) arch(sink, end, l, c0, e);
        if (want.test(P + "village") || want.test(P + "well")) village(sink, end);
        if (want.test(P + "lith")) {
            Cluster c2 = l.cluster(1, 0);
            int mx = (c0.centerX() + c2.centerX()) / 2 * e, mz = (c0.centerZ() + c2.centerZ()) / 2 * e;
            String lith = "@e[type=endoverhaul:lith,limit=1,sort=nearest]";
            sink.add(P + "lith-arrive", List.of(END + "tp @s " + (mx + 0.5) + " 90 " + (mz + 0.5)), 200, null);
            sink.add(P + "lith", List.of("execute in minecraft:the_end positioned " + mx + " 64 " + mz + " run endoverhaul lith find",
                    "execute in minecraft:the_end at " + lith + " run tp @s ~14 ~5 ~14 facing entity " + lith), 40, null);
            sink.add(P + "lith-close", List.of("execute in minecraft:the_end at " + lith + " run tp @s ~-9 ~2 ~8 facing entity " + lith), 15, null);
        }
        sink.add(P + "done", List.of("gamerule doMobSpawning true", "gamerule doDaylightCycle true"), 10,
                () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = false));
    }

    /**
     * A tp that sees ({@code tx, ty, tz}) from {@code dist} away and {@code up} higher, trying yaws round from
     * {@code yaw0} in 30 degree steps until the line from the eye to the target is clear (the first one, if none is).
     */
    private static String view(ServerLevel end, double tx, double ty, double tz, double dist, double up, double yaw0) {
        net.minecraft.world.phys.Vec3 to = new net.minecraft.world.phys.Vec3(tx, ty, tz);
        String first = null;
        for (double u : new double[] {0, 2.5, 5})
        for (double d : new double[] {dist, dist * 0.75, dist * 1.3})
            for (int k = 0; k < 12; k++) {
                double a = Math.toRadians(yaw0 + k * 30);
                double ex = tx + Math.cos(a) * d, ez = tz + Math.sin(a) * d, ey = ty + up + u;
                end.getChunk(((int) Math.floor(ex)) >> 4, ((int) Math.floor(ez)) >> 4, ChunkStatus.FULL, true);
                net.minecraft.world.phys.Vec3 eye = new net.minecraft.world.phys.Vec3(ex, ey, ez);
                String cmd = tp(ex, ey - 1.62, ez, tx, ty, tz);
                if (first == null) first = cmd;
                if (!end.getBlockState(BlockPos.containing(eye)).isAir()) continue;
                var hit = end.clip(new net.minecraft.world.level.ClipContext(eye, to, net.minecraft.world.level.ClipContext.Block.VISUAL,
                        net.minecraft.world.level.ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty()));
                if (hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS || hit.getLocation().distanceTo(to) < 1.5) return cmd;
            }
        return first;
    }

    /** The Chorus Grove's Elder Pith nearest the grove spot, from off and up. */
    private static void elderPith(VisualPassTour.Sink sink, ServerLevel end, ClusterLattice l, int x0, int z0) {
        for (int r = 0; r <= 40; r++)
            for (int i = -r; i <= r; i++)
                for (int j = -r; j <= r; j++) {
                    if (Math.max(Math.abs(i), Math.abs(j)) != r) continue;
                    int[] s = io.github.rowena151.endoverhaul.chorus.ElderPith.site(l, (x0 >> 4) + i, (z0 >> 4) + j);
                    if (s == null) continue;
                    ground(end, s[0], s[1], 3);
                    int top = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING, s[0], s[1]);
                    EndOverhaul.LOGGER.info("TOUR gal elder pith at {} {} top {}", s[0], s[1], top);
                    sink.add(P + "chorus-grove-elder", List.of(view(end, s[0] + 0.5, top - 10, s[1] + 0.5, 45, 8, 200)), 240, null);
                    return;
                }
        EndOverhaul.LOGGER.warn("TOUR gal no elder pith");
    }

    /** A Shard Crown near the Obsidian Wastes spot: a seeded crown chunk whose blades stand at least 12 over the ground. */
    private static void shardCrown(VisualPassTour.Sink sink, ServerLevel end, ClusterLattice l, int x0, int z0) {
        long seed = end.getSeed();
        for (int r = 0; r <= 30; r++)
            for (int i = -r; i <= r; i++)
                for (int j = -r; j <= r; j++) {
                    if (Math.max(Math.abs(i), Math.abs(j)) != r) continue;
                    int cx = (x0 >> 4) + i, cz = (z0 >> 4) + j;
                    if (!io.github.rowena151.endoverhaul.patchbiome.ShardCrown.chosen(seed, cx, cz, io.github.rowena151.endoverhaul.config.EndOverhaulConfig.obsidianCrownSpacing(),
                            io.github.rowena151.endoverhaul.config.EndOverhaulConfig.obsidianCrownChance())) continue;
                    if (EndBiomes.zone(l, cx * 16 + 8, cz * 16 + 8) != EndZones.Zone.OBSIDIAN) continue;
                    ground(end, cx * 16 + 8, cz * 16 + 8, 2);
                    int best = -1, bx = 0, bz = 0;
                    for (int dx = -8; dx < 24; dx++)
                        for (int dz = -8; dz < 24; dz++) {
                            int x = cx * 16 + dx, z = cz * 16 + dz, h = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING, x, z);
                            var st = end.getBlockState(new BlockPos(x, h - 1, z));
                            if ((st.is(Blocks.OBSIDIAN) || st.is(Blocks.CRYING_OBSIDIAN) || st.is(Blocks.AMETHYST_CLUSTER) || st.is(Blocks.AMETHYST_BLOCK)
                                    || !st.isSolid()) && h > best) {
                                best = h;
                                bx = x;
                                bz = z;
                            }
                        }
                    int g = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, Heightmap.Types.OCEAN_FLOOR, cx * 16 + 8, cz * 16 + 8);
                    EndOverhaul.LOGGER.info("TOUR gal shard crown chunk {} {}: top {} at {} {}, ground near {}", cx, cz, best, bx, bz, g);
                    if (best < 0 || best - g < 12) continue;
                    sink.add(P + "obsidian-wastes-crown", List.of(view(end, bx + 0.5, best - 10, bz + 0.5, 30, 2, 200)), 240, null);
                    return;
                }
        EndOverhaul.LOGGER.warn("TOUR gal no shard crown");
    }

    /** The Crystal Cathedral nearest the shelf spot. */
    private static void cathedral(VisualPassTour.Sink sink, ServerLevel end, ClusterLattice l, int x0, int z0) {
        int cell = io.github.rowena151.endoverhaul.config.CathedralConfig.cell();
        for (int r = 0; r <= 6; r++)
            for (int i = -r; i <= r; i++)
                for (int j = -r; j <= r; j++) {
                    if (Math.max(Math.abs(i), Math.abs(j)) != r) continue;
                    var s = io.github.rowena151.endoverhaul.shelf.CathedralSites.site(l, Math.floorDiv(x0, cell) + i, Math.floorDiv(z0, cell) + j);
                    if (s.isEmpty()) continue;
                    int[] p = s.get();
                    ground(end, p[0], p[1], 3);
                    int top = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING, p[0], p[1]);
                    EndOverhaul.LOGGER.info("TOUR gal cathedral at {} {} top {}", p[0], p[1], top);
                    sink.add(P + "crystal-shelf-cathedral", List.of(view(end, p[0] + 0.5, top - 12, p[1] + 0.5, 40, 4, 200)), 260, null);
                    sink.add(P + "crystal-shelf-cathedral-below", List.of(tp(p[0] - 28.5, top - 50, p[1] - 28.5, p[0], top - 38, p[1])), 140, null);
                    return;
                }
        EndOverhaul.LOGGER.warn("TOUR gal no cathedral");
    }

    /** The spawn cluster's first arrival room with a court: approach and side views. */
    private static void court(VisualPassTour.Sink sink, ServerLevel the, ClusterLattice l, Cluster c, int e) {
        var room = the.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolderOrThrow(ResourceKey.create(Registries.STRUCTURE, EndOverhaul.id("arrival_room")));
        for (Satellite s : c.satellites()) {
            int rx = s.x() * e, rz = s.z() * e;
            var start = the.getChunk(rx >> 4, rz >> 4, ChunkStatus.STRUCTURE_STARTS).getStartForStructure(room.value());
            if (start == null) continue;
            var court = start.getPieces().stream().filter(p -> p instanceof io.github.rowena151.endoverhaul.structure.ArrivalCourtPiece)
                    .map(p -> (io.github.rowena151.endoverhaul.structure.ArrivalCourtPiece) p).findFirst().orElse(null);
            if (court == null) continue;
            BlockPos o = court.originForTest();
            ground(the, o.getX(), o.getZ(), 3);
            double ux = Math.signum(o.getX() - rx) * (Math.abs(o.getX() - rx) >= Math.abs(o.getZ() - rz) ? 1 : 0);
            double uz = ux != 0 ? 0 : Math.signum(o.getZ() - rz);
            double px = -uz, pz = ux, cx = o.getX() + 0.5, cy = o.getY(), cz = o.getZ() + 0.5;
            EndOverhaul.LOGGER.info("TOUR gal court at {}, room at {} {}", o.toShortString(), rx, rz);
            sink.add(P + "court-above", List.of(tp(cx - ux * 6 + px * 4, cy + 24, cz - uz * 6 + pz * 4, cx, cy + 1, cz)), 300, null);
            sink.add(P + "court-side", List.of(tp(cx + px * 15 + ux * 2, cy + 4, cz + pz * 15 + uz * 2, cx, cy + 1, cz)), 140, null);
            sink.add(P + "court-from-room", List.of(tp(rx + 0.5 - ux * 2, cy + 3, rz + 0.5 - uz * 2, cx, cy + 1, cz)), 140, null);
            return;
        }
        EndOverhaul.LOGGER.warn("TOUR gal no court found");
    }

    /** The nearest Waymark Arch to spawn (Dec 21, End Wastes), from beside its span. */
    private static void arch(VisualPassTour.Sink sink, ServerLevel end, ClusterLattice l, Cluster c, int e) {
        int cx0 = (c.centerX() * e) >> 4, cz0 = (c.centerZ() * e) >> 4;
        for (int r = 0; r <= 400; r += 4)
            for (int i = -r; i <= r; i += 4)
                for (int j = -r; j <= r; j += 4) {
                    if (Math.max(Math.abs(i), Math.abs(j)) != r) continue;
                    for (Object o : io.github.rowena151.endoverhaul.worldgen.TallTerrainDensity.featuresIn(l, cx0 + i, cz0 + j))
                        if (o instanceof io.github.rowena151.endoverhaul.terrain.TallTerrain.Arch a && a.waymark()) {
                            double x = a.x(), z = a.z(), top = a.base() + a.rise();
                            ground(end, (int) x, (int) z, 3);
                            // look across the span: stand off to the side the opening faces
                            double ox = -Math.sin(a.angle()), oz = Math.cos(a.angle());
                            EndOverhaul.LOGGER.info("TOUR gal waymark arch at {} {} base {} rise {}", x, z, a.base(), a.rise());
                            sink.add(P + "arch", List.of(tp(x + ox * 40, a.base() + a.rise() * 0.6, z + oz * 40, x, a.base() + a.rise() * 0.5, z)), 300, null);
                            sink.add(P + "arch-crown", List.of(tp(x + ox * 7, top + 4, z + oz * 7, x, top, z)), 120, null);
                            return;
                        }
                }
        EndOverhaul.LOGGER.warn("TOUR gal no waymark arch found");
    }

    /** The nearest First village and its well. */
    private static void village(VisualPassTour.Sink sink, ServerLevel end) {
        var vh = end.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolderOrThrow(ResourceKey.create(Registries.STRUCTURE, EndOverhaul.id("first_village")));
        var vf = end.getChunkSource().getGenerator().findNearestMapStructure(end, net.minecraft.core.HolderSet.direct(vh), BlockPos.ZERO, 100, false);
        if (vf != null) {
            BlockPos v = vf.getFirst();
            int vx = v.getX() + 8, vz = v.getZ() + 8;
            ground(end, vx, vz, 4);
            int vy = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, vx, vz);
            EndOverhaul.LOGGER.info("TOUR gal village at {} {} {}", vx, vy, vz);
            sink.add(P + "village-wide", List.of(tp(vx - 30.5, vy + 22, vz - 30.5, vx, vy, vz)), 300, null);
            sink.add(P + "village-ground", List.of(tp(vx - 12.5, vy + 3, vz - 8.5, vx, vy + 2, vz)), 120, null);
        }
        BlockPos w = null;
        var site = io.github.rowena151.endoverhaul.first.Wells.nearest(end, vf == null ? 0 : vf.getFirst().getX(), vf == null ? 0 : vf.getFirst().getZ(), 0).orElse(null);
        if (site != null) {
            ground(end, site.x(), site.z(), 2);
            for (int y = end.getMaxBuildHeight() - 1; y > end.getMinBuildHeight() && w == null; y--) {
                BlockPos p = new BlockPos(site.x(), y, site.z());
                if (end.getBlockState(p).is(io.github.rowena151.endoverhaul.registry.ModFirst.WELL_HEART.get())) w = p;
            }
        }
        EndOverhaul.LOGGER.info("TOUR gal well {}", w);
        if (w != null) {
            sink.add(P + "well-wide", List.of(tp(w.getX() + 14.5, w.getY() + 9, w.getZ() + 11.5, w.getX(), w.getY(), w.getZ())), 240, null);
            sink.add(P + "well-close", List.of(tp(w.getX() - 4, w.getY() + 2.4, w.getZ() + 5, w.getX() + 0.5, w.getY() + 0.6, w.getZ() + 0.5)), 100, null);
        }
    }

    private static int[] fenSpot(ServerLevel end, ClusterLattice l) {
        int[] fen = io.github.rowena151.endoverhaul.gametest.FenSmoke.spot(l, 80000, true);
        if (fen == null) return null;
        ground(end, fen[0], fen[1], 2);
        for (int bx = fen[0] - 32; bx <= fen[0] + 32; bx += 2)
            for (int bz = fen[1] - 32; bz <= fen[1] + 32; bz += 2) {
                BlockPos p = io.github.rowena151.endoverhaul.pond.TearPondSpawner.poolSurface(end, bx, bz);
                if (p != null && p.getY() > 40 && end.getBiome(p).is(io.github.rowena151.endoverhaul.registry.ModFen.BREATH_FEN)) return new int[] {p.getX(), p.getZ()};
            }
        return fen;
    }

    private static int[] spot(ServerLevel end, ClusterLattice l, EndZones.Zone zone, String biome, java.util.function.BiPredicate<Integer, Integer> also) {
        var c0 = l.cluster(0, 0);
        int es = l.settings().endScale();
        int[] p = PatchSearch.nearest(l, c0.centerX() * es, c0.centerZ() * es, zone, 120000, 30, also);
        if (p == null) return null;
        ground(end, p[0], p[1], 2);
        int[] best = null;
        double bd = Double.MAX_VALUE;
        for (int x = p[0] - 32; x <= p[0] + 32; x += 2)
            for (int z = p[1] - 32; z <= p[1] + 32; z += 2) {
                int y = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, Heightmap.Types.WORLD_SURFACE, x, z);
                if (y < 40) continue;
                if (!end.getBiome(new BlockPos(x, y, z)).unwrapKey().map(k -> k.location().getPath().equals(biome)).orElse(false)) continue;
                double d = Math.hypot(x - p[0], z - p[1]);
                if (d < bd) {
                    bd = d;
                    best = new int[] {x, z};
                }
            }
        return best == null ? p : best;
    }

    private static BlockPos stand(ServerLevel end, int x, int z, int y) {
        for (int[] o : new int[][] {{0, 0}, {2, 1}, {1, 2}, {-2, 1}, {2, -2}, {3, 0}, {0, 3}}) {
            int h = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x + o[0], z + o[1]);
            if (Math.abs(h - y) <= 2 && !end.getBlockState(new BlockPos(x + o[0], h, z + o[1])).is(Blocks.WATER)) return new BlockPos(x + o[0], h, z + o[1]);
        }
        return new BlockPos(x, y, z);
    }

    private static void ground(ServerLevel end, int x, int z, int r) {
        for (int i = -r; i <= r; i++)
            for (int j = -r; j <= r; j++) end.getChunk((x >> 4) + i, (z >> 4) + j, ChunkStatus.FULL, true);
    }

    private static String tp(double x, double y, double z, double fx, double fy, double fz) {
        return END + "tp @s " + x + " " + y + " " + z + " facing " + fx + " " + fy + " " + fz;
    }
}
