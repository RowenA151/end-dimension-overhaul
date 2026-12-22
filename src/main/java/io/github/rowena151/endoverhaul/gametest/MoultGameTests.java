package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.registry.ModMoult;
import io.github.rowena151.endoverhaul.skylayer.EmptySkin;
import io.github.rowena151.endoverhaul.skylayer.SecondSkinItem;
import io.github.rowena151.endoverhaul.skylayer.SloughTattersBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Moult's blocks and its Second Skin (docs/22). The place itself and a Veilwing's visit are in the smoke test. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class MoultGameTests {
    private MoultGameTests() {}

    /** Slipping out of a Second Skin leaves harm behind and turns the hunter on it; one the player strikes sees through it. */
    @GameTest(template = "empty5")
    public static void aSecondSkinTakesTheHunter(GameTestHelper h) {
        var p = h.makeMockPlayer(GameType.SURVIVAL);
        Vec3 at = h.absoluteVec(new Vec3(2.5, 2, 2.5));
        p.moveTo(at.x, at.y, at.z);
        p.addEffect(new MobEffectInstance(MobEffects.POISON, 400));
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 400));
        p.setRemainingFireTicks(100);
        Zombie z = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(4, 2, 2));
        z.setTarget(p);
        h.assertTrue(z.getTarget() == p, "the zombie never hunted");
        EmptySkin skin = SecondSkinItem.slip(h.getLevel(), p);
        h.assertTrue(skin != null && z.getTarget() == skin, "it still hunts " + z.getTarget());
        h.assertTrue(!p.hasEffect(MobEffects.POISON) && p.hasEffect(MobEffects.DAMAGE_BOOST), "the skin took the wrong effects");
        h.assertTrue(p.getRemainingFireTicks() <= 0, "still on fire");
        z.setTarget(p);
        h.assertTrue(z.getTarget() == skin, "it looked again and was not fooled");
        z.hurt(h.getLevel().damageSources().playerAttack(p), 1);
        h.assertTrue(z.getTarget() == p, "struck, it still takes the skin for them");
        z.setTarget(null);
        z.setTarget(p);
        h.assertTrue(z.getTarget() == p, "it forgot it had been struck");
        skin.discard();
        h.succeed();
    }

    /** Live hunters go for the skin, an Enderman does not step after the player, and with the skin gone nobody hunts its ghost. */
    @GameTest(template = "empty5", timeoutTicks = 200)
    public static void huntersLetGoOfASkinThatIsGone(GameTestHelper h) {
        var p = h.makeMockPlayer(GameType.SURVIVAL);
        for (BlockPos q : BlockPos.betweenClosed(0, 0, 0, 4, 0, 4)) h.setBlock(q, Blocks.STONE);
        Vec3 at = h.absoluteVec(new Vec3(2.5, 1, 2.5));
        p.moveTo(at.x, at.y, at.z);
        Zombie z = h.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        var man = h.spawn(EntityType.ENDERMAN, new BlockPos(3, 1, 3));
        z.setTarget(p);
        man.setTarget(p);
        EmptySkin skin = SecondSkinItem.slip(h.getLevel(), p);
        h.assertTrue(skin != null && z.getTarget() == skin && man.getTarget() == skin, "they were not fooled");
        p.moveTo(at.x + 40, at.y, at.z);
        var away = new net.neoforged.neoforge.event.entity.EntityTeleportEvent.EnderEntity(man, at.x + 30, at.y, at.z);
        h.assertTrue(net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(away).isCanceled(), "the Enderman steps after the player");
        h.runAfterDelay(20, () -> {
            h.assertTrue(z.getTarget() == skin || skin.isRemoved(), "the zombie lost interest: " + z.getTarget());
            skin.discard();
            h.assertTrue(z.getTarget() != skin && man.getTarget() != skin, "someone still hunts a skin that is gone");
            z.discard();
            man.discard();
            h.succeed();
        });
    }

    /** With its time up the skin sags and is gone, leaving a piece of slough. */
    @GameTest(template = "empty5", timeoutTicks = 400)
    public static void anEmptySkinFallsInAtLast(GameTestHelper h) {
        var p = h.makeMockPlayer(GameType.SURVIVAL);
        h.setBlock(new BlockPos(2, 1, 2), Blocks.STONE);
        Vec3 at = h.absoluteVec(new Vec3(2.5, 2, 2.5));
        p.moveTo(at.x, at.y, at.z);
        EmptySkin skin = SecondSkinItem.slip(h.getLevel(), p);
        h.assertTrue(skin != null, "no skin");
        h.succeedWhen(() -> {
            h.assertTrue(skin.isRemoved(), "it still stands");
            h.assertItemEntityPresent(ModMoult.DRAGON_SLOUGH_ITEM.get(), new BlockPos(2, 2, 2), 3);
        });
    }

    /** A long fall onto Dragon Slough hurts nobody and is given a little back; the same fall onto stone does hurt. */
    @GameTest(template = "empty5")
    public static void sloughCatchesAFall(GameTestHelper h) {
        BlockPos at = new BlockPos(2, 1, 2);
        for (var block : new net.minecraft.world.level.block.Block[] {ModMoult.DRAGON_SLOUGH.get(), Blocks.STONE}) {
            h.setBlock(at, block);
            Zombie z = h.spawnWithNoFreeWill(EntityType.ZOMBIE, at.above());
            float before = z.getHealth();
            z.setDeltaMovement(0, -1.5, 0);
            block.fallOn(h.getLevel(), h.getBlockState(at), h.absolutePos(at), z, 18);
            boolean soft = block == ModMoult.DRAGON_SLOUGH.get();
            h.assertTrue(soft == (z.getHealth() == before), block + " left " + z.getHealth() + " of " + before);
            block.updateEntityAfterFallOn(h.getLevel(), z);
            h.assertTrue(soft == z.getDeltaMovement().y > 0.1, block + " threw it back at " + z.getDeltaMovement().y);
            z.discard();
        }
        h.succeed();
    }

    /** Tatters hang, can be climbed, are let down a block at a time, and fall when cut. */
    @GameTest(template = "empty5")
    public static void tattersAreLetDown(GameTestHelper h) {
        BlockPos top = new BlockPos(2, 5, 2), rag = top.below();
        var tatters = ModMoult.SLOUGH_TATTERS.get();
        h.setBlock(top, ModMoult.DRAGON_SLOUGH.get());
        h.setBlock(rag, tatters);
        var p = h.makeMockPlayer(GameType.SURVIVAL);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModMoult.SLOUGH_TATTERS_ITEM.get(), 2));
        h.useBlock(rag, p);
        h.useBlock(rag, p);
        h.assertBlockPresent(tatters, rag.below(2));
        h.assertTrue(p.getMainHandItem().isEmpty(), "it cost " + (2 - p.getMainHandItem().getCount()));
        h.assertTrue(!h.getBlockState(rag).getValue(SloughTattersBlock.TIP) && h.getBlockState(rag.below(2)).getValue(SloughTattersBlock.TIP), "the frayed end is not the lowest");
        h.assertTrue(h.getBlockState(rag).is(net.minecraft.tags.BlockTags.CLIMBABLE), "can't be climbed");
        h.setBlock(rag, Blocks.AIR);
        h.succeedWhen(() -> h.assertBlockNotPresent(tatters, rag.below(2)));
    }

    /** Slough hushes steps: it is in both of vanilla's vibration tags. */
    @GameTest(template = "empty5")
    public static void sloughHushesSteps(GameTestHelper h) {
        var s = ModMoult.DRAGON_SLOUGH.get().defaultBlockState();
        h.assertTrue(s.is(net.minecraft.tags.BlockTags.DAMPENS_VIBRATIONS) && s.is(net.minecraft.tags.BlockTags.OCCLUDES_VIBRATION_SIGNALS), "sculk hears it");
        h.succeed();
    }
}
