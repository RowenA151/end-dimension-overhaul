package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.ThresholdFrameBlock;
import io.github.rowena151.endoverhaul.block.ThresholdFrameBlockEntity;
import io.github.rowena151.endoverhaul.compat.EndRemastered;
import io.github.rowena151.endoverhaul.registry.ModBlocks;
import io.github.rowena151.endoverhaul.travel.PortalFrame;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EndPortalFrameBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Which eyes a 2×2 frame takes, without End Remastered and with it ({@code -PwithEndRemastered[=pack]}). */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class EndRemasteredGameTests {
    private EndRemasteredGameTests() {}

    private static final BlockPos CORNER = new BlockPos(1, 1, 1);

    /** Uses one {@code item} on the frame block at {@code rel}; whether it went in. */
    private static boolean use(GameTestHelper h, Player p, Item item, BlockPos rel) {
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
        BlockPos at = h.absolutePos(rel);
        var result = h.getBlockState(rel).useItemOn(p.getMainHandItem(), h.getLevel(), p, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
        boolean in = p.getMainHandItem().isEmpty();
        // Turned away, it must stop there: passed on, the eye would be thrown.
        if (EndRemastered.active()) h.assertTrue(result.consumesAction(), item + " was passed on by the frame");
        return in;
    }

    private static boolean lit(GameTestHelper h) {
        return ThresholdFrameBlock.opening(CORNER).stream().allMatch(o -> h.getBlockState(o).is(ModBlocks.THRESHOLD_PORTAL.get()));
    }

    /** Without the mod an Eye of Ender lights the frame. With it one is refused, and so is an eye the frame already holds; any other eye of its lights it. */
    @GameTest(template = "empty5")
    public static void endRemasteredFrameTakesTheRightEyes(GameTestHelper h) {
        List<BlockPos> ring = ThresholdFrameBlock.ring(CORNER);
        BlockState frame = ModBlocks.THRESHOLD_FRAME.get().defaultBlockState();
        for (BlockPos r : ring) h.setBlock(r, frame);
        BlockState socket = frame.setValue(ThresholdFrameBlock.SOCKET, true);
        h.setBlock(ring.get(0), socket);
        h.setBlock(ring.get(5), socket);
        Player p = h.makeMockPlayer(GameType.SURVIVAL);
        h.assertTrue(EndRemastered.active() == ModList.get().isLoaded(EndRemastered.MODID), "End Remastered's eyes were not found");
        if (!EndRemastered.active()) {
            h.assertTrue(use(h, p, Items.ENDER_EYE, ring.get(0)) && use(h, p, Items.ENDER_EYE, ring.get(5)) && lit(h), "two Eyes of Ender did not light the frame");
            h.assertFalse(h.getBlockState(ring.get(0)).getValue(ThresholdFrameBlock.OTHER_EYE), "an Eye of Ender counts as another mod's");
            h.succeed();
            return;
        }
        List<Item> eyes = EndRemastered.pick(2, 7);
        ThresholdFrameBlock.putEye(h.getLevel(), h.absolutePos(ring.get(0)), socket, eyes.get(0), 3);
        h.assertFalse(use(h, p, Items.ENDER_EYE, ring.get(5)), "the frame took an Eye of Ender");
        h.assertFalse(use(h, p, eyes.get(0), ring.get(5)), "the frame took a second eye of one kind");
        h.assertFalse(use(h, p, eyes.get(1), ring.get(0)), "a full socket took an eye");
        h.assertFalse(use(h, p, eyes.get(1), ring.get(1)), "a block without a socket took an eye");
        h.assertFalse(lit(h), "lit with an empty socket");
        h.assertTrue(use(h, p, eyes.get(1), ring.get(5)) && lit(h), "a new eye did not light the frame");
        h.assertTrue(h.getBlockEntity(ring.get(5)) instanceof ThresholdFrameBlockEntity be && BuiltInRegistries.ITEM.getKey(eyes.get(1)).equals(be.eye()), "the frame forgot which eye it holds");
        h.succeed();
    }

    /** A frame lit by a trip back holds that mod's eyes too, each a different one. */
    @GameTest(template = "empty5")
    public static void endRemasteredFrameLitFromTheEndHoldsItsEyes(GameTestHelper h) {
        for (BlockPos r : ThresholdFrameBlock.ring(CORNER)) h.setBlock(r, ModBlocks.THRESHOLD_FRAME.get().defaultBlockState().setValue(ThresholdFrameBlock.SOCKET, true));
        ThresholdFrameBlock.putEye(h.getLevel(), h.absolutePos(ThresholdFrameBlock.ring(CORNER).get(3)), h.getBlockState(ThresholdFrameBlock.ring(CORNER).get(3)),
                EndRemastered.active() ? EndRemastered.pick(1, 3).getFirst() : null, 3);
        h.assertTrue(new PortalFrame(h.absolutePos(CORNER), 2).light(h.getLevel()) && lit(h), "not lit");
        Set<ResourceLocation> kinds = new HashSet<>();
        for (BlockPos r : ThresholdFrameBlock.ring(CORNER)) {
            h.assertTrue(h.getBlockState(r).getValue(ThresholdFrameBlock.OTHER_EYE) == EndRemastered.active(), "wrong kind of eye at " + r);
            if (h.getBlockEntity(r) instanceof ThresholdFrameBlockEntity be && be.eye() != null) kinds.add(be.eye());
        }
        h.assertTrue(kinds.size() == (EndRemastered.active() ? 8 : 0), "eyes: " + kinds);
        h.succeed();
    }

    /** The main stronghold's portal: End Remastered swaps a frame block for its own as an eye goes in, and it is still the frame a trip back finds. */
    @GameTest(template = "empty5")
    public static void endRemasteredStrongholdPortalIsStillAPair(GameTestHelper h) {
        if (!EndRemastered.active()) {
            h.succeed();
            return;
        }
        PortalFrame rel = new PortalFrame(CORNER, 3), abs = new PortalFrame(h.absolutePos(CORNER), 3);
        for (BlockPos r : rel.ring())
            h.setBlock(r, Blocks.END_PORTAL_FRAME.defaultBlockState().setValue(EndPortalFrameBlock.FACING, rel.side(r).getOpposite()));
        Player p = h.makeMockPlayer(GameType.SURVIVAL);
        List<Item> eyes = EndRemastered.pick(12, 5);
        for (int i = 0; i < 12; i++) {
            BlockPos at = h.absolutePos(rel.ring().get(i));
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(eyes.get(i)));
            p.getMainHandItem().useOn(new UseOnContext(p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false)));
            h.assertTrue(p.getMainHandItem().isEmpty(), eyes.get(i) + " did not go in the stronghold's frame");
            h.assertTrue(abs.equals(PortalFrame.at(h.getLevel(), at)), "with " + (i + 1) + " eyes in, the frame is not found");
        }
        h.assertTrue(abs.lit(h.getLevel()), "twelve different eyes did not light the stronghold's portal");
        h.assertTrue(abs.equals(PortalFrame.find(h.getLevel(), abs.corner().getX(), abs.corner().getZ(), 6, null)), "a trip back does not find the frame");
        h.succeed();
    }
}
