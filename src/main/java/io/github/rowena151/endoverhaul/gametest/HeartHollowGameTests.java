package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.registry.ModDomain;
import io.github.rowena151.endoverhaul.registry.ModItems;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import io.github.rowena151.endoverhaul.under.HeartHollows;
import io.github.rowena151.endoverhaul.under.HeartveinBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Heart Hollow (plan Dec 21): Heartvein, cradles, the beat and the hollow's fade. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class HeartHollowGameTests {
    private HeartHollowGameTests() {}

    private static void plate(GameTestHelper h, BlockPos centre, boolean spentOne) {
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++)
                h.setBlock(centre.offset(dx, 0, dz), HeartveinBlock.living(ModUnder.HEARTVEIN.get()).setValue(HeartveinBlock.NATURAL, false)
                        .setValue(HeartveinBlock.SPENT, spentOne && dx == 1 && dz == 1));
    }

    @GameTest(template = "empty5", batch = "heart_hollow") // its own batch: a Heart shelters the world round it
    public static void aHeartOnNineLivingVeinsIsCradledAndBeats(GameTestHelper h) {
        plate(h, new BlockPos(2, 1, 2), false);
        h.setBlock(new BlockPos(2, 2, 2), ModDomain.DRAGON_HEART.get());
        BlockPos heart = h.absolutePos(new BlockPos(2, 2, 2));
        h.assertTrue(HeartHollows.cradled(h.getLevel(), heart), "a Heart on 9 living veins is not cradled");
        HeartHollows.beat(h.getLevel(), heart);
        var vein = h.getLevel().getBlockState(heart.below());
        h.assertTrue(vein.getValue(HeartveinBlock.BEAT), "the cradle did not flare on the beat");
        h.assertTrue(vein.getLightEmission() > HeartveinBlock.light(vein.setValue(HeartveinBlock.BEAT, false)), "the beat gave no brighter light");
        h.setBlock(new BlockPos(2, 2, 2), net.minecraft.world.level.block.Blocks.AIR);
        h.succeed();
    }

    /** A Dragon Heart is the brightest thing in its cave and stays a block anyone can set down, take up and light with. */
    @GameTest(template = "empty5", batch = "heart_hollow") // its own batch: a Heart shelters the world round it
    public static void aHeartShinesAndIsStillABlock(GameTestHelper h) {
        BlockPos at = new BlockPos(2, 2, 2);
        h.setBlock(at, io.github.rowena151.endoverhaul.registry.ModDomain.DRAGON_HEART.get());
        var s = h.getBlockState(at);
        h.assertTrue(s.getLightEmission(h.getLevel(), h.absolutePos(at)) == io.github.rowena151.endoverhaul.config.UnderConfig.heartLight()
                && io.github.rowena151.endoverhaul.config.UnderConfig.heartLight() == 15, "the Heart does not shine");
        h.assertTrue(h.getBlockEntity(at) instanceof io.github.rowena151.endoverhaul.block.DragonHeartBlockEntity, "nothing draws the Heart's glow");
        h.assertFalse(io.github.rowena151.endoverhaul.under.HeartHollows.cradled(h.getLevel(), h.absolutePos(at)), "a Heart on bare ground is cradled");
        h.destroyBlock(at);
        h.assertBlockNotPresent(io.github.rowena151.endoverhaul.registry.ModDomain.DRAGON_HEART.get(), at);
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "heart_hollow") // its own batch: a Heart shelters the world round it
    public static void theBeatRunsOutAlongLivingVeinsOnly(GameTestHelper h) {
        plate(h, new BlockPos(2, 1, 2), false);
        BlockPos heart = h.absolutePos(new BlockPos(2, 2, 2));
        for (int y = 2; y <= 4; y++) h.setBlock(new BlockPos(4, y, 2), HeartveinBlock.living(ModUnder.HEARTVEIN.get()));
        h.setBlock(new BlockPos(4, 1, 2), HeartveinBlock.living(ModUnder.HEARTVEIN.get()));
        h.setBlock(new BlockPos(0, 1, 2), HeartveinBlock.living(ModUnder.HEARTVEIN.get()).setValue(HeartveinBlock.SPENT, true));
        var steps = io.github.rowena151.endoverhaul.under.HeartVessels.steps(h.getLevel(), heart, 16, 1000);
        h.assertTrue(steps.size() == 5, "the limb is 4 veins long but the beat ran " + (steps.size() - 1) + " steps");
        h.assertTrue(steps.get(0).length == 9, "the beat starts from " + steps.get(0).length + " veins, not the plate's 9");
        h.assertTrue(steps.get(4).length == 1 && steps.get(4)[0] == h.absolutePos(new BlockPos(4, 4, 2)).asLong(), "the beat does not end at the limb's tip");
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "heart_hollow") // its own batch: a Heart shelters the world round it
    public static void oneSpentVeinBreaksTheCradle(GameTestHelper h) {
        plate(h, new BlockPos(2, 1, 2), true);
        h.setBlock(new BlockPos(2, 2, 2), ModDomain.DRAGON_HEART.get());
        h.assertFalse(HeartHollows.cradled(h.getLevel(), h.absolutePos(new BlockPos(2, 2, 2))), "a cradle with a spent vein still counts");
        h.setBlock(new BlockPos(2, 2, 2), net.minecraft.world.level.block.Blocks.AIR);
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "heart_hollow") // its own batch: a Heart shelters the world round it
    public static void aDragonScaleWakesASpentVeinNearAHeart(GameTestHelper h) {
        h.setBlock(new BlockPos(1, 1, 1), ModDomain.DRAGON_HEART.get());
        BlockPos at = new BlockPos(3, 1, 3);
        h.setBlock(at, ModUnder.HEARTVEIN.get().defaultBlockState());
        var player = h.makeMockPlayer(GameType.SURVIVAL);
        ItemStack scales = new ItemStack(ModItems.DRAGON_SCALE.get(), 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, scales);
        BlockPos abs = h.absolutePos(at);
        h.getLevel().getBlockState(abs).useItemOn(scales, h.getLevel(), player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false));
        h.assertFalse(h.getLevel().getBlockState(abs).getValue(HeartveinBlock.SPENT), "the scale did not wake the vein");
        h.assertTrue(scales.getCount() == 1, "the waking cost " + (2 - scales.getCount()) + " scales");
        h.setBlock(new BlockPos(1, 1, 1), net.minecraft.world.level.block.Blocks.AIR);
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "heart_hollow") // its own batch: a Heart shelters the world round it
    public static void aTakenHeartFadesAndAnyHeartRelightsIt(GameTestHelper h) {
        double fade = 3 * 24000, back = 2 * 24000;
        h.assertTrue(HeartHollows.strength(1000, null, fade, back) == 1, "an untouched hollow is not full");
        long[] t = {0, -1};
        h.assertTrue(Math.abs(HeartHollows.strength(36000, t, fade, back) - 0.5) < 1e-9, "half the fade leaves " + HeartHollows.strength(36000, t, fade, back));
        h.assertTrue(HeartHollows.strength(80000, t, fade, back) == 0, "a taken hollow never goes quiet");
        t[1] = 80000;
        h.assertTrue(Math.abs(HeartHollows.strength(104000, t, fade, back) - 0.5) < 1e-9, "relit, it climbs back: " + HeartHollows.strength(104000, t, fade, back));
        h.assertTrue(HeartHollows.strength(200000, t, fade, back) == 1, "relit, it never comes back in full");
        h.succeed();
    }
}
