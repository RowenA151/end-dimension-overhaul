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
        k.setCrew(0); // or they run off into other tests
        h.assertTrue(k.getMaxHealth() == io.github.rowena151.endoverhaul.config.EndOverhaulConfig.keeperHealth(), "health " + k.getMaxHealth());
        k.kill();
        h.succeedWhen(() -> h.assertItemEntityPresent(ModItems.TRIAL_KEY.get(), new BlockPos(2, 1, 2), 4.0));
    }

    /** A Keeper awake and rested on a stone floor, and a pig that never moves of itself {@code away} blocks down the hall. */
    private static Pig hall(GameTestHelper h, ThresholdKeeper k, double away) {
        for (int x = 0; x < 27; x++) for (int z = 0; z < 27; z++) h.setBlock(new BlockPos(x, 0, z), net.minecraft.world.level.block.Blocks.END_STONE);
        k.awaken();
        k.setCooldowns(10000, 10000, 10000);
        Pig pig = h.spawn(EntityType.PIG, new BlockPos(13, 1, 4));
        pig.moveTo(k.getX(), k.getY(), k.getZ() + away);
        pig.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000);
        pig.setHealth(1000);
        pig.setNoAi(true);
        k.setTarget(pig);
        return pig;
    }

    private static void pull(GameTestHelper h, boolean aside) {
        ThresholdKeeper k = h.spawn(ModEntities.THRESHOLD_KEEPER.get(), new BlockPos(13, 1, 4));
        k.setCrew(0); // or they run off into other tests
        Pig pig = hall(h, k, 10);
        int[] wound = {0};
        boolean[] hauled = {false};
        int all = io.github.rowena151.endoverhaul.config.KeeperCombatConfig.pullWindup(), lock = io.github.rowena151.endoverhaul.config.KeeperCombatConfig.pullLock();
        h.onEachTick(() -> {
            if (k.isWindingUp()) {
                wound[0]++;
                h.assertFalse(hauled[0], "it hauled before its wind-up was over");
                if (aside && wound[0] == all - lock + 3) pig.moveTo(pig.getX() + 2.5, pig.getY(), pig.getZ()); // once the lane is laid
            }
            double v = pig.getDeltaMovement().horizontalDistance();
            h.assertTrue(v < io.github.rowena151.endoverhaul.config.KeeperCombatConfig.pullStrength() + 0.1, "it hauled twice: " + v);
            if (v > 0.5) hauled[0] = true;
        });
        h.succeedWhen(() -> {
            h.assertTrue(wound[0] >= all - 1 && !k.isWindingUp(), "its pull wound up for " + wound[0] + " ticks");
            h.assertTrue(hauled[0] != aside, aside ? "it hauled in someone who had stepped out of the lane" : "the chain caught nobody");
        });
    }

    @GameTest(template = "empty27", batch = "keeper_fight", timeoutTicks = 300)
    public static void theChainHaulsInWhoeverStaysInItsLane(GameTestHelper h) {
        pull(h, false);
    }

    @GameTest(template = "empty27", batch = "keeper_fight", timeoutTicks = 300)
    public static void aStepAsideSlipsTheChain(GameTestHelper h) {
        pull(h, true);
    }

    /** A pull cut short by its phase change never lands, whichever tick it is cut on. */
    @GameTest(template = "empty27", batch = "keeper_fight", timeoutTicks = 300)
    public static void aPullCutShortNeverLands(GameTestHelper h) {
        ThresholdKeeper k = h.spawn(ModEntities.THRESHOLD_KEEPER.get(), new BlockPos(13, 1, 4));
        k.setCrew(0); // or they run off into other tests
        Pig pig = hall(h, k, 10);
        k.setCooldowns(10000, 10000, 10000);
        int[] wound = {0}, cut = {0};
        h.onEachTick(() -> {
            if (cut[0] > 0) cut[0]++;
            else if (k.isWindingUp() && ++wound[0] == 5) {
                k.setHealth(k.getMaxHealth() * 0.61F);
                k.hurt(h.getLevel().damageSources().generic(), k.getMaxHealth() * 0.1F);
                h.assertFalse(k.isWindingUp(), "its phase change left it winding up");
                cut[0] = 1;
            }
            h.assertTrue(pig.getDeltaMovement().horizontalDistance() < 0.3, "a pull cut short still hauled");
        });
        h.succeedWhen(() -> h.assertTrue(cut[0] > 15, "it was never cut short"));
    }

    private static int chains(GameTestHelper h) {
        return h.getEntities(io.github.rowena151.endoverhaul.registry.ModChains.CHAIN_SHOT.get()).size();
    }

    /** The chain that is thrown is a real one: it is out before the haul, and gone soon after, whether it hauled or the Keeper is no more. */
    private static void thrown(GameTestHelper h, java.util.function.Consumer<ThresholdKeeper> midThrow) {
        ThresholdKeeper k = h.spawn(ModEntities.THRESHOLD_KEEPER.get(), new BlockPos(13, 1, 4));
        k.setCrew(0); // or they run off into other tests
        hall(h, k, 10);
        int[] out = {0}, since = {0};
        h.onEachTick(() -> {
            if (since[0] == 0 && chains(h) == 1 && ++out[0] == 3) midThrow.accept(k);
            if (out[0] >= 3) since[0]++;
        });
        h.succeedWhen(() -> {
            h.assertTrue(since[0] > 25, "no chain was thrown");
            h.assertTrue(chains(h) == 0, "a chain was left hanging");
            h.assertFalse(!k.isRemoved() && k.chainThrown(), "its hand is still empty");
        });
    }

    @GameTest(template = "empty27", batch = "keeper_chain_haul", timeoutTicks = 300)
    public static void theThrownChainComesHome(GameTestHelper h) {
        thrown(h, k -> k.setCooldowns(10000, 10000, 10000));
    }

    @GameTest(template = "empty27", batch = "keeper_chain_death", timeoutTicks = 300)
    public static void aDeadKeepersChainFalls(GameTestHelper h) {
        thrown(h, ThresholdKeeper::kill);
    }

    @GameTest(template = "empty27", batch = "keeper_chain_gone", timeoutTicks = 300)
    public static void aKeeperTakenAwayLeavesNoChain(GameTestHelper h) {
        thrown(h, k -> {
            k.discard();
            h.assertTrue(k.isRemoved(), "still there");
        });
    }

    /** Whoever is well over the chain, as over the hall's ledges, is not on it. */
    @GameTest(template = "empty27", batch = "keeper_chain_over", timeoutTicks = 300)
    public static void theChainMissesOneFarOverIt(GameTestHelper h) {
        ThresholdKeeper k = h.spawn(ModEntities.THRESHOLD_KEEPER.get(), new BlockPos(13, 1, 4));
        k.setCrew(0); // or they run off into other tests
        Pig pig = hall(h, k, 10);
        int[] after = {0};
        h.onEachTick(() -> {
            if (chains(h) == 1 && after[0]++ == 0) pig.moveTo(pig.getX(), pig.getY() + 2.5, pig.getZ());
            else if (after[0] > 0) after[0]++;
            h.assertTrue(pig.getDeltaMovement().horizontalDistance() < 0.3, "it hauled in someone far over the chain");
        });
        h.succeedWhen(() -> h.assertTrue(after[0] > 20, "no chain was thrown"));
    }

    @GameTest(template = "empty27", batch = "keeper_fight", timeoutTicks = 300)
    public static void itsFistIsDrawnBackBeforeItLands(GameTestHelper h) {
        ThresholdKeeper k = h.spawn(ModEntities.THRESHOLD_KEEPER.get(), new BlockPos(13, 1, 4));
        k.setCrew(0); // or they run off into other tests
        Pig pig = hall(h, k, 2);
        int[] drawn = {0};
        h.onEachTick(() -> {
            if (k.isPunching()) drawn[0]++;
        });
        h.succeedWhen(() -> {
            h.assertTrue(pig.getHealth() < 1000, "its blow never landed");
            h.assertTrue(drawn[0] >= io.github.rowena151.endoverhaul.config.KeeperCombatConfig.punchWindup() - 1, "it hit after " + drawn[0] + " ticks");
        });
    }

    /** After its sweep it is open: it neither walks nor strikes until its Eye shuts. */
    @GameTest(template = "empty27", batch = "keeper_fight", timeoutTicks = 300)
    public static void openItStandsAndTakesIt(GameTestHelper h) {
        ThresholdKeeper k = h.spawn(ModEntities.THRESHOLD_KEEPER.get(), new BlockPos(13, 1, 4));
        k.setCrew(0); // or they run off into other tests
        Pig pig = hall(h, k, 2);
        k.setCooldowns(0, 10000, 10000);
        int[] open = {0};
        float[] health = {0};
        net.minecraft.world.phys.Vec3[] at = {null};
        h.onEachTick(() -> {
            if (!k.isVulnerable()) return;
            if (open[0]++ == 0) {
                pig.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
                pig.moveTo(k.getX(), k.getY(), k.getZ() + 2);
                health[0] = pig.getHealth();
            }
            if (open[0] == 10) at[0] = k.position(); // it has come to a stop
            h.assertFalse(k.isPunching() || k.isWindingUp(), "open, it began an attack");
            h.assertTrue(pig.getHealth() >= health[0], "open, it hurt its target");
            if (at[0] != null) h.assertTrue(k.position().distanceTo(at[0]) < 0.2, "open, it walked off");
        });
        h.succeedWhen(() -> h.assertTrue(open[0] >= 50 && !k.isVulnerable(), "open for " + open[0] + " ticks"));
    }

    /** Asleep it lies under the floor, so one from an egg or a command gets up by itself; one in its hall waits for a player. */
    @GameTest(template = "empty5", timeoutTicks = 60)
    public static void onePutDownByHandGetsUp(GameTestHelper h) {
        ThresholdKeeper egg = ModEntities.THRESHOLD_KEEPER.get().spawn(h.getLevel(), h.absolutePos(new BlockPos(1, 1, 1)), net.minecraft.world.entity.MobSpawnType.SPAWN_EGG);
        ThresholdKeeper hall = ModEntities.THRESHOLD_KEEPER.get().spawn(h.getLevel(), h.absolutePos(new BlockPos(3, 1, 3)), net.minecraft.world.entity.MobSpawnType.STRUCTURE);
        BlockPos by = h.absolutePos(new BlockPos(1, 1, 3));
        h.getLevel().getServer().getCommands().performPrefixedCommand(h.getLevel().getServer().createCommandSourceStack().withLevel(h.getLevel()).withSuppressedOutput(),
                "summon endoverhaul:threshold_keeper " + by.getX() + " " + by.getY() + " " + by.getZ() + " {Tags:[\"byhand\"],Crew:0}");
        ThresholdKeeper named = h.getEntities(ModEntities.THRESHOLD_KEEPER.get()).stream().filter(k -> k.getTags().contains("byhand")).findFirst().orElseThrow();
        egg.setCrew(0); // or they run off into other tests
        h.runAfterDelay(30, () -> {
            h.assertTrue(egg.syncedPhase() == ThresholdKeeper.GUARD, "the one from an egg still lies under the floor");
            h.assertTrue(hall.syncedPhase() == ThresholdKeeper.DORMANT, "the one in its hall got up with nobody there");
            h.assertTrue(named.syncedPhase() == ThresholdKeeper.GUARD, "the one summoned with data still lies under the floor");
            egg.discard();
            named.discard();
            hall.discard();
            h.succeed();
        });
    }

    @GameTest(template = "empty5", timeoutTicks = 200)
    public static void sweepHitsAndExposes(GameTestHelper h) {
        ThresholdKeeper k = h.spawn(ModEntities.THRESHOLD_KEEPER.get(), new BlockPos(2, 1, 2));
        k.setCrew(0); // or they run off into other tests
        k.awaken();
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

    @GameTest(template = "empty5", timeoutTicks = 100)
    @SuppressWarnings("deprecation")
    public static void bossBarOnlyForPlayersInTheFight(GameTestHelper h) {
        ThresholdKeeper k = h.spawn(ModEntities.THRESHOLD_KEEPER.get(), new BlockPos(2, 1, 2));
        k.setCrew(0); // or they run off into other tests
        k.setNoAi(true);
        k.awaken();
        var near = h.makeMockServerPlayerInLevel();
        near.moveTo(h.absoluteVec(new net.minecraft.world.phys.Vec3(4.5, 1, 2.5)));
        var far = h.makeMockServerPlayerInLevel();
        far.moveTo(h.absoluteVec(new net.minecraft.world.phys.Vec3(2.5, 1, 60.5)));
        var watcher = h.makeMockServerPlayerInLevel();
        watcher.moveTo(h.absoluteVec(new net.minecraft.world.phys.Vec3(0.5, 1, 2.5)));
        // Only an attacker sees the bar (Rowen, 2026-12-17): near and far strike it, the watcher beside it never does.
        k.hurt(k.damageSources().playerAttack(near), 1.0F);
        k.hurt(k.damageSources().playerAttack(far), 1.0F);
        h.runAfterDelay(io.github.rowena151.endoverhaul.config.EndOverhaulConfig.keeperAwakenTicks() + 15, () -> {
            h.assertTrue(k.bossBarViewers().contains(near), "an attacker beside the Keeper has no bar");
            h.assertFalse(k.bossBarViewers().contains(far), "an attacker 58 blocks away sees the bar");
            h.assertFalse(k.bossBarViewers().contains(watcher), "a player who never struck it sees the bar");
            h.getLevel().getServer().getPlayerList().remove(near);
            h.getLevel().getServer().getPlayerList().remove(far);
            h.getLevel().getServer().getPlayerList().remove(watcher);
            h.succeed();
        });
    }

    private static ThresholdKeeper awake(GameTestHelper h, BlockPos at) {
        ThresholdKeeper k = h.spawn(ModEntities.THRESHOLD_KEEPER.get(), at);
        k.setCrew(0); // or they run off into other tests
        k.awaken();
        return k;
    }

    /** Push the Keeper past a phase threshold the way a fight would: set health just above it, then land a blow. */
    private static void bringTo(ThresholdKeeper k, double fraction) {
        k.setHealth((float) (k.getMaxHealth() * fraction) + 0.5F);
        k.invulnerableTime = 0;
        k.hurt(k.damageSources().generic(), 5.0F);
    }

    @GameTest(template = "empty5", timeoutTicks = 100)
    @SuppressWarnings("deprecation")
    public static void dormantUntilAPlayerComesCloseOrStrikes(GameTestHelper h) {
        ThresholdKeeper k = h.spawn(ModEntities.THRESHOLD_KEEPER.get(), new BlockPos(2, 1, 2));
        k.setCrew(0); // or they run off into other tests
        ThresholdKeeper k2 = h.spawn(ModEntities.THRESHOLD_KEEPER.get(), new BlockPos(0, 1, 4));
        k2.setCrew(0); // or they run off into other tests
        Pig pig = h.spawn(EntityType.PIG, new BlockPos(3, 1, 2));
        var near = h.makeMockServerPlayerInLevel();
        near.moveTo(h.absoluteVec(new net.minecraft.world.phys.Vec3(4.5, 1, 2.5)));
        k.hurt(k.damageSources().mobAttack(pig), 10.0F);
        k.setTarget(pig);
        h.runAfterDelay(15, () -> {
            h.assertTrue(k.phase() == ThresholdKeeper.DORMANT, "a pig woke it");
            h.assertTrue(k.bossBarViewers().isEmpty(), "a dormant Keeper shows its bar");
            k.setTarget(near); // a player walks up (the mock player counts as creative, so set the target by hand)
            float hp = k2.getHealth() / k2.getMaxHealth(); // a share: waking rescales its health for the survival players near (other tests' too)
            k2.hurt(k2.damageSources().playerAttack(survival(h)), 10.0F);
            h.assertTrue(k2.phase() == ThresholdKeeper.GUARD, "a player's blow did not wake it");
            h.assertTrue(Math.abs(k2.getHealth() / k2.getMaxHealth() - hp) < 1e-4, "the waking blow did damage");
        });
        h.runAfterDelay(20, () -> {
            h.assertTrue(k.phase() == ThresholdKeeper.GUARD, "a player 2 blocks away did not wake it");
            h.assertTrue(k.bossBarViewers().isEmpty(), "the bar shows while it is still rising");
        });
        int risen = 20 + io.github.rowena151.endoverhaul.config.EndOverhaulConfig.keeperAwakenTicks() + 12;
        h.runAfterDelay(risen, () -> {
            h.assertTrue(k.bossBarViewers().isEmpty(), "a player who only walked up sees the bar");
            k.invulnerableTime = 0;
            k.hurt(k.damageSources().playerAttack(near), 1.0F);
        });
        h.runAfterDelay(risen + 12, () -> {
            h.assertTrue(k.bossBarViewers().contains(near), "no bar once the player struck it");
            h.getLevel().getServer().getPlayerList().remove(near);
            h.succeed();
        });
    }

    /** A player that is not creative, to strike with. */
    private static net.minecraft.world.entity.player.Player survival(GameTestHelper h) {
        return net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(h.getLevel());
    }

    @GameTest(template = "empty5", timeoutTicks = 120)
    public static void threePhasesByHealth(GameTestHelper h) {
        ThresholdKeeper k = awake(h, new BlockPos(2, 1, 2));
        k.setNoAi(true);
        int wait = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.keeperAwakenTicks() + 2;
        h.runAfterDelay(wait, () -> {
            bringTo(k, io.github.rowena151.endoverhaul.config.EndOverhaulConfig.keeperPhase2());
            h.assertTrue(k.phase() == ThresholdKeeper.UNBOUND, "not unbound at " + k.getHealth());
        });
        h.runAfterDelay(wait + io.github.rowena151.endoverhaul.config.EndOverhaulConfig.keeperShiftTicks() + 2, () -> {
            double speed = k.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
            bringTo(k, io.github.rowena151.endoverhaul.config.EndOverhaulConfig.keeperPhase3());
            h.assertTrue(k.phase() == ThresholdKeeper.BARED, "eye not bared at " + k.getHealth());
            h.assertTrue(k.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED) > speed, "not faster");
            h.succeed();
        });
    }

    @GameTest(template = "empty5", timeoutTicks = 80)
    public static void projectilesGlanceOffUnlessExposed(GameTestHelper h) {
        ThresholdKeeper k = awake(h, new BlockPos(2, 1, 2));
        k.setNoAi(true);
        h.runAfterDelay(io.github.rowena151.endoverhaul.config.EndOverhaulConfig.keeperAwakenTicks() + 2, () -> {
            var arrow = new net.minecraft.world.entity.projectile.Arrow(h.getLevel(), 0, 0, 0, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ARROW), null);
            float a = k.getHealth();
            k.hurt(k.damageSources().arrow(arrow, null), 8.0F);
            float byArrow = a - k.getHealth();
            k.invulnerableTime = 0;
            float b = k.getHealth();
            k.hurt(k.damageSources().mobAttack(h.spawn(EntityType.PIG, new BlockPos(0, 1, 0))), 8.0F);
            float byHand = b - k.getHealth();
            h.assertTrue(byArrow > 0 && byArrow < byHand * 0.75F, "arrow did " + byArrow + ", melee " + byHand);
            h.succeed();
        });
    }

    @GameTest(template = "empty5", timeoutTicks = 200)
    public static void unboundKeeperSlamsTheGround(GameTestHelper h) {
        ThresholdKeeper k = awake(h, new BlockPos(2, 1, 2));
        Pig pig = h.spawn(EntityType.PIG, new BlockPos(4, 1, 2));
        pig.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000);
        pig.setHealth(1000);
        pig.setNoAi(true);
        int wait = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.keeperAwakenTicks() + 2;
        h.runAfterDelay(wait, () -> {
            bringTo(k, io.github.rowena151.endoverhaul.config.EndOverhaulConfig.keeperPhase2());
            k.setCooldowns(10_000, 0, 10_000);
            k.setTarget(pig);
        });
        h.runAfterDelay(wait + 1, () -> h.succeedWhen(() -> {
            h.assertTrue(k.slamsLanded() > 0, "the slam never landed");
            h.assertTrue(pig.getHealth() < 1000, "the slam missed the pig");
        }));
    }

    /** Also with its crew getting out: the openings that gives don't count towards its giving up. */
    @GameTest(template = "empty5", batch = "keeper_glare", timeoutTicks = 240)
    public static void baredEyeGlaresAtRange(GameTestHelper h) {
        ThresholdKeeper k = awake(h, new BlockPos(0, 1, 0));
        k.setCrew(io.github.rowena151.endoverhaul.entity.KeeperCrew.ABOARD);
        Pig pig = h.spawn(EntityType.PIG, new BlockPos(4, 1, 4));
        pig.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000);
        pig.setHealth(1000);
        pig.setNoAi(true);
        int wait = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.keeperAwakenTicks() + 2;
        int shift = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.keeperShiftTicks() + 2;
        h.runAfterDelay(wait, () -> bringTo(k, io.github.rowena151.endoverhaul.config.EndOverhaulConfig.keeperPhase2()));
        h.runAfterDelay(wait + shift, () -> {
            bringTo(k, io.github.rowena151.endoverhaul.config.EndOverhaulConfig.keeperPhase3());
            k.setCooldowns(10_000, 10_000, 0);
            k.restrictTo(k.blockPosition(), 2); // stay put: the pig is out of reach, only the Glare can touch it
            k.setTarget(pig);
        });
        h.runAfterDelay(wait + shift + 1, () -> h.succeedWhen(() -> h.assertTrue(pig.getHealth() < 1000, "the Glare never landed: phase " + k.phase()
                + " target " + k.getTarget() + " canAct " + k.canAct() + " dist " + k.distanceTo(pig) + " sight " + k.hasLineOfSight(pig)
                + " winding " + k.isWindingUp())));
    }

    @GameTest(template = "empty5", timeoutTicks = 80)
    public static void oneHugeBlowCannotSkipUnbound(GameTestHelper h) {
        ThresholdKeeper k = awake(h, new BlockPos(2, 1, 2));
        k.setNoAi(true);
        h.runAfterDelay(io.github.rowena151.endoverhaul.config.EndOverhaulConfig.keeperAwakenTicks() + 2, () -> {
            k.setHealth(k.getMaxHealth() * 0.7F);
            k.hurt(k.damageSources().generic(), k.getMaxHealth() * 0.6F);
            h.assertTrue(k.phase() == ThresholdKeeper.UNBOUND, "phase " + k.phase());
            h.assertTrue(k.getHealth() > k.getMaxHealth() * io.github.rowena151.endoverhaul.config.EndOverhaulConfig.keeperPhase3(),
                    "health " + k.getHealth() + " is already in the last phase");
            h.succeed();
        });
    }
}
