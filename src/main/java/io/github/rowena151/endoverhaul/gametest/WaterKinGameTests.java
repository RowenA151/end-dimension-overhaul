package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.WaterKinConfig;
import io.github.rowena151.endoverhaul.registry.ModWaterKin;
import io.github.rowena151.endoverhaul.registry.ModWorldgen;
import io.github.rowena151.endoverhaul.waterkin.Bellfish;
import io.github.rowena151.endoverhaul.waterkin.Deepwisp;
import io.github.rowena151.endoverhaul.waterkin.Reedlance;
import io.github.rowena151.endoverhaul.waterkin.Tideray;
import io.github.rowena151.endoverhaul.waterkin.WaterKin;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The water kin of the Hanging Waters (docs/21), in a tank. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class WaterKinGameTests {
    /** The tank's inside runs from 1 to this, its water from 2 to {@link #TOP}. */
    private static final int SIDE = 13, TOP = 11;

    private static void tank(GameTestHelper h) {
        for (BlockPos p : BlockPos.betweenClosed(0, 1, 0, SIDE + 1, TOP + 1, SIDE + 1)) {
            boolean wall = p.getX() == 0 || p.getZ() == 0 || p.getX() > SIDE || p.getZ() > SIDE;
            if (p.getY() == 1) h.setBlock(p, Blocks.END_STONE);
            else if (wall) h.setBlock(p, Blocks.GLASS);
            else if (p.getY() <= TOP) h.setBlock(p, Blocks.WATER);
        }
    }

    private static <T extends Mob> T put(GameTestHelper h, EntityType<T> type, double x, double y, double z) {
        T e = h.spawn(type, BlockPos.containing(x, y, z));
        e.moveTo(h.absoluteVec(new Vec3(x, y, z)));
        e.setPersistenceRequired();
        return e;
    }

    /** Left to themselves for half a minute, none of them ends up out of the water, and each gets about. */
    @GameTest(template = "empty27", timeoutTicks = 700)
    public static void waterKinKeepToTheWater(GameTestHelper h) {
        tank(h);
        WaterKin[] all = {put(h, ModWaterKin.TIDERAY.get(), 4, 5, 4), put(h, ModWaterKin.REEDLANCE.get(), 10, 6, 10), put(h, ModWaterKin.DEEPWISP.get(), 7, 5, 10), put(h, ModWaterKin.BELLFISH.get(), 4, 5, 10)};
        double[] gone = new double[all.length];
        int[] sank = {0};
        boolean[] tilted = {false};
        Vec3[] was = java.util.Arrays.stream(all).map(WaterKin::position).toArray(Vec3[]::new);
        h.onEachTick(() -> {
            for (int i = 0; i < all.length; i++) {
                gone[i] += all[i].position().distanceTo(was[i]);
                if (i == 2 && all[i].getY() - was[i].y < -0.012) sank[0]++;
                if (i < 2 && Math.abs(all[i].getXRot()) > 8) tilted[0] = true;
                was[i] = all[i].position();
                if (all[i].tickCount > 3) h.assertTrue(all[i].isInWater(), all[i].getType() + " left the water at " + h.relativeVec(was[i]));
            }
        });
        h.runAfterDelay(600, () -> {
            for (int i = 0; i < all.length; i++) h.assertTrue(gone[i] > 4, all[i].getType() + " only went " + gone[i] + " blocks");
            h.assertTrue(sank[0] > 100, "the Deepwisp sank for only " + sank[0] + " of 600 ticks");
            h.assertTrue(tilted[0], "none of them ever pitched up or down");
            h.succeed();
        });
    }

    /** What swims over a Deepwisp's bell is thrown up; one that is beside it isn't. */
    @GameTest(template = "empty27", timeoutTicks = 100)
    public static void aDeepwispThrowsUpWhatIsOverIt(GameTestHelper h) {
        tank(h);
        Deepwisp w = put(h, ModWaterKin.DEEPWISP.get(), 7, 3, 7);
        LivingEntity over = put(h, EntityType.COD, 7, 3 + w.getBbHeight() + 0.1, 7), beside = put(h, EntityType.COD, 11, 5, 7);
        h.runAfterDelay(2, () -> {
            over.moveTo(w.getX(), w.getBoundingBox().maxY + 0.05, w.getZ());
            over.setDeltaMovement(Vec3.ZERO);
            w.toss(h.getLevel());
            h.assertTrue(over.getDeltaMovement().y > 0.5, "it only rose at " + over.getDeltaMovement().y);
            h.assertTrue(beside.getDeltaMovement().y < 0.5, "it threw one beside it too");
            over.moveTo(w.getX(), w.getBoundingBox().maxY + 0.05, w.getZ());
            over.setDeltaMovement(Vec3.ZERO);
            over.setShiftKeyDown(true);
            h.assertValueEqual(w.toss(h.getLevel()), 0, "thrown while sneaking");
            h.succeed();
        });
    }

    /** Its threads hurt and slow what is under the bell, but not another Deepwisp. */
    @GameTest(template = "empty27", timeoutTicks = 100)
    public static void aDeepwispsThreadsSting(GameTestHelper h) {
        tank(h);
        Deepwisp w = put(h, ModWaterKin.DEEPWISP.get(), 7, 5, 7), kin = put(h, ModWaterKin.DEEPWISP.get(), 7, 5, 7);
        LivingEntity squid = put(h, EntityType.SQUID, 7, 5, 7);
        w.sting(h.getLevel());
        h.assertTrue(squid.getHealth() < squid.getMaxHealth(), "no sting");
        h.assertTrue(squid.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "no slowness");
        h.assertTrue(kin.getHealth() == kin.getMaxHealth(), "it stung its own kind");
        h.succeed();
    }

    /** A swimmer in a swimming Tideray's wake gets Dolphin's Grace; one just standing in the water doesn't. */
    @GameTest(template = "empty27", timeoutTicks = 100)
    public static void aTiderayTowsASwimmer(GameTestHelper h) {
        tank(h);
        Tideray r = put(h, ModWaterKin.TIDERAY.get(), 7, 5, 7);
        var p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.moveTo(r.position().add(1.5, 0, 0));
        r.setDeltaMovement(0.1, 0, 0);
        r.tow(h.getLevel());
        h.assertFalse(p.hasEffect(MobEffects.DOLPHINS_GRACE), "towed without swimming");
        p.setSwimming(true);
        r.tow(h.getLevel());
        h.assertTrue(p.hasEffect(MobEffects.DOLPHINS_GRACE) && r.towing(), "no tow");
        p.discard();
        h.succeed();
    }

    /** A Tideray lies down on the reef, and lifts off when a player comes close. */
    @GameTest(template = "empty27", timeoutTicks = 1500)
    public static void aTiderayRestsAndStirs(GameTestHelper h) {
        tank(h);
        Tideray r = put(h, ModWaterKin.TIDERAY.get(), 7, 4, 7);
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(r.resting(), "it never lay down"))
                .thenExecute(() -> h.assertTrue(r.getY() - h.absolutePos(new BlockPos(0, 2, 0)).getY() < 0.2, "it rests in open water at " + h.relativeVec(r.position())))
                .thenExecute(() -> {
                    var p = h.makeMockServerPlayerInLevel();
                    p.setGameMode(GameType.SURVIVAL);
                    p.moveTo(r.position().add(1.5, 0, 0));
                })
                .thenWaitUntil(() -> h.assertFalse(r.resting(), "it lies there still"))
                .thenExecute(() -> h.getLevel().getPlayers(p -> p.distanceToSqr(r) < 100).forEach(net.minecraft.world.entity.Entity::discard))
                .thenSucceed();
    }

    /** A Reedlance hangs upright by a stand of tendrils, and swallows a wild fish that comes near; a named one is safe. */
    @GameTest(template = "empty27", timeoutTicks = 1500)
    public static void aReedlanceLurksAndStrikes(GameTestHelper h) {
        tank(h);
        // a stand of them, as they grow
        for (int i = 0; i < 9; i++) for (int y = 2; y < 8; y++) h.setBlock(new BlockPos(5 + i % 3 * 2, y, 5 + i / 3 * 2), ModWorldgen.VOID_TENDRIL.get().defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, true));
        Reedlance l = put(h, ModWaterKin.REEDLANCE.get(), 10, 4, 10);
        var pet = put(h, EntityType.COD, 3, 4, 3);
        var wild = h.spawn(EntityType.COD, new BlockPos(5, 5, 5));
        wild.setNoAi(true);
        pet.setNoAi(true);
        wild.setPersistenceRequired();
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(l.state() == Reedlance.LURKS, "it never took cover"))
                .thenExecute(() -> {
                    h.assertTrue(l.getBbHeight() > 2, "it hangs in cover but its box lies flat");
                    h.assertFalse(l.hunt(h.getLevel()), "it hunts fish that were kept");
                    var bucketed = new net.minecraft.world.entity.animal.Cod(EntityType.COD, h.getLevel());
                    bucketed.setFromBucket(true);
                    h.assertTrue(bucketed.requiresCustomPersistence() && !bucketed.isPersistenceRequired(), "a bucketed fish is told apart some other way now");
                    wild.discard();
                    var f = new net.minecraft.world.entity.animal.Cod(EntityType.COD, h.getLevel());
                    f.moveTo(l.position().add(h.relativeVec(l.position()).x > 7 ? -2 : 2, 1, 0));
                    f.setNoAi(true);
                    h.getLevel().addFreshEntity(f);
                    f.baseTick(); // now it knows it is in water; left alone it may despawn, with a player of another test far off
                    if (l.state() == Reedlance.LURKS) h.assertTrue(l.hunt(h.getLevel()), "it lets a wild fish by: " + h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.animal.Cod.class, l.getBoundingBox().inflate(6)).stream()
                            .map(c -> h.relativeVec(c.position()) + " wet " + c.isInWater() + " seen " + l.hasLineOfSight(c) + " kept " + c.isPersistenceRequired()).toList() + " from " + h.relativeVec(l.position()));
                })
                .thenWaitUntil(() -> h.assertTrue(h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.animal.Cod.class, l.getBoundingBox().inflate(6), c -> !c.isPersistenceRequired()).isEmpty(), "it never caught the fish"))
                .thenSucceed();
    }

    /** A Bellfish comes to a drowning swimmer, gives them its air once, and fills up again at the surface. */
    @GameTest(template = "empty27", timeoutTicks = 800)
    public static void aBellfishGivesItsAir(GameTestHelper h) {
        tank(h);
        Bellfish b = put(h, ModWaterKin.BELLFISH.get(), 4, 5, 4);
        var p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.setNoGravity(true);
        boolean[] given = {false};
        p.moveTo(h.absoluteVec(new Vec3(9, 4, 4)));
        h.startSequence()
                .thenExecuteFor(400, () -> {
                    // a mock player isn't ticked: hold them there, under water and short of air until they are helped
                    p.baseTick();
                    if (b.full()) p.setAirSupply(60);
                })
                .thenExecute(() -> h.assertTrue(given[0], "it never gave its air"))
                .thenSucceed();
        h.onEachTick(() -> {
            if (!b.full() && !given[0]) {
                given[0] = true;
                h.assertTrue(p.getAirSupply() > 250, "it spent its air on nobody: " + p.getAirSupply());
                h.assertFalse(b.give(p), "it gave twice");
                p.discard();
            }
        });
    }

    /** A spent Bellfish goes straight up and gulps its brow full, and stays in the water doing it, also under a low cave roof. */
    @GameTest(template = "empty27", timeoutTicks = 200)
    public static void aSpentBellfishRefillsAtTheSurface(GameTestHelper h) {
        tank(h);
        for (BlockPos p : BlockPos.betweenClosed(1, TOP + 3, 1, SIDE, TOP + 3, SIDE)) h.setBlock(p, Blocks.END_STONE);
        Bellfish b = put(h, ModWaterKin.BELLFISH.get(), 7, 3, 7);
        b.setFull(false);
        h.succeedWhen(() -> {
            h.assertTrue(b.full(), "still out of air at " + h.relativeVec(b.position()));
            h.assertTrue(h.relativeVec(b.position()).y > TOP - 1, "it filled up under water at " + h.relativeVec(b.position()));
            h.assertTrue(b.isInWater(), "it left the water");
        });
    }

    /** Frightened, a Bellfish hides among a Deepwisp's threads, and isn't stung. */
    @GameTest(template = "empty27", timeoutTicks = 300)
    public static void aBellfishSheltersUnderADeepwisp(GameTestHelper h) {
        tank(h);
        Deepwisp w = put(h, ModWaterKin.DEEPWISP.get(), 11, 5, 11);
        w.setNoAi(true);
        Bellfish b = put(h, ModWaterKin.BELLFISH.get(), 5, 5, 5);
        h.runAfterDelay(5, () -> b.scare(h.absoluteVec(new Vec3(3, 5, 3))));
        h.succeedWhen(() -> {
            h.assertTrue(b.distanceTo(w) < 1.5, "it is " + b.distanceTo(w) + " off");
            h.assertValueEqual(w.sting(h.getLevel()), 0, "stings");
        });
    }

    /** One of them hurt: its kind bolts with it. */
    @GameTest(template = "empty27", timeoutTicks = 100)
    public static void waterKinBoltTogether(GameTestHelper h) {
        tank(h);
        Tideray a = put(h, ModWaterKin.TIDERAY.get(), 6, 6, 7), b = put(h, ModWaterKin.TIDERAY.get(), 9, 6, 7);
        h.runAfterDelay(5, () -> a.hurt(h.getLevel().damageSources().generic(), 1));
        h.succeedWhen(() -> h.assertTrue(b.getDeltaMovement().length() > WaterKinConfig.tideraySpeed() * 1.4, "the other one goes on as before"));
    }

    /** One that is calm starts when somebody comes up; two greet each other; a game spreads to those beside it, but not to a frightened one. */
    @GameTest(template = "empty27", timeoutTicks = 200, batch = "waterkincompany")
    public static void waterKinKeepCompany(GameTestHelper h) {
        tank(h);
        Bellfish[] b = new Bellfish[4];
        for (int i = 0; i < b.length; i++) b[i] = put(h, ModWaterKin.BELLFISH.get(), 5 + i, 6, 7);
        var p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.moveTo(h.absoluteVec(new Vec3(7, 6, 5)));
        java.util.Set<Bellfish> noticed = new java.util.HashSet<>(); // kept as it goes: what one does about you can be over before the last looks up
        h.onEachTick(() -> {
            for (Bellfish f : b) if ("perk".equals(f.company().shown()) || f.company().signalled(40) || io.github.rowena151.endoverhaul.alive.antic.Antics.at(f) != null) noticed.add(f);
        });
        h.runAfterDelay(45, () -> {
            for (Bellfish f : b) h.assertTrue(noticed.contains(f), "one took no notice of somebody who comes up: " + f.company().shown() + ", calm " + f.calm() + ", age " + f.tickCount + ", at " + h.relativeVec(f.position()));
            p.discard();
            greeting(h, b, 5, () -> {
                h.assertValueEqual(b[0].company().shown(), "greet", "it");
                h.assertValueEqual(b[1].company().shown(), "greet", "the one beside it");
                h.assertFalse("greet".equals(b[3].company().shown()), "one farther off greeted too");
                b[2].scare(b[2].position().add(3, 0, 0));
                h.assertValueEqual(b[3].company().game(h.getLevel()), 0, "those that joined in, with all the rest busy or frightened");
                h.assertValueEqual(b[2].company().game(h.getLevel()), 0, "those a frightened one played with");
                h.assertFalse("play".equals(b[2].company().shown()), "it played while it fled");
                h.succeed();
            });
        });
    }

    /** Puts new ones in the place of {@code b} and has the first greet: some of the old, and now and then a new one, are at a pastime, which goes before a greeting. */
    private static void greeting(GameTestHelper h, Bellfish[] b, int tries, Runnable then) {
        for (int i = 0; i < b.length; i++) {
            b[i].discard();
            b[i] = put(h, ModWaterKin.BELLFISH.get(), 5 + i, 6, 7);
        }
        h.runAfterDelay(3, () -> {
            if (b[0].company().greet(h.getLevel())) then.run();
            else if (tries > 0) greeting(h, b, tries - 1, then);
            else h.fail("nobody to greet");
        });
    }

    /** However fast it comes at the water's edge, it does not leave it. */
    @GameTest(template = "empty27", timeoutTicks = 100)
    public static void aTiderayKeepsToItsWater(GameTestHelper h) {
        for (BlockPos p : BlockPos.betweenClosed(4, 1, 4, 20, 9, 20)) {
            boolean rim = p.getX() == 4 || p.getX() == 20 || p.getZ() == 4 || p.getZ() == 20 || p.getY() == 1;
            h.setBlock(p, rim ? Blocks.GLASS : Blocks.WATER);
        }
        var ray = put(h, ModWaterKin.TIDERAY.get(), 12.5, 7, 12.5);
        h.onEachTick(() -> {
            if (h.getTick() % 10 == 5) ray.setDeltaMovement(0.1, 0.45, 0.05);
            h.assertTrue(h.getTick() < 5 || ray.isInWater() && ray.level().getFluidState(BlockPos.containing(ray.position())).is(net.minecraft.tags.FluidTags.WATER), "it left the water at " + h.relativeVec(ray.position()));
        });
        h.runAfterDelay(90, h::succeed);
    }

    /** Washed up beside its water, a Bellfish flops back into it. */
    @GameTest(template = "empty27", timeoutTicks = 200)
    public static void aStrandedBellfishFlopsHome(GameTestHelper h) {
        for (BlockPos p : BlockPos.betweenClosed(0, 1, 0, 14, 1, 8)) h.setBlock(p, Blocks.END_STONE);
        for (BlockPos p : BlockPos.betweenClosed(9, 1, 1, 13, 1, 7)) {
            h.setBlock(p.below(), Blocks.END_STONE);
            h.setBlock(p, Blocks.WATER);
        }
        Bellfish b = put(h, ModWaterKin.BELLFISH.get(), 5.5, 2, 4.5);
        h.assertFalse(b.isInWater(), "it began in the water");
        h.succeedWhen(() -> h.assertTrue(b.isInWater(), "still on the dry at " + h.relativeVec(b.position())));
    }

    /** One somebody looks at is never taken away by chance; behind their back or behind a wall it may be. */
    @GameTest(template = "empty27", timeoutTicks = 100, batch = "in_sight")
    public static void nobodySeesABellfishVanish(GameTestHelper h) {
        h.setBlock(new BlockPos(4, 1, 13), Blocks.END_STONE);
        Bellfish b = put(h, ModWaterKin.BELLFISH.get(), 20.5, 3, 13.5);
        b.setNoAi(true);
        b.setNoGravity(true);
        var p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.moveTo(h.absoluteVec(new Vec3(4.5, 2, 13.5)));
        p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, b.getBoundingBox().getCenter());
        try {
            h.assertTrue(io.github.rowena151.endoverhaul.entity.InSight.of(b), "in plain sight, and not seen");
            h.assertFalse(b.removeWhenFarAway(40 * 40), "it would vanish before their eyes");
            for (BlockPos w : BlockPos.betweenClosed(12, 1, 8, 12, 9, 19)) h.setBlock(w, Blocks.END_STONE);
            h.assertFalse(io.github.rowena151.endoverhaul.entity.InSight.of(b), "seen through a wall");
            for (BlockPos w : BlockPos.betweenClosed(12, 1, 8, 12, 9, 19)) h.setBlock(w, Blocks.AIR);
            p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, p.getEyePosition().scale(2).subtract(b.getBoundingBox().getCenter()));
            h.assertFalse(io.github.rowena151.endoverhaul.entity.InSight.of(b), "seen behind their back");
            h.assertFalse(b.removeWhenFarAway(40 * 40), "gone as they glanced aside");
            h.assertFalse(io.github.rowena151.endoverhaul.entity.InSight.remembered(b, h.getLevel().getGameTime() + io.github.rowena151.endoverhaul.config.HomesConfig.seenFor()), "remembered for ever");
            var never = put(h, ModWaterKin.BELLFISH.get(), 20.5, 3, 13.5);
            h.assertTrue(never.removeWhenFarAway(40 * 40), "one nobody ever looked at stays for good");
        } finally {
            h.getLevel().getServer().getPlayerList().remove(p);
        }
        h.succeed();
    }

    /** Who is looked at is noted without the game asking: a glance aside, and it is still kept. */
    @GameTest(template = "empty27", timeoutTicks = 100, batch = "in_sight_noted")
    public static void aBellfishTheyWatchedIsNoted(GameTestHelper h) {
        h.setBlock(new BlockPos(4, 1, 13), Blocks.END_STONE);
        Bellfish b = put(h, ModWaterKin.BELLFISH.get(), 20.5, 3, 13.5);
        b.setNoAi(true);
        b.setNoGravity(true);
        var p = TestPlayers.survivor(h, new Vec3(4.5, 2, 13.5));
        p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, b.getBoundingBox().getCenter());
        h.succeedWhen(() -> h.assertTrue(io.github.rowena151.endoverhaul.entity.InSight.remembered(b, h.getLevel().getGameTime()), "watched, and not noted"));
    }
}
