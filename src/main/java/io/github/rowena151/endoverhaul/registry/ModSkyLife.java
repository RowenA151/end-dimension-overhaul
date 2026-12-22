package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.skylife.SkyDragon;
import io.github.rowena151.endoverhaul.skylife.SkyDragonkind;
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

/** The sky dragons (docs/22, "The dragons' sky"). */
public final class ModSkyLife {
    private ModSkyLife() {}

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, EndOverhaul.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);

    // MISC: never a natural spawn; SkyDragonkind brings them. The box is the Eyrie dragon's body, at skyLife.dragonScale.
    public static final DeferredHolder<EntityType<?>, EntityType<SkyDragon>> SKY_DRAGON = ENTITIES.register("sky_dragon",
            () -> EntityType.Builder.of(SkyDragon::new, MobCategory.MISC).sized(16.0F, 6.4F).eyeHeight(4.0F).fireImmune().clientTrackingRange(14)
                    .build("sky_dragon"));

    public static final DeferredItem<DeferredSpawnEggItem> SKY_DRAGON_SPAWN_EGG = ITEMS.register("sky_dragon_spawn_egg",
            () -> new DeferredSpawnEggItem(SKY_DRAGON, 0x232B45, 0x3FE6D2, new Item.Properties()) {
                @Override
                public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
                    lines.add(Component.translatable("tooltip.endoverhaul.sky_dragon_spawn_egg").withStyle(ChatFormatting.GRAY));
                }
            });

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        ITEMS.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> e.put(SKY_DRAGON.get(), SkyDragon.createAttributes().build()));
        SkyDragonkind.register();
    }
}
