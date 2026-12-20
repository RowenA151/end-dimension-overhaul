package io.github.rowena151.endoverhaul.entity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Who fought each fallen Threshold Keeper, saved with its dimension and keyed by the Keeper's post (audit 2026-12-19:
 * the vault behind a Keeper's hall gives its Rift Gate to each player who fought that Keeper, once; see
 * {@link io.github.rowena151.endoverhaul.loot.KeeperFighterCondition}).
 */
public final class KeeperVictors extends SavedData {
    public static final String NAME = "endoverhaul_keeper_victors";
    private final Map<Long, Set<UUID>> halls = new HashMap<>();

    public static KeeperVictors get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new SavedData.Factory<>(KeeperVictors::new, KeeperVictors::load), NAME);
    }

    private static KeeperVictors load(CompoundTag tag, HolderLookup.Provider registries) {
        KeeperVictors v = new KeeperVictors();
        for (Tag t : tag.getList("halls", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            Set<UUID> ids = new HashSet<>();
            for (Tag id : c.getList("fighters", Tag.TAG_INT_ARRAY)) ids.add(NbtUtils.loadUUID(id));
            v.halls.put(c.getLong("post"), ids);
        }
        return v;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        halls.forEach((post, ids) -> {
            CompoundTag c = new CompoundTag();
            c.putLong("post", post);
            ListTag l = new ListTag();
            for (UUID id : ids) l.add(NbtUtils.createUUID(id));
            c.put("fighters", l);
            list.add(c);
        });
        tag.put("halls", list);
        return tag;
    }

    /** Records the players who fought the Keeper whose post is {@code post}. */
    public void record(BlockPos post, Iterable<UUID> fighters) {
        Set<UUID> ids = halls.computeIfAbsent(post.asLong(), k -> new HashSet<>());
        for (UUID id : fighters) ids.add(id);
        setDirty();
    }

    /** Whether {@code player} fought a Keeper whose post lies within {@code reach} blocks of {@code at}. */
    public boolean fought(BlockPos at, double reach, UUID player) {
        for (var e : halls.entrySet())
            if (e.getValue().contains(player) && BlockPos.of(e.getKey()).distSqr(at) <= reach * reach) return true;
        return false;
    }

    /** The posts of fallen Keepers within {@code reach} of {@code at} (for tests and admin checks). */
    public List<BlockPos> postsNear(BlockPos at, double reach) {
        List<BlockPos> out = new ArrayList<>();
        for (long p : halls.keySet()) if (BlockPos.of(p).distSqr(at) <= reach * reach) out.add(BlockPos.of(p));
        return out;
    }
}
