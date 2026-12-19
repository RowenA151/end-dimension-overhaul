package io.github.rowena151.endoverhaul.custodian;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * The Custodians that have died, saved with the world (docs/19: the top vault reads a flag saved with the city, so
 * luring its Custodian away opens nothing). A top vault keeps its Custodian's id; it opens once that id is here.
 */
public final class CustodianRecord extends SavedData {
    public static final String NAME = "endoverhaul_custodians";
    private final Set<UUID> slain = new HashSet<>();

    public static CustodianRecord get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(CustodianRecord::new, CustodianRecord::load), NAME);
    }

    private static CustodianRecord load(CompoundTag tag, HolderLookup.Provider registries) {
        CustodianRecord r = new CustodianRecord();
        for (Tag t : tag.getList("slain", Tag.TAG_INT_ARRAY)) r.slain.add(NbtUtils.loadUUID(t));
        return r;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (UUID id : slain) list.add(NbtUtils.createUUID(id));
        tag.put("slain", list);
        return tag;
    }

    /** Records a Custodian's death. */
    public void slay(UUID custodian) {
        if (slain.add(custodian)) setDirty();
    }

    public boolean slain(UUID custodian) {
        return slain.contains(custodian);
    }
}
