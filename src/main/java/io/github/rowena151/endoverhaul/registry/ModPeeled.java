package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.peeled.Peeled;
import io.github.rowena151.endoverhaul.peeled.PeeledSpawner;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The Peeled (bestiary sphere 2). */
public final class ModPeeled {
    private ModPeeled() {}

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, EndOverhaul.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);

    // MISC: kept out of the natural monster cap; its own spawner places it.
    public static final DeferredHolder<EntityType<?>, EntityType<Peeled>> PEELED = ENTITIES.register("peeled",
            () -> EntityType.Builder.of(Peeled::new, MobCategory.MISC).sized(0.6F, 2.7F).eyeHeight(2.3F).passengerAttachments(2.4F).clientTrackingRange(8).build("peeled"));
    public static final DeferredItem<DeferredSpawnEggItem> PEELED_SPAWN_EGG = ITEMS.register("peeled_spawn_egg",
            () -> new DeferredSpawnEggItem(PEELED, 0x2A2A2A, 0x8C8C8C, new net.minecraft.world.item.Item.Properties()) {
                @Override
                public void appendHoverText(net.minecraft.world.item.ItemStack stack, TooltipContext ctx, java.util.List<net.minecraft.network.chat.Component> lines,
                        net.minecraft.world.item.TooltipFlag flag) {
                    lines.add(net.minecraft.network.chat.Component.translatable("tooltip.endoverhaul.peeled_spawn_egg").withStyle(net.minecraft.ChatFormatting.GRAY));
                }
            });

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        ITEMS.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> e.put(PEELED.get(), Peeled.createAttributes().build()));
        NeoForge.EVENT_BUS.addListener(PeeledSpawner::onLevelTick);
        NeoForge.EVENT_BUS.addListener(io.github.rowena151.endoverhaul.under.DeepSpawner::onLevelTick);
        NeoForge.EVENT_BUS.addListener(PeeledSpawner::onFinalizeSpawn);
    }
}
