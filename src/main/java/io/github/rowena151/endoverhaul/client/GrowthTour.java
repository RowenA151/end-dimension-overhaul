package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.gametest.FenSmoke;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.patchbiome.PatchSearch;
import io.github.rowena151.endoverhaul.worldgen.EndBiomes;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.AABB;

/**
 * Dev-only stops for the growing biomes (docs/11): the Chorus Grove, Void Kelp Forest, Duskcap Forest and Breath Fen, each
 * at the nearest patch in a living domain, from above, from four sides at eye height, and up close. Logs the creatures
 * that came while a player stood there. Run with {@code scripts/tour.sh grow} (or {@code grow-fen}, {@code grow-grove},
 * {@code grow-kelp}, {@code grow-duskcap}).
 */
final class GrowthTour {
    private GrowthTour() {}

    private static final String END = "execute in minecraft:the_end run ";

    static void stops(MinecraftServer server, List<String> onlys, VisualPassTour.Sink sink) {
        // Chunks and blocks are read on the server's thread; the stops are handed over after.
        List<Runnable> out = new ArrayList<>();
        server.submit(() -> {
            build(server, onlys, (n, c, w, a) -> out.add(() -> sink.add(n, c, w, a)));
        }).join();
        out.forEach(Runnable::run);
    }

    private static void build(MinecraftServer server, List<String> onlys, VisualPassTour.Sink sink) {
        ServerLevel end = server.getLevel(Level.END);
        ClusterLattice l = EndLattice.get(server);
        int e = l.settings().endScale();
        double sx = l.cluster(0, 0).centerX() * e, sz = l.cluster(0, 0).centerZ() * e;
        sink.add("grow-go", List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "time set noon", "effect clear @s", "gamerule doMobSpawning true"),
                40, () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = true));
        Object[][] biomes = {{"grove", EndZones.Zone.GROVE}, {"kelp", EndZones.Zone.DEEP}, {"kelpwild", EndZones.Zone.DEEP}, {"duskcap", EndZones.Zone.MUSHROOM}, {"fen", EndZones.Zone.FEN}};
        for (Object[] b : biomes) {
            String name = "grow-" + b[0] + "-";
            if (onlys.stream().noneMatch(o -> name.startsWith(o) || o.startsWith(name))) continue;
            EndZones.Zone zone = (EndZones.Zone) b[1];
            int[] at = zone == EndZones.Zone.FEN ? FenSmoke.spot(l, 80000, true)
                    : PatchSearch.nearest(l, sx, sz, zone, 80000, 40, (x, z) -> name.contains("wild") ? !EndBiomes.inDomain(l, x, z) : EndBiomes.potential(l, x, z) > 0.6);
            if (at == null) {
                EndOverhaul.LOGGER.info("TOUR {} no spot", name);
                continue;
            }
            for (int i = -4; i <= 4; i++) for (int j = -4; j <= 4; j++) end.getChunk((at[0] >> 4) + i, (at[1] >> 4) + j, ChunkStatus.FULL, true);
            int x = at[0], z = at[1], y = floor(end, x, z);
            for (int d = 1; y == Integer.MIN_VALUE && d < 32; d++)
                for (int[] o : new int[][] {{d, 0}, {-d, 0}, {0, d}, {0, -d}}) if (y == Integer.MIN_VALUE && floor(end, at[0] + o[0], at[1] + o[1]) != Integer.MIN_VALUE) {
                    x = at[0] + o[0];
                    z = at[1] + o[1];
                    y = floor(end, x, z);
                }
            EndOverhaul.LOGGER.info("TOUR {} at {} {} {}", name, x, y, z);
            int fx = x, fy = y, fz = z;
            sink.add(name + "arrive", List.of(tp(x - 40.5, y + 34, z - 34.5, x, y, z)), 400, null);
            sink.add(name + "above", List.of(tp(x - 40.5, y + 34, z - 34.5, x, y, z)), 40, null);
            int k = 0;
            for (int[] o : new int[][] {{-17, -9}, {12, -16}, {16, 13}, {-11, 17}}) {
                int[] stand = stand(end, x + o[0], z + o[1], y);
                if (stand == null) continue;
                sink.add(name + "eye-" + ++k, List.of(tp(stand[0] + 0.5, stand[1] + 1, stand[2] + 0.5, x, y + 5, z)), 60, null);
            }
            // Stand there in the flesh a while, so what lives here comes; then list it.
            int[] s = stand(end, x, z, y);
            if (s == null) s = new int[] {x, y, z};
            sink.add(name + "wait", List.of("gamemode creative @s", tp(s[0] + 0.5, s[1] + 0.1, s[2] + 0.5, x + 12, y + 3, z + 5)), 600, null);
            sink.add(name + "low", List.of("gamemode spectator @s", tp(s[0] + 0.5, s[1] + 0.2, s[2] + 0.5, x - 12, y + 1.5, z + 5)), 40, () -> server.execute(() -> {
                Map<String, Integer> n = new TreeMap<>();
                for (var mob : end.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, new AABB(new BlockPos(fx, fy, fz)).inflate(80)))
                    n.merge(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).getPath(), 1, Integer::sum);
                EndOverhaul.LOGGER.info("TOUR {} life within 80: {}", name, n);
            }));
            if (zone == EndZones.Zone.MUSHROOM) sprouts(end, name, x, y, z, sink);
            if (zone == EndZones.Zone.GROVE) {
                var floor = io.github.rowena151.endoverhaul.gametest.GroveFloorSmoke.look(end, l, x, z);
                for (int n = 0; n < Math.min(3, floor.fallen().size()); n++) {
                    BlockPos t = floor.fallen().get(n);
                    boolean alongX = end.getBlockState(t).getValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS) == net.minecraft.core.Direction.Axis.X;
                    sink.add(name + "fallen-" + (n + 1), List.of(tp(t.getX() + (alongX ? 2.5 : 9.5), t.getY() + 1.5, t.getZ() + (alongX ? 9.5 : 2.5), t.getX(), t.getY(), t.getZ())), 160, null);
                    sink.add(name + "fallen-over-" + (n + 1), List.of(tp(t.getX() - 6.5, t.getY() + 6, t.getZ() - 6.5, t.getX(), t.getY(), t.getZ())), 40, null);
                }
                for (int n = 0; n < Math.min(3, floor.young().size()); n++) {
                    BlockPos t = floor.young().get(n);
                    sink.add(name + "young-" + (n + 1), List.of(tp(t.getX() + 6.5, t.getY() + 1, t.getZ() + 4.5, t.getX() + 0.5, t.getY() + 2, t.getZ() + 0.5)), 100, null);
                }
            }
            if (zone == EndZones.Zone.FEN) {
                int n = 0;
                for (BlockPos at2 : FenSmoke.trunks(end, x, z, 3)) {
                    sink.add(name + "trunk-" + ++n, List.of(tp(at2.getX() + 8.5, at2.getY() + 3.5, at2.getZ() + 7.5, at2.getX(), at2.getY(), at2.getZ())), 160, null);
                    sink.add(name + "trunk-over-" + n, List.of(tp(at2.getX() - 6.5, at2.getY() + 10, at2.getZ() - 7.5, at2.getX(), at2.getY(), at2.getZ())), 40, null);
                }
            }
            if (zone == EndZones.Zone.DEEP) kelpGrove(end, name, x, y, z, sink);
            sink.add(name + "far", List.of(tp(x + 90.5, y + 12, z + 60.5, x, y, z)), 200, null);
        }
    }

    /** In the thick of the nearest grove of tall kelp: four ways round from its floor, up along a stalk, and from over it. */
    private static void kelpGrove(ServerLevel end, String name, int x, int y, int z, VisualPassTour.Sink sink) {
        int[] best = null;
        int most = 0;
        for (int dx = -48; dx <= 48; dx += 4)
            for (int dz = -48; dz <= 48; dz += 4) {
                int[] s = stand(end, x + dx, z + dz, y);
                if (s == null) continue;
                int n = 0;
                for (BlockPos p : BlockPos.betweenClosed(s[0] - 14, s[1] + 10, s[2] - 14, s[0] + 14, s[1] + 10, s[2] + 14))
                    if (end.getBlockState(p).is(io.github.rowena151.endoverhaul.registry.ModWorldgen.TENDRIL_MAT.get())) n++;
                if (n <= most) continue;
                most = n;
                best = s;
            }
        if (best == null) return;
        double bx = best[0] + 0.5, by = best[1] + 0.1, bz = best[2] + 0.5;
        // two runners: mat with a man's height of open air under it, and nothing over it
        var mat = io.github.rowena151.endoverhaul.registry.ModWorldgen.TENDRIL_MAT.get();
        List<BlockPos> runners = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(x - 48, y - 6, z - 48, x + 48, y + 14, z + 48)) {
            if (runners.size() == 2) break;
            if (!end.getBlockState(p).is(mat) || !end.getBlockState(p.below(4)).isAir() || !end.getBlockState(p.below(5)).is(net.minecraft.world.level.block.Blocks.END_STONE)) continue;
            boolean open = true;
            for (int k = 1; k < 7; k++) open &= end.getBlockState(p.above(k)).isAir();
            if (open && runners.stream().noneMatch(q -> q.closerThan(p, 14))) runners.add(p.immutable());
        }
        double w = Math.toRadians(io.github.rowena151.endoverhaul.config.OpenLandConfig.windDegrees());
        for (int k = 0; k < runners.size(); k++) {
            BlockPos p = runners.get(k);
            sink.add(name + "runner-" + (k + 1), List.of(tp(p.getX() + 0.5 - Math.sin(w) * 11, p.getY() - 2, p.getZ() + 0.5 + Math.cos(w) * 11, p.getX() + 0.5, p.getY() - 1.5, p.getZ() + 0.5)), 100, null);
        }
        for (int k = 0; k < 4; k++) sink.add(name + "grove-" + (k + 1), List.of(tp(bx, by, bz, bx + (k == 0 ? 16 : k == 2 ? -16 : 3), by + 6, bz + (k == 1 ? 16 : k == 3 ? -16 : 3))), 60, null);
        sink.add(name + "grove-up", List.of(tp(bx, by, bz, bx + 8, by + 16, bz + 4)), 40, null);
        sink.add(name + "grove-over", List.of(tp(bx - 30, by + 26, bz - 26, bx, by + 6, bz)), 100, null);
    }

    /** The forest floor's thickest stands of Duskcap Sprouts, from eye height and from over them. */
    private static void sprouts(ServerLevel end, String name, int x, int y, int z, VisualPassTour.Sink sink) {
        var floor = io.github.rowena151.endoverhaul.gametest.DuskcapFloorSmoke.look(end, EndLattice.forSeed(end.getSeed()), x, z);
        for (int k = 0; k < Math.min(3, floor.fallen().size()); k++) { // the fallen giants, from beside and from above
            BlockPos at = floor.fallen().get(k);
            boolean alongX = end.getBlockState(at).getValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS) == net.minecraft.core.Direction.Axis.X;
            sink.add(name + "fallen-" + (k + 1), List.of(tp(at.getX() + (alongX ? 5.5 : 13.5), at.getY() + 3, at.getZ() + (alongX ? 13.5 : 5.5), at.getX(), at.getY() + 1, at.getZ())), 160, null);
            sink.add(name + "fallen-over-" + (k + 1), List.of(tp(at.getX() - 11, at.getY() + 12, at.getZ() - 11, at.getX(), at.getY(), at.getZ())), 40, null);
        }
        for (int k = 0; k < Math.min(2, floor.rings().size()); k++) {
            BlockPos at = floor.rings().get(k);
            sink.add(name + "ring-" + (k + 1), List.of(tp(at.getX() + 10.5, at.getY() + 2.5, at.getZ() + 3.5, at.getX(), at.getY(), at.getZ())), 160, null);
            sink.add(name + "ring-over-" + (k + 1), List.of(tp(at.getX() + 7.5, at.getY() + 11, at.getZ() + 0.5, at.getX(), at.getY(), at.getZ())), 40, null);
        }
        List<BlockPos> all = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(x - 48, y - 12, z - 48, x + 48, y + 20, z + 48))
            if (end.getBlockState(p).is(io.github.rowena151.endoverhaul.registry.ModPatchBiomes.DUSKCAP_SPROUTS.get())) all.add(p.immutable());
        for (int k = 1; k <= 3 && !all.isEmpty(); k++) {
            BlockPos best = all.get(0);
            long most = -1;
            for (BlockPos p : all) {
                long n = all.stream().filter(q -> q.closerThan(p, 7) && Math.abs(q.getY() - p.getY()) < 2).count();
                if (n > most && stand(end, p.getX() + 7, p.getZ() + 5, p.getY()) != null) {
                    most = n;
                    best = p;
                }
            }
            BlockPos at = best;
            int[] s = stand(end, at.getX() + 7, at.getZ() + 5, at.getY());
            if (s == null) return;
            sink.add(name + "sprouts-" + k, List.of(tp(s[0] + 0.5, s[1] + 0.3, s[2] + 0.5, at.getX(), at.getY() + 0.5, at.getZ())), 60, null);
            sink.add(name + "sprouts-over-" + k, List.of(tp(at.getX() + 6.5, at.getY() + 7, at.getZ() + 0.5, at.getX(), at.getY(), at.getZ())), 30, null);
            all.removeIf(q -> q.closerThan(at, 16));
        }
    }

    /** The y of the first open block over the island ground at (x, z), under any crown or cap; {@code MIN_VALUE} over the void. */
    private static int floor(ServerLevel end, int x, int z) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, 0, z);
        for (int y = 140; y > 20; y--) {
            var st = end.getBlockState(p.setY(y));
            if ((st.is(net.minecraft.world.level.block.Blocks.END_STONE) || st.is(net.minecraft.world.level.block.Blocks.MYCELIUM)
                    || st.is(io.github.rowena151.endoverhaul.registry.ModBloom.BREATH_MOSS.get())) && end.getBlockState(p.setY(y + 1)).getCollisionShape(end, p).isEmpty())
                return y + 1;
        }
        return Integer.MIN_VALUE;
    }

    /** Open ground for the camera near (x, z), within 8 of the height {@code near}: three blocks of air and nothing right beside them. Returns x, y, z or null. */
    private static int[] stand(ServerLevel end, int x, int z, int near) {
        for (int d = 0; d < 9; d++)
            for (int dx = -d; dx <= d; dx++)
                for (int dz = -d; dz <= d; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != d) continue;
                    int y = floor(end, x + dx, z + dz);
                    if (y == Integer.MIN_VALUE || Math.abs(y - near) > 8) continue;
                    boolean open = true;
                    for (BlockPos p : BlockPos.betweenClosed(x + dx - 1, y + 1, z + dz - 1, x + dx + 1, y + 3, z + dz + 1)) open &= end.getBlockState(p).isAir();
                    if (open) return new int[] {x + dx, y, z + dz};
                }
        return null;
    }

    private static String tp(double x, double y, double z, double fx, double fy, double fz) {
        return END + "tp @s " + x + " " + y + " " + z + " facing " + fx + " " + fy + " " + fz;
    }
}
