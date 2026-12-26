package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.SkyConfig;
import io.github.rowena151.endoverhaul.config.SkyLifeConfig;
import io.github.rowena151.endoverhaul.registry.ModItems;
import io.github.rowena151.endoverhaul.registry.ModSkyLife;
import io.github.rowena151.endoverhaul.skylayer.SkyLayout;
import io.github.rowena151.endoverhaul.skylife.SkyDragon;
import io.github.rowena151.endoverhaul.skylife.SkyDragonkind;
import io.github.rowena151.endoverhaul.skylife.SkyHold;
import io.github.rowena151.endoverhaul.skylife.SkySpawner;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.DragonFireball;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The dragons' sky (docs/22): sky dragons are ethereal, perch and shed, and hunt only who hurts them; the sky holds
 * dragonkind over any domain; each kind is on the sky spawner with its caps. Each dragon test in its own batch: they are
 * big, and fly.
 */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class SkyLifeGameTests {
    private SkyLifeGameTests() {}

    /** A sky dragon {@code up} over the test's middle, circling there. */
    private static SkyDragon dragon(GameTestHelper h, int up) {
        TestChunks.force(h, 96); // it circles wide, and what it spits into a chunk that isn't up yet can't be found there
        SkyDragon d = ModSkyLife.SKY_DRAGON.get().create(h.getLevel());
        BlockPos at = h.absolutePos(new BlockPos(2, 1, 2));
        d.moveTo(at.getX() + 0.5, at.getY() + up, at.getZ() + 0.5, 0, 0);
        d.keepTo(at, SkyLayout.NEST);
        h.getLevel().addFreshEntity(d);
        // mock players that earlier tests left behind near this plot: the dragon would watch them instead of this test's
        java.util.List.copyOf(h.getLevel().players()).stream().filter(p -> p.distanceToSqr(d) < 200 * 200).forEach(net.minecraft.world.entity.Entity::discard);
        return d;
    }

    /** A body of over a thousand blocks feels one block of water anywhere in it, and none once that is gone. */
    @GameTest(template = "empty5", batch = "sky_dragon_wet")
    public static void aBigBodyFeelsOneBlockOfWater(GameTestHelper h) {
        SkyDragon d = dragon(h, 40);
        var level = h.getLevel();
        try {
            d.baseTick();
            h.assertFalse(d.isInFluidType(), "wet in dry air");
            for (int dx : new int[] {-6, 0, 6})
                for (int dz : new int[] {-6, 0, 6})
                    for (int dy : new int[] {0, 5}) {
                        BlockPos drop = d.blockPosition().offset(dx, dy, dz);
                        level.setBlock(drop, net.minecraft.world.level.block.Blocks.WATER.defaultBlockState(), 2 | 16);
                        d.baseTick();
                        boolean wet = d.isInWater();
                        level.setBlock(drop, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2 | 16);
                        d.baseTick();
                        h.assertTrue(wet, "it does not feel the water at " + dx + " " + dy + " " + dz + " of " + d.blockPosition() + " in " + d.getBoundingBox());
                        h.assertFalse(d.isInWater(), "still wet");
                    }
        } finally {
            d.discard();
        }
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "sky_dragon1")
    public static void aSkyDragonHuntsOnlyWhoHurtsIt(GameTestHelper h) {
        SkyDragon d = dragon(h, 24);
        Cow cow = EntityType.COW.create(h.getLevel());
        cow.moveTo(h.absoluteVec(new Vec3(2.5, 2, 2.5)));
        cow.setNoAi(true);
        h.getLevel().addFreshEntity(cow);
        fly(d, 20, () -> false);
        try {
            h.assertTrue(!d.shouldBeSaved(), "a wild sky dragon would be saved");
            h.assertTrue(d.quarry() == null && !d.isHunting(), "it hunts one who did nothing");
            h.assertTrue(d.getDeltaMovement().length() > 0.1, "it hangs in the air: " + d.getDeltaMovement());
            h.assertFalse(d.hurt(h.getLevel().damageSources().inWall(), 5), "it chokes on a crag it brushes");
            d.hurt(h.getLevel().damageSources().mobAttack(cow), 1);
            h.assertTrue(d.quarry() == cow && d.isHunting(), "it lets its attacker be");
        } finally {
            d.discard();
            cow.discard();
        }
        h.succeed();
    }

    /** Ticks {@code d} by hand until {@code done}, at most {@code ticks}: it circles out of the chunks a game test keeps ticking. */
    private static boolean fly(SkyDragon d, int ticks, java.util.function.BooleanSupplier done) {
        for (int i = 0; i < ticks; i++) {
            if (done.getAsBoolean()) return true;
            d.setOldPosAndRot();
            d.tickCount++;
            d.tick();
        }
        return done.getAsBoolean();
    }

    @GameTest(template = "empty5", batch = "sky_dragon2")
    public static void aSkyDragonStoopsAtItsQuarryAndGivesUp(GameTestHelper h) {
        SkyDragon d = dragon(h, 24);
        Cow cow = EntityType.COW.create(h.getLevel());
        cow.moveTo(h.absoluteVec(new Vec3(2.5, 16, 2.5))); // over the test's own barrier box
        cow.setNoAi(true);
        cow.setNoGravity(true);
        h.getLevel().addFreshEntity(cow);
        try {
            d.hunt(cow);
            h.assertTrue(fly(d, SkyLifeConfig.angerTicks() - 1, () -> cow.getHealth() < cow.getMaxHealth()),
                    "it never struck its quarry (mode " + d.mode() + ", " + (int) d.distanceTo(cow) + " off)");
            h.assertTrue(fly(d, SkyLifeConfig.angerTicks() + 1, () -> !d.isHunting()) && d.quarry() == null, "its anger never runs out");
        } finally {
            h.getLevel().getEntitiesOfClass(DragonFireball.class, cow.getBoundingBox().inflate(96)).forEach(DragonFireball::discard);
            cow.discard();
            d.discard();
        }
        h.succeed();
    }

    /** Someone who stands still while a sky dragon circles them has it come down beside them; if they run, it is gone. */
    @GameTest(template = "empty27", batch = "sky_dragon_visit")
    public static void aSkyDragonComesDownToSniffAtOneWhoStandsStill(GameTestHelper h) {
        BlockPos c = h.absolutePos(new BlockPos(13, 1, 13));
        for (int x = -24; x <= 24; x++) for (int z = -24; z <= 24; z++) h.getLevel().setBlock(c.offset(x, 30, z), Blocks.END_STONE.defaultBlockState(), 2); // over the test's own box
        var p = h.makeMockServerPlayerInLevel();
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        p.moveTo(c.getX() + 0.5, c.getY() + 31, c.getZ() + 0.5);
        p.setOnGround(true);
        SkyDragon d = ModSkyLife.SKY_DRAGON.get().create(h.getLevel());
        d.moveTo(c.getX() + 0.5, c.getY() + 45, c.getZ() + 20.5, 0, 0);
        d.keepTo(c.above(31), 0);
        h.getLevel().addFreshEntity(d);
        try {
            d.lookOver(p);
            int still = SkyLifeConfig.visitStill();
            h.assertFalse(fly(d, still - 20, d::isPerched), "it came down before they had stood still");
            h.assertTrue(fly(d, 500, d::isPerched), "it never came down (mode " + d.mode() + ", " + (int) d.distanceTo(p) + " off)");
            double off = d.position().subtract(p.position()).horizontalDistance();
            h.assertTrue(off < d.getBbWidth() / 2 + SkyLifeConfig.visitDistance() + 2 && off > d.getBbWidth() / 2, "it came down " + off + " off");
            h.assertFalse(fly(d, 100, () -> !d.isPerched()), "it did not stay by one who stands still");
            var to = p.position().subtract(d.position());
            float yaw = (float) (net.minecraft.util.Mth.atan2(to.z, to.x) * net.minecraft.util.Mth.RAD_TO_DEG) - 90.0F;
            h.assertTrue(Math.abs(net.minecraft.util.Mth.wrapDegrees(d.getYRot() - yaw)) < 10, "it does not look at them");
            p.moveTo(p.getX() + 5, p.getY(), p.getZ());
            h.assertTrue(fly(d, 15, () -> !d.isPerched()), "it stays by one who runs");
        } finally {
            d.discard();
            p.discard();
            for (int x = -24; x <= 24; x++) for (int z = -24; z <= 24; z++) h.getLevel().setBlock(c.offset(x, 30, z), Blocks.AIR.defaultBlockState(), 2);
        }
        h.succeed();
    }

    /** A cow in mid-air that stays where it is put. */
    private static Cow quarry(GameTestHelper h) {
        Cow cow = EntityType.COW.create(h.getLevel());
        cow.moveTo(h.absoluteVec(new Vec3(2.5, 16, 2.5)));
        cow.setNoAi(true);
        cow.setNoGravity(true);
        cow.setInvulnerable(false);
        h.getLevel().addFreshEntity(cow);
        return cow;
    }

    /** It rears up before it stoops, and falls on the spot it picked: whoever leaves the circle is missed, and it labours after. */
    @GameTest(template = "empty5", batch = "sky_dragon11")
    public static void aStepAsideSlipsTheStoop(GameTestHelper h) {
        SkyDragon d = dragon(h, 24);
        Cow cow = quarry(h);
        try {
            d.hunt(cow);
            h.assertTrue(fly(d, 400, () -> d.mode() == SkyDragon.REARING), "it never reared up (mode " + d.mode() + ")");
            h.assertTrue(fly(d, SkyLifeConfig.rearTicks() + 1, () -> d.mode() == SkyDragon.STOOPING), "it never stooped");
            cow.setHealth(cow.getMaxHealth());
            var other = EntityType.PIG.create(h.getLevel());
            other.moveTo(cow.position());
            d.hurt(h.getLevel().damageSources().mobAttack(other), 1);
            h.assertTrue(d.quarry() == cow, "it changed its quarry with its stoop marked on another");
            cow.moveTo(cow.getX() + SkyLifeConfig.stoopReach() + 1.5, cow.getY(), cow.getZ());
            h.assertTrue(fly(d, SkyLifeConfig.stoopTicks() + 2, () -> d.mode() != SkyDragon.STOOPING), "its stoop never ends");
            h.assertTrue(cow.getHealth() == cow.getMaxHealth(), "it struck one who had left the circle");
            h.assertTrue(d.mode() == SkyDragon.LABOURING, "after a miss it is in mode " + d.mode());
            fly(d, SkyLifeConfig.missTicks() - 5, () -> false);
            h.assertTrue(d.getDeltaMovement().length() < SkyLifeConfig.speed(), "it does not labour: " + d.getDeltaMovement());
        } finally {
            h.getLevel().getEntitiesOfClass(DragonFireball.class, cow.getBoundingBox().inflate(96)).forEach(DragonFireball::discard);
            cow.discard();
            d.discard();
        }
        h.succeed();
    }

    /** Hale it stoops once between its breaths, badly hurt twice in a row. */
    @GameTest(template = "empty5", batch = "sky_dragon12")
    public static void badlyHurtASkyDragonStoopsTwice(GameTestHelper h) {
        SkyDragon d = dragon(h, 24);
        Cow cow = quarry(h);
        try {
            for (int want = 1; want <= 2; want++) {
                d.setHealth(d.getMaxHealth() * (want == 1 ? 1 : 0.3F));
                d.hunt(cow);
                int[] stoops = {0}, last = {0}, spat = {0};
                var balls = new java.util.HashSet<Integer>();
                fly(d, 600, () -> {
                    cow.setHealth(cow.getMaxHealth());
                    h.getLevel().getEntitiesOfClass(DragonFireball.class, cow.getBoundingBox().inflate(96)).forEach(b -> {
                        balls.add(b.getId());
                        b.discard();
                    });
                    if (d.mode() == SkyDragon.STOOPING && last[0] != SkyDragon.STOOPING) {
                        if (stoops[0]++ == 0) spat[0] = balls.size();
                    }
                    last[0] = d.mode();
                    return stoops[0] > 0 && balls.size() > spat[0]; // its next breath
                });
                h.assertTrue(stoops[0] == want, "at " + d.getHealth() + " health it stooped " + stoops[0] + " times in a row");
                h.assertTrue(spat[0] == SkyLifeConfig.breathsPerStoop() || want == 2, "it spat " + spat[0] + " breaths before it stooped");
            }
        } finally {
            cow.discard();
            d.discard();
        }
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "sky_dragon3")
    public static void aSkyDragonPerchesAndRises(GameTestHelper h) {
        SkyDragon d = dragon(h, 24);
        Vec3 nest = Vec3.atBottomCenterOf(d.island().above());
        try {
            h.assertTrue(d.comeDown(h.getLevel()), "it finds no perch on a nest");
            h.assertTrue(fly(d, 600, d::isPerched), "not perched (" + d.position().subtract(nest) + " off)");
            h.assertTrue(d.distanceToSqr(nest) < 0.1, "perched off its nest");
            SkyDragon other = dragon(h, 40);
            h.assertFalse(other.comeDown(h.getLevel()), "two dragons on one perch");
            other.discard();
            d.shed(h.getLevel());
            h.assertTrue(scales(h, d).size() == 1, scales(h, d).size() + " scales left on the perch");
            d.rise(h.getLevel());
            h.assertFalse(fly(d, 8, () -> d.getY() > nest.y + 0.1), "it leaves its perch without a crouch (" + d.position().subtract(nest) + " off, mode " + d.mode() + ", moving " + d.getDeltaMovement() + ")");
            h.assertTrue(!d.isPerched() && fly(d, 60, () -> d.getY() > nest.y + 6), "it does not rise");
        } finally {
            d.setPos(nest);
            scales(h, d).forEach(ItemEntity::discard);
            d.discard();
        }
        h.succeed();
    }

    /** It takes a skyfish out of the air, carries it off and eats it; one with a name it never touches. */
    @GameTest(template = "empty5", batch = "sky_dragon7")
    public static void aSkyDragonFeedsOnSkyfish(GameTestHelper h) {
        TestChunks.force(h, 128); // it turns back from the edge of what ticks
        SkyDragon d = dragon(h, 40);
        var type = io.github.rowena151.endoverhaul.registry.ModSkyfish.MOONFISH.get();
        var fish = type.create(h.getLevel());
        fish.moveTo(d.getX() + 30, d.getY() - 14, d.getZ() + 6);
        fish.setNoAi(true);
        h.getLevel().addFreshEntity(fish);
        try {
            fish.setCustomName(net.minecraft.network.chat.Component.literal("Kept"));
            h.assertFalse(d.goFeed(h.getLevel()), "it goes for a named fish");
            fish.setCustomName(null);
            h.assertTrue(d.goFeed(h.getLevel()), "it sees no fish");
            h.assertTrue(fly(d, SkyLifeConfig.feedTicks(), () -> d.getFirstPassenger() == fish), "it caught nothing (mode " + d.mode() + ", " + d.distanceTo(fish) + " off)");
            h.assertTrue(fly(d, SkyLifeConfig.carryTicks() + 5, fish::isRemoved) && d.mode() == SkyDragon.SOARING, "it never eats its catch");
        } finally {
            fish.discard();
            d.discard();
        }
        h.succeed();
    }

    /** Its catch is carried in plain sight, thrown up, and gone only once it has come down in its throat; it leaves nothing behind. */
    @GameTest(template = "empty5", batch = "sky_dragon13")
    public static void aSkyDragonTossesItsCatchBeforeItIsGone(GameTestHelper h) {
        TestChunks.force(h, 128);
        SkyDragon d = dragon(h, 40);
        var fish = io.github.rowena151.endoverhaul.registry.ModSkyfish.MOONFISH.get().create(h.getLevel());
        fish.moveTo(d.getX() + 6, d.getY() - 16, d.getZ() + 44);
        fish.setNoAi(true);
        h.getLevel().addFreshEntity(fish);
        try {
            Vec3 from = d.position();
            h.assertTrue(d.goFeed(h.getLevel()), "it sees no fish");
            fly(d, SkyLifeConfig.markTicks() - 2, () -> false);
            h.assertTrue(d.getY() > from.y - 3 && d.watching() == fish, "it falls before it has marked its fish (" + (d.getY() - from.y) + " up, watching " + d.watching() + ")");
            h.assertTrue(fly(d, SkyLifeConfig.feedTicks(), () -> d.getFirstPassenger() == fish), "it caught nothing");
            int held = 0, tossed = 0;
            for (int i = 0; i < SkyLifeConfig.carryTicks() + 5 && !fish.isRemoved(); i++) {
                h.assertTrue(fish.getVehicle() == d, "it lost its catch after " + i + " ticks");
                if (d.tossing() >= 0) tossed++;
                else held++;
                fly(d, 1, () -> false);
            }
            h.assertTrue(fish.isRemoved() && !d.isVehicle(), "it never swallowed it");
            h.assertTrue(held >= 60, "it held it in sight for only " + held + " ticks");
            h.assertTrue(tossed >= SkyDragon.GONE - 1 && tossed <= SkyDragon.GONE + 1, "its catch was gone " + tossed + " ticks into the toss, not " + SkyDragon.GONE);
        } finally {
            fish.discard();
            d.discard();
        }
        h.succeed();
    }

    /** Somebody who glides by one, whom nothing asks to look, is looked at, and it tips a wing on their side. */
    @GameTest(template = "empty5", batch = "sky_dragon14", timeoutTicks = 400)
    public static void aSkyDragonTipsAWingToWhoGlidesBy(GameTestHelper h) {
        SkyDragon d = dragon(h, 60);
        d.soar();
        var p = TestPlayers.survivor(h, new Vec3(2.5, 60, 2.5));
        p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ELYTRA));
        String[] did = {null};
        boolean[] looked = {false};
        h.onEachTick(() -> {
            if (d.isRemoved()) return;
            Vec3 ahead = Vec3.directionFromRotation(0, d.getYRot()), left = new Vec3(ahead.z, 0, -ahead.x), at = d.position().add(left.scale(26)).add(ahead.scale(4));
            p.moveTo(at.x, at.y, at.z);
            p.connection.resetPosition();
            p.startFallFlying();
            String now = io.github.rowena151.endoverhaul.alive.antic.Antics.at(d);
            if (now != null) did[0] = now;
            if (now != null && d.watching() == p) looked[0] = true;
        });
        h.succeedWhen(() -> {
            h.assertTrue("left_sail".equals(did[0]), "it did " + did[0] + " (mode " + d.mode() + ")");
            h.assertTrue(looked[0], "it does not look at them");
            d.discard();
        });
    }

    /** A fish that slips away from under its jaws: they snap shut on nothing and it lets it go. */
    @GameTest(template = "empty5", batch = "sky_dragon11")
    public static void aSkyDragonsJawsSnapOnAMissedBite(GameTestHelper h) {
        TestChunks.force(h, 128);
        SkyDragon d = dragon(h, 40);
        var fish = io.github.rowena151.endoverhaul.registry.ModSkyfish.MOONFISH.get().create(h.getLevel());
        fish.moveTo(d.getX() + 30, d.getY() - 14, d.getZ() + 6);
        fish.setNoAi(true);
        h.getLevel().addFreshEntity(fish);
        try {
            h.assertTrue(d.goFeed(h.getLevel()), "it sees no fish");
            h.assertTrue(fly(d, SkyLifeConfig.feedTicks(), () -> {
                if (d.jawsFrom(fish) < 6.5) fish.setPos(fish.position().add(0, 0, 7)); // it darts aside
                return d.missesForTests() > 0;
            }), "its jaws never snapped (mode " + d.mode() + ", " + d.jawsFrom(fish) + " off)");
            h.assertTrue(d.mode() == SkyDragon.SOARING && fish.isAlive() && !fish.isPassenger(), "it did not let it go");
        } finally {
            fish.discard();
            d.discard();
        }
        h.succeed();
    }

    /** From its perch it sees a player come near and watches them before it leaves; one who sneaks there it has not seen. */
    @GameTest(template = "empty5", batch = "sky_dragon12")
    public static void aPerchedSkyDragonWatchesWhoComesNear(GameTestHelper h) {
        SkyDragon d = dragon(h, 40);
        var p = h.makeMockServerPlayerInLevel();
        try {
            p.setShiftKeyDown(true);
            p.moveTo(d.getX() + d.getBbWidth() / 2 + SkyLifeConfig.noticeDistance() * 0.8, d.getY(), d.getZ());
            d.sitForTests();
            fly(d, 25, () -> false);
            h.assertFalse(d.watching() == p, "it saw a player sneaking far off");
            p.setShiftKeyDown(false);
            fly(d, 25, () -> false);
            io.github.rowena151.endoverhaul.alive.antic.GreatPastimes.drop(d); // it may since have begun something of its own, which has its eyes for a while
            h.assertTrue(fly(d, 10, () -> d.watching() == p) && d.isPerched(), "it watches " + d.watching() + " (mode " + d.mode() + ", at " + io.github.rowena151.endoverhaul.alive.antic.Pastimes.at(d) + ")");
            p.moveTo(d.getX() + d.getBbWidth() / 2 + SkyLifeConfig.waryDistance() * 0.5, d.getY(), d.getZ());
            h.assertFalse(fly(d, 25, () -> !d.isPerched()), "it goes without a warning");
            h.assertTrue(d.isWarning(), "it does not warn a player who walks up to it");
            p.moveTo(d.getX() + d.getBbWidth() / 2 + SkyLifeConfig.noticeDistance() * 0.8, d.getY(), d.getZ());
            h.assertFalse(fly(d, 25, () -> !d.isPerched()) || d.isWarning(), "it does not let one be who backs off");
            p.moveTo(d.getX() + d.getBbWidth() / 2 + SkyLifeConfig.waryDistance() * 0.5, d.getY(), d.getZ());
            h.assertTrue(fly(d, 25, d::isWarning), "it does not warn them again");
            fly(d, SkyLifeConfig.warnTicks() - 3, () -> false);
            p.moveTo(d.getX() + d.getBbWidth() / 2 + SkyLifeConfig.noticeDistance() * 0.8, d.getY(), d.getZ());
            h.assertFalse(fly(d, 25, () -> !d.isPerched()) || d.isWarning(), "backing off at the last moment does not count");
            p.moveTo(d.getX() + d.getBbWidth() / 2 + SkyLifeConfig.waryDistance() * 0.5, d.getY(), d.getZ());
            h.assertTrue(fly(d, 25 + SkyLifeConfig.warnTicks(), () -> !d.isPerched()), "it lets a player walk up to it");
        } finally {
            p.discard();
            d.discard();
        }
        h.succeed();
    }

    /** Busy with something of its own, it leaves that and looks up when someone comes. */
    @GameTest(template = "empty5", batch = "sky_dragon_looks_up")
    public static void aBusySkyDragonLooksUpAtWhoComes(GameTestHelper h) {
        SkyDragon d = dragon(h, 40);
        var p = h.makeMockServerPlayerInLevel();
        try {
            p.moveTo(d.getX() + 200, d.getY(), d.getZ());
            d.sitForTests();
            fly(d, 15, () -> false);
            h.assertTrue(io.github.rowena151.endoverhaul.alive.antic.Pastimes.ask(d, "sun_bask"), "no such thing to do");
            h.assertTrue(fly(d, 10, () -> io.github.rowena151.endoverhaul.alive.antic.Pastimes.at(d) != null), "it does not bask");
            p.moveTo(d.getX() + d.getBbWidth() / 2 + SkyLifeConfig.noticeDistance() * 0.8, d.getY(), d.getZ());
            h.assertTrue(fly(d, 15, () -> d.watching() == p), "it goes on with " + io.github.rowena151.endoverhaul.alive.antic.Pastimes.at(d));
            fly(d, 5, () -> false);
            io.github.rowena151.endoverhaul.alive.antic.Pastimes.ask(d, "sun_bask");
            p.moveTo(d.getX() + d.getBbWidth() / 2 + SkyLifeConfig.waryDistance() * 0.5, d.getY(), d.getZ());
            h.assertTrue(fly(d, 15, () -> d.isWarning() && d.watching() == p), "it warns them and looks elsewhere");
        } finally {
            p.discard();
            d.discard();
        }
        h.succeed();
    }

    /** A player already standing by its perch as it comes down still gets the whole warning, after it has folded its wings. */
    @GameTest(template = "empty5", batch = "sky_dragon13")
    public static void aLandingSkyDragonWarnsBeforeItLeaves(GameTestHelper h) {
        SkyDragon d = dragon(h, 24);
        var p = h.makeMockServerPlayerInLevel();
        try {
            h.assertTrue(d.comeDown(h.getLevel()) && fly(d, 600, d::isPerched), "it never perched");
            p.moveTo(d.getX() + d.getBbWidth() / 2 + SkyLifeConfig.waryDistance() * 0.5, d.getY(), d.getZ());
            h.assertFalse(fly(d, 50, d::isWarning), "it warns while it is still landing");
            h.assertTrue(fly(d, 40, d::isWarning) && d.isPerched(), "it does not warn");
            h.assertFalse(fly(d, SkyLifeConfig.warnTicks() - 5, () -> !d.isPerched()), "it cuts its warning short");
            d.curlUp();
            p.moveTo(d.getX() + d.getBbWidth() / 2 + SkyLifeConfig.noticeDistance() * 0.8, d.getY(), d.getZ());
            h.assertTrue(fly(d, 25, d::halfWakes), "it sleeps on with someone near");
        } finally {
            p.discard();
            d.discard();
        }
        h.succeed();
    }

    /** Saved with its catch in its jaws, it eats it after all; hurt while it carries one, it lets go. */
    @GameTest(template = "empty5", batch = "sky_dragon9")
    public static void aSkyDragonNeverKeepsItsCatch(GameTestHelper h) {
        TestChunks.force(h, 128); // it turns back from the edge of what ticks
        SkyDragon d = dragon(h, 40);
        var type = io.github.rowena151.endoverhaul.registry.ModSkyfish.MOONFISH.get();
        var fish = type.create(h.getLevel());
        fish.moveTo(d.position());
        h.getLevel().addFreshEntity(fish);
        try {
            d.soar();
            h.assertTrue(fish.startRiding(d, true) && d.mode() == SkyDragon.SOARING, "it takes no fish");
            h.assertTrue(fly(d, SkyLifeConfig.carryTicks() + 5, fish::isRemoved) && d.mode() == SkyDragon.SOARING, "it carries it for ever (mode " + d.mode() + ")");
            var other = type.create(h.getLevel());
            other.moveTo(d.position());
            h.getLevel().addFreshEntity(other);
            other.startRiding(d, true);
            fly(d, 2, () -> false);
            Cow cow = EntityType.COW.create(h.getLevel());
            cow.moveTo(h.absoluteVec(new Vec3(2.5, 30, 2.5)));
            d.hurt(h.getLevel().damageSources().mobAttack(cow), 1);
            fly(d, 2, () -> false);
            boolean free = !other.isPassenger() && !other.isRemoved();
            other.discard();
            h.assertTrue(free, "it hunts with its mouth full");
        } finally {
            fish.discard();
            d.discard();
        }
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "sky_dragon10")
    public static void aSleepingSkyDragonWakesWhenHurt(GameTestHelper h) {
        SkyDragon d = dragon(h, 40);
        try {
            fly(d, 1, () -> false);
            d.curlUp();
            fly(d, 5, () -> false);
            h.assertTrue(d.mode() == SkyDragon.ASLEEP, "it does not sleep (mode " + d.mode() + ")");
            d.hurt(h.getLevel().damageSources().generic(), 1);
            h.assertTrue(d.mode() == SkyDragon.PERCHED, "it sleeps through a wound (mode " + d.mode() + ")");
        } finally {
            d.discard();
        }
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "sky_dragon8")
    public static void twoSkyDragonsFlyTogether(GameTestHelper h) {
        TestChunks.force(h, 160); // it turns back from the edge of what ticks
        SkyDragon a = dragon(h, 80), b = dragon(h, 100);
        try {
            // high over the tests' ground and builds: near land one climbs over it and leaves the other for a while
            BlockPos up = h.absolutePos(new BlockPos(2, 60, 2));
            a.keepTo(up, SkyLayout.NEST);
            b.keepTo(up, SkyLayout.NEST);
            a.soar(); // the first to circle, the other yet to choose
            h.assertTrue(b.pairUp(h.getLevel()) && b.mode() == SkyDragon.WINGING, "it finds no partner");
            h.assertFalse(a.pairUp(h.getLevel()), "it falls in beside the one that follows it");
            SkyDragon third = dragon(h, 90);
            boolean joins = third.pairUp(h.getLevel());
            third.discard();
            h.assertFalse(joins, "a third falls in with a pair");
            double near = 0, over = 0, closest = Double.MAX_VALUE;
            for (int i = 0; i < 500; i++) {
                fly(a, 1, () -> false);
                fly(b, 1, () -> false);
                if (i >= 200) {
                    double aside = Math.hypot(b.getX() - a.getX(), b.getZ() - a.getZ());
                    closest = Math.min(closest, a.distanceTo(b));
                    if (aside < a.getBbWidth()) over = Math.max(over, b.getY() - a.getY());
                }
                if (i >= 300 && a.distanceTo(b) < 36) near++;
            }
            h.assertTrue(a.mode() == SkyDragon.WINGING && b.mode() == SkyDragon.SOARING, "they never changed places (modes " + a.mode() + " and " + b.mode() + ")");
            h.assertTrue(over > a.getBbHeight() * 1.5, "it never flew over the other's back (" + over + " over it)");
            h.assertTrue(closest > a.getBbWidth() * 1.1, "their wings met: " + closest + " apart");
            h.assertTrue(near > 160, "together " + near + " of 200 ticks, now " + a.distanceTo(b) + " apart (mode " + b.mode() + ")");
        } finally {
            a.discard();
            b.discard();
        }
        h.succeed();
    }

    /** Hurt on its last stretch to a perch, it is solid again soon: it never hunts through the crags. Its kin's hits it lets pass. */
    @GameTest(template = "empty5", batch = "sky_dragon4")
    public static void aSkyDragonCalledOffItsPerchIsSolidAgain(GameTestHelper h) {
        SkyDragon d = dragon(h, 24), kin = dragon(h, 60);
        Cow cow = EntityType.COW.create(h.getLevel());
        cow.moveTo(h.absoluteVec(new Vec3(2.5, 30, 2.5)));
        cow.setNoAi(true);
        try {
            d.comeDown(h.getLevel());
            h.assertTrue(fly(d, 200, () -> d.noPhysics), "it never came close");
            d.hurt(h.getLevel().damageSources().mobAttack(kin), 1);
            h.assertTrue(!d.isHunting(), "it hunts its kin");
            d.invulnerableTime = 0;
            d.hurt(h.getLevel().damageSources().mobAttack(cow), 1);
            h.assertTrue(d.isHunting(), "it does not hunt");
            fly(d, 40, () -> false);
            h.assertFalse(d.noPhysics, "it hunts through solid ground");
        } finally {
            d.discard();
            kin.discard();
        }
        h.succeed();
    }

    private static java.util.List<ItemEntity> scales(GameTestHelper h, SkyDragon d) {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, d.getBoundingBox().inflate(2), i -> i.getItem().is(ModItems.DRAGON_SCALE.get()));
    }

    /** From the sky biomes' floor up the End holds dragonkind, whatever lies below; nowhere else does height alone. */
    @GameTest(template = "empty5")
    public static void theSkyHoldsDragonkind(GameTestHelper h) {
        ServerLevel end = h.getLevel().getServer().getLevel(Level.END);
        int floor = SkyConfig.biomeBottom();
        for (int x : new int[] {0, 5_000, 90_000}) {
            h.assertTrue(SkyHold.holds(end, new Vec3(x, floor, -x)), "the sky at " + x + " lets a Wyrm fall");
            h.assertFalse(SkyHold.inSky(end, new Vec3(x, floor - 1, -x)), "the sky reaches under its floor");
        }
        h.assertFalse(SkyHold.inSky(h.getLevel(), new Vec3(0, floor + 10, 0)), "the Overworld's sky is the dragons'");
        h.assertTrue(SkyHold.clampY(0) > floor && SkyHold.clampY(1_000) < 447, "a flyer's heights leave the sky");
        h.succeed();
    }

    /** What a Wyrm killed in the sky leaves lands with the player who killed it, not in the void; elsewhere it falls where it is. */
    @SuppressWarnings("removal")
    @GameTest(template = "empty5")
    public static void aWyrmsLootComesDownWithItsKiller(GameTestHelper h) {
        ServerLevel end = h.getLevel().getServer().getLevel(Level.END), was = h.getLevel();
        var p = h.makeMockServerPlayerInLevel();
        Vec3 stood = p.position(), at = new Vec3(63_000, SkyConfig.biomeBottom() + 20, -63_000);
        var fell = new java.util.ArrayList<Vec3>();
        java.util.function.Consumer<net.neoforged.neoforge.event.entity.living.LivingDropsEvent> watch = e -> {
            if (e.getEntity().getKillCredit() != p) return;
            e.getDrops().forEach(i -> fell.add(i.position()));
            e.setCanceled(true);
        };
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.event.entity.living.LivingDropsEvent.class, watch);
        try {
            p.setServerLevel(end);
            for (double y : new double[] {at.y, SkyConfig.biomeBottom() - 60}) for (var type : java.util.List.of(io.github.rowena151.endoverhaul.registry.ModElderWyrms.ELDER_WYRM.get(), io.github.rowena151.endoverhaul.registry.ModWyrms.WYRM.get())) {
                p.setPos(at.x, y, at.z);
                Vec3 there = p.position().add(30, 5, 0), want = y == at.y ? p.position() : there;
                net.minecraft.world.entity.LivingEntity w = null;
                fell.clear();
                for (int i = 0; i < 60 && fell.isEmpty(); i++) { // a Wyrm's drops come by chance
                    w = type.create(end);
                    w.setPos(there);
                    w.skipDropExperience();
                    w.setLastHurtByPlayer(p);
                    w.die(end.damageSources().playerAttack(p));
                }
                h.assertTrue(!fell.isEmpty() && fell.stream().allMatch(v -> v.distanceTo(want) < 6), type + " at height " + y + " dropped at " + fell + ", not near " + want);
                h.assertTrue(w.position().equals(there), type + " itself was moved to " + w.position());
            }
        } finally {
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.unregister(watch);
            p.setServerLevel(was);
            p.setPos(stood);
            was.getServer().getPlayerList().remove(p);
        }
        h.succeed();
    }

    /** Dragons and Wyrms in every sky biome; Elder Wyrms over the Roost and the Cradle; Wyrms thickest in the Cradle. */
    @GameTest(template = "empty5")
    public static void everySkyBiomeHasItsDragons(GameTestHelper h) {
        for (String id : new String[] {"sky_dragon", "sky_wyrm", "sky_elder_wyrm"}) h.assertTrue(SkySpawner.byId(id) != null, id + " is not on the sky spawner");
        for (SkyLayout.Biome b : SkyLayout.Biome.values()) {
            h.assertTrue(SkyDragonkind.DRAGON.cap(b) == SkyLifeConfig.dragonCap(b.ordinal()) && SkyDragonkind.DRAGON.cap(b) > 0, "no dragons in " + b);
            h.assertTrue(SkyDragonkind.WYRM.cap(b) > 0 && SkyDragonkind.WYRM.cap(b) <= SkyDragonkind.WYRM.cap(SkyLayout.Biome.WYRM_CRADLE), "Wyrms in " + b);
        }
        h.assertTrue(SkyDragonkind.ELDER.cap(SkyLayout.Biome.HIGH_ROOST) > 0 && SkyDragonkind.ELDER.cap(SkyLayout.Biome.WYRM_CRADLE) > 0, "no Elder Wyrms over the Roost or the Cradle");
        h.succeed();
    }

    /** A player who breaks a brood egg has the wild Wyrms near it on them, a few and no more; tended ones and hatchlings keep out of it. */
    @GameTest(template = "empty5", batch = "sky_eggs")
    public static void wyrmsTurnOnWhoeverBreaksAnEgg(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos egg = h.absolutePos(new BlockPos(2, 2, 2));
        var thief = h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        thief.moveTo(egg.getX() + 0.5, egg.getY(), egg.getZ() + 0.5);
        java.util.List<io.github.rowena151.endoverhaul.entity.Wyrm> wyrms = new java.util.ArrayList<>();
        try {
            for (int i = 0; i < SkyLifeConfig.eggGuards() + 4; i++) {
                var w = io.github.rowena151.endoverhaul.registry.ModWyrms.WYRM.get().create(level);
                w.moveTo(egg.getX() + 0.5, egg.getY() + 1 + i, egg.getZ() + 0.5);
                w.setNoAi(true);
                if (i == 0) w.setTended(egg);
                if (i == 1) w.setHatchling(true, egg);
                if (i == 2) w.setCustomName(net.minecraft.network.chat.Component.literal("Kept"));
                level.addFreshEntity(w);
                wyrms.add(w);
            }
            int n = io.github.rowena151.endoverhaul.entity.WyrmEggBlock.guard(level, egg, thief);
            h.assertTrue(n == SkyLifeConfig.eggGuards(), n + " Wyrms turned on the thief");
            int roused = 0;
            for (int i = 0; i < wyrms.size(); i++) {
                boolean up = wyrms.get(i).state() != io.github.rowena151.endoverhaul.entity.Wyrm.STATE_CALM;
                h.assertFalse(up && i < 3, i == 0 ? "a tended Wyrm turned on a player" : i == 1 ? "a hatchling fights" : "a named Wyrm turned on a player");
                if (up) roused++;
            }
            h.assertTrue(roused == n && wyrms.get(3).state() != 0 && wyrms.get(wyrms.size() - 1).state() == 0, "not the nearest: " + roused);
            var maker = h.makeMockPlayer(net.minecraft.world.level.GameType.CREATIVE);
            maker.getAbilities().instabuild = true; // a mock player keeps the default abilities
            h.assertTrue(io.github.rowena151.endoverhaul.entity.WyrmEggBlock.guard(level, egg, maker) == 0, "they turn on a player in creative");
        } finally {
            wyrms.forEach(net.minecraft.world.entity.Entity::discard);
        }
        h.succeed();
    }
}
