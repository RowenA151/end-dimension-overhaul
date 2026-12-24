package io.github.rowena151.endoverhaul.dungeon;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.mojang.serialization.JsonOps;
import io.github.rowena151.endoverhaul.config.DungeonConfig;
import io.github.rowena151.endoverhaul.registry.ModItems;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * The prizes a Trial Vault may hold, to be shown in it: what a loot table's first pool names (every trial's pays one of those for
 * sure). Read off the tables as they are loaded, never rolled: a roll can draw a map or look for a structure.
 */
public final class TrialPrizes {
    private TrialPrizes() {}

    /** What one opening for a run of {@code theme} may pay (see {@link TrialVaultBlockEntity#rewards}). */
    public static List<Item> ofRun(ServerLevel sl, String theme, boolean keyed, boolean keys) {
        List<String> tables = new ArrayList<>();
        DungeonThemes.byId(theme).ifPresent(t -> tables.add(t.loot()));
        if (keyed) tables.add(DungeonConfig.keyedLoot());
        return of(sl, tables, keys);
    }

    /** The prizes of {@code tables} in turn, so that none is left out, each once and at most {@code dungeons.prizesShown}; {@code keys}: the Threshold Key before them all, else never. */
    public static List<Item> of(ServerLevel sl, Collection<String> tables, boolean keys) {
        int most = DungeonConfig.prizesShown();
        if (most == 0) return List.of();
        List<List<Item>> all = tables.stream().map(t -> of(sl, t)).toList();
        Set<Item> out = new LinkedHashSet<>();
        if (keys) out.add(ModItems.TRIAL_KEY.get());
        for (int i = 0; i < all.stream().mapToInt(List::size).max().orElse(0); i++)
            for (List<Item> one : all) if (i < one.size() && (keys || !DungeonKeys.opensDragonPortal(new ItemStack(one.get(i))))) out.add(one.get(i));
        return out.stream().limit(most).toList();
    }

    private static List<Item> of(ServerLevel sl, String name) {
        ResourceLocation id = name.isEmpty() ? null : ResourceLocation.tryParse(name);
        if (id == null) return List.of();
        LootTable table = sl.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, id));
        // a table that can't be written out (another mod's own kind of entry) shows nothing
        return LootTable.DIRECT_CODEC.encodeStart(sl.registryAccess().createSerializationContext(JsonOps.INSTANCE), table).result()
                .map(json -> named(json).stream().map(ResourceLocation::tryParse).filter(i -> i != null && BuiltInRegistries.ITEM.containsKey(i))
                        .<Item>map(BuiltInRegistries.ITEM::get).map(i -> i == Items.MAP ? Items.FILLED_MAP : i).toList()).orElse(List.of()); // no trial pays an empty map: it is drawn on as it is paid
    }

    /** The ids of every item in the first pool of a written-out loot table. */
    static List<String> named(JsonElement table) {
        List<String> out = new ArrayList<>();
        if (table instanceof JsonObject o && o.get("pools") instanceof JsonArray pools && !pools.isEmpty() && pools.get(0) instanceof JsonObject p) entries(p.get("entries"), out);
        return out;
    }

    private static void entries(JsonElement list, List<String> out) {
        if (!(list instanceof JsonArray all)) return;
        for (JsonElement e : all) {
            if (!(e instanceof JsonObject o)) continue;
            if (o.get("type") instanceof JsonPrimitive t && t.getAsString().equals("minecraft:item") && o.get("name") instanceof JsonPrimitive n) out.add(n.getAsString());
            entries(o.get("children"), out);
        }
    }
}
