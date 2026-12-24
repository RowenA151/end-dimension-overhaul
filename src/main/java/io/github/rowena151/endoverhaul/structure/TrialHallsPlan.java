package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.city.CityState;
import io.github.rowena151.endoverhaul.city.EndCities;
import io.github.rowena151.endoverhaul.config.DungeonConfig;
import io.github.rowena151.endoverhaul.config.UndercroftConfig;
import io.github.rowena151.endoverhaul.dungeon.ArenaStyle;
import io.github.rowena151.endoverhaul.dungeon.HallsPurpose;
import io.github.rowena151.endoverhaul.dungeon.TrialHalls;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.Satellite;
import io.github.rowena151.endoverhaul.rift.RiftExtraGates;
import io.github.rowena151.endoverhaul.rift.RiftExtras;
import io.github.rowena151.endoverhaul.worldgen.CaveBiomeDensity;
import io.github.rowena151.endoverhaul.worldgen.LandColumns;
import io.github.rowena151.endoverhaul.worldgen.TallTerrainDensity;
import io.github.rowena151.endoverhaul.worldgen.WildDungeonSites;
import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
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

    /** How far from another trial dungeon's start its halls are looked out for. */
    private static final int NEIGHBOURS = 320;
    /** Blocks between the spots of a room's place looked at for a cave close by. */
    private static final int CAVE_STEP = 4;
    /** Blocks between a court and the rim of a cave's way in: what stands over that has its foot in them. */
    private static final int COURT_CLEAR = 10;
    /** How far from its stair an undercroft's rooms may lie: under half the least way between two End Cities (11 chunks). */
    private static final int CITY_REACH = 84;
    /** Blocks an outpost's shrine or crypt takes up round its gate. */
    private static final int OUTPOST = 12;

    /** What others build near a dungeon that starts at (x, z): other dungeons' starts, and round places to leave alone. All from the seed. */
    private record Around(int x, int z, List<int[]> dungeons, List<int[]> places, ChunkPos city) {
        static Around of(ClusterLattice l, int x, int z, RiftExtras.Extra own) {
            List<int[]> dungeons = new ArrayList<>(), places = new ArrayList<>();
            double e = l.settings().endScale();
            for (WildDungeonSites.Site s : WildDungeonSites.near(l, x, z, NEIGHBOURS)) if (s.x() != x || s.z() != z) dungeons.add(new int[] {s.x(), s.z()});
            for (Cluster c : l.clustersAround(x / e, z / e, 1))
                for (Satellite sat : c.satellites()) {
                    places.add(new int[] {(int) Math.round(sat.x() * e), (int) Math.round(sat.z() * e), ArrivalRoomStructure.reach()});
                    for (RiftExtras.Extra o : RiftExtraGates.plan(l, sat)) {
                        if (o.kind().setOnUse() || o.equals(own) || Math.hypot(o.farX() - x, o.farZ() - z) > NEIGHBOURS) continue;
                        if (o.kind() == RiftExtras.Kind.DUNGEON) dungeons.add(new int[] {o.farX(), o.farZ()});
                        else places.add(new int[] {o.farX(), o.farZ(), OUTPOST});
                    }
                }
            if (UndercroftConfig.chance() > 0) for (int[] c : TallTerrainDensity.cityStarts(l, x, z, NEIGHBOURS)) if (EndCities.allowedAt(l.seed(), c[0], c[1])) dungeons.add(c);
            return new Around(x, z, dungeons, places, null);
        }

        /** What lies round the End City that starts in chunk {@code city}, seen from its stair at (x, z): the city itself is not in its own way. */
        static Around under(ClusterLattice l, int x, int z, ChunkPos city) {
            Around a = of(l, x, z, null);
            a.dungeons.removeIf(d -> d[0] >> 4 == city.x && d[1] >> 4 == city.z);
            return new Around(x, z, a.dungeons, a.places, city);
        }

        /** Whether a box, seen from above, keeps off the places to leave alone. */
        boolean clear(BoundingBox b) {
            for (int[] p : places) {
                int dx = Math.max(0, Math.max(b.minX() - p[0], p[0] - b.maxX())), dz = Math.max(0, Math.max(b.minZ() - p[1], p[1] - b.maxZ()));
                if (Math.hypot(dx, dz) < p[2]) return false;
            }
            return true;
        }

        /** Whether a room {@code reach} across round (cx, cz) is clear of them. Of two dungeons each keeps to its own half of the way between, so their halls never meet. */
        boolean clear(int cx, int cz, int reach) {
            for (int[] p : places) if (Math.hypot(cx - p[0], cz - p[1]) < p[2] + reach) return false;
            double own = Math.hypot(cx - x, cz - z);
            for (int[] d : dungeons) if (own + reach * 1.5 >= Math.hypot(cx - d[0], cz - d[1]) - reach * 1.5) return false;
            return true;
        }
    }

    /** The land to be, read at every {@link #GRID}th block. */
    private record Rock(LandColumns land) {
        Rock(Structure.GenerationContext ctx) {
            this(new LandColumns(ctx.chunkGenerator(), ctx.heightAccessor(), ctx.randomState()));
        }

        boolean solid(int x, int y, int z) {
            return land.solid(Math.floorDiv(x, GRID) * GRID, y, Math.floorDiv(z, GRID) * GRID);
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
        Around around = Around.of(l, x, z, gate);
        TrialHalls.Rules rules = new TrialHalls.Rules(DungeonConfig.secondChamberChance(), DungeonConfig.minSideRooms(), DungeonConfig.maxSideRooms(), HallsPurpose.of(style));
        int first = r.nextInt(4), tries = DungeonConfig.hallTries();
        Fit best = null;
        // a gate stands where its pair leads; a free-standing court may look round for better ground
        int spots = gate == null ? DungeonConfig.courtSpots() : 1;
        for (int i = 0; i < spots; i++) {
            double a = i * 2.399963, out = i == 0 ? 0 : 14 + 10 * Math.sqrt(i);
            int sx = x + (int) Math.round(Math.cos(a) * out), sz = z + (int) Math.round(Math.sin(a) * out);
            for (int d = 0; d < 4; d++) {
                int dir = (first + d) % 4;
                BlockPos head = head(ctx, rock, sx, sz, dir);
                long[] seeds = r.longs(tries).toArray();
                if (head == null) continue;
                for (long s : seeds) {
                    Fit fit = fit(rock, l, around, ctx.chunkPos(), head, TrialHalls.grow(s, dir, rules), DungeonConfig.hallSolidGround(), best);
                    if (fit != null && (best == null || fit.rock() > best.rock())) best = fit;
                }
                if (best != null && best.rock() > GOOD) return TrialHallsPiece.of(best.start(), seed, best.rooms(), style, alive, gate);
            }
        }
        // where a gate leads, there is a dungeon: over the void or a thin shelf its halls hang in a knot of End Stone of their own
        for (int d = 0; d < 4 && best == null && gate != null; d++) {
            int dir = (first + d) % 4;
            for (long s : r.longs(tries).toArray()) {
                Fit fit = fit(rock, l, around, ctx.chunkPos(), hanging(ctx, x, z, dir), TrialHalls.grow(s, dir, rules), 0, best);
                if (fit != null && (best == null || fit.rock() > best.rock())) best = fit;
            }
        }
        return best == null ? null : TrialHallsPiece.of(best.start(), seed, best.rooms(), style, alive, gate);
    }

    /** A plan that can be built, and the share of its place that is rock already. */
    private record Fit(BlockPos start, List<TrialHalls.Room> rooms, double rock) {}

    /**
     * The undercroft of the End City being laid out, down from {@code post}, the middle of the stair in its base floor; null
     * where the island is too thin for one or something else lies there. The first way that has the ground, from a seeded one on.
     */
    static CityUndercroft undercroft(Structure.GenerationContext ctx, BlockPos post, CityState state) {
        SplittableRandom r = new SplittableRandom(ctx.seed() ^ SALT ^ post.getX() * 0xC2B2AE3D27D4EB4FL ^ post.getZ() * 0x9E3779B97F4A7C15L);
        Rock rock = new Rock(ctx);
        ClusterLattice l = EndLattice.forSeed(ctx.seed());
        Around around = Around.under(l, post.getX(), post.getZ(), ctx.chunkPos());
        TrialHalls.Rules rules = new TrialHalls.Rules(UndercroftConfig.secondChamberChance(), UndercroftConfig.minSideRooms(), UndercroftConfig.maxSideRooms(), HallsPurpose.YARDS);
        int first = r.nextInt(4);
        Fit best = null;
        for (int t = 0; t < UndercroftConfig.tries(); t++)
            for (int d = 0; d < 4; d++) {
                int dir = (first + d) % 4;
                int[] in = TrialHalls.turn(dir, 0, -1); // the first room is told from the near side of the stair, not its middle
                Fit fit = fit(rock, l, around, ctx.chunkPos(), post.offset(in[0], 0, in[1]), TrialHalls.grow(r.nextLong(), dir, rules), UndercroftConfig.solidGround(), best);
                if (fit != null && fit.rock() > GOOD) return CityUndercroft.of(fit.start(), ctx.seed(), fit.rooms(), state);
                if (fit != null && (best == null || fit.rock() > best.rock())) best = fit;
            }
        return best == null ? null : CityUndercroft.of(best.start(), ctx.seed(), best.rooms(), state);
    }

    /** The first step of the way down, on the court's floor, when the stair leads off {@code dir}; null where the court has no fair ground. */
    private static BlockPos head(Structure.GenerationContext ctx, Rock rock, int x, int z, int dir) {
        int lowest = RiftOutpostStructure.groundFloor(ctx), n = 0;
        int[] ys = new int[7];
        int[] g = TrialHalls.turn(dir, 0, -TrialHallsPiece.GATE);
        int r = TrialHallsPiece.COURT_R;
        for (int[] c : new int[][] {{0, 0}, {-r, 2}, {r, 2}, {0, -3}, {0, 5}, {0, 10}, {0, 14}}) {
            int[] t = TrialHalls.turn(dir, c[0], c[1]);
            int y = rock.land().top(x + t[0], z + t[1]); // the sea lies below the lowest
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

    /**
     * The plan laid at {@code start}, without the side rooms that find no rock there; null if one of its other rooms doesn't, or no lesser vault is
     * left, or it can't lie better in the rock than {@code best} (null: none yet): most plans are known to lose long before all their rock is read.
     */
    private static Fit fit(Rock rock, ClusterLattice l, Around around, ChunkPos at, BlockPos start, List<TrialHalls.Room> plan, double need, Fit best) {
        boolean[] free = new boolean[plan.size()];
        int left = 0;
        for (int i = 0; i < free.length; i++) {
            TrialHalls.Room room = plan.get(i);
            free[i] = reached(at, TrialHallsPiece.bounds(start, room)) && free(l, around, start, room);
            if (free[i]) left++;
            else if (!room.kind().side()) return null;
        }
        List<TrialHalls.Room> rooms = plan;
        double sum = 0;
        int n = 0;
        // from the last back: side rooms come after what they open from, so dropping one moves no other's number
        for (int i = plan.size() - 1; i >= 0; i--) {
            double in = -1;
            if (free[i]) {
                if (best != null && (sum + left) / (n + left) < best.rock() - 1.0E-9) return null; // not even with all the rest in solid rock
                in = solid(rock, start, plan.get(i), need);
                left--;
            }
            if (in < need) {
                if (!plan.get(i).kind().side()) return null;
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

    /** Whether nothing else lies in a room's place or right round it. */
    private static boolean free(ClusterLattice l, Around around, BlockPos start, TrialHalls.Room room) {
        TrialHalls.Box b = room.inside();
        int cx = start.getX() + (b.x0() + b.x1()) / 2, cz = start.getZ() + (b.z0() + b.z1()) / 2, reach = Math.max(b.x1() - b.x0(), b.z1() - b.z0()) / 2 + 4;
        // all of it, corners, rock round it and the entrance's court (which lies before the stair, not in it) too: no cave's room or way in under that
        BoundingBox all = TrialHallsPiece.bounds(start, room);
        if (nearCave(l, all, room.parent() < 0 ? COURT_CLEAR : 1)) return false;
        if (!around.clear(cx, cz, reach) || !clear(l, cx, cz, reach, around.city())) return false;
        if (around.city() == null) {
            if (room.parent() >= 0) return true;
            // the entrance's court lies before its stair, off the room's own middle: a free-standing one, which looks round for its ground, asks for all of it
            BlockPos middle = all.getCenter();
            return around.clear(all) && !ObsidianQuarryStructure.mayStandNear(l, middle.getX(), middle.getZ(), (int) Math.ceil(Math.hypot(all.getXSpan(), all.getZSpan()) / 2) + 6);
        }
        if (Math.hypot(cx - around.x(), cz - around.z()) + reach > CITY_REACH) return false;
        // no city stands where a piece of it meets an outpost (EndCityStructureMixin): the room goes, not the city
        return !RiftExtraGates.meets(l.seed(), List.of(all));
    }

    /**
     * The share of a room's place, and of what lies right round it, that is rock already; -1 as soon as it can't come to {@code need}.
     * The entrance comes up to the surface: only its place counts.
     */
    private static double solid(Rock rock, BlockPos start, TrialHalls.Room room, double need) {
        if (room.parent() < 0) return 1;
        TrialHalls.Box b = room.inside();
        int in = 0, n = steps(b.x0() - 1, b.x1() + 1, GRID) * steps(b.z0() - 1, b.z1() + 1, GRID) * ((b.y1() + 3 - (b.y0() - 2)) / 3 + 1), left = n;
        for (int x = b.x0() - 1; ; x = Math.min(b.x1() + 1, x + GRID)) {
            for (int z = b.z0() - 1; ; z = Math.min(b.z1() + 1, z + GRID)) {
                for (int y = b.y0() - 2; y <= b.y1() + 3; y += 3) {
                    left--;
                    if (rock.solid(start.getX() + x, start.getY() + y, start.getZ() + z)) in++;
                }
                if ((in + left) / (double) n < need) return -1;
                if (z >= b.z1() + 1) break;
            }
            if (x >= b.x1() + 1) break;
        }
        return in / (double) n;
    }

    /** How many places a walk from {@code from} in steps of {@code step} stops at, the last one at {@code to}. */
    private static int steps(int from, int to, int step) {
        return Math.max(0, -Math.floorDiv(from - to, step)) + 1;
    }

    /** Whether a cave biome's room or way in comes within {@code clear} blocks of a box, seen from above. */
    private static boolean nearCave(ClusterLattice l, BoundingBox b, int clear) {
        var caves = CaveBiomeDensity.sites(l);
        BlockPos middle = b.getCenter();
        if (!caves.nearRoom(middle.getX(), middle.getZ(), Math.hypot(b.getXSpan(), b.getZSpan()) / 2 + clear)) return false; // none round the whole of it
        double between = Math.hypot(CAVE_STEP, CAVE_STEP) / 2;
        for (int x = b.minX(); ; x = Math.min(b.maxX(), x + CAVE_STEP)) {
            for (int z = b.minZ(); ; z = Math.min(b.maxZ(), z + CAVE_STEP)) {
                if (caves.nearRoom(x, z, clear + between)) return true;
                if (z == b.maxZ()) break;
            }
            if (x == b.maxX()) return false;
        }
    }

    /** Whether a room this far across may lie here: clear of Keepers' dungeons, wells, quarries, Big Spires, cities and Relays; {@code city}: the one it belongs to, or null. */
    private static boolean clear(ClusterLattice l, int x, int z, int reach, ChunkPos city) {
        int far = reach + 6;
        if (TallTerrainDensity.wellDistance(l, x, z, far) < far || TallTerrainDensity.spireDistance(l, x, z) < reach) return false;
        double built = city == null ? TallTerrainDensity.builtDistance(l, x, z, far) : TallTerrainDensity.builtDistance(l, x, z, far, city.x, city.z);
        return built >= far && !ObsidianQuarryStructure.mayStandNear(l, x, z, far);
    }
}
