package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import io.github.rowena151.endoverhaul.dragon.Roost;
import io.github.rowena151.endoverhaul.mixin.EnderDragonAccessor;
import io.github.rowena151.endoverhaul.registry.ModDragon;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.level.pathfinder.Node;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** M3 #17: a cluster dragon flies around its own perch, and a crystal broken while healing it hurts it. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class DragonGameTests {
    private DragonGameTests() {}

    private static ClusterDragon still(GameTestHelper h, BlockPos rel) {
        ClusterDragon d = h.spawn(ModDragon.CLUSTER_DRAGON.get(), rel);
        d.setNoAi(true); // no flight here: it would wreck the neighbouring tests
        d.setFightOrigin(h.absolutePos(new BlockPos(2, 1, 2)));
        return d;
    }

    /** Rowen's playtest: Endermen hurt by its breath turned on the dragon. No End mob targets it. */
    @GameTest(template = "empty5")
    public static void endermenNeverTargetTheDragon(GameTestHelper h) {
        ClusterDragon d = still(h, new BlockPos(2, 3, 2));
        var man = h.spawn(net.minecraft.world.entity.EntityType.ENDERMAN, new BlockPos(1, 1, 1));
        man.setNoAi(true);
        man.setTarget(d);
        h.assertTrue(man.getTarget() == null, "the Enderman targeted the dragon");
        var p = h.makeMockServerPlayerInLevel();
        man.setTarget(p);
        h.assertTrue(man.getTarget() == p, "the Enderman cannot target anything");
        h.succeed();
    }

    /** Rowen, 2026-12-17: the boss bar and fight music come only once you attack it. A hit makes that player a
     *  fighter; a save keeps it; dying or going dragon.barRange blocks away ends it. */
    @GameTest(template = "empty5")
    public static void onlyAttackersGetTheBossBar(GameTestHelper h) {
        ClusterDragon d = still(h, new BlockPos(2, 30, 2));
        var p = h.makeMockServerPlayerInLevel();
        p.moveTo(h.absoluteVec(new net.minecraft.world.phys.Vec3(2.5, 1, 2.5)));
        var other = h.makeMockServerPlayerInLevel();
        var fighters = d.fighters();
        h.assertFalse(fighters.has(p.getUUID()), "a bystander is a fighter");
        d.hurt(d.head, h.getLevel().damageSources().playerAttack(p), 1.0F);
        h.assertTrue(fighters.has(p.getUUID()), "a hit did not make the attacker a fighter");
        h.assertFalse(fighters.has(other.getUUID()), "a hit made someone else a fighter");
        d.hurt(d.head, h.getLevel().damageSources().magic(), 1.0F);
        h.assertFalse(fighters.has(other.getUUID()), "a hit by no one made a fighter");

        net.minecraft.nbt.CompoundTag tag = d.saveWithoutId(new net.minecraft.nbt.CompoundTag());
        ClusterDragon back = ModDragon.CLUSTER_DRAGON.get().create(h.getLevel());
        back.load(tag);
        h.assertTrue(back.fighters().has(p.getUUID()), "a save forgot the attacker");

        var players = h.getLevel().players();
        fighters.prune(d, players, 200);
        h.assertTrue(fighters.has(p.getUUID()), "a fighter nearby was forgotten: " + p.position() + " alive " + p.isAlive()
                + " spectator " + p.isSpectator() + " same level " + (p.level() == d.level()) + " dragon " + d.position());
        fighters.prune(d, players, 1);
        h.assertFalse(fighters.has(p.getUUID()), "a fighter far away was kept");

        d.hurt(d.head, h.getLevel().damageSources().playerAttack(p), 1.0F);
        p.awardStat(net.minecraft.stats.Stats.DEATHS);
        fighters.prune(d, players, 200);
        h.assertFalse(fighters.has(p.getUUID()), "a fighter who died was kept");
        d.discard();
        back.discard();
        h.getLevel().getServer().getPlayerList().remove(p);
        h.getLevel().getServer().getPlayerList().remove(other);
        h.succeed();
    }

    /** Nothing is a vanilla dragon any more: a cluster dragon's slayer earns Free the End and its Monsters Hunted line. */
    @GameTest(template = "empty5")
    public static void slayingAClusterDragonFreesTheEnd(GameTestHelper h) {
        var p = h.makeMockServerPlayerInLevel();
        ClusterDragon.awardVanillaKill(p);
        var adv = h.getLevel().getServer().getAdvancements();
        var free = adv.get(net.minecraft.resources.ResourceLocation.withDefaultNamespace("end/kill_dragon"));
        var hunted = adv.get(net.minecraft.resources.ResourceLocation.withDefaultNamespace("adventure/kill_all_mobs"));
        h.assertTrue(p.getAdvancements().getOrStartProgress(free).isDone(), "Free the End not earned");
        h.assertTrue(p.getAdvancements().getOrStartProgress(hunted).getCriterion("minecraft:ender_dragon").isDone(),
                "Monsters Hunted has no dragon");
        // and is told what that changes: the sky's chain is off them
        var sent = ((io.netty.channel.embedded.EmbeddedChannel) p.connection.getConnection().channel()).outboundMessages();
        long told = sent.stream().filter(m -> m instanceof net.minecraft.network.protocol.game.ClientboundSystemChatPacket c
                && c.content().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t && t.getKey().equals("message.endoverhaul.sky.opened")).count();
        h.assertTrue(told == 1, "told " + told + " times that the sky is open, of " + sent.size() + " messages");
        h.succeed();
    }

    /** Vanilla's EnderDragon constructor forces its own type: the cluster dragon must keep ours, or it saves, syncs
     *  and renders as a vanilla dragon. */
    @GameTest(template = "empty5")
    public static void aClusterDragonKeepsItsOwnType(GameTestHelper h) {
        ClusterDragon d = still(h, new BlockPos(2, 20, 2));
        h.assertTrue(d.getType() == ModDragon.CLUSTER_DRAGON.get(), "type is " + d.getType());
        var tag = new net.minecraft.nbt.CompoundTag();
        h.assertTrue(d.save(tag), "dragon did not save");
        h.assertTrue(tag.getString("id").equals("endoverhaul:cluster_dragon"), "saved as " + tag.getString("id"));
        var back = net.minecraft.world.entity.EntityType.create(tag, h.getLevel()).orElse(null);
        h.assertTrue(back instanceof ClusterDragon, "reloaded as " + back);
        d.discard();
        h.succeed();
    }

    /** A charge is telegraphed: the dragon hangs and turns on its target, then flies at where the target stood. */
    @GameTest(template = "empty5")
    public static void aChargeWindsUpBeforeItFlies(GameTestHelper h) {
        ClusterDragon d = still(h, new BlockPos(2, 20, 2));
        var phases = d.getPhaseManager();
        net.minecraft.world.phys.Vec3 target = h.absoluteVec(new net.minecraft.world.phys.Vec3(30, 2, 2));
        phases.setPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.CHARGING_PLAYER);
        phases.getPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.CHARGING_PLAYER).setTarget(target);
        d.flightTick();
        h.assertTrue(phases.getCurrentPhase().getPhase() == net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.HOVERING,
                "the charge set off without a wind-up");
        h.assertTrue(d.isWindingUp(), "the client was not told it is winding up");
        int windup = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.dragonChargeWindup();
        for (int i = 0; i < windup; i++) d.flightTick();
        h.assertTrue(phases.getCurrentPhase().getPhase() == net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.CHARGING_PLAYER,
                "the wind-up never turned into the charge");
        h.assertFalse(d.isWindingUp(), "still winding up while charging");
        h.assertTrue(target.equals(phases.getCurrentPhase().getFlyTargetLocation()), "the charge flies somewhere other than where the target stood");
        d.flightTick();
        h.assertTrue(phases.getCurrentPhase().getPhase() == net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.CHARGING_PLAYER,
                "the same charge wound up twice");
        // facing: it turned toward the target while it hung there
        double want = 180.0 - Math.toDegrees(Math.atan2(target.x - d.getX(), target.z - d.getZ()));
        h.assertTrue(Math.abs(net.minecraft.util.Mth.wrapDegrees(want - d.getYRot())) < 10, "it did not turn on its target");
        h.succeed();
    }

    /** Sent to charge straight off its perch, it takes off first where rock stands over it: it would push at that rock and never get away. */
    @GameTest(template = "empty5")
    public static void aChargeOffAShutInPerchTakesOffFirst(GameTestHelper h) {
        ClusterDragon d = still(h, new BlockPos(2, 20, 2));
        var phases = d.getPhaseManager();
        var charge = net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.CHARGING_PLAYER;
        net.minecraft.world.phys.Vec3 target = h.absoluteVec(new net.minecraft.world.phys.Vec3(30, 26, 2));
        BlockPos over = new BlockPos(2, 27, 2);
        for (boolean shut : new boolean[] {false, true}) {
            h.setBlock(over, shut ? net.minecraft.world.level.block.Blocks.OBSIDIAN : net.minecraft.world.level.block.Blocks.AIR);
            phases.setPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.SITTING_SCANNING);
            d.flightTick();
            phases.setPhase(charge);
            phases.getPhase(charge).setTarget(target);
            d.flightTick();
            var now = phases.getCurrentPhase().getPhase();
            h.assertTrue(now == (shut ? net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.TAKEOFF : net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.HOVERING), (shut ? "under rock" : "in the open") + " it went from its perch to " + now);
            h.assertTrue(d.isWindingUp() != shut, "winding up " + d.isWindingUp() + " with rock over it " + shut);
            for (int i = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.dragonChargeWindup(); !shut && i >= 0; i--) d.flightTick();
            phases.setPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.HOLDING_PATTERN);
            d.flightTick();
        }
        h.setBlock(over, net.minecraft.world.level.block.Blocks.AIR);
        d.discard();
        h.succeed();
    }

    /** A dragon saved mid wind-up picks it up again on load; one saved hovering with no wind-up flies on. */
    @GameTest(template = "empty5")
    public static void aWindupSurvivesASave(GameTestHelper h) {
        ClusterDragon d = still(h, new BlockPos(2, 20, 2));
        var phases = d.getPhaseManager();
        net.minecraft.world.phys.Vec3 target = h.absoluteVec(new net.minecraft.world.phys.Vec3(30, 2, 2));
        phases.setPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.CHARGING_PLAYER);
        phases.getPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.CHARGING_PLAYER).setTarget(target);
        d.flightTick();
        net.minecraft.nbt.CompoundTag tag = d.saveWithoutId(new net.minecraft.nbt.CompoundTag());
        d.discard();
        ClusterDragon back = ModDragon.CLUSTER_DRAGON.get().create(h.getLevel());
        back.load(tag);
        h.assertTrue(back.isWindingUp(), "the reloaded dragon forgot its wind-up");
        int windup = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.dragonChargeWindup();
        for (int i = 0; i < windup; i++) back.flightTick();
        h.assertTrue(back.getPhaseManager().getCurrentPhase().getPhase() == net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.CHARGING_PLAYER,
                "the reloaded wind-up never charged");
        h.assertTrue(target.equals(back.getPhaseManager().getCurrentPhase().getFlyTargetLocation()), "the reloaded charge lost its target");

        ClusterDragon stray = ModDragon.CLUSTER_DRAGON.get().create(h.getLevel());
        stray.getPhaseManager().setPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.HOVERING);
        net.minecraft.nbt.CompoundTag strayTag = stray.saveWithoutId(new net.minecraft.nbt.CompoundTag());
        ClusterDragon strayBack = ModDragon.CLUSTER_DRAGON.get().create(h.getLevel());
        strayBack.load(strayTag);
        h.assertTrue(strayBack.getPhaseManager().getCurrentPhase().getPhase() != net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.HOVERING,
                "a dragon saved hovering with no wind-up would hang there for good");
        h.succeed();
    }

    /** Its perch cycle brings an awake dragon down even when vanilla's dice never would. */
    @GameTest(template = "empty5")
    public static void thePerchCycleBringsItDown(GameTestHelper h) {
        ClusterDragon d = still(h, new BlockPos(2, 20, 2));
        var phases = d.getPhaseManager();
        phases.setPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.HOLDING_PATTERN);
        d.flightTick();
        h.assertTrue(phases.getCurrentPhase().getPhase() == net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.HOLDING_PATTERN,
                "it landed before its perch cycle was due");
        d.perchDueNow();
        d.flightTick();
        h.assertTrue(phases.getCurrentPhase().getPhase() == net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.LANDING_APPROACH,
                "its perch cycle did not bring it down");
        // perched, the cycle starts again from takeoff: not due the moment it lifts off
        phases.setPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.SITTING_SCANNING);
        d.flightTick();
        phases.setPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.HOLDING_PATTERN);
        d.flightTick();
        h.assertTrue(phases.getCurrentPhase().getPhase() == net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.HOLDING_PATTERN,
                "it came straight back down after perching");
        h.succeed();
    }

    /** Rowen, 2026-12-22: "stuck on 1 HP infinitely". Killed in the air it flies home to die: no anchor, stagger or
     *  other phase brings it back into the fight at 1 health, and with no way home it dies where it is. */
    @GameTest(template = "empty5")
    public static void aLastBlowIsNeverUndone(GameTestHelper h) {
        ClusterDragon d = still(h, new BlockPos(2, 30, 2));
        var dying = net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.DYING;
        var p = h.makeMockServerPlayerInLevel();
        try {
            d.getPhaseManager().setPhase(HOLDING);
            d.hurt(d.head, h.getLevel().damageSources().playerAttack(p), 100000.0F);
            h.assertTrue(d.getHealth() == 1.0F && d.getPhaseManager().getCurrentPhase().getPhase() == dying, "the blow did not kill it");
            d.bindTo(h.absolutePos(new BlockPos(2, 1, 2)), 200);
            d.tick();
            h.assertTrue(!d.isBound() && d.getPhaseManager().getCurrentPhase().getPhase() == dying, "its chain put it back in the fight at 1 health");
            d.anchorCooldownOverForTests();
            h.assertFalse(d.canBeAnchored(), "an anchor may chain a dying dragon");
            d.stagger(new net.minecraft.world.phys.Vec3(1, 0, 0));
            d.getPhaseManager().setPhase(HOLDING);
            d.tick();
            h.assertTrue(!d.isStaggered() && d.getPhaseManager().getCurrentPhase().getPhase() == dying, "it forgot it was dying");
            for (int i = 0; i <= io.github.rowena151.endoverhaul.config.EndOverhaulConfig.dragonDeathFlight() + 2 && !d.isDeadOrDying(); i++) d.tick();
            h.assertTrue(d.isDeadOrDying(), "with no way home it hangs on at " + d.getHealth() + " health");
            h.succeed();
        } finally {
            d.discard();
            h.getLevel().getServer().getPlayerList().remove(p);
        }
    }

    private static final net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase<?> HOLDING =
            net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.HOLDING_PATTERN;

    /**
     * On patrol the holding pattern steers for each waypoint in turn (a realistic loop, 160 out), then flies a leg
     * home to the nearest node of its outer ring, and only there drops the patrol and finds its circle again.
     */
    @GameTest(template = "empty5")
    public static void aPatrolFliesItsLoopAndComesHome(GameTestHelper h) {
        ClusterDragon d = still(h, new BlockPos(2, 20, 2));
        var phases = d.getPhaseManager();
        phases.setPhase(HOLDING);
        d.setWatched(true, false);
        BlockPos o = d.getFightOrigin();
        var loop = java.util.List.of(new net.minecraft.world.phys.Vec3(o.getX() + 160, o.getY() + 30, o.getZ()),
                new net.minecraft.world.phys.Vec3(o.getX(), o.getY() + 30, o.getZ() + 160),
                new net.minecraft.world.phys.Vec3(o.getX() - 160, o.getY() + 30, o.getZ()));
        h.assertTrue(d.startPatrol(loop), "it would not set off on patrol");
        for (var wp : loop) {
            h.assertFalse(d.flyingHome(), "it turned for home before " + wp);
            phases.getCurrentPhase().doServerTick();
            h.assertTrue(wp.equals(phases.getCurrentPhase().getFlyTargetLocation()), "it steers for " + phases.getCurrentPhase().getFlyTargetLocation() + ", not " + wp);
            d.moveTo(wp.x + 3, wp.y, wp.z - 3);
            d.flightTick();
        }
        h.assertTrue(d.isPatrolling() && d.flyingHome(), "it dropped its patrol 160 blocks out instead of flying home");
        phases.getCurrentPhase().doServerTick();
        var home = phases.getCurrentPhase().getFlyTargetLocation();
        double ring = home == null ? -1 : Math.hypot(home.x - o.getX(), home.z - o.getZ());
        h.assertTrue(home != null && ring > 55 && ring < 65 && Math.hypot(home.x - (o.getX() - 160), home.z - o.getZ()) < 110,
                "its way home " + home + " is not the outer ring's node nearest its last waypoint");
        d.moveTo(home.x, home.y, home.z);
        d.flightTick();
        h.assertFalse(d.isPatrolling(), "it did not end its patrol home on its ring");
        h.assertTrue(phases.getCurrentPhase().getPhase() == HOLDING, "it left its holding pattern");
        for (int i = 0; i < 5; i++) {
            phases.getCurrentPhase().doServerTick();
            if (phases.getCurrentPhase().getPhase() != HOLDING) break;
            var back = phases.getCurrentPhase().getFlyTargetLocation();
            h.assertTrue(back != null && !loop.contains(back) && back.distanceTo(d.position()) < 150,
                    "after its patrol it steers for " + back + ", out of the holding pattern's reach");
        }
        h.succeed();
    }

    /** Never on patrol while resting, winding up or fighting: a player in the Roost, a hit or a strafe ends it at once. */
    @GameTest(template = "empty5")
    public static void thePatrolGivesWayToTheFight(GameTestHelper h) {
        ClusterDragon d = still(h, new BlockPos(2, 20, 2));
        var phases = d.getPhaseManager();
        BlockPos o = d.getFightOrigin();
        var loop = java.util.List.of(new net.minecraft.world.phys.Vec3(o.getX() + 40, o.getY() + 30, o.getZ()));
        phases.setPhase(HOLDING);
        d.setWatched(true, true);
        h.assertFalse(d.startPatrol(loop), "it patrolled away with a player in its Roost");
        d.setWatched(true, false);
        h.assertTrue(d.startPatrol(loop), "it would not patrol with its Roost empty");
        d.setWatched(true, true);
        d.flightTick();
        h.assertFalse(d.isPatrolling(), "a player in the Roost did not call it back");
        d.setWatched(true, false);
        h.assertTrue(d.startPatrol(loop), "no second patrol");
        phases.setPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.STRAFE_PLAYER);
        d.flightTick();
        h.assertFalse(d.isPatrolling(), "a strafe did not end the patrol");
        phases.setPhase(HOLDING);
        h.assertTrue(d.startPatrol(loop), "no third patrol");
        var p = h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        h.assertTrue(d.hurt(d.head, d.damageSources().playerAttack(p), 4.0F), "the player's hit did not land");
        d.flightTick();
        h.assertFalse(d.isPatrolling(), "a player's hit did not end the patrol");
        h.assertFalse(d.startPatrol(loop), "it set off on patrol just after a player hit it");
        h.succeed();
    }

    /**
     * A patrol due with someone in its domain lifts it from its rest, quietly (no roar), to fly its rounds, but only once
     * it has planned somewhere to fly; the plan it made is the one it flies once it circles.
     */
    @GameTest(template = "empty5")
    public static void aRestingDragonRisesForItsPatrol(GameTestHelper h) {
        ClusterDragon d = still(h, new BlockPos(2, 20, 2));
        d.restNow();
        BlockPos o = d.getFightOrigin();
        var loop = java.util.List.of(new net.minecraft.world.phys.Vec3(o.getX() + 40, o.getY() + 30, o.getZ()));
        h.assertFalse(d.startPatrol(loop), "it patrolled in its sleep");
        d.setWatched(false, false);
        d.patrolDueNow();
        d.tickCount = 40;
        d.flightTick();
        h.assertTrue(d.isResting(), "it rose with no one in its domain");
        int[] plans = {0};
        d.setPatrolPlanner(level -> {
            plans[0]++;
            return java.util.List.of();
        });
        d.setWatched(true, false);
        d.flightTick();
        h.assertTrue(d.isResting() && plans[0] == 1, "it rose for a patrol with nowhere to fly (" + plans[0] + " plans)");
        d.patrolDueNow();
        d.setPatrolPlanner(level -> {
            plans[0]++;
            return loop;
        });
        d.flightTick();
        h.assertFalse(d.isResting(), "it slept through its patrol");
        h.assertTrue(d.getPhaseManager().getCurrentPhase().getPhase() == net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.TAKEOFF,
                "it did not take off for its patrol");
        h.assertFalse(d.isPatrolling(), "it set off on patrol before it was in the air");
        d.getPhaseManager().setPhase(HOLDING);
        d.tickCount = 60;
        d.flightTick();
        h.assertTrue(d.isPatrolling() && plans[0] == 2, "it did not fly the patrol it planned (" + plans[0] + " plans)");
        h.assertTrue(loop.get(0).equals(d.patrolTarget()), "it flies " + d.patrolTarget() + ", not its plan");
        d.setPatrolPlanner(null);
        h.succeed();
    }

    /**
     * The breath storm's fog: thicker for older domains, only inside the storm, gathering and clearing with it, and
     * gone as soon as the storm's clouds are.
     */
    @GameTest(template = "empty5")
    public static void theStormFogStaysInTheStorm(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos at = h.absolutePos(new BlockPos(2, 1, 2));
        var young = io.github.rowena151.endoverhaul.domain.BreathStormFog.begin(level, at, 0);
        h.assertTrue(young != null && io.github.rowena151.endoverhaul.domain.BreathStormFog.active(level).contains(young), "no storm fog recorded");
        var old = io.github.rowena151.endoverhaul.domain.BreathStormFog.begin(level, at, 400);
        h.assertTrue(old.far() < young.far(), "an old domain's fog (" + old.far() + ") is not thicker than a young one's (" + young.far() + ")");
        h.assertFalse(io.github.rowena151.endoverhaul.domain.BreathStormFog.active(level).contains(young), "the same storm counted twice");
        long mid = old.start() + old.duration() / 2;
        h.assertTrue(old.strength(at.getX(), at.getY() + 2, at.getZ(), mid) == 1.0F, "no full fog at the storm's heart");
        h.assertTrue(old.strength(at.getX(), at.getY() + 2, at.getZ(), old.start()) == 0.0F, "the fog did not ease in");
        h.assertTrue(old.strength(at.getX(), at.getY() + 2, at.getZ(), old.start() + old.duration()) == 0.0F, "the fog outlasted the storm");
        h.assertTrue(old.strength(at.getX() + 200, at.getY(), at.getZ(), mid) == 0.0F, "fog 200 blocks from the storm");
        // the fog is the clouds': it lasts while they hang and goes when they are gone. The clouds settle on ground
        // above the world's floor (the superflat ground is too low to count), so the test lays its own and keeps the
        // storm on it: spread over the configured 32 blocks they landed only by luck, on a neighbouring test's blocks.
        // (a block up: the clouds keep off ground within 5 of the bottom of the world, as over the void)
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 1, z), net.minecraft.world.level.block.Blocks.END_STONE);
        int made = io.github.rowena151.endoverhaul.domain.Breath.storm(level, at, 4, 6000, 2);
        h.assertTrue(made > 0, "no storm clouds settled");
        io.github.rowena151.endoverhaul.domain.BreathStormFog.checkClouds(level);
        h.assertTrue(io.github.rowena151.endoverhaul.domain.BreathStormFog.active(level).contains(old), "the fog cleared while its clouds hung");
        // as far round as checkClouds looks
        int spread = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.breathStormSpread() + 3;
        level.getEntitiesOfClass(net.minecraft.world.entity.AreaEffectCloud.class, new net.minecraft.world.phys.AABB(at).inflate(spread, 64, spread),
                c -> c.getTags().contains(io.github.rowena151.endoverhaul.domain.Breath.STORM_TAG)).forEach(net.minecraft.world.entity.Entity::discard);
        io.github.rowena151.endoverhaul.domain.BreathStormFog.checkClouds(level);
        h.assertFalse(io.github.rowena151.endoverhaul.domain.BreathStormFog.active(level).contains(old), "the fog outlasted its clouds");
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void flightNodesCircleThePerch(GameTestHelper h) {
        ClusterDragon d = still(h, new BlockPos(2, 20, 2));
        d.findClosestNode();
        BlockPos o = d.getFightOrigin();
        for (Node n : ((EnderDragonAccessor) d).endoverhaul$nodes()) {
            double r = Math.sqrt(Math.pow(n.x - o.getX(), 2) + Math.pow(n.z - o.getZ(), 2));
            h.assertTrue(r <= 61, "node " + n + " is " + Math.round(r) + " from the perch");
            h.assertTrue(n.y > o.getY(), "node " + n + " is not above the perch " + o);
        }
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void brokenHealingCrystalHurtsTheDragon(GameTestHelper h) {
        ClusterDragon d = still(h, new BlockPos(2, 30, 2));
        EndCrystal c = h.spawn(EntityType.END_CRYSTAL, new BlockPos(2, 2, 2));
        d.nearestCrystal = c;
        float before = d.getHealth();
        c.hurt(h.getLevel().damageSources().explosion(null, null), 1.0F);
        h.assertTrue(c.isRemoved(), "crystal survived");
        h.assertTrue(d.getHealth() < before, "dragon not hurt: " + d.getHealth() + " of " + before);
        d.discard();
        h.succeed();
    }

    /** Heal-spill XP (docs/05): a crystal mending the dragon spills a little XP round its pillar, rate-limited. */
    @GameTest(template = "empty5", timeoutTicks = 100)
    public static void aHealingCrystalSpillsXpRoundItsPillar(GameTestHelper h) {
        ClusterDragon d = still(h, new BlockPos(2, 30, 2));
        EndCrystal c = h.spawn(EntityType.END_CRYSTAL, new BlockPos(2, 4, 2));
        c.setShowBottom(false);
        var level = h.getLevel();
        net.minecraft.world.phys.AABB round = c.getBoundingBox().inflate(io.github.rowena151.endoverhaul.config.EndOverhaulConfig.healSpillRadius() + 2, 48, 
                io.github.rowena151.endoverhaul.config.EndOverhaulConfig.healSpillRadius() + 2);
        level.getEntitiesOfClass(net.minecraft.world.entity.ExperienceOrb.class, round).forEach(net.minecraft.world.entity.Entity::discard);
        h.assertTrue(d.spillHealXp(level, c), "a heal spilled no XP");
        h.assertFalse(d.spillHealXp(level, c), "a second heal at once spilled XP: not rate-limited");
        net.minecraft.nbt.CompoundTag saved = new net.minecraft.nbt.CompoundTag();
        d.addAdditionalSaveData(saved);
        h.assertTrue(saved.getLong("LastHealSpill") == level.getGameTime(), "the heal spill's rate limit is not saved with the dragon");
        var orbs = level.getEntitiesOfClass(net.minecraft.world.entity.ExperienceOrb.class, round);
        h.assertTrue(!orbs.isEmpty(), "no XP orb round the pillar");
        int total = orbs.stream().mapToInt(net.minecraft.world.entity.ExperienceOrb::getValue).sum();
        h.assertTrue(total == io.github.rowena151.endoverhaul.config.EndOverhaulConfig.healSpillXp(), "spilled " + total + " XP, not healSpillXp");
        orbs.forEach(net.minecraft.world.entity.Entity::discard);
        // through vanilla's own heal: once the interval has passed, the crystal's next mend spills again
        d.setHealth(d.getMaxHealth() - 20);
        float before = d.getHealth();
        d.nearestCrystal = c;
        h.succeedWhen(() -> {
            d.nearestCrystal = c;
            h.assertTrue(d.getHealth() > before, "the crystal has not healed the dragon yet");
            h.assertTrue(!level.getEntitiesOfClass(net.minecraft.world.entity.ExperienceOrb.class, round).isEmpty(), "the crystal's heal spilled no XP");
            level.getEntitiesOfClass(net.minecraft.world.entity.ExperienceOrb.class, round).forEach(net.minecraft.world.entity.Entity::discard);
            c.discard();
            d.discard();
        });
    }

    @GameTest(template = "empty5")
    public static void aDragonOverItsRoostTrailsXpOnlyInFlightAndOnlyWithSomeoneThere(GameTestHelper h) {
        ClusterDragon d = still(h, new BlockPos(2, 6, 2));
        d.getPhaseManager().setPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.HOLDING_PATTERN);
        // With no one in the Roost: far off where no other test's players stand.
        var home = d.position();
        var origin = d.getFightOrigin();
        d.moveTo(home.x + 200000, home.y, home.z);
        d.setFightOrigin(origin.offset(200000, 0, 0));
        h.assertFalse(d.trailXp(h.getLevel()), "trailed XP with no one in the Roost");
        d.moveTo(home.x, home.y, home.z);
        d.setFightOrigin(origin);
        var p = h.makeMockServerPlayerInLevel();
        p.moveTo(h.absolutePos(new BlockPos(1, 1, 1)).getCenter());
        d.getPhaseManager().setPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.SITTING_SCANNING);
        h.assertFalse(d.trailXp(h.getLevel()), "a perched dragon trailed XP");
        d.getPhaseManager().setPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.HOLDING_PATTERN);
        h.assertTrue(d.trailXp(h.getLevel()), "a flying dragon over its Roost trailed no XP");
        var orbs = h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.ExperienceOrb.class, d.getBoundingBox().inflate(16));
        h.assertTrue(!orbs.isEmpty(), "no XP orb near the dragon");
        d.setFightOrigin(d.getFightOrigin().offset(500, 0, 0));
        h.assertFalse(d.trailXp(h.getLevel()), "trailed XP outside the Roost");
        orbs.forEach(net.minecraft.world.entity.Entity::discard);
        p.discard();
        d.discard();
        h.succeed();
    }

    @GameTest(template = "empty5", timeoutTicks = 200)
    public static void anHourInTheRoostShedsScalesAndBringsTheStorm(GameTestHelper h) {
        ClusterDragon d = still(h, new BlockPos(2, 6, 2));
        BlockPos perch = h.absolutePos(new BlockPos(2, 1, 2));
        int[] at = {perch.getX(), perch.getZ()};
        var t = new Roost.Timers();
        for (int i = 0; i < 72000 / 20; i++) Roost.tick(h.getLevel(), new io.github.rowena151.endoverhaul.lattice.CellPos(0, 0), at, d, t, 20);
        h.assertTrue(t.shed >= 7 && t.shed <= 12, "shed " + t.shed + " scales in an hour, not 7 to 12");
        h.assertTrue(t.strikes > 0, "no storm in an hour");
        var scales = h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(perch).inflate(90),
                i -> i.getItem().is(io.github.rowena151.endoverhaul.registry.ModItems.DRAGON_SCALE.get()));
        h.assertTrue(scales.size() == t.shed, scales.size() + " scales lying about for " + t.shed + " shed");
        scales.forEach(net.minecraft.world.entity.Entity::discard);
        d.discard();
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void theStormIsOnlyLight(GameTestHelper h) {
        var pig = h.spawn(EntityType.PIG, new BlockPos(1, 1, 1));
        Roost.strike(h.getLevel(), h.absolutePos(new BlockPos(1, 1, 1)));
        h.assertTrue(h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.LightningBolt.class, pig.getBoundingBox().inflate(8)).isEmpty(),
                "the storm made a real bolt");
        h.runAfterDelay(5, () -> {
            h.assertTrue(pig.isAlive() && pig.getHealth() == pig.getMaxHealth(), "the storm hurt a pig");
            h.assertBlockNotPresent(net.minecraft.world.level.block.Blocks.FIRE, new BlockPos(1, 1, 1));
            pig.discard();
            h.succeed();
        });
    }

    @GameTest(template = "empty5")
    public static void aFirstKillDropsEveryRewardOnThePerch(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos perch = h.absolutePos(new BlockPos(2, 1, 2));
        io.github.rowena151.endoverhaul.dragon.EyrieRewards.drop(level, perch, true, 5 * 24000L, false);
        var box = new net.minecraft.world.phys.AABB(perch).inflate(4, 8, 4);
        var items = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, box);
        int heart = 0, head = 0, membranes = 0, scales = 0;
        for (var i : items) {
            var st = i.getItem();
            if (st.is(io.github.rowena151.endoverhaul.registry.ModItems.DRAGON_HEART.get())) heart += st.getCount();
            if (st.is(net.minecraft.world.item.Items.DRAGON_HEAD)) head += st.getCount();
            if (st.is(io.github.rowena151.endoverhaul.registry.ModItems.WING_MEMBRANE.get())) membranes += st.getCount();
            if (st.is(io.github.rowena151.endoverhaul.registry.ModItems.DRAGON_SCALE.get())) scales += st.getCount();
        }
        h.assertTrue(heart == 1 && head == 1 && membranes == 2, "heart " + heart + ", head " + head + ", membranes " + membranes);
        h.assertTrue(scales >= io.github.rowena151.endoverhaul.config.EndOverhaulConfig.killScalesMin()
                && scales <= io.github.rowena151.endoverhaul.config.EndOverhaulConfig.killScalesMax(), scales + " scales");
        int xp = level.getEntitiesOfClass(net.minecraft.world.entity.ExperienceOrb.class, box).stream()
                .mapToInt(o -> o.getValue() * ((io.github.rowena151.endoverhaul.mixin.ExperienceOrbAccessor) o).endoverhaul$count()).sum();
        h.assertTrue(xp == io.github.rowena151.endoverhaul.config.EndOverhaulConfig.firstKillXp(), "first kill paid " + xp + " XP");
        items.forEach(net.minecraft.world.entity.Entity::discard);
        level.getEntitiesOfClass(net.minecraft.world.entity.ExperienceOrb.class, box).forEach(net.minecraft.world.entity.Entity::discard);
        h.succeed();
    }
}
