package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.ThresholdFrameBlock;
import io.github.rowena151.endoverhaul.entity.ThresholdKeeper;
import io.github.rowena151.endoverhaul.registry.ModBlocks;
import io.github.rowena151.endoverhaul.registry.ModEntities;
import io.github.rowena151.endoverhaul.registry.ModItems;
import io.github.rowena151.endoverhaul.registry.ModStructures;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.VaultBlock;
import net.minecraft.world.level.block.entity.vault.VaultBlockEntity;
import net.minecraft.world.level.block.entity.vault.VaultConfig;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * The Threshold Ruin, built in code. Layout (x across, z inward from the stair, y up from the floor):
 * a broken portico on the surface over a stair down (z 0–14), the Keeper's hall (z 15–31) with a wing off each side
 * ({@link ThresholdRuinWingPiece}), the vault (z 31–37) and the frame room (z 37–47) whose 2×2 opening corner is at
 * ({@link #FRAME_X}, 1, {@link #FRAME_Z}). End stone worn in patches, purpur crumbling, murals set into the walls,
 * and the Overworld's slow work on it: rock sealed round it where caves reached it, roots and cobwebs, a fallen
 * patch of the hall's ceiling.
 */
public class ThresholdRuinPiece extends RuinBuild {
    public static final int DEPTH = 15;
    public static final int FRAME_X = 11, FRAME_Z = 42;
    public static final ResourceKey<LootTable> VAULT_LOOT =
            ResourceKey.create(Registries.LOOT_TABLE, EndOverhaul.id("vault/threshold_ruin"));

    private static final BlockState CHAIN = Blocks.CHAIN.defaultBlockState().setValue(ChainBlock.AXIS, Direction.Axis.Y);

    /** Extra height of the entrance shaft when the ground at the stair top is higher than the stair. */
    private final int shaft;

    public ThresholdRuinPiece(BlockPos origin, long seed, int shaft) {
        super(ModStructures.THRESHOLD_RUIN_PIECE.get(), origin, seed,
                new BoundingBox(origin.getX(), origin.getY() - 1, origin.getZ() - 4, origin.getX() + 22, origin.getY() + DEPTH + 1 + shaft, origin.getZ() + 48));
        this.shaft = shaft;
    }

    public ThresholdRuinPiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModStructures.THRESHOLD_RUIN_PIECE.get(), tag);
        this.shaft = tag.getInt("shaft");
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super.addAdditionalSaveData(ctx, tag);
        tag.putInt("shaft", shaft);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator gen, RandomSource random,
            BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        begin(level, box);
        // The rock first, so the rooms are cut out of it.
        encase(1, 0, 15, 21, 9, 31);
        encase(6, 0, 31, 16, 6, 37);
        encase(6, 0, 37, 16, 7, 47);
        stair();
        hall();
        vault();
        frameRoom();
    }

    // ---- the way in ----

    private void stair() {
        for (int z = 0; z <= 14; z++) {
            int f = Math.max(0, 14 - z);
            for (int x = 9; x <= 13; x++)
                for (int y = Math.max(0, f - 1); y <= f + 5; y++) set(x, y, z, wall(x, y, z));
            fill(10, f + 1, z, 12, f + 4, z, AIR);
            for (int x = 10; x <= 12; x++) {
                // Worn treads: the middle of each step is worn to a slab where feet went, here and there.
                boolean worn = x == 11 && f > 0 && roll(x, f, z, 41) < 0.35;
                set(x, f, z, f > 0 ? (worn ? slab(Blocks.END_STONE_BRICK_SLAB, true) : stair(Blocks.END_STONE_BRICK_STAIRS, Direction.NORTH, false)) : wall(x, f, z));
            }
            // Ribs every four steps: purpur pillars in the walls, corbels at the ceiling's edges; lights between.
            if (z % 4 == 1) {
                for (int y = f + 1; y <= f + 4; y++) {
                    set(9, y, z, pillar(9, y, z));
                    set(13, y, z, pillar(13, y, z));
                }
                set(10, f + 4, z, stair(Blocks.PURPUR_STAIRS, Direction.WEST, true));
                set(12, f + 4, z, stair(Blocks.PURPUR_STAIRS, Direction.EAST, true));
            } else if (z % 4 == 3) sconce(11, f + 4, z, Direction.DOWN);
        }
        // Open the top so the stair reads from the surface.
        fill(10, DEPTH, 0, 12, DEPTH + 1, 1, AIR);
        // The ground over the stair top can sit higher than the stair: the entrance ground differs from the frame's,
        // and the structure's terrain adaptation piles earth over the box. Run a laddered shaft up to it.
        BlockPos top0 = at(11, 0, 0);
        // Same answer from every chunk the shaft touches: neighbours of the chunk being built are readable.
        int ground = level().getHeight(Heightmap.Types.WORLD_SURFACE_WG, top0.getX(), top0.getZ()) - origin.getY();
        int top = Math.max(DEPTH + 1 + shaft, ground);
        if (top > DEPTH + 1) {
            for (int x = 9; x <= 13; x++)
                for (int y = DEPTH; y <= top; y++)
                    for (int z = -1; z <= 2; z++) set(x, y, z, wall(x, y, z));
            fill(10, DEPTH, 0, 12, top, 1, AIR);
            BlockState ladder = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH);
            for (int y = DEPTH + 1; y <= top; y++) set(11, y, 0, ladder);
        }
        for (int z = 0; z <= 6; z++) {
            int f = Math.max(0, 14 - z);
            if (z <= 1 && top > DEPTH + 1) continue; // the shaft and its ladder
            for (int x = 10; x <= 12; x++)
                if (roll(x, f + 4, z, 43) < 0.25 && inClip(x, f + 4, z) && level().getBlockState(at(x, f + 4, z)).isAir()
                        && level().getBlockState(at(x, f + 5, z)).isSolid())
                    set(x, f + 4, z, Blocks.HANGING_ROOTS.defaultBlockState());
        }
        portico(top);
    }

    /**
     * What stands of the way in on the surface: four columns round the stair's mouth, broken at different heights, a
     * lintel across the front pair only when both still reach it (else it lies in pieces in front), and a path of
     * sunken slabs leading out. Every column stands on a foundation down to the ground.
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
            height[i] = 2 + (int) (rand(300 + i) * 4); // 2..5 above the ground
            foundation(x, g - 1, z, BRICKS, 8);
            set(x, g, z, BRICKS);
            for (int y = g + 1; y < g + height[i]; y++) set(x, y, z, pillar(x, y, z));
            // The broken top: a crumbled stub or a slab, never a clean cut.
            set(x, g + height[i], z, rand(310 + i) < 0.5 ? slab(io.github.rowena151.endoverhaul.registry.ModCities.CRUMBLED_PURPUR_SLAB.get(), false)
                    : io.github.rowena151.endoverhaul.registry.ModCities.CRUMBLED_PURPUR_PILLAR.get().defaultBlockState());
            int mz = z + (z < 0 ? -1 : 1);
            if (rand(320 + i) < 0.4 && inClip(x, g, mz) && level().getBlockState(at(x, g, mz)).isAir()) set(x, g, mz, Blocks.MOSS_CARPET.defaultBlockState());
        }
        int gl = groundAt(8, -3), gr = groundAt(14, -3);
        if (height[0] >= 5 && height[1] >= 5 && gl == gr) {
            int y = gl + 5;
            for (int x = 8; x <= 14; x++) set(x, y, -3, x == 8 || x == 14 ? BRICKS : stair(Blocks.END_STONE_BRICK_STAIRS, Direction.NORTH, x % 2 == 0));
        } else {
            // The lintel fell: its pieces lie in front of the stair.
            for (int i = 0; i < 6; i++) {
                int x = 7 + (int) (rand(330 + i) * 9), z = -4 - (int) (rand(340 + i) * 3);
                int g = groundAt(x, z);
                if (Math.abs(g - stairTop) > 4) continue;
                set(x, g, z, i % 3 == 0 ? BRICKS : i % 3 == 1 ? stair(Blocks.END_STONE_BRICK_STAIRS, Direction.from2DDataValue(i), false)
                        : slab(Blocks.END_STONE_BRICK_SLAB, false));
            }
        }
        // A path of sunken slabs out from the mouth, half lost in the grass.
        for (int z = -1; z >= -4; z--)
            for (int x = 10; x <= 12; x++) {
                if (roll(x, 0, z, 45) < 0.35) continue;
                int g = groundAt(x, z);
                if (Math.abs(g - stairTop) > 2) continue;
                set(x, g - 1, z, roll(x, 1, z, 46) < 0.3 ? io.github.rowena151.endoverhaul.registry.ModLith.WORN_END_STONE.get().defaultBlockState() : BRICKS);
                if (level().getBlockState(at(x, g, z)).canBeReplaced()) set(x, g, z, AIR);
            }
    }

    /** The first open block over the ground at (x, z), relative to the origin. */
    private int groundAt(int x, int z) {
        BlockPos p = at(x, 0, z);
        return level().getHeight(Heightmap.Types.OCEAN_FLOOR_WG, p.getX(), p.getZ()) - origin.getY();
    }

    // ---- the Keeper's hall ----

    private void hall() {
        shell(1, 0, 15, 21, 9, 31);
        // Floor: obsidian and brick checker inside a purpur border, a ring of crying obsidian where the Keeper stands.
        for (int x = 2; x <= 20; x++)
            for (int z = 16; z <= 30; z++) {
                BlockState s = (x + z) % 2 == 0 ? OBSIDIAN : wall(x, 0, z);
                if (x == 2 || x == 20 || z == 16 || z == 30) s = purpur(x, 0, z);
                double d = Math.hypot(x - 11, z - 23);
                if (d > 3.5 && d < 4.5) s = CRYING;
                set(x, 0, z, s);
            }
        fill(10, 1, 15, 12, 3, 15, AIR); // from the stair
        fill(10, 1, 31, 12, 3, 31, AIR); // to the vault
        fill(1, 1, 22, 1, 3, 24, AIR); // to the west wing
        fill(21, 1, 22, 21, 3, 24, AIR); // to the east wing
        // Doorways framed: pillars either side, a stepped lintel.
        for (int[] d : new int[][] {{9, 15, 13, 15}, {9, 31, 13, 31}}) {
            for (int y = 1; y <= 3; y++) {
                set(d[0], y, d[1], pillar(d[0], y, d[1]));
                set(d[2], y, d[3], pillar(d[2], y, d[3]));
            }
            for (int x = d[0]; x <= d[2]; x++) set(x, 4, d[1], purpur(x, 4, d[1]));
        }
        for (int x : new int[] {1, 21})
            for (int y = 1; y <= 3; y++) {
                set(x, y, 21, pillar(x, y, 21));
                set(x, y, 25, pillar(x, y, 25));
            }
        // The four 2×2 pillars (cover from the Eye's Glare), with plinths and flared capitals.
        for (int[] c : new int[][] {{5, 19}, {17, 19}, {5, 27}, {17, 27}}) {
            for (int x = c[0]; x <= c[0] + 1; x++)
                for (int z = c[1]; z <= c[1] + 1; z++) {
                    for (int y = 1; y <= 8; y++) set(x, y, z, pillar(x, y, z));
                }
            for (int x = c[0] - 1; x <= c[0] + 2; x++)
                for (int z = c[1] - 1; z <= c[1] + 2; z++) {
                    boolean ring = x == c[0] - 1 || x == c[0] + 2 || z == c[1] - 1 || z == c[1] + 2;
                    if (!ring) continue;
                    Direction out = x == c[0] - 1 ? Direction.WEST : x == c[0] + 2 ? Direction.EAST : z == c[1] - 1 ? Direction.NORTH : Direction.SOUTH;
                    boolean corner = (x == c[0] - 1 || x == c[0] + 2) && (z == c[1] - 1 || z == c[1] + 2);
                    set(x, 1, z, corner ? slab(Blocks.END_STONE_BRICK_SLAB, false) : stair(Blocks.END_STONE_BRICK_STAIRS, out.getOpposite(), false));
                    set(x, 8, z, corner ? slab(Blocks.PURPUR_SLAB, true) : stair(Blocks.PURPUR_STAIRS, out.getOpposite(), true));
                }
            sconce(c[0], 6, c[1] - 1, Direction.NORTH);
            sconce(c[0] + 1, 6, c[1] + 2, Direction.SOUTH);
        }
        // Walls: inset murals between pilasters; the murals tell why the hall was built.
        corbels(2, 16, 20, 30, 8);
        int design = (int) (rand(400) * MURALS.length);
        for (int z : new int[] {19, 27}) {
            pilaster(2, z, 0, 8, Direction.EAST);
            pilaster(20, z, 0, 8, Direction.WEST);
        }
        mural(1, 6, 18, Direction.WEST, design, 3, 5);
        mural(1, 6, 30, Direction.WEST, design + 1, 3, 5);
        mural(21, 6, 16, Direction.EAST, design + 2, 3, 5);
        mural(21, 6, 28, Direction.EAST, design + 3, 3, 5);
        mural(5, 6, 31, Direction.SOUTH, design + 4, 3, 5); // the back wall, either side of the vault door
        mural(19, 6, 31, Direction.SOUTH, design + 2, 3, 5);
        // Ribs across the ceiling: a purpur beam each way through the middle.
        for (int x = 3; x <= 19; x++) set(x, 8, 23, x % 4 == 3 ? purpur(x, 8, 23) : slab(Blocks.PURPUR_SLAB, true));
        for (int z = 17; z <= 29; z++) set(11, 8, z, z % 4 == 3 ? purpur(11, 8, z) : slab(Blocks.PURPUR_SLAB, true));
        // Chains hang from the ceiling: the Keeper's material, and a preview of grounding.
        for (int i = 0; i < 9; i++) {
            int x = 3 + (int) (rand(10 + i) * 17), z = 17 + (int) (rand(30 + i) * 13), len = 1 + (int) (rand(50 + i) * 4);
            int hook = x == 11 || z == 23 ? 7 : 8; // up to the ceiling, or to the rib it hangs from
            fill(x, hook + 1 - len, z, x, hook, z, CHAIN);
            if (rand(60 + i) < 0.4) set(x, hook - len, z, Blocks.SOUL_LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true));
        }
        // A corner of the ceiling has come down.
        int corner = (int) (rand(410) * 4);
        caveIn(corner % 2 == 0 ? 7 : 15, corner < 2 ? 17 : 29, 0, 9, 2);
        cobwebs(2, 16, 20, 30, 7, 0.06);
        // Lore on the floor: candles at the pillars' feet, pots of the builders' things.
        for (int i = 0; i < 4; i++) {
            int x = i % 2 == 0 ? 3 : 19, z = i < 2 ? 21 : 25;
            if (rand(420 + i) < 0.6) candles(x, 1, z, 430 + i);
        }
        for (int i = 0; i < 3; i++) {
            int x = i == 1 ? 19 : 3, z = 17 + i * 6;
            if (rand(440 + i) < 0.5) set(x, 1, z, Blocks.DECORATED_POT.defaultBlockState());
        }
        if (inClip(11, 1, 23)) spawnKeeper(at(11, 1, 23));
    }

    private void spawnKeeper(BlockPos pos) {
        ThresholdKeeper keeper = ModEntities.THRESHOLD_KEEPER.get().create(level().getLevel());
        if (keeper == null) return;
        keeper.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
        keeper.setHome(pos);
        keeper.setPersistenceRequired();
        keeper.finalizeSpawn(level(), level().getCurrentDifficultyAt(pos), MobSpawnType.STRUCTURE, null);
        level().addFreshEntityWithPassengers(keeper);
    }

    // ---- the vault ----

    private void vault() {
        shell(6, 0, 31, 16, 6, 37);
        fill(10, 1, 31, 12, 3, 31, AIR);
        fill(10, 1, 37, 12, 3, 37, AIR);
        for (int x = 7; x <= 15; x++)
            for (int z = 32; z <= 36; z++) set(x, 0, z, (x == 7 || x == 15 || z == 32 || z == 36) ? OBSIDIAN : purpur(x, 0, z));
        // Dragon-motif surround: purpur and obsidian framing the vault.
        fill(9, 1, 36, 13, 4, 36, PURPUR);
        fill(10, 4, 36, 12, 4, 36, OBSIDIAN);
        set(11, 5, 36, CRYING);
        // No dragon heads here: the head is the dragon's own drop (docs/05). End rods stand in for the eyes of the motif.
        set(10, 1, 36, PILLAR);
        set(12, 1, 36, PILLAR);
        set(9, 4, 35, stair(Blocks.PURPUR_STAIRS, Direction.SOUTH, true));
        set(13, 4, 35, stair(Blocks.PURPUR_STAIRS, Direction.SOUTH, true));
        sconce(10, 2, 35, Direction.NORTH);
        sconce(12, 2, 35, Direction.NORTH);
        BlockPos v = at(11, 1, 35);
        if (inClip(11, 1, 35)) {
            level().setBlock(v, io.github.rowena151.endoverhaul.registry.ModEnchanting.RUIN_VAULT.get().defaultBlockState().setValue(VaultBlock.FACING, Direction.NORTH), 2);
            if (level().getBlockEntity(v) instanceof VaultBlockEntity vault)
                vault.setConfig(new VaultConfig(VAULT_LOOT, 4.0, 4.5, new ItemStack(ModItems.TRIAL_KEY.get()), Optional.empty()));
        }
        // Side walls: a mural each, pilasters at the corners.
        mural(6, 4, 35, Direction.WEST, (int) (rand(450) * MURALS.length), 3, 3);
        mural(16, 4, 33, Direction.EAST, 4, 3, 3);
        corbels(7, 32, 15, 36, 5);
        sconce(8, 4, 32, Direction.DOWN);
        sconce(14, 4, 32, Direction.DOWN);
        cobwebs(7, 32, 15, 36, 4, 0.05);
        // Overcharge's point of interest: a spent Void Altar in the vault room's corner, at full strength.
        if (inClip(ALTAR.getX(), ALTAR.getY(), ALTAR.getZ()) && rand(200) < io.github.rowena151.endoverhaul.config.EndOverhaulConfig.ruinOverchargeAltarChance())
            io.github.rowena151.endoverhaul.block.VoidAltarBlockEntity.placeSpent(level(), at(ALTAR.getX(), ALTAR.getY(), ALTAR.getZ()), true);
    }

    /** The vault room's spent Void Altar (piece-local), beside the east end rod. */
    public static final BlockPos ALTAR = new BlockPos(14, 1, 33);

    // ---- the frame room ----

    private void frameRoom() {
        shell(6, 0, 37, 16, 7, 47);
        fill(10, 1, 37, 12, 3, 37, AIR);
        for (int x = 7; x <= 15; x++)
            for (int z = 38; z <= 46; z++) set(x, 0, z, Math.hypot(x - 11.5, z - 42.5) < 3.2 ? CRYING : OBSIDIAN);
        // Corner columns and a ring of steps round the frame.
        for (int[] c : new int[][] {{7, 38}, {15, 38}, {7, 46}, {15, 46}})
            for (int y = 1; y <= 6; y++) set(c[0], y, c[1], pillar(c[0], y, c[1]));
        for (int x = 10; x <= 13; x++) {
            set(x, 1, 40, slab(Blocks.PURPUR_SLAB, false));
            set(x, 1, 45, slab(Blocks.PURPUR_SLAB, false));
        }
        for (int z = 41; z <= 44; z++) {
            set(9, 1, z, slab(Blocks.PURPUR_SLAB, false));
            set(14, 1, z, slab(Blocks.PURPUR_SLAB, false));
        }
        BlockPos corner = new BlockPos(FRAME_X, 1, FRAME_Z);
        List<BlockPos> ring = ThresholdFrameBlock.ring(corner);
        // 2–4 sockets, one per side at most; every ring needs exactly two more Eyes.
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
            BlockState s = frame.setValue(ThresholdFrameBlock.SOCKET, idx >= 0).setValue(ThresholdFrameBlock.EYE, idx >= 0 && idx < prefilled);
            set(r.getX(), r.getY(), r.getZ(), s);
        }
        for (BlockPos o : ThresholdFrameBlock.opening(corner)) set(o.getX(), 0, o.getZ(), Blocks.BEDROCK.defaultBlockState());
        // The back wall: they leave by the frame.
        mural(13, 5, 47, Direction.SOUTH, 4, 5, 3);
        corbels(7, 38, 15, 46, 6);
        sconce(8, 5, 38, Direction.DOWN);
        sconce(14, 5, 46, Direction.DOWN);
        candles(8, 1, 45, 460);
        candles(14, 1, 39, 462);
        cobwebs(7, 38, 15, 46, 5, 0.05);
    }
}
