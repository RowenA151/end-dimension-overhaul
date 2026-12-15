package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The mod's own creative tab (Rowen: "Have a createive menu"): every End Overhaul item in registration order, each
 * Void Enchantment, and the End's potions in every form. Items also stay in the vanilla tabs they fit.
 */
public final class ModCreativeTab {
    private ModCreativeTab() {}

    /** Items that do nothing on their own: halves of a gate without their link, and the Well Heart. */
    public static final java.util.Set<String> HIDDEN = java.util.Set.of("rift_tether", "severed_tether", "broken_rift_gate", "well_heart");

    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, EndOverhaul.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("end_overhaul", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.endoverhaul"))
            .icon(() -> new ItemStack(ModItems.DRAGON_HEART.get()))
            .displayItems((params, out) -> {
                for (Item item : BuiltInRegistries.ITEM) {
                    var key = BuiltInRegistries.ITEM.getKey(item);
                    if (!key.getNamespace().equals(EndOverhaul.MODID)) continue;
                    // These need a potion or an enchantment to mean anything: added below, one per kind.
                    if (item == ModEnchanting.VOID_ENCHANTMENT_ITEM.get() || item == ModBrewer.POTION_CLUMP.get()) continue;
                    // Gate halves only mean something made as a pair (the Rift Gate item), and the Well Heart is the village's.
                    if (HIDDEN.contains(key.getPath())) continue;
                    out.accept(item);
                }
                params.holders().lookup(Registries.ENCHANTMENT).flatMap(r -> r.get(io.github.rowena151.endoverhaul.enchant.VoidEnchanting.ALLOWED))
                        .ifPresent(tag -> tag.forEach(h -> {
                            ItemStack s = new ItemStack(ModEnchanting.VOID_ENCHANTMENT_ITEM.get());
                            s.set(ModEnchanting.VOID_ENCHANTMENT.get(), h);
                            out.accept(s);
                        }));
                params.holders().lookup(Registries.POTION).ifPresent(potions -> potions.listElements()
                        .filter(h -> h.key().location().getNamespace().equals(EndOverhaul.MODID))
                        .forEach(h -> {
                            for (Item form : new Item[] {Items.POTION, Items.SPLASH_POTION, Items.LINGERING_POTION, Items.TIPPED_ARROW, ModBrewer.POTION_CLUMP.get()})
                                out.accept(PotionContents.createItemStack(form, h));
                        }));
            })
            .build());

    public static void register(IEventBus bus) {
        TABS.register(bus);
    }
}
