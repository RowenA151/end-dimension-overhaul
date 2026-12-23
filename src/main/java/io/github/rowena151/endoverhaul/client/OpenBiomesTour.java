package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.OpenLandConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.lift.WindLift;
import io.github.rowena151.endoverhaul.patchbiome.PatchSearch;
import io.github.rowena151.endoverhaul.skylayer.SkyGround;
import io.github.rowena151.endoverhaul.worldgen.EndBiomes;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * Dev-only stops for the open biomes (Dec 22): End Wastes, First Margin, Ribbons, Obsidian Wastes and Crystal Shelf, each
 * from off and up, from beside the ground and at eye height, in the End's own light. The spots come from the seed's zone
 * maths, so two runs on one seed show the same land. Run with {@code scripts/tour.sh open} (or {@code open-<biome>}).
 */
final class OpenBiomesTour {
    private OpenBiomesTour() {}

    private static final String END = "execute in minecraft:the_end run ";

    static void stops(MinecraftServer server, List<String> onlys, VisualPassTour.Sink all) {
        // a longer prefix, such as open-obsidian-wastes-1-wave, films only the stops that start with it
        VisualPassTour.Sink sink = (n, cmds, wait, action) -> {
            boolean frame = java.util.stream.Stream.of("open-go", "open-gust", "open-done", "open-lift").anyMatch(n::startsWith);
            if (frame || onlys.isEmpty() || onlys.stream().anyMatch(o -> n.startsWith(o) || o.equals("open"))) all.add(n, cmds, wait, action);
        };
        ServerLevel end = server.getLevel(Level.END);
        ClusterLattice l = EndLattice.get(server);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(OpenBiomesTour::tick);
        sink.add("open-go", List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "time set noon", "weather clear", "gamerule doMobSpawning false",
                "effect clear @s"), 40, () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = true));
        sink.add("open-gust", List.of(), 5, () -> OpenAir.tourGust = 1);
        Object[][] biomes = {{"end_wastes", EndZones.Zone.WASTES}, {"first_margin", EndZones.Zone.MARGIN}, {"ribbons", EndZones.Zone.RIBBON},
                {"obsidian_wastes", EndZones.Zone.OBSIDIAN}, {"crystal_shelf", EndZones.Zone.SHELF}};
        for (Object[] b : biomes) {
            String biome = (String) b[0], n = "open-" + biome.replace('_', '-');
            if (!onlys.isEmpty() && onlys.stream().noneMatch(o -> o.startsWith(n) || n.startsWith(o))) continue;
            for (int k = 0; k < 2; k++) {
                String one = n + "-" + (k + 1);
                if (!onlys.isEmpty() && onlys.stream().noneMatch(o -> o.startsWith(one) || one.startsWith(o))) continue;
                int[] at = spot(end, l, (EndZones.Zone) b[1], biome, k);
                EndOverhaul.LOGGER.info("TOUR open {} {} at {}", biome, k, java.util.Arrays.toString(at));
                if (at == null) continue;
                double x = at[0] + 0.5, y = at[1], z = at[2] + 0.5;
                String s = n + "-" + (k + 1);
                sink.add(s + "-wide", List.of(view(end, x, y + 2, z, 58, 26, 225)), 320, null);
                if (k == 1 && b[1] == EndZones.Zone.MARGIN) sink.add(s + "-cairn", List.of(view(end, x, y - 1, z, 9, 3, 100)), 160, null);
                if (b[1] == EndZones.Zone.MARGIN) { // the land round its well, from the air
                    var near = EndLattice.wells(end.getSeed()).near(x, z, 400);
                    if (!near.isEmpty()) sink.add(s + "-well", List.of(view(end, near.get(0).x() + 0.5, 70, near.get(0).z() + 0.5, 95, 75, 200)), 320, null);
                }
                sink.add(s + "-side", List.of(view(end, x, y + 3, z, 30, 7, 135)), 160, null);
                sink.add(s + "-eye", List.of(tp(x, y + 0.2, z, x - 30, y + 4, z - 30)), 120, null);
                if (b[1] == EndZones.Zone.RIBBON) { // a big wind fin from across the wind, and from up it
                    int big = 11 + 4 * k;
                    var fin = io.github.rowena151.endoverhaul.worldgen.RibbonEdgeFeature.fins(l, at[0], at[2], 60 + 60 * k).stream().filter(f -> f.shape().height >= big && f.shape().eye).findFirst().orElse(null);
                    if (fin != null) {
                        double across = OpenLandConfig.windDegrees() + 90;
                        sink.add(s + "-fin", List.of(view(end, fin.x() + 0.5, fin.y() + 7, fin.z() + 0.5, 28, 4, across)), 320, null);
                        sink.add(s + "-fin-near", List.of(view(end, fin.x() + 0.5, fin.y() + 6, fin.z() + 0.5, 17, -2, across + 140)), 120, null);
                        sink.add(s + "-lee", List.of(view(end, fin.x() + 0.5, fin.y() + 3, fin.z() + 0.5, 20, 5, OpenLandConfig.windDegrees() + 25)), 120, null); // its drift, from downwind
                        sink.add(s + "-fin-far", List.of(view(end, fin.x() + 0.5, fin.y() + 8, fin.z() + 0.5, 60, 14, across + 30)), 320, null);
                    }
                }
                if (b[1] == EndZones.Zone.WASTES) { // the greatest wind ridge near by, from over it, beside it and before its nose
                    List<io.github.rowena151.endoverhaul.terrain.WindRidge> ridges = new java.util.ArrayList<>();
                    io.github.rowena151.endoverhaul.terrain.WindRidge.near(OpenLandConfig.ridges(), l.seed(), x, z, 320, ridges);
                    ridges.removeIf(r -> { // on level land, where its own shape shows
                        int lo = 999, hi = 0;
                        for (int side = -1; side <= 1; side += 2) for (int way = -1; way <= 1; way++) {
                            int gx = (int) Math.floor(r.x() - side * r.windZ() * (r.width() + 4) + way * 9 * r.windX()), gz = (int) Math.floor(r.z() + side * r.windX() * (r.width() + 4) + way * 9 * r.windZ());
                            end.getChunk(gx >> 4, gz >> 4, ChunkStatus.FULL, true);
                            int g = SkyGround.height(end, Heightmap.Types.OCEAN_FLOOR, gx, gz);
                            lo = Math.min(lo, g);
                            hi = Math.max(hi, g);
                        }
                        int top = SkyGround.height(end, Heightmap.Types.OCEAN_FLOOR, (int) Math.floor(r.x()), (int) Math.floor(r.z()));
                        return lo < 50 || hi - lo > 2 || top - lo < 1 || top - lo > 5;
                    });
                    ridges.sort(java.util.Comparator.comparingDouble(r -> -r.height()));
                    EndOverhaul.LOGGER.info("TOUR {} wind ridges stand near {}", ridges.size(), s);
                    if (!ridges.isEmpty()) {
                        var r = ridges.get(0);
                        double ry = SkyGround.height(end, Heightmap.Types.OCEAN_FLOOR, (int) Math.floor(r.x()), (int) Math.floor(r.z())), wind = OpenLandConfig.windDegrees();
                        sink.add(s + "-ridge-wide", List.of(view(end, r.x(), ry, r.z(), 42, 20, wind + 120)), 320, null);
                        sink.add(s + "-ridge-side", List.of(view(end, r.x(), ry, r.z(), 15, 3, wind + 80)), 160, null);
                        sink.add(s + "-ridge-nose", List.of(view(end, r.x(), ry, r.z(), 20, 3, wind + 205)), 120, null);
                    }
                }
                if (b[1] == EndZones.Zone.OBSIDIAN) { // the widest sheet of melted glass near by, from two sides
                    int[] sheet = null;
                    int most = 0;
                    for (int gx = at[0] - 64; gx <= at[0] + 64; gx += 3) for (int gz = at[2] - 64; gz <= at[2] + 64; gz += 3) {
                        int gy = SkyGround.height(end, Heightmap.Types.WORLD_SURFACE, gx, gz) - 1, glass = 0;
                        for (BlockPos q : BlockPos.betweenClosed(gx - 5, gy - 1, gz - 5, gx + 5, gy + 1, gz + 5)) {
                            var st = end.getBlockState(q);
                            if ((st.is(net.minecraft.world.level.block.Blocks.OBSIDIAN) || st.is(net.minecraft.world.level.block.Blocks.CRYING_OBSIDIAN)) && end.getBlockState(q.above()).isAir()) glass++;
                        }
                        if (glass <= most) continue;
                        most = glass;
                        sheet = new int[] {gx, gy, gz};
                    }
                    if (sheet != null) {
                        sink.add(s + "-glass", List.of(view(end, sheet[0] + 0.5, sheet[1] + 1, sheet[2] + 0.5, 13, 5, 160)), 320, null);
                        sink.add(s + "-glass-low", List.of(view(end, sheet[0] + 0.5, sheet[1] + 1, sheet[2] + 0.5, 9, 2.2, 290)), 120, null);
                    }
                }
                if (b[1] == EndZones.Zone.OBSIDIAN) { // waves of frozen glass, from before the break, from behind and from under the crest
                    int w = 0;
                    for (BlockPos p : io.github.rowena151.endoverhaul.gametest.GlassWaveSmoke.look(end, l, at[0], at[2], 3).standing()) {
                        double way = Math.toDegrees(io.github.rowena151.endoverhaul.patchbiome.BladeFan.flow(end.getSeed(), p.getX(), p.getZ(), OpenLandConfig.flowScale()));
                        String ws = s + "-wave-" + (++w);
                        sink.add(ws, List.of(view(end, p.getX() + 0.5, p.getY() + 4, p.getZ() + 0.5, 15, 2, way + 40)), 320, null);
                        sink.add(ws + "-end", List.of(view(end, p.getX() + 0.5, p.getY() + 4, p.getZ() + 0.5, 14, 1, way + 88)), 120, null);
                        sink.add(ws + "-under", List.of(tp(p.getX() + 0.5, p.getY() + 1.2, p.getZ() + 0.5, p.getX() + 0.5 + 9 * Math.cos(Math.toRadians(way + 60)), p.getY() + 4, p.getZ() + 0.5 + 9 * Math.sin(Math.toRadians(way + 60)))), 120, null);
                    }
                }
                if (b[1] == EndZones.Zone.OBSIDIAN) { // a burst islet, from off and from inside the break; and a trail of splinters
                    int[] burst = find(end, at, 130, (cx, cy, cz) -> {
                        for (int cd = 0; cd < 14; cd++) {
                            BlockPos c = new BlockPos(cx, cy - cd, cz);
                            if (cy - cd > 30 && end.getBlockState(c).is(io.github.rowena151.endoverhaul.registry.ModHoard.HOARD_CRYSTAL.get())
                                    && net.minecraft.core.Direction.Plane.HORIZONTAL.stream().anyMatch(d -> end.getBlockState(c.relative(d)).isAir())) return cy - cd;
                        }
                        return Integer.MIN_VALUE;
                    });
                    EndOverhaul.LOGGER.info("TOUR burst islet at {}", java.util.Arrays.toString(burst));
                    if (burst != null) for (int a = 0; a < 2; a++) { // from off and up, with the open break before it
                        double best = 0, deep = -1;
                        for (int yaw = 0; yaw < 360; yaw += 10) {
                            double ca = Math.toRadians(yaw), free = 0;
                            while (free < 24 && end.getBlockState(BlockPos.containing(burst[0] + 0.5 + Math.cos(ca) * (free + 1.5), burst[1] + 0.5 + free * 0.35, burst[2] + 0.5 + Math.sin(ca) * (free + 1.5))).isAir()) free++;
                            if (free > deep) {
                                deep = free;
                                best = yaw;
                            }
                        }
                        sink.add(s + "-burst-" + a, List.of(view(end, burst[0] + 0.5, burst[1] + 1, burst[2] + 0.5, 13 + 9 * a, 5 + 4 * a, best)), a == 0 ? 320 : 120, null);
                    }
                }
                if (k == 1) sink.add(s + "-gust", List.of(tp(x, y + 1.2, z, x - 20, y + 2, z + 30)), 140, null);
                sink.add(s + "-eye-back", List.of(tp(x, y + 0.2, z, x + 30, y + 3, z + 20)), 80, null);
            }
        }
        if (onlys.stream().anyMatch(o -> o.startsWith("open-lift"))) lift(end, l, sink);
        sink.add("open-done", List.of("gamerule doMobSpawning true"), 5, () -> {
            OpenAir.tourGust = -1;
            Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = false);
        });
    }

    /** {@code open-lift}: glides along a Ribbon's windward edge, nose level, and logs its height and the wind's lift ({@link WindLift}). */
    private static void lift(ServerLevel end, ClusterLattice l, VisualPassTour.Sink sink) {
        int[] p = io.github.rowena151.endoverhaul.gametest.VerticalTerrainSmoke.ribbonSpot(l);
        double wind = Math.toRadians(OpenLandConfig.windDegrees()), wx = Math.cos(wind), wz = Math.sin(wind);
        for (int d = 0; p != null && d < 60; d++) {
            double x = p[0] + 0.5 - wx * d, z = p[1] + 0.5 - wz * d;
            for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) end.getChunk(((int) Math.floor(x) >> 4) + i, ((int) Math.floor(z) >> 4) + j, ChunkStatus.FULL, true);
            WindLift.Wall w = WindLift.wall(end, x, z);
            if (w.turn() < 0.9 || SkyGround.height(end, Heightmap.Types.OCEAN_FLOOR, (int) Math.floor(x), (int) Math.floor(z)) > 40) continue;
            sink.add("open-lift-go", List.of("gamemode survival @s", "item replace entity @s armor.chest with elytra",
                    tp(x, w.top() + 6, z, x - wz * 30, w.top() + 7.62, z + wx * 30)), 120, () -> Minecraft.getInstance().execute(() -> gliding = 110));
            sink.add("open-lift-done", List.of("gamemode spectator @s"), 10, null);
            return;
        }
        EndOverhaul.LOGGER.info("TOUR open-lift: no windward edge found");
    }

    /** Ticks of {@link #lift}'s glide left. */
    private static int gliding;

    static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post e) {
        var p = Minecraft.getInstance().player;
        if (gliding <= 0 || p == null) return;
        gliding--;
        if (!p.isFallFlying()) {
            p.startFallFlying();
            p.connection.send(new net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket(p, net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action.START_FALL_FLYING));
            Vec3 way = p.getLookAngle();
            p.setDeltaMovement(way.x * 0.7, 0, way.z * 0.7);
        }
        if (WindLift.wall(p.level(), p.getX(), p.getZ()).turn() <= 0) { // lost the edge: turn back to it, as a player would
            double wind = Math.toRadians(OpenLandConfig.windDegrees()), wx = Math.cos(wind) * 12, wz = Math.sin(wind) * 12;
            for (int way : new int[] {1, -1})
                if (WindLift.wall(p.level(), p.getX() + wx * way, p.getZ() + wz * way).turn() > 0) {
                    Vec3 look = p.getLookAngle();
                    p.setYRot(p.getYRot() + 3 * (float) Math.signum((look.x * wz - look.z * wx) * way));
                    break;
                }
        }
        if (gliding % 5 == 0)
            EndOverhaul.LOGGER.info("TOUR LIFT y {} climb {} speed {} lift {}", String.format(Locale.ROOT, "%.1f", p.getY()), String.format(Locale.ROOT, "%.3f", p.getDeltaMovement().y),
                    String.format(Locale.ROOT, "%.2f", p.getDeltaMovement().horizontalDistance()), String.format(Locale.ROOT, "%.2f", WindLift.strength(p.level(), p.getX(), p.getY(), p.getZ())));
    }

    /** The {@code k}th place looked at for a biome: an island top well inside it (x, feet y, z), or null. */
    private static int[] spot(ServerLevel end, ClusterLattice l, EndZones.Zone zone, String biome, int k) {
        var c = l.cluster(k, 0);
        int e = l.settings().endScale();
        int[] p;
        long seed = end.getSeed();
        if (zone == EndZones.Zone.RIBBON) p = io.github.rowena151.endoverhaul.gametest.VerticalTerrainSmoke.ribbonSpot(l);
        // the second First Margin spot lies on the walk out from a well, the second Wastes spot in a field of wind stacks
        else p = PatchSearch.nearest(l, c.centerX() * e, c.centerZ() * e, zone, 120000, 40, (x, z) -> !EndBiomes.inDomain(l, x, z)
                && (k == 0 || zone != EndZones.Zone.MARGIN || !EndLattice.wells(seed).near(x, z, 90).isEmpty())
                && (k == 0 || zone != EndZones.Zone.WASTES || io.github.rowena151.endoverhaul.worldgen.RoughWastesFeature.stackField(seed, x, z)));
        if (p == null) return null;
        if (k == 1 && zone == EndZones.Zone.RIBBON) return find(end, p, 80, (x, y, z) -> rise(end, x, y, z) >= 4 ? y : Integer.MIN_VALUE);
        if (k == 1 && zone == EndZones.Zone.MARGIN) {
            int[] cairn = find(end, p, 96, (x, y, z) -> {
                for (int d = 0; d < 4; d++) if (end.getBlockState(new BlockPos(x, y - d, z)).is(io.github.rowena151.endoverhaul.registry.ModEndStone.CHISELED_END_STONE_BRICKS.get())) return y;
                return Integer.MIN_VALUE;
            });
            if (cairn != null) return cairn;
        }
        int[] best = null;
        double bd = Double.MAX_VALUE;
        for (int x = p[0] - 40; x <= p[0] + 40; x += 2)
            for (int z = p[1] - 40; z <= p[1] + 40; z += 2) {
                end.getChunk(x >> 4, z >> 4, ChunkStatus.FULL, true);
                int y = SkyGround.height(end, Heightmap.Types.OCEAN_FLOOR, x, z);
                if (y < 40 || !end.getBiome(new BlockPos(x, y, z)).unwrapKey().map(b -> b.location().getPath().equals(biome)).orElse(false)) continue;
                double d = Math.hypot(x - p[0], z - p[1]);
                if (d < bd) {
                    bd = d;
                    best = new int[] {x, y, z};
                }
            }
        return best;
    }

    /** What a search wants of a column whose top is {@code y}: the height to look at, or MIN_VALUE. */
    private interface Want {
        int at(int x, int y, int z);
    }

    /** The wanted column nearest {@code p} within {@code range}, generating the land as it goes, or null. */
    private static int[] find(ServerLevel end, int[] p, int range, Want want) {
        int[] best = null;
        int pz = p[p.length - 1]; // p is x, z or x, y, z
        double bd = Double.MAX_VALUE;
        for (int x = p[0] - range; x <= p[0] + range; x++)
            for (int z = pz - range; z <= pz + range; z++) {
                double d = Math.hypot(x - p[0], z - pz);
                if (d >= bd) continue;
                end.getChunk(x >> 4, z >> 4, ChunkStatus.FULL, true);
                int y = SkyGround.height(end, Heightmap.Types.OCEAN_FLOOR, x, z), to = y < 40 ? Integer.MIN_VALUE : want.at(x, y, z);
                if (to == Integer.MIN_VALUE) continue;
                bd = d;
                best = new int[] {x, to, z};
            }
        return best;
    }

    /** How far the Ribbon's rock at a column stands over the walk 7 blocks off, if a curl joins the two. */
    private static int rise(ServerLevel end, int x, int y, int z) {
        if (!end.getBiome(new BlockPos(x, y, z)).unwrapKey().map(b -> b.location().getPath().equals("ribbons")).orElse(false)) return 0;
        for (int d = 1; d < 5; d++) if (end.getBlockState(new BlockPos(x, y - d, z)).isAir()) return 0;
        int walk = 0;
        for (int[] s : new int[][] {{7, 0}, {-7, 0}, {0, 7}, {0, -7}}) {
            int h = SkyGround.height(end, Heightmap.Types.OCEAN_FLOOR, x + s[0], z + s[1]);
            if (h < y - 3 && h > y - 12) walk = Math.max(walk, y - h);
        }
        return walk;
    }

    /** A tp that sees the target from {@code dist} off and {@code up} higher, turning round from {@code yaw0} until the line is clear. */
    private static String view(ServerLevel end, double tx, double ty, double tz, double dist, double up, double yaw0) {
        Vec3 to = new Vec3(tx, ty, tz);
        String first = null;
        for (int k = 0; k < 12; k++) {
            double a = Math.toRadians(yaw0 + k * 30), ex = tx + Math.cos(a) * dist, ez = tz + Math.sin(a) * dist, ey = ty + up;
            end.getChunk((int) Math.floor(ex) >> 4, (int) Math.floor(ez) >> 4, ChunkStatus.FULL, true);
            Vec3 eye = new Vec3(ex, ey, ez);
            String cmd = tp(ex, ey - 1.62, ez, tx, ty, tz);
            if (first == null) first = cmd;
            if (!end.getBlockState(BlockPos.containing(eye)).isAir()) continue;
            var hit = end.clip(new ClipContext(eye, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, CollisionContext.empty()));
            if (hit.getType() == HitResult.Type.MISS || hit.getLocation().distanceTo(to) < 4) return cmd;
        }
        return first;
    }

    private static String tp(double x, double y, double z, double fx, double fy, double fz) {
        return String.format(Locale.ROOT, "%stp @s %.2f %.2f %.2f facing %.2f %.2f %.2f", END, x, y, z, fx, fy, fz);
    }
}
