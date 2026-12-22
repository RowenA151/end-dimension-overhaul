package io.github.rowena151.endoverhaul.biomelife;

import io.github.rowena151.endoverhaul.config.BiomeLifeConfig;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.storage.loot.LootTable;
import org.jetbrains.annotations.Nullable;

/**
 * A wayfarer's urn (docs/11, 2026-12-20): in the thin biomes ({@code biomeLife.urns}) now and then a Decorated Pot
 * stands on the island top beside a small cairn of End Stone Bricks, sometimes topped with an End Rod that shows from
 * afar. Its loot is the biome's own ({@code endoverhaul:pots/wayfarer_<biome>}): something to find out where the land is
 * otherwise plain. Leaves chunks with a structure on or by them alone. World gen only: reads and writes the chunk being
 * decorated, never the server level, so it is safe on any world-gen thread.
 */
public class WayfarerUrnFeature extends Feature<NoneFeatureConfiguration> {
    public WayfarerUrnFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    private static volatile List<String> cachedFrom;
    private static volatile Map<String, Double> cached = Map.of();

    /** {@code biomeLife.urns} parsed, re-read only when the config list changes. */
    static Map<String, Double> chances() {
        List<String> now = BiomeLifeConfig.urns();
        if (!now.equals(cachedFrom)) {
            cached = UrnRules.parse(now);
            cachedFrom = now;
        }
        return cached;
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        var r = ctx.random();
        Map<String, Double> chances = chances();
        if (chances.isEmpty()) return false;
        WorldGenLevel level = ctx.level();
        BlockPos o = ctx.origin();
        int cx = o.getX() >> 4, cz = o.getZ() >> 4;
        // the biome at the chunk's middle decides the roll, so a chunk rolls once whatever its columns are
        int mx = (cx << 4) + 8, mz = (cz << 4) + 8;
        String biome = biomeAt(level, mx, level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, mx, mz), mz);
        Double chance = biome == null ? null : chances.get(biome);
        if (chance == null || r.nextDouble() >= chance) return false;
        if (!free(level, cx, cz)) return false;
        // the pot stays 3 blocks in from the chunk's edges so the cairn and its fallen slabs stay in this chunk
        for (int t = 0; t < BiomeLifeConfig.urnTries(); t++) {
            int x = (cx << 4) + 3 + r.nextInt(10), z = (cz << 4) + 3 + r.nextInt(10);
            if (placeAt(level, x, z, Heightmap.Types.WORLD_SURFACE_WG, r, biome) != null) return true;
        }
        return false;
    }

    @Nullable
    private static String biomeAt(WorldGenLevel level, int x, int y, int z) {
        return level.getBiome(new BlockPos(x, y, z)).unwrapKey().map(k -> k.location().toString()).orElse(null);
    }

    /**
     * An urn and its cairn at column (x, z) on plain ground, its loot table that of {@code biome}; returns the pot's
     * position, or null if the ground there is not level open End Stone (or mycelium). WORLD_SURFACE_WG during
     * generation, WORLD_SURFACE on a finished level (smoke test and tour).
     */
    @Nullable
    public static BlockPos placeAt(WorldGenLevel level, int x, int z, Heightmap.Types surface, RandomSource r, String biome) {
        int top = level.getHeight(surface, x, z);
        // islands only, as the Peeled stand: never the void-tear sea or its floor (all below y 0)
        if (top <= Math.max(level.getMinBuildHeight(), 0) + 1 || top + 6 >= level.getMaxBuildHeight()) return null;
        BlockPos pot = new BlockPos(x, top, z);
        if (!ground(level.getBlockState(pot.below())) || !level.getBlockState(pot).isAir() || !level.getBlockState(pot.above()).isAir()) return null;
        // The cairn on one side, level with the pot or a block off; every neighbour must be ground with air over it.
        Direction side = Direction.Plane.HORIZONTAL.getRandomDirection(r);
        BlockPos cairn = null;
        for (int k = 0; k < 4 && cairn == null; k++) {
            BlockPos c = pot.relative(side);
            int ct = level.getHeight(surface, c.getX(), c.getZ());
            if (Math.abs(ct - top) <= 1 && ground(level.getBlockState(new BlockPos(c.getX(), ct - 1, c.getZ())))) cairn = new BlockPos(c.getX(), ct, c.getZ());
            else side = side.getClockWise();
        }
        if (cairn == null) return null;
        int height = 1 + r.nextInt(Math.max(1, BiomeLifeConfig.urnCairnHeight()));
        for (int i = 0; i < height + 1; i++) if (!level.getBlockState(cairn.above(i)).isAir()) return null;
        for (int i = 0; i < height; i++) {
            BlockState b = i == height - 1 && height > 1 ? Blocks.END_STONE_BRICK_WALL.defaultBlockState()
                    : i == 0 ? io.github.rowena151.endoverhaul.registry.ModEndStone.END_COBBLESTONE.get().defaultBlockState()
                    : r.nextInt(2) == 0 ? io.github.rowena151.endoverhaul.registry.ModEndStone.CRACKED_END_STONE_BRICKS.get().defaultBlockState()
                    : Blocks.END_STONE_BRICKS.defaultBlockState();
            level.setBlock(cairn.above(i), b, Block.UPDATE_CLIENTS);
        }
        if (r.nextDouble() < BiomeLifeConfig.urnMarkerChance())
            level.setBlock(cairn.above(height), Blocks.END_ROD.defaultBlockState().setValue(net.minecraft.world.level.block.EndRodBlock.FACING, Direction.UP), Block.UPDATE_CLIENTS);
        // A fallen brick or two at the cairn's foot.
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (d == side.getOpposite() || r.nextInt(3) != 0) continue;
            BlockPos s = cairn.relative(d);
            if (s.equals(pot) || !level.getBlockState(s).isAir() || !ground(level.getBlockState(s.below()))) continue;
            level.setBlock(s, Blocks.END_STONE_BRICK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM), Block.UPDATE_CLIENTS);
        }
        level.getChunk(pot).removeBlockEntity(pot); // a ProtoChunk keeps stale block entities
        level.setBlock(pot, io.github.rowena151.endoverhaul.registry.ModEndStone.FIRST_URN.get().defaultBlockState()
                .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING, side.getClockWise()), Block.UPDATE_CLIENTS);
        net.minecraft.world.RandomizableContainer.setBlockEntityLootTable(level, r, pot, lootTable(biome));
        return pot;
    }

    /** The urn loot table for {@code biome}: endoverhaul:pots/wayfarer_&lt;path&gt;. */
    public static ResourceKey<LootTable> lootTable(String biome) {
        return ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.fromNamespaceAndPath(UrnRules.lootNamespace(biome), UrnRules.lootPath(biome)));
    }

    private static boolean ground(BlockState s) {
        return s.is(Blocks.END_STONE) || s.is(Blocks.MYCELIUM);
    }

    /** Whether no structure starts or references lie on this chunk or those round it (their ground stays as built). */
    public static boolean free(WorldGenLevel level, int cx, int cz) {
        for (int i = -1; i <= 1; i++)
            for (int j = -1; j <= 1; j++) {
                if (!level.hasChunk(cx + i, cz + j)) continue;
                var c = level.getChunk(cx + i, cz + j);
                if (!c.getAllReferences().isEmpty() || !c.getAllStarts().isEmpty()) return false;
            }
        return true;
    }
}
