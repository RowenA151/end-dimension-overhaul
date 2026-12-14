package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.deadlattice.DeadLattice;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class DeadLatticeGameTests {
    /** Whatever a player left in a pocket's arrival cells is cleared for the next traveller: lava goes, a chest drops. */
    @GameTest(template = "empty5")
    public static void aPocketArrivalIsClearedOnEntry(GameTestHelper h) {
        h.setBlock(new BlockPos(2, 1, 2), Blocks.LAVA);
        h.setBlock(new BlockPos(2, 2, 2), Blocks.COBBLESTONE);
        BlockPos feet = h.absolutePos(new BlockPos(2, 1, 2));
        DeadLattice.clearArrival(h.getLevel(), Vec3.atBottomCenterOf(feet));
        h.assertTrue(h.getBlockState(new BlockPos(2, 1, 2)).isAir(), "lava is still in the arrival cell");
        h.assertTrue(h.getBlockState(new BlockPos(2, 2, 2)).isAir(), "a block is still over the arrival cell");
        h.assertEntityPresent(EntityType.ITEM); // the cobblestone dropped
        h.killAllEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class);
        h.succeed();
    }
}
