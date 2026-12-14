package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.ThresholdFrameBlock;
import io.github.rowena151.endoverhaul.registry.ModBlocks;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EndPortalBlock;
import net.minecraft.world.level.portal.DimensionTransition;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** M0 #5: positional, two-way End frames, and the 2×2 Threshold frame. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class FrameGameTests {
    private FrameGameTests() {}

    @GameTest(template = "empty5")
    public static void thresholdFrameLightsWhenSocketsFilled(GameTestHelper h) {
        BlockPos corner = new BlockPos(1, 1, 1);
        List<BlockPos> ring = ThresholdFrameBlock.ring(corner);
        var frame = ModBlocks.THRESHOLD_FRAME.get().defaultBlockState();
        for (int i = 0; i < ring.size(); i++)
            h.setBlock(ring.get(i), frame.setValue(ThresholdFrameBlock.SOCKET, i % 2 == 0).setValue(ThresholdFrameBlock.EYE, i == 0 || i == 2));
        // Two of four sockets filled: not lit.
        h.assertFalse(ThresholdFrameBlock.tryLight(h.getLevel(), h.absolutePos(ring.get(0))), "lit with empty sockets");
        h.setBlock(ring.get(4), frame.setValue(ThresholdFrameBlock.SOCKET, true).setValue(ThresholdFrameBlock.EYE, true));
        h.setBlock(ring.get(6), frame.setValue(ThresholdFrameBlock.SOCKET, true).setValue(ThresholdFrameBlock.EYE, true));
        h.assertTrue(ThresholdFrameBlock.tryLight(h.getLevel(), h.absolutePos(ring.get(6))), "did not light with all sockets filled");
        for (BlockPos o : ThresholdFrameBlock.opening(corner)) h.assertBlockPresent(ModBlocks.THRESHOLD_PORTAL.get(), o);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void vanillaPortalIsPositional(GameTestHelper h) {
        ServerLevel ow = h.getLevel();
        ArmorStand stand = h.spawn(EntityType.ARMOR_STAND, new BlockPos(1, 1, 1));
        BlockPos at = stand.blockPosition();
        DimensionTransition t = ((EndPortalBlock) Blocks.END_PORTAL).getPortalDestination(ow, stand, at);
        h.assertTrue(t != null && t.newLevel().dimension() == Level.END, "not sent to the End");
        // Game tests run millions of blocks out, so the vanilla portal path lands clamped to the border; check the
        // scaling itself at a normal position.
        ServerLevel end = t.newLevel();
        var in = io.github.rowena151.endoverhaul.travel.PositionalTravel.to(ow, end, stand, new net.minecraft.world.phys.Vec3(1000.5, 70, -1000.5), 1.0).orElseThrow();
        h.assertTrue(Math.abs(in.pos().x - 8004) <= 66 && Math.abs(in.pos().z + 8004) <= 66, "landed at " + in.pos() + ", expected near 8004,-8004");
        var out = io.github.rowena151.endoverhaul.travel.PositionalTravel.to(end, ow, stand, new net.minecraft.world.phys.Vec3(8000.5, 60, 8000.5), 1.0).orElseThrow();
        h.assertTrue(Math.abs(out.pos().x - 1000.5) < 1 && Math.abs(out.pos().z - 1000.5) < 1, "returned to " + out.pos());
        DimensionTransition back = ((EndPortalBlock) Blocks.END_PORTAL).getPortalDestination(end, stand, new BlockPos(8000, 60, 8000));
        h.assertTrue(back != null && back.newLevel().dimension() == Level.OVERWORLD, "return not to the Overworld");
        h.succeed();
    }
}
