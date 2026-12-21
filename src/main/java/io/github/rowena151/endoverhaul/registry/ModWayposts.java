package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.structure.WaypostPiece;
import io.github.rowena151.endoverhaul.structure.WaypostStructure;
import io.github.rowena151.endoverhaul.worldgen.WaypostPlacement;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The Wayposts on the Ribbons (Dec 21): structure type, piece and placement. */
public final class ModWayposts {
    private ModWayposts() {}

    public static final DeferredRegister<StructureType<?>> TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, EndOverhaul.MODID);
    public static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, EndOverhaul.MODID);
    public static final DeferredRegister<StructurePlacementType<?>> PLACEMENTS = DeferredRegister.create(Registries.STRUCTURE_PLACEMENT, EndOverhaul.MODID);

    public static final DeferredHolder<StructureType<?>, StructureType<WaypostStructure>> WAYPOST_STRUCTURE =
            TYPES.register("waypost", () -> () -> WaypostStructure.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> WAYPOST_PIECE =
            PIECES.register("waypost", () -> (StructurePieceType) WaypostPiece::new);
    public static final DeferredHolder<StructurePlacementType<?>, StructurePlacementType<WaypostPlacement>> WAYPOST_PLACEMENT =
            PLACEMENTS.register("waypost", () -> () -> WaypostPlacement.CODEC);

    public static void register(IEventBus bus) {
        TYPES.register(bus);
        PIECES.register(bus);
        PLACEMENTS.register(bus);
    }
}
