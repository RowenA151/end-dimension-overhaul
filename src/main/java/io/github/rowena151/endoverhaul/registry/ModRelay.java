package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.EnderRelayBlock;
import io.github.rowena151.endoverhaul.relay.EnderRelays;
import io.github.rowena151.endoverhaul.relay.VillageRelays;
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

/** The Ender Relay (docs/10): block, its End shrine, and its place in villages. */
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

    /** Generated, never crafted: unbreakable in survival, like a vault, so a shared drop point cannot be torn out. */
    public static final DeferredBlock<EnderRelayBlock> ENDER_RELAY = BLOCKS.register("ender_relay",
            () -> new EnderRelayBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).instrument(NoteBlockInstrument.BASEDRUM)
                    .strength(-1.0F, 3600000.0F).noLootTable().sound(SoundType.STONE).lightLevel(s -> 7).pushReaction(PushReaction.BLOCK)));
    public static final DeferredItem<BlockItem> ENDER_RELAY_ITEM = ITEMS.registerSimpleBlockItem(ENDER_RELAY);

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
        EnderRelays.register();
        io.github.rowena151.endoverhaul.relay.RelayView.register(bus);
        bus.addListener((net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == net.minecraft.world.item.CreativeModeTabs.TOOLS_AND_UTILITIES) e.accept(ENDER_BUNDLE.get());
        });
        VillageRelays.register();
    }
}
