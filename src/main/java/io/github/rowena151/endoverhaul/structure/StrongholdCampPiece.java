package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Pillager;
import net.minecraft.world.entity.raid.Raid;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.BannerBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.entity.BannerBlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * The pillagers' survey camp over a Threshold Stronghold's stair: two tents, a campfire with log benches, crates and a
 * cartography table, scaffolding at the dug-out mouth, Illager banners on poles, and a few pillagers who stay
 * (persistent, kept near the camp), a captain among them. Everything stands on the ground where it is, in the main
 * piece's coordinates (same origin; the stair's mouth is at x 11, z 0). No terrain adaptation: the camp sits on the
 * grass, it isn't buried with the stronghold.
 */
public class StrongholdCampPiece extends RuinBuild implements net.neoforged.neoforge.common.world.PieceBeardifierModifier {
    /**
     * How far from the stair's planned ground level camp ground may lie before that part of the camp is left out (the
     * stronghold's earth mound and the hills round it can lift the ground well above the plan).
     */
    private static final int STEP = 24;
    public static final ResourceKey<LootTable> CRATE_LOOT = ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.withDefaultNamespace("chests/pillager_outpost"));
    /** Where pillagers are spawned (x, z), the first one the captain. */
    static final int[][] POSTS = {{11, -12}, {4, -7}, {18, -6}, {8, -2}, {15, -14}, {2, -14}, {20, -12}, {13, -4}};

    private final int ground;

    public StrongholdCampPiece(BlockPos origin, long seed, int ground) {
        super(ModStructures.STRONGHOLD_CAMP_PIECE.get(), origin, seed,
                new BoundingBox(origin.getX() - 4, ground - 24, origin.getZ() - 20, origin.getX() + 26, ground + 32, origin.getZ() - 1));
        this.ground = ground;
    }

    public StrongholdCampPiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModStructures.STRONGHOLD_CAMP_PIECE.get(), tag);
        this.ground = tag.getInt("ground");
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super.addAdditionalSaveData(ctx, tag);
        tag.putInt("ground", ground);
    }

    @Override
    protected java.util.List<BoundingBox> interiors() {
        return java.util.List.of();
    }

    // ---- no beard: the camp stands on the ground as it is ----

    @Override
    public BoundingBox getBeardifierBox() {
        return getBoundingBox();
    }

    @Override
    public TerrainAdjustment getTerrainAdjustment() {
        return TerrainAdjustment.NONE;
    }

    @Override
    public int getGroundLevelDelta() {
        return 0;
    }

    /** The first open block over dry ground at (x, z), relative to the origin, or MIN_VALUE in water or off the camp's level. */
    private int groundAt(int x, int z) {
        if (!nearClip(x, z, 15)) return Integer.MIN_VALUE; // past the chunks this one may read; built from nearer ones
        BlockPos p = at(x, 0, z);
        int g = level().getHeight(Heightmap.Types.OCEAN_FLOOR_WG, p.getX(), p.getZ());
        // Water over it, or a cliff away from the stair (grass, snow and flowers on top are fine: put() replaces them).
        if (!level().getFluidState(new BlockPos(p.getX(), g, p.getZ())).isEmpty() || Math.abs(g - ground) > STEP) return Integer.MIN_VALUE;
        if (g >= getBoundingBox().maxY() - 4) return Integer.MIN_VALUE;
        return g - origin.getY();
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator gen, RandomSource random,
            BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        begin(level, box);
        boolean mirror = rand(500) < 0.5; // which side the big tent is on
        tent(mirror ? 17 : 0, -12, 5, 5, DyeColor.WHITE);
        tent(mirror ? 1 : 17, -10, 5, 4, DyeColor.LIGHT_GRAY);
        campfire(11, -9);
        crates(mirror ? 5 : 16, -3);
        crates(mirror ? 18 : 3, -16);
        put(8, -5, Blocks.CARTOGRAPHY_TABLE.defaultBlockState());
        put(14, -16, Blocks.FLETCHING_TABLE.defaultBlockState());
        put(mirror ? 15 : 7, -7, Blocks.HAY_BLOCK.defaultBlockState());
        // Scaffolding where they dug the mouth out.
        for (int x : new int[] {7, 15}) {
            int g = groundAt(x, -1);
            if (g == Integer.MIN_VALUE) continue;
            for (int y = 0; y < 3; y++) set(x, g + y, -1, Blocks.SCAFFOLDING.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.ScaffoldingBlock.DISTANCE, 0).setValue(net.minecraft.world.level.block.ScaffoldingBlock.BOTTOM, false));
        }
        banner(4, -4, 6);
        banner(18, -4, 10);
        banner(11, -19, 0);
        pillagers();
    }

    /** One block on the ground at (x, z), clearing grass or flowers there. */
    private void put(int x, int z, BlockState s) {
        int g = groundAt(x, z);
        if (g != Integer.MIN_VALUE) set(x, g, z, s);
    }

    /**
     * An A-frame tent of wool over a dark oak ridge, {@code w} wide (odd) along x from {@code x0}, {@code len} long from
     * {@code z0} toward the stair, open at both ends; its floor is the ground at its middle.
     */
    private void tent(int x0, int z0, int w, int len, DyeColor color) {
        int g = groundAt(x0 + w / 2, z0 + len / 2);
        if (g == Integer.MIN_VALUE) return;
        BlockState wool = (color == DyeColor.LIGHT_GRAY ? Blocks.LIGHT_GRAY_WOOL : Blocks.WHITE_WOOL).defaultBlockState();
        BlockState stripe = Blocks.GRAY_WOOL.defaultBlockState();
        int half = w / 2;
        for (int z = z0; z < z0 + len; z++) {
            for (int dx = 0; dx < w; dx++) {
                int x = x0 + dx, h = half - Math.abs(dx - half); // 0 at the eaves, half at the ridge
                foundation(x, g - 1, z, Blocks.DIRT.defaultBlockState(), 4);
                // Low wool walls at the eaves, then the slopes up to the ridge pole.
                if (h == 0) set(x, g, z, wool);
                for (int y = g + (h == 0 ? 1 : 0); y <= g + h; y++) set(x, y, z, AIR_OPEN);
                set(x, g + h + 1, z, dx == half ? Blocks.DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z)
                        : (z - z0) % 2 == 0 && h == 1 ? stripe : wool);
            }
        }
        // The poles at each end of the ridge, a bedroll inside.
        for (int z : new int[] {z0 - 1, z0 + len}) {
            for (int y = g; y <= g + half; y++) set(x0 + half, y, z, Blocks.DARK_OAK_FENCE.defaultBlockState());
            set(x0 + half, g + half + 1, z, Blocks.DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
        }
        set(x0 + half, g, z0 + 1, Blocks.BROWN_CARPET.defaultBlockState());
        set(x0 + half, g, z0 + 2, Blocks.BROWN_CARPET.defaultBlockState());
    }

    private static final BlockState AIR_OPEN = Blocks.AIR.defaultBlockState();

    /** A campfire with stripped-log benches round it. */
    private void campfire(int x, int z) {
        put(x, z, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
        BlockState alongX = Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        BlockState alongZ = Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z);
        put(x - 1, z - 2, alongX);
        put(x, z - 2, alongX);
        put(x + 2, z, alongZ);
        put(x + 2, z + 1, alongZ);
        put(x - 2, z - 1, alongZ);
    }

    /** A stack of crates: barrels, one with the outpost's loot, and a chest. */
    private void crates(int x, int z) {
        int g = groundAt(x, z);
        if (g == Integer.MIN_VALUE) return;
        set(x, g, z, Blocks.BARREL.defaultBlockState());
        set(x + 1, g, z, Blocks.BARREL.defaultBlockState());
        set(x, g + 1, z, Blocks.BARREL.defaultBlockState().setValue(net.minecraft.world.level.block.BarrelBlock.FACING, Direction.NORTH));
        put(x, z - 1, Blocks.DARK_OAK_PLANKS.defaultBlockState());
        if (inClip(x + 1, g, z)) net.minecraft.world.RandomizableContainer.setBlockEntityLootTable(level(), RandomSource.create(seed ^ at(x, g, z).asLong()), at(x + 1, g, z), CRATE_LOOT);
    }

    /** An Illager banner on a pole of fence, {@code rotation} 0–15 as a standing banner's. */
    private void banner(int x, int z, int rotation) {
        int g = groundAt(x, z);
        if (g == Integer.MIN_VALUE) return;
        set(x, g, z, Blocks.DARK_OAK_FENCE.defaultBlockState());
        set(x, g + 1, z, Blocks.WHITE_BANNER.defaultBlockState().setValue(BannerBlock.ROTATION, rotation));
        if (inClip(x, g + 1, z) && level().getBlockEntity(at(x, g + 1, z)) instanceof BannerBlockEntity be)
            be.fromItem(Raid.getLeaderBannerInstance(level().holderLookup(Registries.BANNER_PATTERN)), DyeColor.WHITE);
    }

    private void pillagers() {
        int n = Math.min(POSTS.length, EndOverhaulConfig.strongholdPillagers());
        for (int i = 0; i < n; i++) {
            int x = POSTS[i][0], z = POSTS[i][1];
            if (!nearClip(x, z, 0)) continue; // spawned from its own chunk only
            int g = groundAt(x, z);
            if (g == Integer.MIN_VALUE || !inClip(x, g, z)) continue;
            Pillager p = EntityType.PILLAGER.create(level().getLevel());
            if (p == null) continue;
            BlockPos at = at(x, g, z);
            p.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, (float) (rand(600 + i) * 360), 0);
            p.finalizeSpawn(level(), level().getCurrentDifficultyAt(at), MobSpawnType.STRUCTURE, null);
            p.setPersistenceRequired();
            p.restrictTo(at(11, g, -8), EndOverhaulConfig.strongholdCampRadius());
            if (i == 0 && EndOverhaulConfig.strongholdCaptain()) {
                p.setPatrolLeader(true);
                p.setItemSlot(EquipmentSlot.HEAD, Raid.getLeaderBannerInstance(level().holderLookup(Registries.BANNER_PATTERN)));
                p.setDropChance(EquipmentSlot.HEAD, 2.0F);
            }
            level().addFreshEntityWithPassengers(p);
        }
    }
}
