package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.anchored.AnchoredItems;
import io.github.rowena151.endoverhaul.anchored.AnchoredRecipe;
import io.github.rowena151.endoverhaul.item.TooltipItem;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Unit;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The Anchored upgrade (docs/10): its template, its mark on an item, its smithing recipe. */
public final class ModAnchored {
    private ModAnchored() {}

    public static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(EndOverhaul.MODID);
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> ANCHORED =
            COMPONENTS.registerComponentType("anchored", b -> b.persistent(Unit.CODEC).networkSynchronized(StreamCodec.unit(Unit.INSTANCE)));

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);
    public static final DeferredItem<TooltipItem> TEMPLATE = ITEMS.register("anchored_upgrade_smithing_template",
            () -> new TooltipItem(new Item.Properties().rarity(Rarity.UNCOMMON)));

    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, EndOverhaul.MODID);
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<AnchoredRecipe>> RECIPE = SERIALIZERS.register("anchored_upgrade",
            AnchoredRecipe.Serializer::new);

    public static void register(IEventBus bus) {
        COMPONENTS.register(bus);
        ITEMS.register(bus);
        SERIALIZERS.register(bus);
        bus.addListener((BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == CreativeModeTabs.INGREDIENTS) e.accept(TEMPLATE.get());
        });
        NeoForge.EVENT_BUS.addListener(AnchoredItems::onExpire);
        NeoForge.EVENT_BUS.addListener(AnchoredItems::onTick);
        NeoForge.EVENT_BUS.addListener(AnchoredItems::onTooltip);
    }
}
