package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.structure.ArrivalRoomPiece;
import io.github.rowena151.endoverhaul.structure.ArrivalRoomStructure;
import io.github.rowena151.endoverhaul.structure.ThresholdRuinPiece;
import io.github.rowena151.endoverhaul.structure.ThresholdRuinStructure;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModStructures {
    private ModStructures() {}

    public static final DeferredRegister<StructureType<?>> TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, EndOverhaul.MODID);
    public static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, EndOverhaul.MODID);

    public static final DeferredHolder<StructureType<?>, StructureType<ThresholdRuinStructure>> THRESHOLD_RUIN =
            TYPES.register("threshold_ruin", () -> () -> ThresholdRuinStructure.CODEC);
    public static final DeferredHolder<StructureType<?>, StructureType<ArrivalRoomStructure>> ARRIVAL_ROOM =
            TYPES.register("arrival_room", () -> () -> ArrivalRoomStructure.CODEC);

    public static final DeferredHolder<StructurePieceType, StructurePieceType> THRESHOLD_RUIN_PIECE =
            PIECES.register("threshold_ruin", () -> (StructurePieceType) ThresholdRuinPiece::new);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> THRESHOLD_RUIN_WING_PIECE =
            PIECES.register("threshold_ruin_wing", () -> (StructurePieceType) io.github.rowena151.endoverhaul.structure.ThresholdRuinWingPiece::new);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> ARRIVAL_ROOM_PIECE =
            PIECES.register("arrival_room", () -> (StructurePieceType) ArrivalRoomPiece::new);

    public static void register(IEventBus bus) {
        TYPES.register(bus);
        PIECES.register(bus);
    }
}
