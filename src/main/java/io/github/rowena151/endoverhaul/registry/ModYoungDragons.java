package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.young.YoungDragon;
import io.github.rowena151.endoverhaul.young.YoungDragons;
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

/** Young dragons (docs/20): wildlife at old wild nests, each with a small domain of its own. Kept out of the shared registries. */
public final class ModYoungDragons {
    private ModYoungDragons() {}

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, EndOverhaul.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);

    // MISC: never a natural spawn; YoungDragons settles them. The box is the Eyrie dragon's body, drawn at youngDragons.renderScale.
    public static final DeferredHolder<EntityType<?>, EntityType<YoungDragon>> YOUNG_DRAGON = ENTITIES.register("young_dragon",
            () -> EntityType.Builder.of(YoungDragon::new, MobCategory.MISC).sized(16.0F, 6.4F).eyeHeight(4.0F).fireImmune().clientTrackingRange(10)
                    .build("young_dragon"));

    public static final DeferredItem<DeferredSpawnEggItem> YOUNG_DRAGON_SPAWN_EGG = ITEMS.register("young_dragon_spawn_egg",
            () -> new DeferredSpawnEggItem(YOUNG_DRAGON, 0xD8D0BE, 0xA88BC0, new Item.Properties()) {
                @Override
                public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
                    lines.add(Component.translatable("tooltip.endoverhaul.young_dragon_spawn_egg").withStyle(ChatFormatting.GRAY));
                }
            });

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        ITEMS.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> e.put(YOUNG_DRAGON.get(), YoungDragon.createAttributes().build()));
        YoungDragons.register();
    }
}
