package io.github.rowena151.endoverhaul.domain;

import io.github.rowena151.endoverhaul.lattice.CellPos;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Per-world state of every dragon domain that has been touched. Positions come from the lattice; only state that
 * changes (alive or slain, and since when) is stored. A domain no one has touched is implicitly ACTIVE.
 * Stored on the Overworld so it survives the End being reset or unloaded.
 */
public final class DomainRegistry extends SavedData {
    public static final String NAME = "endoverhaul_domains";

    public record Entry(DomainState state, long firstSeen, long stateSince) {}

    private final Map<Long, Entry> entries = new HashMap<>();

    /**
     * An immutable copy of the entries, republished on every change, for world-gen threads (city state at
     * generation): they must not touch the live map or the server level.
     */
    private static volatile Map<Long, Entry> view = Map.of();

    /** The domain's entry as world gen sees it; null if never recorded. Safe on any thread. */
    public static Entry viewOf(CellPos cell) {
        return view.get(cell.key());
    }

    private void publish() {
        view = Map.copyOf(entries);
    }

    /** Loads the registry as soon as the Overworld exists, so world gen never reads a previous world's view. */
    public static void register() {
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.level.LevelEvent.Load e) -> {
            if (e.getLevel() instanceof net.minecraft.server.level.ServerLevel l && l.dimension() == net.minecraft.world.level.Level.OVERWORLD)
                get(l.getServer()).publish();
        });
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStoppedEvent e) -> view = Map.of());
    }

    public static DomainRegistry get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(DomainRegistry::new, DomainRegistry::load), NAME);
    }

    /** The domain's entry, creating it as ACTIVE (first seen now) if new. */
    public Entry touch(CellPos cell, long gameTime) {
        Entry e = entries.get(cell.key());
        if (e == null) {
            e = new Entry(DomainState.ACTIVE, gameTime, gameTime);
            entries.put(cell.key(), e);
            setDirty();
            publish();
        }
        return e;
    }

    public Entry peek(CellPos cell) {
        return entries.get(cell.key());
    }

    public void setState(CellPos cell, DomainState state, long gameTime) {
        Entry old = touch(cell, gameTime);
        if (old.state() != state) {
            entries.put(cell.key(), new Entry(state, old.firstSeen(), gameTime));
            setDirty();
            publish();
        }
    }

    public int size() {
        return entries.size();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Map.Entry<Long, Entry> e : entries.entrySet()) {
            CompoundTag t = new CompoundTag();
            t.putLong("cell", e.getKey());
            t.putString("state", e.getValue().state().id());
            t.putLong("firstSeen", e.getValue().firstSeen());
            t.putLong("stateSince", e.getValue().stateSince());
            list.add(t);
        }
        tag.put("domains", list);
        return tag;
    }

    private static DomainRegistry load(CompoundTag tag, HolderLookup.Provider registries) {
        DomainRegistry r = new DomainRegistry();
        for (Tag raw : tag.getList("domains", Tag.TAG_COMPOUND)) {
            CompoundTag t = (CompoundTag) raw;
            DomainState s = DomainState.byId(t.getString("state"));
            if (s == null) s = DomainState.ACTIVE;
            r.entries.put(t.getLong("cell"), new Entry(s, t.getLong("firstSeen"), t.getLong("stateSince")));
        }
        r.publish();
        return r;
    }
}
