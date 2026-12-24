package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.aberrant.Aberrant;
import io.github.rowena151.endoverhaul.block.WellHeartBlockEntity;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.entity.TheFirst;
import io.github.rowena151.endoverhaul.registry.ModAberrant;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.EnderMan;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class AberrantGameTests {
    private static final BlockPos HEART = new BlockPos(2, 1, 2);

    @GameTest(template = "empty5", batch = "aberrant")
    public static void aConvertedFirstIsAnAberrantAndItsVillageIsLess(GameTestHelper h) {
        for (int x = -1; x <= 1; x++)
            for (int z = -1; z <= 1; z++) if (x != 0 || z != 0) h.setBlock(HEART.offset(x, 0, z), ModFirst.VOID_WELL.get());
        h.setBlock(HEART, ModFirst.WELL_HEART.get());
        WellHeartBlockEntity heart = (WellHeartBlockEntity) h.getBlockEntity(HEART);
        heart.settle(h.getLevel());
        TestChunks.force(h, 16); // the census puts First up to 8 out, past the structure's own chunks
        heart.count(h.getLevel());
        var firsts = heart.first(h.getLevel());
        h.assertFalse(firsts.isEmpty(), "the test village has no First");
        int before = heart.population();
        TheFirst f = firsts.get(0);
        Aberrant a = Aberrant.convert(h.getLevel(), f);
        h.assertTrue(a != null && a.isAlive() && f.isRemoved(), "the First did not become an Aberrant");
        h.assertTrue(heart.population() == before - 1, "the village did not lose a member: " + before + " -> " + heart.population());
        h.assertFalse(heart.members().contains(f.getUUID()), "the converted First is still a member");
        h.assertTrue(a.isPersistenceRequired(), "an Aberrant would despawn");
        // The next census doesn't replace it: the village is less.
        TestChunks.force(h, 16); // the census puts First up to 8 out, past the structure's own chunks
        heart.count(h.getLevel());
        h.assertTrue(heart.population() == before - 1 && heart.members().size() == before - 1, "the census replaced the converted First");
        for (var id : heart.members()) if (h.getLevel().getEntity(id) != null) h.getLevel().getEntity(id).discard();
        h.getLevel().getEntitiesOfClass(io.github.rowena151.endoverhaul.brewer.EndBrewer.class, new net.minecraft.world.phys.AABB(h.absolutePos(HEART)).inflate(24)).forEach(b -> b.discard());
        a.discard();
        h.succeed();
    }

    // Its own batch: a First here would also see the other tests' Aberrants.
    @GameTest(template = "empty5", batch = "aberrant_hunt", timeoutTicks = 900)
    public static void theFirstMournThenHuntAnAberrant(GameTestHelper h) {
        TheFirst f = h.spawn(ModFirst.THE_FIRST.get(), new BlockPos(1, 1, 1));
        f.setPersistenceRequired();
        Aberrant a = h.spawn(ModAberrant.ABERRANT.get(), new BlockPos(3, 1, 3));
        a.setPersistenceRequired();
        TheFirst kin = h.spawn(ModFirst.THE_FIRST.get(), new BlockPos(1, 1, 3));
        kin.setPersistenceRequired();
        boolean[] mourned = {false};
        h.onEachTick(() -> {
            if (f.mourning()) mourned[0] = true;
        });
        h.succeedWhen(() -> {
            h.assertTrue(mourned[0], "the First never stood in silence");
            h.assertTrue(a.isDeadOrDying() || a.isRemoved(), "two First did not bring down a fighting Aberrant");
            f.discard();
            kin.discard();
        });
    }

    @GameTest(template = "empty5", batch = "aberrant")
    public static void theFirstLeaveOrdinaryEndermenAlone(GameTestHelper h) {
        TheFirst f = h.spawn(ModFirst.THE_FIRST.get(), new BlockPos(1, 1, 1));
        f.setPersistenceRequired();
        EnderMan e = h.spawn(EntityType.ENDERMAN, new BlockPos(3, 1, 3));
        e.setPersistenceRequired();
        e.setNoAi(true);
        h.runAfterDelay(60, () -> {
            h.assertTrue(f.getTarget() == null && e.getHealth() == e.getMaxHealth(), "the First attacked an ordinary Enderman");
            f.discard();
            e.discard();
            h.succeed();
        });
    }
    /** A survival mock player standing at {@code rel} (centre of the block), facing {@code yaw}. */
    @SuppressWarnings("removal")
    private static net.minecraft.server.level.ServerPlayer survivor(GameTestHelper h, BlockPos rel, float yaw) {
        var p = h.makeMockServerPlayerInLevel();
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        var at = h.absoluteVec(net.minecraft.world.phys.Vec3.atBottomCenterOf(rel));
        p.moveTo(at.x, at.y, at.z, yaw, 0);
        p.setYHeadRot(yaw);
        return p;
    }

    private static void floor(GameTestHelper h) {
        for (int x = 0; x < 5; x++)
            for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 0, z), net.minecraft.world.level.block.Blocks.STONE);
    }

    private static void done(GameTestHelper h, net.minecraft.server.level.ServerPlayer p, Aberrant a) {
        h.getLevel().getServer().getPlayerList().remove(p);
        a.discard();
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "aberrant_peaceful")
    public static void aPersistentAberrantStaysOnPeaceful(GameTestHelper h) {
        Aberrant a = ModAberrant.ABERRANT.get().create(h.getLevel()); // h.spawn would make it persistent
        h.assertTrue(a != null && a.shouldDespawnInPeaceful(), "a summoned Aberrant would stay on Peaceful");
        a.setPersistenceRequired();
        h.assertFalse(a.shouldDespawnInPeaceful(), "a persistent Aberrant (a converted First) would be deleted on Peaceful");
        a.discard();
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "aberrant_sight", timeoutTicks = 200)
    public static void anAberrantHuntsAPlayerItSeesWithoutAStare(GameTestHelper h) {
        floor(h);
        Aberrant a = h.spawn(ModAberrant.ABERRANT.get(), new BlockPos(0, 1, 0));
        a.setPersistenceRequired();
        // The player looks away: an Enderman would never notice.
        var p = survivor(h, new BlockPos(4, 1, 4), 0.0F);
        h.succeedWhen(() -> {
            h.assertTrue(a.getTarget() == p, "the Aberrant did not hunt a player it could see");
            done(h, p, a);
        });
    }

    @GameTest(template = "empty5", batch = "aberrant_blink", timeoutTicks = 160)
    public static void aBlinkStrikeLandsBehindAStillPlayer(GameTestHelper h) {
        floor(h);
        Aberrant a = h.spawn(ModAberrant.ABERRANT.get(), new BlockPos(0, 1, 4));
        a.setPersistenceRequired();
        a.setNoAi(true); // held until the new player's spawn protection (60 ticks) has run out
        var p = survivor(h, new BlockPos(2, 1, 2), 0.0F); // facing +Z: behind it is the low-Z side
        float hp = p.getHealth();
        net.minecraft.world.phys.Vec3[] mark = {null};
        h.runAfterDelay(65, () -> {
            a.setNoAi(false);
            a.setTarget(p);
            h.assertTrue(a.beginBlink(p), "the Aberrant found no spot behind the player");
            mark[0] = a.mark();
            h.assertTrue(mark[0] != null && mark[0].z < p.getZ(), "the mark is not behind the player: " + mark[0]);
            h.assertTrue(a.mood() == Aberrant.MARKING, "the Aberrant is not winding up");
        });
        h.succeedWhen(() -> {
            h.assertTrue(a.lastBlinkHit() != null, "the Aberrant has not landed yet");
            h.assertTrue(a.lastBlinkHit(), "a player who stood still was missed");
            h.assertTrue(a.position().distanceTo(mark[0]) < 0.5, "the Aberrant did not land on its mark: " + a.position() + " vs " + mark[0]);
            h.assertTrue(p.getHealth() < hp, "the strike did no harm");
            h.assertFalse(a.dazed(), "a hit left it dazed");
            done(h, p, a);
        });
    }

    /** Has a player walk at an Aberrant that marks it on the way, {@code turn} ticks later straight aside; returns the Aberrant. */
    private static Aberrant walkAtIt(GameTestHelper h, int far, double hop, int turn, java.util.function.Consumer<Aberrant> marked) {
        for (int x = 0; x < 12; x++) for (int z = 0; z < 12; z++) h.setBlock(new BlockPos(x, 0, z), net.minecraft.world.level.block.Blocks.END_STONE);
        Aberrant a = h.spawn(ModAberrant.ABERRANT.get(), new BlockPos(4, 1, 1 + far));
        a.setPersistenceRequired();
        a.setNoAi(true); // held until the new player's spawn protection (60 ticks) has run out
        var p = TestPlayers.survivor(h, new net.minecraft.world.phys.Vec3(4.5, 1, 1.5));
        p.setYRot(0); // facing +Z, where it stands
        p.setYHeadRot(0);
        var zero = h.absoluteVec(net.minecraft.world.phys.Vec3.ZERO);
        var on = h.absoluteVec(new net.minecraft.world.phys.Vec3(0, 0, 0.21)).subtract(zero);
        var aside = h.absoluteVec(new net.minecraft.world.phys.Vec3(0.28, 0, 0)).subtract(zero); // a sprint
        int[] gone = {-1};
        h.onEachTick(() -> {
            if (gone[0] < 0 || a.lastBlinkHit() != null) return;
            var step = gone[0]++ < turn ? on : aside;
            p.setPos(p.position().add(step).with(net.minecraft.core.Direction.Axis.Y, h.absoluteVec(new net.minecraft.world.phys.Vec3(0, 1 + hop * Math.abs(Math.sin(gone[0] * Math.PI / 12)), 0)).y));
            p.setKnownMovement(step);
        });
        h.runAfterDelay(65, () -> {
            a.setNoAi(false);
            a.setTarget(p);
            p.setKnownMovement(on);
            gone[0] = 0;
            h.assertTrue(a.beginBlink(p), "the Aberrant found no spot behind the player");
            marked.accept(a);
        });
        return a;
    }

    /** Somebody who comes at it walks on into its strike; the mark was set for where they went. */
    @GameTest(template = "empty27", batch = "aberrant_rush", timeoutTicks = 200)
    public static void aBlinkStrikeReckonsWithAWalk(GameTestHelper h) {
        struckOnTheWay(h, 9, 0);
    }

    /** The same for one who comes at it with jumps, and for one it marks close by who runs on through where it stood. */
    @GameTest(template = "empty27", batch = "aberrant_hop", timeoutTicks = 200)
    public static void aBlinkStrikeFindsAJumpingWalker(GameTestHelper h) {
        struckOnTheWay(h, 9, 1.25);
    }

    @GameTest(template = "empty27", batch = "aberrant_near", timeoutTicks = 200)
    public static void aBlinkStrikeFindsAWalkerMarkedCloseBy(GameTestHelper h) {
        struckOnTheWay(h, 4, 0);
    }

    private static void struckOnTheWay(GameTestHelper h, int far, double hop) {
        Aberrant a = walkAtIt(h, far, hop, 100, x -> {});
        h.succeedWhen(() -> {
            h.assertTrue(a.lastBlinkHit() != null, "the Aberrant has not landed yet");
            h.assertTrue(a.lastBlinkHit(), "a player who came straight at it was missed");
            a.discard();
        });
    }

    /** Whoever turns off a quarter of a second after its scream gets away. */
    @GameTest(template = "empty27", batch = "aberrant_aside", timeoutTicks = 200)
    public static void turningAsideDodgesABlinkStrike(GameTestHelper h) {
        Aberrant a = walkAtIt(h, 9, 0, 5, x -> {});
        h.succeedWhen(() -> {
            h.assertTrue(a.lastBlinkHit() != null, "the Aberrant has not landed yet");
            h.assertFalse(a.lastBlinkHit(), "a player who turned aside was struck");
            h.assertTrue(a.dazed(), "a miss did not leave it dazed");
            a.discard();
        });
    }

    /** With a wall on their way it reckons them up to the wall, and lands on their side of it. */
    @GameTest(template = "empty27", batch = "aberrant_wall", timeoutTicks = 200)
    public static void aBlinkStrikeStaysThisSideOfAWall(GameTestHelper h) {
        for (int x = 0; x < 12; x++) for (int y = 1; y < 5; y++) if (x != 4 || y > 3) h.setBlock(new BlockPos(x, y, 3), net.minecraft.world.level.block.Blocks.END_STONE);
        for (int y = 1; y < 4; y++) h.setBlock(new BlockPos(4, y, 3), net.minecraft.world.level.block.Blocks.GLASS);
        walkAtIt(h, 9, 0, 0, a -> {
            double z = h.relativeVec(a.mark()).z;
            h.assertTrue(z < 3, "its mark lies beyond the wall, at " + z);
            a.discard();
            h.succeed();
        });
    }

    @GameTest(template = "empty5", batch = "aberrant_dodge", timeoutTicks = 100)
    public static void aDodgedBlinkLeavesItDazedAndOpen(GameTestHelper h) {
        floor(h);
        Aberrant a = h.spawn(ModAberrant.ABERRANT.get(), new BlockPos(0, 1, 4));
        a.setPersistenceRequired();
        var p = survivor(h, new BlockPos(2, 1, 1), 180.0F); // facing -Z: the mark is on the high-Z side
        float hp = p.getHealth();
        a.setTarget(p);
        h.assertTrue(a.beginBlink(p), "the Aberrant found no spot behind the player");
        int windup = io.github.rowena151.endoverhaul.config.AberrantConfig.blinkWindup();
        // Halfway through the wind-up the player steps aside, out of reach of the mark.
        h.runAfterDelay(windup / 2, () -> {
            var at = h.absoluteVec(new net.minecraft.world.phys.Vec3(4.5, 1, 0.5));
            p.moveTo(at.x, at.y, at.z);
            a.setTarget(p);
        });
        h.succeedWhen(() -> {
            h.assertTrue(a.lastBlinkHit() != null, "the Aberrant has not landed yet");
            h.assertFalse(a.lastBlinkHit(), "a player who stepped aside was struck");
            h.assertTrue(p.getHealth() == hp, "the player was hurt");
            h.assertTrue(a.dazed(), "a miss did not leave it dazed");
            // Dazed, it takes the dazeDamageScale share more.
            float before = a.getHealth();
            a.hurt(h.getLevel().damageSources().playerAttack(p), 4.0F);
            float taken = before - a.getHealth();
            h.assertTrue(Math.abs(taken - 4.0F * (float) io.github.rowena151.endoverhaul.config.AberrantConfig.dazeDamageScale()) < 0.01F,
                    "a dazed Aberrant took " + taken + " from a 4-point hit");
            done(h, p, a);
        });
    }

    @GameTest(template = "empty5", batch = "aberrant_shriek", timeoutTicks = 200)
    public static void theShriekDarkensPlayersButAnEchoShardWards(GameTestHelper h) {
        floor(h);
        Aberrant a = h.spawn(ModAberrant.ABERRANT.get(), new BlockPos(2, 1, 2));
        a.setPersistenceRequired();
        var bare = survivor(h, new BlockPos(0, 1, 0), 0.0F);
        var warded = survivor(h, new BlockPos(4, 1, 4), 0.0F);
        warded.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ECHO_SHARD));
        a.setTarget(bare);
        a.beginShriek();
        h.assertTrue(a.mood() == Aberrant.WAILING, "the Aberrant did not wail first");
        h.assertFalse(bare.hasEffect(net.minecraft.world.effect.MobEffects.DARKNESS), "the shriek went off with no wail");
        h.succeedWhen(() -> {
            h.assertTrue(bare.hasEffect(net.minecraft.world.effect.MobEffects.DARKNESS), "the shriek did not darken a bare-handed player");
            h.assertFalse(warded.hasEffect(net.minecraft.world.effect.MobEffects.DARKNESS), "an Echo Shard did not ward off the shriek");
            h.getLevel().getServer().getPlayerList().remove(warded);
            done(h, bare, a);
        });
    }

    @GameTest(template = "empty27", batch = "aberrant_blinkgoal", timeoutTicks = 400)
    public static void aHuntingAberrantBlinksOnItsOwn(GameTestHelper h) {
        for (int x = 0; x < 27; x++)
            for (int z = 0; z < 27; z++) h.setBlock(new BlockPos(x, 0, z), net.minecraft.world.level.block.Blocks.STONE);
        Aberrant a = h.spawn(ModAberrant.ABERRANT.get(), new BlockPos(6, 1, 6));
        a.setPersistenceRequired();
        // No claws: a mock player counts as creative, and vanilla's melee goal drops such a target each time it stops.
        a.goalSelector.removeAllGoals(g -> g instanceof io.github.rowena151.endoverhaul.combat.SwingGoal
                || g instanceof net.minecraft.world.entity.ai.goal.RandomStrollGoal); // with nothing to close in with, a stroll took it out of blink range for good
        var p = survivor(h, new BlockPos(13, 1, 13), 45.0F);
        boolean[] marked = {false};
        h.onEachTick(() -> {
            if (a.mood() == Aberrant.MARKING) marked[0] = true;
            p.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
            // An Enderman's own small teleports can set it down too near or too far to blink, and clawless it never closes in: back to its place.
            if (a.mood() == Aberrant.NONE && !marked[0] && (a.distanceTo(p) < 5 || a.distanceTo(p) > 12)) a.moveTo(h.absoluteVec(new net.minecraft.world.phys.Vec3(6.5, 1, 6.5)));
        });
        h.succeedWhen(() -> {
            h.assertTrue(marked[0], "a hunting Aberrant never wound up a blink-strike: target " + (a.getTarget() == p) + ", distance " + a.distanceTo(p)
                    + ", mood " + a.mood() + ", on ground " + a.onGround() + ", hunting for " + a.huntedFor() + " ticks, blink ready " + a.blinkReady() + ", sees it " + a.hasLineOfSight(p));
            h.assertTrue(a.lastBlinkHit() != null, "it never landed");
            done(h, p, a);
        });
    }
}
