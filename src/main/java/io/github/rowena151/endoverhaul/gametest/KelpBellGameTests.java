package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.registry.ModWorldgen;
import io.github.rowena151.endoverhaul.worldgen.KelpBellFeature;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Void Kelp Forest's Bell (Dec 21): a Bell tendril hangs its full length from an island's underside, a ladder to the top. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class KelpBellGameTests {
    @GameTest(template = "empty27", timeoutTicks = 20)
    public static void aBellTendrilHangsItsFullLengthFromTheUnderside(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos under = h.absolutePos(new BlockPos(13, 12, 13));
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++)
                for (int y = 0; y <= 1; y++) level.setBlock(under.offset(dx, y, dz), Blocks.END_STONE.defaultBlockState(), 2);
        int placed = KelpBellFeature.hang(level, 7L, under.getX(), under.getY() + 2, under.getZ(), 8, 0.1);
        h.assertTrue(placed == 8, placed + " tendril blocks hung, want 8");
        for (int i = 1; i <= 8; i++)
            h.assertTrue(level.getBlockState(under.below(i)).is(ModWorldgen.VOID_TENDRIL.get()), "no tendril " + i + " below the underside");
        h.assertTrue(level.getBlockState(under.below(9)).isAir(), "the tendril ran past its length");
        h.succeed();
    }
}
