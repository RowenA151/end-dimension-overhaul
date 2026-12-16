package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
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

    @GameTest(template = "empty5", batch = "crawler_tend")
    public static void aCrawlerSettlesTendedChorusOutsideADomain(GameTestHelper h) {
        floor(h);
        chorus(h);
        ChorusCrawler c = crawler(h, new BlockPos(1, 1, 2));
        try {
            for (int i = 0; i < EndOverhaulConfig.crawlerFeedsToStabilise(); i++) c.feed(h.getLevel(), h.absolutePos(ROOT.above()));
            BlockState root = h.getBlockState(ROOT);
            h.assertTrue(root.is(ModChorus.STABILISED_CHORUS_PLANT.get()) && root.getValue(StabilisedChorusPlantBlock.TENDED),
                    "the root was not settled into tended Stabilised Chorus: " + root);
            // The rest of the plant still stands on its settled root.
            h.assertBlockPresent(Blocks.CHORUS_PLANT, ROOT.above());
            h.assertBlockPresent(Blocks.CHORUS_FLOWER, ROOT.above(2));
            // Another round settles the next block up.
            for (int i = 0; i < EndOverhaulConfig.crawlerFeedsToStabilise(); i++) c.feed(h.getLevel(), h.absolutePos(ROOT.above()));
            h.assertBlockPresent(ModChorus.STABILISED_CHORUS_PLANT.get(), ROOT.above());
            // A tended stem drops plain fruit, never Stabilised.
            for (int i = 0; i < 40; i++)
                for (ItemStack s : Block.getDrops(root, h.getLevel(), h.absolutePos(ROOT), null))
                    h.assertFalse(s.is(ModItems.STABILISED_CHORUS_FRUIT.get()), "a tended stem dropped Stabilised Chorus Fruit");
            h.assertTrue(c.load() > 0, "feeding did not fill the Crawler");
            // The third round settles the flower: ripe, tended, and it drops a plain Chorus Flower, never a Stabilised one.
            for (int i = 0; i < EndOverhaulConfig.crawlerFeedsToStabilise(); i++) c.feed(h.getLevel(), h.absolutePos(ROOT.above()));
            BlockState flower = h.getBlockState(ROOT.above(2));
            h.assertTrue(flower.is(ModChorus.STABILISED_CHORUS_FLOWER.get()) && flower.getValue(StabilisedChorusFlowerBlock.TENDED),
                    "the flower was not settled into a tended Stabilised flower: " + flower);
            Player breaker = h.makeMockPlayer(GameType.SURVIVAL);
            List<ItemStack> drops = Block.getDrops(flower, h.getLevel(), h.absolutePos(ROOT.above(2)), null, breaker, ItemStack.EMPTY);
            h.assertTrue(drops.size() == 1 && drops.get(0).is(Items.CHORUS_FLOWER), "a tended flower dropped " + drops);
        } finally {
            untend(h);
        }
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "crawler_domain")
    public static void insideADomainTheCrawlerLeavesChorusPlain(GameTestHelper h) {
        BlockPos heart = h.absolutePos(new BlockPos(2, 0, 2));
        HeartRegistry.get(h.getLevel().getServer()).add(h.getLevel().dimension().location().toString(), heart);
        try {
            floor(h);
            chorus(h);
            ChorusCrawler c = crawler(h, new BlockPos(1, 1, 2));
            for (int i = 0; i < EndOverhaulConfig.crawlerFeedsToStabilise() * 2; i++) c.feed(h.getLevel(), h.absolutePos(ROOT.above()));
            h.assertBlockPresent(Blocks.CHORUS_PLANT, ROOT);
            h.assertBlockPresent(Blocks.CHORUS_PLANT, ROOT.above());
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
        c.fillUp(true);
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
        hive.deposit(false);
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
        c.fillUp(false);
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
        for (int i = 0; i < EndOverhaulConfig.crawlerFillLevels(); i++) hive.deposit(true);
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
        full.fillUp(true);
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
        nest.deposit(true);
        nest.deposit(true);
        nest.deposit(false);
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
        hive.deposit(true);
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
