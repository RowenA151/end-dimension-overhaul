package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.EnderRelayBlock;
import io.github.rowena151.endoverhaul.block.EnderRelayBlockEntity;
import io.github.rowena151.endoverhaul.relay.EnderRelays;
import io.github.rowena151.endoverhaul.structure.EnderRelayPiece;
import io.github.rowena151.endoverhaul.structure.EnderRelayStructure;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The Ender Relay (docs/10): block and its End shrine. */
public final class ModRelay {
    private ModRelay() {}

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(EndOverhaul.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);
    public static final DeferredRegister<StructureType<?>> TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, EndOverhaul.MODID);
    public static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, EndOverhaul.MODID);
    public static final DeferredRegister<net.neoforged.neoforge.attachment.AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(net.neoforged.neoforge.registries.NeoForgeRegistries.ATTACHMENT_TYPES, EndOverhaul.MODID);

    /** A player's own Relay store, kept through death like the ender chest. */
    public static final DeferredHolder<net.neoforged.neoforge.attachment.AttachmentType<?>, net.neoforged.neoforge.attachment.AttachmentType<io.github.rowena151.endoverhaul.relay.RelayStore>> PERSONAL_STORE =
            ATTACHMENTS.register("relay_store", () -> net.neoforged.neoforge.attachment.AttachmentType.builder(() -> new io.github.rowena151.endoverhaul.relay.RelayStore())
                    .serialize(io.github.rowena151.endoverhaul.relay.RelayStore.CODEC).copyOnDeath().build());

    /** A found (generated) Relay: slow to break and gone when broken, like a vault; what its domain stores stays with the other Relays. */
    public static final DeferredBlock<EnderRelayBlock> ENDER_RELAY = BLOCKS.register("ender_relay",
            () -> new EnderRelayBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).instrument(NoteBlockInstrument.BASEDRUM)
                    .strength(Sturdy.HARDNESS, Sturdy.BLAST).noLootTable().sound(SoundType.STONE).lightLevel(s -> 7).noOcclusion().pushReaction(PushReaction.BLOCK)));
    public static final DeferredItem<BlockItem> ENDER_RELAY_ITEM = ITEMS.registerSimpleBlockItem(ENDER_RELAY);
    /**
     * A player-made Relay: the same drop point (it joins whatever pool its spot uses), but a separate block so it can
     * have a hardness and drop itself while generated Relays keep strength -1. Drills, quarries and explosions read
     * the block's destroy speed, so one shared block could never be both mineable and safe from them.
     */
    public static final DeferredBlock<EnderRelayBlock> CRAFTED_ENDER_RELAY = BLOCKS.register("crafted_ender_relay",
            () -> new EnderRelayBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).instrument(NoteBlockInstrument.BASEDRUM)
                    .requiresCorrectToolForDrops().strength(22.5F, 600.0F).sound(SoundType.STONE).lightLevel(s -> 7).noOcclusion().pushReaction(PushReaction.BLOCK)));
    public static final DeferredItem<BlockItem> CRAFTED_ENDER_RELAY_ITEM = ITEMS.registerSimpleBlockItem(CRAFTED_ENDER_RELAY);
    public static final DeferredRegister<net.minecraft.world.level.block.entity.BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, EndOverhaul.MODID);
    public static final DeferredHolder<net.minecraft.world.level.block.entity.BlockEntityType<?>, net.minecraft.world.level.block.entity.BlockEntityType<EnderRelayBlockEntity>> ENDER_RELAY_BE =
            BLOCK_ENTITIES.register("ender_relay", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(EnderRelayBlockEntity::new, ENDER_RELAY.get(), CRAFTED_ENDER_RELAY.get()).build(null));

    /** Relays as points of interest, so a First coming to the Overworld finds one near a player without a block search (docs/07). */
    public static final DeferredRegister<net.minecraft.world.entity.ai.village.poi.PoiType> POI_TYPES =
            DeferredRegister.create(Registries.POINT_OF_INTEREST_TYPE, EndOverhaul.MODID);
    public static final net.minecraft.resources.ResourceKey<net.minecraft.world.entity.ai.village.poi.PoiType> RELAY_POI =
            net.minecraft.resources.ResourceKey.create(Registries.POINT_OF_INTEREST_TYPE, EndOverhaul.id("ender_relay"));
    public static final DeferredHolder<net.minecraft.world.entity.ai.village.poi.PoiType, net.minecraft.world.entity.ai.village.poi.PoiType> RELAY_POI_TYPE =
            POI_TYPES.register("ender_relay", () -> new net.minecraft.world.entity.ai.village.poi.PoiType(com.google.common.collect.ImmutableSet.<net.minecraft.world.level.block.state.BlockState>builder()
                    .addAll(ENDER_RELAY.get().getStateDefinition().getPossibleStates()).addAll(CRAFTED_ENDER_RELAY.get().getStateDefinition().getPossibleStates()).build(), 0, 1));

    /** A carried Relay on the personal pool (docs/10); crafted like a bundle (rabbit hide and string; the vanilla Bundle is feature-flagged in 1.21.1) around an Echo Shard and a First fragment. */
    public static final DeferredItem<io.github.rowena151.endoverhaul.relay.EnderBundleItem> ENDER_BUNDLE = ITEMS.register("ender_bundle",
            () -> new io.github.rowena151.endoverhaul.relay.EnderBundleItem(new net.minecraft.world.item.Item.Properties().stacksTo(1)
                    .rarity(net.minecraft.world.item.Rarity.UNCOMMON)));

    public static final DeferredHolder<StructureType<?>, StructureType<EnderRelayStructure>> RELAY_STRUCTURE =
            TYPES.register("ender_relay", () -> () -> EnderRelayStructure.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> RELAY_PIECE =
            PIECES.register("ender_relay", () -> (StructurePieceType) EnderRelayPiece::new);

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        TYPES.register(bus);
        PIECES.register(bus);
        ATTACHMENTS.register(bus);
        POI_TYPES.register(bus);
        BLOCK_ENTITIES.register(bus);
        EnderRelays.register();
        io.github.rowena151.endoverhaul.relay.RelayView.register(bus);
    }
}
