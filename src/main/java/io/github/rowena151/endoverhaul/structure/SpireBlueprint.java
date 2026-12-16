package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.registry.ModEnchanting;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModLift;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChorusFlowerBlock;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.EndRodBlock;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.block.state.properties.WallSide;

/**
 * The Eyrie Spire's blocks (T13), translated from the design's voxel scene (ecosystem-qa-2026-12-16/eyrie-spire,
 * scenes.js {@code spire()} and {@code spireScene()}'s forecourt) with its own seeded generator, so every Eyrie gets the
 * Spire the renders show. Coordinates: origin at the Spire's centre on the ground (y 0 is the first block above it),
 * -z toward the Eyrie portal, +z toward the perch. Built once per debris count and shared (read-only) between threads.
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

    private static final Map<Integer, Map<Long, BlockState>> CACHE = new ConcurrentHashMap<>();

    /** The blueprint (key: BlockPos.asLong of the relative position). */
    public static Map<Long, BlockState> get(int debris) {
        return CACHE.computeIfAbsent(debris, SpireBlueprint::build);
    }

    private static final class B {
        final Map<Long, BlockState> s = new LinkedHashMap<>();
        long seed = 77;

        double r() {
            seed = (seed * 16807) % 2147483647;
            return seed / 2147483647.0;
        }

        void put(BlockState b, int x, int y, int z) {
            s.put(BlockPos.asLong(x, y, z), b);
        }

        void del(int x, int y, int z) {
            s.remove(BlockPos.asLong(x, y, z));
        }

        boolean has(int x, int y, int z) {
            return s.containsKey(BlockPos.asLong(x, y, z));
        }
    }

    static boolean oct(int x, int z, int r) {
        return Math.max(Math.max(Math.abs(x), Math.abs(z)), (Math.abs(x) + Math.abs(z)) * .72) <= r + .01;
    }

    static boolean edge(int x, int z, int r) {
        return oct(x, z, r) && !oct(x, z, r - 1);
    }

    static boolean diag(int x, int z) {
        return Math.abs(Math.abs(x) - Math.abs(z)) <= 1 && Math.abs(x) > 1;
    }

    /** The side facing the centre (for flares and roofs, a stair's tall side). */
    static Direction inward(int x, int z) {
        return Math.abs(x) >= Math.abs(z) ? (x > 0 ? Direction.WEST : Direction.EAST) : (z > 0 ? Direction.NORTH : Direction.SOUTH);
    }

    private static BlockState purpur() { return Blocks.PURPUR_BLOCK.defaultBlockState(); }
    private static BlockState pillar() { return Blocks.PURPUR_PILLAR.defaultBlockState(); }
    private static BlockState pillar(Direction.Axis a) { return Blocks.PURPUR_PILLAR.defaultBlockState().setValue(RotatedPillarBlock.AXIS, a); }
    private static BlockState esb() { return Blocks.END_STONE_BRICKS.defaultBlockState(); }
    private static BlockState crying() { return Blocks.CRYING_OBSIDIAN.defaultBlockState(); }
    private static BlockState obsidian() { return Blocks.OBSIDIAN.defaultBlockState(); }
    private static BlockState slab(boolean top) { return Blocks.PURPUR_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, top ? SlabType.TOP : SlabType.BOTTOM); }
    private static BlockState stairs(Direction facing, boolean top) {
        return Blocks.PURPUR_STAIRS.defaultBlockState().setValue(StairBlock.FACING, facing).setValue(StairBlock.HALF, top ? Half.TOP : Half.BOTTOM);
    }
    private static BlockState pane() { return Blocks.MAGENTA_STAINED_GLASS_PANE.defaultBlockState(); }
    private static BlockState wall() { return Blocks.END_STONE_BRICK_WALL.defaultBlockState(); }
    private static BlockState rod(Direction d) { return Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, d); }
    private static BlockState carpet() { return Blocks.PURPLE_CARPET.defaultBlockState(); }
    /**
     * Stores (T22c): barrels, not shulker boxes, which anyone could carry off as five free shulker boxes before the
     * dragon is ever fought.
     */
    private static BlockState store() {
        return Blocks.BARREL.defaultBlockState().setValue(net.minecraft.world.level.block.BarrelBlock.FACING, Direction.UP);
    }
    private static BlockState pith(Direction.Axis a) {
        return io.github.rowena151.endoverhaul.registry.ModChorusWood.CHORUS_PITH.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, a);
    }
    private static BlockState chorus(Direction... sides) {
        BlockState s = Blocks.CHORUS_PLANT.defaultBlockState();
        for (Direction d : Direction.values()) s = s.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(d), false);
        for (Direction d : sides) s = s.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(d), true);
        return s;
    }
    private static BlockState flower() { return Blocks.CHORUS_FLOWER.defaultBlockState().setValue(ChorusFlowerBlock.AGE, 5); }

    private static void flareTop(B b, int y, int r, int cx, int cz) {
        for (int x = -r - 1; x <= r + 1; x++)
            for (int z = -r - 1; z <= r + 1; z++)
                if (edge(x, z, r)) b.put(diag(x, z) ? slab(true) : stairs(inward(x, z), true), cx + x, y, cz + z);
    }

    private static void lipRing(B b, int y, int r, BlockState m, int cx, int cz) {
        for (int x = -r - 1; x <= r + 1; x++)
            for (int z = -r - 1; z <= r + 1; z++)
                if (edge(x, z, r)) b.put(m, cx + x, y, cz + z);
    }

    private static void stairRing(B b, int y, int r, int cx, int cz) {
        for (int x = -r - 1; x <= r + 1; x++)
            for (int z = -r - 1; z <= r + 1; z++)
                if (edge(x, z, r)) b.put(diag(x, z) ? slab(false) : stairs(inward(x, z), false), cx + x, y, cz + z);
    }

    private static void disc(B b, int y, int r, BlockState m, int cx, int cz) {
        for (int x = -r; x <= r; x++)
            for (int z = -r; z <= r; z++)
                if (oct(x, z, r)) b.put(m, cx + x, y, cz + z);
    }

    private static Direction toward(int dx, int dz) {
        return dx > 0 ? Direction.EAST : dx < 0 ? Direction.WEST : dz > 0 ? Direction.SOUTH : Direction.NORTH;
    }

    /** A chorus stem up the wall with one branch, flowering at both tips (scenes.js stalk). */
    private static void stalk(B b, int x, int y, int z, int h, int dx, int dz) {
        for (int i = 0; i < h; i++) b.put(chorus(Direction.UP, Direction.DOWN), x, y + i, z);
        int bx = x + dx, bz = z + dz;
        Direction out = toward(dx, dz);
        b.put(chorus(Direction.DOWN, Direction.UP, out.getOpposite()), bx, y + h, bz);
        b.put(chorus(Direction.UP, Direction.DOWN, out), x, y + h, z);
        b.put(chorus(Direction.DOWN, Direction.UP), bx, y + h + 1, bz);
        b.put(flower(), bx, y + h + 2, bz);
        b.put(flower(), x, y + h + 1, z);
    }

    private static Map<Long, BlockState> build(int debris) {
        B b = new B();
        BlockState voidSlate = ModGround.VOID_SLATE.get().defaultBlockState(), slateBricks = ModGround.VOID_SLATE_BRICKS.get().defaultBlockState();
        BlockState scorched = ModGround.SCORCHED_END_STONE.get().defaultBlockState(), scorchedBricks = ModGround.SCORCHED_END_STONE_BRICKS.get().defaultBlockState();
        BlockState crusted = ModGround.CRUSTED_END_STONE.get().defaultBlockState();
        // --- the rock outcrop the spire grows from: Void Slate streaked with Scorched End Stone
        for (int x = -8; x <= 8; x++)
            for (int z = -8; z <= 8; z++) {
                double n = Math.sin(x * .7 + z * .3) * .5 + Math.cos(z * .6 - x * .2) * .5;
                double d = Math.hypot(x, z * 1.1) + n * .9;
                if (d > 8) continue;
                int h = (int) Math.max(0, Math.round((8 - d) * .42));
                for (int y = 0; y <= h; y++) {
                    boolean streak = Math.sin(x * 1.3 + y * .9 + z * .4) > .55;
                    b.put(d > 7 && y == h ? crusted : streak ? scorched : voidSlate, x, y, z);
                }
            }
        // --- lower tower, radius 4, y 1..15, rising out of the rock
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
                    if (y <= 4) m = b.r() < .5 ? slateBricks : scorchedBricks;
                    if (y % 6 == 0 && (x == 0 || z == 0) && y > 4) m = pane();
                    b.put(m, x, y, z);
                }
        disc(b, 3, 3, esb(), 0, 0);
        disc(b, 9, 3, esb(), 0, 0);
        // the door (toward the portal): arch, crying obsidian frame, hood
        for (int y = 4; y <= 6; y++)
            for (int x = -1; x <= 1; x++) b.del(x, y, -4);
        b.put(stairs(Direction.WEST, true), -1, 6, -4);
        b.put(stairs(Direction.EAST, true), 1, 6, -4);
        for (int x : new int[] {-2, 2})
            for (int y = 4; y <= 7; y++) b.put(crying(), x, y, -4);
        b.put(slab(true), 0, 7, -5);
        for (int x = -2; x <= 2; x++) b.put(stairs(Direction.SOUTH, false), x, 8, -5);
        // the flare and the ring balcony at mid height, with its wall rail
        flareTop(b, 9, 5, 0, 0);
        lipRing(b, 10, 5, slab(false), 0, 0);
        for (int x = -6; x <= 6; x++)
            for (int z = -6; z <= 6; z++)
                if (edge(x, z, 6) && b.r() < .85) b.put(wall(), x, 11, z);
        // the clean break: a jagged top edge studded with crying obsidian
        for (int x = -5; x <= 5; x++)
            for (int z = -5; z <= 5; z++) {
                if (!edge(x, z, 4)) continue;
                if (b.r() < .45) b.del(x, L1, z);
                if (b.r() < .2) b.del(x, L1 - 1, z);
                if (b.r() > .6 && b.has(x, L1, z)) b.put(crying(), x, L1, z);
            }
        // --- the floating upper tower, radius 3, leaning a block off the axis, y 19..28
        flareTop(b, U0 - 1, 4, OX, OZ);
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
                    if ((y == 23 || y == 24) && (x == 0 || z == 0)) m = pane();
                    b.put(m, OX + x, y, OZ + z);
                }
        for (int x = -4; x <= 4; x++)
            for (int z = -4; z <= 4; z++) {
                if (!edge(x, z, 3)) continue;
                if (b.r() < .4) b.del(OX + x, U0, OZ + z);
            }
        flareTop(b, U1, 4, OX, OZ);
        lipRing(b, U1 + 1, 4, slab(false), OX, OZ);
        // the stepped crown
        disc(b, U1 + 1, 3, purpur(), OX, OZ);
        stairRing(b, U1 + 2, 3, OX, OZ);
        disc(b, U1 + 2, 2, purpur(), OX, OZ);
        stairRing(b, U1 + 3, 2, OX, OZ);
        disc(b, U1 + 3, 1, purpur(), OX, OZ);
        // the glass lantern with its End Rod, and the needle
        for (int y = U1 + 4; y <= U1 + 5; y++)
            for (int x = -1; x <= 1; x++)
                for (int z = -1; z <= 1; z++) {
                    if (x == 0 && z == 0) continue;
                    boolean c = Math.abs(x) == 1 && Math.abs(z) == 1;
                    b.put(c ? pillar() : pane(), OX + x, y, OZ + z);
                }
        b.put(rod(Direction.UP), OX, U1 + 4, OZ);
        flareTop(b, U1 + 6, 1, OX, OZ);
        b.put(purpur(), OX, U1 + 6, OZ);
        stairRing(b, U1 + 7, 1, OX, OZ);
        for (int y = U1 + 7; y <= U1 + 11; y++) b.put(y == U1 + 9 ? crying() : pillar(), OX, y, OZ);
        for (int y = U1 + 12; y <= U1 + 14; y++) b.put(rod(Direction.UP), OX, y, OZ);
        // --- shards hanging in the break
        BlockState[] shards = {crying(), purpur(), obsidian(), slab(false), purpur()};
        for (int i = 0; i < 16; i++) {
            double a = b.r() * Math.PI * 2, rad = 2.5 + b.r() * 4.5;
            int x = (int) Math.round(Math.cos(a) * rad), z = (int) Math.round(Math.sin(a) * rad), y = 16 + (int) Math.floor(b.r() * 3);
            if (x == OX && z == OZ) continue; // the lift's column
            if (!b.has(x, y, z)) b.put(shards[i % 5], x, y, z);
        }
        // --- the vault pod, floating beside the upper tower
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
                    BlockState m = y < -1 ? slateBricks : y == 0 ? esb() : purpur();
                    if ((y == 1 || y == 2) && (Math.abs(x) <= 1 || Math.abs(z) <= 1) && e > .6) m = pane();
                    b.put(m, PX + x, PY + y, PZ + z);
                }
        b.put(obsidian(), PX, PY, PZ);
        b.put(ModEnchanting.EYRIE_VAULT.get().defaultBlockState().setValue(net.minecraft.world.level.block.VaultBlock.FACING, Direction.EAST), PX, PY + 1, PZ);
        b.put(rod(Direction.UP), PX - 1, PY, PZ + 1);
        b.put(rod(Direction.UP), PX - 1, PY, PZ - 1);
        b.put(store(), PX + 1, PY, PZ + 2);
        b.put(carpet(), PX + 1, PY, PZ - 1);
        b.put(carpet(), PX, PY, PZ - 1);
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
            if (x % 2 == 0) {
                b.put(wall(), x, PY - 1, 0);
                b.put(rod(Direction.UP), x, PY, 0);
                b.put(wall(), x, PY - 1, 3);
            }
        }
        for (int y = PY - 1; y <= PY; y++)
            for (int z : new int[] {1, 2}) {
                b.del(-2, y, z);
                b.del(PX + 3, y, z); // the pod's door (Claude's addition: the scene's bridge met a closed wall)
            }
        // --- the broken bridge from the balcony toward the perch, its last pieces floating beyond
        for (int z = 7; z <= 15; z++) {
            if (z > 12 && b.r() < .5) continue;
            for (int x = -1; x <= 1; x++) b.put(slab(false), x, 10, z);
            if (z % 2 != 0 && z < 13) {
                b.put(wall(), -2, 11, z);
                b.put(wall(), 2, 11, z);
            }
            if (z <= 12) b.put(stairs(Direction.SOUTH, true), 0, 9, z);
        }
        b.put(purpur(), 0, 10, 17);
        b.put(slab(false), 1, 11, 19);
        b.put(esb(), -1, 9, 18);
        // the balcony meets the bridge: a doorway out of the mid floor and the rail opened (Claude's additions)
        for (int x = -1; x <= 1; x++) {
            b.del(x, 10, 4);
            b.del(x, 11, 4);
            b.del(x, 11, 6);
            b.put(slab(false), x, 10, 6);
        }
        // --- chorus climbing the tower, bursting from the break, flowering on the crown
        stalk(b, 5, 3, 2, 5, 1, 0);
        stalk(b, -5, 3, -2, 4, -1, 0);
        stalk(b, 3, 16, -3, 2, 0, -1);
        stalk(b, -2, 16, 3, 3, 0, 1);
        stalk(b, 2, 30, 3, 1, 0, 1);
        // --- inside: the spiral stair, the gravity lift across the break, the furnished rooms
        for (int i = 0; i < 12; i++) {
            double a = Math.PI * .5 + i * Math.PI / 6;
            b.put(slab(true), (int) Math.round(Math.cos(a) * 2.6), 4 + i / 2, (int) Math.round(Math.sin(a) * 2.6));
        }
        for (int i = 0; i < 12; i++) {
            double a = Math.PI * .5 + i * Math.PI / 6;
            b.put(slab(true), (int) Math.round(Math.cos(a) * 2.6), 10 + i / 2, (int) Math.round(Math.sin(a) * 2.6));
        }
        // The scene's crying obsidian pads become Lift Pads, both on the upper tower's axis so the column is straight.
        b.put(ModLift.LIFT_PAD.get().defaultBlockState(), LOWER_PAD.getX(), LOWER_PAD.getY(), LOWER_PAD.getZ());
        b.put(ModLift.LIFT_PAD.get().defaultBlockState(), UPPER_PAD.getX(), UPPER_PAD.getY(), UPPER_PAD.getZ());
        for (int y = LOWER_PAD.getY() + 1; y < UPPER_PAD.getY(); y++) b.del(OX, y, OZ);
        for (int[] c : new int[][] {{-1, 0}, {1, 0}, {0, -1}, {0, 1}}) b.put(carpet(), c[0], 4, c[1]);
        b.put(Blocks.CHEST.defaultBlockState().setValue(net.minecraft.world.level.block.ChestBlock.FACING, Direction.NORTH), CHEST.getX(), CHEST.getY(), CHEST.getZ());
        b.put(Blocks.MAGENTA_WALL_BANNER.defaultBlockState().setValue(net.minecraft.world.level.block.WallBannerBlock.FACING, Direction.NORTH), 0, 7, 3);
        for (int[] c : new int[][] {{-1, -1}, {1, 1}, {-1, 1}, {1, -1}}) b.put(carpet(), OX + c[0], U0 + 1, OZ + c[1]);
        b.put(store(), OX + 2, U0 + 1, OZ + 1);
        b.put(store(), OX - 2, U0 + 1, OZ + 1);
        b.put(Blocks.MAGENTA_WALL_BANNER.defaultBlockState().setValue(net.minecraft.world.level.block.WallBannerBlock.FACING, Direction.NORTH), OX, U0 + 4, OZ + 2);
        b.put(rod(Direction.DOWN), OX, U1, OZ);
        b.put(store(), 4, 11, -3);
        b.put(store(), -4, 11, 2);
        // --- debris drifting round the spire
        BlockState[] bits = {purpur(), obsidian(), crying(), slab(false), voidSlate};
        for (int i = 0; i < debris; i++) {
            double a = b.r() * Math.PI * 2, rad = 8 + b.r() * 8;
            int y = 8 + (int) Math.floor(b.r() * 28);
            int x = (int) Math.round(Math.cos(a) * rad), z = (int) Math.round(Math.sin(a) * rad);
            if (b.has(x, y, z)) continue;
            BlockState m = bits[i % 5];
            b.put(m, x, y, z);
            if (b.r() < .4) b.put(m.is(Blocks.PURPUR_SLAB) ? purpur() : m, x, y - 1, z);
        }
        // --- the forecourt: Scorched End Stone Bricks edged in Void Slate Bricks, two pylons, steps to the door
        B r2 = new B();
        r2.seed = 31;
        for (int x = -COURT_HALF; x <= COURT_HALF; x++)
            for (int z = COURT_Z0; z <= COURT_Z1; z++) {
                BlockState m = Math.abs(x) == COURT_HALF || z == COURT_Z0 ? slateBricks : r2.r() < .7 ? scorchedBricks : scorched;
                b.put(m, x, -1, z);
            }
        for (int x : new int[] {-4, 4}) {
            for (int y = 0; y <= 5; y++) b.put(y == 4 ? crying() : obsidian(), x, y, -12);
            b.put(rod(Direction.UP), x, 6, -12);
            b.put(rod(Direction.UP), x, 7, -12);
        }
        BlockState step = ModGround.SCORCHED_END_STONE_BRICK_STAIRS.get().defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH);
        for (int i = 0; i < 4; i++) {
            int z = -8 + i;
            for (int x = -1; x <= 1; x++) {
                for (int y = 0; y < i; y++) b.put(scorchedBricks, x, y, z);
                b.put(step, x, i, z);
                for (int y = i + 1; y <= i + 3; y++) b.del(x, y, z);
            }
        }
        connect(b);
        return java.util.Collections.unmodifiableMap(b.s);
    }

    /** Walls and panes join their neighbours (they are set without block updates). */
    private static void connect(B b) {
        for (Map.Entry<Long, BlockState> e : b.s.entrySet()) {
            BlockState s = e.getValue();
            BlockPos p = BlockPos.of(e.getKey());
            if (s.getBlock() instanceof WallBlock) {
                boolean n = joins(b, p, Direction.NORTH), so = joins(b, p, Direction.SOUTH), ea = joins(b, p, Direction.EAST), w = joins(b, p, Direction.WEST);
                boolean straight = (n && so && !ea && !w) || (ea && w && !n && !so);
                e.setValue(s.setValue(WallBlock.NORTH_WALL, n ? WallSide.LOW : WallSide.NONE).setValue(WallBlock.SOUTH_WALL, so ? WallSide.LOW : WallSide.NONE)
                        .setValue(WallBlock.EAST_WALL, ea ? WallSide.LOW : WallSide.NONE).setValue(WallBlock.WEST_WALL, w ? WallSide.LOW : WallSide.NONE)
                        .setValue(WallBlock.UP, !straight));
            } else if (s.getBlock() instanceof net.minecraft.world.level.block.IronBarsBlock) {
                boolean n = joins(b, p, Direction.NORTH), so = joins(b, p, Direction.SOUTH), ea = joins(b, p, Direction.EAST), w = joins(b, p, Direction.WEST);
                e.setValue(s.setValue(CrossCollisionBlock.NORTH, n).setValue(CrossCollisionBlock.SOUTH, so).setValue(CrossCollisionBlock.EAST, ea)
                        .setValue(CrossCollisionBlock.WEST, w));
            }
        }
    }

    private static boolean joins(B b, BlockPos p, Direction d) {
        BlockState n = b.s.get(p.relative(d).asLong());
        if (n == null) return false;
        Block k = n.getBlock();
        return k instanceof WallBlock || k instanceof net.minecraft.world.level.block.IronBarsBlock
                || n.isCollisionShapeFullBlock(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
    }
}
