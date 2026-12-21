package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.entity.BreathGrazer;
import io.github.rowena151.endoverhaul.registry.ModGrazers;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import io.github.rowena151.endoverhaul.under.HeartveinBlock;
import io.github.rowena151.endoverhaul.under.PulsePodBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Pulse Pod (Heart Hollow): picked, eaten, brewed, fed and held only by a living Heartvein. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class PulsePodGameTests {
    private PulsePodGameTests() {}

    private static final BlockPos VEIN = new BlockPos(2, 1, 2), POD = new BlockPos(1, 1, 2);

    private static void podOnVein(GameTestHelper h, int age, boolean spent) {
        h.setBlock(VEIN, HeartveinBlock.living(ModUnder.HEARTVEIN.get()).setValue(HeartveinBlock.NATURAL, false).setValue(HeartveinBlock.SPENT, spent));
        h.setBlock(POD, PulsePodBlock.pod(Direction.EAST, age));
    }

    @GameTest(template = "empty5")
    public static void aRipePodIsPickedAndGrowsAgain(GameTestHelper h) {
        podOnVein(h, PulsePodBlock.MAX_AGE, false);
        BlockPos abs = h.absolutePos(POD);
        h.assertTrue(h.getLevel().getBlockState(abs).getLightEmission() == UnderConfig.pulsePodLight(), "a ripe pod gives no light");
        var p = h.makeMockPlayer(GameType.SURVIVAL);
        h.getLevel().getBlockState(abs).useWithoutItem(h.getLevel(), p, new BlockHitResult(Vec3.atCenterOf(abs), Direction.WEST, abs, false));
        var state = h.getLevel().getBlockState(abs);
        h.assertTrue(state.is(ModUnder.PULSE_POD.get()) && state.getValue(PulsePodBlock.AGE) == 0, "picking did not leave a young pod: " + state);
        h.assertTrue(state.getLightEmission() == UnderConfig.pulsePodYoungLight(), "a young pod glows " + state.getLightEmission());
        boolean dropped = !h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(abs).inflate(2),
                e -> e.getItem().is(ModUnder.PULSE_POD_ITEM.get())).isEmpty();
        h.assertTrue(dropped, "picking dropped no pod");
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void onlyARipePodDropsAPod(GameTestHelper h) {
        podOnVein(h, 1, false);
        BlockPos abs = h.absolutePos(POD);
        h.assertTrue(Block.getDrops(h.getLevel().getBlockState(abs), h.getLevel(), abs, null).isEmpty(), "an unripe pod drops something");
        h.setBlock(POD, PulsePodBlock.pod(Direction.EAST, PulsePodBlock.MAX_AGE));
        var drops = Block.getDrops(h.getLevel().getBlockState(abs), h.getLevel(), abs, null);
        h.assertTrue(drops.size() == 1 && drops.get(0).is(ModUnder.PULSE_POD_ITEM.get()), "a ripe pod drops " + drops);
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void aPodFallsWithItsVeinAndASpentVeinSproutsNone(GameTestHelper h) {
        podOnVein(h, 0, true);
        BlockPos vein = h.absolutePos(VEIN);
        h.assertFalse(PulsePodBlock.thriving(h.getLevel(), h.absolutePos(POD), h.getLevel().getBlockState(vein)), "a pod on a spent vein thrives");
        h.setBlock(POD, Blocks.AIR);
        for (int i = 0; i < 16; i++)
            h.assertFalse(HeartveinBlock.sprout(h.getLevel(), vein, h.getLevel().getBlockState(vein), h.getLevel().random), "a spent vein sprouted a pod");
        h.setBlock(POD, PulsePodBlock.pod(Direction.EAST, 1));
        h.setBlock(VEIN, Blocks.AIR);
        h.assertBlockNotPresent(ModUnder.PULSE_POD.get(), POD);
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void eatingAPodGivesRegeneration(GameTestHelper h) {
        var p = h.makeMockPlayer(GameType.SURVIVAL);
        ItemStack pod = new ItemStack(ModUnder.PULSE_POD_ITEM.get());
        h.assertTrue(pod.get(DataComponents.FOOD) != null, "a pod is no food");
        pod.finishUsingItem(h.getLevel(), p);
        var regen = p.getEffect(MobEffects.REGENERATION);
        h.assertTrue(regen != null && regen.getAmplifier() == UnderConfig.pulsePodRegenLevel(), "eating a pod gave " + regen);
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void aPodBrewsRegenerationAndFeedsAGrazer(GameTestHelper h) {
        var mixed = h.getLevel().potionBrewing().mix(new ItemStack(ModUnder.PULSE_POD_ITEM.get()), PotionContents.createItemStack(Items.POTION, Potions.AWKWARD));
        PotionContents c = mixed.get(DataComponents.POTION_CONTENTS);
        h.assertTrue(c != null && c.is(Potions.REGENERATION), "awkward + pod brews " + c);
        BreathGrazer g = h.spawn(ModGrazers.BREATH_GRAZER.get(), new BlockPos(2, 2, 2));
        h.assertTrue(g.isFood(new ItemStack(ModUnder.PULSE_POD_ITEM.get())), "a Grazer will not eat a pod");
        g.discard();
        h.succeed();
    }
}
