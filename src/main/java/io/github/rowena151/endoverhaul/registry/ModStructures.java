package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.structure.ArrivalRoomPiece;
import io.github.rowena151.endoverhaul.structure.ArrivalRoomStructure;
import io.github.rowena151.endoverhaul.structure.KeeperDungeonPiece;
import io.github.rowena151.endoverhaul.structure.KeeperDungeonStructure;
import io.github.rowena151.endoverhaul.structure.StrongholdCampPiece;
import io.github.rowena151.endoverhaul.structure.ThresholdStrongholdPiece;
import io.github.rowena151.endoverhaul.structure.ThresholdStrongholdStructure;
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

    public static final DeferredHolder<StructureType<?>, StructureType<ThresholdStrongholdStructure>> THRESHOLD_STRONGHOLD =
            TYPES.register("threshold_stronghold", () -> () -> ThresholdStrongholdStructure.CODEC);
    public static final DeferredHolder<StructureType<?>, StructureType<KeeperDungeonStructure>> KEEPER_DUNGEON =
            TYPES.register("keeper_dungeon", () -> () -> KeeperDungeonStructure.CODEC);
    public static final DeferredHolder<StructureType<?>, StructureType<ArrivalRoomStructure>> ARRIVAL_ROOM =
            TYPES.register("arrival_room", () -> () -> ArrivalRoomStructure.CODEC);

    public static final DeferredHolder<StructureType<?>, StructureType<io.github.rowena151.endoverhaul.structure.RiftOutpostStructure>> RIFT_OUTPOST =
            TYPES.register("rift_outpost", () -> () -> io.github.rowena151.endoverhaul.structure.RiftOutpostStructure.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> RIFT_WAYSTONE_PIECE =
            PIECES.register("rift_waystone", () -> (StructurePieceType) io.github.rowena151.endoverhaul.structure.RiftWaystonePiece::new);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> RIFT_CRYPT_PIECE =
            PIECES.register("rift_crypt", () -> (StructurePieceType) io.github.rowena151.endoverhaul.structure.RiftCryptPiece::new);

    public static final DeferredHolder<StructurePieceType, StructurePieceType> THRESHOLD_STRONGHOLD_PIECE =
            PIECES.register("threshold_stronghold", () -> (StructurePieceType) ThresholdStrongholdPiece::new);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> STRONGHOLD_CAMP_PIECE =
            PIECES.register("stronghold_camp", () -> (StructurePieceType) StrongholdCampPiece::new);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> KEEPER_DUNGEON_PIECE =
            PIECES.register("keeper_dungeon", () -> (StructurePieceType) KeeperDungeonPiece::new);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> ARRIVAL_ROOM_PIECE =
            PIECES.register("arrival_room", () -> (StructurePieceType) ArrivalRoomPiece::new);
    /** The arrival court beside a satellite's arrival room: the First's old landing, the Lattice Gate ruins' stones (docs/03). */
    public static final DeferredHolder<StructurePieceType, StructurePieceType> ARRIVAL_COURT_PIECE =
            PIECES.register("arrival_court", () -> (StructurePieceType) io.github.rowena151.endoverhaul.structure.ArrivalCourtPiece::new);

    public static void register(IEventBus bus) {
        TYPES.register(bus);
        PIECES.register(bus);
    }
}
