package io.github.rowena151.endoverhaul.gametest;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.entity.TheFirst;
import io.github.rowena151.endoverhaul.first.FirstRole;
import io.github.rowena151.endoverhaul.prey.ChorusMoth;
import io.github.rowena151.endoverhaul.prey.Scutter;
import io.github.rowena151.endoverhaul.prey.Shardmole;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import io.github.rowena151.endoverhaul.registry.ModPrey;
import io.github.rowena151.endoverhaul.registry.ModVaulters;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The prey (2026-12-17): the Scutter rolls up, the Chorus Moth helps chorus flowers grow, the Shardmole digs in, the First hunt them. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class PreyGameTests {
    /** The empty5 template's floor is air: lay End Stone under everything. */
    private static void floor(GameTestHelper h) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.END_STONE);
    }

    @GameTest(template = "empty5", batch = "prey", timeoutTicks = 300)
    public static void aScutterRollsUpWhenHurtTakesLessDamageAndUnrolls(GameTestHelper h) {
        floor(h);
        Scutter s = h.spawn(ModPrey.SCUTTER.get(), new Vec3(2.5, 1, 2.5));
        s.setPersistenceRequired();
        h.assertFalse(s.curled(), "a new Scutter is rolled up");
        s.hurt(h.getLevel().damageSources().generic(), 2.0F);
        h.assertTrue(s.curled(), "a hurt Scutter did not roll up");
        float before = s.getHealth();
        s.invulnerableTime = 0;
        s.hurt(h.getLevel().damageSources().generic(), 3.0F);
        h.assertTrue(before - s.getHealth() < 3.0F * 0.75F, "rolled up, it took " + (before - s.getHealth()) + " of 3 damage");
        h.assertTrue(s.huntable(), "a Scutter should always be huntable");
        // Left alone, it unrolls by itself.
        h.runAfterDelay(EndOverhaulConfig.scutterCurlTicks() + 10, () -> {
            h.assertFalse(s.curled(), "it never unrolled");
            h.succeed();
        });
    }

    /** Food held out counts for more than its owner: it comes, though nobody sneaks (it may stop on the way for a taste of the air). */
    private static void comesFor(GameTestHelper h, Item food) {
        floor(h);
        var p = TestPlayers.survivor(h, new Vec3(0.5, 1, 0.5));
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(food));
        Scutter s = h.spawn(ModPrey.SCUTTER.get(), new Vec3(4.5, 1, 4.5));
        s.setPersistenceRequired();
        h.succeedWhen(() -> h.assertTrue(s.distanceTo(p) < 2.6, "it keeps " + s.distanceTo(p) + " blocks off its food"));
    }

    @GameTest(template = "empty5", batch = "scutterfruit", timeoutTicks = 600)
    public static void aScutterComesToAChorusFruitHeldOut(GameTestHelper h) {
        comesFor(h, Items.CHORUS_FRUIT);
    }

    @GameTest(template = "empty5", batch = "scutterhusk", timeoutTicks = 600)
    public static void aScutterComesToAHuskHeldOut(GameTestHelper h) {
        comesFor(h, ModVaulters.VAULTER_HUSK.get());
    }

    @GameTest(template = "empty5", batch = "prey")
    public static void aChorusMothFindsAFlowerAndItsRestsCanGrowIt(GameTestHelper h) {
        BlockPos stone = new BlockPos(2, 1, 2), flower = stone.above();
        h.setBlock(stone, Blocks.END_STONE);
        h.setBlock(flower, Blocks.CHORUS_FLOWER);
        ChorusMoth m = h.spawn(ModPrey.CHORUS_MOTH.get(), new Vec3(0.5, 3, 0.5));
        m.setNoAi(true);
        m.setPersistenceRequired();
        BlockPos found = ChorusMoth.perchNear(h.getLevel(), m.blockPosition());
        h.assertTrue(h.absolutePos(flower).equals(found), "the moth did not find the chorus flower: " + found);
        h.assertFalse(m.huntable(), "a flying moth is huntable");
        m.setResting(true);
        h.assertTrue(m.huntable(), "a resting moth is not huntable");
        BlockState was = h.getBlockState(flower);
        boolean grew = false;
        for (int i = 0; i < 400 && !grew; i++) {
            m.pollinate(h.absolutePos(flower));
            grew = h.getBlockState(flower) != was || h.getBlockState(flower.above()).is(Blocks.CHORUS_FLOWER);
        }
        h.assertTrue(grew, "the moth's rests never made the chorus flower grow");
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "prey", timeoutTicks = 600)
    public static void aShardmoleDigsInWhenApproachedOrHurtAndClimbsOutWhenLeftAlone(GameTestHelper h) {
        floor(h);
        Shardmole m = h.spawn(ModPrey.SHARDMOLE.get(), new Vec3(2.5, 1, 2.5));
        m.setPersistenceRequired();
        // (Mock players always count as creative, so a NoAI First stands in for whoever comes close.)
        TheFirst f = h.spawn(ModFirst.THE_FIRST.get(), new Vec3(0.5, 1, 0.5));
        f.setNoAi(true);
        f.setPersistenceRequired();
        h.runAfterDelay(20, () -> {
            h.assertTrue(m.threatened(), "a First beside it did not frighten it");
            h.assertTrue(m.burrowed(), "with a First beside it, it did not dig in");
            h.assertFalse(m.huntable(), "a dug-in Shardmole is huntable");
            float before = m.getHealth();
            m.invulnerableTime = 0;
            m.hurt(h.getLevel().damageSources().generic(), 4.0F);
            h.assertTrue(before - m.getHealth() < 4.0F * 0.5F, "dug in, it took " + (before - m.getHealth()) + " of 4 damage");
            f.discard();
            h.runAfterDelay(EndOverhaulConfig.shardmoleEmergeTicks() + 20, () -> {
                h.assertFalse(m.burrowed(), "left alone, it never climbed out");
                h.assertTrue(m.huntable(), "out again, it is not huntable");
                m.hurt(h.getLevel().damageSources().generic(), 1.0F);
                h.assertTrue(m.burrowed(), "a hurt Shardmole did not dig in");
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty5", batch = "prey")
    public static void theFirstHuntCatchablePreyButNotElderNorMourner(GameTestHelper h) {
        floor(h);
        TheFirst f = h.spawn(ModFirst.THE_FIRST.get(), new Vec3(0.5, 1, 0.5));
        f.setNoAi(true);
        f.setPersistenceRequired();
        Scutter s = h.spawn(ModPrey.SCUTTER.get(), new Vec3(4.5, 1, 4.5));
        s.setNoAi(true);
        s.setPersistenceRequired();
        Shardmole mole = h.spawn(ModPrey.SHARDMOLE.get(), new Vec3(4.5, 1, 0.5));
        mole.setNoAi(true);
        mole.setPersistenceRequired();
        ChorusMoth moth = h.spawn(ModPrey.CHORUS_MOTH.get(), new Vec3(0.5, 2, 4.5));
        moth.setNoAi(true);
        moth.setPersistenceRequired();
        f.setRole(FirstRole.GATHERER);
        h.assertTrue(f.huntsNow(s), "a Gatherer would not hunt a Scutter");
        h.assertTrue(f.huntsNow(mole), "a Gatherer would not hunt a Shardmole above ground");
        mole.setBurrowed(true);
        h.assertFalse(f.huntsNow(mole), "a First would hunt a dug-in Shardmole");
        h.assertFalse(f.huntsNow(moth), "a First would hunt a moth on the wing");
        moth.setResting(true);
        h.assertTrue(f.huntsNow(moth), "a First would not hunt a resting moth");
        f.setRole(FirstRole.ELDER);
        h.assertFalse(f.huntsNow(s), "an Elder would hunt");
        f.setRole(FirstRole.MOURNER);
        h.assertFalse(f.huntsNow(s), "a Mourner would hunt");
        h.succeed();
    }

    /** Moth Dust grows a chorus flower of each type a step and is used up; on stone or a dead flower it does nothing and is kept. */
    @GameTest(template = "empty5", batch = "prey")
    public static void mothDustGrowsChorusFlowersAndIsKeptOnStone(GameTestHelper h) {
        net.minecraft.server.level.ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(ModPrey.MOTH_DUST.get(), 8));
        ItemStack dust = p.getMainHandItem();
        java.util.function.Function<BlockPos, net.minecraft.world.InteractionResult> use = rel -> {
            BlockPos abs = h.absolutePos(rel);
            return dust.useOn(new net.minecraft.world.item.context.UseOnContext(p, net.minecraft.world.InteractionHand.MAIN_HAND,
                    new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(abs), net.minecraft.core.Direction.UP, abs, false)));
        };
        // A vanilla chorus flower on End Stone: one step up, as the moth's rest grows it.
        BlockPos flower = new BlockPos(2, 2, 2);
        h.setBlock(flower.below(), Blocks.END_STONE);
        h.setBlock(flower, Blocks.CHORUS_FLOWER);
        h.assertTrue(use.apply(flower).consumesAction(), "dust on a chorus flower did nothing");
        h.assertTrue(dust.getCount() == 7, "dust on a chorus flower was not used up: " + dust.getCount());
        h.assertTrue(h.getBlockState(flower).is(Blocks.CHORUS_PLANT) && h.getBlockState(flower.above()).is(Blocks.CHORUS_FLOWER),
                "the chorus flower did not grow a step: " + h.getBlockState(flower) + " under " + h.getBlockState(flower.above()));
        // An Unstable flower grows a plain step too (no blink, no chance roll).
        BlockPos unstable = new BlockPos(1, 2, 3); // inside the test area: growth needs air on every side of the spot above
        h.setBlock(unstable.below(), Blocks.END_STONE);
        h.setBlock(unstable, io.github.rowena151.endoverhaul.registry.ModChorus.UNSTABLE_CHORUS_FLOWER.get());
        h.assertTrue(use.apply(unstable).consumesAction(), "dust on an Unstable flower did nothing");
        h.assertTrue(h.getBlockState(unstable).is(io.github.rowena151.endoverhaul.registry.ModChorus.UNSTABLE_CHORUS_PLANT.get()),
                "the Unstable flower did not grow: " + h.getBlockState(unstable));
        // A picked Stabilised bud ripens.
        BlockPos bud = new BlockPos(0, 2, 4);
        h.setBlock(bud.below(), Blocks.END_STONE);
        h.setBlock(bud, io.github.rowena151.endoverhaul.registry.ModChorus.STABILISED_CHORUS_FLOWER.get().defaultBlockState()
                .setValue(net.minecraft.world.level.block.ChorusFlowerBlock.AGE, io.github.rowena151.endoverhaul.chorus.StabilisedChorusFlowerBlock.RIPE - 1));
        h.assertTrue(use.apply(bud).consumesAction(), "dust on a Stabilised bud did nothing");
        h.assertTrue(h.getBlockState(bud).getValue(net.minecraft.world.level.block.ChorusFlowerBlock.AGE) == io.github.rowena151.endoverhaul.chorus.StabilisedChorusFlowerBlock.RIPE,
                "the Stabilised bud did not ripen");
        int left = dust.getCount();
        // Stone, and a dead (ripe) flower: nothing, and the dust is kept.
        BlockPos stone = new BlockPos(0, 1, 0);
        h.setBlock(stone, Blocks.STONE);
        h.assertFalse(use.apply(stone).consumesAction(), "dust on stone did something");
        h.assertTrue(h.getBlockState(stone).is(Blocks.STONE), "dust changed stone");
        h.assertFalse(use.apply(bud).consumesAction(), "dust on a ripe flower did something");
        h.assertTrue(dust.getCount() == left, "dust was used up on stone or a ripe flower");
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    /** A moth frightened off its flower goes up and stays off it for a while: it doesn't sit straight back down. */
    @GameTest(template = "empty5", batch = "moth_fright", timeoutTicks = 1200)
    public static void aFrightenedMothStaysOffItsFlower(GameTestHelper h) {
        BlockPos at = new BlockPos(2, 2, 2);
        h.setBlock(at.below(), net.minecraft.world.level.block.Blocks.END_STONE);
        h.setBlock(at, net.minecraft.world.level.block.Blocks.CHORUS_FLOWER.defaultBlockState().setValue(net.minecraft.world.level.block.ChorusFlowerBlock.AGE, 5));
        ChorusMoth moth = h.spawn(ModPrey.CHORUS_MOTH.get(), new Vec3(2.5, 3.2, 2.5));
        moth.setPersistenceRequired();
        int[] left = {-1};
        h.onEachTick(() -> {
            if (left[0] < 0 && moth.resting()) {
                moth.takeFright(moth.position().add(1, 0, 0));
                left[0] = 60;
            } else if (left[0] > 0) {
                h.assertFalse(moth.resting(), "it sat down again " + (60 - left[0]) + " ticks after its fright");
                if (--left[0] == 0) {
                    moth.discard();
                    h.succeed();
                }
            }
        });
    }
}
