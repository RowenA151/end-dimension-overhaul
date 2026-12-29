package io.github.rowena151.endoverhaul.home;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.domain.DomainRegistry;
import io.github.rowena151.endoverhaul.domain.DomainState;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * The nests of the big ones (Rowen 2026-12-23: they keep coming back to their nest, and players can destroy the heart
 * that brings them): where each lies, where its Brood Heart is, and how its owners are. A Ragwing's life and death stay in
 * its domain ({@link DomainRegistry}); this only knows its heart. One per level, server thread only.
 */
public final class Homes extends SavedData {
    private static final String NAME = "endoverhaul_homes";

    public static final class Home {
        public final String key;
        public final HomeKind kind;
        /** The first air over the nest's middle; null until it is laid (or where it found no ground). */
        @Nullable BlockPos nest;
        @Nullable BlockPos heart;
        HomeState state;
        /** Which of its stretch's islands is tried for the nest ({@link SkyHomes}). */
        int pick;
        /** Until when its owner is lent to a player ({@link HomeTie#lend}): nobody else comes meanwhile. */
        long lentUntil;
        /** What was laid on its heart for a young one ({@link BroodGifts}): pieces so far, when the young one is due (0: none is), until when it takes no more, and the Eyas it brought. */
        int fed;
        long due, restUntil;
        @Nullable UUID young;
        /** Beats in a row at which that Eyas was nowhere about; not saved. */
        int missed;
        /** How far each owner has been tamed ({@link HomeTie.Dweller#trust}). */
        final int[] trust;
        /** The owners now about; not saved. */
        final UUID[] out;

        Home(String key, HomeKind kind, HomeState state) {
            this.key = key;
            this.kind = kind;
            this.state = state;
            this.out = new UUID[state.owners()];
            this.trust = new int[state.owners()];
        }

        @Nullable public BlockPos nest() { return nest; }
        @Nullable public BlockPos heart() { return heart; }
        public HomeState state() { return state; }
    }

    private final Map<String, Home> homes = new HashMap<>();
    private final Map<BlockPos, Home> hearts = new HashMap<>();

    public static Homes get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new SavedData.Factory<>(Homes::new, Homes::load), NAME);
    }

    @Nullable
    public Home peek(String key) {
        return homes.get(key);
    }

    /** The home {@code key}, made with {@code owners} living owners if it is new. */
    public Home of(String key, HomeKind kind, int owners) {
        Home h = homes.get(key);
        if (h == null) {
            homes.put(key, h = new Home(key, kind, new HomeState(owners)));
            setDirty();
        }
        return h;
    }

    @Nullable
    public Home byHeart(BlockPos at) {
        return hearts.get(at);
    }

    /** Where {@code h}'s nest and heart were laid. */
    public void laid(Home h, BlockPos nest, @Nullable BlockPos heart) {
        h.nest = nest.immutable();
        setHeart(h, heart);
    }

    private void setHeart(Home h, @Nullable BlockPos heart) {
        if (h.heart != null) hearts.remove(h.heart);
        h.heart = heart == null ? null : heart.immutable();
        if (h.heart != null) hearts.put(h.heart, h);
        setDirty();
    }

    /** The heart at {@code at} is gone: nobody comes back to its nest. */
    public void heartGone(BlockPos at) {
        Home h = hearts.get(at);
        if (h == null) return;
        setHeart(h, null);
        h.fed = 0;
        h.due = 0;
        h.young = null;
        h.state.end();
    }

    /**
     * A heart of {@code kind} was set at {@code at}: the nearest nest of that kind within {@code reach} that lost its own
     * takes it, and waits for its next owner from now. Null if there is none.
     */
    @Nullable
    public Home plant(HomeKind kind, BlockPos at, double reach, long now) {
        Home best = null;
        for (Home h : homes.values()) {
            if (h.kind != kind || h.nest == null || h.heart != null || !h.state.ended() || h.nest.distSqr(at) > reach * reach) continue;
            if (best == null || h.nest.distSqr(at) < best.nest.distSqr(at)) best = h;
        }
        if (best == null) return null;
        if (kind == HomeKind.RAGWING) best.state.lose(0, now); // its domain knows whether one lives: here only the wait counts
        best.state.restart(now);
        setHeart(best, at);
        return best;
    }

    /** Whether {@code h} has a living owner now; one moves in if the wait is over. */
    public boolean lived(Home h, long now) {
        if (h.state.settle(now, h.kind.returnTicks())) setDirty();
        return h.state.lived();
    }

    /** Owner {@code i} of {@code h}, as it is in the level now, or null. */
    @Nullable
    public LivingEntity out(ServerLevel level, Home h, int i) {
        if (h.out[i] == null) return null;
        // a ridden one may be in another dimension
        for (ServerLevel l : level.getServer().getAllLevels()) if (l.getEntity(h.out[i]) instanceof LivingEntity e && e.isAlive()) return e;
        return null;
    }

    void wound(String key, int i, float health) {
        Home h = homes.get(key);
        if (h != null && h.state.wound(i, health)) setDirty();
    }

    void lose(String key, int i, long now) {
        Home h = homes.get(key);
        if (h == null || !h.state.lose(i, now)) return;
        h.trust[i] = 0; // the next one doesn't know anybody
        setDirty();
    }

    void trust(Home h, int i, int trust) {
        if (!h.state.alive(i) || h.trust[i] == trust) return; // one still ridden after its nest lost it is not the next one
        h.trust[i] = trust;
        setDirty();
    }

    // ---- Ragwings: their domain says who lives ----

    public static String ragwing(long domainKey) {
        return "ragwing/" + domainKey;
    }

    /** The domain of a Ragwing's home. */
    static long domainOf(Home h) {
        return Long.parseLong(h.key.substring(h.key.indexOf('/') + 1));
    }

    /** Ticks the slain nest {@code domainKey} has waited, from the kill or from when a heart was set in it; -1 if nobody will come to it. */
    public long ragwingWaited(long domainKey, long slainAt, long now) {
        Home h = homes.get(ragwing(domainKey));
        if (h == null) return now - slainAt;
        return h.state.ended() ? -1 : now - Math.max(slainAt, h.state.since());
    }

    /** Whether nobody comes to Ragwing nest {@code domainKey} any more. */
    public boolean ragwingEnded(long domainKey) {
        Home h = homes.get(ragwing(domainKey));
        return h != null && h.state.ended();
    }

    // ---- what a heart shows ----

    /** What the heart at a place does: {@code near} is how near the next owner is, 0 to 1. */
    public record Pulse(BroodHeartBlock.Owner owner, double near) {
        static final Pulse NONE = new Pulse(BroodHeartBlock.Owner.NONE, 0);
    }

    public Pulse pulse(ServerLevel level, BlockPos at) {
        Home h = hearts.get(at);
        if (h == null) return Pulse.NONE;
        long now = level.getGameTime(), wait = h.kind.returnTicks();
        if (h.kind != HomeKind.RAGWING)
            return lived(h, now) ? new Pulse(BroodHeartBlock.Owner.LIVING, 0) : new Pulse(BroodHeartBlock.Owner.WAITING, h.state.near(now, wait));
        DomainRegistry.Entry e = DomainRegistry.get(level.getServer()).peek(domainOf(h));
        if (e == null || e.state() == DomainState.ACTIVE) return new Pulse(BroodHeartBlock.Owner.LIVING, 0);
        if (!EndOverhaulConfig.wildReturns()) return Pulse.NONE;
        long waited = ragwingWaited(domainOf(h), e.stateSince(), now);
        return new Pulse(BroodHeartBlock.Owner.WAITING, wait <= 0 ? 1 : Math.clamp(waited / (double) wait, 0, 1));
    }

    public List<Home> all() {
        return new ArrayList<>(homes.values());
    }

    /** Forgets {@code key} (tests). */
    public void forget(String key) {
        Home h = homes.remove(key);
        if (h != null && h.heart != null) hearts.remove(h.heart);
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Home h : homes.values()) {
            CompoundTag t = new CompoundTag();
            t.putString("key", h.key);
            t.putString("kind", h.kind.getSerializedName());
            if (h.nest != null) t.putLong("nest", h.nest.asLong());
            if (h.heart != null) t.putLong("heart", h.heart.asLong());
            t.putInt("pick", h.pick);
            if (h.lentUntil > 0) t.putLong("lent", h.lentUntil);
            if (h.fed > 0) t.putInt("fed", h.fed);
            if (h.due > 0) t.putLong("due", h.due);
            if (h.restUntil > 0) t.putLong("rest", h.restUntil);
            if (h.young != null) t.putUUID("young", h.young);
            t.putLongArray("state", h.state.pack());
            t.putIntArray("trust", h.trust);
            list.add(t);
        }
        tag.put("homes", list);
        return tag;
    }

    public static Homes load(CompoundTag tag, HolderLookup.Provider registries) {
        Homes out = new Homes();
        for (Tag raw : tag.getList("homes", Tag.TAG_COMPOUND)) {
            CompoundTag t = (CompoundTag) raw;
            Home h = new Home(t.getString("key"), HomeKind.byId(t.getString("kind")), HomeState.unpack(t.getLongArray("state")));
            h.pick = t.getInt("pick");
            int[] trust = t.getIntArray("trust");
            System.arraycopy(trust, 0, h.trust, 0, Math.min(trust.length, h.trust.length));
            h.lentUntil = t.getLong("lent");
            h.fed = t.getInt("fed");
            h.due = t.getLong("due");
            h.restUntil = t.getLong("rest");
            if (t.hasUUID("young")) h.young = t.getUUID("young");
            if (t.contains("nest")) h.nest = BlockPos.of(t.getLong("nest"));
            if (t.contains("heart")) out.hearts.put(h.heart = BlockPos.of(t.getLong("heart")), h);
            out.homes.put(h.key, h);
        }
        return out;
    }
}
