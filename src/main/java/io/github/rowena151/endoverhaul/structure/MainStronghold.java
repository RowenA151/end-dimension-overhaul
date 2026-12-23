package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.compat.BetterStrongholds;
import io.github.rowena151.endoverhaul.compat.TavernStrongholds;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.structures.StrongholdPieces;
import net.minecraft.world.level.storage.loot.LootTable;

/** The main stronghold at a cluster's centre: vanilla's, YUNG's where Better Strongholds is installed, or Dungeons and Taverns' where its overhaul is (it keeps vanilla's id). */
public final class MainStronghold {
    private MainStronghold() {}

    /** What the chest in its portal room holds: a Rift Gate pair, the Eyrie route's way home (docs/03). */
    public static final ResourceKey<LootTable> PORTAL_ROOM_LOOT = ResourceKey.create(Registries.LOOT_TABLE, EndOverhaul.id("chests/stronghold_portal_room"));

    /** The structure that stands at the cluster centres. */
    public static ResourceKey<Structure> key() {
        return BetterStrongholds.loaded() ? BetterStrongholds.STRONGHOLD : BuiltinStructures.STRONGHOLD;
    }

    /** Says so once in the log when another data pack has put the main strongholds somewhere else than the clusters' centres. */
    public static void checkPlacement(net.minecraft.core.RegistryAccess access) {
        var set = access.registryOrThrow(Registries.STRUCTURE_SET).get(net.minecraft.world.level.levelgen.structure.BuiltinStructureSets.STRONGHOLDS);
        if (set == null || !(set.placement() instanceof io.github.rowena151.endoverhaul.worldgen.ClusterStructurePlacement))
            EndOverhaul.LOGGER.error("Another data pack replaces minecraft:strongholds, so the main strongholds no longer stand at the clusters' centres"
                    + " and their portals and maps won't match the End. Load End Overhaul's data above it, or use that pack's mod version.");
    }

    /** Cluster {@code c}'s main stronghold (its start is in the cluster centre's chunk), or null. */
    public static StructureStart start(ServerLevel ow, Cluster c) {
        Structure stronghold = ow.registryAccess().registryOrThrow(Registries.STRUCTURE).get(key());
        if (stronghold == null) return null;
        StructureStart start = ow.getChunk(c.centerX() >> 4, c.centerZ() >> 4, ChunkStatus.STRUCTURE_STARTS).getStartForStructure(stronghold);
        return start != null && start.isValid() ? start : null;
    }

    /** The portal room of cluster {@code c}'s main stronghold, or null. */
    public static BoundingBox portalRoom(ServerLevel ow, Cluster c) {
        StructureStart start = start(ow, c);
        if (start == null) return null;
        for (StructurePiece piece : start.getPieces())
            if (piece instanceof StrongholdPieces.PortalRoom || BetterStrongholds.isPortalRoom(piece) || TavernStrongholds.isPortalRoom(piece)) return piece.getBoundingBox();
        return null;
    }
}
