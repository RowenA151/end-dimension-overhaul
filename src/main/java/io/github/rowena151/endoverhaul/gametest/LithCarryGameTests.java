package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lith.Lith;
import io.github.rowena151.endoverhaul.lith.LithLanes;
import io.github.rowena151.endoverhaul.lith.LithManager;
import io.github.rowena151.endoverhaul.lith.LithPart;
import io.github.rowena151.endoverhaul.lith.LithPath;
import io.github.rowena151.endoverhaul.lith.LithVariant;
import io.github.rowena151.endoverhaul.registry.ModLith;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Standing on a Lith's back (carried, not seated), its turned parts, and the spawn egg's own lane. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class LithCarryGameTests {
    /** A Lith crossing a lane from relative {@code a} to {@code b}, put down {@code along} of the way, heading for b. */
    private static Lith lith(GameTestHelper h, Vec3 a, Vec3 b, double along) {
        LithLanes.Lane lane = LithLanes.get(h.getLevel()).add(h.absoluteVec(a), h.absoluteVec(b), LithVariant.BARE,
                (float) EndOverhaulConfig.lithHealth(), h.getLevel().getGameTime() - Lith.GROW_TICKS);
        lane.held = h.getLevel().getGameTime() - LithPath.clockFor(lane.length(), EndOverhaulConfig.lithSpeed(), EndOverhaulConfig.lithPause(), along, true);
        Lith l = LithManager.spawn(h.getLevel(), lane, h.getLevel().getGameTime(), false);
        h.assertTrue(l != null, "no Lith was put down");
        return l;
    }

    /** {@code at} in the Lith's own frame (x across, z along its facing), relative to its centre. */
    private static Vec3 local(Lith l, Vec3 at) {
        return at.subtract(l.position()).yRot(l.getYRot() * Mth.DEG_TO_RAD);
    }

    @GameTest(template = "empty5", timeoutTicks = 200)
    public static void aPlayerAndAPigStandingOnAMovingTurningLithStayOnIt(GameTestHelper h) {
        // High above the test area, clear of the neighbouring tests' structures. It crosses out of the structure's
        // own chunks as it goes: keep the chunks round it ticking (TestChunks).
        TestChunks.force(h, 24);
        Lith lith = lith(h, new Vec3(0.5, 24, 2.5), new Vec3(16.5, 24, 2.5), 0.1);
        LithLanes.Lane lane = LithLanes.get(h.getLevel()).lane(lith.laneId());
        double top = lith.getY() + lith.getBbHeight();
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        Vec3 pLocal = new Vec3(1.4, 0, 0.6);
        Vec3 at = lith.position().add(pLocal.yRot(-lith.getYRot() * Mth.DEG_TO_RAD));
        p.moveTo(at.x, top, at.z, 0.0F, 0.0F);
        Pig pig = EntityType.PIG.create(h.getLevel());
        pig.setPersistenceRequired();
        pig.goalSelector.removeAllGoals(g -> true);
        Vec3 pigLocal = new Vec3(-1.2, 0, -1.0);
        Vec3 pa = lith.position().add(pigLocal.yRot(-lith.getYRot() * Mth.DEG_TO_RAD));
        pig.moveTo(pa.x, top, pa.z, 0.0F, 0.0F);
        h.getLevel().addFreshEntity(pig);
        Vec3 start = lith.position();
        float startYaw = lith.getYRot();
        long t0 = h.getLevel().getGameTime();
        boolean[] turned = {false};
        h.onEachTick(() -> {
            p.doTick(); // mock players don't run their own movement: gravity and collisions, as a client's would
            long t = h.getLevel().getGameTime() - t0;
            if (t == 10 && !turned[0]) {
                // Its lane is redrawn 50 degrees round about where it is: it turns to the new heading as it goes on.
                turned[0] = true;
                Vec3 c = lith.position();
                lane.a = c.add(lane.a.subtract(c).yRot(50 * Mth.DEG_TO_RAD));
                lane.b = c.add(lane.b.subtract(c).yRot(50 * Mth.DEG_TO_RAD));
            }
        });
        h.runAfterDelay(80, () -> {
            double moved = lith.position().distanceTo(start);
            h.assertTrue(moved > 5.0, "the Lith moved only " + moved + " (held " + (lane.held) + ")");
            float turn = Math.abs(Mth.wrapDegrees(lith.getYRot() - startYaw));
            h.assertTrue(turn > 40.0F, "the Lith turned only " + turn + " degrees");
            double newTop = lith.getY() + lith.getBbHeight();
            h.assertTrue(Math.abs(p.getY() - newTop) < 0.3, "the player is at y " + p.getY() + ", not on its back at " + newTop);
            h.assertTrue(local(lith, p.position()).subtract(pLocal).horizontalDistance() < 0.35,
                    "the player slipped: at " + local(lith, p.position()) + " on its back, not " + pLocal);
            h.assertTrue(Math.abs(pig.getY() - newTop) < 0.3, "the pig is at y " + pig.getY() + ", not on its back at " + newTop);
            h.assertTrue(local(lith, pig.position()).subtract(pigLocal).horizontalDistance() < 0.35,
                    "the pig slipped: at " + local(lith, pig.position()) + " on its back, not " + pigLocal);
            pig.discard();
            lith.discard();
            h.succeed();
        });
    }

    @GameTest(template = "empty5")
    public static void hitsLandOnItsTurnedPartsNotItsSquareBox(GameTestHelper h) {
        // A lane on the diagonal: the Lith faces 45 degrees off the axes.
        Lith lith = lith(h, new Vec3(0.5, 1, 0.5), new Vec3(8.5, 1, 8.5), 0.5);
        Vec3 c = lith.position();
        Vec3 inBody = c.add(new Vec3(2.2, 1.0, 0.0).yRot(-lith.getYRot() * Mth.DEG_TO_RAD));
        Vec3 offBody = c.add(2.3, 1.0, -2.3);
        if (!lith.getBoundingBox().contains(offBody)) offBody = c.add(2.3, 1.0, 2.3);
        h.assertTrue(lith.getBoundingBox().contains(offBody), "test point is not in its square box");
        h.assertTrue(h.getLevel().getEntitiesOfClass(LithPart.class, AABB.ofSize(offBody, 0.05, 0.05, 0.05)).isEmpty(),
                "a part reaches a corner of its unturned box: " + local(lith, offBody));
        var hit = h.getLevel().getEntitiesOfClass(LithPart.class, AABB.ofSize(inBody, 0.05, 0.05, 0.05));
        h.assertFalse(hit.isEmpty(), "no part at the edge of its turned body");
        // A look straight down at that edge finds the part, as a player's crosshair would.
        Vec3 from = inBody.add(0, 3, 0), to = inBody.subtract(0, 1, 0);
        var pick = net.minecraft.world.entity.projectile.ProjectileUtil.getEntityHitResult(h.getLevel(), null, from, to,
                new AABB(from, to).inflate(0.5), e -> e.isPickable());
        h.assertTrue(pick != null && pick.getEntity() instanceof LithPart part && part.getParent() == lith, "a look at its edge does not pick it");
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_PICKAXE));
        float before = lith.getHealth();
        p.attack(hit.get(0));
        h.assertTrue(lith.getHealth() < before, "hitting a part did not hurt the Lith");
        lith.discard();
        h.succeed();
    }

    @GameTest(template = "empty5", timeoutTicks = 60)
    public static void aLithFromItsEggMakesALaneAndSetsOff(GameTestHelper h) {
        TestChunks.force(h, EndOverhaulConfig.lithEggLaneLength() + 4);
        Lith lith = ModLith.LITH.get().spawn(h.getLevel(), h.absolutePos(new net.minecraft.core.BlockPos(2, 1, 2)), MobSpawnType.SPAWN_EGG);
        h.assertTrue(lith != null, "the egg made no Lith");
        LithLanes.Lane lane = LithLanes.get(h.getLevel()).lane(lith.laneId());
        h.assertTrue(lane != null && lane.alive(), "the egg's Lith has no lane");
        h.assertTrue(Math.abs(lane.length() - EndOverhaulConfig.lithEggLaneLength()) < 0.01, "its lane is " + lane.length() + " long");
        Vec3 start = lith.position();
        h.runAfterDelay(20, () -> {
            h.assertTrue(lith.isAlive() && !lith.isRemoved(), "the egg's Lith went away");
            h.assertTrue(lith.position().distanceTo(start) > 1.0, "the egg's Lith did not set off");
            h.assertTrue(lane.placed, "the egg's lane is not marked placed");
            // Outside the End too (this is the overworld), its lane keeps a Lith: gone (unloaded), it is put back.
            lith.discard();
            ServerPlayer p = h.makeMockServerPlayerInLevel();
            p.teleportTo(lane.home.x, lane.home.y + 4, lane.home.z);
            io.github.rowena151.endoverhaul.lith.LithManager.keepLiths(h.getLevel(), p, true);
            Entity again = lane.entity == null ? null : h.getLevel().getEntity(lane.entity);
            h.assertTrue(again instanceof Lith l2 && l2 != lith && !l2.isRemoved(), "the egg's lane was not given a Lith again outside the End");
            again.discard();
            LithLanes.get(h.getLevel()).removeLane(lane.id);
            h.getLevel().getServer().getPlayerList().remove(p);
            h.succeed();
        });
    }
}
