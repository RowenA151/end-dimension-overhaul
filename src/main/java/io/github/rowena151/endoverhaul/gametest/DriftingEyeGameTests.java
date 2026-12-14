package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.registry.ModItems;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.projectile.EyeOfEnder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class DriftingEyeGameTests {
    /** Outside the End there is no gate to drift to: the eye hangs still and is kept. (End behaviour: SmokeTest.) */
    @GameTest(template = "empty5")
    @SuppressWarnings("removal")
    public static void outsideTheEndTheEyeHangsStillAndIsKept(GameTestHelper h) {
        var p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.DRIFTING_ENDER_EYE.get(), 2));
        var r = p.getMainHandItem().use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        h.assertFalse(r.getResult().consumesAction(), "the eye was used outside the End");
        h.assertTrue(p.getMainHandItem().getCount() == 2, "an eye was spent outside the End");
        h.assertTrue(h.getLevel().getEntitiesOfClass(EyeOfEnder.class, p.getBoundingBox().inflate(8)).isEmpty(), "an eye flew outside the End");
        h.succeed();
    }

    /** When its flight ends near the thrower, the eye comes back into their inventory. */
    @GameTest(template = "empty5")
    @SuppressWarnings("removal")
    public static void theEyeComesBackToItsThrower(GameTestHelper h) {
        var p = h.makeMockServerPlayerInLevel();
        p.getInventory().clearContent();
        var at = h.absoluteVec(new net.minecraft.world.phys.Vec3(2, 3, 2));
        p.moveTo(at.x, at.y - 1, at.z);
        var eye = io.github.rowena151.endoverhaul.item.DriftingEyeItem.launch(h.getLevel(), at.x, at.y, at.z, new ItemStack(ModItems.DRIFTING_ENDER_EYE.get()),
                new io.github.rowena151.endoverhaul.lattice.LatticeGates.Gate(0, 0, (int) at.x + 5000, (int) at.z), p.getUUID());
        io.github.rowena151.endoverhaul.item.DriftingEyeItem.land(eye);
        h.assertTrue(eye.isRemoved(), "the eye's flight did not end");
        h.assertTrue(p.getInventory().countItem(ModItems.DRIFTING_ENDER_EYE.get()) == 1, "the eye did not come back to its thrower");
        h.succeed();
    }
}
