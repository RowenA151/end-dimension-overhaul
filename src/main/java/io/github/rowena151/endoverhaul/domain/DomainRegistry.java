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
     * A young dragon's small domain (docs/20): not a lattice nest, so the registry keeps where it is. {@code cell} and
     * {@code parentWild} name its parent's wild nest, {@code index} which of the parent's young it is; centre and
     * radius in Overworld blocks, as every domain; {@code dragon} the young dragon itself once it has appeared.
     */
    public record Young(long cell, int parentWild, int index, int x, int z, int radius, @javax.annotation.Nullable java.util.UUID dragon) {
        public io.github.rowena151.endoverhaul.lattice.Domain domain() {
            return new io.github.rowena151.endoverhaul.lattice.Domain(io.github.rowena151.endoverhaul.lattice.CellPos.fromKey(cell),
                    io.github.rowena151.endoverhaul.lattice.Domain.young(parentWild, index), x, z, radius);
        }

        public long key() {
            return domain().key();
        }

        public long parentKey() {
            return io.github.rowena151.endoverhaul.lattice.Domain.key(io.github.rowena151.endoverhaul.lattice.CellPos.fromKey(cell), parentWild);
        }

        public Young withDragon(@javax.annotation.Nullable java.util.UUID id) {
            return new Young(cell, parentWild, index, x, z, radius, id);
        }
    }

    private final Map<Long, Young> young = new HashMap<>();
    /** Each nest whose young were settled (or found no room): the parent's stateSince then, so one life settles them once. */
    private final Map<Long, Long> broods = new HashMap<>();
    /** The young domains, republished on every change, for readers off the registry (the domain questions, sync). */
    private static volatile java.util.List<io.github.rowena151.endoverhaul.lattice.Domain> youngView = java.util.List.of();

    /** Every young dragon's domain now (alive or fading). Safe on any thread. */
    public static java.util.List<io.github.rowena151.endoverhaul.lattice.Domain> youngDomains() {
        return youngView;
    }

    private void publishYoung() {
        youngView = young.values().stream().map(Young::domain).toList();
    }

    /** A young dragon settles: its domain is recorded and lives from now (young, not as old as the world). */
    public void addYoung(Young y, long gameTime) {
        young.put(y.key(), y);
        // firstSeen just before stateSince: its age counts from now, never from the world's start
        entries.put(y.key(), new Entry(DomainState.ACTIVE, gameTime - 1, gameTime));
        setDirty();
        publish();
        publishYoung();
    }

    /** A young domain has faded away: it and its state are forgotten. */
    public void removeYoung(long key) {
        if (young.remove(key) == null) return;
        entries.remove(key);
        setDirty();
        publish();
        publishYoung();
    }

    public Young young(long key) {
        return young.get(key);
    }

    /** Every young dragon's record, a copy. */
    public java.util.List<Young> allYoung() {
        return java.util.List.copyOf(young.values());
    }

    /** The young of nest {@code parentKey}. */
    public java.util.List<Young> youngOf(long parentKey) {
        return young.values().stream().filter(y -> y.parentKey() == parentKey).toList();
    }

    public void setYoungDragon(long key, @javax.annotation.Nullable java.util.UUID id) {
        Young y = young.get(key);
        if (y == null || java.util.Objects.equals(y.dragon(), id)) return;
        young.put(key, y.withDragon(id));
        setDirty();
    }

    /** The parent's stateSince its young were last settled for, or null if never. */
    public Long brood(long parentKey) {
        return broods.get(parentKey);
    }

    /** Forgets that nest {@code parentKey}'s young were settled (tests, admin), so it may settle them again. */
    public void clearBrood(long parentKey) {
        if (broods.remove(parentKey) != null) setDirty();
    }

    public void setBrood(long parentKey, long since) {
        broods.put(parentKey, since);
        setDirty();
    }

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
            if (e.getLevel() instanceof net.minecraft.server.level.ServerLevel l && l.dimension() == net.minecraft.world.level.Level.OVERWORLD) {
                DomainRegistry r = get(l.getServer());
                r.publish();
                r.publishYoung();
            }
        });
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStoppedEvent e) -> {
            view = Map.of();
            youngView = java.util.List.of();
        });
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
        ListTag y = new ListTag();
        for (Young v : young.values()) {
            CompoundTag t = new CompoundTag();
            t.putLong("cell", v.cell());
            t.putInt("parent", v.parentWild());
            t.putInt("index", v.index());
            t.putInt("x", v.x());
            t.putInt("z", v.z());
            t.putInt("radius", v.radius());
            if (v.dragon() != null) t.putUUID("dragon", v.dragon());
            y.add(t);
        }
        tag.put("young", y);
        ListTag b = new ListTag();
        for (Map.Entry<Long, Long> e : broods.entrySet()) {
            CompoundTag t = new CompoundTag();
            t.putLong("key", e.getKey());
            t.putLong("since", e.getValue());
            b.add(t);
        }
        tag.put("broods", b);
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
        for (Tag raw : tag.getList("young", Tag.TAG_COMPOUND)) {
            CompoundTag t = (CompoundTag) raw;
            Young v = new Young(t.getLong("cell"), t.getInt("parent"), t.getInt("index"), t.getInt("x"), t.getInt("z"), t.getInt("radius"),
                    t.hasUUID("dragon") ? t.getUUID("dragon") : null);
            r.young.put(v.key(), v);
        }
        for (Tag raw : tag.getList("broods", Tag.TAG_COMPOUND)) {
            CompoundTag t = (CompoundTag) raw;
            r.broods.put(t.getLong("key"), t.getLong("since"));
        }
        r.publish();
        r.publishYoung();
        return r;
    }
}
