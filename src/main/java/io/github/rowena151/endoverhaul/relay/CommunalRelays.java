package io.github.rowena151.endoverhaul.relay;

import io.github.rowena151.endoverhaul.lattice.CellPos;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;

/** Each domain's communal Relay pool (27 stacks), kept with the Overworld's saved data. */
public final class CommunalRelays extends SavedData {
    public static final String NAME = "endoverhaul_relays";
    public static final int SLOTS = 27;
    private final Map<CellPos, SimpleContainer> pools = new HashMap<>();
    private final Map<CellPos, java.util.List<Integer>> orders = new HashMap<>();

    /** The domain pool's deposit order (slot indices, most recent last). */
    public java.util.List<Integer> order(CellPos cell) {
        return orders.computeIfAbsent(cell, k -> new java.util.ArrayList<>());
    }

    public static CommunalRelays get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(CommunalRelays::new, CommunalRelays::load, null), NAME);
    }

    /** The domain's pool, created empty on first use. */
    public SimpleContainer pool(CellPos cell) {
        return pools.computeIfAbsent(cell, k -> {
            SimpleContainer c = new SimpleContainer(SLOTS);
            c.addListener(x -> setDirty());
            return c;
        });
    }

    /** The domain's pool if it has ever held anything, else null (no allocation). */
    public SimpleContainer peek(CellPos cell) {
        return pools.get(cell);
    }

    private static CommunalRelays load(CompoundTag tag, HolderLookup.Provider registries) {
        CommunalRelays r = new CommunalRelays();
        for (Tag t : tag.getList("pools", Tag.TAG_COMPOUND)) {
            CompoundTag p = (CompoundTag) t;
            NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
            ContainerHelper.loadAllItems(p, items, registries);
            CellPos cell = new CellPos(p.getInt("i"), p.getInt("j"));
            SimpleContainer c = r.pool(cell);
            for (int i = 0; i < SLOTS; i++) c.setItem(i, items.get(i));
            for (int s : p.getIntArray("order")) r.order(cell).add(s);
        }
        r.setDirty(false);
        return r;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        pools.forEach((cell, c) -> {
            if (c.isEmpty()) return;
            CompoundTag p = new CompoundTag();
            p.putInt("i", cell.i());
            p.putInt("j", cell.j());
            ContainerHelper.saveAllItems(p, c.getItems(), true, registries);
            p.putIntArray("order", orders.getOrDefault(cell, java.util.List.of()));
            list.add(p);
        });
        tag.put("pools", list);
        return tag;
    }
}
