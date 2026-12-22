package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.wick.WickGlowBlock;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.WickConfig;
import io.github.rowena151.endoverhaul.domain.DomainRegistry;
import io.github.rowena151.endoverhaul.domain.DomainState;
import io.github.rowena151.endoverhaul.registry.ModCityFolk;
import io.github.rowena151.endoverhaul.wick.Wick;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Wick (docs/12): opened from outside, it walks before you, lights your way and stops you at an edge. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class WickGameTests {
    private WickGameTests() {}

    private static final BlockPos MIDDLE = new BlockPos(6, 12, 6);

    /** End Stone 19 by 13 with a drop of 12 blocks beyond it at the far x end. */
    private static void ledge(GameTestHelper h) {
        for (int x = 0; x <= 18; x++) for (int z = 0; z <= 12; z++) h.setBlock(new BlockPos(x, 11, z), Blocks.END_STONE);
    }

    private static Wick wick(GameTestHelper h, BlockPos at) {
        Wick w = h.spawn(ModCityFolk.WICK.get(), at);
        w.setHome(h.absolutePos(at));
        return w;
    }

    @SuppressWarnings("removal")
    private static ServerPlayer player(GameTestHelper h, double x, double z) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        put(h, p, x, z);
        return p;
    }

    private static void put(GameTestHelper h, ServerPlayer p, double x, double z) {
        Vec3 at = h.absoluteVec(new Vec3(x, 12, z));
        p.moveTo(at.x, at.y, at.z);
        p.setOnGround(true);
    }

    @GameTest(template = "empty27", batch = "wick", timeoutTicks = 200)
    public static void itsCageOpensOnlyByAHand(GameTestHelper h) {
        ledge(h);
        Wick w = wick(h, MIDDLE);
        ServerPlayer p = player(h, 4.5, 6.5), other = player(h, 2.5, 6.5);
        h.assertFalse(w.isOpen() || !w.hasDoor() || w.canBeLeashed(), "it is loose before anyone opened it");
        p.interactOn(w, InteractionHand.MAIN_HAND);
        h.assertTrue(w.isOpen() && p.getUUID().equals(w.friend()), "a hand on its latch did not open it");
        h.runAfterDelay(110, () -> {
            h.assertFalse(w.hasDoor(), "its door still hangs on it");
            other.interactOn(w, InteractionHand.MAIN_HAND);
            h.assertFalse(w.isResting(), "someone else sat it down");
            p.interactOn(w, InteractionHand.MAIN_HAND);
            h.assertTrue(w.isResting(), "its friend could not sit it down");
            w.hurt(h.getLevel().damageSources().playerAttack(p), 4);
            h.assertTrue(w.getHealth() == w.getMaxHealth(), "its friend's stray swing hurt it");
            CompoundTag tag = new CompoundTag();
            w.addAdditionalSaveData(tag);
            Wick again = ModCityFolk.WICK.get().create(h.getLevel());
            again.readAdditionalSaveData(tag);
            h.assertTrue(again.isOpen() && again.isResting() && !again.hasDoor() && p.getUUID().equals(again.friend()), "a reload shut it, or lost its friend");
            p.discard();
            other.discard();
            h.succeed();
        });
    }

    /** Its light is in the world, goes where it goes, and leaves nothing behind. */
    @GameTest(template = "empty27", batch = "wick", timeoutTicks = 260)
    public static void itsLightGoesWithIt(GameTestHelper h) {
        ledge(h);
        Wick w = wick(h, MIDDLE);
        h.runAfterDelay(20, () -> {
            h.assertTrue(w.glowAt() != null && h.getLevel().getBlockState(w.glowAt()).getLightEmission(h.getLevel(), w.glowAt()) == WickConfig.cagedLight(), "a caged one gives no light");
            BlockPos first = w.glowAt();
            w.open(null);
            Vec3 there = h.absoluteVec(new Vec3(14.5, 12, 6.5));
            w.moveTo(there.x, there.y, there.z);
            h.runAfterDelay(10, () -> {
                h.assertTrue(w.glowAt() != null && w.glowAt().closerThan(w.blockPosition(), 2) && h.getLevel().getBlockState(w.glowAt()).getLightEmission(h.getLevel(), w.glowAt()) == WickConfig.light(), "its light did not come with it, or did not brighten");
                h.assertTrue(h.getLevel().getBlockState(first).isAir(), "it left a light behind at " + first);
                w.discard();
                h.runAfterDelay(1, () -> {
                    for (int x = 1; x <= 18; x++) for (int z = 1; z <= 12; z++) for (int y = 12; y <= 14; y++) h.assertBlockPresent(Blocks.AIR, new BlockPos(x, y, z));
                    // one left behind by a crash puts itself out
                    h.setBlock(MIDDLE, ModCityFolk.WICK_GLOW.get());
                    h.runAfterDelay(60, () -> {
                        h.assertBlockPresent(Blocks.AIR, MIDDLE);
                        h.succeed();
                    });
                });
            });
        });
    }

    /** Its friend walks along the ledge toward the drop: it goes ahead, and stands at the edge before them. */
    @GameTest(template = "empty27", batch = "wick", timeoutTicks = 400)
    public static void itLeadsAndStopsYouAtAnEdge(GameTestHelper h) {
        ledge(h);
        Wick w = wick(h, new BlockPos(3, 12, 6));
        w.setOpen();
        ServerPlayer p = player(h, 1.5, 6.5);
        p.interactOn(w, InteractionHand.MAIN_HAND);
        h.assertTrue(p.getUUID().equals(w.friend()), "an open one took no friend");
        double[] x = {1.5};
        int[] ahead = {0, 0};
        boolean[] warned = {false};
        h.onEachTick(() -> {
            if (h.getTick() > 20 && x[0] < 15.5) put(h, p, x[0] += 0.2, 6.5);
            else p.setOnGround(true);
            if (x[0] > 5 && x[0] < 11) ahead[h.relativeVec(w.position()).x > x[0] + 1 ? 0 : 1]++;
            warned[0] |= w.isWarning();
        });
        h.succeedWhen(() -> {
            h.assertTrue(warned[0] || x[0] < 15.5, "it never warned of the drop; friend at " + x[0] + ", it at " + h.relativeVec(w.position()));
            h.assertTrue(warned[0], "not at the edge yet");
            if (ahead[0] < 4 * ahead[1]) h.fail("it was ahead of its friend for " + ahead[0] + " ticks and beside or behind them for " + ahead[1]);
            h.assertTrue(h.relativeVec(w.position()).x > 16.4 && h.relativeVec(w.position()).y > 11.5, "it does not stand at the edge but at " + h.relativeVec(w.position()));
            p.discard();
        });
    }

    @GameTest(template = "empty27", batch = "wick", timeoutTicks = 200)
    public static void itBlinksToAFriendFarOffButNotWhenItSits(GameTestHelper h) {
        ledge(h);
        Wick w = wick(h, new BlockPos(2, 12, 6)), sat = wick(h, new BlockPos(2, 12, 9));
        w.setOpen();
        sat.setOpen();
        ServerPlayer p = player(h, 1.5, 6.5);
        for (Wick x : new Wick[] {w, sat}) p.interactOn(x, InteractionHand.MAIN_HAND);
        p.interactOn(sat, InteractionHand.MAIN_HAND);
        for (int x = 0; x <= 6; x++) for (int z = 0; z <= 6; z++) h.setBlock(new BlockPos(20 + x, 11, 20 + z), Blocks.END_STONE);
        put(h, p, 23.5, 23.5);
        h.onEachTick(() -> p.setOnGround(true));
        h.succeedWhen(() -> {
            h.assertTrue(w.distanceTo(p) < 6, "it is still " + w.distanceTo(p) + " away");
            h.assertTrue(sat.isResting() && sat.distanceTo(p) > 20, "the one told to wait did not");
            p.discard();
        });
    }

    @GameTest(template = "empty27", batch = "wick", timeoutTicks = 200)
    public static void itCowersNearAHunterAndItsDragonsDeathOpensIt(GameTestHelper h) {
        ledge(h);
        var l = h.getLevel();
        long key = 0x571113EL, now = l.getGameTime();
        Wick w = wick(h, MIDDLE);
        w.setDomainKey(key);
        var pig = h.spawn(EntityType.PIG, new BlockPos(9, 12, 9));
        var hunter = h.spawn(EntityType.HUSK, new BlockPos(9, 12, 6));
        pig.setNoAi(true);
        hunter.setNoAi(true);
        var reg = DomainRegistry.get(l.getServer());
        h.runAfterDelay(12, () -> hunter.setTarget(pig)); // by then it shines
        h.runAfterDelay(24, () -> {
            h.assertTrue(w.isCowering() && !w.isOpen(), "a hunting husk three blocks off does not trouble it, or its cage is open");
            int lit = l.getBlockStates(w.getBoundingBox().inflate(1)).filter(b -> b.is(ModCityFolk.WICK_GLOW.get())).mapToInt(b -> b.getValue(WickGlowBlock.LEVEL)).max().orElse(0);
            h.assertTrue(lit <= WickConfig.cowerLight(), "folded up over its lamp it still gives a light of " + lit);
            hunter.discard();
            reg.restore(key, new DomainRegistry.Entry(DomainState.SLAIN, now, now));
        });
        h.runAfterDelay(70, () -> {
            h.assertTrue(!w.isCowering() && w.isOpen() && w.friend() == null, "its dragon is dead and it is still caged, or it still cowers");
            reg.restore(key, new DomainRegistry.Entry(DomainState.ACTIVE, now, now));
            h.succeed();
        });
    }

    /** With its friend gone it waits near where they left it, and someone else's lead does not take it. */
    @GameTest(template = "empty27", batch = "wick", timeoutTicks = 100)
    public static void itWaitsForAFriendWhoIsGone(GameTestHelper h) {
        ledge(h);
        Wick w = wick(h, MIDDLE);
        w.setOpen();
        ServerPlayer p = player(h, 6.5, 6.5), thief = player(h, 6.5, 8.5);
        p.interactOn(w, InteractionHand.MAIN_HAND);
        thief.setItemInHand(InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.LEAD));
        thief.interactOn(w, InteractionHand.MAIN_HAND);
        h.assertFalse(w.isLeashed(), "someone else put it on a lead");
        h.runAfterDelay(10, () -> {
            h.assertFalse(w.hasRestriction(), "it is held to a place with its friend beside it");
            p.discard();
            thief.discard();
        });
        h.runAfterDelay(20, () -> {
            h.assertTrue(w.hasRestriction() && w.friend() != null, "its friend is gone and it may wander anywhere");
            h.succeed();
        });
    }
}
