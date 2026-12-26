package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.entity.TheFirst;
import io.github.rowena151.endoverhaul.hollow.Hollow;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import io.github.rowena151.endoverhaul.registry.ModHollow;
import io.github.rowena151.endoverhaul.registry.ModMotes;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class HollowGameTests {
    private static final BlockPos AT = new BlockPos(2, 1, 2);

    @SuppressWarnings("removal")
    private static ServerPlayer player(GameTestHelper h) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        Vec3 at = h.absoluteVec(new Vec3(0.5, 1, 0.5));
        p.moveTo(at.x, at.y, at.z, 0, 0);
        return p;
    }

    private static Hollow hollow(GameTestHelper h, BlockPos at) {
        Hollow x = h.spawn(ModHollow.HOLLOW.get(), at);
        x.setPersistenceRequired();
        return x;
    }

    @GameTest(template = "empty5", batch = "hollow")
    public static void aWitnessedHollowLeavesAnEchoShardWhenItFades(GameTestHelper h) {
        player(h);
        Hollow x = hollow(h, AT);
        x.setFade(0.9999F);
        h.succeedWhen(() -> {
            h.assertTrue(x.isRemoved(), "the Hollow has not faded");
            h.assertTrue(h.getEntities(EntityType.ITEM, AT, 4).stream().map(ItemEntity::getItem).anyMatch(s -> s.is(Items.ECHO_SHARD)), "no Echo Shard was left");
        });
    }

    /** Of two who stand by, the nearer behind a wall: the one who sees it is still the witness. */
    @GameTest(template = "empty5", batch = "hollow")
    public static void aFriendBehindAWallHidesNoFadingHollow(GameTestHelper h) {
        TestPlayers.survivor(h, new Vec3(0.5, 1, 0.5));
        ServerPlayer near = TestPlayers.survivor(h, new Vec3(4.5, 1, 2.5));
        for (int y = 1; y <= 4; y++) for (int z = 1; z <= 3; z++) h.setBlock(new BlockPos(3, y, z), net.minecraft.world.level.block.Blocks.END_STONE);
        Hollow x = hollow(h, AT);
        h.assertTrue(!near.hasLineOfSight(x), "the wall hides nothing");
        x.setFade(0.9999F);
        h.succeedWhen(() -> {
            h.assertTrue(x.isRemoved(), "the Hollow has not faded");
            h.assertTrue(h.getEntities(EntityType.ITEM, AT, 4).stream().map(ItemEntity::getItem).anyMatch(s -> s.is(Items.ECHO_SHARD)), "no Echo Shard was left");
        });
    }

    @GameTest(template = "empty5", batch = "hollow")
    public static void killingAHollowGivesNothing(GameTestHelper h) {
        ServerPlayer p = player(h);
        Hollow x = hollow(h, AT);
        x.hurt(h.getLevel().damageSources().playerAttack(p), 1000);
        h.assertTrue(x.isDeadOrDying(), "the Hollow did not die");
        h.runAfterDelay(25, () -> {
            h.assertTrue(h.getEntities(EntityType.ITEM, AT, 4).isEmpty(), "killing a Hollow dropped something");
            h.assertTrue(h.getEntities(EntityType.EXPERIENCE_ORB, AT, 4).isEmpty(), "killing a Hollow gave experience");
            h.succeed();
        });
    }

    @GameTest(template = "empty5", batch = "hollow")
    public static void killingANearlyFadedHollowGivesNothing(GameTestHelper h) {
        ServerPlayer p = player(h);
        Hollow x = hollow(h, AT);
        x.setFade(0.9999F);
        x.hurt(h.getLevel().damageSources().playerAttack(p), 1000);
        h.runAfterDelay(25, () -> {
            h.assertTrue(h.getEntities(EntityType.ITEM, AT, 4).isEmpty(), "a dying Hollow faded and left a shard");
            h.succeed();
        });
    }

    @GameTest(template = "empty5", batch = "hollow")
    public static void aSteadiedHollowIsNeverDespawned(GameTestHelper h) {
        ServerPlayer p = player(h);
        Hollow x = h.spawn(ModHollow.HOLLOW.get(), AT);
        h.assertFalse(x.requiresCustomPersistence(), "a wild Hollow should be able to despawn");
        x.steady(p, h.getLevel().getGameTime());
        h.assertTrue(x.requiresCustomPersistence(), "a steadied Hollow can despawn");
        x.discard();
        h.succeed();
    }

    /** Its own batch: a release steadies every Hollow within hollowSteadyRange, the neighbouring tests' too. */
    @GameTest(template = "empty5", batch = "hollow_release")
    public static void aReleasedMoteSteadiesAHollow(GameTestHelper h) {
        ServerPlayer p = player(h);
        Hollow x = hollow(h, AT);
        x.setFade(0.5F);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModMotes.BOTTLED_VOID_MOTE.get()));
        p.setXRot(80); // thrown at the ground: it is free where the bottle breaks
        p.gameMode.useItem(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
        h.runAfterDelay(20, () -> h.assertTrue(x.steady(), "the mote did not steady the Hollow"));
        h.runAfterDelay(60, () -> {
            h.assertTrue(x.isAlive() && x.steady() && x.fade() < 0.5F, "a steadied Hollow kept fading: " + x.fade());
            h.getLevel().getEntitiesOfClass(io.github.rowena151.endoverhaul.mote.VoidMote.class, x.getBoundingBox().inflate(16)).forEach(m -> m.discard());
            h.succeed();
        });
    }

    @GameTest(template = "empty5", batch = "hollow")
    public static void aSteadiedHollowAtAWellIsAFirstAgain(GameTestHelper h) {
        ServerPlayer p = player(h);
        h.setBlock(new BlockPos(4, 1, 4), ModFirst.VOID_WELL.get());
        Hollow x = hollow(h, AT);
        x.steady(p, h.getLevel().getGameTime());
        h.succeedWhen(() -> {
            h.assertTrue(x.isRemoved(), "the Hollow is still a Hollow");
            var firsts = h.getEntities(ModFirst.THE_FIRST.get(), AT, 6);
            h.assertTrue(firsts.size() == 1, "expected one First, saw " + firsts.size());
            TheFirst f = firsts.get(0);
            h.assertTrue(h.absolutePos(new BlockPos(4, 1, 4)).equals(f.well()), "the First keeps to " + f.well());
        });
    }

    // Its own batch: a neighbouring test's released mote steadies every Hollow in range, this one included.
    @GameTest(template = "empty5", batch = "hollow_unsteadied")
    public static void anUnsteadiedHollowAtAWellStaysHollow(GameTestHelper h) {
        h.setBlock(new BlockPos(4, 1, 4), ModFirst.VOID_WELL.get());
        Hollow x = hollow(h, AT);
        h.runAfterDelay(30, () -> {
            h.assertFalse(x.isRemoved(), "the Hollow was restored without a mote");
            h.assertTrue(h.getEntities(ModFirst.THE_FIRST.get(), AT, 6).isEmpty(), "a First appeared");
            x.discard();
            h.succeed();
        });
    }

    @GameTest(template = "empty5", batch = "hollow_village")
    public static void aHollowRestoredAtAVillageWellJoinsTheVillage(GameTestHelper h) {
        BlockPos heartAt = new BlockPos(2, 1, 2);
        for (int x = -1; x <= 1; x++)
            for (int z = -1; z <= 1; z++) if (x != 0 || z != 0) h.setBlock(heartAt.offset(x, 0, z), ModFirst.VOID_WELL.get());
        h.setBlock(heartAt, ModFirst.WELL_HEART.get());
        var heart = (io.github.rowena151.endoverhaul.block.WellHeartBlockEntity) h.getBlockEntity(heartAt);
        heart.settle(h.getLevel());
        int before = heart.population();
        Hollow x = hollow(h, new BlockPos(0, 1, 0));
        TheFirst f = x.restore(h.getLevel(), h.absolutePos(heartAt.east()));
        h.assertTrue(f != null, "the Hollow was not restored");
        h.assertTrue(h.absolutePos(heartAt).equals(f.well()), "the First keeps to " + f.well() + ", not the village's Heart");
        h.assertTrue(f.heart() == heart && heart.members().contains(f.getUUID()), "the First is not one of the village");
        h.assertTrue(heart.population() == before + 1, "the village was not counted one more: " + heart.population());
        heart.first(h.getLevel()).forEach(net.minecraft.world.entity.Entity::discard);
        h.succeed();
    }
}
