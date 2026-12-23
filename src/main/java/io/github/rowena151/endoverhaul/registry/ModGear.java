package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.GearConfig;
import io.github.rowena151.endoverhaul.gear.ChainCrossbowItem;
import io.github.rowena151.endoverhaul.gear.ChainedArrow;
import io.github.rowena151.endoverhaul.gear.ChainedArrowItem;
import io.github.rowena151.endoverhaul.gear.GearChain;
import io.github.rowena151.endoverhaul.gear.Rebound;
import io.github.rowena151.endoverhaul.gear.ShellShieldItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.DispenserBlock;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Ranged gear and shields (Rowen, 2026-12-22): Chained Arrows, the Chain Crossbow, the Shell Shield and Rebound. */
public final class ModGear {
    private ModGear() {}

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);
    public static final DeferredItem<ChainCrossbowItem> CHAIN_CROSSBOW = ITEMS.register("chain_crossbow",
            () -> new ChainCrossbowItem(new Item.Properties().stacksTo(1).durability(GearConfig.crossbowDurability())
                    .component(net.minecraft.core.component.DataComponents.CHARGED_PROJECTILES, net.minecraft.world.item.component.ChargedProjectiles.EMPTY)));
    public static final DeferredItem<ChainedArrowItem> CHAINED_ARROW = ITEMS.register("chained_arrow", () -> new ChainedArrowItem(new Item.Properties()));
    public static final DeferredItem<ShellShieldItem> SHELL_SHIELD = ITEMS.register("shell_shield",
            () -> new ShellShieldItem(new Item.Properties().durability(GearConfig.shellShieldDurability())
                    .component(net.minecraft.core.component.DataComponents.BANNER_PATTERNS, net.minecraft.world.level.block.entity.BannerPatternLayers.EMPTY)));

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, EndOverhaul.MODID);
    public static final DeferredHolder<EntityType<?>, EntityType<ChainedArrow>> CHAINED_ARROW_ENTITY = ENTITIES.register("chained_arrow",
            () -> EntityType.Builder.<ChainedArrow>of(ChainedArrow::new, MobCategory.MISC).sized(0.5F, 0.5F).eyeHeight(0.13F)
                    .clientTrackingRange(4).updateInterval(20).build("chained_arrow"));
    public static final DeferredHolder<EntityType<?>, EntityType<GearChain>> GEAR_CHAIN = ENTITIES.register("gear_chain",
            () -> EntityType.Builder.<GearChain>of(GearChain::new, MobCategory.MISC).sized(0.25F, 0.25F).noSave().noSummon()
                    .clientTrackingRange(6).updateInterval(1).build("gear_chain"));

    /** What a chain can't get a hold on: dragons, the End's great ones, shulkers. */
    public static final TagKey<EntityType<?>> SHRUGS_OFF_CHAINS = TagKey.create(Registries.ENTITY_TYPE, EndOverhaul.id("shrugs_off_chains"));
    /** The shots Rebound sends back. */
    public static final TagKey<EntityType<?>> REBOUNDS = TagKey.create(Registries.ENTITY_TYPE, EndOverhaul.id("rebounds"));

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
        ENTITIES.register(bus);
        bus.addListener((FMLCommonSetupEvent e) -> e.enqueueWork(() -> DispenserBlock.registerProjectileBehavior(CHAINED_ARROW.get())));
        Rebound.register();
        ChainCrossbowItem.register();
    }
}
