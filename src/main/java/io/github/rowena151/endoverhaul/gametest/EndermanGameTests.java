package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.domain.EndermanCalm;
import java.util.ArrayDeque;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** M3 #25: the Enderman stare threshold and dragon-head pacification. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class EndermanGameTests {
    private EndermanGameTests() {}

    private record Pair(ServerPlayer player, EnderMan enderman) {}

    @SuppressWarnings("removal")
    private static Pair face(GameTestHelper h) {
        EnderMan e = h.spawn(EntityType.ENDERMAN, 2, 1, 4);
        e.setNoAi(true);
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        var at = h.absoluteVec(new net.minecraft.world.phys.Vec3(2.5, 1, 0.5));
        p.teleportTo(at.x, at.y, at.z);
        look(p, e.getEyePosition());
        return new Pair(p, e);
    }

    private static void look(ServerPlayer p, net.minecraft.world.phys.Vec3 at) {
        p.lookAt(EntityAnchorArgument.Anchor.EYES, at);
        p.setYHeadRot(p.getYRot()); // the view vector follows the head
    }

    /** Whether the game would let this Enderman take offence at the player's gaze (the hook isLookingAtMe uses). */
    private static boolean angers(Pair s) {
        return !CommonHooks.shouldSuppressEnderManAnger(s.enderman(), s.player(), s.player().getInventory().armor.get(3));
    }

    @GameTest(template = "empty5")
    public static void aGlanceIsNotAStare(GameTestHelper h) {
        Pair s = face(h);
        h.assertTrue(EndermanCalm.gazes(s.player(), s.enderman()), "the player is not looking the Enderman in the eye");
        long t0 = h.getLevel().getGameTime() + 1000; // our own clock, so ticking players cannot interfere
        int need = EndOverhaulConfig.stareTicks();
        for (int i = 0; i < need - 1; i++) EndermanCalm.track(s.player(), t0 + i);
        h.assertFalse(EndermanCalm.allowAnger(s.enderman(), s.player(), t0 + need - 2), "angered before " + need + " ticks of staring");
        EndermanCalm.track(s.player(), t0 + need - 1);
        h.assertTrue(EndermanCalm.allowAnger(s.enderman(), s.player(), t0 + need - 1), "no anger after " + need + " ticks of staring");
        h.assertTrue(s.enderman().isAngryAt(s.player()), "a finished stare was not remembered");
        s.enderman().stopBeingAngry(); // or it would answer any look at once, below
        // A flicker within the grace keeps the count; looking away for longer resets it.
        int grace = EndOverhaulConfig.stareGraceTicks();
        look(s.player(), s.player().getEyePosition().add(-5, 0, -5));
        EndermanCalm.track(s.player(), t0 + need);
        look(s.player(), s.enderman().getEyePosition());
        EndermanCalm.track(s.player(), t0 + need + 1);
        h.assertTrue(grace < 1 || EndermanCalm.allowAnger(s.enderman(), s.player(), t0 + need + 1), "a one-tick flicker broke the stare");
        s.enderman().stopBeingAngry();
        look(s.player(), s.player().getEyePosition().add(-5, 0, -5));
        for (int i = 2; i <= grace + 3; i++) EndermanCalm.track(s.player(), t0 + need + i);
        look(s.player(), s.enderman().getEyePosition());
        long back = t0 + need + grace + 4;
        EndermanCalm.track(s.player(), back);
        h.assertFalse(EndermanCalm.allowAnger(s.enderman(), s.player(), back), "the stare survived looking away");
        // A stare that stopped being tracked does not count.
        h.assertFalse(EndermanCalm.allowAnger(s.enderman(), s.player(), back + 50), "a stale stare angered it");
        // An Enderman already after the player reacts to a look at once (freezes, dodges), as in vanilla.
        s.enderman().setTarget(s.player());
        h.assertTrue(EndermanCalm.allowAnger(s.enderman(), s.player(), back + 50), "an angry Enderman ignored a look");
        s.enderman().discard();
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void theHookHoldsAngerForTheThreshold(GameTestHelper h) {
        Pair s = face(h);
        h.assertFalse(angers(s), "a first look angered the Enderman");
        // A mock player gets no ticks of its own from a client: run its stare tracking on the level's clock.
        h.onEachTick(() -> EndermanCalm.track(s.player(), h.getLevel().getGameTime()));
        h.runAfterDelay(EndOverhaulConfig.stareTicks() / 2, () -> h.assertFalse(angers(s), "half a stare angered it"));
        h.succeedWhen(() -> {
            h.assertTrue(angers(s), "a held stare did not anger it");
            s.enderman().discard();
        });
    }

    /**
     * The rule as played: a live Enderman strolling about, watched by a player whose aim trails its eyes by a human
     * reaction time. It must stop, look back and then attack; its AI is on, unlike the tests of the hook above.
     */
    @GameTest(template = "empty5", batch = "endermanstare", timeoutTicks = 200)
    public static void aStrolledPastStareStillAngersALiveEnderman(GameTestHelper h) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(x, 0, z, Blocks.END_STONE);
        Pair s = face(h);
        EnderMan e = s.enderman();
        e.setNoAi(false);
        e.setPersistenceRequired();
        ArrayDeque<Vec3> seen = new ArrayDeque<>();
        boolean[] right = {false}, warned = {false};
        h.onEachTick(() -> {
            // The warning: it stands and faces the player before it takes them on.
            if (e.getTarget() == null && e.getNavigation().isDone() && e.getLookControl().isLookingAtTarget()
                    && e.goalSelector.getAvailableGoals().stream().anyMatch(g -> g.isRunning() && g.getGoal().getClass().getName().contains("EndermanCalm")))
                warned[0] = true;
            seen.addLast(e.getEyePosition());
            if (seen.size() > 5) look(s.player(), seen.removeFirst());
            EndermanCalm.track(s.player(), h.getLevel().getGameTime());
            if (e.getTarget() == null && e.getNavigation().isDone() && !warned[0]) {
                right[0] = !right[0];
                Vec3 to = h.absoluteVec(new Vec3(right[0] ? 4.5 : 0.5, 1, 4.5));
                e.getNavigation().moveTo(to.x, to.y, to.z, 1.0);
            }
        });
        h.succeedWhen(() -> {
            h.assertTrue(e.getTarget() == s.player(), "staring at a strolling Enderman never angered it");
            h.assertTrue(warned[0], "it attacked without looking back first");
            e.discard();
        });
    }

    /** Looking from one Enderman straight at another beside it moves the stare, though the first is still near the gaze. */
    @GameTest(template = "empty5", batch = "endermantwo")
    public static void theStareMovesToTheEndermanLookedAt(GameTestHelper h) {
        Pair s = face(h);
        EnderMan other = h.spawn(EntityType.ENDERMAN, 2, 1, 4);
        other.setNoAi(true);
        other.setPos(s.enderman().position().add(0.7, 0, 0)); // inside the first one's drift, outside its strict gaze
        long t0 = h.getLevel().getGameTime() + 1000;
        for (int i = 0; i < 10; i++) EndermanCalm.track(s.player(), t0 + i);
        h.assertTrue(EndermanCalm.stareTicks(s.player(), s.enderman(), t0 + 9) == 10, "the first Enderman does not feel the stare");
        look(s.player(), other.getEyePosition());
        EndermanCalm.track(s.player(), t0 + 10);
        h.assertTrue(EndermanCalm.stareTicks(s.player(), other, t0 + 10) == 1, "the stare stayed on the Enderman no longer looked at");
        s.enderman().discard();
        other.discard();
        h.succeed();
    }

    /** A carved pumpkin hides the stare from a live Enderman: no look back, no anger. */
    @GameTest(template = "empty5", batch = "endermanmask", timeoutTicks = 200)
    public static void aCarvedPumpkinHidesTheStareFromALiveEnderman(GameTestHelper h) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(x, 0, z, Blocks.END_STONE);
        Pair s = face(h);
        EnderMan e = s.enderman();
        e.setNoAi(false);
        e.setPersistenceRequired();
        s.player().setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(Items.CARVED_PUMPKIN));
        h.onEachTick(() -> {
            look(s.player(), e.getEyePosition());
            EndermanCalm.track(s.player(), h.getLevel().getGameTime());
            h.assertTrue(e.getTarget() == null && !e.isAngryAt(s.player()), "an Enderman saw a stare through a carved pumpkin");
        });
        h.runAfterDelay(EndOverhaulConfig.stareTicks() * 3L, () -> {
            e.discard();
            h.succeed();
        });
    }

    @GameTest(template = "empty5")
    public static void aDragonHeadHidesThePlayer(GameTestHelper h) {
        Pair s = face(h);
        double plain = s.player().getVisibilityPercent(s.enderman());
        s.player().setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.DRAGON_HEAD));
        long t0 = h.getLevel().getGameTime() + 1000;
        for (int i = 0; i < EndOverhaulConfig.stareTicks() + 5; i++) EndermanCalm.track(s.player(), t0 + i);
        h.assertFalse(EndermanCalm.allowAnger(s.enderman(), s.player(), t0 + EndOverhaulConfig.stareTicks() + 4), "a held dragon head did not calm it");
        double hidden = s.player().getVisibilityPercent(s.enderman());
        h.assertTrue(hidden <= plain * EndOverhaulConfig.dragonHeadVisibility() + 1.0E-6, "visibility " + hidden + " with a dragon head, " + plain + " without");
        var zombie = h.spawn(EntityType.ZOMBIE, 3, 1, 3);
        h.assertTrue(s.player().getVisibilityPercent(zombie) == plain, "a dragon head hid the player from a zombie");
        zombie.discard();
        s.player().setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        s.player().setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(Items.DRAGON_HEAD));
        h.assertTrue(EndermanCalm.wearsDragonHead(s.player()), "a worn dragon head does not count");
        h.assertTrue(s.player().getVisibilityPercent(s.enderman()) <= plain * EndOverhaulConfig.dragonHeadVisibility() + 1.0E-6, "a worn head does not hide the player");
        s.enderman().discard();
        h.succeed();
    }
}
