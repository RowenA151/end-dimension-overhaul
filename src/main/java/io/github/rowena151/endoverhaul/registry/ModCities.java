package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.city.CityDecayProcessor;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registrations for End Cities in two states (build step 26). */
public final class ModCities {
    private ModCities() {}

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(EndOverhaul.MODID);
    public static final DeferredBlock<io.github.rowena151.endoverhaul.block.TooltipBlock> CRUMBLED_PURPUR = BLOCKS.register("crumbled_purpur",
            () -> new io.github.rowena151.endoverhaul.block.TooltipBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_MAGENTA)
                    .requiresCorrectToolForDrops().strength(1.0F, 4.0F).sound(SoundType.TUFF)));
    // The purpur family's other shapes, crumbled: a decaying city's stairs, slabs and pillars wear down into these.
    public static final DeferredBlock<net.minecraft.world.level.block.SlabBlock> CRUMBLED_PURPUR_SLAB = BLOCKS.register("crumbled_purpur_slab",
            () -> new net.minecraft.world.level.block.SlabBlock(crumbled()));
    public static final DeferredBlock<net.minecraft.world.level.block.StairBlock> CRUMBLED_PURPUR_STAIRS = BLOCKS.register("crumbled_purpur_stairs",
            () -> new net.minecraft.world.level.block.StairBlock(CRUMBLED_PURPUR.get().defaultBlockState(), crumbled()));
    public static final DeferredBlock<net.minecraft.world.level.block.RotatedPillarBlock> CRUMBLED_PURPUR_PILLAR = BLOCKS.register("crumbled_purpur_pillar",
            () -> new net.minecraft.world.level.block.RotatedPillarBlock(crumbled()));

    private static BlockBehaviour.Properties crumbled() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_MAGENTA).requiresCorrectToolForDrops().strength(1.0F, 4.0F).sound(SoundType.TUFF);
    }

    /** Crumbled Purpur in any of its shapes. */
    public static boolean isCrumbled(net.minecraft.world.level.block.state.BlockState s) {
        return s.is(CRUMBLED_PURPUR.get()) || s.is(CRUMBLED_PURPUR_SLAB.get()) || s.is(CRUMBLED_PURPUR_STAIRS.get()) || s.is(CRUMBLED_PURPUR_PILLAR.get());
    }

    /**
     * What a purpur block of any shape crumbles into, keeping its shape and the way it faces: a pillar its axis, stairs
     * and slabs their halves and corners. Null for anything that isn't purpur (a Domain City's amethyst pillars crumble
     * into the plain block: amethyst has no axis to keep).
     */
    @javax.annotation.Nullable
    public static net.minecraft.world.level.block.state.BlockState crumbledShape(net.minecraft.world.level.block.state.BlockState s) {
        if (s.is(net.minecraft.world.level.block.Blocks.PURPUR_BLOCK) || s.is(net.minecraft.world.level.block.Blocks.AMETHYST_BLOCK)) return CRUMBLED_PURPUR.get().defaultBlockState();
        if (s.is(net.minecraft.world.level.block.Blocks.PURPUR_PILLAR)) return CRUMBLED_PURPUR_PILLAR.get().withPropertiesOf(s);
        if (s.is(net.minecraft.world.level.block.Blocks.PURPUR_STAIRS)) return CRUMBLED_PURPUR_STAIRS.get().withPropertiesOf(s);
        if (s.is(net.minecraft.world.level.block.Blocks.PURPUR_SLAB)) return CRUMBLED_PURPUR_SLAB.get().withPropertiesOf(s);
        return null;
    }

    /** The other way round: crumbled purpur made whole, its shape and the way it faces kept; anything else as it is. */
    public static net.minecraft.world.level.block.state.BlockState wholeShape(net.minecraft.world.level.block.state.BlockState s) {
        if (s.is(CRUMBLED_PURPUR.get())) return net.minecraft.world.level.block.Blocks.PURPUR_BLOCK.defaultBlockState();
        if (s.is(CRUMBLED_PURPUR_PILLAR.get())) return net.minecraft.world.level.block.Blocks.PURPUR_PILLAR.withPropertiesOf(s);
        if (s.is(CRUMBLED_PURPUR_STAIRS.get())) return net.minecraft.world.level.block.Blocks.PURPUR_STAIRS.withPropertiesOf(s);
        if (s.is(CRUMBLED_PURPUR_SLAB.get())) return net.minecraft.world.level.block.Blocks.PURPUR_SLAB.withPropertiesOf(s);
        return s;
    }

    public static final DeferredBlock<io.github.rowena151.endoverhaul.block.FragmentRubbleBlock> FRAGMENT_RUBBLE = BLOCKS.register("fragment_rubble",
            () -> new io.github.rowena151.endoverhaul.block.FragmentRubbleBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_MAGENTA)
                    .strength(0.6F).sound(SoundType.TUFF).noOcclusion()));

    public static final DeferredRegister<StructureProcessorType<?>> PROCESSORS = DeferredRegister.create(Registries.STRUCTURE_PROCESSOR, EndOverhaul.MODID);
    public static final DeferredHolder<StructureProcessorType<?>, StructureProcessorType<CityDecayProcessor>> DECAY_PROCESSOR =
            PROCESSORS.register("city_decay", () -> () -> CityDecayProcessor.CODEC);

    public static final DeferredRegister<net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType> PIECES =
            DeferredRegister.create(Registries.STRUCTURE_PIECE, EndOverhaul.MODID);
    /** A Decaying City tower's top, leaning on its stump or fallen beside it. */
    public static final DeferredHolder<net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType, net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType> LEAN_PIECE =
            PIECES.register("city_lean", () -> (net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType) io.github.rowena151.endoverhaul.city.CityLeanPiece::new);
    /** A gravity lift up the altar's tower, or out to the End Ship. */
    public static final DeferredHolder<net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType, net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType> LIFT_PIECE =
            PIECES.register("city_lift", () -> (net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType) io.github.rowena151.endoverhaul.city.CityLiftPiece::new);
    /** A room of a city that is ours, not the game's. */
    public static final DeferredHolder<net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType, net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType> ROOM_PIECE =
            PIECES.register("city_room", () -> (net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType) io.github.rowena151.endoverhaul.city.CityRoomPiece::new);
    /** The trial hall under some cities. */
    public static final DeferredHolder<net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType, net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType> BEAM_PIECE =
            PIECES.register("city_beam", () -> (net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType) io.github.rowena151.endoverhaul.city.CityBeamPiece::new);

    public static final DeferredHolder<net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType, net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType> UNDERCROFT_PIECE =
            PIECES.register("city_undercroft", () -> (net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType) io.github.rowena151.endoverhaul.structure.CityUndercroftPiece::new);

    public static final DeferredRegister<net.neoforged.neoforge.attachment.AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(net.neoforged.neoforge.registries.NeoForgeRegistries.ATTACHMENT_TYPES, EndOverhaul.MODID);
    /** A chunk whose part of a Domain City has decayed at runtime (or held none to decay). */
    public static final java.util.function.Supplier<net.neoforged.neoforge.attachment.AttachmentType<Boolean>> CITY_DECAYED =
            ATTACHMENTS.register("city_decayed", () -> net.neoforged.neoforge.attachment.AttachmentType.builder(() -> false)
                    .serialize(com.mojang.serialization.Codec.BOOL).build());

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        PROCESSORS.register(bus);
        PIECES.register(bus);
        ATTACHMENTS.register(bus);
        io.github.rowena151.endoverhaul.city.CityRuntimeDecay.register();
        io.github.rowena151.endoverhaul.city.EndCities.register();
    }
}
