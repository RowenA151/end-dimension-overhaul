package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.domain.Grounding;
import io.github.rowena151.endoverhaul.registry.ModDomain;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** M3 #18: Chain Posts reach fliers horizontally at any height, and a drag folds the elytra and pulls down safely. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class DomainGameTests {
    private DomainGameTests() {}

    @GameTest(template = "empty5")
    public static void aPostReachesFliersHorizontallyUntilBroken(GameTestHelper h) {
        BlockPos rel = new BlockPos(2, 1, 2);
        h.setBlock(rel, ModDomain.CHAIN_POST.get());
        BlockPos abs = h.absolutePos(rel);
        int range = EndOverhaulConfig.postRange();
        Vec3 high = new Vec3(abs.getX() + range - 4, abs.getY() + 100, abs.getZ() + 0.5);
        Vec3 far = new Vec3(abs.getX() + range + 4, abs.getY() + 5, abs.getZ() + 0.5);
        var level = h.getLevel();
        h.assertTrue(Grounding.nearestPost(level, high, range).map(abs::equals).orElse(false), "post does not reach a flier 100 blocks up");
        h.assertTrue(Grounding.nearestPost(level, far, range).filter(abs::equals).isEmpty(), "post reaches past its range");
        h.setBlock(rel, Blocks.AIR);
        h.assertTrue(Grounding.nearestPost(level, high, range).filter(abs::equals).isEmpty(), "a broken post still reaches");
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void aDragFoldsTheElytraAndPullsDownWithoutFallDamage(GameTestHelper h) {
        var p = FakePlayerFactory.getMinecraft(h.getLevel());
        p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.ELYTRA));
        BlockPos at = h.absolutePos(new BlockPos(2, 30, 2));
        p.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        p.fallDistance = 25;
        p.startFallFlying();
        h.assertTrue(p.isFallFlying(), "fake player did not take off");
        Grounding.startDrag(p, h.absolutePos(new BlockPos(2, 1, 2)));
        h.assertFalse(p.isFallFlying(), "elytra still open");
        h.assertTrue(p.getDeltaMovement().y <= -EndOverhaulConfig.dragSpeed() + 1e-6, "not pulled down: " + p.getDeltaMovement());
        h.assertTrue(p.fallDistance == 0, "fall distance kept: " + p.fallDistance);
        p.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void aBottleFillsFromABreathCloudButNotFromAPlainOne(GameTestHelper h) {
        var level = h.getLevel();
        var p = FakePlayerFactory.getMinecraft(level);
        BlockPos at = h.absolutePos(new BlockPos(2, 1, 2));
        p.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        var plain = new net.minecraft.world.entity.AreaEffectCloud(level, at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        plain.setRadius(2.5F);
        level.addFreshEntity(plain);
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE, 2));
        h.assertFalse(io.github.rowena151.endoverhaul.domain.Breath.tryBottle(p, net.minecraft.world.InteractionHand.MAIN_HAND), "filled from a plain cloud");
        plain.discard();
        var breath = new net.minecraft.world.entity.AreaEffectCloud(level, at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        breath.setRadius(2.5F);
        breath.addTag(io.github.rowena151.endoverhaul.domain.Breath.TAG);
        level.addFreshEntity(breath);
        h.assertTrue(io.github.rowena151.endoverhaul.domain.Breath.tryBottle(p, net.minecraft.world.InteractionHand.MAIN_HAND), "did not fill from breath");
        h.assertTrue(p.getMainHandItem().is(Items.GLASS_BOTTLE) && p.getMainHandItem().getCount() == 1, "bottle not used: " + p.getMainHandItem());
        h.assertTrue(p.getInventory().countItem(Items.DRAGON_BREATH) == 1, "no dragon's breath given");
        h.assertTrue(breath.getRadius() == 2.0F, "cloud did not thin: " + breath.getRadius());
        p.getInventory().clearContent();
        breath.discard();
        h.succeed();
    }
}
