package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import io.github.rowena151.endoverhaul.dragon.ClusterFights;
import io.github.rowena151.endoverhaul.dragon.DragonCollision;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.skylayer.SkyGround;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Rowen, 2026-12-22: "The Ender Dragon can spawn stuck in map geometry ... It should spawn flying above in the sky, and
 * the player should see it settle in the nest". On real terrain: a portal dragon and a wild one, flown tick by tick.
 */
final class DragonArrivalSmoke {
    private DragonArrivalSmoke() {}

    static void run(ServerLevel end, ClusterLattice l) {
        fly(end, ClusterFights.ensureDragon(end, l.cluster(0, 0), true), "the spawn cluster's dragon");
        fly(end, ClusterFights.ensureDragon(end, l.cluster(1, 0), true), "the next cluster's dragon");
        fly(end, ClusterFights.ensureWild(end, WildDragonGameTests.someWildNest(l), true), "a wild dragon");
    }

    private static void fly(ServerLevel end, ClusterDragon d, String name) {
        SmokeTest.require(d != null, name + " did not come");
        try {
            var o = d.getFightOrigin();
            SmokeTest.require(d.isArriving(), name + " is not flying in");
            SmokeTest.require(d.getY() > SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING, d.getBlockX(), d.getBlockZ()) + 5, name + " came inside or under the land at " + d.position());
            double high = d.getY() - o.getY();
            for (int t = 0; t < 600; t++) {
                step(d);
                SmokeTest.require(!DragonCollision.embedded(d), name + " flew into something on its circle at " + d.position());
            }
            SmokeTest.require(d.isArriving() && d.getY() - o.getY() > 40, name + " came down with no one there to see it: " + d.position());
            d.seenForTests();
            // hit on its way down it breaks off and fights; left alone again, it comes down after all
            for (int t = 0; t < 2400 && d.isArriving(); t++) step(d);
            for (int t = 0; t < 20; t++) step(d);
            SmokeTest.require(d.getPhaseManager().getCurrentPhase().getPhase() == EnderDragonPhase.LANDING, name + " did not turn in: " + d.position());
            d.provoke();
            step(d);
            SmokeTest.require(d.getPhaseManager().getCurrentPhase().getPhase() != EnderDragonPhase.LANDING, name + " let itself be hit on its way down");
            d.calmNowForTests();
            d.arrive(null);
            d.seenForTests();
            int ticks = settle(d, name, 2400);
            EndOverhaul.LOGGER.info("SMOKE arrival: {} came in {} over its nest {}, down in {} ticks", name, Math.round(high), o, ticks);
            // every later landing comes in from its low circle, whichever side it is on
            for (int side = 0; side < 8; side++) {
                double a = side * Math.PI / 4;
                double x = o.getX() + Math.cos(a) * 50, z = o.getZ() + Math.sin(a) * 50;
                d.moveTo(x, Math.max(o.getY() + 12, SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING, (int) x, (int) z) + 14), z, 0, 0);
                d.setDeltaMovement(0, 0, 0);
                d.getPhaseManager().setPhase(EnderDragonPhase.HOLDING_PATTERN);
                step(d);
                boolean clear = !DragonCollision.embedded(d); // put down inside a hill by this test, not by its flight: skip
                d.getPhaseManager().setPhase(EnderDragonPhase.LANDING);
                if (clear) settle(d, name + " landing from side " + side, 900);
            }
            // killed on any side of the nest: some nests' rims used to keep a dying dragon out of reach of its perch for good
            for (int side = 0; side < 8; side++) die(d, name + " killed on side " + side, side * Math.PI / 4);
        } finally {
            if (!d.isRemoved()) d.discard();
        }
    }

    /** Killed out on its circle, it flies home over the land and dies; nothing holds it at 1 health. */
    private static void die(ClusterDragon d, String name, double a) {
        var o = d.getFightOrigin();
        d.reviveForTests();
        d.moveTo(o.getX() + Math.cos(a) * 50, o.getY() + 60, o.getZ() + Math.sin(a) * 50, 0, 0);
        d.setHealth(1.0F);
        d.getPhaseManager().setPhase(EnderDragonPhase.DYING);
        int t = 0;
        for (; t < 400 && !d.isDeadOrDying(); t++) {
            step(d);
            SmokeTest.require(d.isDeadOrDying() || !DragonCollision.embedded(d), name + " flew into the land on its way home to die, at " + d.position());
        }
        SmokeTest.require(d.isDeadOrDying(), name + " is stuck at " + d.getHealth() + " health at " + d.position());
        SmokeTest.require(t < EndOverhaulConfig.dragonDeathFlight(), name + " never reached its nest to die: " + d.position());
        EndOverhaul.LOGGER.info("SMOKE last blow: {}, died over its nest in {} ticks", name, t);
    }

    private static void step(ClusterDragon d) {
        d.tickCount++;
        d.tick();
    }

    /** Flies it until it sits; it may touch nothing until it is over the nest, sinking onto its perch. */
    private static int settle(ClusterDragon d, String name, int most) {
        var o = d.getFightOrigin();
        for (int t = 0; t < most; t++) {
            step(d);
            if (d.getPhaseManager().getCurrentPhase().isSitting()) {
                SmokeTest.require(d.position().distanceTo(o.getBottomCenter()) < 1.5, name + " sat down at " + d.position() + ", not on its perch " + o);
                return t;
            }
            double out = Math.hypot(d.getX() - o.getX() - 0.5, d.getZ() - o.getZ() - 0.5);
            if (out > 1.0) SmokeTest.require(!DragonCollision.embedded(d), name + " flew into the land " + Math.round(out) + " out, at " + d.position());
        }
        throw new IllegalStateException(name + " never settled: " + d.position() + " in " + d.getPhaseManager().getCurrentPhase().getPhase());
    }
}
