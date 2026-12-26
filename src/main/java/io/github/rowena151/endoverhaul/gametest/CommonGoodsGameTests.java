package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.VoidTendrilBlock;
import io.github.rowena151.endoverhaul.config.CommonGoodsConfig;
import io.github.rowena151.endoverhaul.crawler.ChorusCrawler;
import io.github.rowena151.endoverhaul.crawler.ChorusHiveBlockEntity;
import io.github.rowena151.endoverhaul.crawler.Tending;
import io.github.rowena151.endoverhaul.prey.DustCakeBlock;
import io.github.rowena151.endoverhaul.prey.Scutter;
import io.github.rowena151.endoverhaul.enhance.GearKind;
import io.github.rowena151.endoverhaul.registry.ModWaterKin;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import io.github.rowena151.endoverhaul.registry.ModKeeperCompanions;
import io.github.rowena151.endoverhaul.registry.ModElderWyrms;
import io.github.rowena151.endoverhaul.registry.ModDrifters;
import io.github.rowena151.endoverhaul.registry.ModCaves;
import io.github.rowena151.endoverhaul.registry.ModCrawlers;
import io.github.rowena151.endoverhaul.registry.ModFoods;
import io.github.rowena151.endoverhaul.registry.ModPrey;
import io.github.rowena151.endoverhaul.registry.ModVaulters;
import io.github.rowena151.endoverhaul.registry.ModWorldgen;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The End's common goods put to use (docs/12, "Common goods"; Rowen 2026-12-23): husks, tendrils, Moth Dust, the Dust Cake and the dishes. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class CommonGoodsGameTests {
    private static final BlockPos TOP = new BlockPos(2, 4, 2);

    private static Block tendril() {
        return ModWorldgen.VOID_TENDRIL.get();
    }

    private static ItemEntity drop(GameTestHelper h, BlockPos at, ItemStack stack) {
        Vec3 p = h.absoluteVec(at.getCenter());
        ItemEntity e = new ItemEntity(h.getLevel(), p.x, p.y - 0.3, p.z, stack, 0, 0, 0);
        h.getLevel().addFreshEntity(e);
        return e;
    }

    private static Player holding(GameTestHelper h, ItemStack stack) {
        Player p = h.makeMockPlayer(GameType.SURVIVAL);
        p.setItemInHand(InteractionHand.MAIN_HAND, stack);
        return p;
    }

    private static boolean use(GameTestHelper h, Player p, BlockPos rel) {
        BlockPos abs = h.absolutePos(rel);
        return h.getBlockState(rel).useItemOn(p.getMainHandItem(), h.getLevel(), p, InteractionHand.MAIN_HAND, new BlockHitResult(abs.getCenter(), Direction.NORTH, abs, false)).consumesAction();
    }

    /** A strand of {@code n} tendrils under {@code holder}, placed where a player would. */
    private static void strand(GameTestHelper h, Block holder, int n) {
        h.setBlock(TOP, holder);
        for (int i = 1; i <= n; i++) h.setBlock(TOP.below(i), tendril());
        for (int i = 1; i <= n; i++) h.assertTrue(h.getBlockState(TOP.below(i)).is(tendril()), "tendril " + i + " does not hang under " + holder);
    }

    @GameTest(template = "empty5", timeoutTicks = 200)
    public static void aTendrilLiftsItemsIntoTheChestItHangsFrom(GameTestHelper h) {
        strand(h, Blocks.CHEST, 3);
        ItemEntity e = drop(h, TOP.below(3), new ItemStack(Items.ENDER_PEARL, 7));
        h.runAfterDelay(10, () -> h.assertTrue(e.isAlive() && e.getY() > h.absolutePos(TOP.below(3)).getY() + 0.4, "it had not begun to climb: " + e.position()));
        h.succeedWhen(() -> {
            BaseContainerBlockEntity c = h.getBlockEntity(TOP);
            h.assertTrue(c.countItem(Items.ENDER_PEARL) == 7 && !e.isAlive(), "in the chest " + c.countItem(Items.ENDER_PEARL) + ", item at " + e.position());
        });
    }

    @GameTest(template = "empty5", timeoutTicks = 300)
    public static void aFullContainerHoldsTheItemUnderItUntilThereIsRoom(GameTestHelper h) {
        strand(h, Blocks.HOPPER, 2);
        h.setBlock(TOP, Blocks.HOPPER.defaultBlockState().setValue(net.minecraft.world.level.block.HopperBlock.ENABLED, false));
        h.setBlock(TOP.above(), Blocks.REDSTONE_BLOCK); // keeps the hopper from emptying
        BaseContainerBlockEntity c = h.getBlockEntity(TOP);
        for (int i = 0; i < c.getContainerSize(); i++) c.setItem(i, new ItemStack(Items.STONE, 64));
        ItemEntity e = drop(h, TOP.below(2), new ItemStack(Items.ENDER_PEARL, 3));
        h.runAfterDelay(80, () -> {
            h.assertTrue(e.isAlive() && e.getItem().getCount() == 3 && h.absolutePos(TOP).getY() - e.getBoundingBox().maxY < 0.2, "it does not wait under the hopper: " + h.relativeVec(e.position()));
            c.setItem(0, ItemStack.EMPTY);
            h.succeedWhen(() -> h.assertTrue(c.countItem(Items.ENDER_PEARL) == 3 && !e.isAlive(), "the hopper has " + c.countItem(Items.ENDER_PEARL)));
        });
    }

    @GameTest(template = "empty5", timeoutTicks = 200)
    public static void aSignalMakesATendrilLetGo(GameTestHelper h) {
        strand(h, Blocks.BARREL, 3);
        h.setBlock(TOP.below(4), Blocks.STONE); // what it lets go lies under it
        BlockPos lever = TOP.below(1).east();
        h.setBlock(lever, Blocks.REDSTONE_BLOCK);
        h.assertTrue(h.getBlockState(TOP.below(1)).getValue(VoidTendrilBlock.POWERED), "the tendril beside the signal is not limp");
        h.assertFalse(h.getBlockState(TOP.below(3)).getValue(VoidTendrilBlock.POWERED), "the signal ran down the strand");
        ItemEntity e = drop(h, TOP.below(3), new ItemStack(Items.ENDER_PEARL));
        h.runAfterDelay(60, () -> {
            h.assertTrue(e.isAlive() && e.getY() < h.absolutePos(TOP.below(3)).getY() + 0.5, "it climbed past a limp tendril");
            h.setBlock(lever, Blocks.AIR);
            h.succeedWhen(() -> h.assertTrue(((BaseContainerBlockEntity) h.getBlockEntity(TOP)).countItem(Items.ENDER_PEARL) == 1, "nothing in the barrel once the signal went; item at " + h.relativeVec(e.position()) + " alive " + e.isAlive() + ", " + h.getBlockState(TOP.below(1)) + e.getItem()));
        });
    }

    @GameTest(template = "empty5", timeoutTicks = 100)
    public static void aStrandUnderStoneCarriesNothingAndFallsWithItsChest(GameTestHelper h) {
        strand(h, Blocks.END_STONE, 3);
        ItemEntity e = drop(h, TOP.below(3), new ItemStack(Items.ENDER_PEARL));
        h.runAfterDelay(40, () -> {
            h.assertTrue(e.isAlive() && e.getY() < h.absolutePos(TOP.below(3)).getY() + 0.5, "a strand with no container lifted an item");
            e.discard();
            h.setBlock(TOP, Blocks.CHEST);
            h.assertTrue(h.getBlockState(TOP.below()).is(tendril()), "it fell when a chest took the stone's place");
            h.setBlock(TOP, Blocks.AIR);
            h.assertBlockPresent(Blocks.AIR, TOP.below());
            h.succeed();
        });
    }

    @GameTest(template = "empty5")
    public static void moreTendrilsLetAStrandDown(GameTestHelper h) {
        strand(h, Blocks.END_STONE, 1);
        Player p = holding(h, new ItemStack(ModWorldgen.VOID_TENDRIL_ITEM.get(), 5));
        h.assertTrue(use(h, p, TOP.below(1)) && h.getBlockState(TOP.below(2)).is(tendril()), "a tendril used on one did not let it down");
        h.setBlock(TOP.below(3), Blocks.WATER);
        use(h, p, TOP.below(1));
        h.assertTrue(h.getBlockState(TOP.below(3)).is(tendril()) && h.getBlockState(TOP.below(3)).getValue(VoidTendrilBlock.WATERLOGGED), "it did not go down into the water");
        h.assertTrue(p.getMainHandItem().getCount() == 3, "it used " + (5 - p.getMainHandItem().getCount()));
        h.setBlock(TOP.below(4), Blocks.STONE);
        use(h, p, TOP.below(1));
        h.assertTrue(p.getMainHandItem().getCount() == 3, "it was used up against stone");
        h.succeed();
    }

    // ---- husks

    @GameTest(template = "empty5")
    public static void aHuskIsFuelAndCompost(GameTestHelper h) {
        ItemStack husk = new ItemStack(ModVaulters.VAULTER_HUSK.get());
        h.assertTrue(husk.getBurnTime(RecipeType.SMELTING) == CommonGoodsConfig.huskBurnTicks(), "it burns " + husk.getBurnTime(RecipeType.SMELTING));
        h.assertTrue(ComposterBlock.getValue(husk) > 0, "it does not compost");
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void aScutterEatsAHuskForAShorterMeal(GameTestHelper h) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 1, z), Blocks.END_STONE);
        Scutter s = h.spawn(ModPrey.SCUTTER.get(), new BlockPos(2, 2, 2));
        Player p = holding(h, new ItemStack(ModVaulters.VAULTER_HUSK.get(), 4));
        h.assertTrue(s.mobInteract(p, InteractionHand.MAIN_HAND).consumesAction() && p.getMainHandItem().getCount() == 3, "it took no husk");
        h.assertTrue(s.digsLeft() == CommonGoodsConfig.huskScutterDigs() && s.fedTicks() == CommonGoodsConfig.huskScutterFedTicks(), "fed " + s.fedTicks() + ", finds " + s.digsLeft());
        h.assertFalse(s.isInLove(), "a husk made it breed");
        h.assertFalse(s.mobInteract(p, InteractionHand.MAIN_HAND).consumesAction(), "it ate another with a find left");
        s.dig(h.getLevel(), true);
        h.assertFalse(s.hungryForFinds(), "its meal never ran out");
        h.assertTrue(s.mobInteract(p, InteractionHand.MAIN_HAND).consumesAction(), "it would not eat again");
        h.succeed();
    }

    /** With somebody home, one Crawler comes out, eats the husk by the hive and turns a block of its plant, long before it is due. */
    @GameTest(template = "empty27", batch = "commongoods_hive", timeoutTicks = 700)
    public static void aHiveCrawlerComesOutEatsAHuskAndWeavesAtOnce(GameTestHelper h) {
        for (int x = 0; x < 12; x++) for (int z = 0; z < 12; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.END_STONE);
        BlockPos at = new BlockPos(5, 1, 5), plant = new BlockPos(8, 1, 5);
        h.setBlock(at, ModCrawlers.CHORUS_HIVE.get());
        h.setBlock(plant, Blocks.CHORUS_PLANT.defaultBlockState().setValue(net.minecraft.world.level.block.ChorusPlantBlock.DOWN, true).setValue(net.minecraft.world.level.block.ChorusPlantBlock.UP, true));
        h.setBlock(plant.above(), Blocks.CHORUS_FLOWER.defaultBlockState().setValue(net.minecraft.world.level.block.ChorusFlowerBlock.AGE, 5));
        ChorusHiveBlockEntity hive = h.getBlockEntity(at);
        Player p = holding(h, new ItemStack(ModVaulters.VAULTER_HUSK.get(), 4));
        use(h, p, at);
        h.assertTrue(p.getMainHandItem().getCount() == 4, "an empty hive took a husk");
        hive.storeNew(0);
        use(h, p, at);
        List<ChorusCrawler> out = h.getEntities(ModCrawlers.CHORUS_CRAWLER.get());
        h.assertTrue(p.getMainHandItem().getCount() == 3 && hive.occupants() == 0 && out.size() == 1 && out.getFirst().hasHusk(), "nobody came out for the husk: " + out);
        ChorusCrawler c = out.getFirst();
        use(h, p, at);
        h.assertTrue(p.getMainHandItem().getCount() == 3, "it took a second husk while the first is eaten");
        boolean[] chewed = {false};
        h.onEachTick(() -> chewed[0] |= c.hasHusk() && c.isFeeding());
        h.succeedWhen(() -> {
            h.assertTrue(chewed[0] && !c.hasHusk(), "it did not chew the husk up; holds " + c.cut());
            h.assertTrue(!Tending.isPlain(h.getBlockState(plant)) && Tending.isChorus(h.getBlockState(plant)), "nothing woven yet, " + h.getBlockState(plant));
            h.assertTrue(hive.weaveSpeed() == 1, "the husk still counts after its weave");
        });
    }

    // ---- Moth Dust and the Dust Cake

    @GameTest(template = "empty5")
    public static void mothDustIsBoneMeal(GameTestHelper h) {
        BlockPos crop = new BlockPos(1, 2, 1);
        h.setBlock(crop.below(), Blocks.FARMLAND);
        h.setBlock(crop, Blocks.WHEAT);
        Player p = holding(h, new ItemStack(ModPrey.MOTH_DUST.get(), 2));
        BlockPos abs = h.absolutePos(crop);
        var ctx = new net.minecraft.world.item.context.UseOnContext(h.getLevel(), p, InteractionHand.MAIN_HAND, p.getMainHandItem(), new BlockHitResult(abs.getCenter(), Direction.UP, abs, false));
        h.assertTrue(p.getMainHandItem().useOn(ctx).consumesAction() && p.getMainHandItem().getCount() == 1 && h.getBlockState(crop).getValue(CropBlock.AGE) > 0, "dust did nothing for wheat");
        // And out of a dispenser, on wheat and on a chorus flower.
        for (Block plant : new Block[] {Blocks.WHEAT, Blocks.CHORUS_FLOWER}) {
            BlockPos disp = new BlockPos(2, 2, 3), front = disp.east();
            h.setBlock(front.below(), plant == Blocks.WHEAT ? Blocks.FARMLAND : Blocks.END_STONE);
            h.setBlock(front, plant);
            h.setBlock(disp, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.EAST));
            DispenserBlockEntity d = h.getBlockEntity(disp);
            d.setItem(0, new ItemStack(ModPrey.MOTH_DUST.get(), 3));
            h.getBlockState(disp).tick(h.getLevel(), h.absolutePos(disp), h.getLevel().random);
            h.assertTrue(d.getItem(0).getCount() == 2 && h.getBlockState(front) != plant.defaultBlockState(), "a dispenser's dust: " + d.getItem(0) + " left, " + h.getBlockState(front));
            h.setBlock(disp, Blocks.AIR);
            h.setBlock(front, Blocks.AIR);
        }
        h.killAllEntitiesOfClass(ItemEntity.class);
        h.succeed();
    }

    /** As vanilla's fish buckets do; the drop is what an unknown item does. */
    @GameTest(template = "empty5")
    public static void dispensersPourOurBuckets(GameTestHelper h) {
        BlockPos disp = new BlockPos(1, 2, 2), front = disp.east();
        h.setBlock(disp, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.EAST));
        DispenserBlockEntity d = h.getBlockEntity(disp);
        List<net.minecraft.world.item.BucketItem> all = new java.util.ArrayList<>(List.of(ModDrifters.VOID_TEARS_BUCKET.get(), ModDrifters.VOID_DRIFTER_BUCKET.get()));
        ModWaterKin.BUCKETS.forEach(b -> all.add(b.get()));
        for (var bucket : all) {
            d.setItem(0, new ItemStack(bucket));
            h.getBlockState(disp).tick(h.getLevel(), h.absolutePos(disp), h.getLevel().random);
            h.assertTrue(d.getItem(0).is(Items.BUCKET), bucket + " left " + d.getItem(0));
            h.assertTrue(h.getLevel().getFluidState(h.absolutePos(front)).is(bucket.content), bucket + " poured " + h.getBlockState(front));
            var mobs = h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, new net.minecraft.world.phys.AABB(h.absolutePos(front)).inflate(1));
            int out = mobs.size();
            h.assertTrue(out == (bucket == ModDrifters.VOID_TEARS_BUCKET.get() ? 0 : 1), bucket + " let out " + mobs);
            mobs.forEach(net.minecraft.world.entity.Entity::discard);
            h.setBlock(front, Blocks.AIR);
        }
        h.succeed();
    }

    /** What vanilla's tags say of their like: Bane of Arthropods bites our spiders, and a bait on a stick takes Unbreaking and Mending. */
    @GameTest(template = "empty5")
    public static void enchantmentsKnowOurSpidersAndBaits(GameTestHelper h) {
        for (var t : List.of(ModCaves.SEAM_CRAWLER, ModCrawlers.CHORUS_CRAWLER, ModUnder.CHIME_CRAWLER, ModKeeperCompanions.CHAINBOUND_CRAWLER))
            h.assertTrue(t.get().is(net.minecraft.tags.EntityTypeTags.SENSITIVE_TO_BANE_OF_ARTHROPODS), t.getId() + " is no spider to Bane of Arthropods");
        var mending = h.getLevel().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT).getHolderOrThrow(net.minecraft.world.item.enchantment.Enchantments.MENDING);
        for (var i : List.of(ModDrifters.CHORUS_FRUIT_ON_A_STICK, ModElderWyrms.BREATHBLOOM_ON_A_STICK)) {
            h.assertTrue(new ItemStack(i.get()).supportsEnchantment(mending), i.getId() + " takes no Mending");
            h.assertTrue(GearKind.of(new ItemStack(i.get())) == null, i.getId() + " is enhanced like a weapon");
        }
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void aDustCakeGrowsWhatIsBelowUntilItIsGone(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos cake = new BlockPos(2, 4, 2);
        DustCakeBlock block = ModPrey.DUST_CAKE.get();
        h.setBlock(cake, block);
        h.setBlock(new BlockPos(1, 1, 1), Blocks.GRASS_BLOCK);
        h.setBlock(new BlockPos(1, 2, 1), Blocks.SHORT_GRASS);
        h.assertFalse(block.sift(h.getBlockState(cake), level, h.absolutePos(cake), level.random), "it wasted a layer on grass");
        List<BlockPos> field = List.of(new BlockPos(2, 2, 2), new BlockPos(3, 2, 2), new BlockPos(2, 2, 3), new BlockPos(3, 2, 3));
        for (BlockPos f : field) {
            h.setBlock(f.below(), Blocks.FARMLAND);
            h.setBlock(f, Blocks.WHEAT);
        }
        h.setBlock(cake.above(), Blocks.REDSTONE_BLOCK);
        h.assertFalse(block.sift(h.getBlockState(cake), level, h.absolutePos(cake), level.random), "it sifted under a signal");
        h.setBlock(cake.above(), Blocks.AIR);
        h.assertTrue(block.sift(h.getBlockState(cake), level, h.absolutePos(cake), level.random), "it did not sift over wheat");
        h.assertTrue(h.getBlockState(cake).getValue(DustCakeBlock.LAYERS) == DustCakeBlock.MOST - 1, "it lost no layer");
        h.assertTrue(field.stream().filter(f -> h.getBlockState(f).getValue(CropBlock.AGE) > 0).count() == Math.min(4, CommonGoodsConfig.cakePlants()), "wrong number of plants grew");
        // A roof over the field keeps the dust off it.
        h.setBlock(cake, block);
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 3, z), Blocks.STONE);
        h.assertFalse(block.sift(h.getBlockState(cake), level, h.absolutePos(cake), level.random), "dust went through a roof");
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 3, z), Blocks.AIR);
        for (int i = 0; i < 200 && h.getBlockState(cake).is(block); i++) {
            for (BlockPos f : field) h.setBlock(f, Blocks.WHEAT);
            block.sift(h.getBlockState(cake), level, h.absolutePos(cake), level.random);
        }
        h.assertBlockPresent(Blocks.AIR, cake);
        // Broken: itself when whole, else a dust a layer.
        for (int n = 1; n <= DustCakeBlock.MOST; n++) {
            var drops = Block.getDrops(block.defaultBlockState().setValue(DustCakeBlock.LAYERS, n), level, h.absolutePos(cake), null);
            Item want = n == DustCakeBlock.MOST ? ModPrey.DUST_CAKE_ITEM.get() : ModPrey.MOTH_DUST.get();
            h.assertTrue(drops.size() == 1 && drops.getFirst().is(want) && drops.getFirst().getCount() == (n == DustCakeBlock.MOST ? 1 : n), n + " layers dropped " + drops);
        }
        h.succeed();
    }

    // ---- dishes

    @GameTest(template = "empty5")
    public static void eachMeatMakesADishWithAnEffect(GameTestHelper h) {
        Map<Item, Holder<MobEffect>> gives = Map.of(ModFoods.SHELLMEAT_SKEWER.get(), MobEffects.DIG_SPEED, ModFoods.CLAW_BOIL.get(), MobEffects.DAMAGE_RESISTANCE,
                ModFoods.SKYFIN_ROLL.get(), MobEffects.SLOW_FALLING, ModFoods.VOIDFISH_SOUP.get(), MobEffects.WATER_BREATHING, ModFoods.SMOKED_FILLET.get(), MobEffects.MOVEMENT_SPEED);
        gives.forEach((dish, effect) -> {
            Player p = h.makeMockPlayer(GameType.SURVIVAL);
            ItemStack left = new ItemStack(dish).finishUsingItem(h.getLevel(), p);
            h.assertTrue(p.hasEffect(effect), dish + " did not give " + effect);
            boolean bowl = dish == ModFoods.CLAW_BOIL.get() || dish == ModFoods.VOIDFISH_SOUP.get();
            h.assertTrue(left.is(bowl ? Items.BOWL : dish == ModFoods.SHELLMEAT_SKEWER.get() ? Items.STICK : Items.AIR), dish + " left " + left);
        });
        crafts(h, ModFoods.SHELLMEAT_SKEWER.get(), Items.STICK, ModFoods.COOKED_SHELLMEAT.get(), ModFoods.COOKED_SHELLMEAT.get());
        crafts(h, ModFoods.CLAW_BOIL.get(), Items.BOWL, ModFoods.COOKED_KNUCKLEBONE_CLAW.get(), item("duskcap"));
        crafts(h, ModFoods.SKYFIN_ROLL.get(), ModFoods.COOKED_SKYFIN.get(), Items.POPPED_CHORUS_FRUIT);
        crafts(h, ModFoods.VOIDFISH_SOUP.get(), Items.BOWL, ModFoods.COOKED_VOIDFISH.get(), item("tendril_pods"));
        crafts(h, ModFoods.SMOKED_FILLET.get(), item("cooked_drifter_fillet"), item("driftberries"));
        Item dust = ModPrey.MOTH_DUST.get();
        crafts(h, ModPrey.DUST_CAKE_ITEM.get(), dust, dust, dust, dust, dust, dust, dust, dust, dust);
        h.succeed();
    }

    /** With Farmer's Delight (-PwithFD): each dish in the Cooking Pot, its Rope from tendrils, its compost from husks. */
    @GameTest(template = "empty5")
    public static void farmersDelightTakesTheCommonGoods(GameTestHelper h) {
        boolean fd = net.neoforged.fml.ModList.get().isLoaded("farmersdelight");
        for (String r : List.of("shellmeat_skewer", "claw_boil", "skyfin_roll", "voidfish_soup", "smoked_fillet", "rope_from_void_tendrils", "organic_compost_from_vaulter_husks", "organic_compost_with_moth_dust"))
            h.assertTrue(h.getLevel().getRecipeManager().byKey(EndOverhaul.id("compat/farmersdelight/" + r)).isPresent() == fd, r + " with FD=" + fd);
        h.succeed();
    }

    private static Item item(String id) {
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.get(EndOverhaul.id(id));
    }

    private static void crafts(GameTestHelper h, Item out, Item... in) {
        List<ItemStack> grid = new java.util.ArrayList<>();
        for (Item i : in) grid.add(new ItemStack(i));
        while (grid.size() < 9) grid.add(ItemStack.EMPTY);
        CraftingInput input = CraftingInput.of(3, 3, grid);
        var made = h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, h.getLevel()).map(r -> r.value().assemble(input, h.getLevel().registryAccess()));
        h.assertTrue(made.isPresent() && made.get().is(out), List.of(in) + " make " + made);
    }
}
