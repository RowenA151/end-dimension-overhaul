package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.ShellConfig;
import io.github.rowena151.endoverhaul.registry.ModShells;
import io.github.rowena151.endoverhaul.registry.ModSling;
import io.github.rowena151.endoverhaul.registry.ModYoungDragons;
import io.github.rowena151.endoverhaul.shell.SeekingBullet;
import io.github.rowena151.endoverhaul.shell.ShellLiftBlock;
import io.github.rowena151.endoverhaul.sling.SlingshotItem;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedStoneWireBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What is made of Shulker Shells (Rowen 2026-12-28): the Shell Lift and Shulker Bullets. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class ShellGameTests {
    private ShellGameTests() {}

    private static final BlockPos LIFT = new BlockPos(2, 1, 2);

    private static void floor(GameTestHelper h, int size) {
        for (int x = 0; x < size; x++) for (int z = 0; z < size; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
    }

    @GameTest(template = "empty5", batch = "shellLift", skyAccess = true, timeoutTicks = 120)
    public static void aPoweredShellLiftOpensAndLiftsWhoStandsOnIt(GameTestHelper h) {
        floor(h, 5);
        h.setBlock(LIFT, ModShells.SHELL_LIFT.get());
        Pig pig = h.spawnWithNoFreeWill(EntityType.PIG, LIFT.above());
        h.startSequence().thenIdle(10).thenExecute(() -> {
            h.assertBlockProperty(LIFT, ShellLiftBlock.STAGE, 0);
            h.assertFalse(pig.hasEffect(MobEffects.LEVITATION), "a shut one lifts");
            h.setBlock(LIFT.east(), Blocks.REDSTONE_BLOCK);
        }).thenIdle(ShellLiftBlock.OPEN + 3).thenExecute(() -> {
            h.assertBlockProperty(LIFT, ShellLiftBlock.STAGE, ShellLiftBlock.OPEN);
            h.assertTrue(pig.hasEffect(MobEffects.LEVITATION), "an open one lifts nobody");
        }).thenIdle(40).thenExecute(() -> {
            double up = h.relativeVec(pig.position()).y - 2;
            h.assertTrue(up > 2, "it went up only " + up);
            h.setBlock(LIFT.east(), Blocks.AIR);
        }).thenIdle(ShellLiftBlock.OPEN + 3).thenExecute(() -> {
            h.assertBlockProperty(LIFT, ShellLiftBlock.STAGE, 0);
            h.assertFalse(h.getLevel().getBlockTicks().hasScheduledTick(h.absolutePos(LIFT), ModShells.SHELL_LIFT.get()), "a shut one still ticks");
        }).thenSucceed();
    }

    @GameTest(template = "empty5", batch = "shellSneak")
    public static void whoeverSneaksStaysDownAndAWeakSignalLiftsLess(GameTestHelper h) {
        floor(h, 5);
        h.setBlock(LIFT, ModShells.SHELL_LIFT.get());
        ServerPlayer p = TestPlayers.survivor(h, new Vec3(2.5, 2, 2.5));
        p.setShiftKeyDown(true);
        // a full signal, worn down by the way it comes (never in the corner by the structure block: power there starts the test over)
        h.setBlock(new BlockPos(4, 1, 4), Blocks.REDSTONE_BLOCK);
        for (BlockPos w : new BlockPos[] {new BlockPos(4, 1, 3), new BlockPos(4, 1, 2), new BlockPos(3, 1, 2)}) h.setBlock(w, Blocks.REDSTONE_WIRE.defaultBlockState());
        h.startSequence().thenIdle(ShellLiftBlock.OPEN + 6).thenExecute(() -> {
            h.assertBlockProperty(LIFT, ShellLiftBlock.STAGE, ShellLiftBlock.OPEN);
            h.assertFalse(p.hasEffect(MobEffects.LEVITATION), "it lifts somebody who sneaks");
            p.setShiftKeyDown(false);
        }).thenExecuteAfter(ShellConfig.liftCheckTicks() + 1, () -> {
            h.assertTrue(p.hasEffect(MobEffects.LEVITATION), "it lifts nobody");
            int signal = h.getBlockState(new BlockPos(3, 1, 2)).getValue(RedStoneWireBlock.POWER), has = p.getEffect(MobEffects.LEVITATION).getDuration();
            h.assertTrue(signal > 0 && signal < 15, "the wire carries " + signal);
            h.assertTrue(has <= ShellLiftBlock.ticks(signal, ShellConfig.liftTicks()) && has < ShellConfig.liftTicks(), "a signal of " + signal + " lifts for " + has);
        }).thenSucceed();
    }

    /** A survival player at the low-x end, looking along +x, with a slingshot and four bullets. */
    private static ServerPlayer shooter(GameTestHelper h) {
        floor(h, 27);
        ServerPlayer p = TestPlayers.survivor(h, new Vec3(4.5, 1, 13.5));
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModSling.SLINGSHOT.get()));
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModShells.SHULKER_BULLET.get(), 4));
        return p;
    }

    private static void shoot(GameTestHelper h, ServerPlayer p) {
        ItemStack s = p.getMainHandItem();
        h.assertTrue(((SlingshotItem) s.getItem()).shoot(h.getLevel(), p, InteractionHand.MAIN_HAND, s, 1.0F), "the slingshot takes no Shulker Bullet");
    }

    private static <T extends Mob> T dummy(GameTestHelper h, EntityType<T> type, double x, double z) {
        return h.spawnWithNoFreeWill(type, new Vec3(x, 1, z));
    }

    @GameTest(template = "empty27", batch = "bulletSeeks", timeoutTicks = 140)
    public static void aBulletFindsItsMarkOffTheAimAndLiftsIt(GameTestHelper h) {
        ServerPlayer p = shooter(h);
        Mob husk = dummy(h, EntityType.HUSK, 18.5, 18.5); // twenty degrees off
        shoot(h, p);
        h.assertTrue(p.getOffhandItem().getCount() == 3, "the bullet was not spent");
        h.succeedWhen(() -> {
            h.assertTrue(husk.hasEffect(MobEffects.LEVITATION), "it is not lifted");
            h.assertTrue(husk.getHealth() < husk.getMaxHealth(), "it is not hurt");
            h.assertTrue(husk.getLastHurtByMob() == p, "it does not know who shot it");
            h.assertTrue(h.getLevel().getEntitiesOfClass(SeekingBullet.class, new AABB(husk.blockPosition()).inflate(30)).isEmpty(), "the bullet is still about");
        });
    }

    @GameTest(template = "empty27", batch = "bulletFriend", timeoutTicks = 200)
    public static void aBulletSeeksNoPetAndLiftsNoBoss(GameTestHelper h) {
        ServerPlayer p = shooter(h);
        Wolf wolf = dummy(h, EntityType.WOLF, 14.5, 16.5);
        wolf.tame(p);
        float well = wolf.getHealth();
        var yoked = dummy(h, io.github.rowena151.endoverhaul.registry.ModCityFolk.YOKED.get(), 13.5, 10.5);
        yoked.open(p);
        Mob villager = dummy(h, EntityType.VILLAGER, 12.5, 17.5); // nobody's, but no foe either
        Mob boss = dummy(h, ModYoungDragons.YOUNG_DRAGON.get(), 20.5, 13.5); // straight ahead, for it is no foe; by the same tag as the Wither, and it doesn't shoot back
        float was = boss.getHealth();
        shoot(h, p);
        h.runAfterDelay(ShellConfig.bulletLife() + 5, () -> {
            h.assertTrue(!wolf.hasEffect(MobEffects.LEVITATION) && wolf.getHealth() == well, "it hit the shooter's own wolf: " + wolf.getHealth() + " of " + well);
            h.assertTrue(yoked.getHealth() == yoked.getMaxHealth() && !yoked.hasEffect(MobEffects.LEVITATION), "it hit the shooter's own Yoked");
            h.assertTrue(villager.getHealth() == villager.getMaxHealth(), "it went for a villager nobody aimed at");
            h.assertTrue(boss.getHealth() < was, "it did not find the young dragon: " + boss.getHealth() + " of " + was);
            h.assertFalse(boss.hasEffect(MobEffects.LEVITATION), "it lifted a boss");
            h.succeed();
        });
    }

    @GameTest(template = "empty27", batch = "bulletAlone", timeoutTicks = 200)
    public static void aBulletWithNothingToSeekGoesOut(GameTestHelper h) {
        ServerPlayer p = shooter(h);
        p.setXRot(-60);
        shoot(h, p);
        AABB all = new AABB(p.blockPosition()).inflate(130);
        h.assertTrue(h.getLevel().getEntitiesOfClass(SeekingBullet.class, all).size() == 1, "no bullet flew");
        h.runAfterDelay(ShellConfig.bulletLife() + 5, () -> {
            h.assertTrue(h.getLevel().getEntitiesOfClass(SeekingBullet.class, all).isEmpty(), "it flies on for good");
            h.succeed();
        });
    }
}
