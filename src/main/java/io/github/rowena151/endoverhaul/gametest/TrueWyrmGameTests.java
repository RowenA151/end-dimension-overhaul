package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.boss.BossCalls;
import io.github.rowena151.endoverhaul.boss.SummonedBoss;
import io.github.rowena151.endoverhaul.boss.TrueWyrm;
import io.github.rowena151.endoverhaul.boss.WyrmBack;
import io.github.rowena151.endoverhaul.boss.WyrmPart;
import io.github.rowena151.endoverhaul.boss.WyrmRules;
import io.github.rowena151.endoverhaul.boss.WyrmStarBlock;
import io.github.rowena151.endoverhaul.registry.ModBosses;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The True Wyrm and its Wyrm Star (Rowen 2026-12-25): called with a horn and a light, stood on as it flies, held on to as it rolls. It needs all the air there is, so each is a batch of its own. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class TrueWyrmGameTests {
    private static final Vec3 MID = new Vec3(13.5, 1, 13.5);

    private static void floor(GameTestHelper h) {
        for (int x = 0; x < 27; x++) for (int z = 0; z < 27; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.END_STONE);
        ChunkPos c = new ChunkPos(h.absolutePos(new BlockPos(13, 1, 13)));
        // these tests run faster than land is made, and it needs room
        for (int x = -6; x <= 6; x++) for (int z = -6; z <= 6; z++) h.getLevel().setChunkForced(c.x + x, c.z + z, true);
    }

    private static TrueWyrm wyrm(GameTestHelper h) {
        floor(h);
        TrueWyrm w = ModBosses.TRUE_WYRM.get().create(h.getLevel());
        h.onEachTick(() -> h.getLevel().players().forEach(WyrmBack::ride));
        Vec3 at = h.absoluteVec(MID).add(0, 40, 0);
        w.moveTo(at.x, at.y, at.z, 0, 0);
        h.getLevel().addFreshEntity(w);
        return w;
    }

    private static ServerPlayer tough(GameTestHelper h, Vec3 at) {
        ServerPlayer p = TestPlayers.survivor(h, at);
        p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1024);
        p.setHealth(1024);
        return p;
    }

    /** A player on its back, {@code behind} its head. */
    private static ServerPlayer rider(GameTestHelper h, TrueWyrm w, double behind) {
        ServerPlayer p = tough(h, MID);
        p.moveTo(w.top(behind, 0, 0).add(0, -0.1, 0));
        return p;
    }

    private static double over(TrueWyrm w, ServerPlayer p) {
        double[] at = w.locate(p.position());
        return at[2] - WyrmRules.back(at[0]);
    }

    private static WyrmPart star(TrueWyrm w, int i) {
        for (WyrmPart p : w.getParts()) if (p.star == i) return p;
        throw new IllegalStateException("no star " + i);
    }

    @GameTest(template = "empty27", batch = "true_wyrm_call", timeoutTicks = 700)
    public static void aHornByALightCallsIt(GameTestHelper h) {
        floor(h);
        Vec3 jaws = h.absoluteVec(MID);
        ServerPlayer p = tough(h, MID.add(3, 0, 0));
        h.assertTrue(BossCalls.horn(h.getLevel(), jaws, p) == null, "it came to a horn alone");
        EndCrystal light = EntityType.END_CRYSTAL.create(h.getLevel());
        light.moveTo(jaws.add(0, 0, 4));
        h.getLevel().addFreshEntity(light);
        TrueWyrm w = BossCalls.horn(h.getLevel(), jaws, p);
        h.assertTrue(w != null, "nothing answered");
        h.assertTrue(w.position().distanceTo(jaws) > 40, "it is there at once");
        h.assertTrue(BossCalls.horn(h.getLevel(), jaws, p) == null, "a second one came");
        h.assertFalse(w.hurt(h.getLevel().damageSources().generic(), 10), "it can be hurt while it arrives");
        h.succeedWhen(() -> {
            h.assertTrue(light.isRemoved(), "the light still stands");
            h.assertTrue(w.act() != SummonedBoss.ARRIVE, "it never got done arriving");
            w.discard();
        });
    }

    @GameTest(template = "empty27", batch = "true_wyrm_ride", timeoutTicks = 200)
    public static void whoeverStandsOnItGoesAlong(GameTestHelper h) {
        TrueWyrm w = wyrm(h);
        h.runAfterDelay(20, () -> {
            ServerPlayer p = rider(h, w, 30);
            Vec3 from = p.position();
            h.runAfterDelay(80, () -> {
                h.assertTrue(p.position().distanceTo(from) > 12, "it went only " + p.position().distanceTo(from));
                h.assertTrue(Math.abs(over(w, p)) < 0.3, "they are " + over(w, p) + " over its back");
                h.assertTrue(w.laden(), "it does not know that somebody is on it");
                w.discard();
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty27", batch = "true_wyrm_roll", timeoutTicks = 260)
    public static void whoeverSneaksHoldsOnAsItRolls(GameTestHelper h) {
        TrueWyrm w = wyrm(h);
        boolean[] under = {false};
        ServerPlayer[] who = {null};
        h.onEachTick(() -> under[0] |= who[0] != null && w.locate(who[0].position())[2] < -1);
        h.runAfterDelay(20, () -> {
            ServerPlayer holds = rider(h, w, 30), not = rider(h, w, 24);
            holds.setShiftKeyDown(true);
            h.runAfterDelay(10, () -> {
                h.assertTrue(Math.abs(over(w, holds)) < 0.3 && Math.abs(over(w, not)) < 0.3, "they are not on it");
                w.begin(h.getLevel(), TrueWyrm.SHAKE, holds);
                who[0] = holds;
                h.runAfterDelay(TrueWyrm.SHAKE_WARNS + WyrmRules.rollEnds() + 15, () -> {
                    h.assertTrue(under[0], "the one who holds on did not go round with it");
                    h.assertTrue(Math.abs(over(w, holds)) < 0.3, "the one who held on is " + over(w, holds) + " over its back");
                    h.assertTrue(not.hasEffect(MobEffects.SLOW_FALLING), "the one who did not hold on was not thrown off");
                    w.discard();
                    h.succeed();
                });
            });
        });
    }

    @GameTest(template = "empty27", batch = "true_wyrm_stars", timeoutTicks = 200)
    public static void itsStarsAreWhereItHurts(GameTestHelper h) {
        TrueWyrm w = wyrm(h);
        h.runAfterDelay(5, () -> {
            ServerPlayer p = tough(h, MID);
            var blow = h.getLevel().damageSources().playerAttack(p);
            float whole = w.getHealth();
            w.getParts()[12].hurt(blow, 20);
            float scales = whole - w.getHealth();
            w.invulnerableTime = 0;
            star(w, 0).hurt(blow, 20);
            float star = whole - scales - w.getHealth();
            h.assertTrue(star > 4 * scales && scales > 0, "a star takes " + star + ", its scales " + scales);
            for (int i = 0; i < 3; i++) {
                for (int k = 0; k < 40 && w.burns(i); k++) {
                    w.invulnerableTime = 0;
                    star(w, i).hurt(blow, 20);
                }
                h.assertTrue(!w.burns(i) && w.burning() == 2 - i, "star " + i + " does not go out");
                h.assertTrue(w.act() == TrueWyrm.WRITHE, "it does not feel it");
            }
            h.assertTrue(w.isAlive(), "it died with its last star");
            float left = w.getHealth();
            w.invulnerableTime = 0;
            w.getParts()[12].hurt(blow, 20);
            h.assertTrue(left - w.getHealth() > 3 * scales, "with no star left its scales still turn a blow: " + (left - w.getHealth()));
            w.discard();
            h.succeed();
        });
    }

    @GameTest(template = "empty27", batch = "true_wyrm_fall", timeoutTicks = 260)
    public static void whoeverFallsIsBorneUp(GameTestHelper h) {
        TrueWyrm w = wyrm(h);
        BlockPos.betweenClosedStream(new BlockPos(0, 0, 0), new BlockPos(26, 0, 26)).forEach(b -> h.setBlock(b, Blocks.AIR));
        for (int x = 11; x < 17; x++) for (int z = 11; z < 17; z++) h.setBlock(new BlockPos(x, 20, z), Blocks.END_STONE);
        ServerPlayer p = tough(h, new Vec3(13.5, 21, 13.5));
        p.setOnGround(true);
        h.runAfterDelay(20, () -> {
            Vec3 to = h.absoluteVec(new Vec3(20.5, -8, 13.5));
            p.setOnGround(false);
            p.moveTo(to);
            p.setDeltaMovement(0, -1.5, 0);
            p.fallDistance = 30;
            h.runAfterDelay(6, () -> {
                h.assertTrue(p.getDeltaMovement().y > 0.2, "nothing bears them up: " + p.getDeltaMovement());
                w.discard();
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty27", batch = "true_wyrm_end", timeoutTicks = 400)
    public static void whatItLeavesLiesByWhoeverFoughtIt(GameTestHelper h) {
        TrueWyrm w = wyrm(h);
        ServerPlayer p = tough(h, MID);
        for (int x = 0; x < 27; x++) for (int z = 0; z < 27; z++) for (int y = 14; y < 18; y++) h.setBlock(new BlockPos(x, y, z), Blocks.AIR); // the room's lid is ground too
        h.onEachTick(() -> p.setOnGround(true)); // the client tells it, and here is none
        h.runAfterDelay(30, () -> {
            w.hurt(h.getLevel().damageSources().playerAttack(p), 1);
            w.invulnerableTime = 0;
            w.setHealth(1);
            star(w, 1).hurt(h.getLevel().damageSources().playerAttack(p), 100);
            h.assertTrue(w.isDeadOrDying(), "it is not dead");
        });
        AABB near = new AABB(h.absoluteVec(MID), h.absoluteVec(MID)).inflate(12);
        h.succeedWhen(() -> {
            var left = h.getLevel().getEntitiesOfClass(ItemEntity.class, near, i -> i.getItem().is(ModBosses.WYRM_STAR_ITEM.get()));
            h.assertTrue(left.size() == 1, "Wyrm Stars by them: " + left.size() + " " + w.deathTime + h.getLevel().getEntitiesOfClass(ItemEntity.class, near.inflate(100)).stream().map(i -> i.getItem() + " " + i.position().subtract(h.absoluteVec(MID))).toList());
        });
    }

    @GameTest(template = "empty27", batch = "true_wyrm_rush", timeoutTicks = 200)
    public static void aLevelRushHurtsWhomItMeets(GameTestHelper h) {
        TrueWyrm w = wyrm(h);
        ServerPlayer p = tough(h, MID.add(0, 40, 24)); // as if on a pillar, on the line of its jaws
        p.setNoGravity(true);
        h.runAfterDelay(65, () -> { // nothing hurts a player who has just come
            w.moveTo(p.getX(), p.getY() - 1, p.getZ() - 24, 0, 0);
            w.lay();
            w.setTarget(p);
            w.begin(h.getLevel(), TrueWyrm.RUSH, p);
        });
        h.succeedWhen(() -> {
            h.assertFalse(w.laden(), "whoever is before its jaws counts as on its back");
            h.assertTrue(p.getHealth() < p.getMaxHealth(), "it goes through them and does nothing");
            w.discard();
        });
    }

    @GameTest(template = "empty27", batch = "true_wyrm_killed", timeoutTicks = 300)
    public static void whoeverKillsItFromItsBackIsSetDown(GameTestHelper h) {
        TrueWyrm w = wyrm(h);
        ServerPlayer p = tough(h, MID);
        p.setOnGround(true);
        h.runAfterDelay(20, () -> p.moveTo(w.top(30, 0, 0).add(0, -0.1, 0)));
        h.runAfterDelay(30, () -> {
            h.assertTrue(w.laden(), "they are not on it");
            w.setHealth(1);
            star(w, 1).hurt(h.getLevel().damageSources().playerAttack(p), 100);
            h.assertTrue(w.isDeadOrDying(), "it is not dead");
        });
        h.runAfterDelay(33, () -> h.assertTrue(p.getDeltaMovement().subtract(0, p.getDeltaMovement().y, 0).length() > 0.05 || p.getDeltaMovement().y < 0, "nothing brings them back: " + p.getDeltaMovement()));
        h.runAfterDelay(35, () -> {
            h.assertFalse(w.laden(), "they still count as on its back");
            w.discard();
            h.succeed();
        });
    }

    /** Whoever stands still on its back keeps their place on it, up and down and round every bend. */
    @GameTest(template = "empty27", batch = "true_wyrm_keeps", timeoutTicks = 300)
    public static void nobodySlidesAlongItsBack(GameTestHelper h) {
        TrueWyrm w = wyrm(h);
        ServerPlayer p = tough(h, MID);
        h.runAfterDelay(20, () -> p.moveTo(w.top(30, 0.5, 0).add(0, -0.1, 0))); // no client lets them fall onto it
        // Where they got on, and where they are at the end. Whether the test looks before or after they are carried along changes
        // from tick to tick, and it is six tenths of a block farther back before: so the nearest of eight looks.
        double[] got = {99, 99};
        for (int t = 0; t < 8; t++) {
            h.runAfterDelay(30 + t, () -> got[0] = Math.min(got[0], w.locate(p.position())[0]));
            h.runAfterDelay(137 + t, () -> got[1] = Math.min(got[1], w.locate(p.position())[0]));
        }
        for (int t = 40; t <= 144; t += 8) h.runAfterDelay(t, () -> {
            for (double b = 5; b < 70; b += 2.5) for (double s = -1; s <= 1; s++) {
                if (w.spot(b).uy < 0.4 || w.rollAt(b, 1) != 0) continue; // on its side there
                // the edge of the ground grown on it hangs over where it climbs: nobody can stand under there, only above or below
                if (w.spot(b).uy < 0.65 && Math.abs(WyrmRules.back(b + 0.4) - WyrmRules.back(b - 0.4)) > 0.3) continue;
                double[] at = w.locate(w.top(b, s, 0));
                h.assertTrue(Math.abs(at[0] - b) < 0.1 && Math.abs(at[1] - s) < 0.1 && Math.abs(at[2] - WyrmRules.back(b)) < 0.1, "what is " + b + " behind its head and " + s + " aside is taken for " + at[0] + ", " + at[1] + " where it is " + w.spot(b).uy + " upright");
            }
        });
        h.runAfterDelay(145, () -> { // before it shakes itself
            double[] at = w.locate(p.position());
            h.assertTrue(Math.abs(got[1] - got[0]) < 0.5 && Math.abs(at[1] - 0.5) < 0.5, "they slid from " + got[0] + " to " + got[1] + " behind its head, from 0.5 to " + at[1] + " aside");
            w.discard();
            h.succeed();
        });
    }

    @GameTest(template = "empty27", batch = "wyrm_star", timeoutTicks = 200)
    public static void aWyrmStarLetsOneFly(GameTestHelper h) {
        floor(h);
        ServerPlayer p = TestPlayers.survivor(h, MID);
        h.assertFalse(p.mayFly(), "they can fly already");
        BlockPos at = new BlockPos(4, 1, 4);
        h.setBlock(at, ModBosses.WYRM_STAR.get());
        h.runAfterDelay(20, () -> {
            h.assertTrue(p.mayFly() && WyrmStarBlock.lifts(p), "they can't fly by it");
            p.getAbilities().flying = true;
            h.setBlock(at, Blocks.AIR);
            h.runAfterDelay(45, () -> {
                h.assertFalse(p.mayFly() || p.getAbilities().flying, "they still fly with it gone");
                h.assertTrue(p.hasEffect(MobEffects.SLOW_FALLING), "they fall");
                h.succeed();
            });
        });
    }

    /** They are back in mid-air and no longer flying: a hard fall, from a beacon's reach a deadly one. */
    @GameTest(template = "empty27", batch = "wyrm_star_quit", timeoutTicks = 100)
    public static void whoLeavesTheGameFlyingByAWyrmStarComesBackFallingSlowly(GameTestHelper h) {
        ServerPlayer p = TestPlayers.survivor(h, MID.add(0, 8, 0));
        BlockPos at = new BlockPos(4, 1, 4);
        h.setBlock(at, ModBosses.WYRM_STAR.get());
        h.runAfterDelay(20, () -> {
            WyrmStarBlock.leaves(p);
            h.assertFalse(p.hasEffect(MobEffects.SLOW_FALLING), "who doesn't fly needs none");
            p.getAbilities().flying = true;
            WyrmStarBlock.leaves(p);
            h.assertTrue(p.hasEffect(MobEffects.SLOW_FALLING), "they will fall");
            p.getAbilities().flying = false; // as they come back
            h.setBlock(at, Blocks.AIR);
            nearlyOver(p);
            WyrmStarBlock.returns(p);
        });
        h.runAfterDelay(35, () -> {
            var left = p.getEffect(MobEffects.SLOW_FALLING);
            h.assertTrue(left != null && !left.endsWithin(100), "it runs out on the way down");
            h.succeed();
        });
    }

    @GameTest(template = "empty27", batch = "wyrm_star_high", timeoutTicks = 200)
    public static void whoLeavesAWyrmStarHighUpComesDownSoftlyAllTheWay(GameTestHelper h) {
        ServerPlayer p = TestPlayers.survivor(h, MID.add(0, 8, 0));
        BlockPos at = new BlockPos(4, 1, 4);
        h.setBlock(at, ModBosses.WYRM_STAR.get());
        h.runAfterDelay(20, () -> {
            p.getAbilities().flying = true;
            h.setBlock(at, Blocks.AIR);
        });
        h.runAfterDelay(65, () -> {
            nearlyOver(p);
        });
        h.runAfterDelay(80, () -> {
            var left = p.getEffect(MobEffects.SLOW_FALLING);
            h.assertTrue(left != null && !left.endsWithin(100), "it runs out on the way down");
            h.setBlock(BlockPos.containing(MID.add(0, 8, 0)), Blocks.WATER);
        });
        h.runAfterDelay(90, () -> nearlyOver(p));
        h.runAfterDelay(105, () -> {
            var left = p.getEffect(MobEffects.SLOW_FALLING);
            h.assertTrue(left == null || left.endsWithin(60), "it starts over for one who is down, in water");
            h.succeed();
        });
    }

    private static void nearlyOver(ServerPlayer p) {
        p.removeEffect(MobEffects.SLOW_FALLING);
        p.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.SLOW_FALLING, 60));
    }
}
