package io.github.rowena151.endoverhaul.dragon;

import io.github.rowena151.endoverhaul.lattice.CellPos;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** Which dragon belongs to which cluster, and which clusters have lost a dragon before. Stored on the Overworld. */
public final class DragonData extends SavedData {
    public static final String NAME = "endoverhaul_dragons";

    private final Map<Long, UUID> dragons = new HashMap<>();
    private final Set<Long> killedBefore = new HashSet<>();
    private final Map<Long, Long> lastSeen = new HashMap<>();
    /** Who killed each cluster's dragon last (players only), for the public preset's Heart rule. */
    private final Map<Long, UUID> killers = new HashMap<>();

    @org.jetbrains.annotations.Nullable
    public UUID killer(CellPos cell) {
        return killers.get(cell.key());
    }

    public void setKiller(CellPos cell, @org.jetbrains.annotations.Nullable UUID player) {
        setKiller(cell.key(), player);
    }

    public void setKiller(long key, @org.jetbrains.annotations.Nullable UUID player) {
        if (player == null) killers.remove(key);
        else killers.put(key, player);
        setDirty();
    }

    public static DragonData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(DragonData::new, DragonData::load), NAME);
    }

    public UUID dragon(CellPos cell) {
        return dragon(cell.key());
    }

    /** By domain key: a cluster's own dragon under its cell's key, a wild dragon under its domain's. */
    public UUID dragon(long key) {
        return dragons.get(key);
    }

    public void setDragon(CellPos cell, UUID id) {
        setDragon(cell.key(), id);
    }

    public void setDragon(long key, UUID id) {
        if (id == null) dragons.remove(key);
        else dragons.put(key, id);
        setDirty();
    }

    /** The chunk (as a long) the cluster's dragon was last seen in, or null. */
    public Long lastSeen(CellPos cell) {
        return lastSeen(cell.key());
    }

    public Long lastSeen(long key) {
        return lastSeen.get(key);
    }

    public void setLastSeen(CellPos cell, long chunk) {
        setLastSeen(cell.key(), chunk);
    }

    public void setLastSeen(long key, long chunk) {
        Long old = lastSeen.put(key, chunk);
        if (old == null || old != chunk) setDirty();
    }

    public boolean killedBefore(CellPos cell) {
        return killedBefore(cell.key());
    }

    public boolean killedBefore(long key) {
        return killedBefore.contains(key);
    }

    public void markKilled(CellPos cell) {
        markKilled(cell.key());
    }

    public void markKilled(long key) {
        dragons.remove(key);
        killedBefore.add(key);
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Map.Entry<Long, UUID> e : dragons.entrySet()) {
            CompoundTag t = new CompoundTag();
            t.putLong("cell", e.getKey());
            t.putUUID("dragon", e.getValue());
            Long seen = lastSeen.get(e.getKey());
            if (seen != null) t.putLong("lastSeen", seen);
            list.add(t);
        }
        tag.put("dragons", list);
        tag.putLongArray("killedBefore", killedBefore.stream().mapToLong(Long::longValue).toArray());
        ListTag ks = new ListTag();
        for (Map.Entry<Long, UUID> e : killers.entrySet()) {
            CompoundTag t = new CompoundTag();
            t.putLong("cell", e.getKey());
            t.putUUID("killer", e.getValue());
            ks.add(t);
        }
        tag.put("killers", ks);
        return tag;
    }

    private static DragonData load(CompoundTag tag, HolderLookup.Provider registries) {
        DragonData d = new DragonData();
        for (Tag raw : tag.getList("dragons", Tag.TAG_COMPOUND)) {
            CompoundTag t = (CompoundTag) raw;
            d.dragons.put(t.getLong("cell"), t.getUUID("dragon"));
            if (t.contains("lastSeen")) d.lastSeen.put(t.getLong("cell"), t.getLong("lastSeen"));
        }
        for (long k : tag.getLongArray("killedBefore")) d.killedBefore.add(k);
        for (Tag raw : tag.getList("killers", Tag.TAG_COMPOUND)) {
            CompoundTag t = (CompoundTag) raw;
            if (t.hasUUID("killer")) d.killers.put(t.getLong("cell"), t.getUUID("killer"));
        }
        return d;
    }
}
