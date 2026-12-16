package io.github.rowena151.endoverhaul.structure;

import static io.github.rowena151.endoverhaul.structure.SpireCanvas.*;

import io.github.rowena151.endoverhaul.registry.ModEnchanting;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModLift;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.WallSide;

/**
 * The Eyrie Spire's blocks (T13), translated from the design's voxel scene (ecosystem-qa-2026-12-16/eyrie-spire,
 * scenes.js {@code spire()} and {@code spireScene()}'s forecourt) with its own seeded generator, so every Eyrie gets the
 * Spire the renders show, then worked over by hand: weathered purpur, buttresses and window bays proud of the walls,
 * pinnacles on the crown, furnished rooms and overgrowth ({@link SpireDressing}). Every Eyrie draws one of
 * {@link #VARIANTS} variants (its break, debris, crown, chorus and banners differ); variant 0 is the scene as drawn.
 * Coordinates: origin at the Spire's centre on the ground (y 0 is the first block above it), -z toward the Eyrie portal,
 * +z toward the perch. Built once per debris count and variant and shared (read-only) between threads.
 */
public final class SpireBlueprint {
    private SpireBlueprint() {}

    /** The upper tower's lean, its floor and roof; the lift pads; the vault pod's centre. */
    public static final int OX = 1, OZ = 0, U0 = 19, U1 = 28, L1 = 15, PX = -10, PY = 21, PZ = 3;
    public static final BlockPos LOWER_PAD = new BlockPos(OX, 9, OZ), UPPER_PAD = new BlockPos(OX, U0, OZ), VAULT = new BlockPos(PX, PY + 1, PZ),
            CHEST = new BlockPos(-2, 4, 2);
    /** The portal opening's north-west corner (EyriePortal builds it here). */
    public static final int PORTAL_DX = -1, PORTAL_DZ = -17;
    /** Rows of the forecourt (relative z) and its half width. */
    public static final int COURT_Z0 = -20, COURT_Z1 = -8, COURT_HALF = 4;
    /** The rock outcrop's reach. */
    public static final int ROCK = 8;
    /** How many variants of the Spire there are. */
    public static final int VARIANTS = 3;

    private static final Map<Integer, Map<Long, BlockState>> CACHE = new ConcurrentHashMap<>();

    /** The design's Spire (variant 0); key: BlockPos.asLong of the relative position. */
    public static Map<Long, BlockState> get(int debris) {
        return get(debris, 0);
    }

    /** One variant of the blueprint (key: BlockPos.asLong of the relative position). */
    public static Map<Long, BlockState> get(int debris, int variant) {
        int v = Math.floorMod(variant, VARIANTS);
        return CACHE.computeIfAbsent(debris * VARIANTS + v, k -> build(debris, v));
    }

    /** The variant the Spire at End (x, z) draws in a world of this seed. */
    public static int variant(long seed, int x, int z) {
        long h = seed ^ (x * 0x9E3779B97F4A7C15L) ^ (z * 0xC2B2AE3D27D4EB4FL);
        h = (h ^ (h >>> 31)) * 0xBF58476D1CE4E5B9L;
        return (int) Math.floorMod(h ^ (h >>> 29), (long) VARIANTS);
    }

    static boolean oct(int x, int z, int r) {
        return SpireCanvas.oct(x, z, r);
    }

    private static Map<Long, BlockState> build(int debris, int variant) {
        SpireCanvas b = new SpireCanvas(variant == 0 ? 77 : 77 + 7919L * variant, variant);
        rock(b);
        lowerTower(b);
        upperTower(b);
        crown(b);
        shardsInTheBreak(b);
        pod(b);
        bridges(b);
        SpireDressing.chorus(b);
        SpireDressing.stairs(b);
        // The scene's crying obsidian pads become Lift Pads, both on the upper tower's axis so the column is straight.
        b.put(ModLift.LIFT_PAD.get().defaultBlockState(), LOWER_PAD.getX(), LOWER_PAD.getY(), LOWER_PAD.getZ());
        b.put(ModLift.LIFT_PAD.get().defaultBlockState(), UPPER_PAD.getX(), UPPER_PAD.getY(), UPPER_PAD.getZ());
        SpireDressing.rooms(b);
        debris(b, debris);
        court(b);
        SpireDressing.overgrowth(b);
        for (int y = LOWER_PAD.getY() + 1; y < UPPER_PAD.getY(); y++) b.del(OX, y, OZ);
        for (int y = 1; y <= 2; y++) b.del(UPPER_PAD.getX(), UPPER_PAD.getY() + y, UPPER_PAD.getZ());
        connect(b);
        return java.util.Collections.unmodifiableMap(b.s);
    }

    /** The rock outcrop the spire grows from: Void Slate streaked with Scorched End Stone, a crusted rim. */
    private static void rock(SpireCanvas b) {
        for (int x = -ROCK; x <= ROCK; x++)
            for (int z = -ROCK; z <= ROCK; z++) {
                double n = Math.sin(x * .7 + z * .3 + b.variant) * .5 + Math.cos(z * .6 - x * .2) * .5;
                double d = Math.hypot(x, z * 1.1) + n * .9;
                if (d > ROCK) continue;
                int h = (int) Math.max(0, Math.round((ROCK - d) * .42));
                for (int y = 0; y <= h; y++) {
                    boolean streak = Math.sin(x * 1.3 + y * .9 + z * .4) > .55;
                    double k = b.at(x, y, z, 1);
                    BlockState m = streak ? scorched() : k < .18 ? cobbledSlate() : voidSlate();
                    if (y == h && d > 6.4) m = k < .55 ? crusted() : net.minecraft.world.level.block.Blocks.END_STONE.defaultBlockState();
                    b.put(m, x, y, z);
                }
            }
    }

    /** The lower tower, radius 4, y 1..15, rising out of the rock: buttressed, its windows in bays, broken at the top. */
    private static void lowerTower(SpireCanvas b) {
        for (int y = 1; y <= L1; y++)
            for (int x = -5; x <= 5; x++)
                for (int z = -5; z <= 5; z++) {
                    if (!oct(x, z, 4)) continue;
                    if (!edge(x, z, 4)) {
                        if (y > 3) b.del(x, y, z);
                        continue;
                    }
                    BlockState m = purpur();
                    if (diag(x, z)) m = pillar();
                    if (y % 6 == 3) m = esb();
                    if (y <= 4) {
                        // The plinth: void slate and scorched bricks, darker and rougher toward the ground.
                        double k = b.at(x, y, z, 2);
                        m = k < .38 ? slateBricks() : k < .7 ? ModGround.SCORCHED_END_STONE_BRICKS.get().defaultBlockState() : y <= 2 ? cobbledSlate() : polishedSlate();
                    } else if (m.is(net.minecraft.world.level.block.Blocks.PURPUR_BLOCK) || m.is(net.minecraft.world.level.block.Blocks.PURPUR_PILLAR)) {
                        m = b.weathered(m, x, y, z, .06 + .32 * Math.max(0, (y - 9) / 6.0));
                    }
                    b.put(m, x, y, z);
                }
        // Windows: two blocks tall on three faces, low and high (the door takes the front's low one).
        for (int[] f : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}})
            for (int y0 : new int[] {5, 12}) {
                if (f[1] == -1 && y0 == 5) continue;
                for (int y = y0; y <= y0 + 1; y++) b.put(pane(), f[0] * 4, y, f[1] * 4);
            }
        b.disc(3, 3, esb(), 0, 0);
        b.disc(9, 3, esb(), 0, 0);
        // The door (toward the portal): arch, crying obsidian jambs, a hood on purpur corbels.
        for (int y = 4; y <= 6; y++)
            for (int x = -1; x <= 1; x++) b.del(x, y, -4);
        b.put(stairs(Direction.WEST, true), -1, 6, -4);
        b.put(stairs(Direction.EAST, true), 1, 6, -4);
        for (int x : new int[] {-2, 2})
            for (int y = 4; y <= 7; y++) b.put(crying(), x, y, -4);
        b.put(slab(true), 0, 7, -5);
        for (int x = -2; x <= 2; x++) b.put(stairs(Direction.SOUTH, false), x, 8, -5);
        for (int x : new int[] {-2, 2}) {
            b.put(stairs(Direction.NORTH, true), x, 7, -5);
            b.put(slateBricks(), x, 3, -5);
            b.put(polishedSlateStairs(Direction.NORTH, false), x, 4, -5);
        }
        // Window bays on the three other faces: purpur pilasters proud of the wall up to the flare, a sill and a hood
        // between them, the wall left recessed below.
        for (int[] f : new int[][] {{1, 0}, {-1, 0}, {0, 1}}) {
            int ux = f[0], uz = f[1], vx = -uz, vz = ux;
            for (int s = -1; s <= 1; s += 2) {
                int x = ux * 5 + vx * s, z = uz * 5 + vz * s;
                b.put(slateBricks(), x, 0, z);
                for (int y = 1; y <= 8; y++)
                    b.put(y <= 2 ? slateBricks() : y == 3 ? polishedSlate() : b.weathered(pillar(), x, y, z, .08), x, y, z);
            }
            Direction in = toward(-ux, -uz);
            b.put(slab(true), ux * 5, 4, uz * 5);
            b.put(stairs(in, true), ux * 5, 7, uz * 5);
            b.put(rod(toward(ux, uz)), ux * 5, 8, uz * 5);
        }
        // Buttresses on the diagonals: a pier against the wall to the flare, a lower step, a sloping foot on the rock.
        for (int sx = -1; sx <= 1; sx += 2)
            for (int sz = -1; sz <= 1; sz += 2) {
                int x3 = 3 * sx, z3 = 3 * sz, x4 = 4 * sx, z4 = 4 * sz, x5 = 5 * sx, z5 = 5 * sz;
                Direction back = sx > 0 ? Direction.WEST : Direction.EAST;
                b.put(slateBricks(), x3, 0, z3);
                for (int y = 1; y <= 8; y++) b.put(y <= 3 ? slateBricks() : b.weathered(pillar(), x3, y, z3, .12), x3, y, z3);
                b.put(slateBricks(), x4, 0, z4);
                for (int y = 1; y <= 4; y++) b.put(y <= 2 ? slateBricks() : b.weathered(purpur(), x4, y, z4, .2), x4, y, z4);
                b.put(stairs(back, false), x4, 5, z4);
                b.put(slateBricks(), x5, 0, z5);
                b.put(slateBrickStairs(back, false), x5, 1, z5);
            }
        // A skirt of void slate stairs round the foot, where the walls meet the rock.
        for (int x = -6; x <= 6; x++)
            for (int z = -6; z <= 6; z++) {
                if (!edge(x, z, 5) || b.has(x, 1, z) || z < 0 && Math.abs(x) <= 2) continue;
                b.add(slateBricks(), x, 0, z);
                b.put(diag(x, z) ? slateBrickSlab(false) : slateBrickStairs(inward(x, z), false), x, 1, z);
            }
        // The flare and the ring balcony at mid height, with its wall rail.
        b.flareTop(9, 5, 0, 0);
        b.lipRing(10, 5, slab(false), 0, 0);
        for (int x = -6; x <= 6; x++)
            for (int z = -6; z <= 6; z++)
                if (edge(x, z, 6) && b.r() < .85) b.put(wall(), x, 11, z);
        // Rail posts with End Rods on the balcony's corners.
        for (int[] c : new int[][] {{4, 4}, {-4, 4}, {4, -4}, {-4, -4}}) {
            if (!b.has(c[0], 11, c[1])) continue;
            b.put(wall(), c[0], 12, c[1]);
            b.put(rod(Direction.UP), c[0], 13, c[1]);
        }
        // The clean break: a jagged top edge studded with crying obsidian, crumbling as it goes.
        for (int x = -5; x <= 5; x++)
            for (int z = -5; z <= 5; z++) {
                if (!edge(x, z, 4)) continue;
                if (b.r() < .45) b.del(x, L1, z);
                if (b.r() < .2) b.del(x, L1 - 1, z);
                if (b.r() > .6 && b.has(x, L1, z)) b.put(crying(), x, L1, z);
                else if (b.has(x, L1, z) && b.r() < .5) b.put(crumbledSlab(false), x, L1, z);
            }
    }

    /** The floating upper tower, radius 3, leaning a block off the axis, y 19..28: window bays on piers, a crumbled foot. */
    private static void upperTower(SpireCanvas b) {
        b.flareTop(U0 - 1, 4, OX, OZ);
        for (int y = U0; y <= U1; y++)
            for (int x = -4; x <= 4; x++)
                for (int z = -4; z <= 4; z++) {
                    if (!oct(x, z, 3)) continue;
                    if (!edge(x, z, 3)) {
                        if (y == U0) b.put(esb(), OX + x, y, OZ + z);
                        continue;
                    }
                    BlockState m = diag(x, z) ? pillar() : purpur();
                    if (y % 5 == 1) m = esb();
                    else m = b.weathered(m, OX + x, y, OZ + z, .05 + .3 * Math.max(0, (U0 + 3 - y) / 3.0));
                    if ((y == 23 || y == 24) && (x == 0 || z == 0)) m = pane();
                    b.put(m, OX + x, y, OZ + z);
                }
        for (int x = -4; x <= 4; x++)
            for (int z = -4; z <= 4; z++) {
                if (!edge(x, z, 3)) continue;
                if (b.r() < .4) b.del(OX + x, U0, OZ + z);
            }
        // Window bays: piers either side of each window from the lower flare to the upper, a sill and a hood. The west
        // face has the pod's bridge and door instead.
        for (int[] f : new int[][] {{1, 0}, {0, 1}, {0, -1}}) {
            int ux = f[0], uz = f[1], vx = -uz, vz = ux;
            for (int s = -1; s <= 1; s += 2) {
                int x = OX + ux * 4 + vx * s, z = OZ + uz * 4 + vz * s;
                for (int y = U0; y < U1; y++) b.put(y % 5 == 1 ? esb() : b.weathered(pillar(), x, y, z, .1), x, y, z);
            }
            b.put(slab(true), OX + ux * 4, 22, OZ + uz * 4);
            b.put(stairs(toward(-ux, -uz), true), OX + ux * 4, 25, OZ + uz * 4);
        }
    }

    /** The stepped crown with pinnacles, the glass lantern and the needle; the needle differs by variant. */
    private static void crown(SpireCanvas b) {
        b.flareTop(U1, 4, OX, OZ);
        b.lipRing(U1 + 1, 4, slab(false), OX, OZ);
        b.disc(U1 + 1, 3, purpur(), OX, OZ);
        b.stairRing(U1 + 2, 3, OX, OZ);
        b.disc(U1 + 2, 2, purpur(), OX, OZ);
        b.stairRing(U1 + 3, 2, OX, OZ);
        b.disc(U1 + 3, 1, purpur(), OX, OZ);
        // Pinnacles in a pinwheel round the crown's lip.
        for (int[] c : new int[][] {{3, 2}, {-2, 3}, {-3, -2}, {2, -3}}) {
            int x = OX + c[0], z = OZ + c[1];
            b.put(pillar(), x, U1 + 1, z);
            b.put(pillar(), x, U1 + 2, z);
            b.put(wall(), x, U1 + 3, z);
            b.put(rod(Direction.UP), x, U1 + 4, z);
        }
        for (int y = U1 + 4; y <= U1 + 5; y++)
            for (int x = -1; x <= 1; x++)
                for (int z = -1; z <= 1; z++) {
                    if (x == 0 && z == 0) continue;
                    boolean c = Math.abs(x) == 1 && Math.abs(z) == 1;
                    b.put(c ? pillar() : pane(), OX + x, y, OZ + z);
                }
        b.put(rod(Direction.UP), OX, U1 + 4, OZ);
        b.flareTop(U1 + 6, 1, OX, OZ);
        b.put(purpur(), OX, U1 + 6, OZ);
        b.stairRing(U1 + 7, 1, OX, OZ);
        switch (b.variant) {
            case 1 -> { // a taller needle banded twice, with a collar of walls
                for (int y = U1 + 7; y <= U1 + 12; y++) b.put(y == U1 + 8 || y == U1 + 11 ? crying() : pillar(), OX, y, OZ);
                for (Direction d : Direction.Plane.HORIZONTAL) b.put(wall(), OX + d.getStepX(), U1 + 9, OZ + d.getStepZ());
                for (int y = U1 + 13; y <= U1 + 15; y++) b.put(rod(Direction.UP), OX, y, OZ);
            }
            case 2 -> { // the needle snapped: a crumbled stub, its tip lying across the crown
                for (int y = U1 + 7; y <= U1 + 10; y++) b.put(y == U1 + 9 ? crying() : pillar(), OX, y, OZ);
                b.put(crumbledPillar(), OX, U1 + 11, OZ);
                b.put(rod(Direction.UP), OX, U1 + 12, OZ);
                b.put(pillar(Direction.Axis.Z), OX + 1, U1 + 7, OZ + 1);
                b.put(crumbledPillar().setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, Direction.Axis.Z), OX + 1, U1 + 7, OZ + 2);
                b.put(rod(Direction.SOUTH), OX + 1, U1 + 7, OZ + 3);
            }
            default -> {
                for (int y = U1 + 7; y <= U1 + 11; y++) b.put(y == U1 + 9 ? crying() : pillar(), OX, y, OZ);
                for (int y = U1 + 12; y <= U1 + 14; y++) b.put(rod(Direction.UP), OX, y, OZ);
            }
        }
    }

    /** Shards hanging in the break. */
    private static void shardsInTheBreak(SpireCanvas b) {
        BlockState[] shards = {crying(), purpur(), obsidian(), slab(false), crumbled()};
        for (int i = 0; i < 16; i++) {
            double a = b.r() * Math.PI * 2, rad = 2.5 + b.r() * 4.5;
            int x = (int) Math.round(Math.cos(a) * rad), z = (int) Math.round(Math.sin(a) * rad), y = 16 + (int) Math.floor(b.r() * 3);
            if (x == OX && z == OZ) continue; // the lift's column
            if (!b.has(x, y, z)) b.put(shards[i % 5], x, y, z);
        }
    }

    /** The vault pod, floating beside the upper tower on Chorus Pith roots, with its railed bridge. */
    private static void pod(SpireCanvas b) {
        for (int x = -4; x <= 4; x++)
            for (int y = -3; y <= 4; y++)
                for (int z = -4; z <= 4; z++) {
                    double e = x * x / 12.0 + y * y / (y < 0 ? 7.0 : 14.0) + z * z / 12.0;
                    if (e > 1) continue;
                    boolean inner = x * x / 7.0 + y * y / (y < 0 ? 3.5 : 9.0) + z * z / 7.0 < 1;
                    if (inner && y > -2) {
                        if (y == -1) b.put(esb(), PX + x, PY + y, PZ + z);
                        continue;
                    }
                    BlockState m = y < -1 ? slateBricks() : y == 0 ? esb() : purpur();
                    if (y >= 3) m = b.weathered(m, PX + x, PY + y, PZ + z, .15);
                    if ((y == 1 || y == 2) && (Math.abs(x) <= 1 || Math.abs(z) <= 1) && e > .6) m = pane();
                    b.put(m, PX + x, PY + y, PZ + z);
                }
        // A band of end stone brick stairs round the pod's waist and a keel of void slate under it.
        for (int x = -5; x <= 5; x++)
            for (int z = -5; z <= 5; z++) {
                double e = x * x / 12.0 + z * z / 12.0;
                if (e <= 1.0 || e > 1.45 || b.has(PX + x, PY, PZ + z)) continue;
                if (x > 0 && PZ + z >= 1 && PZ + z <= 2) continue; // the bridge's walkway at the pod's door
                b.put(esbStairs(inward(x, z), true), PX + x, PY, PZ + z);
            }
        b.put(slateBricks(), PX, PY - 3, PZ);
        b.put(obsidian(), PX, PY, PZ);
        b.put(ModEnchanting.EYRIE_VAULT.get().defaultBlockState().setValue(net.minecraft.world.level.block.VaultBlock.FACING, Direction.EAST), PX, PY + 1, PZ);
        b.put(rod(Direction.UP), PX - 1, PY, PZ + 1);
        b.put(rod(Direction.UP), PX - 1, PY, PZ - 1);
        b.put(pillar(), PX, PY + 5, PZ);
        b.put(rod(Direction.UP), PX, PY + 6, PZ);
        b.put(rod(Direction.UP), PX, PY + 7, PZ);
        // Chorus Pith roots under the pod, Pith Joints where they branch, Driftvines hanging off their ends (T7 blocks).
        BlockState joint = io.github.rowena151.endoverhaul.registry.ModChorus.PITH_JOINT.get().defaultBlockState();
        for (int y = PY - 4; y >= PY - 9; y--) b.put(pith(Direction.Axis.Y), PX, y, PZ);
        b.put(joint, PX, PY - 4, PZ);
        b.put(joint, PX, PY - 6, PZ);
        b.put(pith(Direction.Axis.X), PX + 1, PY - 6, PZ);
        b.put(joint, PX + 2, PY - 6, PZ);
        b.put(pith(Direction.Axis.Y), PX + 2, PY - 7, PZ);
        b.put(pith(Direction.Axis.Z), PX, PY - 7, PZ - 1);
        b.put(joint, PX, PY - 8, PZ - 2);
        BlockState vine = io.github.rowena151.endoverhaul.registry.ModChorus.DRIFTVINE_PLANT.get().defaultBlockState();
        BlockState tip = io.github.rowena151.endoverhaul.registry.ModChorus.DRIFTVINE.get().defaultBlockState();
        int[][] ends = {{PX + 2, PY - 8, PZ}, {PX, PY - 9, PZ - 2}, {PX, PY - 10, PZ}};
        for (int i = 0; i < ends.length; i++) {
            int[] c = ends[i];
            int len = 2 + i;
            for (int d = 0; d < len; d++) b.put(vine, c[0], c[1] - d, c[2]);
            b.put(tip.setValue(io.github.rowena151.endoverhaul.chorus.Driftvine.BERRIES, i == 1), c[0], c[1] - len, c[2]);
        }
        for (int[] c : new int[][] {{PX + 1, PZ + 1}, {PX - 1, PZ - 2}, {PX + 2, PZ - 1}}) {
            b.put(chorus(Direction.UP, Direction.DOWN), c[0], PY - 3, c[1]);
            b.put(chorus(Direction.UP), c[0], PY - 4, c[1]);
        }
        // the railed bridge from the upper tower to the pod, with End Rod lamps
        for (int x = -6; x <= -2; x++) b.put(slab(false), OX + x - 1, PY - 1, 1);
        for (int x = -7; x <= -3; x++) {
            b.put(slab(true), x, PY - 2, 1);
            b.put(slab(true), x, PY - 2, 2);
            b.put(slab(false), x, PY - 1, 2);
            if (x % 2 == 0) {
                b.put(wall(), x, PY - 1, 0);
                b.put(rod(Direction.UP), x, PY, 0);
                b.put(wall(), x, PY - 1, 3);
            } else {
                b.put(stairs(Direction.NORTH, true), x, PY - 3, 1);
                b.put(stairs(Direction.SOUTH, true), x, PY - 3, 2);
            }
        }
        for (int y = PY - 1; y <= PY + 1; y++)
            for (int z : new int[] {1, 2}) {
                b.del(-2, y, z);
                b.del(PX + 3, y, z); // the pod's door (Claude's addition: the scene's bridge met a closed wall)
            }
        b.put(slab(false), PX + 3, PY - 1, 1);
        b.put(slab(false), PX + 3, PY - 1, 2);
        b.put(slab(false), -2, PY - 1, 1);
        b.put(slab(false), -2, PY - 1, 2);
    }

    /** The broken bridge from the balcony toward the perch, its last pieces floating beyond. */
    private static void bridges(SpireCanvas b) {
        int reach = 12 + (b.variant == 1 ? 1 : 0);
        for (int z = 7; z <= 15; z++) {
            if (z > reach && b.r() < .5) continue;
            for (int x = -1; x <= 1; x++) b.put(z > reach - 2 ? crumbledSlab(false) : slab(false), x, 10, z);
            if (z % 2 != 0 && z < reach + 1) {
                b.put(wall(), -2, 11, z);
                b.put(wall(), 2, 11, z);
                b.put(slab(true), -2, 10, z);
                b.put(slab(true), 2, 10, z);
            }
            if (z <= reach) b.put(stairs(Direction.SOUTH, true), 0, 9, z);
            if (z % 4 == 1 && z <= reach) {
                b.put(stairs(Direction.EAST, true), -1, 9, z);
                b.put(stairs(Direction.WEST, true), 1, 9, z);
            }
        }
        b.put(purpur(), 0, 10, 17);
        b.put(slab(false), 1, 11, 19);
        b.put(esb(), -1, 9, 18);
        b.put(crumbled(), 1, 8, 20);
        // the balcony meets the bridge: a doorway out of the mid floor and the rail opened (Claude's additions)
        for (int x = -1; x <= 1; x++) {
            b.del(x, 10, 4);
            b.del(x, 11, 4);
            b.del(x, 11, 6);
            b.put(slab(false), x, 10, 6);
        }
    }

    /** Debris drifting round the spire. */
    private static void debris(SpireCanvas b, int debris) {
        BlockState[] bits = {purpur(), obsidian(), crying(), slab(false), voidSlate(), crumbled()};
        for (int i = 0; i < debris; i++) {
            double a = b.r() * Math.PI * 2, rad = 8 + b.r() * 8;
            int y = 8 + (int) Math.floor(b.r() * 28);
            int x = (int) Math.round(Math.cos(a) * rad), z = (int) Math.round(Math.sin(a) * rad);
            if (b.has(x, y, z)) continue;
            BlockState m = bits[i % bits.length];
            b.put(m, x, y, z);
            if (b.r() < .4) b.put(m.is(net.minecraft.world.level.block.Blocks.PURPUR_SLAB) ? purpur() : m, x, y - 1, z);
        }
    }

    /**
     * The forecourt: Scorched End Stone Bricks edged in Void Slate Bricks with a curb, a tiled runner from the portal to
     * the steps, two pylons on plinths, lamp posts at the far corners, and steps up to the door.
     */
    private static void court(SpireCanvas b) {
        BlockState sBricks = ModGround.SCORCHED_END_STONE_BRICKS.get().defaultBlockState();
        for (int x = -COURT_HALF; x <= COURT_HALF; x++)
            for (int z = COURT_Z0; z <= COURT_Z1; z++) {
                boolean rim = Math.abs(x) == COURT_HALF || z == COURT_Z0;
                double k = b.at(x, -1, z, 3);
                BlockState m = rim ? slateBricks() : Math.abs(x) <= 1 && z > -14 ? (k < .8 ? slateTiles() : polishedSlate())
                        : k < .62 ? sBricks : k < .82 ? scorched() : k < .93 ? polishedSlate() : cobbledSlate();
                b.put(m, x, -1, z);
                // A low curb of slabs round the court's edge, open toward the portal's lane and the pylons.
                if (rim && z != -12 && !(z == COURT_Z0 && Math.abs(x) <= 1)) b.put(slateBrickSlab(false), x, 0, z);
            }
        for (int x : new int[] {-4, 4}) {
            int in = x > 0 ? -1 : 1;
            // the plinth: polished void slate with stair skirts on its three open sides
            b.put(polishedSlate(), x, 0, -12);
            b.put(polishedSlateStairs(Direction.SOUTH, false), x, 0, -13);
            b.put(polishedSlateStairs(Direction.NORTH, false), x, 0, -11);
            b.put(polishedSlateStairs(x > 0 ? Direction.WEST : Direction.EAST, false), x + in, 0, -12);
            for (int y = 1; y <= 6; y++) b.put(y == 4 ? crying() : obsidian(), x, y, -12);
            b.put(slateBrickSlab(false), x, 7, -12);
            b.put(rod(Direction.UP), x, 8, -12);
            // a chain from the pylon's shoulder with a lamp on it, hung over the court
            b.put(slateBrickStairs(x > 0 ? Direction.EAST : Direction.WEST, true), x + in, 6, -12);
            b.put(chain(), x + in, 5, -12);
            b.put(rod(Direction.DOWN), x + in, 4, -12);
        }
        // lamp posts at the court's far corners
        for (int x : new int[] {-4, 4}) {
            b.put(slateBricks(), x, 0, COURT_Z0);
            b.put(slateWall(), x, 1, COURT_Z0);
            b.put(slateWall(), x, 2, COURT_Z0);
            b.put(rod(Direction.UP), x, 3, COURT_Z0);
        }
        BlockState step = ModGround.SCORCHED_END_STONE_BRICK_STAIRS.get().defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH);
        for (int i = 0; i < 4; i++) {
            int z = -8 + i;
            for (int x = -1; x <= 1; x++) {
                for (int y = 0; y < i; y++) b.put(sBricks, x, y, z);
                b.put(step, x, i, z);
                for (int y = i + 1; y <= i + 3; y++) b.del(x, y, z);
            }
            // cheek walls either side of the steps
            for (int x : new int[] {-2, 2}) {
                for (int y = 0; y < i; y++) b.put(slateBricks(), x, y, z);
                b.put(slateBrickSlab(false), x, i, z);
            }
        }
    }

    /** Walls and panes join their neighbours (they are set without block updates). */
    private static void connect(SpireCanvas b) {
        for (Map.Entry<Long, BlockState> e : b.s.entrySet()) {
            BlockState s = e.getValue();
            BlockPos p = BlockPos.of(e.getKey());
            if (s.getBlock() instanceof WallBlock) {
                boolean n = joins(b, p, Direction.NORTH), so = joins(b, p, Direction.SOUTH), ea = joins(b, p, Direction.EAST), w = joins(b, p, Direction.WEST);
                boolean straight = (n && so && !ea && !w) || (ea && w && !n && !so);
                boolean post = !straight || b.s.get(p.above().asLong()) != null;
                e.setValue(s.setValue(WallBlock.NORTH_WALL, n ? WallSide.LOW : WallSide.NONE).setValue(WallBlock.SOUTH_WALL, so ? WallSide.LOW : WallSide.NONE)
                        .setValue(WallBlock.EAST_WALL, ea ? WallSide.LOW : WallSide.NONE).setValue(WallBlock.WEST_WALL, w ? WallSide.LOW : WallSide.NONE)
                        .setValue(WallBlock.UP, post));
            } else if (s.getBlock() instanceof net.minecraft.world.level.block.IronBarsBlock) {
                boolean n = joins(b, p, Direction.NORTH), so = joins(b, p, Direction.SOUTH), ea = joins(b, p, Direction.EAST), w = joins(b, p, Direction.WEST);
                e.setValue(s.setValue(CrossCollisionBlock.NORTH, n).setValue(CrossCollisionBlock.SOUTH, so).setValue(CrossCollisionBlock.EAST, ea)
                        .setValue(CrossCollisionBlock.WEST, w));
            }
        }
    }

    private static boolean joins(SpireCanvas b, BlockPos p, Direction d) {
        BlockState n = b.s.get(p.relative(d).asLong());
        if (n == null) return false;
        Block k = n.getBlock();
        return k instanceof WallBlock || k instanceof net.minecraft.world.level.block.IronBarsBlock
                || n.isCollisionShapeFullBlock(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
    }
}
