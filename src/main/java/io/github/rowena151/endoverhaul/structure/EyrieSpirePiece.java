package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModDragon;
import io.github.rowena151.endoverhaul.registry.ModGround;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * The Eyrie Spire (T13): a broken, floating, chorus-grown spire that holds the Eyrie Vault, between the Eyrie portal and
 * the perch, with its forecourt round the portal. Built from {@link SpireBlueprint}; origin is the Spire's centre on the
 * ground. Clipped per chunk like every {@link BuildPiece}, so it is safe on parallel world-gen threads.
 */
public class EyrieSpirePiece extends BuildPiece {
    public static final ResourceKey<LootTable> CHEST_LOOT = ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE,
            io.github.rowena151.endoverhaul.EndOverhaul.id("chests/eyrie_spire"));
    /** The Eyrie's chained Rift Gate halves in their shrines (relative x, z): the Spire builds round them. */
    private final int[] halves;

    public EyrieSpirePiece(BlockPos origin, long seed, int[] halves) {
        super(ModDragon.EYRIE_SPIRE_PIECE.get(), origin, seed, box(origin));
        this.halves = halves;
    }

    public EyrieSpirePiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModDragon.EYRIE_SPIRE_PIECE.get(), tag);
        this.halves = tag.getIntArray("halves");
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super.addAdditionalSaveData(ctx, tag);
        tag.putIntArray("halves", halves);
    }

    private static BoundingBox box(BlockPos o) {
        return new BoundingBox(o.getX() - 17, o.getY() - 32, o.getZ() - 22, o.getX() + 17, o.getY() + 46, o.getZ() + 20);
    }

    private boolean nearHalf(int x, int z) {
        for (int i = 0; i + 1 < halves.length; i += 2)
            if (Math.abs(x - halves[i]) <= EyrieShrine.R && Math.abs(z - halves[i + 1]) <= EyrieShrine.R) return true;
        return false;
    }

    private static boolean court(int x, int z) {
        return Math.abs(x) <= SpireBlueprint.COURT_HALF && z >= SpireBlueprint.COURT_Z0 && z <= SpireBlueprint.COURT_Z1;
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator gen, RandomSource random,
            BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        begin(level, box);
        BlockState air = Blocks.AIR.defaultBlockState();
        // Clear the ground the court and the tower stand in (a slope or chorus would cut into them).
        for (int x = -9; x <= 9; x++)
            for (int z = SpireBlueprint.COURT_Z0; z <= 9; z++) {
                if (nearHalf(x, z) || !inClip(x, 0, z)) continue;
                boolean tower = SpireBlueprint.oct(x, z, SpireBlueprint.ROCK);
                if (!tower && !court(x, z) && !(Math.abs(x) <= 1 && z < -4)) continue;
                fill(x, 0, z, x, tower ? 16 : 9, z, air);
            }
        Map<Long, BlockState> print = SpireBlueprint.get(EndOverhaulConfig.spireDebris(), SpireBlueprint.variant(seed, origin.getX(), origin.getZ()));
        BlockPos.MutableBlockPos rel = new BlockPos.MutableBlockPos();
        for (Map.Entry<Long, BlockState> e : print.entrySet()) {
            rel.set(BlockPos.getX(e.getKey()), BlockPos.getY(e.getKey()), BlockPos.getZ(e.getKey()));
            int x = rel.getX(), y = rel.getY(), z = rel.getZ();
            if (!inClip(x, y, z) || nearHalf(x, z)) continue; // the shrines' columns, at every height (their ground may stand higher)
            BlockState s = e.getValue();
            BlockPos at = at(x, y, z);
            if (s.hasBlockEntity()) level.getChunk(at).removeBlockEntity(at);
            level.setBlock(at, s, 2);
            if (s.is(io.github.rowena151.endoverhaul.registry.ModEnchanting.EYRIE_VAULT.get())
                    && level.getBlockEntity(at) instanceof net.minecraft.world.level.block.entity.vault.VaultBlockEntity vault)
                vault.setConfig(new net.minecraft.world.level.block.entity.vault.VaultConfig(io.github.rowena151.endoverhaul.dragon.EyrieRewards.VAULT_LOOT,
                        4.0, 4.5, new net.minecraft.world.item.ItemStack(io.github.rowena151.endoverhaul.registry.ModItems.DRAGON_SCALE.get()),
                        java.util.Optional.empty()));
            if (s.is(Blocks.CHEST)) net.minecraft.world.RandomizableContainer.setBlockEntityLootTable(level, random, at, CHEST_LOOT);
            // Ground pieces stand on foundations down to the island.
            if (y == 0 && SpireBlueprint.oct(x, z, SpireBlueprint.ROCK + 1)) foundation(x, -1, z, ModGround.VOID_SLATE.get().defaultBlockState(), 24);
            if (y == -1) foundation(x, -2, z, Blocks.END_STONE.defaultBlockState(), 24);
        }
        EyriePortal.build(this::set, SpireBlueprint.PORTAL_DX, 0, SpireBlueprint.PORTAL_DZ); // set clips to this chunk
        EyriePortal.surround(this::set, SpireBlueprint.PORTAL_DX, 0, SpireBlueprint.PORTAL_DZ);
        // Overcharge's point of interest: a spent Void Altar on the forecourt, by the east pylon, clear of the portal's
        // lane to the steps. Full strength.
        if (EndOverhaulConfig.spireOverchargeAltar() && inClip(ALTAR.getX(), ALTAR.getY(), ALTAR.getZ()))
            io.github.rowena151.endoverhaul.block.VoidAltarBlockEntity.placeSpent(level, at(ALTAR.getX(), ALTAR.getY(), ALTAR.getZ()), true);
    }

    /** The forecourt's spent Void Altar (piece-local). */
    public static final BlockPos ALTAR = new BlockPos(3, 0, -10);
}
