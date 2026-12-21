package io.github.rowena151.endoverhaul.domain;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Where placed Dragon Hearts stand, by dimension, so "is this in a Heart's zone" is a distance check against a handful
 * of positions instead of a point-of-interest scan. Stored on the Overworld.
 */
public final class HeartRegistry extends SavedData {
    public static final String NAME = "endoverhaul_hearts";

    private final Set<String> hearts = new HashSet<>();

    public static HeartRegistry get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(HeartRegistry::new, HeartRegistry::load), NAME);
    }

    private static String key(String dimension, BlockPos pos) {
        return dimension + "|" + pos.asLong();
    }

    public void add(String dimension, BlockPos pos) {
        if (hearts.add(key(dimension, pos))) {
            setDirty();
            io.github.rowena151.endoverhaul.life.LifeEpoch.bump(); // the land round it catches up
        }
    }

    public void remove(String dimension, BlockPos pos) {
        if (hearts.remove(key(dimension, pos))) {
            setDirty();
            io.github.rowena151.endoverhaul.life.LifeEpoch.bump();
        }
    }

    /** The Hearts placed in {@code dimension}. */
    public List<BlockPos> in(String dimension) {
        List<BlockPos> out = new ArrayList<>();
        String prefix = dimension + "|";
        for (String k : hearts) if (k.startsWith(prefix)) out.add(BlockPos.of(Long.parseLong(k.substring(prefix.length()))));
        return out;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (String k : hearts) list.add(StringTag.valueOf(k));
        tag.put("hearts", list);
        return tag;
    }

    private static HeartRegistry load(CompoundTag tag, HolderLookup.Provider registries) {
        HeartRegistry r = new HeartRegistry();
        for (Tag t : tag.getList("hearts", Tag.TAG_STRING)) r.hearts.add(t.getAsString());
        return r;
    }
}
