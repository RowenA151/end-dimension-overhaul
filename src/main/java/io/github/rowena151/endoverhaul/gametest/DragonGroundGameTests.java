package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.DragonAttackConfig;
import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import io.github.rowena151.endoverhaul.dragon.DragonAttacks;
import io.github.rowena151.endoverhaul.dragon.DragonHull;
import io.github.rowena151.endoverhaul.registry.ModDragon;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The dragon within reach of swords (playtest 2026-12-27): it lands by whom it fights, strikes back there, and is up again in time. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class DragonGroundGameTests {
    private DragonGroundGameTests() {}

    /** Over an open floor, its nest far away, its towers down. */
    private static ClusterDragon dragon(GameTestHelper h, Vec3 rel) {
        for (BlockPos p : BlockPos.betweenClosed(0, 1, 0, 26, 1, 26)) h.setBlock(p.immutable(), Blocks.END_STONE);
        ClusterDragon d = ModDragon.CLUSTER_DRAGON.get().create(h.getLevel());
        Vec3 at = h.absoluteVec(rel);
        d.moveTo(at.x, at.y, at.z, 90.0F, 0.0F); // its head toward +x
        d.setFightOrigin(h.absolutePos(new BlockPos(300, 1, 13)));
        h.getLevel().addFreshEntity(d);
        d.getPhaseManager().setPhase(EnderDragonPhase.HOLDING_PATTERN);
        d.provoke();
        return d;
    }

    private static ServerPlayer player(GameTestHelper h, Vec3 rel) {
        ServerPlayer p = TestPlayers.survivor(h, rel);
        p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(200);
        p.setHealth(200);
        p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
        return p;
    }

    private static void done(GameTestHelper h, ClusterDragon d) {
        d.attacks().abort();
        d.discard();
        h.succeed();
    }

    /** With flat ground by somebody it lands there, near them, and is up again when its rest is over. */
    @GameTest(template = "empty27", batch = "dragon_ground_rest", skyAccess = true, timeoutTicks = 500)
    public static void itRestsOnOpenGroundByAFighter(GameTestHelper h) {
        ClusterDragon d = dragon(h, new Vec3(18.5, 12, 18.5));
        ServerPlayer p = player(h, new Vec3(5.5, 2, 5.5));
        h.assertTrue(d.attacks().restForTests(h.getLevel(), p), "it found no place on open flat ground");
        double floor = h.absoluteVec(new Vec3(0, 2, 0)).y;
        int[] down = {0};
        h.onEachTick(() -> {
            if (!d.attacks().downForTests()) {
                if (down[0] > 0 && d.attacks().beat() == DragonAttacks.Beat.NONE) {
                    h.assertTrue(down[0] >= DragonAttackConfig.GROUND_STAY.i() - 5, "it stayed only " + down[0] + " ticks");
                    h.assertTrue(d.getY() > floor + 6, "its rest is over and it is still down");
                    done(h, d);
                }
                return;
            }
            down[0]++;
            h.assertTrue(Math.abs(d.getY() - DragonAttacks.CRASH_HEIGHT - floor) < 1.6, "it stands " + (d.getY() - floor) + " over the floor");
            double off = Math.hypot(d.getX() - p.getX(), d.getZ() - p.getZ());
            h.assertTrue(off < 16, "it rests " + off + " blocks from them");
        });
    }

    /** No ground: it does not come down (over a pool, or a pit where the floor was). */
    @GameTest(template = "empty27", batch = "dragon_ground_none", skyAccess = true, timeoutTicks = 100)
    public static void itDoesNotLandInAPoolOrByItsNest(GameTestHelper h) {
        ClusterDragon d = dragon(h, new Vec3(18.5, 12, 18.5));
        d.setNoAi(true);
        ServerPlayer p = player(h, new Vec3(5.5, 2, 5.5));
        d.setFightOrigin(h.absolutePos(new BlockPos(13, 2, 13)));
        Vec3 nest = h.absoluteVec(new Vec3(13.5, 2, 13.5));
        if (d.attacks().restForTests(h.getLevel(), p)) {
            Vec3 at = d.attacks().spotForTests();
            h.assertTrue(at.multiply(1, 0, 1).distanceTo(nest.multiply(1, 0, 1)) >= DragonAttackConfig.GROUND_NEST.get() * d.renderScale() - 0.1, "it lands in its nest");
        }
        d.setFightOrigin(h.absolutePos(new BlockPos(300, 1, 13)));
        for (BlockPos b : BlockPos.betweenClosed(12, 1, 0, 14, 1, 26)) h.setBlock(b.immutable(), Blocks.WATER);
        for (BlockPos b : BlockPos.betweenClosed(0, 1, 12, 26, 1, 14)) h.setBlock(b.immutable(), Blocks.WATER);
        if (d.attacks().restForTests(h.getLevel(), p)) {
            Vec3 at = d.attacks().spotForTests();
            for (BlockPos b : BlockPos.betweenClosed(BlockPos.containing(at).offset(-3, -1, -3), BlockPos.containing(at).offset(3, -1, 3)))
                h.assertTrue(h.getLevel().getFluidState(b).isEmpty(), "it lands in a pool, at " + h.relativePos(b));
        }
        done(h, d);
    }

    /** Hurt enough down there, it is up at once. */
    @GameTest(template = "empty27", batch = "dragon_ground_hurt", skyAccess = true, timeoutTicks = 200)
    public static void aTenthOfItsHealthSendsItUpAgain(GameTestHelper h) {
        ClusterDragon d = dragon(h, new Vec3(13.5, 2 + DragonAttacks.CRASH_HEIGHT, 13.5));
        ServerPlayer p = player(h, new Vec3(13.5, 2, 1.5));
        d.attacks().standForTests(p);
        h.runAfterDelay(5, () -> {
            h.assertTrue(d.attacks().downForTests(), "it does not stand");
            d.setHealth(d.getHealth() - d.getMaxHealth() * 0.11F);
        });
        h.runAfterDelay(8, () -> {
            h.assertFalse(d.attacks().downForTests(), "it goes on standing there");
            done(h, d);
        });
    }

    private static void struck(GameTestHelper h, double on, double by, int lands) {
        ClusterDragon d = dragon(h, new Vec3(13.5, 2 + DragonAttacks.CRASH_HEIGHT, 13.5));
        d.setYRot(135); // corner to corner: the only way its whole length fits in the room
        double[] f = DragonHull.forward(135), r = DragonHull.right(135);
        double s = d.renderScale();
        ServerPlayer p = player(h, new Vec3(13.5 + (f[0] * on + r[0] * by) * s, 2, 13.5 + (f[1] * on + r[1] * by) * s));
        d.attacks().standForTests(p);
        d.attacks().clearStruckForTests();
        int[] since = {-1};
        h.onEachTick(() -> {
            if (since[0] < 0 && d.attacks().strikingForTests()) since[0] = 0;
            else if (since[0] >= 0) since[0]++;
            boolean hurt = d.attacks().struckForTests().contains(p.getUUID()); // (the test world is peaceful)
            h.assertFalse(hurt && since[0] < lands - 2, "it struck after only " + since[0] + " ticks of drawing itself up");
            h.assertFalse(since[0] > lands + 5 && !hurt, "its blow missed whoever stood still for it");
            if (hurt) done(h, d);
        });
    }

    @GameTest(template = "empty27", batch = "dragon_ground_bite", skyAccess = true, timeoutTicks = 200)
    public static void itBitesWhoeverStandsBeforeIt(GameTestHelper h) {
        struck(h, 8, 0, 20);
    }

    @GameTest(template = "empty27", batch = "dragon_ground_tail", skyAccess = true, timeoutTicks = 200)
    public static void itsTailStrikesWhoeverStandsBehindIt(GameTestHelper h) {
        struck(h, -8.5, 0, 19);
    }

    @GameTest(template = "empty27", batch = "dragon_ground_wings", skyAccess = true, timeoutTicks = 200)
    public static void itsWingsStrikeWhoeverStandsBesideIt(GameTestHelper h) {
        struck(h, 0, 5.5, 22);
    }

    /** On its perch in a fight it waits for someone to come, far longer than vanilla's five seconds. */
    @GameTest(template = "empty27", batch = "dragon_ground_perch", skyAccess = true, timeoutTicks = 400)
    public static void onItsPerchItWaitsForSomeoneToCome(GameTestHelper h) {
        ClusterDragon d = dragon(h, new Vec3(23.5, 2, 13.5));
        ServerPlayer p = player(h, new Vec3(1.5, 2, 13.5));
        d.setFightOrigin(h.absolutePos(new BlockPos(23, 2, 13)));
        d.fighters().attackedBy(p);
        d.getPhaseManager().setPhase(EnderDragonPhase.SITTING_SCANNING);
        h.assertTrue(d.distanceTo(p) > 20, "the test's player is within its sight already");
        int wait = DragonAttackConfig.PERCH_WAIT.i();
        h.runAfterDelay(wait - 20, () -> h.assertTrue(d.getPhaseManager().getCurrentPhase().getPhase() == EnderDragonPhase.SITTING_SCANNING, "it left after less than " + (wait - 20) + " ticks"));
        h.runAfterDelay(wait + 30, () -> {
            h.assertFalse(d.getPhaseManager().getCurrentPhase().getPhase() == EnderDragonPhase.SITTING_SCANNING, "it never leaves");
            done(h, d);
        });
    }
}
