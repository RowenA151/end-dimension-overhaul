package io.github.rowena151.endoverhaul.travel;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** Lattice Gates whose portal has gone out: sealed for good, never an arrival again (docs/07). */
public final class LatticeSeals extends SavedData {
    public static final String NAME = "endoverhaul_lattice_seals";
    private final LongOpenHashSet sealed = new LongOpenHashSet();

    public static LatticeSeals get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(LatticeSeals::new, LatticeSeals::load, null), NAME);
    }

    private static long key(int x, int z) {
        return ((long) x << 32) ^ (z & 0xffffffffL);
    }

    public boolean sealed(int x, int z) {
        return sealed.contains(key(x, z));
    }

    public void seal(int x, int z) {
        if (sealed.add(key(x, z))) setDirty();
    }

    /** For tests: reopen a gate. */
    public void unseal(int x, int z) {
        if (sealed.remove(key(x, z))) setDirty();
    }

    private static LatticeSeals load(CompoundTag tag, HolderLookup.Provider registries) {
        LatticeSeals s = new LatticeSeals();
        for (long k : tag.getLongArray("sealed")) s.sealed.add(k);
        return s;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putLongArray("sealed", sealed.toLongArray());
        return tag;
    }
}
