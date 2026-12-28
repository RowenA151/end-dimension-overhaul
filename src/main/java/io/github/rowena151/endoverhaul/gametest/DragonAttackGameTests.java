package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.chain.ChainShot;
import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import io.github.rowena151.endoverhaul.dragon.DragonAttacks;
import io.github.rowena151.endoverhaul.dragon.DragonFightPlan.Attack;
import io.github.rowena151.endoverhaul.dragon.DragonFightPlan.Phase;
import io.github.rowena151.endoverhaul.registry.ModDragon;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Change plan 2026-12-20 (dragon track, PR 4): the dragon's three phases and its attacks. Each test holds a dragon with no
 * AI and ticks its attacks by hand, so the telegraph, the strike and who it reaches can be read exactly. Who was struck
 * is read from the attacks' own record (a mock player may be immune to harm for its first seconds).
 */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class DragonAttackGameTests {
    private DragonAttackGameTests() {}

    private static ClusterDragon dragon(GameTestHelper h, Vec3 rel) {
        ClusterDragon d = ModDragon.CLUSTER_DRAGON.get().create(h.getLevel());
        Vec3 at = h.absoluteVec(rel);
        d.moveTo(at.x, at.y, at.z, 90.0F, 0.0F); // its head toward +x
        d.setNoAi(true);
        d.setFightOrigin(h.absolutePos(new BlockPos(13, 1, 13)));
        d.setDeltaMovement(Vec3.ZERO);
        h.getLevel().addFreshEntity(d);
        return d;
    }

    private static ServerPlayer player(GameTestHelper h, Vec3 rel) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.getAbilities().instabuild = false;
        Vec3 at = h.absoluteVec(rel);
        p.moveTo(at.x, at.y, at.z);
        return p;
    }

    private static void done(GameTestHelper h, ClusterDragon d, ServerPlayer... players) {
        d.attacks().abort();
        d.discard();
        for (ServerPlayer p : players) {
            h.getLevel().getServer().getPlayerList().remove(p);
            p.discard();
        }
        h.succeed();
    }

    /** The pool a dragon's fireball leaves is recoloured on the client only: it still holds vanilla's breath, and a glass bottle fills from it. */
    @GameTest(template = "empty27", timeoutTicks = 100)
    public static void aBottleStillFillsFromTheDragonsOwnBreath(GameTestHelper h) {
        for (int x = 9; x <= 17; x++) for (int z = 9; z <= 17; z++) h.setBlock(new BlockPos(x, 1, z), Blocks.END_STONE);
        ClusterDragon d = dragon(h, new Vec3(13.5, 20, 13.5));
        var level = h.getLevel();
        var ball = new net.minecraft.world.entity.projectile.DragonFireball(level, d, new Vec3(0, -1, 0));
        Vec3 at = h.absoluteVec(new Vec3(13.5, 5, 13.5));
        ball.moveTo(at.x, at.y, at.z);
        level.addFreshEntity(ball);
        h.runAfterDelay(40, () -> {
            var pools = level.getEntitiesOfClass(net.minecraft.world.entity.AreaEffectCloud.class, new net.minecraft.world.phys.AABB(at, at).inflate(8), c -> c.getOwner() == d);
            h.assertTrue(pools.size() == 1, "the fireball left " + pools.size() + " pools");
            var pool = pools.get(0);
            h.assertTrue(pool.getParticle().getType() == net.minecraft.core.particles.ParticleTypes.DRAGON_BREATH, "the pool holds " + pool.getParticle());
            ServerPlayer p = player(h, new Vec3(13.5, 2, 13.5));
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.GLASS_BOTTLE));
            float was = pool.getRadius();
            p.gameMode.useItem(p, level, p.getMainHandItem(), net.minecraft.world.InteractionHand.MAIN_HAND);
            h.assertTrue(p.getMainHandItem().is(net.minecraft.world.item.Items.DRAGON_BREATH), "the bottle holds " + p.getMainHandItem());
            h.assertTrue(pool.getRadius() == was - 0.5F, "the pool did not thin: " + was + " to " + pool.getRadius());
            pool.discard();
            done(h, d, p);
        });
    }

    @GameTest(template = "empty27", timeoutTicks = 40)
    public static void phaseThreeComesWithHealthAndTheAnchorsWithIt(GameTestHelper h) {
        ClusterDragon d = dragon(h, new Vec3(13.5, 10, 13.5));
        h.assertFalse(d.fightPhase() == Phase.UNBOUND, "a hale dragon is in phase 3");
        h.assertFalse(d.canBeAnchored() && d.crystalsAlive() == 0 && d.getHealth() > d.getMaxHealth() * 0.5F, "a hale dragon can be anchored");
        d.setHealth(d.getMaxHealth() * 0.3F);
        h.assertTrue(d.fightPhase() == Phase.UNBOUND, "a dragon at 30% is not in phase 3");
        done(h, d);
    }

    @GameTest(template = "empty27", timeoutTicks = 100)
    public static void theDirectorStartsAnAttackOnAProvokedDragon(GameTestHelper h) {
        ClusterDragon d = dragon(h, new Vec3(13.5, 10, 13.5));
        ServerPlayer p = player(h, new Vec3(5.5, 1, 5.5));
        d.getPhaseManager().setPhase(EnderDragonPhase.HOLDING_PATTERN);
        d.provoke();
        d.attacks().readyNow();
        d.attacks().tickForTests(h.getLevel());
        var phase = d.getPhaseManager().getCurrentPhase().getPhase();
        h.assertTrue(d.attacks().current() != null || phase != EnderDragonPhase.HOLDING_PATTERN,
                "a provoked dragon with a player near started nothing (still " + phase + ")");
        done(h, d, p);
    }

    /** Rowen (Dec 21): in phase 3 the dragon still lands now and then, between its airborne attacks. */
    @GameTest(template = "empty27", timeoutTicks = 100)
    public static void inPhaseThreeItStillComesDownToItsPerch(GameTestHelper h) {
        ClusterDragon d = dragon(h, new Vec3(13.5, 10, 13.5));
        ServerPlayer p = player(h, new Vec3(5.5, 1, 5.5));
        d.setHealth(d.getMaxHealth() * 0.3F);
        d.getPhaseManager().setPhase(EnderDragonPhase.HOLDING_PATTERN);
        d.provoke();
        d.attacks().readyNow();
        d.attacks().landDueForTests();
        d.attacks().tickForTests(h.getLevel());
        var phase = d.getPhaseManager().getCurrentPhase().getPhase();
        h.assertTrue(phase == EnderDragonPhase.LANDING_APPROACH, "a phase-3 dragon due a ground window did not head for its perch (" + phase + ")");
        h.assertTrue(d.attacks().current() == null, "it started an attack instead of landing");
        done(h, d, p);
    }

    /** Due on its perch in a fight it goes straight down, not round the towers first; at peace it takes its time. */
    @GameTest(template = "empty27", timeoutTicks = 100)
    public static void inAFightItFliesStraightToItsPerch(GameTestHelper h) {
        ClusterDragon d = dragon(h, new Vec3(13.5, 10, 13.5));
        var phases = d.getPhaseManager();
        phases.setPhase(EnderDragonPhase.LANDING_APPROACH);
        phases.getCurrentPhase().doServerTick();
        h.assertTrue(phases.getCurrentPhase().getPhase() == EnderDragonPhase.LANDING_APPROACH, "a calm dragon left out its way round (" + phases.getCurrentPhase().getPhase() + ")");
        d.provoke();
        phases.setPhase(EnderDragonPhase.LANDING_APPROACH);
        phases.getCurrentPhase().doServerTick();
        h.assertTrue(phases.getCurrentPhase().getPhase() == EnderDragonPhase.LANDING, "a fighting dragon went round first (" + phases.getCurrentPhase().getPhase() + ")");
        done(h, d);
    }

    /** The band it will sweep follows someone climbing on, and one who hops on the spot does not send it over their head. */
    @GameTest(template = "empty27", batch = "dragon_sweep_follows", timeoutTicks = 200)
    public static void theTowerSweepFollowsAClimber(GameTestHelper h) {
        for (int y = 1; y < 13; y++) h.setBlock(new BlockPos(20, y, 13), Blocks.OBSIDIAN);
        var crystal = new net.minecraft.world.entity.boss.enderdragon.EndCrystal(h.getLevel(), 0, 0, 0);
        Vec3 top = h.absoluteVec(new Vec3(20.5, 13, 13.5));
        crystal.moveTo(top.x, top.y, top.z);
        h.getLevel().addFreshEntity(crystal);
        ClusterDragon d = dragon(h, new Vec3(8.5, 10, 13.5));
        ServerPlayer climber = player(h, new Vec3(18.5, 7, 13.5));
        d.getPhaseManager().setPhase(EnderDragonPhase.HOLDING_PATTERN);
        d.provoke();
        d.attacks().clearStruckForTests();
        h.assertTrue(d.attacks().startForTests(h.getLevel(), Attack.TOWER_SWEEP, climber), "no sweep");
        int[] t = {0};
        boolean[] second = {false};
        h.onEachTick(() -> {
            t[0]++;
            double y = second[0] ? 8 + (t[0] % 8 < 4 ? 0.3 * (t[0] % 4) : 0) : Math.min(12, 7 + 0.3 * t[0]); // up five blocks, or hopping
            Vec3 at = h.absoluteVec(new Vec3(18.5, y, 13.5));
            climber.moveTo(at.x, at.y, at.z);
            d.attacks().tickForTests(h.getLevel());
        });
        h.succeedWhen(() -> {
            h.assertTrue(d.attacks().struckForTests().contains(climber.getUUID()), second[0] ? "it swept over one who hops" : "it swept under one who climbs on");
            if (!second[0]) {
                second[0] = true;
                t[0] = 0;
                Vec3 at = h.absoluteVec(new Vec3(18.5, 8, 13.5));
                climber.moveTo(at.x, at.y, at.z);
                d.attacks().abort();
                d.getPhaseManager().setPhase(EnderDragonPhase.HOLDING_PATTERN);
                d.attacks().clearStruckForTests();
                h.assertTrue(d.attacks().startForTests(h.getLevel(), Attack.TOWER_SWEEP, climber), "no second sweep");
                h.fail("the second sweep is under way");
            }
            crystal.discard();
            d.attacks().abort();
            d.discard();
            h.getLevel().getServer().getPlayerList().remove(climber);
            climber.discard();
        });
    }

    /** A fighter up one of its towers is no peace: it does not calm down under them. */
    @GameTest(template = "empty27", batch = "dragon_climber_no_peace", timeoutTicks = 100)
    public static void aFighterUpATowerKeepsItFromCalming(GameTestHelper h) {
        for (int y = 1; y < 11; y++) h.setBlock(new BlockPos(20, y, 13), Blocks.OBSIDIAN);
        var crystal = new net.minecraft.world.entity.boss.enderdragon.EndCrystal(h.getLevel(), 0, 0, 0);
        Vec3 top = h.absoluteVec(new Vec3(20.5, 11, 13.5));
        crystal.moveTo(top.x, top.y, top.z);
        h.getLevel().addFreshEntity(crystal);
        ClusterDragon d = dragon(h, new Vec3(8.5, 12, 13.5));
        ServerPlayer p = player(h, new Vec3(18.5, 1, 13.5));
        d.setFightOrigin(h.absolutePos(new BlockPos(-20, 1, 13))); // its dais away from the player: a step on it provokes
        d.provoke();
        d.fighters().attackedBy(p);
        long full = left(d);
        Vec3 low = h.absoluteVec(new Vec3(18.5, 1, 13.5)), up = h.absoluteVec(new Vec3(18.5, 9, 13.5));
        h.onEachTick(() -> {
            Vec3 at = h.getTick() < 45 ? low : up;
            p.moveTo(at.x, at.y, at.z);
            d.attacks().tickForTests(h.getLevel());
            if (h.getTick() == 44) h.assertTrue(left(d) <= full - 40, "it does not calm down with everyone on the ground: " + left(d) + " of " + full);
        });
        h.runAfterDelay(90, () -> {
            h.assertTrue(left(d) >= full - 20, "it is calming down under a climber: " + left(d) + " of " + full);
            crystal.discard();
            done(h, d, p);
        });
    }

    /** Ticks until it is calm, left alone. */
    private static long left(ClusterDragon d) {
        return d.saveWithoutId(new net.minecraft.nbt.CompoundTag()).getLong("ProvokedFor");
    }

    /** Someone is up a tower only for moments: it breaks off its strafe to sweep them. */
    @GameTest(template = "empty27", batch = "dragon_tower_sweep", timeoutTicks = 100)
    public static void itBreaksOffAStrafeToSweepAClimber(GameTestHelper h) {
        for (int y = 1; y < 11; y++) h.setBlock(new BlockPos(20, y, 13), Blocks.OBSIDIAN);
        var crystal = new net.minecraft.world.entity.boss.enderdragon.EndCrystal(h.getLevel(), 0, 0, 0);
        Vec3 top = h.absoluteVec(new Vec3(20.5, 11, 13.5));
        crystal.moveTo(top.x, top.y, top.z);
        h.getLevel().addFreshEntity(crystal);
        ClusterDragon d = dragon(h, new Vec3(8.5, 12, 13.5));
        ServerPlayer p = player(h, new Vec3(18.5, 1, 13.5));
        d.getPhaseManager().setPhase(EnderDragonPhase.HOLDING_PATTERN);
        d.provoke();
        d.attacks().readyNow();
        d.attacks().tickForTests(h.getLevel()); // the fight begins, with the climber still on the ground
        h.assertTrue(d.fightPhase() == Phase.TOWER_WATCH, "with a crystal standing the fight is in " + d.fightPhase());
        h.assertFalse(d.attacks().current() == Attack.TOWER_SWEEP, "it sweeps a tower no one is up");
        d.attacks().abort();
        d.getPhaseManager().setPhase(EnderDragonPhase.HOLDING_PATTERN);
        d.attacks().readyNow();
        h.assertTrue(d.attacks().startForTests(h.getLevel(), Attack.BREATH_STRAFE, p), "no strafe");
        Vec3 up = h.absoluteVec(new Vec3(18.5, 9, 13.5));
        h.onEachTick(() -> {
            p.moveTo(up.x, up.y, up.z);
            d.attacks().tickForTests(h.getLevel());
        });
        h.succeedWhen(() -> {
            h.assertTrue(d.attacks().current() == Attack.TOWER_SWEEP, "it goes on with " + d.attacks().current());
            crystal.discard();
            d.attacks().abort();
            d.discard();
            h.getLevel().getServer().getPlayerList().remove(p);
            p.discard();
        });
    }

    /** It really flies at a thick tower here: it must stay level with the climber until its tail comes round, not climb over the tower. */
    @GameTest(template = "empty27", batch = "dragon_thick_tower", timeoutTicks = 200)
    public static void itStaysLevelWithAThickTowersClimber(GameTestHelper h) {
        for (BlockPos p : BlockPos.betweenClosed(18, 1, 18, 26, 22, 26)) if (Math.hypot(p.getX() - 22, p.getZ() - 22) <= 4.1) h.setBlock(p.immutable(), Blocks.OBSIDIAN);
        var crystal = new net.minecraft.world.entity.boss.enderdragon.EndCrystal(h.getLevel(), 0, 0, 0);
        Vec3 top = h.absoluteVec(new Vec3(22.5, 23, 22.5)), up = h.absoluteVec(new Vec3(18.9, 9.2, 18.9));
        crystal.moveTo(top.x, top.y, top.z);
        h.getLevel().addFreshEntity(crystal);
        ClusterDragon d = dragon(h, new Vec3(12.6, 10.2, 12.6)); // corner to corner, the only way its whole length fits in the room, its raised head under the ceiling
        d.setYRot(135);
        ServerPlayer p = player(h, new Vec3(18.9, 9.2, 18.9));
        p.setNoGravity(true);
        h.assertTrue(d.attacks().startForTests(h.getLevel(), Attack.TOWER_SWEEP, p), "no sweep");
        d.setNoAi(false);
        double[] highest = {0};
        h.onEachTick(() -> {
            p.moveTo(up.x, up.y, up.z);
            if (d.attacks().struckForTests().isEmpty()) highest[0] = Math.max(highest[0], d.getY() - up.y);
        });
        h.succeedWhen(() -> {
            h.assertTrue(d.attacks().struckForTests().contains(p.getUUID()), "the climber is not struck (" + d.attacks().current() + ", " + (d.getY() - up.y) + " over them)");
            h.assertTrue(highest[0] < 3, "it rose " + highest[0] + " blocks over the climber before its blow");
            crystal.discard();
            done(h, d, p);
        });
    }

    @GameTest(template = "empty27", timeoutTicks = 100)
    public static void stormCallStrikesInsideItsRingsOnly(GameTestHelper h) {
        ClusterDragon d = dragon(h, new Vec3(13.5, 10, 13.5));
        ServerPlayer in = player(h, new Vec3(3.5, 1, 3.5)), out = player(h, new Vec3(24.5, 1, 24.5));
        h.assertTrue(d.attacks().startForTests(h.getLevel(), Attack.STORM_CALL, in), "Storm Call did not start");
        h.onEachTick(() -> d.attacks().tickForTests(h.getLevel()));
        h.runAfterDelay(15, () -> h.assertTrue(d.attacks().struckForTests().isEmpty(), "a bolt fell before its telegraph ended"));
        h.runAfterDelay(65, () -> {
            h.assertTrue(d.attacks().struckForTests().contains(in.getUUID()), "the player in the ring was not struck");
            h.assertFalse(d.attacks().struckForTests().contains(out.getUUID()), "a player far from every ring was struck");
            done(h, d, in, out);
        });
    }

    /** Its body shows what is coming (docs/THEME.md: an attack's effects belong to the creature): the glow builds through the wind-up and is spent with the blow. */
    @GameTest(template = "empty27", timeoutTicks = 140)
    public static void itsGlowGathersForABlowAndIsSpent(GameTestHelper h) {
        ClusterDragon d = dragon(h, new Vec3(13.5, 10, 13.5));
        ServerPlayer p = player(h, new Vec3(3.5, 1, 3.5));
        h.assertTrue(d.attacks().gathering() == 0, "it glowed with no attack under way");
        h.assertTrue(d.attacks().startForTests(h.getLevel(), Attack.STORM_CALL, p), "Storm Call did not start");
        h.onEachTick(() -> d.attacks().tickForTests(h.getLevel()));
        double[] early = {0};
        h.runAfterDelay(10, () -> early[0] = d.attacks().gathering());
        h.runAfterDelay(30, () -> {
            double late = d.attacks().gathering();
            h.assertTrue(early[0] > 0 && late > early[0] + 0.2, "its glow did not build toward the bolts: " + early[0] + ", then " + late);
        });
        h.runAfterDelay(90, () -> {
            h.assertTrue(d.attacks().gathering() == 0, "it still glowed after the bolts fell: " + d.attacks().gathering());
            done(h, d, p);
        });
    }

    @GameTest(template = "empty27", timeoutTicks = 100)
    public static void aDowndraftSparesTheCrouching(GameTestHelper h) {
        ClusterDragon d = dragon(h, new Vec3(13.5, 9, 13.5));
        ServerPlayer crouch = player(h, new Vec3(11.5, 1, 13.5)), stand = player(h, new Vec3(15.5, 1, 13.5));
        crouch.setShiftKeyDown(true);
        h.assertTrue(d.attacks().startForTests(h.getLevel(), Attack.DOWNDRAFT, crouch), "Downdraft did not start");
        h.onEachTick(() -> {
            crouch.setShiftKeyDown(true);
            d.attacks().tickForTests(h.getLevel());
        });
        h.runAfterDelay(45, () -> {
            h.assertTrue(d.attacks().struckForTests().contains(stand.getUUID()), "a beat did not strike the player standing in the ring");
            h.assertFalse(d.attacks().struckForTests().contains(crouch.getUUID()), "a beat struck the crouching player");
            done(h, d, crouch, stand);
        });
    }

    /** A glider flying straight away from it at full tilt is caught all the same: to slip the chain they must turn. */
    @GameTest(template = "empty27", batch = "dragon_glider", timeoutTicks = 200)
    public static void theChainCatchesOneWhoOnlyFliesAway(GameTestHelper h) {
        TestChunks.force(h, h.getBounds().expandTowards(0, 0, 300));
        ClusterDragon d = dragon(h, new Vec3(13.5, 40, 13.5));
        ServerPlayer p = player(h, new Vec3(13.5, 40, 53.5));
        p.setNoGravity(true);
        h.assertTrue(d.attacks().startForTests(h.getLevel(), Attack.GROUNDING_CHAIN, p), "Grounding Chain did not start");
        boolean[] caught = {false};
        h.onEachTick(() -> {
            if (caught[0]) return;
            p.setPos(p.getX(), p.getY(), p.getZ() + 1.5);
            Vec3 by = d.attacks().driveForTests(); // no AI: it is flown by hand
            if (by != null) d.setPos(d.position().add(by));
            d.attacks().tickForTests(h.getLevel());
            // asked of the chain itself: a player this new to the world cannot be hurt yet, and in this flat world, so low it counts as void, no one is pulled down
            caught[0] = h.getLevel().getEntitiesOfClass(ChainShot.class, p.getBoundingBox().inflate(300)).stream().anyMatch(ChainShot::hasCaught);
        });
        h.succeedWhen(() -> {
            h.assertTrue(caught[0], "still gliding, " + (int) p.distanceTo(d) + " blocks off");
            h.getLevel().getEntitiesOfClass(ChainShot.class, p.getBoundingBox().inflate(300)).forEach(net.minecraft.world.entity.Entity::discard);
            done(h, d, p);
        });
    }

    /** Someone gliding high up is chained or strafed, never breathed at on the ground beneath them; too far off, it closes in first. */
    @GameTest(template = "empty27", timeoutTicks = 60)
    public static void nothingMeantForTheGroundGoesForAFlier(GameTestHelper h) {
        ClusterDragon d = dragon(h, new Vec3(13.5, 7, 13.5));
        ServerPlayer p = player(h, new Vec3(13.5, 1, 13.5));
        for (Attack a : new Attack[] {Attack.STORM_CALL, Attack.BREATH_SWEEP, Attack.TALON_RAKE, Attack.DOWNDRAFT, Attack.STARFALL_DIVE, Attack.ABYSS_BARRAGE})
            h.assertTrue(d.attacks().suitsForTests(h.getLevel(), a, p), a + " is not for someone on the ground");
        h.assertFalse(d.attacks().suitsForTests(h.getLevel(), Attack.GROUNDING_CHAIN, p), "it chains someone on the ground");
        p.startFallFlying();
        for (Attack a : new Attack[] {Attack.STORM_CALL, Attack.BREATH_SWEEP, Attack.TALON_RAKE, Attack.DOWNDRAFT, Attack.STARFALL_DIVE, Attack.ABYSS_BARRAGE})
            h.assertFalse(d.attacks().suitsForTests(h.getLevel(), a, p), a + " goes for a glider");
        h.assertTrue(d.attacks().suitsForTests(h.getLevel(), Attack.GROUNDING_CHAIN, p), "it does not chain a glider");
        p.setPos(d.getX() + io.github.rowena151.endoverhaul.config.DragonAttackConfig.GC_RANGE.get() + 2, d.getY(), d.getZ());
        h.assertFalse(d.attacks().suitsForTests(h.getLevel(), Attack.GROUNDING_CHAIN, p), "it chains a glider out of its range");
        done(h, d, p);
    }

    @GameTest(template = "empty27", timeoutTicks = 100)
    public static void theGroundingChainFliesAtAFlier(GameTestHelper h) {
        ClusterDragon d = dragon(h, new Vec3(13.5, 10, 13.5));
        ServerPlayer p = player(h, new Vec3(13.5, 12, 3.5));
        p.setNoGravity(true);
        h.assertTrue(d.attacks().startForTests(h.getLevel(), Attack.GROUNDING_CHAIN, p), "Grounding Chain did not start");
        h.onEachTick(() -> d.attacks().tickForTests(h.getLevel()));
        h.runAfterDelay(10, () -> h.assertTrue(h.getLevel().getEntitiesOfClass(ChainShot.class, h.getBounds().inflate(1)).isEmpty(),
                "the chain flew before its telegraph"));
        h.runAfterDelay(30, () -> {
            var shots = h.getLevel().getEntitiesOfClass(ChainShot.class, h.getBounds().inflate(1));
            h.assertFalse(shots.isEmpty(), "no chain flew at the flier");
            shots.forEach(net.minecraft.world.entity.Entity::discard);
            done(h, d, p);
        });
    }

    @GameTest(template = "empty27", timeoutTicks = 120)
    public static void aStarfallDiveStrikesItsRingAndStaysDown(GameTestHelper h) {
        ServerPlayer near = player(h, new Vec3(13.5, 1, 13.5)), far = player(h, new Vec3(1.5, 1, 1.5));
        ClusterDragon d = dragon(h, new Vec3(13.5, 1 + 45, 13.5)); // already at the top of its climb
        h.assertTrue(d.attacks().startForTests(h.getLevel(), Attack.STARFALL_DIVE, near), "Starfall Dive did not start");
        h.onEachTick(() -> {
            // a test dragon has no AI to fly the dive: it drops onto its mark as soon as it commits
            if (d.attacks().diving()) d.moveTo(near.getX(), near.getY() + 1, near.getZ());
            d.attacks().tickForTests(h.getLevel());
        });
        h.runAfterDelay(20, () -> h.assertFalse(d.attacks().diving(), "it dived before its telegraph ended"));
        h.runAfterDelay(60, () -> {
            h.assertTrue(d.attacks().struckForTests().contains(near.getUUID()), "the dive did not strike the player on its mark");
            h.assertFalse(d.attacks().struckForTests().contains(far.getUUID()), "the dive struck a player outside its outer ring");
            h.assertTrue(d.attacks().current() == Attack.STARFALL_DIVE, "it did not stay down after the dive");
            done(h, d, near, far);
        });
    }

    /** The landing's shock runs out along the ground after it: it catches the one standing there and passes under the one in the air. */
    @GameTest(template = "empty27", timeoutTicks = 120)
    public static void aStarfallDivesShockIsJumped(GameTestHelper h) {
        for (int x = 0; x < 27; x++) for (int z = 0; z < 27; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.END_STONE);
        ServerPlayer mark = player(h, new Vec3(13.5, 1, 13.5)), stood = player(h, new Vec3(21.5, 1, 13.5)), jumped = player(h, new Vec3(5.5, 2.2, 13.5));
        jumped.setNoGravity(true);
        ClusterDragon d = dragon(h, new Vec3(13.5, 1 + 45, 13.5));
        h.assertTrue(d.attacks().startForTests(h.getLevel(), Attack.STARFALL_DIVE, mark), "Starfall Dive did not start");
        int[] landed = {-1};
        h.onEachTick(() -> {
            if (d.attacks().diving()) d.moveTo(mark.getX(), mark.getY() + 1, mark.getZ());
            d.attacks().tickForTests(h.getLevel());
            if (landed[0] < 0 && d.attacks().struckForTests().contains(mark.getUUID())) {
                landed[0] = 0;
                h.assertFalse(d.attacks().struckForTests().contains(stood.getUUID()), "the shock reached 8 blocks out as it landed, with no time to jump");
            }
        });
        h.runAfterDelay(70, () -> {
            h.assertTrue(landed[0] == 0, "the dive never landed");
            h.assertTrue(d.attacks().struckForTests().contains(stood.getUUID()), "the shock passed the player standing in its way");
            h.assertFalse(d.attacks().struckForTests().contains(jumped.getUUID()), "the shock struck a player in the air");
            done(h, d, mark, stood, jumped);
        });
    }

    /** As its fight enters a new phase it stops to roar, hurting nobody, then opens with that phase's own attack. */
    @GameTest(template = "empty27", timeoutTicks = 160)
    public static void aNewPhaseBeginsWithARoarThenItsOwnAttack(GameTestHelper h) {
        ClusterDragon d = dragon(h, new Vec3(13.5, 10, 13.5));
        ServerPlayer p = player(h, new Vec3(5.5, 1, 5.5));
        d.getPhaseManager().setPhase(EnderDragonPhase.HOLDING_PATTERN);
        d.provoke();
        d.attacks().readyNow();
        d.attacks().tickForTests(h.getLevel()); // the fight is on
        h.assertFalse(d.attacks().roaring(), "it roared at the phase it began in");
        d.attacks().abort();
        d.getPhaseManager().setPhase(EnderDragonPhase.HOLDING_PATTERN);
        d.setHealth(d.getMaxHealth() * 0.3F);
        d.attacks().readyNow();
        d.attacks().clearStruckForTests();
        d.attacks().tickForTests(h.getLevel());
        h.assertTrue(d.attacks().roaring() && d.attacks().current() == null, "it did not stop to roar as phase 3 began");
        Attack[] next = {null};
        h.onEachTick(() -> {
            if (next[0] != null) return;
            if (d.attacks().roaring()) h.assertTrue(d.attacks().struckForTests().isEmpty(), "its roar struck a player");
            d.attacks().tickForTests(h.getLevel());
            next[0] = d.attacks().current();
        });
        h.succeedWhen(() -> {
            h.assertTrue(next[0] != null, "it never attacked after its roar");
            h.assertTrue(next[0] == Attack.STARFALL_DIVE, "phase 3 opened with " + next[0]);
            done(h, d, p);
        });
    }

    /** A heavy blow between two attacks throws it off its line, a light one does not, and it hurts nobody as it shakes itself. */
    @GameTest(template = "empty27", timeoutTicks = 160)
    public static void aHeavyBlowThrowsItOffItsLine(GameTestHelper h) {
        ClusterDragon d = dragon(h, new Vec3(13.5, 10, 13.5));
        ServerPlayer p = player(h, new Vec3(5.5, 1, 5.5));
        d.getPhaseManager().setPhase(EnderDragonPhase.HOLDING_PATTERN);
        d.provoke();
        d.hurt(d.head, d.damageSources().playerAttack(p), 2);
        d.attacks().tickForTests(h.getLevel());
        h.assertFalse(d.attacks().beat() == DragonAttacks.Beat.RECOIL, "a scratch threw it");
        d.attacks().abort();
        d.getPhaseManager().setPhase(EnderDragonPhase.HOLDING_PATTERN);
        d.attacks().readyNow(); // the first tick may have begun a strafe, and no blow cuts one short
        d.invulnerableTime = 0;
        d.hurt(d.head, d.damageSources().playerAttack(p), 20);
        d.attacks().tickForTests(h.getLevel());
        h.assertTrue(d.attacks().beat() == DragonAttacks.Beat.RECOIL, "20 damage left it in " + d.attacks().beat() + ", " + d.attacks().playing());
        h.onEachTick(() -> {
            if (d.attacks().beat() != DragonAttacks.Beat.RECOIL) return;
            h.assertTrue(d.attacks().struckForTests().isEmpty(), "shaking itself it hurt someone");
            d.attacks().tickForTests(h.getLevel());
        });
        h.succeedWhen(() -> {
            h.assertTrue(d.attacks().beat() == DragonAttacks.Beat.NONE && d.getPhaseManager().getCurrentPhase().getPhase() == EnderDragonPhase.HOLDING_PATTERN, "it never flew on");
            done(h, d, p);
        });
    }

    /** It sizes someone up, its eyes on them and hurting nobody, then goes for them (or, now and then, thinks better of it). */
    @GameTest(template = "empty27", timeoutTicks = 100)
    public static void itGoesForWhomItSizedUp(GameTestHelper h) {
        ClusterDragon d = dragon(h, new Vec3(13.5, 10, 13.5));
        ServerPlayer p = player(h, new Vec3(5.5, 1, 5.5)), other = player(h, new Vec3(20.5, 1, 20.5));
        d.provoke();
        d.fighters().attackedBy(p);
        d.fighters().attackedBy(other);
        d.attacks().beatForTests(DragonAttacks.Beat.SIZE_UP, p);
        d.lookAround(h.getLevel());
        h.assertTrue(d.watching() == p, "sizing one up, it looks at " + d.watching());
        h.onEachTick(() -> {
            if (d.attacks().beat() != DragonAttacks.Beat.SIZE_UP) return;
            h.assertTrue(d.attacks().struckForTests().isEmpty(), "sizing someone up hurt them");
            d.attacks().tickForTests(h.getLevel());
        });
        h.succeedWhen(() -> {
            h.assertTrue(d.attacks().beat() == DragonAttacks.Beat.NONE, "it hangs there still");
            if (d.attacks().chosenForTests() != null) { // no second thoughts
                d.attacks().tickForTests(h.getLevel()); // its first phase begins, or its attack does
                if (d.attacks().current() == null) d.attacks().tickForTests(h.getLevel());
                h.assertTrue(d.attacks().current() == null || d.attacks().victimForTests() == p, "it went for someone else");
            }
            done(h, d, p, other);
        });
    }

    /** It roars over someone it killed and fights on while another fighter lives; with the last of them dead it goes home. */
    @GameTest(template = "empty27", timeoutTicks = 400)
    public static void itRoarsOverItsKillsAndGoesHomeAfterTheLast(GameTestHelper h) {
        ClusterDragon d = dragon(h, new Vec3(13.5, 13, 13.5));
        ServerPlayer first = player(h, new Vec3(13.5, 1, 13.5)), last = player(h, new Vec3(5.5, 1, 5.5));
        d.getPhaseManager().setPhase(EnderDragonPhase.HOLDING_PATTERN);
        d.provoke();
        d.fighters().attackedBy(first);
        d.fighters().attackedBy(last);
        ServerPlayer[] dying = {first};
        killedBy(d, first);
        h.onEachTick(() -> {
            var beat = d.attacks().beat();
            if (dying[0] == null) return;
            d.attacks().tickForTests(h.getLevel());
            if (beat != DragonAttacks.Beat.GLOAT || d.attacks().beat() == DragonAttacks.Beat.GLOAT) return;
            if (dying[0] == first) { // roared over the first
                h.assertFalse(d.calm(), "it went home with someone still fighting it");
                d.attacks().abort();
                d.getPhaseManager().setPhase(EnderDragonPhase.HOLDING_PATTERN);
                killedBy(d, last);
                dying[0] = last;
            } else dying[0] = null;
        });
        h.succeedWhen(() -> {
            h.assertTrue(dying[0] == null, "it has not roared over " + (dying[0] == first ? "the first" : "the last") + ": " + d.attacks().beat());
            h.assertTrue(d.calm(), "with nobody left to fight it is still angry");
            done(h, d, first, last);
        });
    }

    private static void killedBy(ClusterDragon d, ServerPlayer p) {
        p.setLastHurtByMob(d);
        p.setHealth(0);
    }

    /** Healed above the share its last phase begins at, it stays in that phase. */
    @GameTest(template = "empty27", timeoutTicks = 60)
    public static void aHealedDragonDoesNotGoBackAPhase(GameTestHelper h) {
        ClusterDragon d = dragon(h, new Vec3(13.5, 10, 13.5));
        ServerPlayer p = player(h, new Vec3(5.5, 1, 5.5));
        d.getPhaseManager().setPhase(EnderDragonPhase.HOLDING_PATTERN);
        d.provoke();
        d.setHealth(d.getMaxHealth() * 0.3F);
        d.attacks().readyNow();
        d.attacks().tickForTests(h.getLevel());
        d.setHealth(d.getMaxHealth() * 0.6F);
        h.assertTrue(d.fightPhase() == Phase.UNBOUND, "healed, it went back to " + d.fightPhase());
        var tag = new net.minecraft.nbt.CompoundTag();
        d.addAdditionalSaveData(tag);
        ClusterDragon again = dragon(h, new Vec3(13.5, 10, 13.5));
        again.readAdditionalSaveData(tag);
        again.setHealth(again.getMaxHealth() * 0.6F);
        h.assertTrue(again.fightPhase() == Phase.UNBOUND, "saved and loaded, it went back to " + again.fightPhase());
        again.discard();
        done(h, d, p);
    }

    /**
     * Badly hurt, its Talon Rake turns and comes a second time, across the first. In a batch of its own: a test that
     * succeeds clears every entity on its plot, and this dragon flies out over the plots beside its own.
     */
    // (it stands on the ground for a while after its last pass: DragonGround)
    @GameTest(template = "empty27", timeoutTicks = 300, batch = "dragon_rake")
    public static void aHurtDragonRakesTwice(GameTestHelper h) {
        ClusterDragon d = dragon(h, new Vec3(1.5, 5, 13.5));
        d.setHealth(d.getMaxHealth() * 0.5F);
        ServerPlayer p = player(h, new Vec3(13.5, 1, 13.5));
        h.assertTrue(d.attacks().startForTests(h.getLevel(), Attack.TALON_RAKE, p), "Talon Rake did not start");
        var went = new java.util.ArrayList<Vec3>();
        h.onEachTick(() -> {
            if (d.attacks().current() == null) return;
            Vec3 was = d.position();
            Vec3 by = d.attacks().driveForTests(); // no AI: it is flown by hand
            if (by != null) d.moveTo(was.x + by.x, was.y + by.y, was.z + by.z);
            if (d.attacks().raking()) went.add(by == null ? Vec3.ZERO : by);
            d.attacks().tickForTests(h.getLevel());
        });
        h.succeedWhen(() -> {
            h.assertTrue(went.size() > 10 && d.attacks().current() == null, "still raking after " + went.size() + " ticks of passes");
            Vec3 first = went.get(5), last = went.get(went.size() - 5);
            h.assertTrue(Math.abs(first.normalize().multiply(1, 0, 1).dot(last.normalize().multiply(1, 0, 1))) < 0.3, "no second pass across the first: " + first + " then " + last);
            done(h, d, p);
        });
    }

    @GameTest(template = "empty27", timeoutTicks = 200)
    public static void lastBreathSparesThoseBehindCover(GameTestHelper h) {
        ClusterDragon d = ModDragon.CLUSTER_DRAGON.get().create(h.getLevel());
        BlockPos origin = h.absolutePos(new BlockPos(13, -30, 13));
        Vec3 at = Vec3.atBottomCenterOf(origin).add(0, 40, 0); // where Last Breath hangs: already there
        d.moveTo(at.x, at.y, at.z, -90.0F, 0.0F); // its head toward -x, the open side
        d.setNoAi(true);
        d.setFightOrigin(origin);
        h.getLevel().addFreshEntity(d);
        ServerPlayer open = player(h, new Vec3(4.5, 1, 13.5)), hidden = player(h, new Vec3(24.5, 1, 13.5));
        for (int x = 20; x <= 21; x++)
            for (int y = 1; y <= 13; y++)
                for (int z = 9; z <= 17; z++) h.setBlock(new BlockPos(x, y, z), Blocks.OBSIDIAN);
        h.assertTrue(d.attacks().startForTests(h.getLevel(), Attack.LAST_BREATH, open), "Last Breath did not start");
        h.onEachTick(() -> d.attacks().tickForTests(h.getLevel()));
        h.runAfterDelay(60, () -> h.assertTrue(d.attacks().struckForTests().isEmpty(), "it breathed before its throat had glowed out"));
        h.runAfterDelay(125, () -> {
            h.assertTrue(d.attacks().struckForTests().contains(open.getUUID()), "Last Breath missed the player in the open");
            h.assertFalse(d.attacks().struckForTests().contains(hidden.getUUID()), "Last Breath reached through two blocks of cover");
            done(h, d, open, hidden);
        });
    }

    @GameTest(template = "empty27", timeoutTicks = 100)
    public static void anAnchoredDragonThrashesAndItsHeadTakesMore(GameTestHelper h) {
        ClusterDragon d = dragon(h, new Vec3(13.5, 7, 13.5));
        BlockPos anchor = h.absolutePos(new BlockPos(13, 1, 13));
        d.bindTo(anchor, 80);
        ServerPlayer p = player(h, Vec3.atBottomCenterOf(h.relativePos(d.blockPosition())).add(2, 0, 0));
        p.setNoGravity(true);
        h.onEachTick(() -> {
            Vec3 by = d.position().add(2, 0, 0);
            p.moveTo(by.x, by.y, by.z); // stays beside the thrashing body
        });
        h.runAfterDelay(15, () -> h.assertTrue(d.attacks().struckForTests().isEmpty(), "it thrashed while still coiling"));
        h.runAfterDelay(60, () -> {
            h.assertTrue(d.attacks().struckForTests().contains(p.getUUID()), "a thrash did not strike the player beside it");
            var hitter = h.makeMockServerPlayerInLevel();
            float before = d.getHealth();
            d.hurt(d.head, d.damageSources().playerAttack(hitter), 4.0F);
            float lost = before - d.getHealth();
            h.assertTrue(Math.abs(lost - 6.0F) < 0.01F, "a 4-point blow to a chained dragon's head took " + lost + ", not 6");
            h.getLevel().getServer().getPlayerList().remove(hitter);
            hitter.discard();
            done(h, d, p);
        });
    }
}
