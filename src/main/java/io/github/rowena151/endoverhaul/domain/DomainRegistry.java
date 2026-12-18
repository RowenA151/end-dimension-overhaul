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
 * Per-world state of every dragon domain (a cluster's own, keyed by its cell, or a wild dragon's, by its hashed key) that has been touched. Positions come from the lattice; only state that
 * changes (alive or slain, and since when: the kill time a slain domain's life fades from; and how much life a Dragon Egg on a
 * Heart has seeded back into a slain one) is stored. A domain no one has touched is implicitly ACTIVE.
 * Stored on the Overworld so it survives the End being reset or unloaded.
 */
public final class DomainRegistry extends SavedData {
    public static final String NAME = "endoverhaul_domains";

    /** {@code seed}: the life (0..1) a Dragon Egg on a Heart has brought back since the kill; 0 while the dragon lives. */
    public record Entry(DomainState state, long firstSeen, long stateSince, double seed) {
        public Entry(DomainState state, long firstSeen, long stateSince) {
            this(state, firstSeen, stateSince, 0);
        }
    }

    private final Map<Long, Entry> entries = new HashMap<>();

    /**
     * A wild domain's place in the lattice (its cluster's cell key and nest number), kept for every slain wild domain
     * so the server can find its nest again when a new dragon returns to it (wildDragons.returns): the key alone is a hash.
     */
    public record WildRef(long cell, int wild) {}

    private final Map<Long, WildRef> wilds = new HashMap<>();

    /**
     * An immutable copy of the entries, republished on every change, for world-gen threads (city state at
     * generation): they must not touch the live map or the server level.
     */
    private static volatile Map<Long, Entry> view = Map.of();

    /** The domain's entry as world gen sees it; null if never recorded. Safe on any thread. */
    public static Entry viewOf(CellPos cell) {
        return view.get(cell.key());
    }

    /** As {@link #viewOf(CellPos)}, by domain key (main or wild). Safe on any thread. */
    public static Entry viewOf(long key) {
        return view.get(key);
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
        return touch(cell.key(), gameTime);
    }

    /** As {@link #touch(CellPos, long)}, for any domain (main or wild). */
    public Entry touch(io.github.rowena151.endoverhaul.lattice.Domain d, long gameTime) {
        return touch(d.key(), gameTime);
    }

    /** By domain key: a main domain's key is its cell's key, a wild one's {@link io.github.rowena151.endoverhaul.lattice.Domain#key()}. */
    public Entry touch(long key, long gameTime) {
        Entry e = entries.get(key);
        if (e == null) {
            e = new Entry(DomainState.ACTIVE, gameTime, gameTime);
            entries.put(key, e);
            setDirty();
            publish();
        }
        return e;
    }

    public Entry peek(CellPos cell) {
        return entries.get(cell.key());
    }

    public Entry peek(io.github.rowena151.endoverhaul.lattice.Domain d) {
        return entries.get(d.key());
    }

    public Entry peek(long key) {
        return entries.get(key);
    }

    public void setState(CellPos cell, DomainState state, long gameTime) {
        setState(cell.key(), state, gameTime);
    }

    public void setState(io.github.rowena151.endoverhaul.lattice.Domain d, DomainState state, long gameTime) {
        setState(d.key(), state, gameTime);
    }

    /**
     * Sets the domain's state, recording since when (for SLAIN, the kill time its life fades from). Setting the state
     * it is already in changes nothing. A change of state clears any seeding: a resummoned dragon gives full life
     * itself, and a later kill starts the fade (and any seeding) afresh.
     */
    public void setState(long key, DomainState state, long gameTime) {
        Entry old = touch(key, gameTime);
        if (old.state() != state) {
            entries.put(key, new Entry(state, old.firstSeen(), gameTime));
            setDirty();
            publish();
        }
    }

    /**
     * Puts a domain's entry back exactly as it was (a resummon that found nowhere for its dragon to rise undoes itself
     * this way, so an egg's seeding is not lost with it).
     */
    public void restore(long key, Entry entry) {
        entries.put(key, entry);
        setDirty();
        publish();
    }

    /** The life (0..1) a Dragon Egg has seeded back into a slain domain; kept when the egg or Heart is taken away. */
    public void setSeed(long key, double seed, long gameTime) {
        Entry old = touch(key, gameTime);
        double s = Math.max(0, Math.min(1, seed));
        if (s != old.seed()) {
            entries.put(key, new Entry(old.state(), old.firstSeen(), old.stateSince(), s));
            setDirty();
            publish();
        }
    }

    /** Remembers where wild domain {@code d} lies (its cell and nest number), so a dragon can return to it later. */
    public void noteWild(io.github.rowena151.endoverhaul.lattice.Domain d) {
        if (!d.isWild()) return;
        WildRef ref = new WildRef(d.cell().key(), d.wild());
        if (!ref.equals(wilds.put(d.key(), ref))) setDirty();
    }

    /** The wild domains noted (key to its place), a copy. */
    public Map<Long, WildRef> wilds() {
        return Map.copyOf(wilds);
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
            if (e.getValue().seed() > 0) t.putDouble("seed", e.getValue().seed());
            list.add(t);
        }
        tag.put("domains", list);
        ListTag w = new ListTag();
        for (Map.Entry<Long, WildRef> e : wilds.entrySet()) {
            CompoundTag t = new CompoundTag();
            t.putLong("key", e.getKey());
            t.putLong("cell", e.getValue().cell());
            t.putInt("wild", e.getValue().wild());
            w.add(t);
        }
        tag.put("wilds", w);
        return tag;
    }

    private static DomainRegistry load(CompoundTag tag, HolderLookup.Provider registries) {
        DomainRegistry r = new DomainRegistry();
        for (Tag raw : tag.getList("domains", Tag.TAG_COMPOUND)) {
            CompoundTag t = (CompoundTag) raw;
            DomainState s = DomainState.byId(t.getString("state"));
            if (s == null) s = DomainState.ACTIVE;
            r.entries.put(t.getLong("cell"), new Entry(s, t.getLong("firstSeen"), t.getLong("stateSince"), t.getDouble("seed")));
        }
        for (Tag raw : tag.getList("wilds", Tag.TAG_COMPOUND)) {
            CompoundTag t = (CompoundTag) raw;
            r.wilds.put(t.getLong("key"), new WildRef(t.getLong("cell"), t.getInt("wild")));
        }
        r.publish();
        return r;
    }
}
