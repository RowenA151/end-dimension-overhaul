package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lith.Lith;
import io.github.rowena151.endoverhaul.lith.LithLanes;
import io.github.rowena151.endoverhaul.lith.LithManager;
import io.github.rowena151.endoverhaul.lith.LithPath;
import io.github.rowena151.endoverhaul.lith.LithVariant;
import io.github.rowena151.endoverhaul.registry.ModShellless;
import io.github.rowena151.endoverhaul.shellless.ShelllessShulker;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** A Shellless Shulker that reaches a Lith lodges in one of its pits and uses it as a shell. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class ShelllessLithGameTests {
    private ShelllessLithGameTests() {}

    private static void floor(GameTestHelper h) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.END_STONE);
    }

    /** A young (small, 1.5 across) Lith on a half-block lane by the test's far edge, so there is room round it: 0.6 high, so its feet are 1.4 over the lane. */
    private static Lith lith(GameTestHelper h) {
        long now = h.getLevel().getGameTime();
        Vec3 a = h.absoluteVec(new Vec3(3.5, -0.4, 2.0)), b = h.absoluteVec(new Vec3(3.5, -0.4, 2.5));
        LithLanes.Lane lane = LithLanes.get(h.getLevel()).add(a, b, LithVariant.BARE, (float) EndOverhaulConfig.lithHealth(), now);
        lane.held = now - LithPath.clockFor(lane.length(), EndOverhaulConfig.lithSpeed(), EndOverhaulConfig.lithPause(), 0.5, true);
        Lith l = LithManager.spawn(h.getLevel(), lane, now, false);
        h.assertTrue(l != null, "no Lith was put down");
        return l;
    }

    private static ShelllessShulker body(GameTestHelper h, BlockPos at) {
        ShelllessShulker s = h.spawn(ModShellless.SHELLLESS.get(), at);
        s.setPersistenceRequired();
        return s;
    }

    @GameTest(template = "empty5", batch = "shellless_lith", timeoutTicks = 300)
    public static void aShelllessShulkerMakesForALithAndRidesInAPit(GameTestHelper h) {
        floor(h);
        Lith lith = lith(h);
        ShelllessShulker s = body(h, new BlockPos(0, 1, 0));
        h.succeedWhen(() -> {
            h.assertTrue(s.lodged() && s.lodgedIn() == lith, "it did not lodge in the Lith (at " + s.position() + ", Lith at " + lith.position() + ")");
            h.assertTrue(s.position().distanceTo(lith.pitPosition(s.pit(), 0.25)) < 0.05, "it is not in its pit");
            h.assertTrue(s.isNoGravity() && lith.getPassengers().isEmpty(), "it rides as a passenger or falls");
            // The Lith's two seats are still for players.
            ServerPlayer p = h.makeMockServerPlayerInLevel(), q = h.makeMockServerPlayerInLevel();
            p.setGameMode(GameType.SURVIVAL);
            q.setGameMode(GameType.SURVIVAL);
            p.startRiding(lith, true);
            q.startRiding(lith, true);
            h.assertTrue(p.getVehicle() == lith && q.getVehicle() == lith, "a lodged Shellless took a player's seat");
            p.stopRiding();
            q.stopRiding();
            p.discard();
            q.discard();
            s.discard();
            lith.discard();
        });
    }

    @GameTest(template = "empty5", batch = "shellless_lith", timeoutTicks = 140)
    public static void aLodgedShelllessIsShelledUntilHurtEnough(GameTestHelper h) {
        floor(h);
        Lith lith = lith(h);
        ShelllessShulker s = body(h, new BlockPos(0, 1, 0));
        s.lodge(lith, 0);
        float full = s.getHealth();
        float blow = (float) EndOverhaulConfig.shelllessLodgedLeave() / (float) EndOverhaulConfig.shelllessLodgedDamage() * 0.6F;
        s.hurt(h.getLevel().damageSources().generic(), blow);
        h.assertTrue(Math.abs(full - s.getHealth() - blow * EndOverhaulConfig.shelllessLodgedDamage()) < 0.01,
                "a lodged Shellless took " + (full - s.getHealth()) + " of " + blow);
        h.assertTrue(s.lodged(), "one blow under the leave damage knocked it out");
        h.runAfterDelay(25, () -> {
            s.hurt(h.getLevel().damageSources().generic(), blow);
            h.assertFalse(s.lodged(), "hurt past the leave damage, it stayed in its pit");
            h.assertFalse(s.isNoGravity(), "out of its pit, it still floats");
        });
        // Knocked out beside a docked Lith with a free pit, it doesn't crawl straight back in.
        h.runAfterDelay(65, () -> {
            h.assertTrue(s.isAlive(), "the knocked-out Shellless died");
            h.assertFalse(s.lodged(), "it lodged again " + 40 + " ticks after being knocked out");
            s.discard();
            lith.discard();
            h.succeed();
        });
    }

    @GameTest(template = "empty5", batch = "shellless_lith")
    public static void oneShelllessAPitAndAllLeaveWhenTheLithDies(GameTestHelper h) {
        floor(h);
        Lith lith = lith(h);
        int max = Lith.pitCount();
        ShelllessShulker[] s = new ShelllessShulker[max + 1];
        for (int i = 0; i <= max; i++) {
            s[i] = body(h, new BlockPos(i % 3, 1, 0));
            int pit = ShelllessShulker.freePit(lith, s[i]);
            if (i < max) {
                h.assertTrue(pit >= 0, "no free pit for Shellless " + i + " of " + max);
                s[i].lodge(lith, pit);
            } else h.assertTrue(pit < 0, "a Lith with " + max + " pits had room for one more");
        }
        if (max >= 2) h.assertTrue(s[0].pit() != s[1].pit(), "two Shellless share a pit");
        lith.kill();
        for (int i = 0; i < max; i++) h.assertFalse(s[i].lodged(), "Shellless " + i + " kept its pit in a dead Lith");
        for (ShelllessShulker b : s) b.discard();
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "shellless_lith", timeoutTicks = 200)
    public static void aLodgedShelllessBitesWhatComesNear(GameTestHelper h) {
        floor(h);
        Lith lith = lith(h);
        ShelllessShulker s = body(h, new BlockPos(0, 1, 0));
        s.lodge(lith, 0);
        var prey = h.spawn(EntityType.PIG, new BlockPos(4, 1, 4));
        prey.setPersistenceRequired();
        prey.setNoAi(true);
        s.setTarget(prey);
        h.succeedWhen(() -> {
            h.assertTrue(prey.getLastHurtByMob() == s, "the lodged Shellless has not bitten (at " + s.position() + ", pig " + prey.position() + ")");
            h.assertTrue(s.lodged(), "it left its pit to bite");
            s.discard();
            prey.discard();
            lith.discard();
        });
    }

    /** A lane along x through the test, {@code half} blocks each side of its centre, with its Lith crossing mid-gap. */
    private static Lith crossing(GameTestHelper h, double half) {
        long now = h.getLevel().getGameTime();
        Vec3 a = h.absoluteVec(new Vec3(2.5 - half, 1, 3.5)), b = h.absoluteVec(new Vec3(2.5 + half, 1, 3.5));
        LithLanes.Lane lane = LithLanes.get(h.getLevel()).add(a, b, LithVariant.BARE, (float) EndOverhaulConfig.lithHealth(), now);
        lane.held = now - LithPath.clockFor(lane.length(), EndOverhaulConfig.lithSpeed(), EndOverhaulConfig.lithPause(), 0.5, true);
        Lith l = LithManager.spawn(h.getLevel(), lane, now, false);
        h.assertTrue(l != null, "no Lith was put down");
        h.assertTrue(Lith.state(lane, now).dock() == LithPath.Dock.NONE, "the Lith is not mid-gap");
        return l;
    }

    @GameTest(template = "empty5", batch = "shellless_lith", timeoutTicks = 200)
    public static void aLodgedShelllessHoldsOnWhileItsLithLimpsAndEndsAshore(GameTestHelper h) {
        // The shore points lie 3.5 blocks past the lane's ends, outside the structure: a crumbling Lith set down there
        // must keep ticking to finish its crumble (TestChunks).
        TestChunks.force(h, 8);
        floor(h);
        Lith lith = crossing(h, 2.0);
        LithLanes.Lane lane = LithLanes.get(h.getLevel()).lane(lith.laneId());
        ShelllessShulker s = body(h, new BlockPos(0, 1, 0));
        s.lodge(lith, 0);
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.startRiding(lith, true);
        h.assertTrue(p.getVehicle() == lith, "the player did not get on");
        // Brought down mid-gap with a rider: it limps to the nearer end.
        lith.hurt(h.getLevel().damageSources().generic(), 10000.0F);
        h.assertTrue(lith.isAlive() && lith.limping(), "the Lith did not start limping");
        Vec3 shore = lane.shore(lane.dyingToB, lith.getBbHeight());
        h.runAfterDelay(5, () -> {
            h.assertTrue(s.lodged() && s.lodgedIn() == lith, "it left its pit as the Lith began to limp");
            h.assertTrue(s.position().distanceTo(lith.pitPosition(s.pit(), 0.25)) < 0.05, "it is not held to its pit while limping");
        });
        // Where it was the tick it left its pit: the crumble plays for a few seconds after that, and a Shellless on the
        // shore walks off on its own business meanwhile.
        Vec3[] landed = {null};
        h.onEachTick(() -> {
            if (landed[0] == null && !s.lodged()) landed[0] = s.position();
        });
        h.succeedWhen(() -> {
            h.assertTrue(lith.isRemoved(), "the Lith has not crumbled yet");
            h.assertFalse(s.lodged(), "it is still lodged in a crumbled Lith");
            // Put on the shore point: never left where the Lith was.
            Vec3 at = landed[0];
            h.assertTrue(at != null, "it never left its pit");
            double flat = Math.hypot(at.x - shore.x, at.z - shore.z);
            h.assertTrue(s.isAlive() && flat < 1.0 && Math.abs(at.y - shore.y) < 3.0, "it was not put ashore at " + shore + " but at " + at);
            p.discard();
            s.discard();
        });
    }

    @GameTest(template = "empty5", batch = "shellless_lith", timeoutTicks = 100)
    public static void aShelllessDoesNotMakeForALithOutOverTheGap(GameTestHelper h) {
        floor(h);
        // A long lane: its Lith is mid-gap (as over the void) the whole test, a few blocks from the Shellless.
        Lith lith = crossing(h, 12.0);
        ShelllessShulker s = body(h, new BlockPos(1, 1, 0));
        h.runAfterDelay(60, () -> {
            h.assertFalse(s.lodged(), "it lodged in a Lith out over the gap");
            s.discard();
            lith.discard();
            h.succeed();
        });
    }
}
