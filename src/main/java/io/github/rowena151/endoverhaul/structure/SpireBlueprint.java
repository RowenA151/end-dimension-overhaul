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
 * The Eyrie Spire's blocks (T13, reworked in Round 3 after Rowen's playtest): an Eyrie of the First from the dragon
 * age. Its body ({@link SpireForm}) is a battered Void Slate root rising into pale brick and weathered purpur, gripped by dark ribs,
 * broken at mid height, the upper tower floating over the break on a slate keel under a twisted, leaning horn. Inside
 * ({@link SpireDressing}) are End-native rooms only: a breath-vent rosette, a Cracked Vault cache, shelf crystal,
 * coral, murals of the First, froglights and End Rods; no Overworld furniture or wood. Every Eyrie draws one of
 * {@link #VARIANTS} variants (ribs, horn lean and tip, break, chorus and debris differ).
 * Coordinates: origin at the Spire's centre on the ground (y 0 is the first block above it), -z toward the Eyrie portal,
 * +z toward the perch. Built once per debris count and variant and shared (read-only) between threads.
 */
public final class SpireBlueprint {
    private SpireBlueprint() {}

    /** The upper tower's lean, its floor and roof; the lift pads; the vault pod's centre. */
    public static final int OX = 1, OZ = 0, U0 = 19, U1 = 28, L1 = 15, PX = -10, PY = 21, PZ = 3;
    public static final BlockPos LOWER_PAD = new BlockPos(OX, 9, OZ), UPPER_PAD = new BlockPos(OX, U0, OZ), VAULT = new BlockPos(PX, PY + 1, PZ),
            CACHE = new BlockPos(0, 4, 2);
    /** The portal opening's north-west corner (EyriePortal builds it here). */
    public static final int PORTAL_DX = -1, PORTAL_DZ = -17;
    /** Rows of the forecourt (relative z) and its half width. */
    public static final int COURT_Z0 = -20, COURT_Z1 = -8, COURT_HALF = 4;
    /** The rock outcrop's reach. */
    public static final int ROCK = 8;
    /** How many variants of the Spire there are. */
    public static final int VARIANTS = 3;

    private static final Map<Integer, Map<Long, BlockState>> BUILT = new ConcurrentHashMap<>();

    /** The design's Spire (variant 0); key: BlockPos.asLong of the relative position. */
    public static Map<Long, BlockState> get(int debris) {
        return get(debris, 0);
    }

    /** One variant of the blueprint (key: BlockPos.asLong of the relative position). */
    public static Map<Long, BlockState> get(int debris, int variant) {
        int v = Math.floorMod(variant, VARIANTS);
        return BUILT.computeIfAbsent(debris * VARIANTS + v, k -> build(debris, v));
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
        SpireForm.lower(b);
        SpireForm.lowerSlits(b);
        SpireForm.lowerRibs(b);
        SpireForm.vents(b);
        SpireForm.door(b);
        SpireForm.gallery(b);
        SpireForm.upper(b);
        SpireForm.crown(b);
        shardsInTheBreak(b);
        pod(b);
        bridges(b);
        SpireForm.back(b);
        SpireDressing.chorus(b);
        SpireDressing.stairs(b);
        // Lift Pads, both on the upper tower's axis so the column is straight.
        b.put(ModLift.LIFT_PAD.get().defaultBlockState(), LOWER_PAD.getX(), LOWER_PAD.getY(), LOWER_PAD.getZ());
        b.put(ModLift.LIFT_PAD.get().defaultBlockState(), UPPER_PAD.getX(), UPPER_PAD.getY(), UPPER_PAD.getZ());
        SpireDressing.rooms(b);
        SpireStory.rooms(b);
        debris(b, debris);
        court(b);
        SpireStory.pylon(b);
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
                    BlockState m = streak ? scorched() : k < .18 ? cobbledSlate() : k < .24 ? obsidian() : voidSlate();
                    if (y == h && d > 6.4) m = k < .55 ? crusted() : net.minecraft.world.level.block.Blocks.END_STONE.defaultBlockState();
                    b.put(m, x, y, z);
                }
            }
    }

    /** Shards of the broken wall hanging in the break, round the keel. */
    private static void shardsInTheBreak(SpireCanvas b) {
        for (int i = 0; i < 16; i++) {
            double a = b.r() * Math.PI * 2, rad = 3.6 + b.r() * 3.6;
            int x = (int) Math.round(Math.cos(a) * rad), z = (int) Math.round(Math.sin(a) * rad), y = 15 + (int) Math.floor(b.r() * 4);
            if (Math.abs(x - OX) <= 1 && Math.abs(z - OZ) <= 1) continue; // the lift's column
            if (b.has(x, y, z) || b.has(x, y - 1, z)) continue;
            double k = b.r();
            b.put(k < .3 ? obsidian() : k < .45 ? crying() : k < .7 ? b.rib(x, y, z) : k < .85 ? crumbledSlab(false) : crumbled(), x, y, z);
        }
    }

    /**
     * The vault pod, an egg of slate and purpur husked by dark ribs, floating beside the upper tower on Chorus Pith
     * roots, with its railed bridge. The Eyrie Vault stands inside on obsidian, among shelf crystal and shed scales.
     */
    private static void pod(SpireCanvas b) {
        for (int x = -4; x <= 4; x++)
            for (int y = -3; y <= 4; y++)
                for (int z = -4; z <= 4; z++) {
                    double e = x * x / 12.0 + y * y / (y < 0 ? 7.0 : 14.0) + z * z / 12.0;
                    if (e > 1) continue;
                    int ax = PX + x, ay = PY + y, az = PZ + z;
                    boolean inner = x * x / 7.0 + y * y / (y < 0 ? 3.5 : 9.0) + z * z / 7.0 < 1;
                    if (inner && y > -2) {
                        if (y == -1) b.put(Math.abs(x) == Math.abs(z) ? polishedSlate() : tiles(), ax, ay, az);
                        continue;
                    }
                    BlockState m = y < -1 ? b.rib(ax, ay, az) : y <= 0 ? polishedSlate() : Math.abs(Math.abs(x) - Math.abs(z)) <= 0 ? b.rib(ax, ay, az) : b.stone(ax, ay, az);
                    if ((y == 1 || y == 2) && (Math.abs(x) <= 1 || Math.abs(z) <= 1) && e > .6) m = pane();
                    b.put(m, ax, ay, az);
                }
        b.put(obsidian(), PX, PY - 3, PZ);
        b.put(obsidian(), PX, PY, PZ);
        b.put(ModEnchanting.EYRIE_VAULT.get().defaultBlockState().setValue(net.minecraft.world.level.block.VaultBlock.FACING, Direction.EAST), PX, PY + 1, PZ);
        b.put(froglight(), PX, PY + 3, PZ);
        b.put(b.rib(PX, PY + 4, PZ), PX, PY + 4, PZ);
        b.put(polishedSlateWall(), PX, PY + 5, PZ);
        b.put(rod(Direction.UP), PX, PY + 6, PZ);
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
        // The bridge from the upper tower's west door to the pod: a slate deck on a thin slab keel, railed, a lamp on
        // each rail.
        for (int x = PX + 4; x <= -4; x++) {
            for (int z = 1; z <= 2; z++) {
                b.put(slateBrickSlab(false), x, PY - 1, z);
                b.put(slateBrickSlab(true), x, PY - 2, z);
            }
            b.put(slateWall(), x, PY - 1, 0);
            b.put(slateWall(), x, PY - 1, 3);
        }
        b.put(rod(Direction.UP), PX + 5, PY, 0);
        b.put(rod(Direction.UP), PX + 5, PY, 3);
        for (int y = PY - 1; y <= PY + 1; y++)
            for (int z : new int[] {1, 2}) {
                for (int x = -3; x <= -1; x++)
                    if (Math.hypot(x - OX, z - OZ) > SpireForm.CAVITY_UP) b.del(x, y, z);
                b.del(PX + 3, y, z);
            }
        for (int z : new int[] {1, 2}) {
            b.put(slateBrickSlab(false), PX + 3, PY - 1, z);
            for (int x = -3; x <= -1; x++)
                if (Math.hypot(x - OX, z - OZ) > SpireForm.CAVITY_UP) b.put(slateBrickSlab(false), x, PY - 1, z);
        }
    }

    /** The broken bridge, a pale deck between slate rails, from the gallery toward the perch, its last pieces floating beyond. */
    private static void bridges(SpireCanvas b) {
        int reach = 12 + (b.variant == 1 ? 1 : 0);
        BlockState rubble = io.github.rowena151.endoverhaul.registry.ModGround.COBBLED_VOID_SLATE_SLAB.get().defaultBlockState();
        for (int z = 7; z <= 15; z++) {
            if (z > reach && b.r() < .5) continue;
            for (int x = -1; x <= 1; x++) b.put(z > reach - 2 && b.r() < .6 ? rubble : esbSlab(false), x, 10, z);
            if (z % 2 != 0 && z < reach + 1) {
                b.put(slateWall(), -2, 11, z);
                b.put(slateWall(), 2, 11, z);
                b.put(slateBrickSlab(true), -2, 10, z);
                b.put(slateBrickSlab(true), 2, 10, z);
            }
            if (z <= reach) b.put(esbStairs(Direction.SOUTH, true), 0, 9, z);
            if (z % 4 == 1 && z <= reach) {
                b.put(esbStairs(Direction.EAST, true), -1, 9, z);
                b.put(esbStairs(Direction.WEST, true), 1, 9, z);
                b.put(b.rib(0, 8, z), 0, 8, z);
                b.put(slateWall(), 0, 7, z);
            }
        }
        b.put(b.rib(0, 10, 17), 0, 10, 17);
        b.put(rubble, 1, 11, 19);
        b.put(obsidian(), -1, 9, 18);
        b.put(cobbledSlate(), 1, 8, 20);
    }

    /** Debris drifting round the break and the upper tower: short dark shards, never lone pastel cubes near the ground. */
    private static void debris(SpireCanvas b, int debris) {
        for (int i = 0; i < debris; i++) {
            double a = b.r() * Math.PI * 2, rad = 6.5 + b.r() * 6.5;
            int y = 13 + (int) Math.floor(b.r() * 20);
            int x = (int) Math.round(Math.cos(a) * rad), z = (int) Math.round(Math.sin(a) * rad);
            int len = 1 + (int) (b.r() * 2);
            int dx = b.r() < .5 ? 1 : -1;
            double kind = b.r();
            for (int j = 0; j < len; j++) {
                int px = x + dx * j, py = y - j;
                if (b.has(px, py, z) || b.has(px, py - 1, z) || b.has(px, py + 1, z)) break;
                BlockState m = kind < .4 ? obsidian() : kind < .55 ? crying() : b.rib(px, py, z);
                b.put(j == len - 1 && len > 1 ? slateBrickSlab(b.r() < .5) : m, px, py, z);
            }
        }
    }

    /**
     * The forecourt: End Stone Bricks stained by old fire, edged in Void Slate Bricks with a curb, a tiled runner from the portal to
     * the steps, two pale pylons on slate plinths, lamp posts at the far corners, and steps up to the door.
     */
    private static void court(SpireCanvas b) {
        BlockState sBricks = scorchedBricks();
        for (int x = -COURT_HALF; x <= COURT_HALF; x++)
            for (int z = COURT_Z0; z <= COURT_Z1; z++) {
                boolean rim = Math.abs(x) == COURT_HALF || z == COURT_Z0;
                double k = b.at(x, -1, z, 3);
                BlockState m = rim ? slateBricks() : Math.abs(x) <= 1 && z > -14 ? (k < .8 ? slateTiles() : polishedSlate())
                        : scorch(b, x, z) > .6 ? (k < .7 ? sBricks : scorched()) : k < .15 ? crackedBricks() : esb();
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
            for (int y = 1; y <= 6; y++) b.put(y == 4 ? crying() : y == 1 || y == 6 ? carvedBricks() : esb(), x, y, -12);
            b.put(esbSlab(false), x, 7, -12);
            b.put(rod(Direction.UP), x, 8, -12);
            // a chain from the pylon's shoulder with a lamp on it, hung over the court
            b.put(esbStairs(x > 0 ? Direction.EAST : Direction.WEST, true), x + in, 6, -12);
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
        BlockState step = esbStairs(Direction.SOUTH, false);
        for (int i = 0; i < 4; i++) {
            int z = -8 + i;
            for (int x = -1; x <= 1; x++) {
                for (int y = 0; y < i; y++) b.put(esb(), x, y, z);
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

    /** How burnt the forecourt's paving is at (x, z), in [0, 1): old fire lies on it in broad stains, not block by block. */
    private static double scorch(SpireCanvas b, int x, int z) {
        return b.smooth(x / 3.0, 0, z / 3.0, 39);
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
