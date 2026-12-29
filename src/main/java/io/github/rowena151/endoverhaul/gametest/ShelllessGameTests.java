package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.registry.ModShellless;
import io.github.rowena151.endoverhaul.shellless.ShelllessShulker;
import io.github.rowena151.endoverhaul.shellless.Shedding;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Shellless Shulkers (bestiary sphere 3): a shed shulker leaves a soft body, seldom a whole shell, and the body that hunts on foot. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class ShelllessGameTests {
    /** A player's walk on the flat, blocks a second (a sprint is 5.6). */
    private static final double PLAYER_WALK = 4.317;

    private ShelllessGameTests() {}

    @GameTest(template = "empty5", batch = "shellless")
    public static void aShedCityShulkerLeavesAKeptBodyAndSeldomAShell(GameTestHelper h) {
        var level = h.getLevel();
        int sheds = 200, shells = 0;
        for (int i = 0; i < sheds; i++) {
            var shulker = h.spawn(EntityType.SHULKER, new BlockPos(2, 1, 2));
            // not marked as kept: vanilla's own cities don't mark theirs either
            ShelllessShulker body = Shedding.shed(level, shulker);
            h.assertTrue(shulker.isRemoved(), "the shulker is still in its shell");
            h.assertTrue(body != null && body.isAlive(), "no Shellless Shulker was left");
            h.assertTrue(body.isPersistenceRequired(), "a city's Shellless Shulker would despawn");
            shells += takeShells(level, body);
            body.discard();
        }
        // A quarter of 200, give or take five standard deviations.
        h.assertTrue(shells >= 20 && shells <= 80, sheds + " sheds left " + shells + " Shulker Shells");
        h.succeed();
    }

    /** Clears the drops round {@code at} and counts the Shulker Shells among them. */
    private static int takeShells(net.minecraft.server.level.ServerLevel level, net.minecraft.world.entity.Entity at) {
        int shells = 0;
        for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, at.getBoundingBox().inflate(4))) {
            if (e.getItem().is(Items.SHULKER_SHELL)) shells += e.getItem().getCount();
            e.discard();
        }
        return shells;
    }

    @GameTest(template = "empty5", batch = "shellless", timeoutTicks = 200)
    public static void aShelllessShulkerBitesWhatItHunts(GameTestHelper h) {
        var body = h.spawn(ModShellless.SHELLLESS.get(), new BlockPos(1, 1, 1));
        var prey = h.spawn(EntityType.PIG, new BlockPos(3, 1, 3));
        prey.setNoAi(true);
        body.setTarget(prey);
        h.succeedWhen(() -> {
            h.assertTrue(prey.getLastHurtByMob() == body, "the Shellless Shulker has not bitten (alive " + body.isAlive() + ", target " + body.getTarget() + ", dist " + body.distanceTo(prey) + ", hp " + prey.getHealth() + ", by " + prey.getLastHurtByMob() + ")");
            body.discard();
            prey.discard();
        });
    }

    /** A cracked shell mostly breaks up: a Decaying City's shulker, killed by a player, drops far fewer shells than a plain one. */
    @GameTest(template = "empty5", batch = "shellless_drops")
    public static void aCrackedShulkerSeldomDropsItsShell(GameTestHelper h) {
        var level = h.getLevel();
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 0, z), net.minecraft.world.level.block.Blocks.END_STONE);
        var p = h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        int kills = 200, cracked = 0, plain = 0;
        for (int i = 0; i < kills * 2; i++) {
            boolean crack = i % 2 == 0;
            var shulker = h.spawn(EntityType.SHULKER, new BlockPos(2, 1, 2));
            if (crack) io.github.rowena151.endoverhaul.shellless.CrackedShells.crack(shulker);
            shulker.setLastHurtByPlayer(p);
            // The whole of vanilla's death: the loot table, then the drops event every mod listens to.
            shulker.die(level.damageSources().playerAttack(p));
            int shells = takeShells(level, shulker);
            if (crack) cracked += shells;
            else plain += shells;
            shulker.discard();
        }
        // An eighth of 200 against vanilla's half, give or take five standard deviations.
        h.assertTrue(cracked >= 2 && cracked <= 49, kills + " cracked shulkers dropped " + cracked + " Shulker Shells");
        h.assertTrue(plain >= 64, kills + " plain shulkers dropped " + plain + " Shulker Shells");
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "shellless", timeoutTicks = 120)
    public static void aBulletThatLosesItsLockFallsAway(GameTestHelper h) {
        // Two shulkers and two pigs, side by side: one bullet keeps its lock, one loses it.
        var keeper = h.spawn(net.minecraft.world.entity.EntityType.SHULKER, new BlockPos(0, 1, 0));
        var loser = h.spawn(net.minecraft.world.entity.EntityType.SHULKER, new BlockPos(0, 1, 4));
        keeper.setNoAi(true);
        loser.setNoAi(true);
        var pigA = h.spawn(net.minecraft.world.entity.EntityType.PIG, new BlockPos(4, 1, 0));
        var pigB = h.spawn(net.minecraft.world.entity.EntityType.PIG, new BlockPos(4, 1, 4));
        pigA.setNoAi(true);
        pigB.setNoAi(true);
        var kept = new net.minecraft.world.entity.projectile.ShulkerBullet(h.getLevel(), keeper, pigA, net.minecraft.core.Direction.Axis.Y);
        var lost = new net.minecraft.world.entity.projectile.ShulkerBullet(h.getLevel(), loser, pigB, net.minecraft.core.Direction.Axis.Y);
        h.getLevel().addFreshEntity(kept);
        h.getLevel().addFreshEntity(lost);
        h.assertTrue(((io.github.rowena151.endoverhaul.mixin.ShulkerBulletAccessor) lost).endoverhaul$target() == pigB, "the bullet never locked on");
        double x0 = lost.getX(), z0 = lost.getZ();
        io.github.rowena151.endoverhaul.shellless.ShulkerAim.miss(lost, net.minecraft.util.RandomSource.create(7));
        h.assertTrue(lost.getDeltaMovement().horizontalDistanceSqr() > 0.01, "a lost bullet was not flung");
        double[] moved = {0};
        h.onEachTick(() -> {
            if (!lost.isRemoved()) moved[0] = Math.max(moved[0], Math.hypot(lost.getX() - x0, lost.getZ() - z0));
        });
        h.succeedWhen(() -> {
            h.assertTrue(pigA.hasEffect(net.minecraft.world.effect.MobEffects.LEVITATION), "the kept bullet hasn't hit its pig yet");
            h.assertTrue(((io.github.rowena151.endoverhaul.mixin.ShulkerBulletAccessor) lost).endoverhaul$target() == null, "the lost bullet locked on again");
            h.assertFalse(pigB.hasEffect(net.minecraft.world.effect.MobEffects.LEVITATION), "a lost bullet still found its pig");
            h.assertTrue(moved[0] > 0.5, "the lost bullet dropped where it was fired (moved " + moved[0] + ")");
            lost.discard();
            keeper.discard(); // left on the grid they would guard a neighbouring test's vault
            loser.discard();
        });
    }

    /** A flat strip of End Stone down the middle of the empty27 template, clear above. */
    private static void strip(GameTestHelper h) {
        for (int x = 0; x < 27; x++) for (int z = 10; z < 17; z++) h.setBlock(new BlockPos(x, 0, z), net.minecraft.world.level.block.Blocks.END_STONE);
    }

    /** Its steady pace, blocks a second, over the ground along the strip at navigation speed {@code modifier}. */
    private static void paceAt(GameTestHelper h, double modifier, java.util.function.DoubleConsumer check) {
        strip(h);
        var body = h.spawn(ModShellless.SHELLLESS.get(), new BlockPos(2, 1, 13));
        body.setPersistenceRequired();
        body.goalSelector.removeAllGoals(g -> true);
        body.targetSelector.removeAllGoals(g -> true);
        var to = h.absoluteVec(new net.minecraft.world.phys.Vec3(24.5, 1, 13.5));
        h.runAfterDelay(5, () -> body.getNavigation().moveTo(to.x, to.y, to.z, modifier));
        double[] x0 = {0};
        h.runAfterDelay(20, () -> x0[0] = body.position().distanceTo(to));
        h.runAfterDelay(50, () -> {
            double pace = (x0[0] - body.position().distanceTo(to)) / 30 * 20;
            EndOverhaul.LOGGER.info("Shellless Shulker pace at {}: {} blocks/s", modifier, pace);
            body.discard();
            check.accept(pace);
            h.succeed();
        });
    }

    /** Rowen 2026-12-22: too fast. It wanders at a crawl, well under half a player's walk. */
    @GameTest(template = "empty27", batch = "shellless_pace", timeoutTicks = 100)
    public static void aShelllessShulkerWandersSlowly(GameTestHelper h) {
        paceAt(h, 0.9, pace -> h.assertTrue(pace > 1.0 && pace < 2.0, "it wanders at " + pace + " blocks/s"));
    }

    @GameTest(template = "empty27", batch = "shellless_pace", timeoutTicks = 100)
    public static void aShelllessShulkerChasesSlowerThanAWalk(GameTestHelper h) {
        paceAt(h, 1.25, pace -> h.assertTrue(pace > 2.5 && pace < 3.5, "it chases at " + pace + " blocks/s"));
    }

    /** With its leaps counted too: prey that walks off at a player's pace from just out of its bite gets away unbitten. */
    @GameTest(template = "empty27", batch = "shellless_pace", timeoutTicks = 140)
    public static void walkingPreyGetsAwayFromAShelllessShulker(GameTestHelper h) {
        strip(h);
        var body = h.spawn(ModShellless.SHELLLESS.get(), new BlockPos(1, 1, 13));
        body.setPersistenceRequired();
        var prey = h.spawn(EntityType.PIG, new BlockPos(4, 1, 13));
        prey.setNoAi(true);
        var start = prey.position();
        var dir = h.absoluteVec(new net.minecraft.world.phys.Vec3(1, 0, 0)).subtract(h.absoluteVec(net.minecraft.world.phys.Vec3.ZERO));
        double gap = body.distanceTo(prey);
        int[] t = {0};
        h.onEachTick(() -> {
            if (t[0] >= 90) return;
            body.setTarget(prey);
            t[0]++;
            prey.setPos(start.add(dir.scale(PLAYER_WALK / 20 * t[0])));
        });
        h.runAfterDelay(92, () -> {
            double now = body.distanceTo(prey);
            var bitten = prey.getLastHurtByMob();
            EndOverhaul.LOGGER.info("Shellless Shulker chasing walking prey: gap {} then {}, bitten {}", gap, now, bitten != null);
            body.discard();
            prey.discard();
            h.assertTrue(bitten == null, "it bit prey walking away from it");
            h.assertTrue(now > gap + 2, "walking prey gained only " + (now - gap) + " blocks on it");
            h.succeed();
        });
    }
}
