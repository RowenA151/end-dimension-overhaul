package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.entity.ThresholdKeeper;
import io.github.rowena151.endoverhaul.registry.ModEntities;
import io.github.rowena151.endoverhaul.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** M1 #7: the Threshold Keeper drops the Trial Key and is exposed after its sweep. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class KeeperGameTests {
    private KeeperGameTests() {}

    @GameTest(template = "empty5")
    public static void dropsTrialKey(GameTestHelper h) {
        ThresholdKeeper k = h.spawn(ModEntities.THRESHOLD_KEEPER.get(), new BlockPos(2, 1, 2));
        h.assertTrue(k.getMaxHealth() == 120, "health " + k.getMaxHealth());
        k.kill();
        h.succeedWhen(() -> h.assertItemEntityPresent(ModItems.TRIAL_KEY.get(), new BlockPos(2, 1, 2), 4.0));
    }

    @GameTest(template = "empty5", timeoutTicks = 200)
    public static void sweepHitsAndExposes(GameTestHelper h) {
        ThresholdKeeper k = h.spawn(ModEntities.THRESHOLD_KEEPER.get(), new BlockPos(2, 1, 2));
        Pig pig = h.spawn(EntityType.PIG, new BlockPos(3, 1, 2));
        pig.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000);
        pig.setHealth(1000);
        pig.setNoAi(true);
        k.setTarget(pig);
        h.succeedWhen(() -> {
            h.assertTrue(k.isVulnerable(), "Keeper never swept; target " + k.getTarget() + " dist " + (k.getTarget() == null ? -1 : k.distanceTo(k.getTarget())) + " windup " + k.isWindingUp());
            h.assertTrue(pig.getHealth() < pig.getMaxHealth() || !pig.isAlive(), "sweep did not hurt the pig");
        });
    }

    @GameTest(template = "empty5", timeoutTicks = 60)
    @SuppressWarnings("deprecation")
    public static void bossBarOnlyForPlayersInTheFight(GameTestHelper h) {
        ThresholdKeeper k = h.spawn(ModEntities.THRESHOLD_KEEPER.get(), new BlockPos(2, 1, 2));
        k.setNoAi(true);
        var near = h.makeMockServerPlayerInLevel();
        near.moveTo(h.absoluteVec(new net.minecraft.world.phys.Vec3(4.5, 1, 2.5)));
        var far = h.makeMockServerPlayerInLevel();
        far.moveTo(h.absoluteVec(new net.minecraft.world.phys.Vec3(2.5, 1, 60.5)));
        h.runAfterDelay(25, () -> {
            h.assertTrue(k.bossBarViewers().contains(near), "player beside the Keeper has no bar");
            h.assertFalse(k.bossBarViewers().contains(far), "player 58 blocks away sees the bar");
            h.getLevel().getServer().getPlayerList().remove(near);
            h.getLevel().getServer().getPlayerList().remove(far);
            h.succeed();
        });
    }
}
