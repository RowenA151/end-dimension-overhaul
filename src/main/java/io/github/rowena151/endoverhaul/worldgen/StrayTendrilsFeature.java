package io.github.rowena151.endoverhaul.worldgen;

import com.mojang.serialization.Codec;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.VoidTendrilBlock;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.KelpBellConfig;
import io.github.rowena151.endoverhaul.registry.ModWorldgen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * A few Void Tendrils here and there under ordinary End islands (Rowen, 2026-12-22: "add a few random spawns to the
 * bottoms of end islands"): some chunks get one small clump of strands on an island's very underside, never a cave's
 * ceiling. The Void Kelp Forest stays the one place they grow thick. Stays within its own chunk and thread safe.
 */
public class StrayTendrilsFeature extends Feature<NoneFeatureConfiguration> {
    /** The biomes whose islands carry them. */
    public static final TagKey<Biome> BIOMES = TagKey.create(Registries.BIOME, EndOverhaul.id("stray_tendrils"));

    public StrayTendrilsFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        RandomSource r = ctx.random();
        if (r.nextDouble() >= KelpBellConfig.strayChance()) return false;
        int x = (ctx.origin().getX() & ~15) + r.nextInt(16), z = (ctx.origin().getZ() & ~15) + r.nextInt(16);
        int top = ctx.level().getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
        return top > 0 && ctx.level().getBiome(new BlockPos(x, top, z)).is(BIOMES) && clump(ctx.level(), x, z, 0, r,
                (sx, sz) -> EyrieGen.clear(ctx.level().getSeed(), sx + 0.5, sz + 0.5)) > 0; // nothing lives in the breath zone (T13)
    }

    /** A column (block x, z) that may carry a strand. */
    @FunctionalInterface
    public interface Column {
        boolean test(int x, int z);
    }

    /** Hangs one clump round (x, z), inside that column's chunk, under rock above y {@code floor}, in the columns {@code clear} allows; returns the blocks placed. */
    public static int clump(WorldGenLevel level, int x, int z, int floor, RandomSource r, Column clear) {
        int strands = 1 + r.nextInt(KelpBellConfig.strayStrands()), placed = 0;
        for (int k = 0; k < strands; k++) {
            int sx = k == 0 ? x : x + r.nextInt(5) - 2, sz = k == 0 ? z : z + r.nextInt(5) - 2;
            int length = KelpBellConfig.strayMin() + r.nextInt(KelpBellConfig.strayMax() - KelpBellConfig.strayMin() + 1);
            if (sx >> 4 == x >> 4 && sz >> 4 == z >> 4 && clear.test(sx, sz)) placed += strand(level, sx, sz, floor, length, r);
        }
        return placed;
    }

    private static int strand(WorldGenLevel level, int x, int z, int floor, int length, RandomSource r) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z), under = floor;
        while (under < top && level.getBlockState(p.set(x, under + 1, z)).isAir()) under++; // the first rock from below is the true underside
        if (under >= top || !level.getBlockState(p.set(x, under + 1, z)).is(Blocks.END_STONE)) return 0;
        // room to hang in: nothing of the deep layer close below
        for (int y = under; y > under - 2 * length; y--) if (!level.isOutsideBuildHeight(y) && !level.getBlockState(p.set(x, y, z)).isAir()) return 0;
        var tendril = ModWorldgen.VOID_TENDRIL.get().defaultBlockState();
        for (int i = 0; i < length; i++)
            level.setBlock(p.set(x, under - i, z), tendril.setValue(VoidTendrilBlock.PODS, r.nextDouble() < EndOverhaulConfig.kelpPodChance()), Block.UPDATE_CLIENTS);
        return length;
    }
}
