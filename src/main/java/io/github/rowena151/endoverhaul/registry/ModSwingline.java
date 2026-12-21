package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.SwinglineConfig;
import io.github.rowena151.endoverhaul.loot.SwinglineChanceCondition;
import io.github.rowena151.endoverhaul.swing.SwingHook;
import io.github.rowena151.endoverhaul.swing.SwingNet;
import io.github.rowena151.endoverhaul.swing.SwinglineItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditionType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The Swingline grapple (change plan 2026-12-21): the item, its hook, its vault-loot roll and its rope sync. */
public final class ModSwingline {
    private ModSwingline() {}

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);
    public static final DeferredItem<SwinglineItem> SWINGLINE = ITEMS.register("swingline",
            () -> new SwinglineItem(new Item.Properties().durability(SwinglineConfig.durability())));

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, EndOverhaul.MODID);
    public static final DeferredHolder<EntityType<?>, EntityType<SwingHook>> HOOK = ENTITIES.register("swingline_hook",
            () -> EntityType.Builder.<SwingHook>of(SwingHook::new, MobCategory.MISC).sized(0.25F, 0.25F).noSave().noSummon()
                    .clientTrackingRange(8).updateInterval(1).build("swingline_hook"));

    public static final DeferredRegister<LootItemConditionType> CONDITIONS = DeferredRegister.create(Registries.LOOT_CONDITION_TYPE, EndOverhaul.MODID);
    public static final DeferredHolder<LootItemConditionType, LootItemConditionType> VAULT_CHANCE = CONDITIONS.register("swingline_chance",
            () -> new LootItemConditionType(SwinglineChanceCondition.CODEC));

    /** Blocks a hook never bites (glass, ice, slime, leaves, portals, Chain Posts and the like). */
    public static final TagKey<Block> SLIPS = TagKey.create(Registries.BLOCK, EndOverhaul.id("swingline_slips"));
    /** What makes the Swingline's grip in its recipe (Chorus Pith, stripped or not). */
    public static final TagKey<Item> GRIPS = TagKey.create(Registries.ITEM, EndOverhaul.id("swingline_grips"));

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
        ENTITIES.register(bus);
        CONDITIONS.register(bus);
        SwingNet.register(bus);
    }
}
