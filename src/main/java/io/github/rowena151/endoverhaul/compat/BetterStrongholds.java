package io.github.rowena151.endoverhaul.compat;

import io.github.rowena151.endoverhaul.EndOverhaul;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.AddPackFindersEvent;

/**
 * YUNG's Better Strongholds (optional). It stops every vanilla stronghold and scatters its own, whose portals would lead
 * nowhere in particular. A bundled data pack, on whenever it is installed, puts its stronghold at each cluster's centre
 * in place of our main one, in any biome, and nowhere else; Eyes of Ender still find the Threshold Strongholds. Its
 * portal room is known by its template's name, so none of its classes are touched.
 */
public final class BetterStrongholds {
    private BetterStrongholds() {}

    public static final String MODID = "betterstrongholds";
    public static final ResourceKey<Structure> STRONGHOLD = ResourceKey.create(Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath(MODID, "stronghold"));
    private static final String PORTAL_ROOM = MODID + ":portal_rooms/portal_room";
    /** Where the Rift Gate chest stands in the portal room's template: on the walk in from the door, by the steps to the frame. */
    public static final BlockPos CHEST = new BlockPos(13, 4, 8);

    public static boolean loaded() {
        return ModList.get().isLoaded(MODID);
    }

    public static void register(IEventBus modBus) {
        modBus.addListener((AddPackFindersEvent e) -> {
            if (e.getPackType() == PackType.SERVER_DATA && loaded())
                e.addPackFinders(EndOverhaul.id("resourcepacks/better_strongholds"), PackType.SERVER_DATA,
                        Component.literal("End Overhaul: Better Strongholds"), PackSource.BUILT_IN, true, Pack.Position.TOP);
        });
    }

    /** How often a stronghold laid out without a portal room is tried again (a data pack may have taken the room out altogether). */
    public static final int RETRIES = 16;

    /** Whether {@code start} is one of its strongholds, laid out without its portal room. */
    public static boolean lacksPortalRoom(StructureStart start) {
        if (!loaded() || !start.isValid() || !(start.getPieces().getFirst() instanceof PoolElementStructurePiece first)
                || !first.getElement().toString().contains(MODID + ":")) return false;
        return start.getPieces().stream().noneMatch(BetterStrongholds::isPortalRoom);
    }

    /** Whether {@code piece} is its portal room. */
    public static boolean isPortalRoom(StructurePiece piece) {
        return piece instanceof PoolElementStructurePiece p && p.getElement().toString().contains(PORTAL_ROOM);
    }
}
