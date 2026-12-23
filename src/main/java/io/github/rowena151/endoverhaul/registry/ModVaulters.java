package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.entity.Vaulter;
import io.github.rowena151.endoverhaul.entity.VaulterSpawner;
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

/** The Vaulter (T12, the Looper) and its husk segments. */
public final class ModVaulters {
    private ModVaulters() {}

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, EndOverhaul.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<Vaulter>> VAULTER = ENTITIES.register("vaulter",
            () -> EntityType.Builder.of(Vaulter::new, MobCategory.CREATURE).sized(1.8F, 0.9F).eyeHeight(0.6F).clientTrackingRange(10).build("vaulter"));

    public static final DeferredItem<DeferredSpawnEggItem> VAULTER_SPAWN_EGG = ITEMS.register("vaulter_spawn_egg",
            () -> new DeferredSpawnEggItem(VAULTER, 0xA585B3, 0xF4EEFF, new Item.Properties()) {
                @Override
                public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
                    lines.add(Component.translatable("tooltip.endoverhaul.vaulter_spawn_egg").withStyle(ChatFormatting.GRAY));
                }
            });

    /** A Vaulter's shed husk: four make a Chorus Bale. Scutters and the Crawlers of a crafted hive eat it ({@code commonGoods}), and it burns. */
    public static final DeferredItem<Item> VAULTER_HUSK = ITEMS.register("vaulter_husk", () -> new Item(new Item.Properties()) {
        @Override
        public int getBurnTime(ItemStack stack, @javax.annotation.Nullable net.minecraft.world.item.crafting.RecipeType<?> type) {
            return io.github.rowena151.endoverhaul.config.CommonGoodsConfig.huskBurnTicks();
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
            lines.add(Component.translatable("tooltip.endoverhaul.vaulter_husk").withStyle(ChatFormatting.GRAY));
        }
    });

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        ITEMS.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> e.put(VAULTER.get(), Vaulter.createAttributes().build()));
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(VaulterSpawner::onLevelTick);
    }
}
