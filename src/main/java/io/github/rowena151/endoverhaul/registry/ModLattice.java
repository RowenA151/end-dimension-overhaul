package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.LatticePortalBlock;
import io.github.rowena151.endoverhaul.structure.LatticeGatePiece;
import io.github.rowena151.endoverhaul.structure.LatticeGateStructure;
import io.github.rowena151.endoverhaul.travel.LatticeTravel;
import io.github.rowena151.endoverhaul.travel.LatticeTrip;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Lattice Gates and the Lattice (docs/07). */
public final class ModLattice {
    private ModLattice() {}

    public static final ResourceKey<Level> LATTICE = ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath(EndOverhaul.MODID, "lattice"));

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(EndOverhaul.MODID);
    public static final DeferredRegister<StructureType<?>> TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, EndOverhaul.MODID);
    public static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, EndOverhaul.MODID);
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, EndOverhaul.MODID);

    public static final DeferredBlock<LatticePortalBlock> LATTICE_PORTAL = BLOCKS.register("lattice_portal",
            () -> new LatticePortalBlock(BlockBehaviour.Properties.of().noCollission().strength(-1.0F, 3600000.0F).noLootTable()
                    .sound(SoundType.GLASS).lightLevel(s -> 11).pushReaction(PushReaction.BLOCK)));

    public static final DeferredHolder<StructureType<?>, StructureType<LatticeGateStructure>> GATE_STRUCTURE =
            TYPES.register("lattice_gate", () -> () -> LatticeGateStructure.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> GATE_PIECE =
            PIECES.register("lattice_gate", () -> (StructurePieceType) LatticeGatePiece::new);

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<LatticeTrip>> TRIP = ATTACHMENTS.register("lattice_trip",
            () -> AttachmentType.builder(() -> LatticeTrip.NONE).serialize(LatticeTrip.CODEC).build());

    /** The star a player aimed at through a First-sight spyglass: their travel target (sky.StarLock). */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<io.github.rowena151.endoverhaul.sky.StarLock>> STAR_LOCK = ATTACHMENTS.register("star_lock",
            () -> AttachmentType.builder(() -> io.github.rowena151.endoverhaul.sky.StarLock.NONE).serialize(io.github.rowena151.endoverhaul.sky.StarLock.CODEC).build());

    /** Who threw a Drifting Ender Eye, so it comes back to them when its flight ends. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<java.util.UUID>> DRIFT_OWNER = ATTACHMENTS.register("drift_owner",
            () -> AttachmentType.builder(() -> new java.util.UUID(0L, 0L)).serialize(net.minecraft.core.UUIDUtil.CODEC).build());

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        TYPES.register(bus);
        PIECES.register(bus);
        ATTACHMENTS.register(bus);
        bus.addListener((net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent e) -> e.registrar("1").optional()
                .playToClient(io.github.rowena151.endoverhaul.travel.LatticeView.TYPE, io.github.rowena151.endoverhaul.travel.LatticeView.STREAM_CODEC,
                        (v, ctx) -> io.github.rowena151.endoverhaul.travel.LatticeView.receive(v, ctx.player().level().getGameTime())));
        LatticeTravel.register();
    }
}
