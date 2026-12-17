package io.github.rowena151.endoverhaul.rift;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Saves the {@link RiftNetwork} with the world (on the Overworld, like the domain registry). Every change goes through
 * {@link #edit} so it is marked dirty.
 */
public final class RiftRegistry extends SavedData {
    public static final String NAME = "endoverhaul_rift_gates";

    private final RiftNetwork network = new RiftNetwork(EndOverhaulConfig.riftMoveLimit());

    public static RiftRegistry get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(RiftRegistry::new, RiftRegistry::load), NAME);
    }

    public static RiftNetwork network(MinecraftServer server) {
        return get(server).network;
    }

    /** Run a change and mark the registry for saving. */
    public static <T> T edit(MinecraftServer server, java.util.function.Function<RiftNetwork, T> change) {
        RiftRegistry r = get(server);
        T out = change.apply(r.network);
        r.setDirty();
        return out;
    }

    public static RiftNetwork.Place place(Level level, BlockPos pos) {
        return new RiftNetwork.Place(level.dimension().location().toString(), pos.getX(), pos.getY(), pos.getZ());
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (RiftNetwork.Pair p : network.pairs()) {
            CompoundTag t = new CompoundTag();
            t.putUUID("id", p.id());
            t.putInt("generation", p.generation());
            t.putString("tuning", p.tuning());
            t.putBoolean("chained", p.chained());
            t.putBoolean("travelled0", p.travelled(0));
            t.putBoolean("travelled1", p.travelled(1));
            t.putBoolean("taken", p.taken());
            t.putBoolean("keyed", p.keyed());
            if (p.lattice() != null) t.putString("lattice", p.lattice());
            if (p.extra() != null) t.putString("extra", p.extra());
            for (int s = 0; s < 2; s++) {
                RiftNetwork.Half h = p.half(s);
                CompoundTag ht = new CompoundTag();
                if (h.placed() != null) {
                    ht.putString("dim", h.placed().dimension());
                    ht.putInt("x", h.placed().x());
                    ht.putInt("y", h.placed().y());
                    ht.putInt("z", h.placed().z());
                }
                ht.putInt("moves", h.moves());
                ht.putBoolean("everPlaced", h.everPlaced());
                ht.putBoolean("broken", h.broken());
                ht.putBoolean("moved", h.moved());
                t.put("half" + s, ht);
            }
            list.add(t);
        }
        tag.put("pairs", list);
        return tag;
    }

    private static RiftRegistry load(CompoundTag tag, HolderLookup.Provider registries) {
        RiftRegistry r = new RiftRegistry();
        for (Tag raw : tag.getList("pairs", Tag.TAG_COMPOUND)) {
            CompoundTag t = (CompoundTag) raw;
            UUID id = t.getUUID("id");
            RiftNetwork.Pair p = r.network.restore(id);
            RiftNetwork.restorePair(p, t.getInt("generation"), t.getString("tuning"), t.getBoolean("chained"),
                    t.getBoolean("travelled0"), t.getBoolean("travelled1"), t.contains("lattice") ? t.getString("lattice") : null,
                    t.getBoolean("taken"), t.getBoolean("keyed"));
            if (t.contains("extra")) RiftNetwork.restoreExtra(p, t.getString("extra"));
            for (int s = 0; s < 2; s++) {
                CompoundTag ht = t.getCompound("half" + s);
                RiftNetwork.Place at = ht.contains("dim")
                        ? new RiftNetwork.Place(ht.getString("dim"), ht.getInt("x"), ht.getInt("y"), ht.getInt("z")) : null;
                RiftNetwork.restoreHalf(p.half(s), at, ht.getInt("moves"), ht.getBoolean("everPlaced"), ht.getBoolean("broken"),
                        ht.getBoolean("moved"));
            }
        }
        return r;
    }
}
