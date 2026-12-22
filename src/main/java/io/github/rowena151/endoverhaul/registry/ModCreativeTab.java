package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.item.TabSort;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.alchemy.PotionContents;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The mod's creative tabs (Rowen: "Have a createive menu"; 2026-12-19: "improve the creative tabs"): seven tabs in
 * vanilla's own order (building blocks, natural, functional, tools and travel, food and materials, enchanting and
 * brewing, creatures), each item in exactly one ({@link TabSort} decides which), never in a vanilla tab (Rowen,
 * 2026-12-16: "only in the mod's own tab and never counted twice"). Building blocks sit by family (bricks, then their
 * stairs, slab and wall); the rest keep registration order. The enchanting tab also holds each Void Enchantment, the
 * End's enchanted books and the End's potions in every form.
 */
public final class ModCreativeTab {
    private ModCreativeTab() {}

    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, EndOverhaul.MODID);

    /** Every tab of the mod, by its place in {@link TabSort.Tab}. */
    public static final Map<TabSort.Tab, DeferredHolder<CreativeModeTab, CreativeModeTab>> TABS_BY_KIND = new EnumMap<>(TabSort.Tab.class);

    static {
        ResourceKey<CreativeModeTab> before = null;
        for (TabSort.Tab t : TabSort.Tab.values()) {
            // The first keeps the old tab's id, so a player's saved hotbars and other mods' references still find it.
            String id = t == TabSort.Tab.BUILDING ? "end_overhaul" : "end_overhaul_" + t.id;
            ResourceKey<CreativeModeTab> after = before;
            TABS_BY_KIND.put(t, TABS.register(id, () -> {
                CreativeModeTab.Builder b = CreativeModeTab.builder()
                        .title(Component.translatable("itemGroup.endoverhaul." + t.id))
                        .icon(icon(t))
                        .displayItems((params, out) -> fill(t, params, out));
                if (after != null) b.withTabsBefore(after);
                return b.build();
            }));
            before = ResourceKey.create(Registries.CREATIVE_MODE_TAB, EndOverhaul.id(id));
        }
    }

    /** The building tab (the old single tab's id). */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS_BY_KIND.get(TabSort.Tab.BUILDING);

    private static Supplier<ItemStack> icon(TabSort.Tab t) {
        return () -> new ItemStack(switch (t) {
            case BUILDING -> item("void_slate_bricks");
            case NATURAL -> item("breathbloom");
            case FUNCTIONAL -> item("void_altar");
            case TOOLS -> item("rift_gate");
            case FOOD -> item("cooked_grazer_flank");
            case MAGIC -> item("first_liquid");
            case CREATURES -> item("breath_grazer_spawn_egg");
        });
    }

    private static Item item(String path) {
        Item i = BuiltInRegistries.ITEM.get(EndOverhaul.id(path));
        return i == Items.AIR ? ModItems.DRAGON_HEART.get() : i;
    }

    /** What the sort needs to know about an item. */
    public static TabSort.Kind kind(Item item) {
        if (item instanceof SpawnEggItem) return TabSort.Kind.SPAWN_EGG;
        if (item instanceof BlockItem) return TabSort.Kind.BLOCK;
        if (new ItemStack(item).has(DataComponents.FOOD)) return TabSort.Kind.FOOD;
        return TabSort.Kind.OTHER;
    }

    /** The tab an item of the mod goes in. */
    public static TabSort.Tab tabOf(Item item) {
        return TabSort.of(BuiltInRegistries.ITEM.getKey(item).getPath(), kind(item));
    }

    private static void fill(TabSort.Tab t, CreativeModeTab.ItemDisplayParameters params, CreativeModeTab.Output out) {
        List<Item> items = new ArrayList<>();
        for (Item item : BuiltInRegistries.ITEM) {
            if (!BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(EndOverhaul.MODID)) continue;
            // These need a potion, an ingredient or an enchantment to mean anything: added below, one per kind.
            if (item == ModEnchanting.VOID_ENCHANTMENT_ITEM.get() || item == ModBrewer.POTION_CLUMP.get() || item == ModBrewer.BOTTLED_CULTURE.get()) continue;
            if (tabOf(item) == t) items.add(item);
        }
        if (t == TabSort.Tab.BUILDING) {
            // A family sits where its first member was registered, its members in registration order.
            Map<String, Integer> first = new HashMap<>();
            for (int i = 0; i < items.size(); i++) first.putIfAbsent(TabSort.family(BuiltInRegistries.ITEM.getKey(items.get(i)).getPath()), i);
            List<Item> order = new ArrayList<>(items);
            items.sort((a, b) -> Integer.compare(
                    first.get(TabSort.family(BuiltInRegistries.ITEM.getKey(a).getPath())) * 1000 + order.indexOf(a),
                    first.get(TabSort.family(BuiltInRegistries.ITEM.getKey(b).getPath())) * 1000 + order.indexOf(b)));
        }
        if (t == TabSort.Tab.TOOLS) {
            // The guide first: it is where a new player starts.
            items.remove(ModItems.END_GUIDE.get());
            items.addFirst(ModItems.END_GUIDE.get());
        }
        items.forEach(out::accept);
        if (t != TabSort.Tab.MAGIC) return;
        io.github.rowena151.endoverhaul.brewer.Cultures.examples().forEach(out::accept);
        io.github.rowena151.endoverhaul.brewer.PotionClumpItem.examples().forEach(out::accept);
        params.holders().lookup(Registries.ENCHANTMENT).flatMap(r -> r.get(io.github.rowena151.endoverhaul.enchant.VoidEnchanting.ALLOWED))
                .ifPresent(tag -> tag.forEach(h -> {
                    ItemStack s = new ItemStack(ModEnchanting.VOID_ENCHANTMENT_ITEM.get());
                    s.set(ModEnchanting.VOID_ENCHANTMENT.get(), h);
                    out.accept(s);
                }));
        // The End's own enchantments (Void enchantments, T18) on their books at their top level.
        params.holders().lookup(Registries.ENCHANTMENT).flatMap(r -> r.get(io.github.rowena151.endoverhaul.enchant.VoidBinding.VOID))
                .ifPresent(tag -> tag.forEach(h -> out.accept(net.minecraft.world.item.EnchantedBookItem.createForEnchantment(
                        new net.minecraft.world.item.enchantment.EnchantmentInstance(h, h.value().getMaxLevel())))));
        params.holders().lookup(Registries.POTION).ifPresent(potions -> potions.listElements()
                .filter(h -> h.key().location().getNamespace().equals(EndOverhaul.MODID))
                .forEach(h -> {
                    for (Item form : new Item[] {Items.POTION, Items.SPLASH_POTION, Items.LINGERING_POTION, Items.TIPPED_ARROW})
                        out.accept(PotionContents.createItemStack(form, h));
                }));
    }

    /** Whether a tab is one of the mod's. */
    public static boolean ours(CreativeModeTab tab) {
        return TABS_BY_KIND.values().stream().anyMatch(h -> h.get() == tab);
    }

    /** Every stack of every one of the mod's tabs, tab by tab (for tests). */
    public static List<ItemStack> allDisplayItems(CreativeModeTab.ItemDisplayParameters params) {
        List<ItemStack> out = new ArrayList<>();
        for (var h : TABS_BY_KIND.values()) {
            h.get().buildContents(params);
            out.addAll(h.get().getDisplayItems());
        }
        return out;
    }

    public static void register(IEventBus bus) {
        TABS.register(bus);
    }
}
