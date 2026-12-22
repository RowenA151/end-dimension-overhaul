package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.registry.ModCityFolk;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** A tall walker in deep water swims chest deep with its head out; it neither stands on the water nor drowns. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class SwimGameTests {
    @GameTest(template = "empty5", timeoutTicks = 200)
    public static void aTallOneSwimsChestDeep(GameTestHelper h) {
        for (BlockPos p : BlockPos.betweenClosed(0, 1, 0, 4, 4, 4)) {
            boolean wall = p.getX() == 0 || p.getX() == 4 || p.getZ() == 0 || p.getZ() == 4;
            h.setBlock(p, wall ? Blocks.GLASS : Blocks.WATER);
        }
        var m = h.spawn(ModCityFolk.STILLED.get(), new BlockPos(2, 1, 2));
        m.goalSelector.removeAllGoals(g -> !(g instanceof FloatGoal));
        h.runAfterDelay(120, () -> {
            double deep = m.getFluidHeight(FluidTags.WATER);
            h.assertTrue(deep > 0.4 * m.getBbHeight(), "it stands on the water, " + deep + " deep");
            h.assertTrue(!m.isEyeInFluid(FluidTags.WATER), "its head is under");
            h.succeed();
        });
    }

    @GameTest(template = "empty5", timeoutTicks = 260)
    public static void aStilledClimbsOutOfDeepWater(GameTestHelper h) {
        climbsOut(h, ModCityFolk.STILLED.get());
    }

    @GameTest(template = "empty5", timeoutTicks = 260)
    public static void aWickClimbsOutOfDeepWater(GameTestHelper h) {
        climbsOut(h, ModCityFolk.WICK.get());
    }

    /** Two deep (the pen has a ceiling), with a bank level with the water: it pushes against the bank and gets out. */
    private static void climbsOut(GameTestHelper h, EntityType<? extends PathfinderMob> type) {
        for (BlockPos p : BlockPos.betweenClosed(0, 1, 0, 4, 2, 4)) {
            boolean wall = p.getX() == 0 || p.getX() >= 3 || p.getZ() == 0 || p.getZ() == 4;
            h.setBlock(p, wall ? Blocks.STONE : Blocks.WATER);
        }
        var m = h.spawn(type, new BlockPos(1, 1, 2));
        m.goalSelector.removeAllGoals(g -> !(g instanceof FloatGoal));
        var bank = h.absoluteVec(new net.minecraft.world.phys.Vec3(4.0, 3, 2.5));
        h.onEachTick(() -> m.getMoveControl().setWantedPosition(bank.x, m.getY(), bank.z, 1)); // level with itself: the bank stops it, no jump from the control
        h.succeedWhen(() -> h.assertTrue(m.onGround() && m.getY() > bank.y - 0.1, "still in the water at " + (m.getY() - bank.y)));
    }
}
