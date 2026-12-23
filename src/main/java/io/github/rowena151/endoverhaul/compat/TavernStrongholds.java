package io.github.rowena151.endoverhaul.compat;

import io.github.rowena151.endoverhaul.EndOverhaul;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * The Dungeons and Taverns Stronghold Overhaul (optional, mod id {@code mr_dungeons_andtavernsstrongholdoverhaul}). It
 * redefines {@code minecraft:stronghold} itself as a jigsaw that grows out from its portal room, and puts back vanilla's
 * rings. Our data pack loads after it, so its stronghold stands at each cluster's centre as our main one, and nowhere
 * else. Its portal room is known by its template's name, however the pack came in.
 */
public final class TavernStrongholds {
    private TavernStrongholds() {}

    private static final String PORTAL_ROOM = "minecraft:stronghold/stronghold_complexes/stronghold_portal_room]";
    private static final String LIBRARY = "minecraft:stronghold/stronghold_complexes/stronghold_library_complex]";
    /** Where the Rift Gate chest stands in the portal room's template: on the floor before the frame, left of the way in. */
    public static final BlockPos CHEST = new BlockPos(15, 5, 19);
    /**
     * The chest that gets a Threshold Key where {@code tavernLibraryKey} is on (off by default), in the great library's template: on the top gallery, the longest climb from
     * its door. That library hangs on the portal room's south door, so each stronghold has one.
     */
    public static final BlockPos KEY_CHEST = new BlockPos(10, 25, 21);
    /** What that chest holds instead of its own books: a Threshold Key and books of the same worth. */
    public static final ResourceKey<LootTable> KEY_LOOT = ResourceKey.create(Registries.LOOT_TABLE, EndOverhaul.id("chests/stronghold_library_key"));

    /** Whether {@code piece} is its portal room. */
    public static boolean isPortalRoom(StructurePiece piece) {
        return piece instanceof PoolElementStructurePiece p && p.getElement().toString().contains(PORTAL_ROOM);
    }

    /** Whether {@code piece} is its great library (the smaller rooms round it are not). */
    public static boolean isLibrary(StructurePiece piece) {
        return piece instanceof PoolElementStructurePiece p && p.getElement().toString().contains(LIBRARY);
    }

    /** Where the key's chest stands in the library {@code piece}. */
    public static BlockPos keyChest(PoolElementStructurePiece piece) {
        return KEY_CHEST.rotate(piece.getRotation()).offset(piece.getPosition());
    }
}
