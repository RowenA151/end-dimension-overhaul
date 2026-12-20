package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.puffwisp.Puffwisp;
import io.github.rowena151.endoverhaul.puffwisp.PuffwispSpawner;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The Puffwisp (T20): the End's balloon, a drifting gas sac that lowers gravity round it. */
public final class ModPuffwisps {
    private ModPuffwisps() {}

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, EndOverhaul.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<Puffwisp>> PUFFWISP = ENTITIES.register("puffwisp",
            () -> EntityType.Builder.of(Puffwisp::new, MobCategory.AMBIENT).sized(0.8F, 1.3F).eyeHeight(0.85F).clientTrackingRange(10)
                    .build("puffwisp"));

    public static final DeferredItem<DeferredSpawnEggItem> PUFFWISP_SPAWN_EGG = ITEMS.register("puffwisp_spawn_egg",
            () -> new DeferredSpawnEggItem(PUFFWISP, 0xC4A8EC, 0xFFD9FB, new Item.Properties()) {
                @Override
                public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
                    lines.add(Component.translatable("tooltip.endoverhaul.puffwisp_spawn_egg").withStyle(ChatFormatting.GRAY));
                }
            });

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        ITEMS.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> e.put(PUFFWISP.get(), Puffwisp.createAttributes().build()));
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(PuffwispSpawner::onLevelTick);
    }
}
