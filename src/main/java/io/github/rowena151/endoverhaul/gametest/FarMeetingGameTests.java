package io.github.rowena151.endoverhaul.gametest;

import net.minecraft.world.phys.Vec3;
import io.github.rowena151.endoverhaul.pond.TearFrog;
import net.minecraft.world.entity.animal.frog.Frog;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.alive.Encounters;
import io.github.rowena151.endoverhaul.alive.Mind;
import io.github.rowena151.endoverhaul.alive.Minds;
import io.github.rowena151.endoverhaul.registry.ModCustodian;
import io.github.rowena151.endoverhaul.registry.ModShellless;
import io.github.rowena151.endoverhaul.registry.ModBoneShoals;
import io.github.rowena151.endoverhaul.registry.ModCityFolk;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import io.github.rowena151.endoverhaul.registry.ModPrey;
import io.github.rowena151.endoverhaul.registry.ModPuffwisps;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
import io.github.rowena151.endoverhaul.registry.ModVaulters;
import io.github.rowena151.endoverhaul.stilled.Stilled;
import io.github.rowena151.endoverhaul.wick.Wick;
import java.util.function.BooleanSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** alive/FarMeetings: what those do that seldom meet, on the edge of a biome or where somebody has taken one of them. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class FarMeetingGameTests {
    private static <T extends Mob> T put(GameTestHelper h, EntityType<T> type, double x, double y, double z) {
        T it = MobLifeWaterGameTests.put(h, type, x, y, z, 0);
        if (it instanceof io.github.rowena151.endoverhaul.crawler.SeamCrawler) // the tests run by day, and light would drive it off
            it.goalSelector.removeAllGoals(g -> g.getClass().getSimpleName().equals("FleeLightGoal"));
        return it;
    }

    private static void meet(GameTestHelper h, String name, PathfinderMob a, LivingEntity b, BooleanSupplier done) {
        MobLifeWaterGameTests.meet(h, name, a, b, done);
    }

    /** The two of them, five blocks apart on open ground. */
    private static <A extends Mob, B extends Mob> void two(GameTestHelper h, EntityType<A> a, EntityType<B> b, java.util.function.BiConsumer<A, B> then) {
        MobLifeWaterGameTests.field(h, 14); // no flower of the test next door in a moth's reach
        then.accept(put(h, a, 2.5, 1, -0.5), put(h, b, 2.5, 1, 4.5));
    }

    /** Whether {@code seen} was ever so while the meeting ran. */
    private static BooleanSupplier ever(GameTestHelper h, PathfinderMob a, String name, BooleanSupplier seen) {
        boolean[] was = {false};
        h.onEachTick(() -> was[0] |= Encounters.at(a, name) && seen.getAsBoolean());
        return () -> was[0];
    }

    private static Stilled freed(Stilled s) {
        s.setFree();
        return s;
    }

    private static Wick opened(Wick w) {
        w.setOpen();
        return w;
    }

    @GameTest(template = "empty5", batch = "far_snap", timeoutTicks = 600)
    public static void aMothSitsOnTheHeadOfTheFrogThatSnappedAtIt(GameTestHelper h) {
        two(h, ModPrey.CHORUS_MOTH.get(), ModTearPond.TEAR_FROG.get(), (moth, frog) -> {
            BooleanSupplier tongue = ever(h, moth, "snap", () -> frog.getPose() == Pose.USING_TONGUE);
            BooleanSupplier sat = ever(h, moth, "snap", () -> moth.resting() && Math.abs(moth.getY() - frog.getBoundingBox().maxY) < 0.1);
            meet(h, "snap", moth, frog, () -> tongue.getAsBoolean() && sat.getAsBoolean() && !moth.resting() && frog.getPose() != Pose.USING_TONGUE);
        });
    }

    @GameTest(template = "empty5", batch = "far_settle", timeoutTicks = 900)
    public static void aFreedStilledKeepsStillForAMoth(GameTestHelper h) {
        two(h, ModPrey.CHORUS_MOTH.get(), ModCityFolk.STILLED.get(), (moth, stilled) -> {
            freed(stilled);
            h.setBlock(new BlockPos(6, 1, 2), Blocks.END_STONE);
            h.onEachTick(() -> { // and doesn't leave it for a flower
                if (Encounters.at(moth, "settle")) h.setBlock(new BlockPos(6, 2, 2), Blocks.CHORUS_FLOWER);
            });
            BooleanSupplier sat = ever(h, moth, "settle", () -> moth.resting() && Math.abs(moth.getY() - stilled.getBoundingBox().maxY) < 0.5);
            BooleanSupplier greeted = ever(h, moth, "settle", () -> "free_greet".equals(stilled.company().shown()));
            meet(h, "settle", moth, stilled, () -> sat.getAsBoolean() && !moth.resting() && greeted.getAsBoolean());
        });
    }

    @GameTest(template = "empty5", batch = "far_lamp", timeoutTicks = 400)
    public static void aMothGoesRoundAWicksLamp(GameTestHelper h) {
        two(h, ModPrey.CHORUS_MOTH.get(), ModCityFolk.WICK.get(), (moth, wick) -> {
            opened(wick);
            meet(h, "lamp", moth, wick, ever(h, moth, "lamp", () -> moth.distanceToSqr(wick) < 9));
        });
    }

    @GameTest(template = "empty5", batch = "far_waltz", timeoutTicks = 400)
    public static void aBeeAndAMothGoRoundEachOther(GameTestHelper h) {
        two(h, EntityType.BEE, ModPrey.CHORUS_MOTH.get(), (bee, moth) -> {
            int[] near = {0};
            h.onEachTick(() -> {
                if (Encounters.at(bee, "waltz") && bee.distanceToSqr(moth) < 9) near[0]++;
            });
            meet(h, "waltz", bee, moth, () -> near[0] > 100);
        });
    }

    @GameTest(template = "empty5", batch = "far_fetch", timeoutTicks = 700)
    public static void aWolfTugsAtAKnucklebone(GameTestHelper h) {
        two(h, EntityType.WOLF, ModBoneShoals.KNUCKLEBONE.get(), (wolf, crab) -> {
            boolean[] hid = {false};
            double[] from = {Double.NaN};
            BooleanSupplier tugged = ever(h, wolf, "fetch", () -> {
                hid[0] |= crab.shut();
                if (Double.isNaN(from[0]) && crab.shut()) from[0] = crab.getZ();
                return Math.abs(crab.getZ() - from[0]) > 0.3;
            });
            meet(h, "fetch", wolf, crab, () -> hid[0] && tugged.getAsBoolean() && !crab.shut() && crab.getTarget() == null);
        });
    }

    @GameTest(template = "empty5", batch = "far_brood", timeoutTicks = 800)
    public static void aHenSitsOnARolledUpScutter(GameTestHelper h) {
        two(h, EntityType.CHICKEN, ModPrey.SCUTTER.get(), (hen, ball) -> {
            int[] sat = {0};
            h.onEachTick(() -> {
                if (Encounters.at(hen, "brood") && ball.curled() && hen.getY() > ball.getBoundingBox().maxY - 0.4 && Math.hypot(hen.getX() - ball.getX(), hen.getZ() - ball.getZ()) < 0.2) sat[0]++;
            });
            meet(h, "brood", hen, ball, () -> sat[0] > 200 && !ball.curled() && !hen.isPassenger());
        });
    }

    @GameTest(template = "empty5", batch = "far_mirror", timeoutTicks = 800)
    public static void anArmadilloAndAScutterRollUpAtEachOther(GameTestHelper h) {
        two(h, EntityType.ARMADILLO, ModPrey.SCUTTER.get(), (dillo, scutter) -> {
            BooleanSupplier both = ever(h, dillo, "mirror", () -> dillo.isScared() && scutter.curled());
            meet(h, "mirror", dillo, scutter, () -> both.getAsBoolean() && !dillo.isScared() && !scutter.curled());
        });
    }

    @GameTest(template = "empty5", batch = "far_hearth", timeoutTicks = 500)
    public static void aCatLiesDownByAWick(GameTestHelper h) {
        two(h, EntityType.CAT, ModCityFolk.WICK.get(), (cat, wick) -> {
            opened(wick);
            BooleanSupplier lay = ever(h, cat, "hearth", () -> cat.isLying() && cat.distanceToSqr(wick) < 9);
            h.onEachTick(() -> {
                if (!lay.getAsBoolean()) return;
                // its light goes on, well away from the cat: the two may have strolled anywhere before
                double z = h.relativeVec(cat.position()).z > 2.5 ? -3.5 : 8.5;
                wick.setPos(h.absoluteVec(new net.minecraft.world.phys.Vec3(2.5, 1, z)));
            });
            meet(h, "hearth", cat, wick, () -> lay.getAsBoolean() && !cat.isLying());
        });
    }

    @GameTest(template = "empty5", batch = "far_flower", timeoutTicks = 600)
    public static void anIronGolemHoldsOutAFlowerToAFreedStilled(GameTestHelper h) {
        two(h, EntityType.IRON_GOLEM, ModCityFolk.STILLED.get(), (golem, stilled) -> {
            freed(stilled);
            BooleanSupplier held = ever(h, golem, "flower", () -> golem.getOfferFlowerTick() > 0 && golem.distanceToSqr(stilled) < 16);
            BooleanSupplier greeted = ever(h, golem, "flower", () -> "free_greet".equals(stilled.company().shown()));
            meet(h, "flower", golem, stilled, () -> held.getAsBoolean() && greeted.getAsBoolean() && golem.getOfferFlowerTick() == 0);
        });
    }

    @GameTest(template = "empty5", batch = "far_kin", timeoutTicks = 700)
    public static void aFirstBowsToAFreedStilled(GameTestHelper h) {
        two(h, ModFirst.THE_FIRST.get(), ModCityFolk.STILLED.get(), (first, stilled) -> {
            freed(stilled);
            BooleanSupplier greeted = ever(h, first, "kin", () -> "free_greet".equals(stilled.company().shown()));
            meet(h, "kin", first, stilled, () -> greeted.getAsBoolean() && first.distanceToSqr(stilled) < 16);
        });
    }

    @GameTest(template = "empty5", batch = "far_kinlamp", timeoutTicks = 700)
    public static void aFirstBowsToAnOpenedWick(GameTestHelper h) {
        two(h, ModFirst.THE_FIRST.get(), ModCityFolk.WICK.get(), (first, wick) -> {
            opened(wick);
            meet(h, "kin_lamp", first, wick, () -> "free_greet".equals(wick.company().shown()) && first.distanceToSqr(wick) < 16);
        });
    }

    @GameTest(template = "empty5", batch = "far_bob", timeoutTicks = 800)
    public static void aScutterHopsUnderAPuffwisp(GameTestHelper h) {
        MobLifeWaterGameTests.field(h, 8);
        var s = put(h, ModPrey.SCUTTER.get(), 2.5, 1, -0.5);
        var p = put(h, ModPuffwisps.PUFFWISP.get(), 2.5, 3, 4.5);
        p.setNoAi(true);
        BooleanSupplier up = ever(h, s, "bob", () -> s.getY() > h.absoluteVec(new net.minecraft.world.phys.Vec3(0, 1.6, 0)).y);
        meet(h, "bob", s, p, () -> up.getAsBoolean() && s.onGround());
    }

    @GameTest(template = "empty5", batch = "far_lean", timeoutTicks = 700)
    public static void aScutterSleepsInTheLeeOfAYoked(GameTestHelper h) {
        leans(h);
    }

    /** The one that leads the others too, which otherwise never sleeps; and a fire near by doesn't draw it off. */
    @GameTest(template = "empty5", batch = "far_leanherd", timeoutTicks = 700)
    public static void itSleepsThereWithItsOwnKindAndAFireAbout(GameTestHelper h) {
        leans(h);
        put(h, ModPrey.SCUTTER.get(), 6.5, 1, -2.5);
        put(h, ModPrey.SCUTTER.get(), 0.5, 1, -3.5);
        h.setBlock(new BlockPos(8, 1, 1), Blocks.CAMPFIRE);
    }

    private static void leans(GameTestHelper h) {
        two(h, ModPrey.SCUTTER.get(), ModCityFolk.YOKED.get(), (s, yoked) -> {
            yoked.setOpen();
            var tag = new net.minecraft.nbt.CompoundTag();
            yoked.addAdditionalSaveData(tag);
            tag.putBoolean("Kneeling", true);
            yoked.readAdditionalSaveData(tag);
            h.runAfterDelay(5, () -> h.assertTrue(yoked.isKneeling(), "it does not kneel: " + tag));
            meet(h, "lean", s, yoked, () -> s.getPose() == Mind.DOZING && s.distanceToSqr(yoked) < 6);
        });
    }

    @GameTest(template = "empty5", batch = "far_whack", timeoutTicks = 900)
    public static void aYoungVaulterSpringsAtAShardmoleThatIsGone(GameTestHelper h) {
        two(h, ModVaulters.VAULTER.get(), ModPrey.SHARDMOLE.get(), (v, mole) -> {
            v.setBaby(true);
            double z = mole.getZ(), x = mole.getX();
            BooleanSupplier dig = ever(h, v, "whack", mole::burrowed);
            meet(h, "whack", v, mole, () -> dig.getAsBoolean() && !mole.burrowed() && Math.hypot(mole.getX() - x, mole.getZ() - z) > 1);
        });
    }

    @GameTest(template = "empty5", batch = "far_slime", timeoutTicks = 400)
    public static void aYoungVaulterPouncesAtASmallSlime(GameTestHelper h) {
        two(h, ModVaulters.VAULTER.get(), EntityType.SLIME, (v, slime) -> {
            v.setBaby(true);
            slime.setSize(1, true);
            meet(h, "slime", v, slime, ever(h, v, "slime", () -> !v.onGround() && v.distanceToSqr(slime) < 16));
        });
    }

    @GameTest(template = "empty5", batch = "far_duet", timeoutTicks = 700)
    public static void twoFrogsOfTwoWorldsCroakInTurn(GameTestHelper h) {
        two(h, ModTearPond.TEAR_FROG.get(), EntityType.FROG, (tear, frog) -> {
            int[] alone = new int[2], both = new int[1];
            h.onEachTick(() -> {
                boolean here = tear.getPose() == Pose.CROAKING, there = frog.getPose() == Pose.CROAKING;
                if (!Encounters.at(tear, "duet")) return;
                if (here != there) alone[here ? 0 : 1]++;
                else if (here && alone[0] > 0) both[0]++;
            });
            meet(h, "duet", tear, frog, () -> {
                // a frog's brain may start a croak at the end of a tick: it is stopped on the next
                if (both[0] > 8) h.fail("they croaked over each other for " + both[0] + " ticks");
                return alone[0] > 60 && alone[1] > 60 && !Encounters.at(tear, "duet") && frog.getPose() != Pose.CROAKING;
            });
        });
    }

    /** Somebody walks up in the middle of it: no sound, and a wild one is off to its pool. */
    @GameTest(template = "empty5", batch = "far_duethush", timeoutTicks = 500)
    public static void aFrogStartledOutOfADuetMakesForItsPool(GameTestHelper h) {
        MobLifeWaterGameTests.field(h, 14);
        BlockPos pool = new BlockPos(-3, 0, 0);
        h.setBlock(pool.below(), Blocks.END_STONE);
        h.setBlock(pool, io.github.rowena151.endoverhaul.registry.ModFluids.VOID_TEARS_BLOCK.get());
        TearFrog tear = ModTearPond.TEAR_FROG.get().create(h.getLevel()); // spawned by the helper it would count as kept
        tear.moveTo(h.absoluteVec(new Vec3(2.5, 1, 0.5)));
        h.getLevel().addFreshEntity(tear);
        Frog frog = put(h, EntityType.FROG, 2.5, 1, 2.3);
        Vec3 water = Vec3.atBottomCenterOf(h.absolutePos(pool));
        boolean[] hushed = {false};
        h.onEachTick(() -> {
            if (h.getTick() > 20 && !hushed[0] && !Encounters.at(tear, "duet")) Encounters.ask(tear, "duet", frog);
            if (h.getTick() < 100 || hushed[0] || tear.getPose() != Pose.CROAKING || !Encounters.at(tear, "duet")) return;
            hushed[0] = true;
            tear.chorus().hush();
        });
        h.succeedWhen(() -> {
            h.assertTrue(hushed[0], "they never croaked together");
            h.assertTrue(!Encounters.at(tear, "duet") && tear.getPose() != Pose.CROAKING, "it croaks on");
            h.assertTrue(tear.position().distanceTo(water) < 2.2, "it stays where it is, " + tear.position().distanceTo(water) + " from the pool");
            MobLifeWaterGameTests.clear(h);
        });
    }

    @GameTest(template = "empty5", batch = "far_fire", timeoutTicks = 500)
    public static void itSleepsByACampfire(GameTestHelper h) {
        MobLifeWaterGameTests.field(h, 8);
        h.setBlock(new BlockPos(2, 1, 6), Blocks.CAMPFIRE);
        var s = put(h, ModPrey.SCUTTER.get(), 2.5, 1, 0.5);
        h.onEachTick(() -> {
            if (h.getTick() % 40 == 10 && s.getPose() != Mind.DOZING) Minds.of(s).settle();
        });
        h.succeedWhen(() -> {
            double off = s.position().subtract(h.absoluteVec(new net.minecraft.world.phys.Vec3(2.5, 1, 6.5))).horizontalDistance();
            h.assertTrue(s.getPose() == Mind.DOZING && off < 3.2, "in pose " + s.getPose() + ", " + off + " from the fire");
            h.assertTrue(s.getHealth() == s.getMaxHealth() && off > 0.9, "it burnt itself");
            MobLifeWaterGameTests.clear(h);
        });
    }

    /** The rain falls where the sky's light reaches, and that comes from another thread: a creature put down before it could find the roof without having seen any rain. */
    private static void inTheRain(GameTestHelper h, net.minecraft.world.entity.EntityType<? extends net.minecraft.world.entity.PathfinderMob> kind, java.util.function.BiConsumer<net.minecraft.world.entity.PathfinderMob, Integer> check) {
        for (int x = -2; x <= 6; x++) for (int z = -2; z <= 9; z++) if (x == -2 || x == 6 || z == -2 || z == 9) // or it strolls off the edge
            for (int y = 1; y < 3; y++) h.setBlock(new BlockPos(x, y, z), Blocks.BARRIER);
        h.getLevel().setWeatherParameters(0, 6000, true, false);
        h.getLevel().setRainLevel(1);
        net.minecraft.world.entity.PathfinderMob[] s = new net.minecraft.world.entity.PathfinderMob[1];
        CaveGameTests.stepped(h, () -> h.getLevel().isRainingAt(h.absolutePos(new BlockPos(2, 2, 1))), () -> s[0] = put(h, kind, 2.5, 1, 1.5), t -> check.accept(s[0], t));
    }

    /** One that is kept from its way there tries again about once in 200 ticks: time enough for several tries. */
    @GameTest(template = "empty5", batch = "far_rain", timeoutTicks = 3000)
    public static void itLooksUpAtTheRainAndFindsARoof(GameTestHelper h) {
        MobLifeWaterGameTests.field(h, 8);
        for (int x = -3; x <= 7; x++) for (int z = 5; z <= 9; z++) h.setBlock(new BlockPos(x, 4, z), Blocks.OAK_PLANKS);
        boolean[] looked = {false};
        inTheRain(h, ModPrey.SCUTTER.get(), (s, t) -> {
            looked[0] |= s.getPose() == Mind.ALERT && s.getXRot() < -30;
            boolean wet = h.getLevel().isRainingAt(s.blockPosition().above());
            boolean seeks = MobLifeGameTests.doing(s, "Rain");
            if (!wet && !(looked[0] && seeks)) { // it only strolled in: out again
                var out = h.absoluteVec(new net.minecraft.world.phys.Vec3(2.5, 1, 1.5));
                s.getNavigation().stop();
                s.moveTo(out.x, out.y, out.z);
            }
            h.assertTrue(looked[0], "it never looked up: " + s.getXRot() + ", raining on it " + wet);
            h.assertTrue(!wet, "it stands in the rain");
            h.assertTrue(seeks, "it came under the roof by chance");
            MobLifeWaterGameTests.clear(h);
        });
    }

    /** A roof behind a wall is none: it looks up, and goes on with what it did instead of standing at the wall. */
    @GameTest(template = "empty5", batch = "far_rain_wall", timeoutTicks = 600)
    public static void aRoofBehindAWallKeepsNobodyInTheRain(GameTestHelper h) {
        MobLifeWaterGameTests.field(h, 8);
        for (int x = -3; x <= 7; x++) for (int z = 5; z <= 9; z++) h.setBlock(new BlockPos(x, 4, z), Blocks.OAK_PLANKS);
        for (int x = -2; x <= 6; x++) for (int y = 1; y < 5; y++) h.setBlock(new BlockPos(x, y, 4), Blocks.BARRIER);
        int[] since = {0};
        inTheRain(h, ModPrey.SCUTTER.get(), (s, t) -> {
            if (since[0] == 0 && s.getPose() == Mind.ALERT && s.getXRot() < -30) since[0] = t;
            h.assertTrue(since[0] > 0 && t > since[0] + io.github.rowena151.endoverhaul.config.MobLifeConfig.rainLookTicks() + 20, "it has not looked up yet, or not long ago: " + since[0] + ", " + t);
            h.assertTrue(!MobLifeGameTests.doing(s, "Rain"), "it still makes for the roof it can't reach");
            h.assertTrue(t < since[0] + 200, "it stood in the rain for a roof it can't reach until tick " + t + ", from " + since[0]);
            MobLifeWaterGameTests.clear(h);
        });
    }

    /** Also when the test failed. */
    /** Not for one that climbs: it goes over the wall. */
    @GameTest(template = "empty5", batch = "far_rain_climb", timeoutTicks = 900)
    public static void aChorusCrawlerClimbsAWallToARoof(GameTestHelper h) {
        MobLifeWaterGameTests.field(h, 8);
        for (int x = -3; x <= 7; x++) for (int z = 5; z <= 9; z++) h.setBlock(new BlockPos(x, 6, z), Blocks.OAK_PLANKS);
        for (int x = -2; x <= 6; x++) for (int y = 1; y < 3; y++) h.setBlock(new BlockPos(x, y, 4), Blocks.END_STONE_BRICKS);
        boolean[] looked = {false};
        inTheRain(h, io.github.rowena151.endoverhaul.registry.ModCrawlers.CHORUS_CRAWLER.get(), (s, t) -> {
            looked[0] |= MobLifeGameTests.doing(s, "Rain");
            h.assertTrue(looked[0], "it never minded the rain");
            h.assertTrue(!h.getLevel().isRainingAt(s.blockPosition().above()), "it stands in the rain at " + s.position().subtract(h.absoluteVec(new net.minecraft.world.phys.Vec3(2.5, 1, 1.5))));
            MobLifeWaterGameTests.clear(h);
        });
    }

    @AfterBatch(batch = "far_rain_climb")
    public static void dryAsWell(ServerLevel level) {
        dry(level);
    }

    @AfterBatch(batch = "far_rain_wall")
    public static void dryToo(ServerLevel level) {
        dry(level);
    }

    @AfterBatch(batch = "far_rain")
    public static void dry(ServerLevel level) {
        level.setWeatherParameters(6000, 0, false, false);
        level.setRainLevel(0);
    }

    private static long day;
    private static boolean runs;

    @AfterBatch(batch = "far_sun")
    public static void asItWas(ServerLevel level) {
        level.setDayTime(day);
        level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(runs, level.getServer());
    }

    @GameTest(template = "empty5", batch = "far_sun", timeoutTicks = 500)
    public static void itWatchesTheSunComeUp(GameTestHelper h) {
        MobLifeWaterGameTests.field(h, 8);
        var s = put(h, ModPrey.SCUTTER.get(), 2.5, 1, 1.5);
        day = h.getLevel().getDayTime();
        var rule = h.getLevel().getGameRules().getRule(GameRules.RULE_DAYLIGHT);
        runs = rule.get();
        rule.set(true, h.getLevel().getServer());
        h.getLevel().setDayTime(23200);
        int[] looked = {0};
        h.onEachTick(() -> {
            if (s.getLookAngle().x > 0.9 && s.getNavigation().isDone()) looked[0]++;
        });
        h.succeedWhen(() -> {
            h.assertTrue(looked[0] > 60, "it looks " + s.getLookAngle());
            MobLifeWaterGameTests.clear(h);
        });
    }

    @GameTest(template = "empty5", batch = "far_ferry", timeoutTicks = 900)
    public static void aFrogRidesOnAKnucklebone(GameTestHelper h) {
        two(h, ModTearPond.TEAR_FROG.get(), ModBoneShoals.KNUCKLEBONE.get(), (frog, crab) -> {
            BooleanSupplier up = ever(h, frog, "ferry", () -> Math.abs(frog.getY() - crab.getBoundingBox().maxY) < 0.1 && frog.distanceToSqr(crab) < 1);
            Vec3[] from = {null}; // where it was mounted
            BooleanSupplier carried = ever(h, frog, "ferry", () -> {
                if (!up.getAsBoolean()) return false;
                if (from[0] == null) from[0] = crab.position();
                return frog.getY() > crab.getY() + 0.5 && crab.position().distanceTo(from[0]) > 1.5;
            });
            meet(h, "ferry", frog, crab, () -> up.getAsBoolean() && carried.getAsBoolean() && !Encounters.at(frog, "ferry") && frog.onGround());
        });
    }

    /** The crab shuts under a frog in the middle of its hop: the frog comes down and is itself again. */
    @GameTest(template = "empty5", batch = "far_ferry_shut", timeoutTicks = 900)
    public static void aFrogStoppedInItsHopStandsAgain(GameTestHelper h) {
        two(h, ModTearPond.TEAR_FROG.get(), ModBoneShoals.KNUCKLEBONE.get(), (frog, crab) -> {
            boolean[] hopped = {false};
            h.onEachTick(() -> {
                if (hopped[0] || !Encounters.at(frog, "ferry") || frog.getPose() != net.minecraft.world.entity.Pose.LONG_JUMPING) return;
                hopped[0] = true;
                crab.hide(60);
            });
            meet(h, "ferry", frog, crab, () -> hopped[0] && !Encounters.at(frog, "ferry") && frog.onGround() && frog.getPose() != net.minecraft.world.entity.Pose.LONG_JUMPING);
        });
    }

    /** A noise is worth more to a Hushed Peeled than its guide. */
    @GameTest(template = "empty5", batch = "far_lead_noise", timeoutTicks = 900)
    public static void aNoiseEndsTheLeading(GameTestHelper h) {
        two(h, io.github.rowena151.endoverhaul.registry.ModVariants.HUSHED_PEELED.get(), io.github.rowena151.endoverhaul.registry.ModPeeled.PEELED.get(), (blind, guide) -> {
            boolean[] heard = {false};
            h.onEachTick(() -> {
                if (heard[0] || !Encounters.at(blind, "lead")) return;
                heard[0] = true;
                blind.noise(blind.position().add(6, 0, 0));
            });
            meet(h, "lead", blind, guide, () -> heard[0] && blind.heard() != null && !Encounters.at(blind, "lead") && blind.position().distanceTo(blind.heard()) < 3);
        });
    }

    @GameTest(template = "empty5", batch = "far_lead", timeoutTicks = 1800)
    public static void aPeeledLeadsABlindOne(GameTestHelper h) {
        two(h, io.github.rowena151.endoverhaul.registry.ModVariants.HUSHED_PEELED.get(), io.github.rowena151.endoverhaul.registry.ModPeeled.PEELED.get(), (blind, guide) -> {
            BooleanSupplier apart = ever(h, blind, "lead", () -> guide.distanceTo(blind) > 4);
            boolean[] found = {false};
            h.onEachTick(() -> found[0] |= apart.getAsBoolean() && Encounters.at(blind, "lead") && guide.distanceTo(blind) < 2);
            meet(h, "lead", blind, guide, () -> found[0] && !Encounters.at(blind, "lead"));
        });
    }

    /** A light worth staying by turns up in the middle of it: the mote thinks again where to go, and nothing breaks. */
    @GameTest(template = "empty5", batch = "far_reach_rod", timeoutTicks = 900)
    public static void aRodBesideAMoteThatIsDrawn(GameTestHelper h) {
        two(h, io.github.rowena151.endoverhaul.registry.ModPeeled.PEELED.get(), io.github.rowena151.endoverhaul.registry.ModMotes.VOID_MOTE.get(), (peeled, mote) -> {
            boolean[] set = {false};
            h.onEachTick(() -> {
                if (set[0] || !Encounters.at(peeled, "reach") || mote.distanceTo(peeled) > 4) return;
                set[0] = true;
                h.setBlock(2, 1, 2, net.minecraft.world.level.block.Blocks.END_ROD);
            });
            meet(h, "reach", peeled, mote, () -> set[0] && mote.perch() != null && mote.isAlive());
        });
    }

    @GameTest(template = "empty5", batch = "far_reach", timeoutTicks = 1500)
    public static void aMoteGoesRoundAPeeledsHead(GameTestHelper h) {
        two(h, io.github.rowena151.endoverhaul.registry.ModPeeled.PEELED.get(), io.github.rowena151.endoverhaul.registry.ModMotes.VOID_MOTE.get(), (peeled, mote) -> {
            java.util.Set<Integer> sides = new java.util.HashSet<>();
            h.onEachTick(() -> {
                if (Encounters.at(peeled, "reach") && mote.position().distanceTo(peeled.getEyePosition()) < 1.8)
                    sides.add((int) Math.floor(Math.atan2(mote.getZ() - peeled.getZ(), mote.getX() - peeled.getX()) / (Math.PI / 2)));
            });
            meet(h, "reach", peeled, mote, () -> {
                h.assertTrue(sides.isEmpty() || sides.size() == 4 || h.getTick() < 1480, "it went round only " + sides + ", mote " + mote.position() + " of " + peeled.position());
                return sides.size() == 4;
            });
        });
    }

    @GameTest(template = "empty5", batch = "small_fence", timeoutTicks = 900)
    public static void aScutterGoesRoundAnother(GameTestHelper h) {
        two(h, ModPrey.SCUTTER.get(), ModPrey.SCUTTER.get(), (a, b) -> {
            java.util.Set<Integer> sides = new java.util.HashSet<>();
            h.onEachTick(() -> {
                if (Encounters.at(a, "fence") && a.distanceTo(b) < 1.6) sides.add((int) Math.floor(Math.atan2(a.getZ() - b.getZ(), a.getX() - b.getX()) / (Math.PI / 2)));
            });
            meet(h, "fence", a, b, () -> sides.size() == 4 && !Encounters.at(a, "fence"));
        });
    }

    @GameTest(template = "empty5", batch = "small_clamber", timeoutTicks = 900)
    public static void aScutterSitsOnAnotherAndIsShakenOff(GameTestHelper h) {
        two(h, ModPrey.SCUTTER.get(), ModPrey.SCUTTER.get(), (a, b) -> {
            BooleanSupplier up = ever(h, a, "clamber", () -> a.getY() > b.getY() + 0.3 && a.distanceTo(b) < 0.6);
            meet(h, "clamber", a, b, () -> up.getAsBoolean() && a.onGround() && Math.abs(a.getY() - b.getY()) < 0.1 && !Encounters.at(a, "clamber"));
        });
    }

    @GameTest(template = "empty5", batch = "small_tussle", timeoutTicks = 900)
    public static void twoShardmolesPushEachOther(GameTestHelper h) {
        two(h, ModPrey.SHARDMOLE.get(), ModPrey.SHARDMOLE.get(), (a, b) -> {
            int[] near = {0};
            h.onEachTick(() -> {
                if (Encounters.at(a, "tussle") && a.distanceTo(b) < 1.4) near[0]++;
            });
            meet(h, "tussle", a, b, () -> near[0] > 120 && !Encounters.at(a, "tussle"));
        });
    }

    @GameTest(template = "empty5", batch = "crawler_spar", timeoutTicks = 900)
    public static void twoSeamCrawlersSpar(GameTestHelper h) {
        two(h, io.github.rowena151.endoverhaul.registry.ModCaves.SEAM_CRAWLER.get(), io.github.rowena151.endoverhaul.registry.ModCaves.SEAM_CRAWLER.get(), (a, b) -> {
            int[] near = {0};
            h.onEachTick(() -> {
                if (Encounters.at(a, "spar") && a.distanceTo(b) < 2.0 && !backTo(b, a)) near[0]++;
            });
            meet(h, "spar", a, b, () -> near[0] > 90 && !Encounters.at(a, "spar"));
        });
    }

    @GameTest(template = "empty5", batch = "crawler_tend", timeoutTicks = 900)
    public static void aChimeCrawlerTendsAnother(GameTestHelper h) {
        two(h, io.github.rowena151.endoverhaul.registry.ModUnder.CHIME_CRAWLER.get(), io.github.rowena151.endoverhaul.registry.ModUnder.CHIME_CRAWLER.get(), (a, b) -> {
            int[] near = {0};
            h.onEachTick(() -> {
                if (Encounters.at(a, "tend") && a.distanceTo(b) < 2.2 && backTo(a, b)) near[0]++;
            });
            meet(h, "tend", a, b, () -> near[0] > 90 && !Encounters.at(a, "tend"));
        });
    }

    @GameTest(template = "empty5", batch = "crawler_tread", timeoutTicks = 900)
    public static void aChainboundCrawlerStandsOnAnothersChain(GameTestHelper h) {
        two(h, io.github.rowena151.endoverhaul.registry.ModKeeperCompanions.CHAINBOUND_CRAWLER.get(), io.github.rowena151.endoverhaul.registry.ModKeeperCompanions.CHAINBOUND_CRAWLER.get(), (a, b) -> {
            int[] near = {0};
            h.onEachTick(() -> {
                if (Encounters.at(a, "tread") && a.distanceTo(b) < 2.7 && backTo(a, b)) near[0]++;
            });
            meet(h, "tread", a, b, () -> near[0] > 90 && !Encounters.at(a, "tread"));
        });
    }

    @GameTest(template = "empty5", batch = "crawler_antennae", timeoutTicks = 900)
    public static void twoChorusCrawlersCrossAntennae(GameTestHelper h) {
        two(h, io.github.rowena151.endoverhaul.registry.ModCrawlers.CHORUS_CRAWLER.get(), io.github.rowena151.endoverhaul.registry.ModCrawlers.CHORUS_CRAWLER.get(), (a, b) -> {
            int[] near = {0};
            h.onEachTick(() -> {
                if (Encounters.at(a, "antennae") && a.distanceTo(b) < 1.8 && !backTo(b, a)) near[0]++;
            });
            meet(h, "antennae", a, b, () -> near[0] > 90 && !Encounters.at(a, "antennae"));
        });
    }

    @GameTest(template = "empty5", batch = "crawler_tug", timeoutTicks = 900)
    public static void twoKnucklebonesPullClaws(GameTestHelper h) {
        two(h, io.github.rowena151.endoverhaul.registry.ModBoneShoals.KNUCKLEBONE.get(), io.github.rowena151.endoverhaul.registry.ModBoneShoals.KNUCKLEBONE.get(), (a, b) -> {
            int[] near = {0};
            h.onEachTick(() -> {
                if (Encounters.at(a, "tug") && a.distanceTo(b) < 2.4 && !backTo(b, a)) near[0]++;
            });
            meet(h, "tug", a, b, () -> near[0] > 90 && !Encounters.at(a, "tug"));
        });
    }

    private static boolean backTo(Mob who, Mob from) {
        return Vec3.directionFromRotation(0, who.yBodyRot).dot(from.position().subtract(who.position())) < 0;
    }

    @GameTest(template = "empty5", batch = "small_spiral", timeoutTicks = 900)
    public static void twoMothsGoUpRoundEachOther(GameTestHelper h) {
        two(h, ModPrey.CHORUS_MOTH.get(), ModPrey.CHORUS_MOTH.get(), (a, b) -> {
            double[] from = {0};
            int[] near = {0};
            h.onEachTick(() -> {
                if (!Encounters.at(a, "spiral")) return;
                if (near[0] == 0) from[0] = a.getY();
                if (a.distanceTo(b) < 2.3) near[0]++;
            });
            BooleanSupplier high = ever(h, a, "spiral", () -> near[0] > 100 && a.getY() > from[0] + 1.5);
            meet(h, "spiral", a, b, high);
        });
    }

    @GameTest(template = "empty5", batch = "city_under", timeoutTicks = 900)
    public static void aShelllessGetsInUnderAnother(GameTestHelper h) {
        two(h, ModShellless.SHELLLESS.get(), ModShellless.SHELLLESS.get(), (a, b) -> {
            int[] near = {0};
            h.onEachTick(() -> {
                if (Encounters.at(a, "under") && a.distanceTo(b) < 1) near[0]++;
            });
            meet(h, "under", a, b, () -> near[0] > 100 && !Encounters.at(a, "under"));
        });
    }

    /** Shut at its post: it knocks back, and stays shut, where and as it sat. */
    @GameTest(template = "empty5", batch = "city_lodger", timeoutTicks = 900)
    public static void aShelllessKnocksAtAShellward(GameTestHelper h) {
        two(h, ModShellless.SHELLLESS.get(), io.github.rowena151.endoverhaul.registry.ModKeeperCompanions.SHELLWARD.get(), (a, b) -> {
            float yaw = b.getYRot();
            BooleanSupplier near = ever(h, a, "lodger", () -> a.distanceTo(b) < 1.2), off = ever(h, a, "lodger", () -> near.getAsBoolean() && a.distanceTo(b) > 1.4);
            meet(h, "lodger", a, b, () -> off.getAsBoolean() && !Encounters.at(a, "lodger") && !b.isAwake() && Math.abs(net.minecraft.util.Mth.wrapDegrees(b.getYRot() - yaw)) < 1);
        });
    }

    @GameTest(template = "empty5", batch = "city_porter", timeoutTicks = 900)
    public static void aWickLooksIntoAYokedsBasket(GameTestHelper h) {
        two(h, ModCityFolk.WICK.get(), ModCityFolk.YOKED.get(), (a, b) -> {
            opened(a);
            b.setOpen();
            int[] near = {0};
            h.onEachTick(() -> {
                if (Encounters.at(a, "porter") && a.distanceTo(b) < 2.4) near[0]++;
            });
            meet(h, "porter", a, b, () -> near[0] > 90 && !Encounters.at(a, "porter"));
        });
    }

    @GameTest(template = "empty5", batch = "city_palms", timeoutTicks = 900)
    public static void twoFreeStilledLayTheirHandsTogether(GameTestHelper h) {
        two(h, ModCityFolk.STILLED.get(), ModCityFolk.STILLED.get(), (a, b) -> {
            freed(a);
            freed(b);
            int[] near = {0};
            h.onEachTick(() -> {
                if (Encounters.at(a, "palms") && a.distanceTo(b) < 2.2) near[0]++;
            });
            meet(h, "palms", a, b, () -> near[0] > 120 && !Encounters.at(a, "palms"));
        });
    }

    @GameTest(template = "empty5", batch = "city_inspect", timeoutTicks = 900)
    public static void theCustodianLooksOverOneInIrons(GameTestHelper h) {
        two(h, ModCustodian.CUSTODIAN.get(), ModCityFolk.STILLED.get(), (a, b) -> {
            a.setDomainKey(io.github.rowena151.endoverhaul.city.EndCities.NO_DOMAIN);
            int[] near = {0};
            h.onEachTick(() -> {
                if (Encounters.at(a, "inspect") && a.distanceTo(b) < 2.2) near[0]++;
            });
            meet(h, "inspect", a, b, () -> near[0] > 120 && !Encounters.at(a, "inspect") && !b.isFree());
        });
    }
}
