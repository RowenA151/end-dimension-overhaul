package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.crawler.ChainboundCrawler;
import io.github.rowena151.endoverhaul.entity.Shellward;
import io.github.rowena151.endoverhaul.entity.ThresholdKeeper;
import io.github.rowena151.endoverhaul.registry.ModEntities;
import io.github.rowena151.endoverhaul.registry.ModKeeperCompanions;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Keeper's companions (2026-12-17): the Chainbound Crawler and the Shellward, and how they answer the Keeper. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class KeeperCompanionGameTests {
    private KeeperCompanionGameTests() {}

    private static void floor(GameTestHelper h) {
        for (int x = 0; x < 5; x++)
            for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
    }

    private static Pig tank(GameTestHelper h, BlockPos at) {
        Pig pig = h.spawn(EntityType.PIG, at);
        pig.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        pig.setHealth(1000);
        pig.setNoAi(true);
        return pig;
    }

    @GameTest(template = "empty5", timeoutTicks = 400)
    public static void chainboundIsNotLightShy(GameTestHelper h) {
        floor(h);
        h.setBlock(new BlockPos(2, 1, 2), Blocks.GLOWSTONE);
        ChainboundCrawler c = h.spawn(ModKeeperCompanions.CHAINBOUND_CRAWLER.get(), new BlockPos(1, 1, 1));
        c.setPersistenceRequired();
        BlockPos lit = h.absolutePos(new BlockPos(1, 1, 2));
        h.assertFalse(c.lightShy(), "a Chainbound Crawler is light-shy");
        h.assertFalse(c.isFrozen(), "a Chainbound Crawler freezes between bursts");
        h.assertTrue(c.getArmorValue() > 0, "no armour from its plate");
        // the light engine runs on its own thread: the glow can come a tick or more late
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(io.github.rowena151.endoverhaul.crawler.SeamCrawler.isBright(h.getLevel(), lit), "the glowstone doesn't light its neighbour"))
                .thenExecute(() -> h.assertFalse(c.isBright(lit), "light keeps a Chainbound Crawler away"))
                .thenSucceed();
    }

    @GameTest(template = "empty5")
    public static void chainboundLashYanksAndSlows(GameTestHelper h) {
        floor(h);
        ChainboundCrawler c = h.spawn(ModKeeperCompanions.CHAINBOUND_CRAWLER.get(), new BlockPos(0, 1, 2));
        c.setPersistenceRequired();
        c.setNoAi(true);
        Pig pig = tank(h, new BlockPos(4, 1, 2));
        c.setLashCooldown(0);
        h.assertTrue(c.canLash(pig), "can't lash a pig " + c.distanceTo(pig) + " blocks off in sight");
        c.lash(pig);
        h.assertTrue(pig.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "the lash left no Slowness");
        h.assertTrue(pig.getDeltaMovement().x < 0, "the lash didn't yank the pig toward the crawler: " + pig.getDeltaMovement());
        h.assertFalse(c.canLash(pig), "it can lash again at once");
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void shellwardShutTakesLessDamage(GameTestHelper h) {
        floor(h);
        Shellward w = h.spawn(ModKeeperCompanions.SHELLWARD.get(), new BlockPos(2, 1, 2));
        w.setNoAi(true);
        float max = w.getMaxHealth();
        w.hurt(w.damageSources().generic(), 10.0F);
        float shut = max - w.getHealth();
        h.assertTrue(Math.abs(shut - 10.0F * (float) EndOverhaulConfig.shellwardShutDamage()) < 0.01F, "shut it took " + shut + " of 10");
        w.holdOpen(40);
        w.invulnerableTime = 0;
        float before = w.getHealth();
        w.hurt(w.damageSources().generic(), 5.0F);
        h.assertTrue(Math.abs(before - w.getHealth() - 5.0F) < 0.01F, "open it took " + (before - w.getHealth()) + " of 5");
        h.succeed();
    }

    /** Whoever bows to one shut at its post and is gone the next moment, still crouched, leaves it none the worse. */
    @GameTest(template = "empty5", timeoutTicks = 100)
    public static void aShellwardOutlastsWhoeverBowsAndGoes(GameTestHelper h) {
        floor(h);
        Shellward w = h.spawn(ModKeeperCompanions.SHELLWARD.get(), new BlockPos(2, 1, 2));
        var p = TestPlayers.survivor(h, new net.minecraft.world.phys.Vec3(2.5, 1, 11.5));
        p.setNoGravity(true);
        for (int i = 0; i < 4; i++) {
            boolean down = i % 2 == 0;
            h.runAfterDelay(10 + 6 * i, () -> {
                p.setShiftKeyDown(down);
                p.setPose(down ? net.minecraft.world.entity.Pose.CROUCHING : net.minecraft.world.entity.Pose.STANDING);
            });
        }
        h.runAfterDelay(29, () -> p.moveTo(p.position().add(0, 0, 40)));
        h.runAfterDelay(60, () -> {
            h.assertTrue(w.isAlive() && !w.isAwake(), "it is gone, or up");
            h.succeed();
        });
    }

    @GameTest(template = "empty5", timeoutTicks = 200)
    public static void shellwardGlareHitsATargetInSight(GameTestHelper h) {
        floor(h);
        Shellward w = h.spawn(ModKeeperCompanions.SHELLWARD.get(), new BlockPos(0, 1, 0));
        w.setPersistenceRequired();
        Pig pig = tank(h, new BlockPos(4, 1, 4));
        w.wake(pig);
        w.setGlareCooldown(0);
        h.succeedWhen(() -> {
            h.assertTrue(pig.getHealth() < pig.getMaxHealth(), "the Glare never landed; open " + w.isOpen() + " charging " + w.isCharging());
            h.assertTrue(w.isOpen(), "it isn't open after its Glare");
        });
    }

    @GameTest(template = "empty5", timeoutTicks = 60)
    public static void keeperRalliesItsCompanions(GameTestHelper h) {
        floor(h);
        ThresholdKeeper k = h.spawn(ModEntities.THRESHOLD_KEEPER.get(), new BlockPos(2, 1, 2));
        k.setCrew(0); // or they run off into other tests
        k.setNoAi(true);
        ChainboundCrawler c = h.spawn(ModKeeperCompanions.CHAINBOUND_CRAWLER.get(), new BlockPos(0, 1, 0));
        c.setPersistenceRequired();
        c.setNoAi(true);
        Shellward w = h.spawn(ModKeeperCompanions.SHELLWARD.get(), new BlockPos(4, 1, 4));
        w.setNoAi(true);
        h.assertFalse(w.isAwake(), "a placed Shellward starts awake");
        Pig pig = tank(h, new BlockPos(0, 1, 4));
        k.hurt(k.damageSources().mobAttack(pig), 1.0F);
        h.assertTrue(c.getTarget() == pig, "the crawler didn't turn on the Keeper's attacker: " + c.getTarget());
        h.assertTrue(w.isAwake() && w.getTarget() == pig, "the Shellward didn't wake on the Keeper's attacker: awake " + w.isAwake() + " target " + w.getTarget());
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void keeperAndCompanionsAreAllies(GameTestHelper h) {
        floor(h);
        ThresholdKeeper k = h.spawn(ModEntities.THRESHOLD_KEEPER.get(), new BlockPos(2, 1, 2));
        k.setCrew(0); // or they run off into other tests
        k.setNoAi(true);
        ChainboundCrawler c = h.spawn(ModKeeperCompanions.CHAINBOUND_CRAWLER.get(), new BlockPos(0, 1, 0));
        c.setPersistenceRequired();
        c.setNoAi(true);
        Shellward w = h.spawn(ModKeeperCompanions.SHELLWARD.get(), new BlockPos(4, 1, 4));
        w.setNoAi(true);
        h.assertTrue(k.isAlliedTo(c) && c.isAlliedTo(k) && k.isAlliedTo(w) && w.isAlliedTo(c), "the Keeper and its companions aren't allies");
        // A stray blow from the Keeper (its sweep) wakes no Shellward onto it and rallies no one against the crawler.
        w.hurt(w.damageSources().mobAttack(k), 1.0F);
        h.assertTrue(w.getTarget() == null, "the Shellward turned on the Keeper");
        k.hurt(k.damageSources().mobAttack(c), 1.0F);
        h.assertTrue(c.getTarget() == null && w.getTarget() == null, "a blow from a companion rallied the others against it");
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void shellwardKeepsItsPostThroughASave(GameTestHelper h) {
        floor(h);
        Shellward w = h.spawn(ModKeeperCompanions.SHELLWARD.get(), new BlockPos(2, 1, 2));
        w.setNoAi(true);
        BlockPos post = h.absolutePos(new BlockPos(2, 1, 2));
        w.setPost(post);
        net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
        w.saveWithoutId(tag);
        Shellward copy = ModKeeperCompanions.SHELLWARD.get().create(h.getLevel());
        copy.load(tag);
        h.assertTrue(copy.hasRestriction() && copy.getRestrictCenter().equals(post), "the post was lost: " + copy.getRestrictCenter());
        h.succeed();
    }

    @GameTest(template = "empty5", timeoutTicks = 100)
    public static void keeperDeathBreaksItsShellwards(GameTestHelper h) {
        floor(h);
        ThresholdKeeper k = h.spawn(ModEntities.THRESHOLD_KEEPER.get(), new BlockPos(2, 1, 2));
        k.setCrew(0); // or they run off into other tests
        k.setNoAi(true);
        Shellward w = h.spawn(ModKeeperCompanions.SHELLWARD.get(), new BlockPos(4, 1, 4));
        w.setNoAi(true);
        k.kill();
        h.succeedWhen(() -> h.assertTrue(w.isDeadOrDying(), "the Shellward outlived its Keeper"));
    }
}
