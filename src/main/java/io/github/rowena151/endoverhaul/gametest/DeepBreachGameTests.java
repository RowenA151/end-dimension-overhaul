package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import io.github.rowena151.endoverhaul.under.BreathingSlateBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Deep Breach (plan Dec 21): Breathing Slate's drafts. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class DeepBreachGameTests {
    private DeepBreachGameTests() {}

    private static ItemEntity item(GameTestHelper h, double x, double y, double z) {
        Vec3 at = h.absoluteVec(new Vec3(x, y, z));
        ItemEntity e = new ItemEntity(h.getLevel(), at.x, at.y, at.z, new ItemStack(Items.STICK));
        e.setDeltaMovement(Vec3.ZERO);
        h.getLevel().addFreshEntity(e);
        return e;
    }

    @GameTest(template = "empty5")
    public static void aNaturalVentLiftsWhatIsOverIt(GameTestHelper h) {
        h.setBlock(new BlockPos(2, 1, 2), ModUnder.BREATHING_SLATE.get().defaultBlockState().setValue(BreathingSlateBlock.NATURAL, true));
        ItemEntity e = item(h, 2.5, 4.0, 2.5);
        h.assertTrue(BreathingSlateBlock.draftUnder(e) != null, "no draft over a natural vent");
        BreathingSlateBlock.lift(e, false);
        h.assertTrue(e.getDeltaMovement().y > 0, "the draft did not lift: " + e.getDeltaMovement());
        e.setPos(e.getX(), h.absolutePos(new BlockPos(2, 2, 2)).getY() + UnderConfig.ventReach() + 1.5, e.getZ());
        h.assertTrue(BreathingSlateBlock.draftUnder(e) == null, "the draft reaches past ventReach");
        e.discard();
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void aPlacedVentBreathesOnlyInTheBreachOrTheDeepLayer(GameTestHelper h) {
        h.setBlock(new BlockPos(2, 1, 2), ModUnder.BREATHING_SLATE.get().defaultBlockState());
        ItemEntity e = item(h, 2.5, 3.0, 2.5);
        h.assertFalse(h.getLevel().getBiome(h.absolutePos(new BlockPos(2, 1, 2))).is(io.github.rowena151.endoverhaul.under.UnderBiomes.DEEP_SHELF_KEY), "the test floor is deep_shelf");
        h.assertTrue(BreathingSlateBlock.draftUnder(e) == null, "a placed vent breathes outside the Deep Breach");
        e.discard();
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void stackedSlateAddsNothing(GameTestHelper h) {
        var vent = ModUnder.BREATHING_SLATE.get().defaultBlockState().setValue(BreathingSlateBlock.NATURAL, true);
        h.setBlock(new BlockPos(2, 1, 2), vent);
        h.setBlock(new BlockPos(2, 2, 2), vent);
        h.setBlock(new BlockPos(2, 3, 2), vent);
        int foot = h.absolutePos(new BlockPos(2, 1, 2)).getY();
        ItemEntity e = item(h, 2.5, 5.0, 2.5);
        e.setPos(e.getX(), foot + 1 + UnderConfig.ventReach() + 1.0, e.getZ());
        h.assertTrue(BreathingSlateBlock.draftUnder(e) == null, "a stack of slate reached further than one vent");
        e.discard();
        h.succeed();
    }
}
