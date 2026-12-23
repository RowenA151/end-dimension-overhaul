package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.chorus.ChargedChorus;
import io.github.rowena151.endoverhaul.chorus.ChorusHarvest;
import io.github.rowena151.endoverhaul.chorus.ChorusType;
import io.github.rowena151.endoverhaul.chorus.StabilisedChorusFlowerBlock;
import io.github.rowena151.endoverhaul.chorus.StabilisedChorusPlantBlock;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.crawler.ChorusCrawler;
import io.github.rowena151.endoverhaul.crawler.ChorusHiveBlock;
import io.github.rowena151.endoverhaul.crawler.ChorusHiveBlockEntity;
import io.github.rowena151.endoverhaul.domain.HeartRegistry;
import io.github.rowena151.endoverhaul.registry.ModChorus;
import io.github.rowena151.endoverhaul.registry.ModChorusWood;
import io.github.rowena151.endoverhaul.registry.ModCrawlers;
import io.github.rowena151.endoverhaul.registry.ModItems;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class CrawlerGameTests {
    private static final BlockPos ROOT = new BlockPos(2, 1, 2);

    /** End Stone floor (the template's floor is air). */
    private static void floor(GameTestHelper h) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.END_STONE);
    }

    private static ChorusCrawler crawler(GameTestHelper h, BlockPos at) {
        ChorusCrawler c = h.spawn(ModCrawlers.CHORUS_CRAWLER.get(), at);
        c.setPersistenceRequired();
        return c;
    }

    /** A plain chorus plant: two stems on End Stone and a ripe flower on top (ripe, so feeds don't grow it). */
    private static void chorus(GameTestHelper h) {
        h.setBlock(ROOT, Blocks.CHORUS_PLANT.defaultBlockState());
        h.setBlock(ROOT.above(), Blocks.CHORUS_PLANT.defaultBlockState());
        h.setBlock(ROOT.above(2), Blocks.CHORUS_FLOWER.defaultBlockState().setValue(net.minecraft.world.level.block.ChorusFlowerBlock.AGE, 5));
        for (BlockPos p : new BlockPos[] {ROOT, ROOT.above()}) {
            BlockPos abs = h.absolutePos(p);
            h.getLevel().setBlock(abs, net.minecraft.world.level.block.ChorusPlantBlock.getStateWithConnections(h.getLevel(), abs, Blocks.CHORUS_PLANT.defaultBlockState()), 2);
        }
    }

    /** Forget the test's tending, so a later test here doesn't find its chunk tended. */
    private static void untend(GameTestHelper h) {
        h.getLevel().getChunkAt(h.absolutePos(ROOT)).setData(ModCrawlers.TENDED.get(), 0L);
    }

    /** A crafted hive is a skep (stepped in, a crown on top) and doesn't hide its neighbours' faces; a wild nest is a full block. */
    @GameTest(template = "empty5", batch = "crawler_shape")
    public static void aCraftedHiveIsASkepAndAWildNestAFullBlock(GameTestHelper h) {
        h.setBlock(ROOT, ModCrawlers.CHORUS_HIVE.get());
        h.setBlock(ROOT.east(2), ModCrawlers.CHORUS_NEST.get());
        var level = h.getLevel();
        BlockPos hive = h.absolutePos(ROOT), nest = h.absolutePos(ROOT.east(2));
        var hs = level.getBlockState(hive).getShape(level, hive);
        h.assertTrue(!net.minecraft.world.level.block.Block.isShapeFullBlock(hs), "the hive is not a full cube");
        h.assertTrue(Math.abs(hs.max(Direction.Axis.Y) - 1.0) < 1e-6 && Math.abs(hs.min(Direction.Axis.X)) < 1e-6, "foot full width, crown at the top");
        h.assertTrue(!level.getBlockState(hive).canOcclude(), "the hive does not cull its neighbours' faces");
        h.assertTrue(net.minecraft.world.level.block.Block.isShapeFullBlock(level.getBlockState(nest).getShape(level, nest)), "a wild nest stays a full block");
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "crawler_tend")
    public static void aWildCrawlerNeverStabilisesChorus(GameTestHelper h) {
        floor(h);
        chorus(h);
        ChorusCrawler c = crawler(h, new BlockPos(1, 1, 2));
        try {
            for (int i = 0; i < EndOverhaulConfig.crawlerFeedsToWeave() * 3; i++) c.feed(h.getLevel(), h.absolutePos(ROOT.above()));
            h.assertBlockPresent(Blocks.CHORUS_PLANT, ROOT);
            h.assertBlockPresent(Blocks.CHORUS_PLANT, ROOT.above());
            h.assertBlockPresent(Blocks.CHORUS_FLOWER, ROOT.above(2));
            h.assertTrue(c.load() > 0, "feeding did not fill the Crawler");
            // A wild Crawler works plain chorus only: not Stabilised, never unstable.
            h.assertFalse(c.canFeedOn(ModChorus.STABILISED_CHORUS_PLANT.get().defaultBlockState()), "a wild Crawler feeds on Stabilised Chorus");
            h.assertFalse(c.canFeedOn(ModChorus.UNSTABLE_CHORUS_PLANT.get().defaultBlockState()), "a wild Crawler feeds on unstable chorus");
        } finally {
            untend(h);
        }
        h.succeed();
    }

    /** T11: a crafted hive's Crawlers weave the plant it tends, lowest block first, and the weave's progress is kept. */
    @GameTest(template = "empty5", batch = "crawler_weave")
    public static void aHiveCrawlerWeavesItsHivesPlantAndProgressIsKept(GameTestHelper h) {
        floor(h);
        chorus(h);
        BlockPos hivePos = new BlockPos(4, 1, 4);
        h.setBlock(hivePos, ModCrawlers.CHORUS_HIVE.get());
        ChorusHiveBlockEntity hive = (ChorusHiveBlockEntity) h.getBlockEntity(hivePos);
        hive.tend(h.absolutePos(ROOT));
        h.setBlock(new BlockPos(0, 1, 2), ModChorus.STABILISED_CHORUS_FLOWER.get()); // so it seeds stable
        ChorusCrawler a = crawler(h, new BlockPos(1, 1, 2)), b = crawler(h, new BlockPos(3, 1, 2));
        a.setHive(h.absolutePos(hivePos), true);
        b.setHive(h.absolutePos(hivePos), true);
        try {
            h.assertTrue(h.absolutePos(ROOT).equals(hive.tendedRoot(h.getLevel())), "the hive does not tend the plant beside it");
            h.assertFalse(hive.weaveDue(), "a weave is due before any feed");
            for (int i = 0; i < EndOverhaulConfig.crawlerFeedsToWeave(); i++) a.feed(h.getLevel(), h.absolutePos(ROOT.above()));
            h.assertBlockPresent(Blocks.CHORUS_PLANT, ROOT); // feeding alone settles nothing
            h.assertTrue(hive.weaveDue(), "the hive's feeds did not make a weave due");
            BlockPos target = hive.weaveTarget(h.getLevel());
            h.assertTrue(h.absolutePos(ROOT).equals(target), "the weave does not start at the root: " + target);
            // One Crawler weaves at a time.
            h.assertTrue(hive.claimWeave(h.getLevel(), a.getId()) && !hive.claimWeave(h.getLevel(), b.getId()), "two Crawlers claimed one weave");
            hive.releaseWeave(a.getId());
            h.assertTrue(hive.claimWeave(h.getLevel(), b.getId()), "a released weave could not be taken up");
            hive.releaseWeave(b.getId());
            int need = EndOverhaulConfig.crawlerWeaveTicks();
            for (int i = 0; i < need / 2; i++) h.assertFalse(a.weaveTick(h.getLevel(), hive, target), "the weave finished early");
            // Interrupted: the other Crawler carries on from where the first stopped.
            h.assertTrue(hive.weaveProgress(target) == need / 2, "the weave's progress was not kept: " + hive.weaveProgress(target));
            boolean done = false;
            for (int i = 0; i < need && !done; i++) done = b.weaveTick(h.getLevel(), hive, target);
            h.assertTrue(done && hive.weaveProgress(target) == 0, "the second Crawler did not finish the weave");
            BlockState root = h.getBlockState(ROOT);
            h.assertTrue(root.is(ModChorus.STABILISED_CHORUS_PLANT.get()) && root.getValue(StabilisedChorusPlantBlock.TENDED),
                    "the root was not woven into tended Stabilised Chorus: " + root);
            h.assertBlockPresent(Blocks.CHORUS_PLANT, ROOT.above());
            h.assertFalse(hive.weaveDue(), "the feed count did not start over");
            // A tended stem drops plain fruit, never Stabilised.
            for (int i = 0; i < 40; i++)
                for (ItemStack s : Block.getDrops(root, h.getLevel(), h.absolutePos(ROOT), null))
                    h.assertFalse(s.is(ModItems.STABILISED_CHORUS_FRUIT.get()), "a tended stem dropped Stabilised Chorus Fruit");
            // A hive Crawler also feeds on the Stabilised block now.
            h.assertTrue(a.canFeedOn(root), "a hive Crawler won't feed on Stabilised Chorus");
        } finally {
            untend(h);
        }
        h.succeed();
    }

    /** Feeds and weaves until the hive has nothing due, {@code times} weaves at most. */
    private static void weave(GameTestHelper h, ChorusHiveBlockEntity hive, ChorusCrawler c, int times) {
        for (int n = 0; n < times; n++) {
            BlockPos target = hive.weaveTarget(h.getLevel());
            if (target == null) return;
            boolean done = false;
            for (int i = 0; i <= EndOverhaulConfig.crawlerWeaveTicks() && !done; i++) done = c.weaveTick(h.getLevel(), hive, target);
            h.assertTrue(done, "a weave on " + h.getLevel().getBlockState(target) + " did not finish");
        }
    }

    /** Rowen, 2026-12-23: a hive seeds its plain plant with the type growing nearest it, and once it is turned charges its bud. */
    private static void seedsAndCharges(GameTestHelper h, ChorusType type, Item charged) {
        floor(h);
        chorus(h);
        BlockPos hivePos = new BlockPos(4, 1, 4), other = new BlockPos(0, 1, 2), bud = ROOT.above(2);
        h.setBlock(hivePos, ModCrawlers.CHORUS_HIVE.get());
        ChorusHiveBlockEntity hive = (ChorusHiveBlockEntity) h.getBlockEntity(hivePos);
        hive.tend(h.absolutePos(ROOT));
        h.setBlock(other, type.flower());
        ChorusCrawler c = crawler(h, new BlockPos(1, 1, 1));
        c.dropGoals();
        c.setHive(h.absolutePos(hivePos), true);
        try {
            weave(h, hive, c, 1);
            h.assertBlockPresent(type.plant(), ROOT);
            h.assertBlockPresent(Blocks.CHORUS_PLANT, ROOT.above());
            // The seed is settled: the plant that gave it may go.
            h.setBlock(other, Blocks.AIR);
            weave(h, hive, c, 2);
            h.assertBlockPresent(type.plant(), ROOT.above());
            h.assertTrue(h.getBlockState(bud).is(type.flower()) && ChorusHarvest.ripe(h.getBlockState(bud)) && !ChargedChorus.charged(h.getBlockState(bud)),
                    "the flower did not turn into a ripe, uncharged one: " + h.getBlockState(bud));
            // Still tended, and fed on: more feeds make the next weave due, which charges the bud.
            h.assertTrue(h.absolutePos(ROOT).equals(hive.tendedRoot(h.getLevel())) && c.canFeedOn(h.getBlockState(ROOT)), "the turned plant is no longer tended");
            for (int i = 0; i < EndOverhaulConfig.crawlerFeedsToWeave(); i++) c.feed(h.getLevel(), h.absolutePos(ROOT.above()));
            h.assertTrue(hive.weaveDue() && h.absolutePos(bud).equals(hive.weaveTarget(h.getLevel())), "the ripe bud is not next");
            h.assertTrue(c.loadType() == type, "its load counts as " + c.loadType());
            weave(h, hive, c, 1);
            BlockState glowing = h.getBlockState(bud);
            h.assertTrue(ChargedChorus.charged(glowing), "the bud was not charged: " + glowing);
            h.assertTrue(hive.weaveTarget(h.getLevel()) == null, "a charged bud is charged again");
            h.assertTrue(ChorusHarvest.harvest(h.getLevel(), h.absolutePos(bud), glowing, Direction.UP), "the charged bud could not be picked");
            h.assertTrue(count(h, charged) >= EndOverhaulConfig.harvestFruitMin(), "no charged fruit popped");
            h.assertFalse(ChargedChorus.charged(h.getBlockState(bud)) || ChorusHarvest.ripe(h.getBlockState(bud)), "picked, the bud is still charged or ripe");
        } finally {
            items(h).forEach(ItemEntity::discard);
            untend(h);
        }
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "crawler_seed_stable")
    public static void aHiveSeedsAPlantStableAndChargesItsBud(GameTestHelper h) {
        seedsAndCharges(h, ChorusType.STABLE, ModChorus.CHARGED_STABILISED_CHORUS_FRUIT.get());
    }

    @GameTest(template = "empty5", batch = "crawler_seed_unstable")
    public static void aHiveSeedsAPlantUnstableAndChargesItsBud(GameTestHelper h) {
        seedsAndCharges(h, ChorusType.UNSTABLE, ModChorus.CHARGED_UNSTABLE_CHORUS_FRUIT.get());
    }

    /** Left to itself, a Crawler whose hive is due a weave climbs to the ripe bud and charges it. */
    @GameTest(template = "empty5", batch = "crawler_charge_alone", timeoutTicks = 1600)
    public static void aCrawlerClimbsToTheBudAndChargesItByItself(GameTestHelper h) {
        TestChunks.force(h, 2);
        floor(h);
        BlockPos hivePos = new BlockPos(4, 1, 4), bud = ROOT.above(2);
        h.setBlock(ROOT, ChorusType.UNSTABLE.plant());
        h.setBlock(ROOT.above(), ChorusType.UNSTABLE.plant());
        h.setBlock(bud, ChorusType.UNSTABLE.flower().defaultBlockState().setValue(net.minecraft.world.level.block.ChorusFlowerBlock.AGE, 5));
        h.setBlock(hivePos, ModCrawlers.CHORUS_HIVE.get());
        ChorusHiveBlockEntity hive = (ChorusHiveBlockEntity) h.getBlockEntity(hivePos);
        for (int i = 0; i < EndOverhaulConfig.crawlerFeedsToWeave(); i++) hive.countFeed();
        ChorusCrawler c = crawler(h, new BlockPos(1, 1, 1));
        c.setHive(h.absolutePos(hivePos), true);
        h.succeedWhen(() -> {
            h.assertTrue(ChargedChorus.charged(h.getBlockState(bud)), "the bud is not charged: " + h.getBlockState(bud));
            c.discard();
            untend(h);
        });
    }

    /** A plant on Chorus Pith stands as its hive turns it, and a flower planted beside a hive takes the hive's type, not always stable. */
    @GameTest(template = "empty5", batch = "crawler_seed_pith")
    public static void aHiveSeedsAFlowerPlantedOnPith(GameTestHelper h) {
        floor(h);
        BlockPos hivePos = new BlockPos(4, 1, 4);
        h.setBlock(ROOT, io.github.rowena151.endoverhaul.registry.ModChorusWood.CHORUS_PITH.get());
        h.setBlock(ROOT.above(), Blocks.CHORUS_PLANT);
        h.setBlock(ROOT.above(2), Blocks.CHORUS_PLANT);
        h.setBlock(new BlockPos(0, 1, 2), ModChorus.UNSTABLE_CHORUS_FLOWER.get());
        h.setBlock(hivePos, ModCrawlers.CHORUS_HIVE.get());
        ChorusHiveBlockEntity hive = (ChorusHiveBlockEntity) h.getBlockEntity(hivePos);
        ChorusCrawler c = crawler(h, new BlockPos(1, 1, 2));
        c.setHive(h.absolutePos(hivePos), true);
        BlockPos planted = new BlockPos(2, 1, 0);
        h.setBlock(planted, Blocks.CHORUS_FLOWER);
        hive.tend(h.absolutePos(ROOT.above()));
        for (int i = 0; i < EndOverhaulConfig.crawlerFeedsToWeave(); i++) c.feed(h.getLevel(), h.absolutePos(planted));
        h.assertFalse(h.getBlockState(planted).is(ModChorus.STABILISED_CHORUS_FLOWER.get()), "feeding alone turned the planted flower stable");
        weave(h, hive, c, 1);
        h.runAfterDelay(5, () -> {
            try {
                h.assertBlockPresent(ModChorus.UNSTABLE_CHORUS_PLANT.get(), ROOT.above());
                h.assertBlockPresent(Blocks.CHORUS_PLANT, ROOT.above(2));
            } finally {
                c.discard();
                untend(h);
            }
            h.succeed();
        });
    }

    /** With no special chorus near, a hive settles on one type and keeps it, through a save too. */
    @GameTest(template = "empty5", batch = "crawler_seed_alone")
    public static void aHiveWithNothingToCarryOverSettlesOnOneType(GameTestHelper h) {
        floor(h);
        chorus(h);
        BlockPos hivePos = new BlockPos(4, 1, 4);
        h.setBlock(hivePos, ModCrawlers.CHORUS_HIVE.get());
        ChorusHiveBlockEntity hive = (ChorusHiveBlockEntity) h.getBlockEntity(hivePos);
        hive.tend(h.absolutePos(ROOT));
        var level = h.getLevel();
        List<BlockPos> plant = io.github.rowena151.endoverhaul.crawler.Tending.plant(level, h.absolutePos(ROOT), 512);
        ChorusType first = hive.seed(level, plant);
        h.assertTrue(first != ChorusType.PLAIN, "no type was settled");
        for (int i = 0; i < 20; i++) h.assertTrue(hive.seed(level, plant) == first, "the type changed");
        ChorusHiveBlockEntity again = new ChorusHiveBlockEntity(hive.getBlockPos(), hive.getBlockState());
        again.loadWithComponents(hive.saveWithoutMetadata(level.registryAccess()), level.registryAccess());
        for (int i = 0; i < 20; i++) h.assertTrue(again.seed(level, plant) == first, "the type was not saved");
        h.succeed();
    }

    /** A charged fruit takes half the time and leaves no cooldown; the ordinary one keeps both. */
    @GameTest(template = "empty5", batch = "charged_fruit")
    public static void chargedFruitIsEatenInHalfTheTimeWithNoCooldown(GameTestHelper h) {
        floor(h);
        Player p = h.makeMockPlayer(GameType.SURVIVAL);
        p.moveTo(net.minecraft.world.phys.Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(2, 1, 2))));
        Item[][] pairs = {{ModItems.STABILISED_CHORUS_FRUIT.get(), ModChorus.CHARGED_STABILISED_CHORUS_FRUIT.get()},
                {ModChorus.UNSTABLE_CHORUS_FRUIT.get(), ModChorus.CHARGED_UNSTABLE_CHORUS_FRUIT.get()}};
        for (Item[] pair : pairs) {
            ItemStack plain = new ItemStack(pair[0], 2), charged = new ItemStack(pair[1], 2);
            h.assertTrue(charged.getUseDuration(p) * 2 == plain.getUseDuration(p), pair[1] + " takes " + charged.getUseDuration(p) + " ticks, the ordinary one " + plain.getUseDuration(p));
            charged.finishUsingItem(h.getLevel(), p);
            plain.finishUsingItem(h.getLevel(), p);
            h.assertTrue(charged.getCount() == 1 && !p.getCooldowns().isOnCooldown(pair[1]), pair[1] + " left a cooldown or was not eaten");
            h.assertTrue(p.getCooldowns().isOnCooldown(pair[0]), pair[0] + " lost its cooldown");
        }
        h.assertTrue(p.hasEffect(ModChorus.UNSTABLE), "charged unstable fruit left nobody Unstable");
        h.succeed();
    }

    /** T11: a hive weaves only its own plant, and never turns special chorus back. */
    @GameTest(template = "empty5", batch = "crawler_weave_unstable")
    public static void aHiveNeverTurnsUnstableChorusOrAnotherPlant(GameTestHelper h) {
        floor(h);
        BlockPos hivePos = new BlockPos(4, 1, 4), unstable = new BlockPos(4, 1, 2), own = new BlockPos(2, 1, 0), other = new BlockPos(0, 1, 0);
        h.setBlock(hivePos, ModCrawlers.CHORUS_HIVE.get());
        ChorusHiveBlockEntity hive = (ChorusHiveBlockEntity) h.getBlockEntity(hivePos);
        h.setBlock(unstable, ModChorus.UNSTABLE_CHORUS_PLANT.get().defaultBlockState());
        h.setBlock(other, Blocks.CHORUS_PLANT.defaultBlockState());
        h.setBlock(other.above(), Blocks.CHORUS_PLANT.defaultBlockState());
        h.setBlock(own, Blocks.CHORUS_PLANT.defaultBlockState());
        ChorusCrawler c = crawler(h, new BlockPos(2, 1, 2));
        c.setHive(h.absolutePos(hivePos), true);
        try {
            h.assertTrue(h.absolutePos(unstable).equals(hive.tendedRoot(h.getLevel())), "the hive does not tend the unstable plant nearest it");
            hive.tend(h.absolutePos(own));
            for (int i = 0; i < EndOverhaulConfig.crawlerFeedsToWeave(); i++) c.feed(h.getLevel(), h.absolutePos(other.above()));
            h.assertTrue(h.absolutePos(own).equals(hive.weaveTarget(h.getLevel())), "the weave is not on the hive's own plant");
            weave(h, hive, c, 1);
            h.assertBlockPresent(ModChorus.UNSTABLE_CHORUS_PLANT.get(), own);
            h.assertBlockPresent(Blocks.CHORUS_PLANT, other);
            // Even asked directly, a weave won't touch a turned stem.
            h.assertFalse(hive.weave(h.getLevel(), h.absolutePos(unstable), 100000), "a weave took unstable chorus");
            h.assertBlockPresent(ModChorus.UNSTABLE_CHORUS_PLANT.get(), unstable);
        } finally {
            untend(h);
        }
        h.succeed();
    }

    /** T11: a short way on open ground it walks; it doesn't phase. */
    @GameTest(template = "empty5", batch = "crawler_walk", timeoutTicks = 160)
    public static void aCrawlerWalksAShortWayInsteadOfPhasing(GameTestHelper h) {
        // The pathfinder reads only chunks loaded in full: wait for the arena's, or a first path judged before they are
        // ready finds no way and the Crawler phases (a CI flake).
        TestChunks.force(h, 2);
        floor(h);
        ChorusCrawler c = crawler(h, new BlockPos(0, 1, 0));
        // Its own goals would steer it too (a random stroll, or a mock player's chorus fruit from a test near by tempting
        // it): led away and back for crawler.stuckTicks without beating its best distance, it phases. Only moveToward here.
        c.dropGoals();
        net.minecraft.world.phys.Vec3 to = net.minecraft.world.phys.Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(3, 1, 3)));
        h.onEachTick(() -> c.moveToward(h.getLevel(), to));
        h.succeedWhen(() -> {
            h.assertTrue(c.hops() == 0, "it phased " + c.hops() + " times for a walk of four blocks");
            h.assertTrue(c.position().distanceTo(to) < 1.2, "it has not walked there yet");
        });
    }

    /** Up a chorus stem it goes on foot: it walks to the stem, climbs it steadily with a grip on it, and clings there to chew. */
    @GameTest(template = "empty5", batch = "crawler_climb", timeoutTicks = 300)
    public static void aCrawlerClimbsAStemAndClingsToItToChew(GameTestHelper h) {
        TestChunks.force(h, 2);
        floor(h);
        for (int y = 1; y <= 4; y++) h.setBlock(new BlockPos(2, y, 2), Blocks.CHORUS_PLANT.defaultBlockState().setValue(net.minecraft.world.level.block.ChorusPlantBlock.DOWN, true));
        ChorusCrawler c = crawler(h, new BlockPos(0, 1, 0));
        c.dropGoals();
        BlockPos spot = h.absolutePos(new BlockPos(1, 4, 2));
        net.minecraft.world.phys.Vec3 to = net.minecraft.world.phys.Vec3.atBottomCenterOf(spot);
        double[] last = {c.getY()};
        h.onEachTick(() -> {
            c.moveToward(h.getLevel(), to);
            h.assertTrue(c.clinging() || c.onGround() || c.getY() < h.absolutePos(new BlockPos(0, 1, 0)).getY() + 0.6, "it left the ground without a grip on the stem, at " + c.position());
            h.assertTrue(!c.clinging() || c.getY() >= last[0] - 0.01, "it slipped down the stem");
            last[0] = c.getY();
        });
        h.succeedWhen(() -> {
            h.assertTrue(c.hops() == 0, "it phased " + c.hops() + " times up a stem it can climb");
            h.assertTrue(Math.abs(c.getY() - to.y) < 0.1 && c.blockPosition().equals(spot), "it has not climbed there yet: " + c.position());
            h.assertTrue(c.stalkSide() == net.minecraft.core.Direction.EAST, "it does not face the stem: " + c.stalkSide());
        });
    }

    /** A chorus stem four high at (2, 2) and a Crawler with no goals of its own that climbs to its top on the west side. */
    private static ChorusCrawler climber(GameTestHelper h, java.util.function.BooleanSupplier climbing) {
        TestChunks.force(h, 2);
        floor(h);
        for (int y = 1; y <= 4; y++) h.setBlock(new BlockPos(2, y, 2), Blocks.CHORUS_PLANT.defaultBlockState());
        ChorusCrawler c = crawler(h, new BlockPos(1, 1, 2));
        c.dropGoals();
        net.minecraft.world.phys.Vec3 to = net.minecraft.world.phys.Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(1, 4, 2)));
        h.onEachTick(() -> {
            if (climbing.getAsBoolean()) c.moveToward(h.getLevel(), to);
        });
        return c;
    }

    private static boolean atTop(GameTestHelper h, ChorusCrawler c) {
        return c.clinging() && c.getY() > h.absolutePos(new BlockPos(1, 4, 2)).getY() - 0.1;
    }

    /** Resting on a stem with nothing to do (a full one without a hive, a nymph), it climbs down in the end. */
    @GameTest(template = "empty5", batch = "crawler_rest", timeoutTicks = 800)
    public static void aCrawlerWithNothingToDoClimbsDownAgain(GameTestHelper h) {
        boolean[] up = {false};
        ChorusCrawler c = climber(h, () -> !up[0]);
        double[] last = {0};
        h.onEachTick(() -> {
            if (atTop(h, c)) up[0] = true;
            h.assertTrue(!up[0] || last[0] - c.getY() < 0.3, "it dropped off instead of climbing down");
            last[0] = c.getY();
        });
        h.succeedWhen(() -> h.assertTrue(up[0] && !c.clinging() && c.onGround(), "it still hangs there, at " + c.position()));
    }

    /** A lead pulls it off the stem. */
    @GameTest(template = "empty5", batch = "crawler_lead", timeoutTicks = 200)
    public static void aLeadPullsACrawlerOffItsStem(GameTestHelper h) {
        boolean[] up = {false};
        ChorusCrawler c = climber(h, () -> !up[0]);
        var holder = h.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.PIG, new BlockPos(0, 1, 0));
        h.onEachTick(() -> {
            if (!up[0] && atTop(h, c)) {
                up[0] = true;
                c.setLeashedTo(holder, true);
            }
        });
        h.succeedWhen(() -> h.assertTrue(up[0] && !c.clinging() && c.onGround(), "it still clings on the lead, at " + c.position()));
    }

    /** A spot further than the gap but in a Pinstone field: it can't phase there, so it climbs down and walks. */
    @GameTest(template = "empty5", batch = "crawler_pinned_spot", timeoutTicks = 400)
    public static void aClingingCrawlerClimbsDownForASpotItCannotPhaseTo(GameTestHelper h) {
        boolean[] up = {false};
        ChorusCrawler c = climber(h, () -> !up[0]);
        var level = h.getLevel();
        BlockPos spot = h.absolutePos(new BlockPos(4, 1, 4));
        net.minecraft.world.phys.Vec3 to = net.minecraft.world.phys.Vec3.atBottomCenterOf(spot);
        // Far enough off that its field holds the spot and not the stem's top.
        BlockPos pin = spot.east(EndOverhaulConfig.pinstoneRadius() - 1);
        var before = level.getBlockState(pin);
        level.setBlock(pin, io.github.rowena151.endoverhaul.registry.ModPinstone.PINSTONE.get().defaultBlockState(), 3);
        h.onEachTick(() -> {
            if (!up[0] && atTop(h, c)) {
                up[0] = true;
                h.assertTrue(io.github.rowena151.endoverhaul.pinstone.Pinstone.pinned(level, to), "the spot is not in the field");
                h.assertFalse(io.github.rowena151.endoverhaul.pinstone.Pinstone.pinned(c), "the stem's top is in the field");
            }
            if (up[0]) c.moveToward(level, to);
        });
        h.succeedWhen(() -> {
            h.assertTrue(up[0] && c.onGround() && c.position().distanceTo(to) < 1.5, "it has not come down to the spot: " + c.position());
            level.setBlock(pin, before, 3);
        });
    }

    /** A spot a step away from where it clings: it climbs down and walks, since the gap is not wide enough to phase. */
    @GameTest(template = "empty5", batch = "crawler_near_spot", timeoutTicks = 400)
    public static void aClingingCrawlerDoesNotPhaseOverANarrowGap(GameTestHelper h) {
        boolean[] up = {false};
        ChorusCrawler c = climber(h, () -> !up[0]);
        net.minecraft.world.phys.Vec3 to = net.minecraft.world.phys.Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(2, 4, 3)));
        h.onEachTick(() -> {
            if (atTop(h, c)) up[0] = true;
            if (up[0]) c.moveToward(h.getLevel(), to);
        });
        h.succeedWhen(() -> {
            h.assertTrue(c.hops() == 0, "it phased " + c.hops() + " times to a spot a step away");
            h.assertTrue(up[0] && c.clinging() && c.position().distanceTo(to) < 0.5, "it is not there yet: " + c.position());
        });
    }

    /**
     * T22c: stuck at a gap no wider than crawler.teleportGap on its own level (here a wall it cannot pass), the Crawler
     * makes no headway for well past crawler.stuckTicks and still does not phase.
     */
    @GameTest(template = "empty5", batch = "crawler_gap", timeoutTicks = 200)
    public static void aCrawlerStuckAtANarrowGapDoesNotPhaseOverIt(GameTestHelper h) {
        floor(h);
        var level = h.getLevel();
        // Penned in one block, a lid over it (it climbs): it can make no headway toward a spot on its level two blocks off.
        java.util.List<BlockPos> pen = new java.util.ArrayList<>(java.util.List.of(new BlockPos(-1, 1, 2), new BlockPos(1, 1, 2), new BlockPos(0, 1, 1), new BlockPos(0, 1, 3)));
        for (int x = -1; x <= 1; x++) for (int z = 1; z <= 3; z++) pen.add(new BlockPos(x, 2, z));
        for (BlockPos q : pen) level.setBlock(h.absolutePos(q), Blocks.BARRIER.defaultBlockState(), 2);
        ChorusCrawler c = crawler(h, new BlockPos(0, 1, 2));
        // Two blocks off past the pen's wall: within the gap wherever it stands in its pen.
        net.minecraft.world.phys.Vec3 to = net.minecraft.world.phys.Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(2, 1, 2)));
        h.assertTrue(c.position().distanceTo(to) + 0.5 <= EndOverhaulConfig.crawlerTeleportGap(), "the spot is further than the gap");
        // Held still on its feet (no AI: it neither wanders nor clings to the pen), so it makes no headway at all.
        c.setNoAi(true);
        h.onEachTick(() -> {
            c.setOnGround(true);
            c.moveToward(level, to);
        });
        h.runAfterDelay(EndOverhaulConfig.crawlerStuckTicks() + 60, () -> {
            h.assertTrue(c.hops() == 0, "it phased " + c.hops() + " times over a gap of " + EndOverhaulConfig.crawlerTeleportGap() + " or less");
            for (BlockPos q : pen) level.setBlock(h.absolutePos(q), Blocks.AIR.defaultBlockState(), 2);
            c.discard();
            h.succeed();
        });
    }

    @GameTest(template = "empty5", batch = "crawler_domain")
    public static void insideADomainAHiveSeedsItsPlantToo(GameTestHelper h) {
        BlockPos heart = h.absolutePos(new BlockPos(2, 0, 2));
        HeartRegistry.get(h.getLevel().getServer()).add(h.getLevel().dimension().location().toString(), heart);
        try {
            floor(h);
            chorus(h);
            BlockPos hivePos = new BlockPos(4, 1, 4);
            h.setBlock(hivePos, ModCrawlers.CHORUS_HIVE.get());
            ChorusHiveBlockEntity hive = (ChorusHiveBlockEntity) h.getBlockEntity(hivePos);
            ChorusCrawler c = crawler(h, new BlockPos(1, 1, 2));
            c.setHive(h.absolutePos(hivePos), true);
            for (int i = 0; i < EndOverhaulConfig.crawlerFeedsToWeave() * 2; i++) c.feed(h.getLevel(), h.absolutePos(ROOT.above()));
            h.assertTrue(hive.weaveDue() && h.absolutePos(ROOT).equals(hive.weaveTarget(h.getLevel())), "a hive in stable space has nothing to weave");
            weave(h, hive, c, 1);
            h.assertBlockNotPresent(Blocks.CHORUS_PLANT, ROOT);
        } finally {
            HeartRegistry.get(h.getLevel().getServer()).remove(h.getLevel().dimension().location().toString(), heart);
            untend(h);
        }
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "crawler_hive", timeoutTicks = 400)
    public static void aFullCrawlerGoesHomeAndTheHiveFills(GameTestHelper h) {
        floor(h);
        BlockPos hivePos = new BlockPos(2, 1, 2);
        h.setBlock(hivePos, ModCrawlers.CHORUS_HIVE.get());
        ChorusCrawler c = crawler(h, new BlockPos(0, 1, 0));
        c.setHive(h.absolutePos(hivePos), true);
        c.fillUp(ChorusType.STABLE);
        h.succeedWhen(() -> {
            h.assertTrue(h.getBlockState(hivePos).getValue(ChorusHiveBlock.FILL) == 1, "the hive did not fill");
            ChorusHiveBlockEntity hive = (ChorusHiveBlockEntity) h.getBlockEntity(hivePos);
            h.assertTrue(hive.stableDeposits() == 1, "the deposit was not counted as Stabilised");
            h.assertTrue(hive.occupants() == 1 && !c.isAlive(), "the Crawler did not go in");
        });
    }

    /** Playtest: the nest shows how many Crawlers are home (eyes in its holes), from the block state the client gets. */
    @GameTest(template = "empty5", batch = "crawler_look")
    public static void aHiveShowsHowManyCrawlersAreHome(GameTestHelper h) {
        floor(h);
        BlockPos hivePos = new BlockPos(2, 1, 2);
        h.setBlock(hivePos, ModCrawlers.CHORUS_HIVE.get());
        ChorusHiveBlockEntity hive = (ChorusHiveBlockEntity) h.getBlockEntity(hivePos);
        h.assertTrue(h.getBlockState(hivePos).getValue(ChorusHiveBlock.CRAWLERS) == 0, "an empty hive shows Crawlers");
        hive.storeNew(0);
        hive.storeNew(0);
        h.assertTrue(h.getBlockState(hivePos).getValue(ChorusHiveBlock.CRAWLERS) == 2, "two Crawlers home, the hive shows " + h.getBlockState(hivePos));
        hive.deposit(ChorusType.PLAIN);
        h.assertTrue(h.getBlockState(hivePos).getValue(ChorusHiveBlock.CRAWLERS) == 2 && h.getBlockState(hivePos).getValue(ChorusHiveBlock.FILL) == 1,
                "a deposit lost the Crawler count: " + h.getBlockState(hivePos));
        List<ChorusCrawler> out = hive.releaseAll(false, true);
        h.assertTrue(out.size() == 2 && h.getBlockState(hivePos).getValue(ChorusHiveBlock.CRAWLERS) == 0, "let out, the hive still shows " + h.getBlockState(hivePos));
        out.forEach(ChorusCrawler::discard);
        // One set down from an item with its Crawlers inside catches up on its next tick.
        ((ChorusHiveBlockEntity) h.getBlockEntity(hivePos)).applyComponents(net.minecraft.core.component.DataComponentMap.builder()
                .set(DataComponents.BEES, List.of(new net.minecraft.world.level.block.entity.BeehiveBlockEntity.Occupant(
                        net.minecraft.world.item.component.CustomData.of(crawlerTag()), 0, 1_000_000))).build(), net.minecraft.core.component.DataComponentPatch.EMPTY);
        h.runAfterDelay(3, () -> {
            h.assertTrue(h.getBlockState(hivePos).getValue(ChorusHiveBlock.CRAWLERS) == 1, "a hive placed with a Crawler inside shows " + h.getBlockState(hivePos));
            h.succeed();
        });
    }

    private static net.minecraft.nbt.CompoundTag crawlerTag() {
        net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
        tag.putString("id", net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(ModCrawlers.CHORUS_CRAWLER.get()).toString());
        return tag;
    }

    /**
     * Playtest: a generated nest is an offshoot of a chorus stem (hung on its side by a stalk, off the ground, the plant
     * left standing), and a full Crawler still gets home to it.
     */
    @GameTest(template = "empty5", batch = "crawler_offshoot", timeoutTicks = 400)
    public static void aNestHangsOffAChorusStemAndItsCrawlersGetHome(GameTestHelper h) {
        floor(h);
        var level = h.getLevel();
        for (int y = 1; y <= 4; y++) h.setBlock(new BlockPos(1, y, 2), Blocks.CHORUS_PLANT.defaultBlockState());
        for (int y = 1; y <= 4; y++) {
            BlockPos abs = h.absolutePos(new BlockPos(1, y, 2));
            level.setBlock(abs, net.minecraft.world.level.block.ChorusPlantBlock.getStateWithConnections(level, abs, Blocks.CHORUS_PLANT.defaultBlockState()), 2);
        }
        BlockPos stem = new BlockPos(1, 3, 2), nestPos = new BlockPos(2, 3, 2);
        Direction east = h.getTestRotation().rotate(Direction.EAST);
        io.github.rowena151.endoverhaul.crawler.ChorusNestFeature.place(level, h.absolutePos(stem), east, level.random);
        BlockState nestState = h.getBlockState(nestPos);
        h.assertTrue(nestState.is(ModCrawlers.CHORUS_NEST.get()) && nestState.getValue(ChorusHiveBlock.STALK).dir() == east.getOpposite(), "the nest draws no stalk to its stem: " + nestState);
        h.assertTrue(h.getBlockState(nestPos.below()).isAir(), "the nest sits on something");
        // The plant is untouched and still stands after a block update beside it (a chorus side branch mid-stem would fall).
        h.setBlock(new BlockPos(0, 3, 2), Blocks.END_STONE);
        h.setBlock(new BlockPos(0, 3, 2), Blocks.AIR);
        for (int y = 1; y <= 4; y++) {
            BlockPos q = h.absolutePos(new BlockPos(1, y, 2));
            h.assertTrue(level.getBlockState(q).canSurvive(level, q), "the nest left the chorus stem unable to stand at y " + y);
        }
        ChorusHiveBlockEntity nest = (ChorusHiveBlockEntity) h.getBlockEntity(nestPos);
        h.assertTrue(nest.occupants() >= 1 && nestState.getValue(ChorusHiveBlock.CRAWLERS) == Math.min(3, nest.occupants()), "the generated nest shows the wrong count: " + nestState);
        nest.releaseAll(false, true).forEach(ChorusCrawler::discard);
        ChorusCrawler c = crawler(h, new BlockPos(0, 1, 0));
        c.setHive(h.absolutePos(nestPos), false);
        c.fillUp(ChorusType.PLAIN);
        h.succeedWhen(() -> {
            h.assertTrue(nest.occupants() == 1 && !c.isAlive(), "the Crawler did not get home to the hanging nest");
            h.assertTrue(h.getBlockState(nestPos).getValue(ChorusHiveBlock.CRAWLERS) == 1, "the nest does not show it home");
            // The stem gone, the nest stays put but its stalk goes.
            level.setBlock(h.absolutePos(stem), Blocks.AIR.defaultBlockState(), 3);
            h.assertTrue(h.getBlockState(nestPos).getValue(ChorusHiveBlock.STALK) == ChorusHiveBlock.Stalk.NONE, "the nest kept its stalk with the stem gone");
        });
    }

    @GameTest(template = "empty5", batch = "crawler_shear")
    public static void shearsOnAFullHiveGiveStabilisedFruitAndEmptyIt(GameTestHelper h) {
        floor(h);
        BlockPos hivePos = new BlockPos(2, 1, 2);
        h.setBlock(hivePos, ModCrawlers.CHORUS_HIVE.get());
        ChorusHiveBlockEntity hive = (ChorusHiveBlockEntity) h.getBlockEntity(hivePos);
        // An empty-ish hive doesn't take shears.
        Player p = h.makeMockPlayer(GameType.SURVIVAL);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS));
        h.useBlock(hivePos, p);
        h.assertTrue(count(h, ModItems.STABILISED_CHORUS_FRUIT.get()) + count(h, Items.CHORUS_FRUIT) == 0, "shears took fruit from an empty hive");
        for (int i = 0; i < EndOverhaulConfig.crawlerFillLevels(); i++) hive.deposit(ChorusType.STABLE);
        h.assertTrue(ChorusHiveBlock.full(h.getBlockState(hivePos)) && h.getBlockState(hivePos).getValue(ChorusHiveBlock.FULL), "the hive is not full");
        h.useBlock(hivePos, p);
        int fruit = count(h, ModItems.STABILISED_CHORUS_FRUIT.get());
        h.assertTrue(fruit >= EndOverhaulConfig.crawlerShearMin() && fruit <= EndOverhaulConfig.crawlerShearMax(), "shearing gave " + fruit + " Stabilised fruit");
        h.assertTrue(h.getBlockState(hivePos).getValue(ChorusHiveBlock.FILL) == 0, "the hive was not emptied");
        h.assertTrue(p.getMainHandItem().getDamageValue() == 1, "the shears took no wear");
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "crawler_kill")
    public static void aFullCrawlerKilledDropsItsLoad(GameTestHelper h) {
        floor(h);
        ChorusCrawler full = crawler(h, new BlockPos(1, 1, 1));
        full.fillUp(ChorusType.STABLE);
        full.kill();
        int fruit = count(h, ModItems.STABILISED_CHORUS_FRUIT.get());
        h.assertTrue(fruit >= EndOverhaulConfig.crawlerKillMin() && fruit <= EndOverhaulConfig.crawlerKillMax(), "a full Crawler dropped " + fruit + " Stabilised fruit");
        h.assertTrue(count(h, ModChorusWood.CHORUS_LITTER_ITEM.get()) >= 1, "a killed Crawler dropped no litter");
        for (ItemEntity e : items(h)) e.discard();
        ChorusCrawler empty = crawler(h, new BlockPos(3, 1, 3));
        empty.kill();
        h.assertTrue(count(h, ModItems.STABILISED_CHORUS_FRUIT.get()) + count(h, Items.CHORUS_FRUIT) == 0, "an empty Crawler dropped fruit");
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "crawler_breed", timeoutTicks = 600)
    public static void twoFedAChorusFlowerMakeANymph(GameTestHelper h) {
        floor(h);
        ChorusCrawler a = crawler(h, new BlockPos(1, 1, 1)), b = crawler(h, new BlockPos(3, 1, 3));
        Player p = h.makeMockPlayer(GameType.SURVIVAL);
        for (ChorusCrawler c : new ChorusCrawler[] {a, b}) {
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.CHORUS_FLOWER));
            c.mobInteract(p, InteractionHand.MAIN_HAND);
            h.assertTrue(c.isInLove(), "a Chorus Flower did not put a Crawler in love");
        }
        h.succeedWhen(() -> {
            List<ChorusCrawler> young = h.getLevel().getEntitiesOfClass(ChorusCrawler.class, new AABB(h.absolutePos(BlockPos.ZERO)).inflate(8), ChorusCrawler::isBaby);
            h.assertTrue(!young.isEmpty(), "no nymph yet");
            h.assertTrue(young.get(0).getAge() <= -EndOverhaulConfig.crawlerNymphTicks() + 600, "the nymph grows up too soon: " + young.get(0).getAge());
            young.forEach(y -> y.discard());
            // nymphTicks defaults to vanilla's 24000, so check the override itself: a newborn of any age is set to -nymphTicks.
            ChorusCrawler probe = crawler(h, new BlockPos(2, 1, 2));
            probe.setAge(-1);
            a.finalizeSpawnChildFromBreeding(h.getLevel(), b, probe);
            h.assertTrue(probe.getAge() == -EndOverhaulConfig.crawlerNymphTicks(), "the nymph age is not set from crawler.nymphTicks: " + probe.getAge());
            probe.discard();
        });
    }

    @GameTest(template = "empty5", batch = "crawler_support", timeoutTicks = 100)
    public static void vanillaChorusStillBreaksWithoutSupport(GameTestHelper h) {
        floor(h);
        chorus(h);
        // The support mixins widen what counts as a stem; they must not keep a plant standing on nothing.
        h.setBlock(ROOT.below(), Blocks.AIR);
        h.succeedWhen(() -> {
            h.assertBlockNotPresent(Blocks.CHORUS_PLANT, ROOT);
            h.assertBlockNotPresent(Blocks.CHORUS_PLANT, ROOT.above());
            h.assertBlockNotPresent(Blocks.CHORUS_FLOWER, ROOT.above(2));
        });
    }

    @GameTest(template = "empty5", batch = "crawler_regrow")
    public static void aNestDoesNotRegrowPastItsCrawlersOut(GameTestHelper h) {
        floor(h);
        BlockPos nestPos = new BlockPos(2, 1, 2);
        h.setBlock(nestPos, ModCrawlers.CHORUS_NEST.get());
        ChorusHiveBlockEntity nest = (ChorusHiveBlockEntity) h.getBlockEntity(nestPos);
        int min = Math.min(EndOverhaulConfig.crawlerNestMin(), EndOverhaulConfig.crawlerHiveCapacity());
        List<ChorusCrawler> out = new java.util.ArrayList<>();
        for (int i = 0; i < min; i++) {
            ChorusCrawler c = crawler(h, new BlockPos(i % 5, 1, 0));
            c.setHive(h.absolutePos(nestPos), false);
            out.add(c);
        }
        // Round after round, while its whole colony is out feeding, the nest grows none.
        long t = h.getLevel().getGameTime() + 1_000_000L, step = EndOverhaulConfig.crawlerNestRegrowTicks() + 1L;
        for (int i = 0; i < 5; i++) nest.regrow(h.getLevel(), t += step);
        h.assertTrue(nest.occupants() == 0, "the nest regrew with its colony out: " + nest.occupants());
        if (min > 0) {
            // One dies: the nest makes it up, once.
            out.remove(0).discard();
            for (int i = 0; i < 5; i++) nest.regrow(h.getLevel(), t += step);
            h.assertTrue(nest.occupants() == 1, "the nest did not make up exactly one lost Crawler: " + nest.occupants());
        }
        out.forEach(ChorusCrawler::discard);
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "crawler_silk")
    public static void silkTouchCarriesTheFillAndItsStableCount(GameTestHelper h) {
        floor(h);
        BlockPos nestPos = new BlockPos(1, 1, 1), placed = new BlockPos(3, 1, 3);
        h.setBlock(nestPos, ModCrawlers.CHORUS_NEST.get());
        ChorusHiveBlockEntity nest = (ChorusHiveBlockEntity) h.getBlockEntity(nestPos);
        nest.storeNew(0);
        nest.deposit(ChorusType.STABLE);
        nest.deposit(ChorusType.STABLE);
        nest.deposit(ChorusType.UNSTABLE);
        BlockState state = h.getBlockState(nestPos);
        ItemStack pick = new ItemStack(Items.DIAMOND_PICKAXE);
        pick.enchant(h.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.SILK_TOUCH), 1);
        Player p = h.makeMockPlayer(GameType.SURVIVAL);
        p.setItemInHand(InteractionHand.MAIN_HAND, pick);
        List<ItemStack> drops = Block.getDrops(state, h.getLevel(), h.absolutePos(nestPos), nest, p, pick);
        h.assertTrue(drops.size() == 1 && drops.get(0).is(ModCrawlers.CHORUS_NEST_ITEM.get()), "Silk Touch dropped " + drops);
        ItemStack item = drops.get(0);
        // Placed again: the fill, the Stabilised count and the Crawler come back.
        BlockState back = item.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY).apply(ModCrawlers.CHORUS_NEST.get().defaultBlockState());
        h.setBlock(placed, back);
        ChorusHiveBlockEntity again = (ChorusHiveBlockEntity) h.getBlockEntity(placed);
        again.applyComponentsFromItemStack(item);
        h.assertTrue(h.getBlockState(placed).getValue(ChorusHiveBlock.FILL) == 3, "the fill was not carried: " + h.getBlockState(placed));
        h.assertTrue(again.stableDeposits() == 2, "the Stabilised count was not carried: " + again.stableDeposits());
        h.assertTrue(again.unstableDeposits() == 1, "the unstable count was not carried: " + again.unstableDeposits());
        h.assertTrue(again.occupants() == 1, "the Crawler was not carried: " + again.occupants());
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "crawler_creative")
    public static void creativeBreakKeepsTheCrawlers(GameTestHelper h) {
        floor(h);
        BlockPos hivePos = new BlockPos(2, 1, 2);
        h.setBlock(hivePos, ModCrawlers.CHORUS_HIVE.get());
        ChorusHiveBlockEntity hive = (ChorusHiveBlockEntity) h.getBlockEntity(hivePos);
        hive.storeNew(0);
        hive.deposit(ChorusType.STABLE);
        Player p = h.makeMockPlayer(GameType.CREATIVE);
        p.getAbilities().instabuild = true;
        BlockPos abs = h.absolutePos(hivePos);
        ModCrawlers.CHORUS_HIVE.get().playerWillDestroy(h.getLevel(), abs, h.getBlockState(hivePos), p);
        List<ItemEntity> dropped = items(h).stream().filter(e -> e.getItem().is(ModCrawlers.CHORUS_HIVE_ITEM.get())).toList();
        h.assertTrue(dropped.size() == 1, "a creative break dropped " + dropped.size() + " hives");
        ItemStack item = dropped.get(0).getItem();
        h.assertTrue(item.getOrDefault(DataComponents.BEES, List.of()).size() == 1, "the dropped hive lost its Crawler");
        h.assertTrue(item.getOrDefault(ModCrawlers.STABLE_DEPOSITS.get(), 0) == 1, "the dropped hive lost its Stabilised count");
        h.assertTrue(h.getLevel().getEntitiesOfClass(ChorusCrawler.class, new AABB(abs).inflate(8)).isEmpty(), "a creative break let the Crawler out");
        dropped.forEach(ItemEntity::discard);
        h.succeed();
    }

    private static List<ItemEntity> items(GameTestHelper h) {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(BlockPos.ZERO)).inflate(8));
    }

    private static int count(GameTestHelper h, Item item) {
        int n = 0;
        for (ItemEntity e : items(h)) if (e.getItem().is(item)) n += e.getItem().getCount();
        return n;
    }
}
