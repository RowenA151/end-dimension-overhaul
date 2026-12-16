package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.entity.BreathGrazer;
import io.github.rowena151.endoverhaul.entity.GrazerSpawner;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Breath Grazers (bestiary sphere 3). */
public final class ModGrazers {
    private ModGrazers() {}

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, EndOverhaul.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<BreathGrazer>> BREATH_GRAZER = ENTITIES.register("breath_grazer",
            () -> EntityType.Builder.of(BreathGrazer::new, MobCategory.AMBIENT).sized(1.8F, 1.3F).eyeHeight(0.8F).clientTrackingRange(10)
                    .build("breath_grazer"));

    public static final DeferredItem<DeferredSpawnEggItem> BREATH_GRAZER_SPAWN_EGG = ITEMS.register("breath_grazer_spawn_egg",
            () -> new DeferredSpawnEggItem(BREATH_GRAZER, 0x2A1E3A, 0xC77DFF, new Item.Properties()) {
                @Override
                public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
                    lines.add(Component.translatable("tooltip.endoverhaul.breath_grazer_spawn_egg").withStyle(ChatFormatting.GRAY));
                }
            });

    /** What a popped orb drops: a skin of dragon's breath, bottled at a crafting grid. */
    public static final DeferredItem<Item> BREATH_BULB = ITEMS.register("breath_bulb",
            () -> new io.github.rowena151.endoverhaul.item.TooltipItem(new Item.Properties()));

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        ITEMS.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> e.put(BREATH_GRAZER.get(), BreathGrazer.createAttributes().build()));
        bus.addListener((BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == CreativeModeTabs.SPAWN_EGGS) e.accept(BREATH_GRAZER_SPAWN_EGG.get());
            else if (e.getTabKey() == CreativeModeTabs.INGREDIENTS) e.accept(BREATH_BULB.get());
        });
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(GrazerSpawner::onLevelTick);
    }
}
