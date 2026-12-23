package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.food.DishItem;
import io.github.rowena151.endoverhaul.food.FarmersDelight;
import io.github.rowena151.endoverhaul.food.FeastBlock;
import io.github.rowena151.endoverhaul.item.TooltipBlockItem;
import io.github.rowena151.endoverhaul.item.TooltipItem;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The End's dishes (Farmer's Delight compat, 2026-12-16): Grazer meat, chorus, Driftberries, Tendril Pods and Breath
 * Gel cooked the End's way. They are always registered and always obtainable: with Farmer's Delight the stew and the
 * jelly come from its Cooking Pot, without it from the crafting table (the recipes swap on {@code mod_loaded}), and the
 * plated meal and the feast are crafted either way. Hunger and saturation sit on Farmer's Delight's own tiers (stew
 * 12/0.8 as its Beef Stew, plated 12/0.8 as Steak and Potatoes, feast serving 14/0.75 as Honey Glazed Ham, sweet 6/0.6
 * as Fruit Salad); Comfort and Nourishment come only when Farmer's Delight is installed.
 */
public final class ModFoods {
    private ModFoods() {}

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(EndOverhaul.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);

    private static Item.Properties bowl(FoodProperties.Builder food) {
        return new Item.Properties().stacksTo(16).food(food.usingConvertsTo(Items.BOWL).build());
    }

    /** Grazer simmered with chorus and Tendril Pods: a stew, Comfort with Farmer's Delight. */
    public static final DeferredItem<DishItem> GRAZER_STEW = ITEMS.register("grazer_stew", () -> new DishItem(bowl(FarmersDelight.effect(
            new FoodProperties.Builder().nutrition(12).saturationModifier(0.8F), FarmersDelight.COMFORT, EndOverhaulConfig::stewComfortTicks)), true));

    /** Duskcap simmered with chorus (audit 2026-12-17): mushroom stew's nourishment and a little Night Vision. Stacks to 1, as stews do. */
    public static final DeferredItem<DishItem> DUSKCAP_STEW = ITEMS.register("duskcap_stew", () -> new DishItem(new Item.Properties().stacksTo(1)
            .food(new FoodProperties.Builder().nutrition(6).saturationModifier(0.6F)
                    .effect(() -> new MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, EndOverhaulConfig.duskcapNightVisionSeconds() * 20), 1.0F)
                    .usingConvertsTo(Items.BOWL).build()), false));

    /** Breath Gel set round Driftberries: a sweet that leaves you Floating for a few seconds. */
    public static final DeferredItem<DishItem> DRIFTBERRY_JELLY = ITEMS.register("driftberry_jelly", () -> new DishItem(bowl(
            new FoodProperties.Builder().nutrition(6).saturationModifier(0.6F).alwaysEdible()
                    .effect(() -> new MobEffectInstance(ModMaterials.FLOATING, EndOverhaulConfig.jellyFloatingTicks()), 1.0F)), false));

    /** A plated meal: a seared flank on popped chorus and Driftberries, Nourishment with Farmer's Delight. */
    public static final DeferredItem<DishItem> SEARED_GRAZER_FLANK = ITEMS.register("seared_grazer_flank", () -> new DishItem(bowl(FarmersDelight.effect(
            new FoodProperties.Builder().nutrition(12).saturationModifier(0.8F), FarmersDelight.NOURISHMENT, EndOverhaulConfig::searedNourishmentTicks)), true));

    // ---- the creatures' own meats (Rowen 2026-12-23: "some sort of meat drop for itself"), for what has flesh and is not hollow

    /** The fishes' and rays' meat, of the sky, the deep void and the Hanging Waters alike: cod's food; cats and Eyases take it. */
    public static final DeferredItem<TooltipItem> VOIDFISH = ITEMS.register("voidfish", () -> new TooltipItem(new Item.Properties()
            .food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.1F).build())));
    public static final DeferredItem<TooltipItem> COOKED_VOIDFISH = ITEMS.register("cooked_voidfish", () -> new TooltipItem(new Item.Properties()
            .food(new FoodProperties.Builder().nutrition(5).saturationModifier(0.6F).build())));

    /** What the plated ones, the Scutter and the Knucklebone, have under their plates: rabbit's food, eaten in half the time. */
    public static final DeferredItem<TooltipItem> SHELLMEAT = ITEMS.register("shellmeat", () -> new TooltipItem(new Item.Properties()
            .food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.3F).fast().build())));
    public static final DeferredItem<TooltipItem> COOKED_SHELLMEAT = ITEMS.register("cooked_shellmeat", () -> new TooltipItem(new Item.Properties()
            .food(new FoodProperties.Builder().nutrition(5).saturationModifier(0.6F).fast().build())));

    /** One serving of the feast. */
    public static final DeferredItem<DishItem> BREATH_GLAZED_GRAZER = ITEMS.register("breath_glazed_grazer", () -> new DishItem(bowl(FarmersDelight.effect(
            new FoodProperties.Builder().nutrition(14).saturationModifier(0.75F), FarmersDelight.NOURISHMENT, EndOverhaulConfig::feastNourishmentTicks)), true));

    /** The feast: a whole glazed Grazer flank on a purpur platter, four servings, each taken with a bowl. */
    public static final DeferredBlock<FeastBlock> BREATH_GLAZED_GRAZER_BLOCK = BLOCKS.register("breath_glazed_grazer_block",
            () -> new FeastBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PINK).strength(0.5F).sound(SoundType.WOOD)
                    .noOcclusion().pushReaction(PushReaction.DESTROY), BREATH_GLAZED_GRAZER));
    public static final DeferredItem<BlockItem> BREATH_GLAZED_GRAZER_BLOCK_ITEM = ITEMS.register("breath_glazed_grazer_block",
            () -> new TooltipBlockItem(BREATH_GLAZED_GRAZER_BLOCK.get(), new Item.Properties().stacksTo(1)));

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
    }
}
