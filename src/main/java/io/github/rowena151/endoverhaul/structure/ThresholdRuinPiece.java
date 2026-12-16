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
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.EndRodBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.VaultBlock;
import net.minecraft.world.level.block.entity.vault.VaultBlockEntity;
import net.minecraft.world.level.block.entity.vault.VaultConfig;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * The Threshold Ruin, built in code. Layout (x across, z inward from the stair, y up from the floor):
 * a stair down from the surface (z 0–14), the Keeper's hall (z 15–31), the vault (z 31–37) and the frame room
 * (z 37–47) whose 2×2 opening corner is at ({@link #FRAME_X}, 1, {@link #FRAME_Z}).
 */
public class ThresholdRuinPiece extends BuildPiece {
    public static final int DEPTH = 15;
    public static final int FRAME_X = 11, FRAME_Z = 42;
    public static final ResourceKey<LootTable> VAULT_LOOT =
            ResourceKey.create(Registries.LOOT_TABLE, EndOverhaul.id("vault/threshold_ruin"));

    private static final BlockState BRICKS = Blocks.END_STONE_BRICKS.defaultBlockState();
    private static final BlockState AIR = Blocks.CAVE_AIR.defaultBlockState();
    private static final BlockState PILLAR = Blocks.PURPUR_PILLAR.defaultBlockState();
    private static final BlockState PURPUR = Blocks.PURPUR_BLOCK.defaultBlockState();
    private static final BlockState OBSIDIAN = Blocks.OBSIDIAN.defaultBlockState();
    private static final BlockState CHAIN = Blocks.CHAIN.defaultBlockState().setValue(ChainBlock.AXIS, Direction.Axis.Y);

    /** Extra height of the entrance shaft when the ground at the stair top is higher than the stair. */
    private final int shaft;

    public ThresholdRuinPiece(BlockPos origin, long seed, int shaft) {
        super(ModStructures.THRESHOLD_RUIN_PIECE.get(), origin, seed,
                new BoundingBox(origin.getX(), origin.getY(), origin.getZ() - 1, origin.getX() + 22, origin.getY() + DEPTH + 1 + shaft, origin.getZ() + 47));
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
        stair();
        hall();
        vault();
        frameRoom();
    }

    private void stair() {
        BlockState step = Blocks.END_STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH);
        for (int z = 0; z <= 14; z++) {
            int f = Math.max(0, 14 - z);
            fill(9, Math.max(0, f - 1), z, 13, f + 5, z, BRICKS);
            fill(10, f + 1, z, 12, f + 4, z, AIR);
            fill(10, f, z, 12, f, z, f > 0 ? step : BRICKS);
            if (z % 4 == 2) set(11, f + 4, z, Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, Direction.DOWN));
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
            fill(9, DEPTH, -1, 13, top, 2, BRICKS);
            fill(10, DEPTH, 0, 12, top, 1, AIR);
            BlockState ladder = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH);
            for (int y = DEPTH + 1; y <= top; y++) set(11, y, 0, ladder);
        }
    }

    private void hall() {
        room(1, 0, 15, 21, 9, 31, BRICKS, AIR);
        for (int x = 2; x <= 20; x++)
            for (int z = 16; z <= 30; z++) set(x, 0, z, (x + z) % 2 == 0 ? OBSIDIAN : BRICKS);
        fill(10, 1, 15, 12, 3, 15, AIR); // from the stair
        fill(10, 1, 31, 12, 3, 31, AIR); // to the vault
        for (int[] c : new int[][] {{5, 19}, {17, 19}, {5, 27}, {17, 27}}) {
            fill(c[0], 1, c[1], c[0] + 1, 8, c[1] + 1, PILLAR); // 2×2: cover from the Eye's Glare
            set(c[0], 6, c[1] - 1, Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, Direction.NORTH));
            set(c[0], 6, c[1] + 2, Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, Direction.SOUTH));
        }
        // Chains hang from the ceiling: the Keeper's material, and a preview of grounding.
        for (int i = 0; i < 9; i++) {
            int x = 3 + (int) (rand(10 + i) * 17), z = 17 + (int) (rand(30 + i) * 13), len = 1 + (int) (rand(50 + i) * 4);
            fill(x, 9 - len, z, x, 8, z, CHAIN);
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

    private void vault() {
        room(6, 0, 31, 16, 6, 37, BRICKS, AIR);
        fill(10, 1, 31, 12, 3, 31, AIR);
        fill(10, 1, 37, 12, 3, 37, AIR);
        fill(7, 0, 32, 15, 0, 36, PURPUR);
        // Dragon-motif surround: purpur and obsidian framing the vault.
        fill(9, 1, 36, 13, 4, 36, PURPUR);
        fill(10, 4, 36, 12, 4, 36, OBSIDIAN);
        // No dragon heads here: the head is the dragon's own drop (docs/05). End rods stand in for the eyes of the motif.
        set(10, 1, 36, Blocks.PURPUR_PILLAR.defaultBlockState());
        set(12, 1, 36, Blocks.PURPUR_PILLAR.defaultBlockState());
        set(10, 2, 35, Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, Direction.NORTH));
        set(12, 2, 35, Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, Direction.NORTH));
        BlockPos v = at(11, 1, 35);
        if (inClip(11, 1, 35)) {
            level().setBlock(v, io.github.rowena151.endoverhaul.registry.ModEnchanting.RUIN_VAULT.get().defaultBlockState().setValue(VaultBlock.FACING, Direction.NORTH), 2);
            if (level().getBlockEntity(v) instanceof VaultBlockEntity vault)
                vault.setConfig(new VaultConfig(VAULT_LOOT, 4.0, 4.5, new ItemStack(ModItems.TRIAL_KEY.get()), Optional.empty()));
        }
        set(8, 4, 32, Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, Direction.DOWN));
        set(14, 4, 32, Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, Direction.DOWN));
        // Overcharge's point of interest: a spent Void Altar in the vault room's corner, at full strength.
        if (inClip(ALTAR.getX(), ALTAR.getY(), ALTAR.getZ()) && rand(200) < io.github.rowena151.endoverhaul.config.EndOverhaulConfig.ruinOverchargeAltarChance())
            io.github.rowena151.endoverhaul.block.VoidAltarBlockEntity.placeSpent(level(), at(ALTAR.getX(), ALTAR.getY(), ALTAR.getZ()), true);
    }

    /** The vault room's spent Void Altar (piece-local), beside the east end rod. */
    public static final BlockPos ALTAR = new BlockPos(14, 1, 33);

    private void frameRoom() {
        room(6, 0, 37, 16, 7, 47, BRICKS, AIR);
        fill(10, 1, 37, 12, 3, 37, AIR);
        fill(7, 0, 38, 15, 0, 46, OBSIDIAN);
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
        set(7, 5, 38, Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, Direction.DOWN));
        set(15, 5, 46, Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, Direction.DOWN));
    }
}
