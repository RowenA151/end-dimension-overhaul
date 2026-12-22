package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.config.DungeonConfig;
import io.github.rowena151.endoverhaul.dungeon.ArenaStyle;
import io.github.rowena151.endoverhaul.dungeon.TrialHalls;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.rift.RiftExtras;
import io.github.rowena151.endoverhaul.worldgen.CaveBiomeDensity;
import io.github.rowena151.endoverhaul.worldgen.TallTerrainDensity;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;

/**
 * Finds a place for a trial dungeon's halls ({@link TrialHalls}) in the rock under a spot: a few plans are grown each way the
 * stair could lead, and the one that lies deepest in the island is taken. Reads only the seed and the generator's noise, never
 * a chunk, so it is safe on any world-gen thread.
 */
final class TrialHallsPlan {
    private TrialHallsPlan() {}

    private static final long SALT = 0x3C6EF372FE94F82BL;
    /** Blocks between the sampled columns, over a grid shared by every plan tried. */
    private static final int GRID = 6;
    /** A plan this deep in rock is taken at once. */
    private static final double GOOD = 0.9;
    /** How many chunks from its start the game still builds a structure ({@code ChunkStatusTasks}' structure references look no farther). */
    private static final int FAR = 8;

    /** One place's columns, each read once. */
    private static final class Rock {
        private final Structure.GenerationContext ctx;
        private final Map<Long, NoiseColumn> columns = new HashMap<>();

        Rock(Structure.GenerationContext ctx) {
            this.ctx = ctx;
        }

        boolean solid(int x, int y, int z) {
            int gx = Math.floorDiv(x, GRID) * GRID, gz = Math.floorDiv(z, GRID) * GRID;
            var s = columns.computeIfAbsent(((long) gx << 32) ^ (gz & 0xFFFFFFFFL), k -> ctx.chunkGenerator().getBaseColumn(gx, gz, ctx.heightAccessor(), ctx.randomState())).getBlock(y);
            return !s.isAir() && s.getFluidState().isEmpty();
        }
    }

    /**
     * The halls under a court whose gate (or, with none, whose way in) stands at (x, z); null where the island is too thin
     * for them or something else already lies there, or where the seed leaves the spot an open arena.
     */
    static List<TrialHallsPiece> plan(Structure.GenerationContext ctx, long seed, int x, int z, RiftExtras.Extra gate, ArenaStyle style, boolean alive) {
        SplittableRandom r = new SplittableRandom(seed ^ SALT ^ x * 0x9E3779B97F4A7C15L ^ z * 0xC2B2AE3D27D4EB4FL);
        if (r.nextDouble() < DungeonConfig.openArenaShare()) return null;
        Rock rock = new Rock(ctx);
        ClusterLattice l = EndLattice.forSeed(seed);
        TrialHalls.Rules rules = new TrialHalls.Rules(DungeonConfig.secondChamberChance(), DungeonConfig.minSideRooms(), DungeonConfig.maxSideRooms());
        int first = r.nextInt(4), tries = DungeonConfig.hallTries();
        Fit best = null;
        // a gate stands where its pair leads; a free-standing court may look round for better ground
        int spots = gate == null ? DungeonConfig.courtSpots() : 1;
        for (int i = 0; i < spots; i++) {
            double a = i * 2.399963, out = i == 0 ? 0 : 14 + 10 * Math.sqrt(i);
            int sx = x + (int) Math.round(Math.cos(a) * out), sz = z + (int) Math.round(Math.sin(a) * out);
            for (int d = 0; d < 4; d++) {
                int dir = (first + d) % 4;
                BlockPos head = head(ctx, sx, sz, dir);
                long[] seeds = r.longs(tries).toArray();
                if (head == null) continue;
                for (long s : seeds) {
                    Fit fit = fit(rock, l, ctx.chunkPos(), head, TrialHalls.grow(s, dir, rules), DungeonConfig.hallSolidGround());
                    if (fit != null && (best == null || fit.rock() > best.rock())) best = fit;
                }
                if (best != null && best.rock() > GOOD) return TrialHallsPiece.of(best.start(), seed, best.rooms(), style, alive, gate);
            }
        }
        // where a gate leads, there is a dungeon: over the void or a thin shelf its halls hang in a knot of End Stone of their own
        for (int d = 0; d < 4 && best == null && gate != null; d++) {
            int dir = (first + d) % 4;
            for (long s : r.longs(tries).toArray()) {
                Fit fit = fit(rock, l, ctx.chunkPos(), hanging(ctx, x, z, dir), TrialHalls.grow(s, dir, rules), 0);
                if (fit != null && (best == null || fit.rock() > best.rock())) best = fit;
            }
        }
        return best == null ? null : TrialHallsPiece.of(best.start(), seed, best.rooms(), style, alive, gate);
    }

    /** A plan that can be built, and the share of its place that is rock already. */
    private record Fit(BlockPos start, List<TrialHalls.Room> rooms, double rock) {}

    /** The first step of the way down, on the court's floor, when the stair leads off {@code dir}; null where the court has no fair ground. */
    private static BlockPos head(Structure.GenerationContext ctx, int x, int z, int dir) {
        int lowest = RiftOutpostStructure.groundFloor(ctx), n = 0;
        int[] ys = new int[7];
        int[] g = TrialHalls.turn(dir, 0, -TrialHallsPiece.GATE);
        int r = TrialHallsPiece.COURT_R;
        for (int[] c : new int[][] {{0, 0}, {-r, 2}, {r, 2}, {0, -3}, {0, 5}, {0, 10}, {0, 14}}) {
            int[] t = TrialHalls.turn(dir, c[0], c[1]);
            int y = ctx.chunkGenerator().getFirstOccupiedHeight(x + t[0], z + t[1], Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
            if (y <= lowest) return null;
            ys[n++] = y;
        }
        java.util.Arrays.sort(ys);
        if (ys[6] - ys[0] > DungeonConfig.courtSlope()) return null;
        // set into the slope rather than on it: a step under its upper part
        return new BlockPos(x + g[0], ys[4], z + g[1]);
    }

    /** As {@link #head}, whatever the ground: on the highest of it, or at the hanging gates' height where most of it is void. */
    private static BlockPos hanging(Structure.GenerationContext ctx, int x, int z, int dir) {
        int lowest = RiftOutpostStructure.groundFloor(ctx), land = 0, top = lowest;
        int[] g = TrialHalls.turn(dir, 0, -TrialHallsPiece.GATE);
        int r = TrialHallsPiece.COURT_R;
        for (int[] c : new int[][] {{0, 0}, {-r, 2}, {r, 2}, {0, 5}, {0, 10}}) {
            int[] t = TrialHalls.turn(dir, c[0], c[1]);
            int y = ctx.chunkGenerator().getFirstOccupiedHeight(x + t[0], z + t[1], Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
            if (y <= lowest) continue;
            land++;
            top = Math.max(top, y);
        }
        return new BlockPos(x + g[0], land >= 3 ? top : io.github.rowena151.endoverhaul.config.EndOverhaulConfig.riftExtraHangY(), z + g[1]);
    }

    /** The plan laid at {@code start}, without the side rooms that find no rock there; null if one of its other rooms doesn't, or no lesser vault is left. */
    private static Fit fit(Rock rock, ClusterLattice l, ChunkPos at, BlockPos start, List<TrialHalls.Room> plan, double need) {
        List<TrialHalls.Room> rooms = plan;
        double sum = 0;
        int n = 0;
        // from the last back: side rooms come after what they open from, so dropping one moves no other's number
        for (int i = plan.size() - 1; i >= 0; i--) {
            TrialHalls.Room room = plan.get(i);
            double in = reached(at, TrialHallsPiece.bounds(start, room)) ? solid(rock, l, start, room) : -1;
            if (in < need) {
                if (!room.kind().side()) return null;
                rooms = TrialHalls.without(rooms, i);
                continue;
            }
            sum += in;
            n++;
        }
        return rooms.stream().anyMatch(room -> room.kind().vault()) ? new Fit(start, rooms, sum / n) : null;
    }

    /** Whether a piece this big is built whole: the game builds a structure only in the chunks up to {@link #FAR} from the one it starts in. */
    private static boolean reached(ChunkPos at, BoundingBox b) {
        return b.minX() >> 4 >= at.x - FAR && b.maxX() >> 4 <= at.x + FAR && b.minZ() >> 4 >= at.z - FAR && b.maxZ() >> 4 <= at.z + FAR;
    }

    /** The share of a room's place, and of what lies right round it, that is rock already; -1 where something else lies there. The entrance comes up to the surface: only its place counts. */
    private static double solid(Rock rock, ClusterLattice l, BlockPos start, TrialHalls.Room room) {
        TrialHalls.Box b = room.inside();
        int cx = start.getX() + (b.x0() + b.x1()) / 2, cz = start.getZ() + (b.z0() + b.z1()) / 2, reach = Math.max(b.x1() - b.x0(), b.z1() - b.z0()) / 2 + 4;
        if (!clear(l, cx, cz, reach)) return -1;
        if (room.parent() < 0) return 1;
        int in = 0, n = 0;
        for (int x = b.x0() - 1; ; x = Math.min(b.x1() + 1, x + GRID)) {
            for (int z = b.z0() - 1; ; z = Math.min(b.z1() + 1, z + GRID)) {
                for (int y = b.y0() - 2; y <= b.y1() + 3; y += 3) {
                    n++;
                    if (rock.solid(start.getX() + x, start.getY() + y, start.getZ() + z)) in++;
                }
                if (z >= b.z1() + 1) break;
            }
            if (x >= b.x1() + 1) break;
        }
        return in / (double) n;
    }

    /** Whether a room this far across may lie here: clear of the caves' rooms, Keepers' dungeons, wells, Big Spires, cities and Relays. */
    private static boolean clear(ClusterLattice l, int x, int z, int reach) {
        if (CaveBiomeDensity.sites(l).nearRoom(x, z, reach + 2)) return false;
        int far = reach + 6;
        if (TallTerrainDensity.wellDistance(l, x, z, far) < far || TallTerrainDensity.spireDistance(l, x, z) < reach) return false;
        return TallTerrainDensity.builtDistance(l, x, z, far) >= far;
    }
}
