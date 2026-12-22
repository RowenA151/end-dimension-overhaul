package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.elder.ElderWyrm;
import io.github.rowena151.endoverhaul.elder.ElderWyrmEvents;
import io.github.rowena151.endoverhaul.elder.ElderWyrmSpawner;
import io.github.rowena151.endoverhaul.item.BreathbloomOnAStickItem;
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
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The Elder Wyrm (docs/19): the ridable Wyrm of old living domains, its egg and the Breathbloom on a Stick that spurs it. */
public final class ModElderWyrms {
    private ModElderWyrms() {}

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, EndOverhaul.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<ElderWyrm>> ELDER_WYRM = ENTITIES.register("elder_wyrm",
            () -> EntityType.Builder.of(ElderWyrm::new, MobCategory.CREATURE).sized(2.4F, 1.5F).eyeHeight(1.1F).clientTrackingRange(12).build("elder_wyrm"));

    public static final DeferredItem<DeferredSpawnEggItem> ELDER_WYRM_SPAWN_EGG = ITEMS.register("elder_wyrm_spawn_egg",
            () -> new DeferredSpawnEggItem(ELDER_WYRM, 0xD9D2EA, 0x7FC9C0, new Item.Properties()) {
                @Override
                public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
                    lines.add(Component.translatable("tooltip.endoverhaul.elder_wyrm_spawn_egg").withStyle(ChatFormatting.GRAY));
                }
            });

    /** Used by its rider, spurs a tamed Elder Wyrm (100 uses, as the Chorus Fruit on a Stick). */
    public static final DeferredItem<BreathbloomOnAStickItem> BREATHBLOOM_ON_A_STICK = ITEMS.register("breathbloom_on_a_stick",
            () -> new BreathbloomOnAStickItem(new Item.Properties().durability(100)));

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        ITEMS.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> e.put(ELDER_WYRM.get(), ElderWyrm.createAttributes().build()));
        NeoForge.EVENT_BUS.addListener(ElderWyrmSpawner::onLevelTick);
        NeoForge.EVENT_BUS.addListener(ElderWyrmEvents::onRightClickItem);
    }
}
