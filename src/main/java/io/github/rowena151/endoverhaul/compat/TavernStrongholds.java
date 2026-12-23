package io.github.rowena151.endoverhaul.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructurePiece;

/**
 * The Dungeons and Taverns Stronghold Overhaul (optional, mod id {@code mr_dungeons_andtavernsstrongholdoverhaul}). It
 * redefines {@code minecraft:stronghold} itself as a jigsaw that grows out from its portal room, and puts back vanilla's
 * rings. Our data pack loads after it, so its stronghold stands at each cluster's centre as our main one, and nowhere
 * else. Its portal room is known by its template's name, however the pack came in.
 */
public final class TavernStrongholds {
    private TavernStrongholds() {}

    private static final String PORTAL_ROOM = "minecraft:stronghold/stronghold_complexes/stronghold_portal_room]";
    /** Where the Rift Gate chest stands in the portal room's template: on the floor before the frame, left of the way in. */
    public static final BlockPos CHEST = new BlockPos(15, 5, 19);

    /** Whether {@code piece} is its portal room. */
    public static boolean isPortalRoom(StructurePiece piece) {
        return piece instanceof PoolElementStructurePiece p && p.getElement().toString().contains(PORTAL_ROOM);
    }
}
