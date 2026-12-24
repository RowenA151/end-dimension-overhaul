package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.WellHeartBlockEntity;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.peeled.Peeled;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import io.github.rowena151.endoverhaul.registry.ModPeeled;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class PeeledGameTests {
    private static final BlockPos HEART = new BlockPos(2, 1, 2);

    @SuppressWarnings("removal")
    private static ServerPlayer player(GameTestHelper h) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        Vec3 at = h.absoluteVec(new Vec3(0.5, 1, 0.5));
        p.moveTo(at.x, at.y, at.z, 0, 0);
        return p;
    }

    private static WellHeartBlockEntity well(GameTestHelper h) {
        for (int x = -1; x <= 1; x++)
            for (int z = -1; z <= 1; z++) if (x != 0 || z != 0) h.setBlock(HEART.offset(x, 0, z), ModFirst.VOID_WELL.get());
        h.setBlock(HEART, ModFirst.WELL_HEART.get());
        return (WellHeartBlockEntity) h.getBlockEntity(HEART);
    }

    private static Peeled peeled(GameTestHelper h, BlockPos at) {
        Peeled p = h.spawn(ModPeeled.PEELED.get(), at);
        p.setPersistenceRequired();
        return p;
    }

    @GameTest(template = "empty5", batch = "peeled")
    public static void thePeeledHasNoEndermanStareGoalAndCanBeLeashed(GameTestHelper h) {
        Peeled p = peeled(h, new BlockPos(1, 1, 1));
        h.assertTrue(p.targetSelector.getAvailableGoals().stream().noneMatch(g -> g.getGoal().getClass().getName().contains("LookForPlayer")),
                "the Peeled hunts players at a glance like an Enderman");
        h.assertTrue(p.canBeLeashed(), "a Peeled can't be leashed");
        p.discard();
        h.succeed();
    }

    /** A Peeled at (2, 1, 4) facing a survival player at (2, 1, 0) who looks it in the eye. */
    @SuppressWarnings("removal")
    private static ServerPlayer starer(GameTestHelper h, Peeled p) {
        ServerPlayer pl = h.makeMockServerPlayerInLevel();
        pl.setGameMode(GameType.SURVIVAL);
        Vec3 at = h.absoluteVec(new Vec3(2.5, 1, 0.5));
        pl.teleportTo(at.x, at.y, at.z);
        pl.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, p.getEyePosition());
        pl.setYHeadRot(pl.getYRot());
        // A mock player gets no ticks of its own from a client: run its stare tracking on the level's clock.
        h.onEachTick(() -> io.github.rowena151.endoverhaul.domain.EndermanCalm.track(pl, h.getLevel().getGameTime()));
        return pl;
    }

    @GameTest(template = "empty5", batch = "peeled", timeoutTicks = 300)
    public static void aHeldStareMakesThePeeledLookBackThenAttack(GameTestHelper h) {
        Peeled p = peeled(h, new BlockPos(2, 1, 4));
        p.setNoAi(true); // its stare check still runs; it just doesn't stroll out of the gaze
        ServerPlayer pl = starer(h, p);
        h.runAfterDelay(EndOverhaulConfig.peeledStareTicks() / 2, () -> {
            h.assertFalse(p.isLookingBack() || p.getTarget() != null, "half a stare was noticed");
        });
        long[] noticed = {-1};
        h.onEachTick(() -> {
            if (noticed[0] < 0 && p.isLookingBack()) {
                noticed[0] = h.getLevel().getGameTime();
                h.assertTrue(p.getTarget() == null, "it attacked without looking back first");
            }
        });
        h.runAfterDelay(EndOverhaulConfig.peeledStareTicks() + EndOverhaulConfig.peeledLookBackTicks() + 19, () -> {
            h.assertTrue(noticed[0] >= 0, "a held stare was never noticed");
            h.assertTrue(p.getTarget() == pl, "the Peeled looked back but did not attack");
            h.assertTrue(h.getLevel().getGameTime() - noticed[0] >= EndOverhaulConfig.peeledLookBackTicks() - 1, "it attacked before the look back ended");
        });
        // ...and lets go of a target it can no longer attack (here: gone creative), so it can be leashed again.
        h.runAfterDelay(EndOverhaulConfig.peeledStareTicks() + EndOverhaulConfig.peeledLookBackTicks() + 20, () -> {
            h.assertTrue(p.getTarget() == pl, "the Peeled never attacked the starer");
            pl.setGameMode(GameType.CREATIVE);
            h.runAfterDelay(3, () -> {
                h.assertTrue(p.getTarget() == null && p.canBeLeashed(), "the Peeled kept hunting a player it can't attack");
                p.discard();
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty5", batch = "peeled", timeoutTicks = 300)
    public static void aCarvedPumpkinHidesTheStareFromThePeeled(GameTestHelper h) {
        Peeled p = peeled(h, new BlockPos(2, 1, 4));
        p.setNoAi(true);
        ServerPlayer pl = starer(h, p);
        pl.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.CARVED_PUMPKIN));
        h.runAfterDelay(EndOverhaulConfig.peeledStareTicks() + EndOverhaulConfig.peeledLookBackTicks() + 20, () -> {
            h.assertFalse(p.isLookingBack() || p.getTarget() != null, "the Peeled saw a stare through a carved pumpkin");
            p.discard();
            h.succeed();
        });
    }

    @GameTest(template = "empty5", batch = "peeled")
    public static void anOverworldEndermanSpawnCanBeAPeeledInstead(GameTestHelper h) {
        h.assertTrue(h.getLevel().dimension() == net.minecraft.world.level.Level.OVERWORLD, "game tests no longer run in the Overworld");
        Vec3 at = h.absoluteVec(new Vec3(2.5, 1, 2.5));
        Peeled p = io.github.rowena151.endoverhaul.peeled.PeeledSpawner.replace(h.getLevel(), at.x, at.y, at.z, 90F);
        h.assertTrue(p != null && p.isAlive() && p.position().distanceTo(at) < 0.01, "no Peeled stood where the Enderman would have");
        h.assertTrue(p.removeWhenFarAway(1.0E6), "an Overworld Peeled never despawns");
        p.discard();
        h.succeed();
    }

    // Alone in its batch: moved out of range, it would be near the other tests' wells.
    @GameTest(template = "empty5", batch = "peeled_alone")
    public static void aLeashedPeeledStepsIntoAVillageWellAndFillsIt(GameTestHelper h) {
        WellHeartBlockEntity heart = well(h);
        heart.settle(h.getLevel());
        TestChunks.force(h, 16); // the census puts First up to 8 out, past the structure's own chunks
        heart.count(h.getLevel());
        h.assertTrue(!heart.first(h.getLevel()).isEmpty(), "the test well has no First");
        h.assertTrue(heart.drain(h.getLevel()) && !heart.full(), "could not empty the well first");
        ServerPlayer pl = player(h);
        // Leashed but out of range (wellRange 3 from the nearest well block): nothing yet.
        Peeled p = peeled(h, new BlockPos(2, 1, 2));
        p.setNoAi(true);
        var away = h.absoluteVec(new Vec3(2.5, 1, 2.5)).add(EndOverhaulConfig.peeledWellRange() + 3, 0, 0);
        p.moveTo(away.x, away.y, away.z);
        pl.moveTo(away.x + 1, away.y, away.z); // the holder beside it, so the lead doesn't pull it toward the well
        p.setLeashedTo(pl, true);
        h.runAfterDelay(20, () -> {
            h.assertFalse(p.isRemoved(), "the Peeled stepped in from out of range");
            var near = h.absoluteVec(new Vec3(4.5, 1, 4.5));
            p.moveTo(near.x, near.y, near.z);
            pl.moveTo(near.x + 1, near.y, near.z);
            h.succeedWhen(() -> {
                h.assertTrue(p.isRemoved(), "the Peeled did not step in");
                h.assertTrue(heart.supercharged(h.getLevel().getGameTime()) && heart.full(), "the well is not supercharged and full");
                heart.first(h.getLevel()).forEach(net.minecraft.world.entity.Entity::discard);
            });
        });
    }

    @GameTest(template = "empty5", batch = "peeled")
    public static void aWellWithoutAVillageTakesNoPeeled(GameTestHelper h) {
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) h.setBlock(HEART.offset(x, 0, z), ModFirst.VOID_WELL.get());
        ServerPlayer pl = player(h);
        Peeled p = peeled(h, new BlockPos(4, 1, 4));
        p.setLeashedTo(pl, true);
        h.runAfterDelay(30, () -> {
            h.assertFalse(p.isRemoved(), "a Peeled stepped into a well with no Heart");
            p.discard();
            h.succeed();
        });
    }

    @GameTest(template = "empty5", batch = "peeled")
    public static void aLeashedPeeledNeverDespawnsAndDoesNotTeleport(GameTestHelper h) {
        ServerPlayer pl = player(h);
        Peeled p = h.spawn(ModPeeled.PEELED.get(), new BlockPos(1, 1, 1));
        h.assertTrue(p.removeWhenFarAway(1.0E6) != io.github.rowena151.endoverhaul.entity.InSight.lately(p), "a wild Peeled should despawn like a mob");
        p.setLeashedTo(pl, true);
        h.assertFalse(p.removeWhenFarAway(1.0E6), "a leashed Peeled can despawn");
        BlockPos before = p.blockPosition();
        p.hurt(h.getLevel().damageSources().drown(), 1);
        h.assertTrue(p.blockPosition().equals(before), "the Peeled teleported when hurt");
        p.discard();
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "peeled")
    public static void anUnleashedPeeledLeavesTheWellAlone(GameTestHelper h) {
        WellHeartBlockEntity heart = well(h);
        Peeled p = peeled(h, new BlockPos(4, 1, 4));
        p.setNoAi(true);
        h.runAfterDelay(30, () -> {
            h.assertFalse(p.isRemoved() || heart.supercharged(h.getLevel().getGameTime()), "an unleashed Peeled supercharged the well");
            p.discard();
            h.succeed();
        });
    }

    @GameTest(template = "empty5", batch = "peeled")
    public static void aSuperchargedWellOverflowsThenEmpties(GameTestHelper h) {
        WellHeartBlockEntity heart = well(h);
        long now = h.getLevel().getGameTime();
        heart.bottleAnswered(now);
        h.assertTrue(heart.bottleCooling(now), "the bottle cooldown is not running");
        heart.supercharge(h.getLevel());
        h.assertFalse(heart.bottleCooling(now), "a supercharged well still refuses Bottles o' Enchanting");
        // An answered Bottle o' Enchanting comes out of the overflow.
        heart.bottleAnswered(now);
        h.assertTrue(heart.overflow() == EndOverhaulConfig.peeledOverflowBottles() - 1, "an answered bottle did not use the overflow");
        heart.supercharge(h.getLevel());
        int n = EndOverhaulConfig.peeledOverflowBottles();
        for (int i = 0; i < n; i++) {
            h.assertTrue(heart.drain(h.getLevel()) && heart.full(), "bottle " + (i + 1) + " of the overflow emptied the well");
        }
        h.assertTrue(heart.drains() == 0, "overflow bottles counted as drainings: " + heart.drains());
        h.assertTrue(heart.drain(h.getLevel()) && !heart.full(), "the well kept overflowing past its " + n + " bottles");
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "peeled")
    public static void superchargeEndsWithItsWindow(GameTestHelper h) {
        WellHeartBlockEntity heart = well(h);
        long now = h.getLevel().getGameTime();
        heart.supercharge(h.getLevel());
        h.assertTrue(heart.supercharged(now), "not supercharged");
        h.assertFalse(heart.supercharged(now + EndOverhaulConfig.peeledSuperchargeTicks()), "the supercharge never ends");
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "peeled")
    public static void anArrowHitsAPeeled(GameTestHelper h) {
        Peeled p = peeled(h, new BlockPos(2, 1, 2));
        p.setNoAi(true);
        float full = p.getHealth();
        var arrow = new net.minecraft.world.entity.projectile.Arrow(h.getLevel(), p.getX(), p.getY() + 4, p.getZ(), new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ARROW), null);
        boolean hit = p.hurt(h.getLevel().damageSources().arrow(arrow, null), 4.0F);
        h.assertTrue(hit && p.getHealth() < full, "the arrow did not hurt the Peeled (hit " + hit + ", health " + p.getHealth() + ")");
        arrow.discard();
        p.discard();
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "peeled")
    public static void aSplashPotionHitsAPeeled(GameTestHelper h) {
        Peeled p = peeled(h, new BlockPos(2, 1, 2));
        p.setNoAi(true);
        float full = p.getHealth();
        var potion = new net.minecraft.world.entity.projectile.ThrownPotion(h.getLevel(), p.getX(), p.getY() + 4, p.getZ());
        boolean hit = p.hurt(h.getLevel().damageSources().indirectMagic(potion, null), 6.0F);
        h.assertTrue(hit && p.getHealth() < full, "a splash potion did not hurt the Peeled (hit " + hit + ", health " + p.getHealth() + ")");
        potion.discard();
        p.discard();
        h.succeed();
    }

    // ---- docs/19: a Peeled led into a Void Well becomes a First ----

    /** A village well with its First counted (the census spreads them up to 8 out, past the structure's chunks). */
    private static WellHeartBlockEntity village(GameTestHelper h) {
        WellHeartBlockEntity heart = well(h);
        heart.settle(h.getLevel());
        TestChunks.force(h, 16);
        heart.count(h.getLevel());
        h.assertTrue(!heart.first(h.getLevel()).isEmpty(), "the test well has no First");
        return heart;
    }

    private static void clear(GameTestHelper h, WellHeartBlockEntity heart) {
        heart.first(h.getLevel()).forEach(net.minecraft.world.entity.Entity::discard);
    }

    @GameTest(template = "empty5", batch = "peeled_first", timeoutTicks = 400)
    public static void aPeeledInAVillageWellComesOutAFirstThatJoinsIt(GameTestHelper h) {
        WellHeartBlockEntity heart = village(h);
        var level = h.getLevel();
        java.util.Set<java.util.UUID> before = new java.util.HashSet<>(heart.members());
        int pop = heart.population();
        Peeled p = peeled(h, new BlockPos(4, 1, 4));
        h.assertTrue(p.stepIn(level, h.absolutePos(HEART)) == heart && p.isRemoved(), "the Peeled did not step in");
        h.assertTrue(heart.supercharged(level.getGameTime()), "the well did not supercharge");
        h.assertTrue(heart.pendingFirst() == 1, "no First is coming: " + heart.pendingFirst());
        h.assertTrue(heart.first(level).size() == before.size(), "a First came out at once, not a moment later");
        h.succeedWhen(() -> {
            var fresh = heart.first(level).stream().filter(f -> !before.contains(f.getUUID())).toList();
            h.assertTrue(fresh.size() == 1, "no First stepped out of the well (" + fresh.size() + ")");
            var f = fresh.get(0);
            h.assertTrue(h.absolutePos(HEART).equals(f.well()), "the First does not keep to the well");
            h.assertTrue(f.role() != io.github.rowena151.endoverhaul.first.FirstRole.NONE, "the new First has no role");
            h.assertTrue(f.role() != io.github.rowena151.endoverhaul.first.FirstRole.ELDER, "the new First is an Elder");
            h.assertTrue(heart.population() == pop + 1, "the village did not grow by one: " + pop + " -> " + heart.population());
            h.assertTrue(!f.removeWhenFarAway(1.0E6) && f.isPersistenceRequired(), "the new First can despawn");
            clear(h, heart);
        });
    }

    @GameTest(template = "empty5", batch = "peeled_first", timeoutTicks = 400)
    public static void peeledFirstNeverBecomeElderAndStopAtTheVillageCap(GameTestHelper h) {
        WellHeartBlockEntity heart = village(h);
        var level = h.getLevel();
        int cap = EndOverhaulConfig.peeledVillageCap();
        h.assertTrue(heart.headcount(level) < cap, "the village starts at its ceiling");
        // Up to the ceiling, one Peeled at a time (stepped out at once here); the village is big enough for an Elder by the end.
        int guard = 0;
        while (heart.headcount(level) < cap && guard++ < 32) {
            h.assertTrue(heart.peeledSteppedIn(level), "a village under its ceiling took no First");
            var f = heart.stepOut(level);
            h.assertTrue(f != null, "no First stepped out under the ceiling");
            h.assertTrue(f.role() != io.github.rowena151.endoverhaul.first.FirstRole.ELDER, "a First from a Peeled became the Elder");
        }
        h.assertTrue(heart.first(level).size() == cap && heart.population() == cap, "the village is not at its ceiling of " + cap
                + ": " + heart.first(level).size() + " First, population " + heart.population());
        // At the ceiling: the Peeled still steps in and the well still supercharges, but nothing comes out.
        h.assertTrue(heart.drain(level) && !heart.full(), "could not empty the well first");
        Peeled p = peeled(h, new BlockPos(4, 1, 4));
        h.assertTrue(p.stepIn(level, h.absolutePos(HEART)) == heart && p.isRemoved(), "a Peeled did not step into a full village's well");
        h.assertTrue(heart.supercharged(level.getGameTime()) && heart.full(), "a full village's well did not supercharge");
        h.assertTrue(heart.pendingFirst() == 0, "a First is coming past the ceiling");
        h.runAfterDelay(EndOverhaulConfig.peeledStepOutTicks() + 40, () -> {
            h.assertTrue(heart.first(level).size() == cap && heart.population() == cap, "a First came out past the ceiling: " + heart.first(level).size());
            clear(h, heart);
            h.succeed();
        });
    }

    @GameTest(template = "empty5", batch = "peeled_first", timeoutTicks = 200)
    public static void anEmptiedVillageTakesNoPeeledAndStaysEmpty(GameTestHelper h) {
        WellHeartBlockEntity heart = village(h);
        var level = h.getLevel();
        clear(h, heart);
        heart.count(level); // they are gone for good: the village is empty
        h.assertTrue(heart.first(level).isEmpty() && heart.population() == 0, "the village is not empty: " + heart.population());
        h.assertTrue(heart.drain(level) && !heart.full(), "could not empty the well first");
        Peeled p = peeled(h, new BlockPos(4, 1, 4));
        h.assertTrue(p.stepIn(level, h.absolutePos(HEART)) == null && !p.isRemoved(), "a Peeled stepped into an empty village's well");
        h.runAfterDelay(EndOverhaulConfig.peeledStepOutTicks() + 40, () -> {
            h.assertTrue(heart.first(level).isEmpty() && heart.population() == 0 && heart.pendingFirst() == 0, "an empty village gained a First");
            h.assertFalse(heart.supercharged(level.getGameTime()), "an empty village's well supercharged");
            p.discard();
            h.succeed();
        });
    }
}
