package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.food.FarmersDelight;
import io.github.rowena151.endoverhaul.food.FeastBlock;
import io.github.rowena151.endoverhaul.registry.ModChorus;
import io.github.rowena151.endoverhaul.registry.ModFoods;
import io.github.rowena151.endoverhaul.registry.ModMaterials;
import io.github.rowena151.endoverhaul.registry.ModWorldgen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The End's dishes (Farmer's Delight compat): each one feeds and gives its bowl back, Comfort and Nourishment come
 * only with Farmer's Delight, the feast serves four and clears, and the stew and jelly recipes swap to the Cooking Pot.
 * Runs with and without Farmer's Delight ({@code -PwithFD}); the checks follow what is installed.
 */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class EndDishesGameTests {
    @SuppressWarnings("removal")
    private static ServerPlayer player(GameTestHelper h) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        return p;
    }

    private static void done(GameTestHelper h, ServerPlayer p) {
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    private static boolean has(ServerPlayer p, net.minecraft.resources.ResourceKey<MobEffect> key) {
        return BuiltInRegistries.MOB_EFFECT.getHolder(key).map(p::hasEffect).orElse(false);
    }

    @GameTest(template = "empty5")
    public static void dishesFeedAndGiveTheBowlBack(GameTestHelper h) {
        ServerPlayer p = player(h);
        boolean fd = FarmersDelight.loaded();
        Item[] dishes = {ModFoods.GRAZER_STEW.get(), ModFoods.DRIFTBERRY_JELLY.get(), ModFoods.SEARED_GRAZER_FLANK.get(), ModFoods.BREATH_GLAZED_GRAZER.get()};
        int[] hunger = {12, 6, 12, 14};
        for (int i = 0; i < dishes.length; i++) {
            p.getFoodData().setFoodLevel(2);
            ItemStack left = new ItemStack(dishes[i]).finishUsingItem(h.getLevel(), p);
            h.assertTrue(left.is(Items.BOWL), dishes[i] + " gave back " + left + ", not a bowl");
            h.assertTrue(p.getFoodData().getFoodLevel() == Math.min(20, 2 + hunger[i]),
                    dishes[i] + " filled to " + p.getFoodData().getFoodLevel() + ", expected " + Math.min(20, 2 + hunger[i]));
        }
        h.assertTrue(p.hasEffect(ModMaterials.FLOATING), "Driftberry Jelly gave no Floating");
        h.assertTrue(has(p, FarmersDelight.COMFORT) == fd, "Grazer Stew Comfort should be " + fd);
        h.assertTrue(has(p, FarmersDelight.NOURISHMENT) == fd, "plated Grazer Nourishment should be " + fd);
        done(h, p);
    }

    /** Duskcap Stew (audit 2026-12-17): mushroom stew's 6 hunger, Night Vision, the bowl back; a c:foods/soup. */
    @GameTest(template = "empty5")
    public static void duskcapStewFeedsAndGivesNightVision(GameTestHelper h) {
        ServerPlayer p = player(h);
        p.getFoodData().setFoodLevel(2);
        ItemStack left = new ItemStack(ModFoods.DUSKCAP_STEW.get()).finishUsingItem(h.getLevel(), p);
        h.assertTrue(left.is(Items.BOWL), "Duskcap Stew gave back " + left + ", not a bowl");
        h.assertTrue(p.getFoodData().getFoodLevel() == 8, "Duskcap Stew filled to " + p.getFoodData().getFoodLevel() + ", expected 8");
        var nv = p.getEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION);
        h.assertTrue(nv != null && nv.getDuration() == io.github.rowena151.endoverhaul.config.EndOverhaulConfig.duskcapNightVisionSeconds() * 20,
                "Duskcap Stew gave Night Vision " + nv);
        h.assertTrue(new ItemStack(ModFoods.DUSKCAP_STEW.get()).getMaxStackSize() == 1, "Duskcap Stew stacks");
        h.assertTrue(new ItemStack(ModFoods.DUSKCAP_STEW.get()).is(tag("c", "foods/soup")), "Duskcap Stew is not a c:foods/soup");
        done(h, p);
    }

    @GameTest(template = "empty5")
    public static void feastServesFourThenClears(GameTestHelper h) {
        ServerPlayer p = player(h);
        h.setBlock(new BlockPos(2, 1, 2), Blocks.STONE);
        BlockPos rel = new BlockPos(2, 2, 2);
        h.setBlock(rel, ModFoods.BREATH_GLAZED_GRAZER_BLOCK.get().defaultBlockState());
        BlockPos abs = h.absolutePos(rel);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BOWL, 5));
        for (int i = 0; i < FeastBlock.MAX_SERVINGS; i++)
            p.gameMode.useItemOn(p, p.serverLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
        h.assertBlockProperty(rel, FeastBlock.SERVINGS, 0);
        h.assertTrue(p.getInventory().countItem(ModFoods.BREATH_GLAZED_GRAZER.get()) == 4,
                "took " + p.getInventory().countItem(ModFoods.BREATH_GLAZED_GRAZER.get()) + " servings, not 4");
        h.assertTrue(p.getMainHandItem().getCount() == 1, "bowls left: " + p.getMainHandItem().getCount());
        // Eaten down: a use clears the platter and gives the bowl back.
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        p.gameMode.useItemOn(p, p.serverLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit);
        h.assertBlockNotPresent(ModFoods.BREATH_GLAZED_GRAZER_BLOCK.get(), rel);
        boolean bowl = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(abs).inflate(2)).stream().anyMatch(e -> e.getItem().is(Items.BOWL));
        h.assertTrue(bowl, "the cleared platter dropped no bowl");
        done(h, p);
    }

    @GameTest(template = "empty5")
    public static void recipesSwapToTheCookingPotAndTagsHold(GameTestHelper h) {
        var recipes = h.getLevel().getServer().getRecipeManager();
        boolean fd = FarmersDelight.loaded();
        for (String dish : new String[] {"grazer_stew", "driftberry_jelly"}) {
            h.assertTrue(recipes.byKey(EndOverhaul.id(dish)).isPresent() != fd, dish + " crafting recipe present with FD=" + fd);
            h.assertTrue(recipes.byKey(EndOverhaul.id("compat/farmersdelight/" + dish)).isPresent() == fd, dish + " cooking-pot recipe with FD=" + fd);
        }
        for (String always : new String[] {"seared_grazer_flank", "breath_glazed_grazer_block"})
            h.assertTrue(recipes.byKey(EndOverhaul.id(always)).isPresent(), always + " recipe missing");
        h.assertTrue(recipes.byKey(EndOverhaul.id("compat/farmersdelight/breathbloom")).isPresent() == fd, "breathbloom cutting with FD=" + fd);
        h.assertTrue(new ItemStack(ModFoods.GRAZER_STEW.get()).is(tag("c", "foods/soup")), "Grazer Stew is not a c:foods/soup");
        h.assertTrue(new ItemStack(ModChorus.DRIFTBERRIES.get()).is(tag("c", "foods/berry")), "Driftberries are not a c:foods/berry");
        h.assertTrue(new ItemStack(ModWorldgen.TENDRIL_PODS.get()).is(tag("c", "foods/berry")), "Tendril Pods are not a c:foods/berry");
        h.assertTrue(new ItemStack(ModMaterials.GRAZER_FLANK.get()).is(tag("c", "foods/raw_meat")), "Grazer Flank is not a c:foods/raw_meat");
        h.assertTrue(new ItemStack(ModFoods.BREATH_GLAZED_GRAZER_BLOCK_ITEM.get()).is(tag("farmersdelight", "feasts")), "the feast is not in farmersdelight:feasts");
        h.succeed();
    }

    private static TagKey<Item> tag(String ns, String path) {
        return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(ns, path));
    }
}
