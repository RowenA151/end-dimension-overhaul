package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.item.TooltipBlockItem;
import io.github.rowena151.endoverhaul.item.TooltipItem;
import io.github.rowena151.endoverhaul.material.BreathGelBlock;
import io.github.rowena151.endoverhaul.material.FloatingEffect;
import io.github.rowena151.endoverhaul.material.MaterialEvents;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.brewing.RegisterBrewingRecipesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The End's vanilla-fitting materials (T9, "Vanilla resources"): Breath Gel from the Grazers' orbs (its block and the
 * Floating potions it brews), Grazer Flank, and Wyrm Scale. Dyes, paper and the Glow Ink Sac stand-in are recipes.
 */
public final class ModMaterials {
    private ModMaterials() {}

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(EndOverhaul.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);
    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, EndOverhaul.MODID);
    public static final DeferredRegister<Potion> POTIONS = DeferredRegister.create(Registries.POTION, EndOverhaul.MODID);

    /** A popped Grazer orb: glowing jelly of the dragon's breath (it replaces the Breath Bulb; Grazers give no Dragon's Breath). */
    public static final DeferredItem<Item> BREATH_GEL = ITEMS.register("breath_gel", () -> new TooltipItem(new Item.Properties()));

    public static final DeferredBlock<BreathGelBlock> BREATH_GEL_BLOCK = BLOCKS.register("breath_gel_block",
            () -> new BreathGelBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PINK).instabreak().sound(SoundType.HONEY_BLOCK).noOcclusion()
                    .friction(0.7F).lightLevel(s -> EndOverhaulConfig.gelBlockLight())));
    public static final DeferredItem<BlockItem> BREATH_GEL_BLOCK_ITEM = ITEMS.register("breath_gel_block",
            () -> new TooltipBlockItem(BREATH_GEL_BLOCK.get(), new Item.Properties()));

    /** Raw meat from a Breath Grazer; cooks like mutton (Rowen). */
    public static final DeferredItem<Item> GRAZER_FLANK = ITEMS.register("grazer_flank",
            () -> new TooltipItem(new Item.Properties().food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.3F).build())));
    public static final DeferredItem<Item> COOKED_GRAZER_FLANK = ITEMS.register("cooked_grazer_flank",
            () -> new TooltipItem(new Item.Properties().food(new FoodProperties.Builder().nutrition(6).saturationModifier(0.8F).build())));

    /** What a Wyrm drops and sheds in place of Phantom Membrane: one crafts into a membrane, four into leather. */
    public static final DeferredItem<Item> WYRM_SCALE = ITEMS.register("wyrm_scale", () -> new TooltipItem(new Item.Properties()));

    /** Floating: lighter (gravity -45% a level), no fall damage, and no Levitation while it lasts. */
    public static final DeferredHolder<MobEffect, MobEffect> FLOATING = EFFECTS.register("floating", () -> new FloatingEffect()
            .addAttributeModifier(Attributes.GRAVITY, EndOverhaul.id("floating_gravity"), -0.45, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
            .addAttributeModifier(Attributes.FALL_DAMAGE_MULTIPLIER, EndOverhaul.id("floating_fall"), -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    public static final DeferredHolder<Potion, Potion> POTION_FLOATING = POTIONS.register("floating", () -> new Potion("floating", new MobEffectInstance(FLOATING, 3600, 0)));
    public static final DeferredHolder<Potion, Potion> LONG_FLOATING = POTIONS.register("long_floating", () -> new Potion("floating", new MobEffectInstance(FLOATING, 9600, 0)));
    public static final DeferredHolder<Potion, Potion> STRONG_FLOATING = POTIONS.register("strong_floating", () -> new Potion("floating", new MobEffectInstance(FLOATING, 1800, 1)));

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        EFFECTS.register(bus);
        POTIONS.register(bus);
        NeoForge.EVENT_BUS.addListener((RegisterBrewingRecipesEvent e) -> {
            var b = e.getBuilder();
            b.addMix(Potions.AWKWARD, BREATH_GEL.get(), POTION_FLOATING);
            b.addMix(POTION_FLOATING, Items.REDSTONE, LONG_FLOATING);
            b.addMix(POTION_FLOATING, Items.GLOWSTONE_DUST, STRONG_FLOATING);
            // "crafts or brews into Phantom Membrane": an awkward potion steeped with a scale is Slow Falling, as with a membrane.
            b.addMix(Potions.AWKWARD, WYRM_SCALE.get(), Potions.SLOW_FALLING);
        });
        NeoForge.EVENT_BUS.addListener(FloatingEffect::onApplicable);
        NeoForge.EVENT_BUS.addListener(FloatingEffect::onAdded);
        NeoForge.EVENT_BUS.addListener(MaterialEvents::onRightClickBlock);
    }
}
