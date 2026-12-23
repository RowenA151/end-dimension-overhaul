package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import io.github.rowena151.endoverhaul.dragon.ClusterFights;
import io.github.rowena151.endoverhaul.dragon.DragonCollision;
import io.github.rowena151.endoverhaul.dragon.RagwingNest;
import io.github.rowena151.endoverhaul.dragon.WildNest;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.registry.ModChorusWood;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModLith;
import io.github.rowena151.endoverhaul.skylayer.SkyGround;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.level.block.Blocks;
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

    /** The wild nests round the origin, as they lie on their land: a rim to be seen, a bare middle, a way in on foot, its urn. */
    static void nests(ServerLevel end, ClusterLattice l) {
        int e = l.settings().endScale(), seen = 0;
        for (int i = 0; i < 25 && seen < 4; i++) {
            for (var w : l.cluster(i % 5 - 2, i / 5 - 2).wild()) {
                int x = w.centerX() * e, z = w.centerZ() * e;
                for (int cx = -3; cx <= 3; cx++) for (int cz = -3; cz <= 3; cz++) end.getChunk((x >> 4) + cx, (z >> 4) + cz);
                BlockPos o = WildNest.lay(end, x, z);
                SmokeTest.require(o != null, "no ground for the wild nest at " + x + "," + z);
                RagwingNest.Plan plan = WildNest.plan(end.getSeed(), x, z);
                int rim = 0, laid = 0, urns = 0;
                for (var c : plan.cells()) {
                    var kind = c.kind();
                    if (kind != RagwingNest.Kind.BOUGH && kind != RagwingNest.Kind.BONE) continue;
                    rim++;
                }
                for (BlockPos p : BlockPos.betweenClosed(o.offset(-18, -5, -18), o.offset(18, 14, 18))) // it leans with the land, so not cell by cell
                    if (end.getBlockState(p).is(Blocks.BONE_BLOCK) || end.getBlockState(p).is(ModChorusWood.CHORUS_WOOD.get())) laid++;
                SmokeTest.require(laid > rim * 0.8, "only " + laid + " of the " + rim + " blocks of the nest's rim lie at " + o);
                int r = EndOverhaulConfig.wildNestRadius();
                for (BlockPos p : BlockPos.betweenClosed(o.offset(-r, -4, -r), o.offset(r, 5, r))) {
                    if (end.getBlockEntity(p) instanceof RandomizableContainer urn && WildNest.URN_LOOT.equals(urn.getLootTable())) urns++;
                }
                SmokeTest.require(urns == 1, urns + " urns of plunder in the nest at " + o);
                for (int dx = -2; dx <= 2; dx++)
                    for (int dz = -2; dz <= 2; dz++) SmokeTest.require(end.getBlockState(o.offset(dx, 2, dz)).isAir(), "in the middle of the nest at " + o + " stands " + end.getBlockState(o.offset(dx, 2, dz)) + " (" + end.getBiome(o).unwrapKey().orElse(null) + ")");
                // a new dragon takes the nest: what stands stays, what is gone comes back
                java.util.Map<BlockPos, net.minecraft.world.level.block.state.BlockState> was = new java.util.HashMap<>();
                for (BlockPos p : BlockPos.betweenClosed(o.offset(-18, -6, -18), o.offset(18, 20, 18))) was.put(p.immutable(), end.getBlockState(p));
                int gone = 0;
                for (var b : was.entrySet())
                    if (b.getValue().is(ModChorusWood.CHORUS_WOOD.get()) && b.getKey().hashCode() % 7 == 0) {
                        end.setBlock(b.getKey(), Blocks.AIR.defaultBlockState(), 2);
                        gone++;
                    }
                SmokeTest.require(gone > 0 && o.equals(WildNest.lay(end, x, z)), "the nest at " + o + " moved when it was laid again");
                int other = 0;
                for (var b : was.entrySet()) if (!end.getBlockState(b.getKey()).equals(b.getValue())) other++;
                SmokeTest.require(other <= gone / 4, other + " blocks differ after the nest at " + o + " was laid again (" + gone + " were taken)");
                ground(end, x, z);
                EndOverhaul.LOGGER.info("SMOKE relaid: {} taken, {} differ", gone, other);
                EndOverhaul.LOGGER.info("SMOKE ragwing nest at {}: {} of {} rim blocks", o, laid, rim);
                seen++;
            }
        }
        SmokeTest.require(seen > 0, "no wild nest near the origin");
    }

    /** The land round the nest stays End Stone: burnt near it only, and torn by claws where its dragon comes in. */
    private static void ground(ServerLevel end, int x, int z) {
        double way = WildNest.way(end.getSeed(), x, z);
        int land = 0, burnt = 0, furrows = 0, torn = 0;
        for (int dx = -45; dx <= 45; dx++)
            for (int dz = -45; dz <= 45; dz++) {
                if (dx * dx + dz * dz > 45 * 45) continue;
                int y = SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x + dx, z + dz) - 1;
                if (y <= end.getMinBuildHeight() + 1) continue;
                var top = end.getBlockState(new BlockPos(x + dx, y, z + dz));
                land++;
                if (top.is(ModGround.SCORCHED_END_STONE.get())) burnt++;
                if (!RagwingNest.furrow(way, EndOverhaulConfig.wildNestRadius(), EndOverhaulConfig.wildNestLandings(), dx + 0.5, dz + 0.5)) continue;
                furrows++;
                if (top.is(ModLith.WORN_END_STONE.get()) || top.is(ModGround.CRUSTED_END_STONE.get())) torn++;
            }
        EndOverhaul.LOGGER.info("SMOKE ragwing ground at {} {}: {} of {} columns burnt, {} of {} torn", x, z, burnt, land, torn, furrows);
        SmokeTest.require(burnt > 0 && burnt < land * 0.35, burnt + " of " + land + " columns burnt round the nest at " + x + "," + z);
        SmokeTest.require(torn * 2 >= furrows, "only " + torn + " of " + furrows + " columns torn by claws before the nest at " + x + "," + z);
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
                for (int k = 0; k < 60 && d.getPhaseManager().getCurrentPhase().isSitting(); k++) step(d); // its nest does not push it off
                SmokeTest.require(!d.getPhaseManager().getCurrentPhase().isSitting() || d.position().distanceTo(o.getBottomCenter()) < 1.5, name + " was pushed off its perch " + o + " to " + d.position());
                return t;
            }
            double out = Math.hypot(d.getX() - o.getX() - 0.5, d.getZ() - o.getZ() - 0.5);
            if (out > 1.0) SmokeTest.require(!DragonCollision.embedded(d), name + " flew into the land " + Math.round(out) + " out, at " + d.position());
        }
        throw new IllegalStateException(name + " never settled: " + d.position() + " in " + d.getPhaseManager().getCurrentPhase().getPhase());
    }
}
