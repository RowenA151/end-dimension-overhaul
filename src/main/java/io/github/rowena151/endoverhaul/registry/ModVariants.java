package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.boneshoals.Knucklebone;
import io.github.rowena151.endoverhaul.peeled.Peeled;
import io.github.rowena151.endoverhaul.prey.Scutter;
import io.github.rowena151.endoverhaul.prey.Shardmole;
import io.github.rowena151.endoverhaul.variant.EggshellKnucklebone;
import io.github.rowena151.endoverhaul.variant.GaleScutter;
import io.github.rowena151.endoverhaul.variant.HushedPeeled;
import io.github.rowena151.endoverhaul.variant.HushedScutter;
import io.github.rowena151.endoverhaul.variant.StormShardmole;
import io.github.rowena151.endoverhaul.variant.VariantSpawner;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Variants of the End's creatures at home in the sky and the deep (Rowen's pick, 2026-12-23): each its parent's body and ways, and one thing of its own. */
public final class ModVariants {
    private ModVariants() {}

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, EndOverhaul.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<GaleScutter>> GALE_SCUTTER = ENTITIES.register("gale_scutter",
            () -> EntityType.Builder.of(GaleScutter::new, MobCategory.CREATURE).sized(0.6F, 0.4F).eyeHeight(0.25F).clientTrackingRange(8).updateInterval(1).build("gale_scutter"));
    public static final DeferredHolder<EntityType<?>, EntityType<StormShardmole>> STORM_SHARDMOLE = ENTITIES.register("storm_shardmole",
            () -> EntityType.Builder.of(StormShardmole::new, MobCategory.CREATURE).sized(0.6F, 0.5F).eyeHeight(0.35F).clientTrackingRange(8).build("storm_shardmole"));
    public static final DeferredHolder<EntityType<?>, EntityType<EggshellKnucklebone>> EGGSHELL_KNUCKLEBONE = ENTITIES.register("eggshell_knucklebone",
            () -> EntityType.Builder.of(EggshellKnucklebone::new, MobCategory.CREATURE).sized(0.8F, 0.85F).eyeHeight(0.5F).clientTrackingRange(8).build("eggshell_knucklebone"));
    public static final DeferredHolder<EntityType<?>, EntityType<HushedScutter>> HUSHED_SCUTTER = ENTITIES.register("hushed_scutter",
            () -> EntityType.Builder.of(HushedScutter::new, MobCategory.CREATURE).sized(0.6F, 0.4F).eyeHeight(0.25F).clientTrackingRange(8).build("hushed_scutter"));
    // MISC, as the Peeled: kept out of the natural monster cap
    public static final DeferredHolder<EntityType<?>, EntityType<HushedPeeled>> HUSHED_PEELED = ENTITIES.register("hushed_peeled",
            () -> EntityType.Builder.of(HushedPeeled::new, MobCategory.MISC).sized(0.6F, 2.7F).eyeHeight(2.3F).passengerAttachments(2.4F).clientTrackingRange(8).build("hushed_peeled"));

    public static final DeferredItem<DeferredSpawnEggItem> GALE_SCUTTER_SPAWN_EGG = egg("gale_scutter", GALE_SCUTTER, 0xA9BBD8, 0xDCE6F6);
    public static final DeferredItem<DeferredSpawnEggItem> STORM_SHARDMOLE_SPAWN_EGG = egg("storm_shardmole", STORM_SHARDMOLE, 0x3B4C6A, 0x8FE9DC);
    public static final DeferredItem<DeferredSpawnEggItem> EGGSHELL_KNUCKLEBONE_SPAWN_EGG = egg("eggshell_knucklebone", EGGSHELL_KNUCKLEBONE, 0x452C6A, 0xC9CDE0);
    public static final DeferredItem<DeferredSpawnEggItem> HUSHED_SCUTTER_SPAWN_EGG = egg("hushed_scutter", HUSHED_SCUTTER, 0x3B4454, 0x1F9AA0);
    public static final DeferredItem<DeferredSpawnEggItem> HUSHED_PEELED_SPAWN_EGG = egg("hushed_peeled", HUSHED_PEELED, 0x15111A, 0x18646E);

    private static DeferredItem<DeferredSpawnEggItem> egg(String name, Supplier<? extends EntityType<? extends Mob>> type, int back, int spots) {
        return ITEMS.register(name + "_spawn_egg", () -> new DeferredSpawnEggItem(type, back, spots, new Item.Properties()) {
            @Override
            public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
                lines.add(Component.translatable("tooltip.endoverhaul." + name + "_spawn_egg").withStyle(ChatFormatting.GRAY));
            }
        });
    }

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        ITEMS.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> {
            e.put(GALE_SCUTTER.get(), Scutter.createAttributes().build());
            e.put(HUSHED_SCUTTER.get(), Scutter.createAttributes().build());
            e.put(STORM_SHARDMOLE.get(), Shardmole.createAttributes().build());
            e.put(EGGSHELL_KNUCKLEBONE.get(), Knucklebone.createAttributes().build());
            e.put(HUSHED_PEELED.get(), Peeled.createAttributes().build());
        });
        VariantSpawner.register();
        NeoForge.EVENT_BUS.addListener(VariantSpawner::onLevelTick);
        NeoForge.EVENT_BUS.addListener(StormShardmole::onJoin);
        NeoForge.EVENT_BUS.addListener(HushedPeeled::onGameEvent);
    }
}
