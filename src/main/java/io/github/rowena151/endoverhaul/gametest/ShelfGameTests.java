package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModShelf;
import io.github.rowena151.endoverhaul.shelf.DriftFields;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class ShelfGameTests {
    @GameTest(template = "empty5", timeoutTicks = 120)
    public static void aDriftCrystalLightensWhatIsNearAndLetsGoWhenItIsBroken(GameTestHelper h) {
        h.setBlock(new BlockPos(2, 1, 2), ModShelf.DRIFT_CRYSTAL.get().defaultBlockState().setValue(io.github.rowena151.endoverhaul.shelf.DriftCrystalBlock.NATURAL, true));
        var z = h.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        z.setPersistenceRequired();
        z.setNoAi(true);
        double normal = Attributes.GRAVITY.value().getDefaultValue();
        h.runAfterDelay(25, () -> {
            double g = z.getAttributeValue(Attributes.GRAVITY);
            h.assertTrue(Math.abs(g - normal * EndOverhaulConfig.shelfGravity()) < 1e-6, "gravity in the field is " + g);
            z.fallDistance = 30;
        });
        h.runAfterDelay(27, () -> {
            h.assertTrue(z.fallDistance == 0, "a drifting zombie kept its fall distance");
            h.destroyBlock(new BlockPos(2, 1, 2)); // the field goes with its crystal (an entity far off stops ticking in tests)
        });
        h.runAfterDelay(50, () -> {
            h.assertTrue(z.getAttributeValue(Attributes.GRAVITY) == normal, "gravity stayed low after the field went, at " + z.blockPosition()
                    + " (field " + DriftFields.fieldAt(h.getLevel(), z.blockPosition()) + ", crystal " + h.absolutePos(new BlockPos(2, 1, 2)) + ")");
            z.discard();
            h.succeed();
        });
    }

    @GameTest(template = "empty5", timeoutTicks = 60)
    public static void aBrokenDriftCrystalLeavesNoField(GameTestHelper h) {
        BlockPos at = new BlockPos(2, 1, 2);
        h.setBlock(at, ModShelf.DRIFT_CRYSTAL.get().defaultBlockState().setValue(io.github.rowena151.endoverhaul.shelf.DriftCrystalBlock.NATURAL, true));
        h.assertTrue(DriftFields.fieldAt(h.getLevel(), h.absolutePos(at.above())).isPresent(), "no field over a fresh Drift Crystal");
        h.destroyBlock(at);
        h.assertTrue(DriftFields.fieldAt(h.getLevel(), h.absolutePos(at.above())).isEmpty(), "a broken crystal still made a field");
        h.setBlock(at, ModShelf.DRIFT_CRYSTAL.get()); // placed by hand: a lamp, no field
        h.assertTrue(DriftFields.fieldAt(h.getLevel(), h.absolutePos(at.above())).isEmpty(), "a placed (not grown) crystal made a field");
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "heart_drift")
    public static void aDragonHeartPowersItsNearestPlacedCrystalsAndRedstoneStillsThem(GameTestHelper h) {
        var l = h.getLevel();
        var crystal = ModShelf.DRIFT_CRYSTAL.get().defaultBlockState();
        BlockPos[] at = {new BlockPos(1, 1, 0), new BlockPos(2, 1, 0), new BlockPos(3, 1, 0), new BlockPos(4, 1, 0)};
        for (BlockPos p : at) h.setBlock(p, crystal);
        h.assertTrue(DriftFields.fieldAt(l, h.absolutePos(at[0].above())).isEmpty(), "a placed crystal made a field with no Heart");
        BlockPos heart = new BlockPos(0, 1, 0);
        h.setBlock(heart, io.github.rowena151.endoverhaul.registry.ModDomain.DRAGON_HEART.get());
        try {
            int max = EndOverhaulConfig.heartCrystals();
            for (int i = 0; i < at.length; i++)
                h.assertTrue(DriftFields.holdsField(l, h.absolutePos(at[i]), l.getBlockState(h.absolutePos(at[i]))) == (i < max),
                        "crystal " + i + " from the Heart " + (i < max ? "is not" : "is") + " powered (it powers " + max + ")");
            h.assertTrue(DriftFields.fieldAt(l, h.absolutePos(at[0].above())).isPresent(), "no field over a Heart-powered crystal");
            double reach = EndOverhaulConfig.shelfRadius() * EndOverhaulConfig.heartFieldScale();
            h.assertTrue(DriftFields.fieldAt(l, h.absolutePos(at[0]).above((int) Math.ceil(reach) + 2)).isEmpty(), "a Heart-powered field is as big as a grown one");
            h.setBlock(at[0].above(), net.minecraft.world.level.block.Blocks.REDSTONE_BLOCK);
            h.assertTrue(l.getBlockState(h.absolutePos(at[0])).getValue(io.github.rowena151.endoverhaul.shelf.DriftCrystalBlock.POWERED), "redstone did not reach the crystal");
            h.assertFalse(DriftFields.holdsField(l, h.absolutePos(at[0]), l.getBlockState(h.absolutePos(at[0]))), "a crystal under a redstone signal kept its field");
        } finally {
            h.destroyBlock(heart); // the Heart registry is the whole server's: leave no zone behind for other tests
        }
        h.assertFalse(DriftFields.holdsField(l, h.absolutePos(at[1]), l.getBlockState(h.absolutePos(at[1]))), "a crystal kept its field after the Heart was taken");
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void driftingLightensAndWeightHoldsYouDown(GameTestHelper h) {
        var l = h.getLevel();
        var brewing = l.potionBrewing();
        var leaping = net.minecraft.world.item.alchemy.PotionContents.createItemStack(net.minecraft.world.item.Items.POTION, net.minecraft.world.item.alchemy.Potions.LEAPING);
        var crystal = new net.minecraft.world.item.ItemStack(ModShelf.SHELF_CRYSTAL_ITEM.get());
        var drifting = brewing.mix(crystal, leaping);
        h.assertTrue(drifting.getOrDefault(net.minecraft.core.component.DataComponents.POTION_CONTENTS, net.minecraft.world.item.alchemy.PotionContents.EMPTY)
                .is(io.github.rowena151.endoverhaul.registry.ModPotions.POTION_DRIFTING), "Leaping and a Shelf Crystal did not brew Drifting");
        var weight = brewing.mix(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.FERMENTED_SPIDER_EYE), drifting);
        h.assertTrue(weight.getOrDefault(net.minecraft.core.component.DataComponents.POTION_CONTENTS, net.minecraft.world.item.alchemy.PotionContents.EMPTY)
                .is(io.github.rowena151.endoverhaul.registry.ModPotions.POTION_WEIGHT), "a Fermented Spider Eye did not turn Drifting to Weight");
        var z = h.spawn(EntityType.ZOMBIE, new BlockPos(2, 1, 2));
        z.setPersistenceRequired();
        z.setNoAi(true);
        double normal = z.getAttributeValue(Attributes.GRAVITY);
        z.addEffect(new net.minecraft.world.effect.MobEffectInstance(io.github.rowena151.endoverhaul.registry.ModPotions.DRIFTING, 200, 0));
        h.assertTrue(z.getAttributeValue(Attributes.GRAVITY) < normal * 0.7 && z.getAttributeValue(Attributes.FALL_DAMAGE_MULTIPLIER) == 0, "Drifting did not lighten the zombie or stop its fall damage");
        z.removeAllEffects();
        z.addEffect(new net.minecraft.world.effect.MobEffectInstance(io.github.rowena151.endoverhaul.registry.ModPotions.WEIGHT, 200, 0));
        z.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.LEVITATION, 100, 0));
        h.assertTrue(z.getAttributeValue(Attributes.GRAVITY) > normal * 1.4 && z.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) >= 0.4, "Weight did not make the zombie heavy");
        h.runAfterDelay(20, () -> {
            var lev = z.getEffect(net.minecraft.world.effect.MobEffects.LEVITATION);
            h.assertTrue(lev != null && lev.getDuration() <= 100 - 20 - 15, "Weight did not wear Levitation down faster (" + (lev == null ? 0 : lev.getDuration()) + " left)");
            z.discard();
            h.succeed();
        });
    }
}
