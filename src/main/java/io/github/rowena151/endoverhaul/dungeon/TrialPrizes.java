package io.github.rowena151.endoverhaul.dungeon;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.mojang.serialization.JsonOps;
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
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * The prizes a Trial Vault may hold, to be shown in it: what a loot table's first pool names (every trial's pays one of those for
 * sure). Read off the tables as they are loaded, never rolled: a roll can draw a map or look for a structure.
 */
public final class TrialPrizes {
    private TrialPrizes() {}

    /** The prizes of {@code tables}, in their order, each once, at most {@code most}. */
    public static List<Item> of(ServerLevel sl, Collection<String> tables, int most) {
        Set<Item> out = new LinkedHashSet<>();
        for (String name : tables) {
            ResourceLocation id = name.isEmpty() ? null : ResourceLocation.tryParse(name);
            if (id == null) continue;
            LootTable table = sl.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, id));
            // a table that can't be written out (another mod's own kind of entry) shows nothing
            LootTable.DIRECT_CODEC.encodeStart(sl.registryAccess().createSerializationContext(JsonOps.INSTANCE), table).result()
                    .ifPresent(json -> named(json).stream().map(ResourceLocation::tryParse).filter(i -> i != null && BuiltInRegistries.ITEM.containsKey(i))
                            .map(BuiltInRegistries.ITEM::get).forEach(out::add));
        }
        return out.stream().limit(most).toList();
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
