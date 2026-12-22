package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.stilled.Stilled;
import io.github.rowena151.endoverhaul.stilled.StilledEvents;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Those the dragons keep in the End Cities (docs/12): the Stilled. */
public final class ModCityFolk {
    private ModCityFolk() {}

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, EndOverhaul.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);

    // MISC: never spawned naturally; the city's rooms place them (city/CityFolk).
    public static final DeferredHolder<EntityType<?>, EntityType<Stilled>> STILLED = ENTITIES.register("stilled",
            () -> EntityType.Builder.of(Stilled::new, MobCategory.MISC).sized(0.7F, 2.3F).eyeHeight(1.95F).clientTrackingRange(8).build("stilled"));
    public static final DeferredItem<DeferredSpawnEggItem> STILLED_SPAWN_EGG = ITEMS.register("stilled_spawn_egg",
            () -> new DeferredSpawnEggItem(STILLED, 0x241F2E, 0xA97CA9, new net.minecraft.world.item.Item.Properties()) {
                @Override
                public void appendHoverText(net.minecraft.world.item.ItemStack stack, TooltipContext ctx, java.util.List<net.minecraft.network.chat.Component> lines,
                        net.minecraft.world.item.TooltipFlag flag) {
                    lines.add(net.minecraft.network.chat.Component.translatable("tooltip.endoverhaul.stilled_spawn_egg").withStyle(net.minecraft.ChatFormatting.GRAY));
                }
            });

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        ITEMS.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> e.put(STILLED.get(), Stilled.createAttributes().build()));
        StilledEvents.register();
    }
}
