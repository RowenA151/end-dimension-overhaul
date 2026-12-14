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

    @GameTest(template = "empty5", batch = "hollow")
    public static void aReleasedMoteSteadiesAHollow(GameTestHelper h) {
        ServerPlayer p = player(h);
        Hollow x = hollow(h, AT);
        x.setFade(0.5F);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModMotes.BOTTLED_VOID_MOTE.get()));
        p.gameMode.useItem(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
        h.assertTrue(x.steady(), "the mote did not steady the Hollow");
        h.runAfterDelay(40, () -> {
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

    @GameTest(template = "empty5", batch = "hollow")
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
}
