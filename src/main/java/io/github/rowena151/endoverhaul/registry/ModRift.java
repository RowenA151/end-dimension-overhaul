package io.github.rowena151.endoverhaul.registry;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.RiftGateBlock;
import io.github.rowena151.endoverhaul.block.RiftGateBlockEntity;
import io.github.rowena151.endoverhaul.block.XpAltarBlock;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.rift.RiftGates;
import io.github.rowena151.endoverhaul.rift.RiftHalfData;
import io.github.rowena151.endoverhaul.structure.XpAltarPiece;
import io.github.rowena151.endoverhaul.structure.XpAltarStructure;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Registrations for M2: Rift Gates, their item data, the XP Altar and its structure, and the recipe toggle. */
public final class ModRift {
    private ModRift() {}

    public static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(EndOverhaul.MODID);
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<RiftHalfData>> RIFT_HALF =
            COMPONENTS.registerComponentType("rift_half", b -> b.persistent(RiftHalfData.CODEC).networkSynchronized(RiftHalfData.STREAM_CODEC));
    /** The satellite (lattice ref) a Trial Key returned by a ruin vault belongs to. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> KEY_SATELLITE =
            COMPONENTS.registerComponentType("key_satellite", b -> b.persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> SEVERED_BY =
            COMPONENTS.registerComponentType("severed_by", b -> b.persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8));

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(EndOverhaul.MODID);
    public static final DeferredBlock<RiftGateBlock> RIFT_GATE = BLOCKS.register("rift_gate",
            () -> new RiftGateBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).requiresCorrectToolForDrops()
                    .strength(30.0F, 3600000.0F).sound(SoundType.LODESTONE).lightLevel(s -> s.getValue(RiftGateBlock.CHAINED) ? 3 : s.getValue(RiftGateBlock.ASLEEP) ? 0 : 10)
                    .noLootTable().pushReaction(PushReaction.BLOCK)));
    public static final DeferredBlock<XpAltarBlock> XP_ALTAR = BLOCKS.register("xp_altar",
            () -> new XpAltarBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).requiresCorrectToolForDrops()
                    .strength(50.0F, 1200.0F).sound(SoundType.SCULK_CATALYST).lightLevel(s -> 6).pushReaction(PushReaction.BLOCK)));
    /** Seeped Sculk: what First Liquid grows near an XP Altar. Altar fuel only: it drops nothing, even with Silk Touch. */
    public static final DeferredBlock<Block> SEEPED_SCULK = BLOCKS.register("seeped_sculk",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(0.2F).sound(SoundType.SCULK).noLootTable()));

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, EndOverhaul.MODID);
    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RiftGateBlockEntity>> RIFT_GATE_BE =
            BLOCK_ENTITIES.register("rift_gate", () -> BlockEntityType.Builder.of(RiftGateBlockEntity::new, RIFT_GATE.get()).build(null));

    public static final DeferredRegister<StructureType<?>> STRUCTURE_TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, EndOverhaul.MODID);
    public static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, EndOverhaul.MODID);
    public static final DeferredHolder<StructureType<?>, StructureType<XpAltarStructure>> XP_ALTAR_STRUCTURE =
            STRUCTURE_TYPES.register("xp_altar", () -> () -> XpAltarStructure.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> XP_ALTAR_PIECE =
            PIECES.register("xp_altar", () -> (StructurePieceType) XpAltarPiece::new);

    /** Recipe condition {@code endoverhaul:rift_recipe_enabled}: the config switch for the Rift Gate recipe. */
    public record RecipeEnabled() implements ICondition {
        public static final MapCodec<RecipeEnabled> CODEC = MapCodec.unit(new RecipeEnabled());

        @Override
        public boolean test(IContext ctx) {
            return EndOverhaulConfig.riftRecipeEnabled();
        }

        @Override
        public MapCodec<? extends ICondition> codec() {
            return CODEC;
        }
    }

    public static final DeferredRegister<MapCodec<? extends ICondition>> CONDITIONS =
            DeferredRegister.create(NeoForgeRegistries.Keys.CONDITION_CODECS, EndOverhaul.MODID);
    public static final DeferredHolder<MapCodec<? extends ICondition>, MapCodec<RecipeEnabled>> RECIPE_ENABLED =
            CONDITIONS.register("rift_recipe_enabled", () -> RecipeEnabled.CODEC);

    static {
        CONDITIONS.register("map_icons", () -> io.github.rowena151.endoverhaul.compat.maps.PortalMarks.IconsReady.CODEC);
    }

    public static void register(IEventBus bus) {
        COMPONENTS.register(bus);
        BLOCKS.register(bus);
        BLOCK_ENTITIES.register(bus);
        STRUCTURE_TYPES.register(bus);
        PIECES.register(bus);
        CONDITIONS.register(bus);
        RiftGates.register();
        io.github.rowena151.endoverhaul.rift.RiftExtraGates.register();
    }
}
