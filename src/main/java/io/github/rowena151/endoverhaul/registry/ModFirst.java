package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.VoidWellBlock;
import io.github.rowena151.endoverhaul.entity.TheFirst;
import io.github.rowena151.endoverhaul.item.TooltipItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The First (docs/07): the creature, their Void Well, and what the well gives. */
public final class ModFirst {
    private ModFirst() {}

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, EndOverhaul.MODID);
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(EndOverhaul.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<TheFirst>> THE_FIRST = ENTITIES.register("the_first",
            () -> EntityType.Builder.of(TheFirst::new, MobCategory.CREATURE).sized(0.7F, 3.4F).eyeHeight(3.1F).clientTrackingRange(10).build("the_first"));

    public static final DeferredBlock<VoidWellBlock> VOID_WELL = BLOCKS.register("void_well",
            () -> new VoidWellBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(Sturdy.HARDNESS, Sturdy.BLAST).noLootTable()
                    .sound(SoundType.SCULK).lightLevel(s -> 3).pushReaction(PushReaction.BLOCK).noOcclusion()));

    public static final DeferredItem<BlockItem> VOID_WELL_ITEM = ITEMS.registerSimpleBlockItem(VOID_WELL);
    /** End Respawn Anchor (docs/08): a diamond pickaxe mines it; it glows brighter with each charge. */
    public static final DeferredBlock<io.github.rowena151.endoverhaul.block.EndRespawnAnchorBlock> END_RESPAWN_ANCHOR = BLOCKS.register("end_respawn_anchor",
            () -> new io.github.rowena151.endoverhaul.block.EndRespawnAnchorBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK)
                    .requiresCorrectToolForDrops().strength(50.0F, 1200.0F).sound(SoundType.SCULK_CATALYST)
                    .lightLevel(s -> net.minecraft.world.level.block.RespawnAnchorBlock.getScaledChargeLevel(s, 15))));
    public static final DeferredItem<BlockItem> END_RESPAWN_ANCHOR_ITEM = ITEMS.register("end_respawn_anchor",
            () -> new BlockItem(END_RESPAWN_ANCHOR.get(), new Item.Properties().rarity(Rarity.RARE)));
    /** Slow to mine, dropping nothing, and explosion-proof (docs/07). */
    public static final DeferredBlock<io.github.rowena151.endoverhaul.block.WellHeartBlock> WELL_HEART = BLOCKS.register("well_heart",
            () -> new io.github.rowena151.endoverhaul.block.WellHeartBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).strength(Sturdy.HARDNESS, Sturdy.BLAST)
                    .noLootTable().sound(SoundType.SCULK_CATALYST).lightLevel(s -> 6).pushReaction(PushReaction.BLOCK)));
    public static final DeferredItem<BlockItem> WELL_HEART_ITEM = ITEMS.register("well_heart",
            () -> new BlockItem(WELL_HEART.get(), new Item.Properties().rarity(Rarity.RARE)) {
                @Override
                public void appendHoverText(net.minecraft.world.item.ItemStack stack, TooltipContext ctx, java.util.List<net.minecraft.network.chat.Component> lines,
                                            net.minecraft.world.item.TooltipFlag flag) {
                    lines.add(net.minecraft.network.chat.Component.translatable("tooltip.endoverhaul.well_heart").withStyle(net.minecraft.ChatFormatting.GRAY));
                }
            });
    public static final DeferredRegister<net.minecraft.world.level.block.entity.BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, EndOverhaul.MODID);
    public static final DeferredHolder<net.minecraft.world.level.block.entity.BlockEntityType<?>, net.minecraft.world.level.block.entity.BlockEntityType<io.github.rowena151.endoverhaul.block.WellHeartBlockEntity>> WELL_HEART_ENTITY =
            BLOCK_ENTITIES.register("well_heart", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(
                    io.github.rowena151.endoverhaul.block.WellHeartBlockEntity::new, WELL_HEART.get()).build(null));
    /** Progress of each player's slow bottling from a well's cloud. */
    public static final DeferredRegister<net.neoforged.neoforge.attachment.AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(net.neoforged.neoforge.registries.NeoForgeRegistries.ATTACHMENT_TYPES, EndOverhaul.MODID);
    public static final DeferredHolder<net.neoforged.neoforge.attachment.AttachmentType<?>, net.neoforged.neoforge.attachment.AttachmentType<Integer>> CLOUD_GATHERED =
            ATTACHMENTS.register("cloud_gathered", () -> net.neoforged.neoforge.attachment.AttachmentType.builder(() -> 0).serialize(com.mojang.serialization.Codec.INT).build());
    public static final DeferredRegister<net.minecraft.world.level.levelgen.structure.StructureType<?>> TYPES =
            DeferredRegister.create(Registries.STRUCTURE_TYPE, EndOverhaul.MODID);
    public static final DeferredRegister<net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType> PIECES =
            DeferredRegister.create(Registries.STRUCTURE_PIECE, EndOverhaul.MODID);
    public static final DeferredHolder<net.minecraft.world.level.levelgen.structure.StructureType<?>, net.minecraft.world.level.levelgen.structure.StructureType<io.github.rowena151.endoverhaul.structure.FirstWellStructure>> VILLAGE_STRUCTURE =
            TYPES.register("first_well", () -> () -> io.github.rowena151.endoverhaul.structure.FirstWellStructure.CODEC);
    public static final DeferredHolder<net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType, net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType> VILLAGE_PIECE =
            PIECES.register("first_well", () -> (net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType) io.github.rowena151.endoverhaul.structure.FirstWellPiece::new);
    public static final DeferredItem<io.github.rowena151.endoverhaul.first.FirstLiquidItem> FIRST_LIQUID = ITEMS.register("first_liquid",
            () -> new io.github.rowena151.endoverhaul.first.FirstLiquidItem(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON).craftRemainder(net.minecraft.world.item.Items.GLASS_BOTTLE)));
    /** Unseals into First Liquid, or charges an End Respawn Anchor fully (audit 2026-12-17). */
    public static final DeferredItem<io.github.rowena151.endoverhaul.first.SealedFirstLiquidItem> SEALED_FIRST_LIQUID = ITEMS.register("sealed_first_liquid",
            () -> new io.github.rowena151.endoverhaul.first.SealedFirstLiquidItem(new Item.Properties().stacksTo(16).rarity(Rarity.RARE).craftRemainder(net.minecraft.world.item.Items.GLASS_BOTTLE)));
    public static final DeferredItem<TooltipItem> ARCHITECTURAL_FRAGMENT = ITEMS.register("architectural_fragment",
            () -> new TooltipItem(new Item.Properties().rarity(Rarity.UNCOMMON)));
    /** What a rite at a First totem sometimes brings (1.0.0): a keepsake; carried, the First are kinder to its bearer's offerings. */
    public static final DeferredItem<TooltipItem> FIRST_TRINKET = ITEMS.register("first_trinket",
            () -> new TooltipItem(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<DeferredSpawnEggItem> THE_FIRST_SPAWN_EGG = ITEMS.register("the_first_spawn_egg",
            () -> new DeferredSpawnEggItem(THE_FIRST, 0x1B1F24, 0x2FD6C8, new Item.Properties()) {
                @Override
                public void appendHoverText(net.minecraft.world.item.ItemStack stack, TooltipContext ctx, java.util.List<net.minecraft.network.chat.Component> lines,
                                            net.minecraft.world.item.TooltipFlag flag) {
                    lines.add(net.minecraft.network.chat.Component.translatable("tooltip.endoverhaul.the_first_spawn_egg").withStyle(net.minecraft.ChatFormatting.GRAY));
                }
            });

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BLOCK_ENTITIES.register(bus);
        ATTACHMENTS.register(bus);
        TYPES.register(bus);
        PIECES.register(bus);
        // After the mod's other bottling (Void Tears, Breath), which take precedence.
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOW, io.github.rowena151.endoverhaul.first.WellCloud::onUse);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.HIGH, true, (net.neoforged.neoforge.event.entity.living.LivingDropsEvent e) -> io.github.rowena151.endoverhaul.first.AnchorDeaths.onDrops(e, false));
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOW, true, (net.neoforged.neoforge.event.entity.living.LivingDropsEvent e) -> io.github.rowena151.endoverhaul.first.AnchorDeaths.onDrops(e, true));
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(io.github.rowena151.endoverhaul.first.Colonies::onLevelTick);
        // A First now and then visits the Overworld (docs/07); mobs take no notice of it.
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(io.github.rowena151.endoverhaul.first.Pilgrims::onLevelTick);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(io.github.rowena151.endoverhaul.first.Pilgrims::onChangeTarget);
        bus.addListener((EntityAttributeCreationEvent e) -> e.put(THE_FIRST.get(), TheFirst.createAttributes().build()));
    }
}
