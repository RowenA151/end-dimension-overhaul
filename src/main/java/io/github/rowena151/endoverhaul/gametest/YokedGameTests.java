package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.YokedConfig;
import io.github.rowena151.endoverhaul.registry.ModCityFolk;
import io.github.rowena151.endoverhaul.wick.Wick;
import io.github.rowena151.endoverhaul.yoked.Yoked;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Yoked (docs/12): a pickaxe breaks its irons; then it follows, carries, picks up, puts away, and gives everything back. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class YokedGameTests {
    private YokedGameTests() {}

    private static final BlockPos MIDDLE = new BlockPos(8, 2, 8);

    private static void floor(GameTestHelper h) {
        for (int x = 0; x <= 26; x++) for (int z = 0; z <= 16; z++) h.setBlock(new BlockPos(x, 1, z), Blocks.END_STONE);
    }

    private static Yoked yoked(GameTestHelper h) {
        Yoked y = h.spawn(ModCityFolk.YOKED.get(), MIDDLE);
        y.setHome(h.absolutePos(MIDDLE));
        return y;
    }

    @SuppressWarnings("removal")
    private static ServerPlayer player(GameTestHelper h, double x, double z) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        put(h, p, x, z);
        return p;
    }

    private static void put(GameTestHelper h, ServerPlayer p, double x, double z) {
        Vec3 at = h.absoluteVec(new Vec3(x, 2, z));
        p.moveTo(at.x, at.y, at.z);
        p.setOnGround(true);
    }

    private static void use(ServerPlayer p, Yoked y, ItemStack held) {
        p.setItemInHand(InteractionHand.MAIN_HAND, held);
        p.interactOn(y, InteractionHand.MAIN_HAND);
    }

    /** One that is free and {@code p}'s. */
    private static Yoked friendly(GameTestHelper h, ServerPlayer p) {
        Yoked y = yoked(h);
        y.setOpen();
        use(p, y, ItemStack.EMPTY);
        return y;
    }

    @GameTest(template = "empty27", batch = "yoked", timeoutTicks = 260)
    public static void aPickaxeBreaksTheYokedsIronsAndItsLoadFalls(GameTestHelper h) {
        floor(h);
        Yoked y = yoked(h);
        ServerPlayer p = player(h, 8.5, 5.5);
        var round = y.getBoundingBox().inflate(5); // free, it may walk off from what it had
        ItemStack pick = new ItemStack(Items.IRON_PICKAXE);
        use(p, y, new ItemStack(Items.DIAMOND));
        h.assertTrue(y.carried() == 0 && p.getMainHandItem().getCount() == 1, "a chained one took something from a stranger");
        for (int i = 0; i < YokedConfig.strikes(); i++) {
            int last = YokedConfig.strikes() - 1;
            boolean broke = i == last;
            h.runAfterDelay(2 + 12 * i, () -> {
                h.assertFalse(y.isOpen(), "it came free too soon");
                use(p, y, pick);
                h.assertTrue(y.isOpen() == broke, "after its last stroke it is " + (y.isOpen() ? "free" : "held"));
            });
        }
        h.runAfterDelay(2 + 12 * YokedConfig.strikes() + 130, () -> {
            h.assertTrue(!y.hasIrons() && !y.isLoaded() && p.getUUID().equals(y.friend()), "it still wears its irons or its load, or does not know who freed it");
            h.assertTrue(pick.getDamageValue() == YokedConfig.strikes(), "the pickaxe took " + pick.getDamageValue() + " wear");
            h.assertTrue(y.getHealth() == y.getMaxHealth(), "the pickaxe hurt it");
            int purpur = h.getLevel().getEntitiesOfClass(ItemEntity.class, round, e -> e.getItem().is(Items.PURPUR_BLOCK)).stream().mapToInt(e -> e.getItem().getCount()).sum();
            h.assertTrue(purpur == YokedConfig.loadDrops(), purpur + " purpur fell off its back");
            p.discard();
            h.succeed();
        });
    }

    @GameTest(template = "empty27", batch = "yoked", timeoutTicks = 200)
    public static void theYokedCarriesGivesBackAndKeepsItOverAReload(GameTestHelper h) {
        floor(h);
        ServerPlayer p = player(h, 8.5, 5.5), other = player(h, 8.5, 11.5);
        Yoked y = friendly(h, p);
        use(p, y, new ItemStack(Items.END_STONE, 64));
        use(p, y, new ItemStack(Items.DIAMOND, 5));
        h.assertTrue(p.getMainHandItem().isEmpty() && y.carried() == 2 && y.sacks() == 1, "it carries " + y.carried() + " stacks in " + y.sacks() + " sacks");
        use(other, y, new ItemStack(Items.DIRT));
        h.assertTrue(other.getMainHandItem().getCount() == 1, "it took something from someone else");
        CompoundTag tag = new CompoundTag();
        y.addAdditionalSaveData(tag);
        Yoked again = ModCityFolk.YOKED.get().create(h.getLevel());
        again.readAdditionalSaveData(tag);
        h.assertTrue(again.carried() == 2 && again.isOpen() && !again.hasIrons() && !again.isLoaded() && p.getUUID().equals(again.friend()), "a reload lost its load, its friend or its freedom");
        p.setShiftKeyDown(true);
        use(p, y, ItemStack.EMPTY);
        h.assertTrue(p.getMainHandItem().is(Items.DIAMOND) && p.getMainHandItem().getCount() == 5 && y.carried() == 1, "the last thing given did not come back: " + p.getMainHandItem());
        p.setShiftKeyDown(false);
        for (int i = 0; i < YokedConfig.packSlots(); i++) use(p, y, new ItemStack(Items.WOODEN_SWORD));
        h.assertTrue(p.getMainHandItem().is(Items.WOODEN_SWORD) && y.carried() == YokedConfig.packSlots() && y.sacks() == Yoked.SACKS, "a full one took more, or shows " + y.sacks() + " sacks");
        // it picks up what it already carries, and nothing else
        var stone = h.spawnItem(Items.END_STONE, new Vec3(8.5, 2.2, 7));
        var dirt = h.spawnItem(Items.DIRT, new Vec3(8.5, 2.2, 7));
        use(p, y, ItemStack.EMPTY); // kneel
        use(p, y, ItemStack.EMPTY); // and up
        p.setShiftKeyDown(true);
        use(p, y, ItemStack.EMPTY); // room for one stack
        p.setShiftKeyDown(false);
        stone.setNoPickUpDelay();
        dirt.setNoPickUpDelay();
        put(h, p, 8.5, 12.5);
        h.succeedWhen(() -> {
            h.assertTrue(!stone.isAlive(), "it left the End Stone lying");
            h.assertTrue(dirt.isAlive(), "it took the dirt too");
            p.discard();
            other.discard();
        });
    }

    @GameTest(template = "empty27", batch = "yoked", timeoutTicks = 300)
    public static void theYokedKneelsByABarrelAndPutsAllAway(GameTestHelper h) {
        floor(h);
        ServerPlayer p = player(h, 8.5, 5.5);
        Yoked y = friendly(h, p);
        BlockPos barrel = new BlockPos(11, 2, 8);
        h.setBlock(barrel, Blocks.BARREL);
        h.setBlock(new BlockPos(11, 2, 9), Blocks.FURNACE);
        var beside = y.position();
        for (var i : new net.minecraft.world.item.Item[] {Items.COAL, Items.IRON_ORE, Items.DIAMOND, Items.END_STONE}) use(p, y, new ItemStack(i, 20));
        h.runAfterDelay(40, () -> {
            h.assertTrue(y.carried() == 4, "it put things away without being told to");
            y.moveTo(beside); // it may have strolled off meanwhile
            use(p, y, ItemStack.EMPTY);
            h.assertTrue(y.isKneeling(), "it does not kneel");
        });
        h.succeedWhen(() -> {
            h.assertTrue(y.isKneeling() && y.carried() == 0, "it still carries " + y.carried());
            BarrelBlockEntity b = h.getBlockEntity(barrel);
            h.assertTrue(b.countItem(Items.COAL) == 20 && b.countItem(Items.IRON_ORE) == 20 && b.countItem(Items.DIAMOND) == 20 && b.countItem(Items.END_STONE) == 20, "not all of it is in the barrel");
            p.discard();
        });
    }

    @GameTest(template = "empty27", batch = "yoked", timeoutTicks = 300)
    public static void theYokedFollowsAndDropsAllItCarriesWhenItDies(GameTestHelper h) {
        floor(h);
        ServerPlayer p = player(h, 8.5, 5.5);
        Yoked y = friendly(h, p);
        use(p, y, new ItemStack(Items.DIAMOND, 7));
        put(h, p, 22.5, 8.5);
        boolean[] there = {false};
        h.onEachTick(() -> {
            if (there[0] || y.distanceTo(p) > 5.2) return;
            there[0] = true;
            h.assertTrue(y.distanceTo(p) > 2, "it walked into its friend");
            y.hurt(h.getLevel().damageSources().genericKill(), 1000);
        });
        h.succeedWhen(() -> {
            h.assertTrue(there[0], "it is still " + y.distanceTo(p) + " behind");
            int n = h.getLevel().getEntitiesOfClass(ItemEntity.class, y.getBoundingBox().inflate(6), e -> e.getItem().is(Items.DIAMOND)).stream().mapToInt(e -> e.getItem().getCount()).sum();
            h.assertTrue(n == 7, n + " of its 7 diamonds dropped");
            p.discard();
        });
    }

    /** Badly hurt it draws itself in, and then a blow is worth less; it no longer means to fight. */
    @GameTest(template = "empty27", batch = "yoked", timeoutTicks = 200)
    public static void aBadlyHurtYokedDrawsItselfIn(GameTestHelper h) {
        floor(h);
        Yoked y = yoked(h);
        var husk = h.spawn(EntityType.HUSK, new BlockPos(8, 2, 12));
        husk.setNoAi(true);
        y.setHealth((float) (YokedConfig.hunkerBelow() * y.getMaxHealth()) + 5);
        float whole = y.getHealth();
        y.hurt(h.getLevel().damageSources().mobAttack(husk), 10);
        float first = whole - y.getHealth();
        h.assertTrue(y.isHunkered() && y.getTarget() == null, "it does not draw itself in, or means to fight");
        h.runAfterDelay(25, () -> {
            float before = y.getHealth();
            y.hurt(h.getLevel().damageSources().mobAttack(husk), 10);
            float second = before - y.getHealth();
            h.assertTrue(second > 0 && second < 0.5F * first, "drawn in, a blow of 10 took " + second + "; standing it took " + first);
        });
        h.runAfterDelay(30 + YokedConfig.hunkerTicks(), () -> {
            h.assertFalse(y.isHunkered(), "it never gets up again");
            h.succeed();
        });
    }

    /** Struck in its irons, it swings its load at whoever did it and throws them back with a stamp, and stays on its chain. */
    @GameTest(template = "empty27", batch = "yoked", timeoutTicks = 400)
    public static void aYokedInIronsHitsBackAsFarAsItsChainLetsIt(GameTestHelper h) {
        floor(h);
        Yoked y = yoked(h);
        Vec3 home = y.position();
        ServerPlayer p = TestPlayers.survivor(h, new Vec3(8.5, 2, 12));
        p.setHealth(p.getMaxHealth());
        y.hurt(h.getLevel().damageSources().playerAttack(p), 2);
        h.assertTrue(y.getTarget() == p && !y.isHunkered(), "struck in its irons it lets it be");
        float[] most = {0};
        double[] far = {0};
        h.onEachTick(() -> {
            most[0] = Math.max(most[0], p.getMaxHealth() - p.getHealth());
            far[0] = Math.max(far[0], y.position().distanceTo(home));
        });
        h.succeedWhen(() -> {
            h.assertTrue(most[0] >= 4, "it has taken " + most[0] + " health off whoever struck it");
            h.assertTrue(far[0] <= YokedConfig.chainLength() + 3, "it went " + far[0] + " blocks on a chain of " + YokedConfig.chainLength());
        });
    }

    /** Out of its reach it does nothing about it, and after a while it has forgotten. */
    @GameTest(template = "empty27", batch = "yoked", timeoutTicks = 400)
    public static void aYokedDoesNotFollowOffItsChainAndCalmsDown(GameTestHelper h) {
        floor(h);
        Yoked y = yoked(h);
        Vec3 home = y.position();
        ServerPlayer p = TestPlayers.survivor(h, new Vec3(24.5, 2, 24.5));
        y.hurt(h.getLevel().damageSources().playerAttack(p), 2);
        h.assertTrue(y.getTarget() == p, "it does not mind being shot at");
        h.runAfterDelay(YokedConfig.angerTicks() + 20, () -> {
            h.assertTrue(y.getTarget() == null, "it never forgives");
            h.assertTrue(y.position().distanceTo(home) <= YokedConfig.chainLength() + 1.5, "it broke its chain to get at someone");
            h.assertTrue(p.getHealth() == p.getMaxHealth(), "it hurt someone out of its reach");
            h.succeed();
        });
    }

    /** Its irons broken while it is angry with you, it is your friend all the same, and no blow of anybody's makes it fight again. */
    @GameTest(template = "empty27", batch = "yoked", timeoutTicks = 260)
    public static void aFreedYokedNeverTurnsOnAnyone(GameTestHelper h) {
        floor(h);
        Yoked y = yoked(h);
        ServerPlayer p = TestPlayers.survivor(h, new Vec3(8.5, 2, 12)), other = TestPlayers.survivor(h, new Vec3(12, 2, 8.5));
        y.hurt(h.getLevel().damageSources().playerAttack(p), 2);
        h.assertTrue(y.getTarget() == p, "struck in its irons it lets it be");
        y.open(p);
        h.assertTrue(y.getTarget() == null, "freed, it is still after whoever freed it");
        y.setTarget(p);
        h.assertTrue(y.getTarget() == null && !y.canAttack(p), "something can turn it on its friend");
        h.runAfterDelay(140, () -> {
            y.hurt(h.getLevel().damageSources().playerAttack(p), 2);
            y.hurt(h.getLevel().damageSources().playerAttack(other), 2);
            h.assertTrue(y.getTarget() == null && y.isHunkered(), "a free one struck means to fight, or does not draw itself in");
        });
        h.runAfterDelay(240, () -> {
            h.assertTrue(p.getHealth() == p.getMaxHealth() && other.getHealth() == other.getMaxHealth(), "a free one hurt somebody");
            h.succeed();
        });
    }

    /** Off the edge and far below its friend: it blinks to them and does not take the fall it was in. */
    @GameTest(template = "empty27", batch = "yoked", timeoutTicks = 160)
    public static void oneThatFallsBlinksToItsFriendUnhurt(GameTestHelper h) {
        for (int x = 0; x <= 12; x++) for (int z = 0; z <= 12; z++) h.setBlock(new BlockPos(x, 24, z), Blocks.END_STONE);
        ServerPlayer p = player(h, 6.5, 6.5);
        Vec3 up = h.absoluteVec(new Vec3(6.5, 25, 6.5));
        p.moveTo(up.x, up.y, up.z);
        Wick w = h.spawn(ModCityFolk.WICK.get(), new BlockPos(20, 25, 20));
        w.setOpen();
        w.setHealth(4);
        p.interactOn(w, InteractionHand.MAIN_HAND);
        w.moveTo(h.absoluteVec(new Vec3(20.5, 6, 20.5)));
        w.fallDistance = 60;
        w.setNoGravity(true);
        h.onEachTick(() -> p.setOnGround(true));
        h.succeedWhen(() -> {
            h.assertTrue(w.isAlive() && w.distanceTo(p) < 6, "it is dead, or still " + w.distanceTo(p) + " away");
            h.assertTrue(w.fallDistance < 1, "it still has " + w.fallDistance + " blocks to fall");
            p.discard();
        });
    }
}
