package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.ThresholdFrameBlock;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModBlocks;
import io.github.rowena151.endoverhaul.registry.ModStructures;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * The Threshold Stronghold, built in code: a small stronghold in the classic stone-brick style. Layout (x across, z
 * inward from the stair, y up from the floor): a stair down from the surface (z 0–14), a corridor (z 15–20), the survey
 * library (z 21–31), the storeroom (z 31–37) and the portal room (z 37–49) whose 2×2 Threshold frame opening corner is
 * at ({@link #FRAME_X}, 1, {@link #FRAME_Z}). Stone bricks mossy and cracked in patches, cobwebs and roots, one of the
 * builders' End-stone murals over the frame. The pillagers' camp outside is {@link StrongholdCampPiece}.
 */
public class ThresholdStrongholdPiece extends RuinBuild {
    public static final int DEPTH = 15;
    public static final int FRAME_X = 11, FRAME_Z = 42;
    /** The storeroom chest (piece-local), holding the cluster's chart. */
    public static final BlockPos CHEST = new BlockPos(8, 1, 35);
    /** The storeroom's spent Void Altar (piece-local). */
    public static final BlockPos ALTAR = new BlockPos(14, 1, 33);
    public static final ResourceKey<LootTable> CHEST_LOOT =
            ResourceKey.create(Registries.LOOT_TABLE, EndOverhaul.id("chests/threshold_stronghold"));

    static final BlockState STONE_BRICKS = Blocks.STONE_BRICKS.defaultBlockState();
    static final BlockState MOSSY = Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
    static final BlockState CRACKED = Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
    static final BlockState CHISELED = Blocks.CHISELED_STONE_BRICKS.defaultBlockState();
    private static final BlockState CHAIN = Blocks.CHAIN.defaultBlockState().setValue(ChainBlock.AXIS, Direction.Axis.Y);

    private static final List<BoundingBox> INTERIORS = List.of(
            new BoundingBox(10, 1, -1, 12, 40, 14), // the stair and its shaft
            new BoundingBox(10, 1, 15, 12, 4, 21), // the corridor and its door into the library
            new BoundingBox(4, 1, 22, 18, 6, 30), // the survey library
            new BoundingBox(10, 1, 31, 12, 3, 31), new BoundingBox(10, 1, 37, 12, 3, 37), // doorways
            new BoundingBox(7, 1, 32, 15, 4, 36), // the storeroom
            new BoundingBox(5, 1, 38, 17, 8, 48)); // the portal room

    /** Extra height of the entrance shaft when the ground at the stair top is higher than the stair. */
    private final int shaft;

    public ThresholdStrongholdPiece(BlockPos origin, long seed, int shaft) {
        super(ModStructures.THRESHOLD_STRONGHOLD_PIECE.get(), origin, seed,
                new BoundingBox(origin.getX(), origin.getY() - 2, origin.getZ() - 4, origin.getX() + 22, origin.getY() + DEPTH + 1 + shaft, origin.getZ() + 50));
        this.shaft = shaft;
    }

    public ThresholdStrongholdPiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModStructures.THRESHOLD_STRONGHOLD_PIECE.get(), tag);
        this.shaft = tag.getInt("shaft");
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super.addAdditionalSaveData(ctx, tag);
        tag.putInt("shaft", shaft);
    }

    @Override
    protected List<BoundingBox> interiors() {
        return INTERIORS;
    }

    // ---- the stronghold's palette: stone bricks, worn ----

    @Override
    protected BlockState wall(int x, int y, int z) {
        double r = patch(x, y, z, 11);
        if (r < 0.16) return MOSSY;
        if (r < 0.28) return CRACKED;
        return STONE_BRICKS;
    }

    /** Trim (floor borders, lintels): polished andesite, mossy bricks where the damp got in. */
    @Override
    protected BlockState purpur(int x, int y, int z) {
        return patch(x, y, z, 13) < 0.25 ? MOSSY : Blocks.POLISHED_ANDESITE.defaultBlockState();
    }

    /** Columns: bricks banded with chiseled courses. */
    @Override
    protected BlockState pillar(int x, int y, int z) {
        if (Math.floorMod(y, 3) == 0) return CHISELED;
        return patch(x, y, z, 14) < 0.25 ? MOSSY : STONE_BRICKS;
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator gen, RandomSource random,
            BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        begin(level, box);
        encase(9, 0, 15, 13, 5, 21);
        encase(3, 0, 21, 19, 7, 31);
        encase(6, 0, 31, 16, 5, 37);
        encase(4, -1, 37, 18, 9, 49);
        stair();
        corridor();
        library();
        storeroom();
        portalRoom();
    }

    private BlockState torch(Direction facing) {
        return Blocks.WALL_TORCH.defaultBlockState().setValue(WallTorchBlock.FACING, facing);
    }

    private void lantern(int x, int y, int z) {
        set(x, y, z, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    /** A doorway in a wall across z: the opening and a stone-brick arch round it. */
    private void doorway(int z) {
        fill(10, 1, z, 12, 3, z, AIR);
        for (int y = 1; y <= 3; y++) {
            set(9, y, z, pillar(9, y, z));
            set(13, y, z, pillar(13, y, z));
        }
        set(10, 3, z, stair(Blocks.STONE_BRICK_STAIRS, Direction.EAST, true));
        set(12, 3, z, stair(Blocks.STONE_BRICK_STAIRS, Direction.WEST, true));
        for (int x = 9; x <= 13; x++) set(x, 4, z, CHISELED);
    }

    // ---- the way in ----

    private void stair() {
        for (int z = 0; z <= 14; z++) {
            int f = Math.max(0, 14 - z);
            for (int x = 9; x <= 13; x++)
                for (int y = Math.max(0, f - 1); y <= f + 5; y++) set(x, y, z, wall(x, y, z));
            fill(10, f + 1, z, 12, f + 4, z, AIR);
            for (int x = 10; x <= 12; x++) {
                boolean worn = x == 11 && f > 0 && roll(x, f, z, 41) < 0.3;
                set(x, f, z, f > 0 ? (worn ? slab(Blocks.STONE_BRICK_SLAB, true) : stair(roll(x, f, z, 42) < 0.25 ? Blocks.MOSSY_STONE_BRICK_STAIRS : Blocks.STONE_BRICK_STAIRS, Direction.NORTH, false)) : wall(x, f, z));
            }
            if (z % 4 == 1) {
                for (int y = f + 1; y <= f + 4; y++) {
                    set(9, y, z, pillar(9, y, z));
                    set(13, y, z, pillar(13, y, z));
                }
                set(10, f + 4, z, stair(Blocks.STONE_BRICK_STAIRS, Direction.WEST, true));
                set(12, f + 4, z, stair(Blocks.STONE_BRICK_STAIRS, Direction.EAST, true));
            } else if (z % 4 == 3 && z > 2) set(10, f + 3, z, torch(Direction.EAST));
        }
        fill(10, DEPTH, 0, 12, DEPTH + 4, 1, AIR); // no roof over the mouth, whatever the ground does
        // The highest ground over the mouth (the same answer from every chunk the shaft touches: neighbours are readable).
        int ground = Integer.MIN_VALUE;
        for (int x = 10; x <= 12; x++)
            for (int z = 0; z <= 1; z++) {
                BlockPos c = at(x, 0, z);
                ground = Math.max(ground, level().getHeight(Heightmap.Types.WORLD_SURFACE_WG, c.getX(), c.getZ()) - origin.getY());
            }
        int top = Math.max(DEPTH + 1 + shaft, ground);
        if (top > DEPTH + 1) {
            for (int x = 9; x <= 13; x++)
                for (int y = DEPTH; y <= top; y++)
                    for (int z = -1; z <= 2; z++) set(x, y, z, wall(x, y, z));
            fill(10, DEPTH, 0, 12, top, 1, AIR);
            BlockState ladder = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH);
            for (int y = DEPTH + 1; y <= top; y++) set(11, y, 0, ladder);
        }
        portico(top);
    }

    /**
     * The stair's mouth on the surface: the stub of a gatehouse the pillagers dug out. Four columns round the mouth,
     * broken at different heights, a lintel across the front pair only when both still reach it, a path of old slabs.
     */
    private void portico(int stairTop) {
        int[][] cols = {{8, -3}, {14, -3}, {8, 3}, {14, 3}};
        int[] height = new int[4];
        for (int i = 0; i < 4; i++) {
            int x = cols[i][0], z = cols[i][1];
            int g = groundAt(x, z);
            if (g < stairTop - 6 || g > stairTop + 6) {
                height[i] = -1;
                continue;
            }
            height[i] = 2 + (int) (rand(300 + i) * 4);
            foundation(x, g - 1, z, STONE_BRICKS, 8);
            set(x, g, z, CHISELED);
            for (int y = g + 1; y < g + height[i]; y++) set(x, y, z, pillar(x, y, z));
            set(x, g + height[i], z, rand(310 + i) < 0.5 ? slab(Blocks.MOSSY_STONE_BRICK_SLAB, false) : Blocks.MOSSY_STONE_BRICK_WALL.defaultBlockState());
        }
        int gl = groundAt(8, -3), gr = groundAt(14, -3);
        if (height[0] >= 5 && height[1] >= 5 && gl == gr) {
            int y = gl + 5;
            for (int x = 8; x <= 14; x++) set(x, y, -3, x == 8 || x == 14 ? CHISELED : stair(Blocks.STONE_BRICK_STAIRS, Direction.NORTH, x % 2 == 0));
        } else {
            for (int i = 0; i < 6; i++) {
                int x = 7 + (int) (rand(330 + i) * 9), z = -4 - (int) (rand(340 + i) * 3);
                int g = groundAt(x, z);
                if (Math.abs(g - stairTop) > 4) continue;
                set(x, g, z, i % 3 == 0 ? CRACKED : i % 3 == 1 ? stair(Blocks.STONE_BRICK_STAIRS, Direction.from2DDataValue(i), false)
                        : slab(Blocks.STONE_BRICK_SLAB, false));
            }
        }
        for (int z = -1; z >= -4; z--)
            for (int x = 10; x <= 12; x++) {
                if (roll(x, 0, z, 45) < 0.3) continue;
                int g = groundAt(x, z);
                if (Math.abs(g - stairTop) > 2) continue;
                set(x, g - 1, z, roll(x, 1, z, 46) < 0.35 ? Blocks.MOSSY_COBBLESTONE.defaultBlockState() : wall(x, g - 1, z));
                if (level().getBlockState(at(x, g, z)).canBeReplaced()) set(x, g, z, Blocks.AIR.defaultBlockState());
            }
    }

    private int groundAt(int x, int z) {
        BlockPos p = at(x, 0, z);
        return level().getHeight(Heightmap.Types.OCEAN_FLOOR_WG, p.getX(), p.getZ()) - origin.getY();
    }

    // ---- the corridor ----

    private void corridor() {
        for (int z = 15; z <= 20; z++)
            for (int x = 9; x <= 13; x++)
                for (int y = 0; y <= 5; y++) {
                    boolean edge = x == 9 || x == 13 || y == 0 || y == 5;
                    set(x, y, z, edge ? wall(x, y, z) : AIR);
                }
        for (int z = 15; z <= 20; z++) {
            set(10, 4, z, stair(Blocks.STONE_BRICK_STAIRS, Direction.WEST, true));
            set(12, 4, z, stair(Blocks.STONE_BRICK_STAIRS, Direction.EAST, true));
            // a strip of smooth stone down the middle of the floor, worn
            if (roll(11, 0, z, 47) > 0.2) set(11, 0, z, Blocks.SMOOTH_STONE.defaultBlockState());
        }
        // Iron-barred windows into the rock either side, and torches between them.
        for (int x : new int[] {9, 13}) {
            set(x, 2, 17, Blocks.IRON_BARS.defaultBlockState());
            set(x, 3, 17, Blocks.IRON_BARS.defaultBlockState());
        }
        set(10, 3, 19, torch(Direction.EAST));
        set(12, 3, 15, torch(Direction.WEST));
        cobwebs(10, 15, 12, 20, 4, 0.08);
        doorway(21);
    }

    // ---- the survey library: where the builders kept their charts ----

    private void library() {
        shell(3, 0, 21, 19, 7, 31);
        for (int x = 4; x <= 18; x++)
            for (int z = 22; z <= 30; z++) {
                BlockState s = (x == 4 || x == 18 || z == 22 || z == 30) ? purpur(x, 0, z) : ((x + z) % 2 == 0 ? STONE_BRICKS : wall(x, 0, z));
                set(x, 0, z, s);
            }
        doorway(21);
        doorway(31);
        // Shelves along both side walls, two high, broken up by columns; a gallery of slabs over them.
        for (int z = 23; z <= 29; z++)
            for (int x : new int[] {4, 18}) {
                if (z == 26) {
                    for (int y = 1; y <= 6; y++) set(x, y, z, pillar(x, y, z));
                    continue;
                }
                for (int y = 1; y <= 3; y++) {
                    double r = roll(x, y, z, 61);
                    set(x, y, z, r < 0.12 ? AIR : r < 0.2 ? Blocks.COBWEB.defaultBlockState() : Blocks.BOOKSHELF.defaultBlockState());
                }
                set(x + (x == 4 ? 1 : -1), 4, z, slab(Blocks.STONE_BRICK_SLAB, true));
            }
        // The middle: a reading table of planks and a lectern, the pillagers' interest; a chandelier over it.
        for (int x = 9; x <= 13; x++) set(x, 1, 26, x == 11 ? Blocks.LECTERN.defaultBlockState() : Blocks.SPRUCE_SLAB.defaultBlockState()
                .setValue(net.minecraft.world.level.block.SlabBlock.TYPE, net.minecraft.world.level.block.state.properties.SlabType.TOP));
        set(9, 1, 25, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(net.minecraft.world.level.block.StairBlock.FACING, Direction.SOUTH));
        set(13, 1, 27, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(net.minecraft.world.level.block.StairBlock.FACING, Direction.NORTH));
        fill(11, 5, 26, 11, 6, 26, CHAIN);
        lantern(11, 4, 26);
        for (int[] c : new int[][] {{7, 23}, {15, 23}, {7, 29}, {15, 29}}) {
            fill(c[0], 6, c[1], c[0], 6, c[1], CHAIN);
            lantern(c[0], 5, c[1]);
        }
        corbels(4, 22, 18, 30, 6);
        cobwebs(5, 23, 17, 29, 6, 0.08);
        roots(5, 23, 17, 29, 6, 0.04);
    }

    // ---- the storeroom ----

    private void storeroom() {
        shell(6, 0, 31, 16, 5, 37);
        doorway(31);
        doorway(37);
        for (int x = 7; x <= 15; x++)
            for (int z = 32; z <= 36; z++) set(x, 0, z, (x == 7 || x == 15 || z == 32 || z == 36) ? purpur(x, 0, z) : STONE_BRICKS);
        if (inClip(CHEST.getX(), CHEST.getY(), CHEST.getZ())) {
            set(CHEST.getX(), CHEST.getY(), CHEST.getZ(), Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.EAST));
            net.minecraft.world.RandomizableContainer.setBlockEntityLootTable(level(), RandomSource.create(seed ^ origin.asLong()), at(CHEST.getX(), CHEST.getY(), CHEST.getZ()), CHEST_LOOT);
        }
        set(8, 1, 33, Blocks.BARREL.defaultBlockState());
        set(8, 2, 33, Blocks.BARREL.defaultBlockState());
        set(8, 1, 34, Blocks.BARREL.defaultBlockState());
        set(14, 1, 36, Blocks.BARREL.defaultBlockState());
        set(14, 1, 35, Blocks.COBWEB.defaultBlockState());
        set(8, 3, 32, torch(Direction.SOUTH));
        set(14, 3, 36, torch(Direction.NORTH));
        cobwebs(7, 32, 15, 36, 4, 0.1);
        if (inClip(ALTAR.getX(), ALTAR.getY(), ALTAR.getZ()) && rand(200) < EndOverhaulConfig.ruinOverchargeAltarChance())
            io.github.rowena151.endoverhaul.block.VoidAltarBlockEntity.placeSpent(level(), at(ALTAR.getX(), ALTAR.getY(), ALTAR.getZ()), true);
    }

    // ---- the portal room ----

    private void portalRoom() {
        shell(4, 0, 37, 18, 9, 49);
        doorway(37);
        for (int x = 5; x <= 17; x++)
            for (int z = 38; z <= 48; z++) set(x, 0, z, (x == 5 || x == 17 || z == 38 || z == 48) ? purpur(x, 0, z) : wall(x, 0, z));
        // Lava pools either side of the frame, sunk into the floor and railed off, as in the old strongholds.
        for (int[] p : new int[][] {{6, 7}, {16, 17}}) {
            for (int x = p[0]; x <= p[1]; x++)
                for (int z = 40; z <= 45; z++) {
                    set(x, -1, z, wall(x, -1, z));
                    set(x, 0, z, Blocks.LAVA.defaultBlockState());
                }
            int rail = p[0] == 6 ? 8 : 15;
            for (int z = 40; z <= 45; z++) set(rail, 1, z, Blocks.STONE_BRICK_WALL.defaultBlockState());
            for (int x = p[0]; x <= p[1]; x++) {
                set(x, 1, 39, Blocks.STONE_BRICK_WALL.defaultBlockState());
                set(x, 1, 46, Blocks.STONE_BRICK_WALL.defaultBlockState());
            }
        }
        // The dais: a ring of slabs round the frame, steps up on the side you come in by.
        for (int x = 10; x <= 13; x++) {
            set(x, 1, 40, slab(Blocks.STONE_BRICK_SLAB, false));
            set(x, 1, 45, slab(Blocks.STONE_BRICK_SLAB, false));
        }
        for (int z = 41; z <= 44; z++) {
            set(9, 1, z, slab(Blocks.STONE_BRICK_SLAB, false));
            set(14, 1, z, slab(Blocks.STONE_BRICK_SLAB, false));
        }
        set(11, 1, 39, stair(Blocks.STONE_BRICK_STAIRS, Direction.SOUTH, false));
        set(12, 1, 39, stair(Blocks.STONE_BRICK_STAIRS, Direction.SOUTH, false));
        BlockPos corner = new BlockPos(FRAME_X, 1, FRAME_Z);
        List<BlockPos> ring = ThresholdFrameBlock.ring(corner);
        int sockets = 2 + (int) (rand(1) * 3);
        List<Integer> sides = new ArrayList<>(List.of(0, 2, 4, 6));
        for (int i = sides.size() - 1; i > 0; i--) {
            int j = (int) (rand(100 + i) * (i + 1));
            Integer t = sides.get(i);
            sides.set(i, sides.get(j));
            sides.set(j, t);
        }
        List<Integer> chosen = sides.subList(0, sockets);
        int prefilled = sockets - 2;
        BlockState frame = ModBlocks.THRESHOLD_FRAME.get().defaultBlockState();
        for (int i = 0; i < ring.size(); i++) {
            BlockPos r = ring.get(i);
            int idx = chosen.indexOf(i);
            set(r.getX(), r.getY(), r.getZ(), frame.setValue(ThresholdFrameBlock.SOCKET, idx >= 0).setValue(ThresholdFrameBlock.EYE, idx >= 0 && idx < prefilled));
        }
        for (BlockPos o : ThresholdFrameBlock.opening(corner)) set(o.getX(), 0, o.getZ(), Blocks.BEDROCK.defaultBlockState());
        // Columns at the corners, the builders' End-stone mural over the far wall, iron-barred windows.
        for (int[] c : new int[][] {{5, 38}, {17, 38}, {5, 48}, {17, 48}})
            for (int y = 1; y <= 8; y++) set(c[0], y, c[1], pillar(c[0], y, c[1]));
        mural(13, 6, 49, Direction.SOUTH, 4, 5, 3);
        corbels(5, 38, 17, 48, 8);
        for (int z : new int[] {41, 44}) {
            set(4, 4, z, Blocks.IRON_BARS.defaultBlockState());
            set(18, 4, z, Blocks.IRON_BARS.defaultBlockState());
        }
        for (int[] t : new int[][] {{5, 42, 0}, {17, 43, 1}, {8, 48, 2}, {15, 48, 2}}) {
            Direction d = t[2] == 0 ? Direction.EAST : t[2] == 1 ? Direction.WEST : Direction.NORTH;
            set(t[0], 4, t[1], torch(d));
        }
        fill(11, 8, 46, 11, 8, 46, CHAIN);
        lantern(11, 7, 46);
        // The silverfish nest under the stair, as in any stronghold's portal room.
        if (EndOverhaulConfig.strongholdSilverfishSpawner() && inClip(16, 1, 47)) {
            set(16, 1, 47, Blocks.SPAWNER.defaultBlockState());
            if (level().getBlockEntity(at(16, 1, 47)) instanceof SpawnerBlockEntity sp)
                sp.setEntityId(EntityType.SILVERFISH, RandomSource.create(seed));
        }
        cobwebs(6, 39, 16, 47, 8, 0.05);
    }
}
