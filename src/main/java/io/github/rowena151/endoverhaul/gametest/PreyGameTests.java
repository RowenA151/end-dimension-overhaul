package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.entity.TheFirst;
import io.github.rowena151.endoverhaul.first.FirstRole;
import io.github.rowena151.endoverhaul.prey.ChorusMoth;
import io.github.rowena151.endoverhaul.prey.Scutter;
import io.github.rowena151.endoverhaul.prey.Shardmole;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import io.github.rowena151.endoverhaul.registry.ModPrey;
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
}
