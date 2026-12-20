package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.structure.ObsidianQuarryPiece;
import io.github.rowena151.endoverhaul.structure.ObsidianQuarryStructure;
import io.github.rowena151.endoverhaul.worldgen.QuarryPlacement;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The First's quarries in the Obsidian Wastes (w4 ticket C): structure type, piece and placement. */
public final class ModQuarry {
    private ModQuarry() {}

    public static final DeferredRegister<StructureType<?>> TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, EndOverhaul.MODID);
    public static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, EndOverhaul.MODID);
    public static final DeferredRegister<StructurePlacementType<?>> PLACEMENTS = DeferredRegister.create(Registries.STRUCTURE_PLACEMENT, EndOverhaul.MODID);

    public static final DeferredHolder<StructureType<?>, StructureType<ObsidianQuarryStructure>> QUARRY_STRUCTURE =
            TYPES.register("obsidian_quarry", () -> () -> ObsidianQuarryStructure.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> QUARRY_PIECE =
            PIECES.register("obsidian_quarry", () -> (StructurePieceType) ObsidianQuarryPiece::new);
    public static final DeferredHolder<StructurePlacementType<?>, StructurePlacementType<QuarryPlacement>> QUARRY_PLACEMENT =
            PLACEMENTS.register("obsidian_quarry", () -> () -> QuarryPlacement.CODEC);

    public static void register(IEventBus bus) {
        TYPES.register(bus);
        PIECES.register(bus);
        PLACEMENTS.register(bus);
    }
}
