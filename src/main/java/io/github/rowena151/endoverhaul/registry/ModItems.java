package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.item.RiftItems;
import io.github.rowena151.endoverhaul.item.TooltipItem;
import io.github.rowena151.endoverhaul.item.VoidTearsBottleItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    private ModItems() {}

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);
    public static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(EndOverhaul.MODID);
    /** The kind of sky light an Amethyst Spyglass shows (a SkyGraph.Kind ordinal), -1 or absent for all. */
    public static final net.neoforged.neoforge.registries.DeferredHolder<net.minecraft.core.component.DataComponentType<?>, net.minecraft.core.component.DataComponentType<Integer>> SKY_FILTER =
            COMPONENTS.registerComponentType("sky_filter", b -> b.persistent(com.mojang.serialization.Codec.INT).networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.VAR_INT));
    public static final DeferredItem<io.github.rowena151.endoverhaul.item.AmethystSpyglassItem> AMETHYST_SPYGLASS = ITEMS.register("amethyst_spyglass",
            () -> new io.github.rowena151.endoverhaul.item.AmethystSpyglassItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<VoidTearsBottleItem> VOID_TEARS_BOTTLE = ITEMS.register("void_tears_bottle",
            () -> new VoidTearsBottleItem(new Item.Properties().stacksTo(16).craftRemainder(Items.GLASS_BOTTLE)));
    public static final DeferredItem<TooltipItem> TRIAL_KEY = ITEMS.register("trial_key",
            () -> new TooltipItem(new Item.Properties().rarity(Rarity.UNCOMMON)));

    public static final DeferredItem<RiftItems.RiftGate> RIFT_GATE = ITEMS.register("rift_gate",
            () -> new RiftItems.RiftGate(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final DeferredItem<RiftItems.Tether> RIFT_TETHER = ITEMS.register("rift_tether",
            () -> new RiftItems.Tether(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<RiftItems.Broken> BROKEN_RIFT_GATE = ITEMS.register("broken_rift_gate",
            () -> new RiftItems.Broken(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<RiftItems.Severed> SEVERED_TETHER = ITEMS.register("severed_tether",
            () -> new RiftItems.Severed(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<RiftItems.TuningFork> TUNING_FORK = ITEMS.register("tuning_fork",
            () -> new RiftItems.TuningFork(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<TooltipItem> DRAGON_SCALE = ITEMS.register("dragon_scale",
            () -> new TooltipItem(new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<net.minecraft.world.item.BlockItem> DRAGON_HEART = ITEMS.register("dragon_heart",
            () -> new net.minecraft.world.item.BlockItem(ModDomain.DRAGON_HEART.get(), new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));
    public static final DeferredItem<TooltipItem> WING_MEMBRANE = ITEMS.register("wing_membrane",
            () -> new TooltipItem(new Item.Properties().rarity(Rarity.RARE)));
    public static final DeferredItem<io.github.rowena151.endoverhaul.dragonwing.DragonwingElytraItem> DRAGONWING_ELYTRA = ITEMS.register("dragonwing_elytra",
            () -> new io.github.rowena151.endoverhaul.dragonwing.DragonwingElytraItem(new Item.Properties()
                    .durability(io.github.rowena151.endoverhaul.config.EndOverhaulConfig.dragonwingDurability()).rarity(Rarity.EPIC).fireResistant()));
    public static final DeferredItem<io.github.rowena151.endoverhaul.item.DraconicCompassItem> DRACONIC_COMPASS = ITEMS.register("draconic_compass",
            () -> new io.github.rowena151.endoverhaul.item.DraconicCompassItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));
    public static final DeferredItem<io.github.rowena151.endoverhaul.item.DriftingEyeItem> DRIFTING_ENDER_EYE = ITEMS.register("drifting_ender_eye",
            () -> new io.github.rowena151.endoverhaul.item.DriftingEyeItem(new Item.Properties().stacksTo(16).rarity(Rarity.RARE)));
    public static final DeferredItem<io.github.rowena151.endoverhaul.item.StabilisedChorusFruitItem> STABILISED_CHORUS_FRUIT = ITEMS.register("stabilised_chorus_fruit",
            () -> new io.github.rowena151.endoverhaul.item.StabilisedChorusFruitItem(new Item.Properties().rarity(Rarity.UNCOMMON)
                    .food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(4).saturationModifier(0.3F).alwaysEdible().build())));
    public static final DeferredItem<net.minecraft.world.item.BlockItem> XP_ALTAR = ITEMS.registerSimpleBlockItem(ModRift.XP_ALTAR);
    public static final DeferredItem<net.minecraft.world.item.BlockItem> CHAIN_POST = ITEMS.registerSimpleBlockItem(ModDomain.CHAIN_POST);
    public static final DeferredItem<net.minecraft.world.item.BlockItem> CRUMBLED_PURPUR = ITEMS.registerSimpleBlockItem(ModCities.CRUMBLED_PURPUR);
    public static final DeferredItem<net.minecraft.world.item.BlockItem> CRUMBLED_PURPUR_SLAB = ITEMS.register("crumbled_purpur_slab",
            () -> new io.github.rowena151.endoverhaul.item.TooltipBlockItem(ModCities.CRUMBLED_PURPUR_SLAB.get(), new Item.Properties()));
    public static final DeferredItem<net.minecraft.world.item.BlockItem> CRUMBLED_PURPUR_STAIRS = ITEMS.register("crumbled_purpur_stairs",
            () -> new io.github.rowena151.endoverhaul.item.TooltipBlockItem(ModCities.CRUMBLED_PURPUR_STAIRS.get(), new Item.Properties()));
    public static final DeferredItem<net.minecraft.world.item.BlockItem> CRUMBLED_PURPUR_PILLAR = ITEMS.register("crumbled_purpur_pillar",
            () -> new io.github.rowena151.endoverhaul.item.TooltipBlockItem(ModCities.CRUMBLED_PURPUR_PILLAR.get(), new Item.Properties()));
    public static final DeferredItem<net.minecraft.world.item.BlockItem> FRAGMENT_RUBBLE = ITEMS.registerSimpleBlockItem(ModCities.FRAGMENT_RUBBLE);

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
        COMPONENTS.register(bus);
        // Stabilised Chorus Fruit comes from its own plant (registry/ModChorus); ordinary chorus stays ordinary.
        bus.addListener((BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == CreativeModeTabs.INGREDIENTS) {
                e.accept(VOID_TEARS_BOTTLE.get());
                e.accept(TRIAL_KEY.get());
                e.accept(RIFT_GATE.get());
                e.accept(TUNING_FORK.get());
                e.accept(DRAGON_SCALE.get());
                e.accept(WING_MEMBRANE.get());
                e.accept(DRAGONWING_ELYTRA.get());
                e.accept(AMETHYST_SPYGLASS.get());
                e.accept(DRAGON_HEART.get());
            }
            if (e.getTabKey() == CreativeModeTabs.FOOD_AND_DRINKS) e.accept(STABILISED_CHORUS_FRUIT.get());
            if (e.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
                e.accept(DRACONIC_COMPASS.get());
                e.accept(DRIFTING_ENDER_EYE.get());
            }
            if (e.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) {
                e.accept(CRUMBLED_PURPUR.get());
                e.accept(CRUMBLED_PURPUR_STAIRS.get());
                e.accept(CRUMBLED_PURPUR_SLAB.get());
                e.accept(CRUMBLED_PURPUR_PILLAR.get());
                e.accept(FRAGMENT_RUBBLE.get());
            }
            if (e.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
                e.accept(ModEnchanting.CRACKED_VAULT_ITEM.get());
                e.accept(ModEnchanting.GUARDED_VAULT_ITEM.get());
                e.accept(ModEnchanting.TOP_VAULT_ITEM.get());
                e.accept(ModEnchanting.VOID_ALTAR_ITEM.get());
                e.accept(io.github.rowena151.endoverhaul.registry.ModRelay.ENDER_RELAY_ITEM.get());
            }
            if (e.getTabKey() == CreativeModeTabs.INGREDIENTS)
                e.getParameters().holders().lookup(net.minecraft.core.registries.Registries.ENCHANTMENT).flatMap(r -> r.get(io.github.rowena151.endoverhaul.enchant.VoidEnchanting.ALLOWED))
                        .ifPresent(tag -> tag.forEach(h -> {
                            ItemStack s = new ItemStack(ModEnchanting.VOID_ENCHANTMENT_ITEM.get());
                            s.set(ModEnchanting.VOID_ENCHANTMENT.get(), h);
                            e.accept(s);
                        }));
            if (e.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
                e.accept(XP_ALTAR.get());
                e.accept(CHAIN_POST.get());
            }
        });
    }
}
