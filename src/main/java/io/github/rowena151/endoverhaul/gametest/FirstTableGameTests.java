package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.RiftGateBlock;
import io.github.rowena151.endoverhaul.block.WellHeartBlockEntity;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.FirstConfig;
import io.github.rowena151.endoverhaul.entity.TheFirst;
import io.github.rowena151.endoverhaul.first.FirstWell;
import io.github.rowena151.endoverhaul.first.WellListening;
import io.github.rowena151.endoverhaul.registry.ModAberrant;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import io.github.rowena151.endoverhaul.registry.ModHoard;
import io.github.rowena151.endoverhaul.registry.ModItems;
import io.github.rowena151.endoverhaul.registry.ModMaterials;
import io.github.rowena151.endoverhaul.registry.ModMotes;
import io.github.rowena151.endoverhaul.registry.ModPeeled;
import io.github.rowena151.endoverhaul.registry.ModShelf;
import io.github.rowena151.endoverhaul.rift.RiftGates;
import io.github.rowena151.endoverhaul.rift.RiftNetwork;
import io.github.rowena151.endoverhaul.rift.RiftRegistry;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NoteBlock;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The First's table (gameplay audit 2026-12-19, ticket A): End offerings, horns, note blocks and a jukebox,
 * an Aberrant laid to rest, a worn Rift Gate mended beside a well, and the Peeled's drop from config.
 */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class FirstTableGameTests {
    private FirstTableGameTests() {}

    private static final BlockPos WELL = new BlockPos(2, 1, 2);

    /** A one-block well with its heart beside it and one of the First (no AI, its well's) by it. */
    private static WellHeartBlockEntity well(GameTestHelper h) {
        h.setBlock(WELL, ModFirst.VOID_WELL.get());
        h.setBlock(WELL.east(), ModFirst.WELL_HEART.get());
        WellHeartBlockEntity heart = (WellHeartBlockEntity) h.getBlockEntity(WELL.east());
        TheFirst f = h.spawn(ModFirst.THE_FIRST.get(), new BlockPos(0, 1, 0));
        f.setNoAi(true);
        f.setPersistenceRequired();
        heart.adopt(f);
        return heart;
    }

    @SuppressWarnings("removal")
    private static ItemEntity thrown(GameTestHelper h, ItemStack s, net.minecraft.world.entity.player.Player by) {
        Vec3 at = h.absoluteVec(Vec3.atBottomCenterOf(WELL).add(0, 0.2, 0));
        ItemEntity e = new ItemEntity(h.getLevel(), at.x, at.y, at.z, s);
        e.setDeltaMovement(Vec3.ZERO);
        e.setThrower(by);
        h.getLevel().addFreshEntity(e);
        return e;
    }

    private static List<ItemEntity> gifts(GameTestHelper h, Item item) {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(WELL)).inflate(6), i -> i.getItem().is(item) && FirstWell.isAnswered(i));
    }

    private static int count(GameTestHelper h, Item item) {
        return gifts(h, item).stream().mapToInt(i -> i.getItem().getCount()).sum();
    }

    /** Offers {@code stack} one at a time up to {@code times}; returns how many were taken. */
    private static int offer(GameTestHelper h, Item item, int times, net.minecraft.world.entity.player.Player by) {
        int taken = 0;
        for (int i = 0; i < times; i++) {
            ItemEntity e = thrown(h, new ItemStack(item), by);
            FirstWell.offer(h.getLevel(), h.absolutePos(WELL), e);
            if (!e.isAlive()) taken++;
            else e.discard();
        }
        return taken;
    }

    @GameTest(template = "empty5", batch = "first_table")
    public static void dragonScalesBringFragmentsOrTrinketsAndAWellTakesOnlySoManyADay(GameTestHelper h) {
        WellHeartBlockEntity heart = well(h);
        @SuppressWarnings("removal")
        var p = h.makeMockServerPlayerInLevel();
        int cap = FirstConfig.scalesPerDay();
        int taken = offer(h, ModItems.DRAGON_SCALE.get(), cap + 3, p);
        h.assertTrue(taken == cap, "the well took " + taken + " scales, its cap is " + cap);
        int fragments = count(h, ModFirst.ARCHITECTURAL_FRAGMENT.get()), trinkets = count(h, ModFirst.FIRST_TRINKET.get());
        h.assertTrue(fragments + trinkets >= 1 && fragments + trinkets <= cap, "scales brought " + fragments + " fragments and " + trinkets + " trinkets");
        h.assertTrue(gifts(h, ModFirst.FIRST_LIQUID.get()).isEmpty(), "a scale brought First Liquid");
        // A day later the well takes scales again.
        h.assertTrue(heart.takeScale(h.getLevel().getGameTime() + 24000), "the scale count never resets");
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    /**
     * Economy pass (2026-12-20): a Hoard Crystal can be steeped from any XP, and a cluster grown from XP in a fed Drift
     * field, so a well takes only so many a day; the rest float back. Without the cap an XP farm poured out First
     * Liquid without limit, round the Bottle o' Enchanting's cooldown.
     */
    @GameTest(template = "empty5", batch = "first_table")
    public static void aWellDrinksOnlySoManyHoardCrystalsAndClustersADay(GameTestHelper h) {
        WellHeartBlockEntity heart = well(h);
        @SuppressWarnings("removal")
        var p = h.makeMockServerPlayerInLevel();
        int hoardCap = FirstConfig.hoardsPerDay(), clusterCap = FirstConfig.clustersPerDay();
        int hoards = offer(h, ModHoard.HOARD_CRYSTAL_ITEM.get(), hoardCap + 3, p);
        h.assertTrue(hoards == hoardCap, "the well took " + hoards + " Hoard Crystals, its cap is " + hoardCap);
        int clusters = offer(h, ModShelf.SHELF_CRYSTAL_CLUSTER.get().asItem(), clusterCap + 3, p);
        h.assertTrue(clusters == clusterCap, "the well took " + clusters + " clusters, its cap is " + clusterCap);
        int liquid = count(h, ModFirst.FIRST_LIQUID.get()), sealed = count(h, ModFirst.SEALED_FIRST_LIQUID.get());
        h.assertTrue(liquid + sealed * 3 <= hoardCap * 3, "capped Hoard Crystals still brought " + liquid + " First Liquid and " + sealed + " sealed");
        long tomorrow = h.getLevel().getGameTime() + 24000;
        h.assertTrue(heart.takeHoard(tomorrow) && heart.takeCluster(tomorrow), "the daily count never resets");
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "first_table")
    public static void aHoardCrystalIsDrunkForFirstLiquidAndAClusterAnsweredWithLight(GameTestHelper h) {
        well(h);
        @SuppressWarnings("removal")
        var p = h.makeMockServerPlayerInLevel();
        int hoardCap = Math.min(6, FirstConfig.hoardsPerDay());
        int hoards = offer(h, ModHoard.HOARD_CRYSTAL_ITEM.get(), hoardCap, p);
        h.assertTrue(hoards == hoardCap, "the well took " + hoards + " of " + hoardCap + " Hoard Crystals");
        // One drawn on as an XP battery (Silk Touch keeps its drawn state) floats back: its XP isn't paid twice.
        ItemStack spent = new ItemStack(ModHoard.HOARD_CRYSTAL_ITEM.get());
        spent.set(net.minecraft.core.component.DataComponents.BLOCK_STATE, net.minecraft.world.item.component.BlockItemStateProperties.EMPTY
                .with(io.github.rowena151.endoverhaul.hoard.HoardCrystalBlock.DRAWN, 1));
        ItemEntity spentItem = thrown(h, spent, p);
        FirstWell.offer(h.getLevel(), h.absolutePos(WELL), spentItem);
        h.assertTrue(spentItem.isAlive(), "the well took a part-spent Hoard Crystal");
        spentItem.discard();
        int liquid = count(h, ModFirst.FIRST_LIQUID.get()), sealed = count(h, ModFirst.SEALED_FIRST_LIQUID.get());
        h.assertTrue(liquid % 3 == 0 && liquid + sealed > 0, "Hoard Crystals brought " + liquid + " First Liquid and " + sealed + " sealed");
        int clusterCap = Math.min(6, FirstConfig.clustersPerDay());
        int clusters = offer(h, ModShelf.SHELF_CRYSTAL_CLUSTER.get().asItem(), clusterCap, p);
        h.assertTrue(clusters == clusterCap, "the well took " + clusters + " of " + clusterCap + " clusters");
        int motes = count(h, ModMotes.BOTTLED_VOID_MOTE.get()), eyes = count(h, ModItems.DRIFTING_ENDER_EYE.get());
        h.assertTrue(motes + eyes > 0 && motes + eyes <= 6, "clusters brought " + motes + " motes and " + eyes + " eyes");
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    /** What the well pays nothing for it does not take: scraps, a fragment of their own stone and coral all float back whole. */
    @GameTest(template = "empty5", batch = "first_table")
    public static void whatTheWellHasNoAnswerForFloatsBackWhole(GameTestHelper h) {
        WellHeartBlockEntity heart = well(h);
        @SuppressWarnings("removal")
        var p = h.makeMockServerPlayerInLevel();
        for (Item i : List.of(ModMaterials.WYRM_SCALE.get(), ModFirst.ARCHITECTURAL_FRAGMENT.get(), Items.DIRT,
                io.github.rowena151.endoverhaul.registry.ModCoral.BLEACHED_DOMAIN_CORAL_ITEM.get(), io.github.rowena151.endoverhaul.registry.ModCoral.DOMAIN_CORAL_ITEM.get())) {
            ItemEntity e = thrown(h, new ItemStack(i, 2), p);
            FirstWell.offer(h.getLevel(), h.absolutePos(WELL), e);
            h.assertTrue(e.isAlive() && e.getItem().getCount() == 2 && FirstWell.isAnswered(e), i + " was taken for nothing");
            e.discard();
        }
        h.assertTrue(heart.regard(p.getUUID(), h.getLevel().getGameTime()) == io.github.rowena151.endoverhaul.first.Regard.Tier.STRANGER, "what floated back counted as a gift");
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "first_table")
    public static void theFirstTurnToAHornAndToNotesAndAJukebox(GameTestHelper h) {
        WellHeartBlockEntity heart = well(h);
        var level = h.getLevel();
        TheFirst f = heart.first(level).get(0);
        BlockPos at = h.absolutePos(new BlockPos(4, 1, 4)), nb = h.absolutePos(new BlockPos(0, 1, 4));
        h.assertTrue(WellListening.hornHeard(level, at, "minecraft:dream_goat_horn") == heart, "the well did not hear the horn");
        h.assertTrue(f.listeningNow(), "the First did not stop to listen");
        // Out of range: no well hears it. Straight up, out of reach: sideways, another test's well in the grid may hear it.
        h.assertTrue(WellListening.hornHeard(level, at.offset(0, FirstConfig.musicRange() + 40, 0), "minecraft:dream_goat_horn") == null, "a far horn was heard");
        // Another, who has heard nothing yet.
        TheFirst g = h.spawn(ModFirst.THE_FIRST.get(), new BlockPos(1, 1, 0));
        g.setNoAi(true);
        g.setPersistenceRequired();
        heart.adopt(g);
        // The real game event, as a note block playing sends it.
        level.setBlockAndUpdate(nb, Blocks.NOTE_BLOCK.defaultBlockState().setValue(NoteBlock.NOTE, 7));
        level.gameEvent(GameEvent.NOTE_BLOCK_PLAY, nb, GameEvent.Context.of(level.getBlockState(nb)));
        h.assertTrue(g.listeningNow(), "the First did not hear a note");
        h.assertTrue(WellListening.jukeboxHeard(level, nb) == heart, "the well did not hear a jukebox");
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "first_table", timeoutTicks = 60)
    public static void anAberrantLaidToRestEarnsTheirRegard(GameTestHelper h) {
        WellHeartBlockEntity heart = well(h);
        var level = h.getLevel();
        var a = h.spawn(ModAberrant.ABERRANT.get(), new BlockPos(3, 1, 0));
        a.setNoAi(true);
        a.setPersistenceRequired();
        @SuppressWarnings("removal")
        var p = h.makeMockServerPlayerInLevel();
        long now = level.getGameTime();
        Set<WellHeartBlockEntity> credited = WellListening.laidToRest(level, a, p);
        h.assertTrue(credited.contains(heart), "the First's well was not credited");
        h.assertTrue(heart.regard(p.getUUID(), now) == io.github.rowena151.endoverhaul.first.Regard.Tier.KNOWN, "it earned no regard");
        // The real death, through the event, by someone else.
        @SuppressWarnings("removal")
        var q = h.makeMockServerPlayerInLevel();
        a.hurt(level.damageSources().playerAttack(q), 10000);
        h.assertTrue(a.isDeadOrDying(), "the Aberrant did not die");
        h.assertTrue(heart.regard(q.getUUID(), level.getGameTime()) == io.github.rowena151.endoverhaul.first.Regard.Tier.KNOWN, "a player's kill earned no regard");
        h.getLevel().getServer().getPlayerList().remove(q);
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "first_table")
    public static void theFirstMendAWornRiftGatePlacedBesideTheirWell(GameTestHelper h) {
        WellHeartBlockEntity heart = well(h);
        var level = h.getLevel();
        var server = level.getServer();
        UUID id = UUID.randomUUID();
        BlockPos far = h.absolutePos(new BlockPos(0, 1, 4)).offset(4000, 0, 0), gate = h.absolutePos(new BlockPos(4, 1, 4));
        // A Tether placed three times: two moves of wear.
        RiftRegistry.edit(server, n -> {
            RiftNetwork.Loose t = n.create(id, RiftRegistry.place(level, far));
            n.place(t, RiftRegistry.place(level, gate.above(3)));
            n.place(n.mine(id, 1).value(), RiftRegistry.place(level, gate.above(2)));
            n.place(n.mine(id, 1).value(), RiftRegistry.place(level, gate));
            return null;
        });
        RiftGates.setHalf(level, gate, id, 1, 2, false);
        int cracks = level.getBlockState(gate).getValue(RiftGateBlock.CRACKS);
        h.assertTrue(RiftRegistry.network(server).pair(id).orElseThrow().half(1).moves() == 2, "the gate is not worn");
        h.assertTrue(heart.mendNow(level) >= 1, "nothing was mended");
        h.assertTrue(RiftRegistry.network(server).pair(id).orElseThrow().half(1).moves() == 1, "the gate lost no wear");
        h.assertTrue(level.getBlockState(gate).getValue(RiftGateBlock.CRACKS) == RiftNetwork.crackStage(1, EndOverhaulConfig.riftMoveLimit())
                && RiftNetwork.crackStage(1, EndOverhaulConfig.riftMoveLimit()) <= cracks, "the cracks do not show the mending");
        // With no First at the well, the passive mending waits.
        heart.first(level).forEach(f -> f.discard());
        h.assertTrue(heart.mendGates(level) == 0, "a well with no First mended a gate");
        h.setBlock(new BlockPos(4, 1, 4), Blocks.AIR);
        RiftRegistry.edit(server, n -> {
            n.forget(id, 1);
            n.forget(id, 0);
            return null;
        });
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "first_table")
    public static void aPeeledGivesItsConfiguredXp(GameTestHelper h) {
        var peeled = h.spawn(ModPeeled.PEELED.get(), new BlockPos(2, 1, 2));
        peeled.setNoAi(true);
        @SuppressWarnings("removal")
        var p = h.makeMockServerPlayerInLevel();
        int xp = peeled.getExperienceReward(h.getLevel(), p);
        h.assertTrue(xp == FirstConfig.peeledXp(), "a Peeled gave " + xp + " XP, config says " + FirstConfig.peeledXp());
        peeled.discard();
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    /** An Eye of Ender leaves its pearl and a Bottle o' Enchanting its glass, whatever else rises (Rowen, 2026-12-28): never nothing back. */
    @GameTest(template = "empty5", batch = "first_table")
    public static void anEyeLeavesItsPearlAndABottleItsGlass(GameTestHelper h) {
        well(h);
        @SuppressWarnings("removal")
        var p = h.makeMockServerPlayerInLevel();
        int eyes = offer(h, Items.ENDER_EYE, 30, p);
        h.assertTrue(eyes == 30, "the well took " + eyes + " of 30 eyes");
        h.assertTrue(count(h, Items.ENDER_PEARL) == 30, "30 eyes left " + count(h, Items.ENDER_PEARL) + " pearls");
        int bottles = offer(h, Items.EXPERIENCE_BOTTLE, 10, p); // it rests after one brought First Liquid, so not all may be taken
        h.assertTrue(bottles >= 1 && count(h, Items.GLASS_BOTTLE) == bottles, bottles + " bottles left " + count(h, Items.GLASS_BOTTLE) + " glass ones");
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }
}
