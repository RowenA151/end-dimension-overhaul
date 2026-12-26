package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.CrawlerCombatConfig;
import io.github.rowena151.endoverhaul.crawler.BoundCocoonBlock;
import io.github.rowena151.endoverhaul.crawler.ChainboundCrawler;
import io.github.rowena151.endoverhaul.crawler.ChorusCrawler;
import io.github.rowena151.endoverhaul.crawler.SeamCrawler;
import io.github.rowena151.endoverhaul.registry.ModCaves;
import io.github.rowena151.endoverhaul.registry.ModCrawlers;
import io.github.rowena151.endoverhaul.registry.ModKeeperCompanions;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import io.github.rowena151.endoverhaul.under.ChimeCrawler;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** How each kind of Crawler fights (crawlerCombat, 2026-12-22): pounce and sprawl, ringing burst and circling, glancing arrows, puff; and the Bound Cocoon. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class CrawlerCombatGameTests {
    private CrawlerCombatGameTests() {}

    /** A dark stone room, 11x11 with 3 of air, in the 27 template. */
    private static void room(GameTestHelper h) {
        for (int x = 0; x <= 12; x++)
            for (int z = 0; z <= 12; z++)
                for (int y = 0; y <= 4; y++)
                    if (y == 0 || y == 4 || x == 0 || x == 12 || z == 0 || z == 12) h.setBlock(new BlockPos(x, y, z), Blocks.STONE);
    }

    private static Pig tank(GameTestHelper h, double x, double z) {
        Pig pig = h.spawn(EntityType.PIG, new BlockPos((int) x, 1, (int) z));
        pig.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        pig.setHealth(1000);
        pig.setNoAi(true);
        pig.moveTo(h.absoluteVec(new Vec3(x, 1, z)));
        return pig;
    }

    private static <T extends Mob> T spawn(GameTestHelper h, EntityType<T> type, double x, double z) {
        T c = h.spawn(type, new BlockPos((int) x, 1, (int) z));
        c.setPersistenceRequired();
        c.moveTo(h.absoluteVec(new Vec3(x, 1, z)));
        return c;
    }

    @GameTest(template = "empty27", batch = "crawlerfights", timeoutTicks = 300)
    public static void aSeamCrawlerPouncesPinsAndRuns(GameTestHelper h) {
        room(h);
        Object[] s = new Object[2];
        CaveGameTests.stepped(h, () -> CaveGameTests.lit(h, new BlockPos(6, 1, 6), false), () -> {
            Pig pig = tank(h, 6.5, 6.5);
            SeamCrawler c = spawn(h, ModCaves.SEAM_CRAWLER.get(), 2.5, 6.5);
            c.setPounceCooldown(0);
            c.setTarget(pig);
            s[0] = pig;
            s[1] = c;
        }, t -> {
            Pig pig = (Pig) s[0];
            SeamCrawler c = (SeamCrawler) s[1];
            if (c.getTarget() == null) c.setTarget(pig);
            h.assertTrue(pig.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "no pounce pinned the pig; health " + pig.getHealth() + ", crawler " + c.distanceTo(pig) + " off");
            h.assertTrue(pig.getHealth() < 1000, "pinned without a bite");
            h.assertTrue(c.isRetreating(), "it doesn't run after a pounce that landed");
            h.assertTrue(t >= CrawlerCombatConfig.pounceWindup(), "no warning before the pounce");
        });
    }

    @GameTest(template = "empty27", batch = "crawlerfights", timeoutTicks = 300)
    public static void aSidesteppedPounceLeavesTheSeamCrawlerSprawled(GameTestHelper h) {
        room(h);
        Object[] s = new Object[2];
        CaveGameTests.stepped(h, () -> CaveGameTests.lit(h, new BlockPos(6, 1, 6), false), () -> {
            Pig pig = tank(h, 6.5, 6.5);
            SeamCrawler c = spawn(h, ModCaves.SEAM_CRAWLER.get(), 2.5, 6.5);
            c.setPounceCooldown(0);
            c.setTarget(pig);
            s[0] = pig;
            s[1] = c;
        }, t -> {
            Pig pig = (Pig) s[0];
            SeamCrawler c = (SeamCrawler) s[1];
            // the sidestep: gone from the spot as soon as it is in the air
            if (c.getDeltaMovement().y > 0.2) pig.moveTo(h.absoluteVec(new Vec3(6.5, 1, 11)));
            h.assertTrue(c.isSprawled(), "it never lay sprawled");
            h.assertTrue(c.isFrozen(), "it moves while it lies sprawled");
            h.assertTrue(pig.getHealth() == 1000, "a missed pounce hurt the pig");
        });
    }

    /** Looked at from across the room it holds still; looked at too long, its nerve breaks and it comes on. */
    @GameTest(template = "empty27", batch = "crawlerfights", timeoutTicks = 400)
    public static void aStareHoldsTheSeamCrawlerForAWhile(GameTestHelper h) {
        room(h);
        Object[] s = new Object[2];
        int[] held = {0}, loose = {0};
        CaveGameTests.stepped(h, () -> CaveGameTests.lit(h, new BlockPos(6, 1, 6), false), () -> {
            ServerPlayer p = h.makeMockServerPlayerInLevel();
            p.setGameMode(GameType.SURVIVAL);
            p.setInvulnerable(true);
            p.moveTo(h.absoluteVec(new Vec3(11, 1, 6.5)));
            SeamCrawler c = spawn(h, ModCaves.SEAM_CRAWLER.get(), 1.8, 6.5);
            c.setPounceCooldown(100000);
            c.setTarget(p);
            s[0] = p;
            s[1] = c;
        }, t -> {
            ServerPlayer p = (ServerPlayer) s[0];
            SeamCrawler c = (SeamCrawler) s[1];
            c.setTarget(p);
            p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, c.getBoundingBox().getCenter());
            p.setYHeadRot(p.getYRot());
            if (c.isStaredDown()) {
                held[0]++;
                h.assertTrue(c.isFrozen() || c.distanceTo(p) < 3 || !c.onGround(), "it moves while it is stared down");
            } else if (held[0] > 0 && !c.isFrozen()) loose[0]++;
            h.assertTrue(held[0] >= CrawlerCombatConfig.gazeNerveTicks() - 5, "a stare held it only " + held[0] + " ticks");
            // a mock player counts as creative, so its bite goal never walks up to one: only that it is free to is checked
            h.assertTrue(loose[0] >= 10, "its nerve never broke: free to move for " + loose[0] + " ticks");
            h.getLevel().getServer().getPlayerList().remove(p);
        });
    }

    @GameTest(template = "empty27", batch = "crawlerfights", timeoutTicks = 300)
    public static void aChimeCrawlerRingsBeforeItBursts(GameTestHelper h) {
        room(h);
        Object[] s = new Object[2];
        int[] rang = {0};
        CaveGameTests.stepped(h, () -> CaveGameTests.lit(h, new BlockPos(6, 1, 6), false), () -> {
            Pig pig = tank(h, 6.5, 6.5);
            ChimeCrawler c = spawn(h, ModUnder.CHIME_CRAWLER.get(), 3.6, 6.5);
            c.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0); // no bites
            c.setBurstCooldown(0);
            c.setTarget(pig);
            s[0] = pig;
            s[1] = c;
        }, t -> {
            Pig pig = (Pig) s[0];
            ChimeCrawler c = (ChimeCrawler) s[1];
            if (c.isHumming()) rang[0]++;
            h.assertTrue(pig.getHealth() < 1000, "no burst reached the pig; rang " + rang[0] + " ticks");
            h.assertTrue(rang[0] >= CrawlerCombatConfig.burstWindup() - 2, "it burst after only " + rang[0] + " ticks of ringing");
            h.assertTrue(pig.getHealth() == 1000 - (float) CrawlerCombatConfig.burstDamage(), "the burst left the pig at " + pig.getHealth());
        });
    }

    @GameTest(template = "empty27", batch = "crawlerfights", timeoutTicks = 300)
    public static void aHardHitBreaksTheNote(GameTestHelper h) {
        room(h);
        Object[] s = new Object[2];
        CaveGameTests.stepped(h, () -> CaveGameTests.lit(h, new BlockPos(6, 1, 6), false), () -> {
            ChimeCrawler c = spawn(h, ModUnder.CHIME_CRAWLER.get(), 3.6, 6.5);
            c.setBurstCooldown(0);
            c.setTarget(tank(h, 6.5, 6.5));
            s[0] = c;
        }, t -> {
            ChimeCrawler c = (ChimeCrawler) s[0];
            h.assertTrue(c.isHumming(), "it never rang");
            c.hurt(h.getLevel().damageSources().generic(), 1.0F);
            h.assertTrue(c.isHumming(), "a scratch broke the note");
            c.invulnerableTime = 0;
            c.hurt(h.getLevel().damageSources().generic(), (float) CrawlerCombatConfig.burstBreakDamage() + 1);
            h.assertFalse(c.isHumming(), "a hard hit did not break the note");
            h.assertTrue(c.burstCooldown() > 0, "it can ring again at once");
        });
    }

    @GameTest(template = "empty27")
    public static void aPackBurstsHarderAndItsThirdCircles(GameTestHelper h) {
        room(h);
        Pig pig = tank(h, 6.5, 6.5);
        ChimeCrawler a = spawn(h, ModUnder.CHIME_CRAWLER.get(), 4.5, 6.5), b = spawn(h, ModUnder.CHIME_CRAWLER.get(), 8.7, 6.5), c = spawn(h, ModUnder.CHIME_CRAWLER.get(), 6.5, 10.5);
        for (ChimeCrawler x : new ChimeCrawler[] {a, b, c}) {
            x.setNoAi(true);
            x.setTarget(pig);
        }
        h.assertFalse(a.shouldCircle() || b.shouldCircle(), "the two nearest hang back");
        h.assertTrue(c.shouldCircle(), "the third closes in too");
        b.hush(100);
        h.assertFalse(c.shouldCircle(), "it still circles with one of the biters hushed");
        c.discard();
        b.moveTo(h.absoluteVec(new Vec3(4.5, 1, 8.5)));
        int hit = a.burst();
        h.assertTrue(hit == 1, "the burst hit " + hit);
        float want = 1000 - (float) (CrawlerCombatConfig.burstDamage() + CrawlerCombatConfig.burstEcho());
        h.assertTrue(pig.getHealth() == want, "with one packmate the burst left " + pig.getHealth() + ", not " + want);
        h.assertTrue(b.getHealth() == b.getMaxHealth(), "the burst hurt its own pack");
        h.succeed();
    }

    @GameTest(template = "empty27", timeoutTicks = 200)
    public static void arrowsGlanceOffAChainboundCrawlerUntilItRears(GameTestHelper h) {
        room(h);
        Pig pig = tank(h, 8.5, 6.5);
        ChainboundCrawler c = spawn(h, ModKeeperCompanions.CHAINBOUND_CRAWLER.get(), 3.5, 6.5);
        c.setNoAi(true);
        c.setYRot(-90); // facing +x, the pig
        c.setYBodyRot(-90);
        Arrow front = new Arrow(h.getLevel(), pig, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ARROW), null);
        front.moveTo(h.absoluteVec(new Vec3(5.5, 1.3, 6.5)));
        Arrow back = new Arrow(h.getLevel(), pig, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ARROW), null);
        back.moveTo(h.absoluteVec(new Vec3(1.5, 1.3, 6.5)));
        h.assertFalse(c.hurt(h.getLevel().damageSources().arrow(front, pig), 5), "an arrow from the front got through");
        h.assertTrue(c.getHealth() == c.getMaxHealth(), "a glancing arrow hurt it");
        h.assertTrue(c.hurt(h.getLevel().damageSources().arrow(back, pig), 5), "an arrow from behind glanced off");
        c.setNoAi(false);
        c.setLashCooldown(0);
        c.setTarget(pig);
        h.succeedWhen(() -> {
            h.assertTrue(c.isExposed(), "it never reared to lash");
            h.assertFalse(c.deflects(front.position()), "its front is shut while it rears");
        });
    }

    @GameTest(template = "empty27", timeoutTicks = 100)
    public static void aBoundCocoonStirsThenHatches(GameTestHelper h) {
        room(h);
        BlockPos at = new BlockPos(6, 2, 6), abs = h.absolutePos(at);
        h.setBlock(at, ModKeeperCompanions.BOUND_COCOON.get());
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.moveTo(h.absoluteVec(new Vec3(2.5, 1, 2.5)));
        var rule = h.getLevel().getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING);
        boolean was = rule.get();
        rule.set(true, h.getLevel().getServer());
        try {
            h.getBlockState(at).tick(h.getLevel(), abs, RandomSource.create(1));
            h.assertTrue(h.getBlockState(at).getValue(BoundCocoonBlock.STIRRING), "it doesn't stir with a player near");
            AABB near = new AABB(abs).inflate(5);
            h.assertTrue(h.getLevel().getEntitiesOfClass(ChainboundCrawler.class, near).isEmpty(), "it hatched without a warning");
            h.getBlockState(at).tick(h.getLevel(), abs, RandomSource.create(1));
            h.assertTrue(h.getLevel().getEntitiesOfClass(ChainboundCrawler.class, near).size() == 1, "nothing came out");
            h.assertFalse(h.getBlockState(at).getValue(BoundCocoonBlock.STIRRING), "it still stirs");
            for (int i = 0; i < 10; i++) {
                // out of the doorway: the next one waits for room
                for (ChainboundCrawler c : h.getLevel().getEntitiesOfClass(ChainboundCrawler.class, near)) c.moveTo(h.absoluteVec(new Vec3(9.5, 1, 9.5)));
                BoundCocoonBlock.hatch(h.getLevel(), abs);
            }
            int n = h.getLevel().getEntitiesOfClass(ChainboundCrawler.class, near).size();
            h.assertTrue(n == CrawlerCombatConfig.cocoonCap(), n + " came out, the cap is " + CrawlerCombatConfig.cocoonCap());
        } finally {
            rule.set(was, h.getLevel().getServer());
            h.getLevel().getServer().getPlayerList().remove(p);
        }
        h.killAllEntities();
        h.succeed();
    }

    @GameTest(template = "empty27", timeoutTicks = 200)
    public static void aHurtChorusCrawlerPuffsYouAwayUnhurt(GameTestHelper h) {
        room(h);
        ChorusCrawler c = spawn(h, ModCrawlers.CHORUS_CRAWLER.get(), 6.5, 6.5), mate = spawn(h, ModCrawlers.CHORUS_CRAWLER.get(), 8.5, 6.5);
        c.dropGoals();
        mate.dropGoals();
        // The blow would knock it 2.49 blocks off, and the puff reaches 2.5: a nudge from its mate and it missed.
        c.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        Vec3 stood = h.absoluteVec(new Vec3(5.5, 1, 6.5));
        p.moveTo(stood);
        c.hurt(h.getLevel().damageSources().playerAttack(p), 1.0F);
        h.assertTrue(c.isSwelling(), "it doesn't swell");
        float health = p.getHealth();
        boolean[] mateSwelled = {false};
        h.succeedWhen(() -> {
            mateSwelled[0] |= mate.isSwelling();
            h.assertTrue(p.position().distanceTo(stood) > 1.5, "the player was not blinked away");
            h.assertTrue(mateSwelled[0], "the colony did not swell with it");
            h.assertTrue(Math.abs(p.getY() - stood.y) <= CrawlerCombatConfig.puffBlinkDrop() + 0.01, "blinked " + (p.getY() - stood.y) + " up or down");
            h.assertTrue(p.getHealth() == health, "the puff hurt");
            h.getLevel().getServer().getPlayerList().remove(p);
        });
    }

    // ---- from the review of PR 441 ----

    /** It rings and crouches where it stands: the climber's straight-line heading must not carry it on. */
    @GameTest(template = "empty27", batch = "crawlerfights2", timeoutTicks = 300)
    public static void aRingingChimeCrawlerStandsStill(GameTestHelper h) {
        room(h);
        Object[] s = new Object[2];
        double[] from = {-1};
        CaveGameTests.stepped(h, () -> CaveGameTests.lit(h, new BlockPos(6, 1, 6), false), () -> {
            s[0] = tank(h, 9.5, 6.5);
            ChimeCrawler c = spawn(h, ModUnder.CHIME_CRAWLER.get(), 2.5, 6.5);
            c.setBurstCooldown(0);
            c.setTarget((Pig) s[0]);
            s[1] = c;
        }, t -> {
            ChimeCrawler c = (ChimeCrawler) s[1];
            double d = c.distanceTo((Pig) s[0]);
            if (c.isHumming() && from[0] < 0) from[0] = d;
            h.assertTrue(from[0] >= 0 && !c.isHumming(), "it hasn't rung yet");
            h.assertTrue(from[0] - d <= 0.5, "it walked " + (from[0] - d) + " blocks while it rang");
        });
    }

    /** Its prey gone 60 blocks off (an Ender Pearl) in the crouch: it calls the pounce off rather than launch after it. */
    @GameTest(template = "empty27", batch = "crawlerfights2", timeoutTicks = 300)
    public static void aPounceIsCalledOffWhenThePreyIsFarAway(GameTestHelper h) {
        room(h);
        Object[] s = new Object[2];
        double[] fastest = {0};
        int[] step = {0};
        CaveGameTests.stepped(h, () -> CaveGameTests.lit(h, new BlockPos(6, 1, 6), false), () -> {
            s[0] = tank(h, 6.5, 6.5);
            SeamCrawler c = spawn(h, ModCaves.SEAM_CRAWLER.get(), 2.5, 6.5);
            c.setPounceCooldown(0);
            c.setTarget((Pig) s[0]);
            s[1] = c;
        }, t -> {
            Pig pig = (Pig) s[0];
            SeamCrawler c = (SeamCrawler) s[1];
            if (++step[0] == 5) pig.moveTo(pig.getX() + 60, pig.getY() - 3, pig.getZ()); // low, so it stays dark
            fastest[0] = Math.max(fastest[0], c.getDeltaMovement().horizontalDistance());
            h.assertTrue(step[0] > 5 + CrawlerCombatConfig.pounceWindup() + 5, "waiting");
            pig.discard();
            h.assertTrue(fastest[0] <= 1, "it launched at " + fastest[0] + " blocks a tick");
        });
    }

    @GameTest(template = "empty27", batch = "crawlerfights2", timeoutTicks = 300)
    public static void aSprawledSeamCrawlerDoesNotBite(GameTestHelper h) {
        room(h);
        Object[] s = new Object[2];
        boolean[] lay = {false}, bit = {false};
        CaveGameTests.stepped(h, () -> CaveGameTests.lit(h, new BlockPos(6, 1, 6), false), () -> {
            s[0] = tank(h, 6.5, 6.5);
            SeamCrawler c = spawn(h, ModCaves.SEAM_CRAWLER.get(), 2.5, 6.5);
            c.setPounceCooldown(0);
            c.setTarget((Pig) s[0]);
            s[1] = c;
        }, t -> {
            Pig pig = (Pig) s[0];
            SeamCrawler c = (SeamCrawler) s[1];
            if (!lay[0] && c.getDeltaMovement().y > 0.2) pig.moveTo(h.absoluteVec(new Vec3(6.5, 1, 8.8))); // just beside it
            lay[0] |= c.isSprawled();
            if (c.isSprawled()) {
                bit[0] |= pig.getHealth() < 1000 || c.doHurtTarget(pig);
            }
            h.assertFalse(bit[0], "it bit from its back");
            h.assertTrue(lay[0] && !c.isSprawled(), "it hasn't lain sprawled and got up");
        });
    }

    /** Under a low ceiling too the puff works, and always leaves you out of its reach. */
    @GameTest(template = "empty27")
    public static void aPuffClearsYouOutOfItsReachUnderALowCeiling(GameTestHelper h) {
        room(h);
        for (int x = 1; x < 12; x++) for (int z = 1; z < 12; z++) h.setBlock(new BlockPos(x, 3, z), Blocks.STONE); // 2 of air
        ChorusCrawler c = spawn(h, ModCrawlers.CHORUS_CRAWLER.get(), 6.5, 6.5);
        c.dropGoals();
        c.setNoAi(true);
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        Vec3 home = h.absoluteVec(new Vec3(6.5, 1, 6.5)), stood = h.absoluteVec(new Vec3(5.5, 1, 6.5));
        int moved = 0;
        try {
            for (int i = 0; i < 100; i++) {
                c.moveTo(home);
                p.moveTo(stood);
                if (c.puff(h.getLevel()) == 0) continue;
                moved++;
                double d = p.position().distanceTo(home);
                h.assertTrue(d >= CrawlerCombatConfig.puffRadius() - 0.01, "the puff left the player " + d + " blocks off");
            }
        } finally {
            h.getLevel().getServer().getPlayerList().remove(p);
        }
        h.assertTrue(moved > 90, "only " + moved + " of 100 puffs moved the player");
        h.succeed();
    }

    @GameTest(template = "empty27")
    public static void killingAChorusCrawlerStartlesItsColony(GameTestHelper h) {
        room(h);
        ChorusCrawler c = spawn(h, ModCrawlers.CHORUS_CRAWLER.get(), 6.5, 6.5), mate = spawn(h, ModCrawlers.CHORUS_CRAWLER.get(), 8.5, 6.5);
        c.dropGoals();
        mate.dropGoals();
        c.hurt(h.getLevel().damageSources().mobAttack(tank(h, 2.5, 2.5)), 100);
        h.assertFalse(c.isAlive(), "it lived");
        h.succeedWhen(() -> h.assertTrue(mate.isSwelling(), "its colony took no notice"));
    }

    /** Against a wall there is no room below it: whatever hatches is clear of the wall. */
    @GameTest(template = "empty27")
    public static void aBoundCocoonNeverHatchesIntoAWall(GameTestHelper h) {
        room(h);
        BlockPos at = new BlockPos(11, 2, 6);
        h.setBlock(at, ModKeeperCompanions.BOUND_COCOON.get());
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.moveTo(h.absoluteVec(new Vec3(2.5, 1, 2.5)));
        var rule = h.getLevel().getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING);
        boolean was = rule.get();
        rule.set(true, h.getLevel().getServer());
        try {
            ChainboundCrawler c = BoundCocoonBlock.hatch(h.getLevel(), h.absolutePos(at));
            h.assertTrue(c != null, "nothing came out");
            h.assertTrue(h.getLevel().noCollision(c, c.getBoundingBox().deflate(0.05, 0.01, 0.05)), "it hatched into the wall");
            c.discard();
        } finally {
            rule.set(was, h.getLevel().getServer());
            h.getLevel().getServer().getPlayerList().remove(p);
        }
        h.succeed();
    }

    /** Nests are walls to a mob's path, and hold what is fixed to them. */
    @GameTest(template = "empty5")
    public static void nestsAreSolidToPathsAndTorches(GameTestHelper h) {
        BlockPos at = new BlockPos(2, 1, 2), abs = h.absolutePos(at);
        for (var b : new net.minecraft.world.level.block.Block[] {ModCaves.CRAWLER_SAC.get(), ModUnder.CHIME_NEST.get(), ModCrawlers.CHORUS_NEST.get(), ModKeeperCompanions.BOUND_COCOON.get()}) {
            h.setBlock(at, b);
            var state = h.getBlockState(at);
            h.assertFalse(state.isPathfindable(net.minecraft.world.level.pathfinder.PathComputationType.LAND), b + " is open to paths");
            if (b == ModKeeperCompanions.BOUND_COCOON.get()) continue;
            for (var d : net.minecraft.core.Direction.values()) h.assertTrue(state.isFaceSturdy(h.getLevel(), abs, d), b + " holds nothing on its " + d + " face");
        }
        h.succeed();
    }

    /** Crawlers live in cracks: a passage one block wide, narrower than they are, doesn't choke them. Rock over their middle does. */
    @GameTest(template = "empty5", batch = "crawler_crack", timeoutTicks = 100)
    public static void aCrawlerInACrackDoesNotChoke(GameTestHelper h) {
        for (int x = 0; x < 5; x++)
            for (int z = 0; z < 5; z++)
                for (int y = 0; y <= 2; y++) h.setBlock(new BlockPos(x, y, z), Blocks.END_STONE);
        java.util.List<SeamCrawler> all = new java.util.ArrayList<>();
        for (EntityType<? extends SeamCrawler> type : java.util.List.of(ModCaves.SEAM_CRAWLER.get(), ModKeeperCompanions.CHAINBOUND_CRAWLER.get(),
                ModUnder.CHIME_CRAWLER.get())) {
            int z = all.size() * 2;
            for (int x = 1; x <= 3; x++) h.setBlock(new BlockPos(x, 1, z), Blocks.AIR);
            SeamCrawler c = h.spawn(type, new BlockPos(2, 1, z));
            c.setNoAi(true);
            all.add(c);
        }
        h.runAfterDelay(40, () -> {
            for (SeamCrawler c : all) {
                h.assertTrue(c.getHealth() == c.getMaxHealth(), "it choked in a crack: " + c);
                BlockPos in = c.blockPosition();
                h.getLevel().setBlockAndUpdate(in, Blocks.END_STONE.defaultBlockState());
                h.assertTrue(c.isInWall(), "it doesn't mind being walled in: " + c);
            }
            h.succeed();
        });
    }
}
