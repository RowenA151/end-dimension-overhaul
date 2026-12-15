package io.github.rowena151.endoverhaul.relay;

import io.github.rowena151.endoverhaul.lattice.CellPos;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** Each domain's communal Relay store (items by kind, capped at {@code relay.communalItems}), kept with the Overworld's saved data. */
public final class CommunalRelays extends SavedData {
    public static final String NAME = "endoverhaul_relays";
    private final Map<CellPos, RelayStore> stores = new HashMap<>();

    public static CommunalRelays get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(CommunalRelays::new, CommunalRelays::load, null), NAME);
    }

    /** The domain's store, created empty on first use. Mark the data dirty ({@link #setDirty()}) after changing it. */
    public RelayStore store(CellPos cell) {
        return stores.computeIfAbsent(cell, k -> new RelayStore());
    }

    /** The domain's store if it has ever held anything, else null (no allocation). */
    public RelayStore peek(CellPos cell) {
        return stores.get(cell);
    }

    private static CommunalRelays load(CompoundTag tag, HolderLookup.Provider registries) {
        CommunalRelays r = new CommunalRelays();
        var ops = RegistryOps.create(NbtOps.INSTANCE, registries);
        for (Tag t : tag.getList("stores", Tag.TAG_COMPOUND)) {
            CompoundTag p = (CompoundTag) t;
            CellPos cell = new CellPos(p.getInt("i"), p.getInt("j"));
            RelayStore.CODEC.parse(ops, p.get("items")).result().ifPresent(s -> r.stores.put(cell, s));
        }
        return r;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        var ops = RegistryOps.create(NbtOps.INSTANCE, registries);
        ListTag list = new ListTag();
        stores.forEach((cell, s) -> {
            if (s.isEmpty()) return;
            CompoundTag p = new CompoundTag();
            p.putInt("i", cell.i());
            p.putInt("j", cell.j());
            RelayStore.CODEC.encodeStart(ops, s).result().ifPresent(items -> p.put("items", items));
            list.add(p);
        });
        tag.put("stores", list);
        return tag;
    }
}
