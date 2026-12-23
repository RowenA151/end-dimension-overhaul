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
    /** The landing's floor (the shrines' floor) relative to the Spire's origin; {@link #ANY_HEIGHT} in a Spire saved before it. */
    private final int landDy;
    /** Each half's shrine form ({@link EyrieLanding#grand}) and the side facing its satellite. */
    private final boolean[] grand;
    private final net.minecraft.core.Direction[] out;
    /** How far the yard's ground lies above the Spire's. */
    private final int yardDy;
    private static final int ANY_HEIGHT = Integer.MIN_VALUE;

    public EyrieSpirePiece(BlockPos origin, long seed, int[] halves, int landDy, int yardDy) {
        super(ModDragon.EYRIE_SPIRE_PIECE.get(), origin, seed, box(origin));
        this.halves = halves;
        this.landDy = landDy;
        this.yardDy = yardDy;
        this.grand = new boolean[halves.length / 2];
        this.out = new net.minecraft.core.Direction[halves.length / 2];
        forms();
    }

    public EyrieSpirePiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModDragon.EYRIE_SPIRE_PIECE.get(), tag);
        this.halves = tag.getIntArray("halves");
        this.landDy = tag.contains("landDy") ? tag.getInt("landDy") : ANY_HEIGHT;
        this.yardDy = tag.getInt("yardDy");
        this.grand = new boolean[halves.length / 2];
        this.out = new net.minecraft.core.Direction[halves.length / 2];
        forms();
    }

    /** The shrines' forms and facings, worked out from the halves as the landing does (from the Eyrie centre). */
    private void forms() {
        int off = EndOverhaulConfig.spireOffset();
        int[] rel = new int[halves.length];
        for (int i = 0; i + 1 < halves.length; i += 2) {
            rel[i] = halves[i];
            rel[i + 1] = halves[i + 1] + off;
            out[i / 2] = EyrieLanding.outward(rel[i], rel[i + 1]);
        }
        boolean[] g = EyrieLanding.grand(rel);
        System.arraycopy(g, 0, grand, 0, grand.length);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super.addAdditionalSaveData(ctx, tag);
        tag.putIntArray("halves", halves);
        tag.putInt("yardDy", yardDy);
        if (landDy != ANY_HEIGHT) tag.putInt("landDy", landDy);
    }

    private static BoundingBox box(BlockPos o) {
        return new BoundingBox(o.getX() - 17, o.getY() - 32, o.getZ() - 22, o.getX() + 17, o.getY() + 46, o.getZ() + 20);
    }

    /**
     * Whether column (x, z) is part of a half's shrine, which the Spire leaves to the landing: its form's footprint, or
     * in a Spire saved before the forms (whose landing may already hold old arches) the whole 5x5.
     */
    private boolean nearHalf(int x, int z) {
        for (int i = 0; i + 1 < halves.length; i += 2) {
            int dx = x - halves[i], dz = z - halves[i + 1];
            if (landDy == ANY_HEIGHT ? Math.abs(dx) <= EyrieShrine.R && Math.abs(dz) <= EyrieShrine.R
                    : EyrieShrine.footprint(dx, dz, out[i / 2], grand[i / 2])) return true;
        }
        return false;
    }

    /**
     * Whether (x, y, z) is in a shrine's room: its footprint from its floor up to its cleared height over the higher of
     * its floor and the Spire's ground (a shrine lower than the forecourt is never roofed by it). A Spire saved before
     * the landing's height was kept leaves the whole column, as it always did.
     */
    private boolean inShrine(int x, int y, int z) {
        if (!nearHalf(x, z)) return false;
        return landDy == ANY_HEIGHT || y >= landDy && y <= Math.max(landDy, 0) + EyrieShrine.CLEAR;
    }

    public int yardDy() {
        return yardDy;
    }

    /** Where this Spire's yard lies ({@link SpireStory}), or null: it has none. */
    @javax.annotation.Nullable
    public SpireStory.Spot yard() {
        return EndOverhaulConfig.spireYard() ? SpireStory.spot(halves) : null;
    }

    private static boolean court(int x, int z) {
        return Math.abs(x) <= SpireBlueprint.COURT_HALF && z >= SpireBlueprint.COURT_Z0 && z <= SpireBlueprint.COURT_Z1;
    }

    @Override
    protected void build(WorldGenLevel level, StructureManager structures, ChunkGenerator gen, RandomSource random,
            BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        BlockState air = Blocks.AIR.defaultBlockState();
        int variant = SpireBlueprint.variant(seed, origin.getX(), origin.getZ());
        SpireStory.Spot yard = yard();
        // Clear the ground the court and the tower stand in (a slope or chorus would cut into them).
        for (int x = -9; x <= 9; x++)
            for (int z = SpireBlueprint.COURT_Z0; z <= 9; z++) {
                if (nearHalf(x, z) || !inClip(x, 0, z)) continue;
                boolean tower = SpireBlueprint.oct(x, z, SpireBlueprint.ROCK);
                if (!tower && !court(x, z) && !(Math.abs(x) <= 1 && z < -4)) continue;
                fill(x, 0, z, x, tower ? 16 : 9, z, air);
            }
        lay(level, SpireBlueprint.get(EndOverhaulConfig.spireDebris(), variant), 0);
        if (yard != null) for (int u = 0; u < SpireStory.DEEP; u++) fill((yard.near() + u) * yard.side(), yardDy, yard.north(), (yard.near() + u) * yard.side(), yardDy + 9, yard.north() + SpireStory.LONG - 1, air);
        if (yard != null) lay(level, SpireStory.yard(variant, yard), yardDy); // what the First did there, for the dragon
        EyriePortal.build(this::set, SpireBlueprint.PORTAL_DX, 0, SpireBlueprint.PORTAL_DZ); // set clips to this chunk
        EyriePortal.surround(this::set, SpireBlueprint.PORTAL_DX, 0, SpireBlueprint.PORTAL_DZ);
        // Overcharge's point of interest: a spent Void Altar on the forecourt, by the east pylon, clear of the portal's
        // lane to the steps. Full strength.
        if (EndOverhaulConfig.spireOverchargeAltar() && inClip(ALTAR.getX(), ALTAR.getY(), ALTAR.getZ()))
            io.github.rowena151.endoverhaul.block.VoidAltarBlockEntity.placeSpent(level, at(ALTAR.getX(), ALTAR.getY(), ALTAR.getZ()), true);
    }

    /** Sets a drawing's blocks that lie in this chunk, but for the shrines' rooms, on foundations down to the island. */
    private void lay(WorldGenLevel level, Map<Long, BlockState> print, int dy) {
        BlockPos.MutableBlockPos rel = new BlockPos.MutableBlockPos();
        for (Map.Entry<Long, BlockState> e : print.entrySet()) {
            rel.set(BlockPos.getX(e.getKey()), BlockPos.getY(e.getKey()), BlockPos.getZ(e.getKey()));
            int x = rel.getX(), y = rel.getY() + dy, z = rel.getZ();
            if (!inClip(x, y, z) || inShrine(x, y, z)) continue; // the shrines' rooms: the Spire builds round them, not through
            BlockState s = e.getValue();
            BlockPos at = at(x, y, z);
            if (s.hasBlockEntity()) level.getChunk(at).removeBlockEntity(at);
            level.setBlock(at, s, 2);
            if (s.is(io.github.rowena151.endoverhaul.registry.ModEnchanting.EYRIE_VAULT.get())
                    && level.getBlockEntity(at) instanceof net.minecraft.world.level.block.entity.vault.VaultBlockEntity vault)
                vault.setConfig(new net.minecraft.world.level.block.entity.vault.VaultConfig(io.github.rowena151.endoverhaul.dragon.EyrieRewards.VAULT_LOOT,
                        4.0, 4.5, new net.minecraft.world.item.ItemStack(io.github.rowena151.endoverhaul.registry.ModItems.DRAGON_SCALE.get()),
                        java.util.Optional.empty()));
            if (s.is(io.github.rowena151.endoverhaul.registry.ModEndStone.FIRST_URN.get()))
                net.minecraft.world.RandomizableContainer.setBlockEntityLootTable(level, RandomSource.create(seed ^ at.asLong()), at, EyrieArenaPiece.URN_LOOT);
            // The cache: a Cracked Vault with the loot the Spire's chest held before Round 3.
            if (s.is(io.github.rowena151.endoverhaul.registry.ModEnchanting.CRACKED_VAULT.get())
                    && level.getBlockEntity(at) instanceof io.github.rowena151.endoverhaul.block.CrackedVaultBlockEntity cache) cache.setLoot(CHEST_LOOT);
            // Ground pieces stand on foundations down to the island.
            if (dy == 0 && y == 0 && SpireBlueprint.oct(x, z, SpireBlueprint.ROCK + 1)) foundation(x, -1, z, ModGround.VOID_SLATE.get().defaultBlockState(), 24);
            if (rel.getY() == -1) foundation(x, y - 1, z, Blocks.END_STONE.defaultBlockState(), 24);
        }
    }

    /** The forecourt's spent Void Altar (piece-local). */
    public static final BlockPos ALTAR = new BlockPos(3, 0, -10);
}
