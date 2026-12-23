package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.biomelife.WayfarerUrnFeature;
import io.github.rowena151.endoverhaul.registry.ModPatchBiomes;
import io.github.rowena151.endoverhaul.registry.ModWorldgen;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** A wayfarer's urn shows what whoever left it did there, a different thing in each biome. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class WayfarerUrnGameTests {
    @GameTest(template = "empty27", timeoutTicks = 40)
    public static void everyBiomesUrnHasItsOwnHaltBesideIt(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        // the game test world lies below the height an urn is set down at, so the ground is laid high over the plot
        BlockPos c = h.absolutePos(new BlockPos(13, 0, 13)).atY(90);
        Map<String, Block> left = Map.of("ribbons", Blocks.END_STONE_BRICK_STAIRS, "void_kelp_forest", ModWorldgen.TENDRIL_MAT.get(),
                "duskcap_forest", ModPatchBiomes.DUSKCAP_SPROUTS.get(), "first_margin", Blocks.END_STONE_BRICK_SLAB);
        left.forEach((biome, block) -> {
            for (int seed = 0; seed < 20; seed++) {
                clear(level, c);
                for (BlockPos p : BlockPos.betweenClosed(c.offset(-5, -1, -5), c.offset(5, -1, 5))) level.setBlock(p, Blocks.END_STONE.defaultBlockState(), 2 | 16);
                BlockPos pot = WayfarerUrnFeature.placeAt(level, c.getX(), c.getZ(), Heightmap.Types.WORLD_SURFACE, RandomSource.create(seed), "endoverhaul:" + biome);
                h.assertTrue(pot != null, "no urn in " + biome);
                int n = 0;
                for (BlockPos p : BlockPos.betweenClosed(c.offset(-5, 0, -5), c.offset(5, 4, 5))) {
                    if (level.getBlockState(p).isAir()) continue;
                    if (level.getBlockState(p).is(block)) n++;
                    h.assertTrue(Math.max(Math.abs(p.getX() - c.getX()), Math.abs(p.getZ() - c.getZ())) <= 3, biome + ": " + level.getBlockState(p) + " more than 3 blocks from the urn");
                }
                h.assertTrue(n >= 1, "nothing left beside the urn in " + biome + " (seed " + seed + ")");
            }
        });
        clear(level, c);
        h.succeed();
    }

    private static void clear(ServerLevel level, BlockPos c) {
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-5, -1, -5), c.offset(5, 6, 5))) if (!level.getBlockState(p).isAir()) level.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16);
    }
}
