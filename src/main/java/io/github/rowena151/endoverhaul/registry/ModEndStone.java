package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.EndFurnaceBlock;
import io.github.rowena151.endoverhaul.block.EndFurnaceBlockEntity;
import io.github.rowena151.endoverhaul.block.FirstUrnBlock;
import io.github.rowena151.endoverhaul.block.FirstUrnBlockEntity;
import io.github.rowena151.endoverhaul.item.TooltipBlockItem;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * End Stone's own stone path (Rowen, 2026-12-17: "mining end stone should give end cobble and let you make bricks etc
 * following a standard stone path ... and be able to be made into a furnace, end furnace just a texture swap").
 * End Stone mined without Silk Touch drops End Cobblestone (data/minecraft/loot_table/blocks/end_stone.json), which
 * smelts back to End Stone. Vanilla's End Stone Bricks stay the brick step; this set fills the gaps round them the way
 * stone's set does: End Stone stairs and slab, the cobble's own and a mossy cobble (Breath Moss, the End's moss), and
 * cracked, chiseled and mossy End Stone Bricks. Eight End Cobblestone make an End Furnace: a furnace in every way but
 * its look. Recipes, tags and models: scripts/end-cobble-data.py; textures: scripts/end-cobble-textures.py.
 */
public final class ModEndStone {
    private ModEndStone() {}

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(EndOverhaul.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, EndOverhaul.MODID);

    /** Every block item of this set, in registration order. */
    public static final List<DeferredItem<BlockItem>> ALL = new ArrayList<>();

    private static <B extends Block> DeferredBlock<B> block(String id, Supplier<B> make) {
        DeferredBlock<B> b = BLOCKS.register(id, make);
        ALL.add(ITEMS.register(id, () -> new TooltipBlockItem(b.get(), new Item.Properties())));
        return b;
    }

    private static BlockBehaviour.Properties like(Block b) {
        return BlockBehaviour.Properties.ofFullCopy(b);
    }

    /** End Stone's strength and colour with cobblestone's feel (End Stone is a little harder than stone; keep that). */
    private static BlockBehaviour.Properties cobble() {
        return like(Blocks.END_STONE);
    }

    // ---- End Stone's own stairs and slab (stone has both, no wall)
    public static final DeferredBlock<StairBlock> END_STONE_STAIRS = block("end_stone_stairs",
            () -> new StairBlock(Blocks.END_STONE.defaultBlockState(), like(Blocks.END_STONE)));
    public static final DeferredBlock<SlabBlock> END_STONE_SLAB = block("end_stone_slab", () -> new SlabBlock(like(Blocks.END_STONE)));

    // ---- End Cobblestone
    public static final DeferredBlock<Block> END_COBBLESTONE = block("end_cobblestone", () -> new Block(cobble()));
    public static final DeferredBlock<StairBlock> END_COBBLESTONE_STAIRS = block("end_cobblestone_stairs",
            () -> new StairBlock(END_COBBLESTONE.get().defaultBlockState(), cobble()));
    public static final DeferredBlock<SlabBlock> END_COBBLESTONE_SLAB = block("end_cobblestone_slab", () -> new SlabBlock(cobble()));
    public static final DeferredBlock<WallBlock> END_COBBLESTONE_WALL = block("end_cobblestone_wall", () -> new WallBlock(cobble().forceSolidOn()));

    // ---- Mossy End Cobblestone (End Cobblestone + Breath Moss)
    public static final DeferredBlock<Block> MOSSY_END_COBBLESTONE = block("mossy_end_cobblestone", () -> new Block(cobble()));
    public static final DeferredBlock<StairBlock> MOSSY_END_COBBLESTONE_STAIRS = block("mossy_end_cobblestone_stairs",
            () -> new StairBlock(MOSSY_END_COBBLESTONE.get().defaultBlockState(), cobble()));
    public static final DeferredBlock<SlabBlock> MOSSY_END_COBBLESTONE_SLAB = block("mossy_end_cobblestone_slab", () -> new SlabBlock(cobble()));
    public static final DeferredBlock<WallBlock> MOSSY_END_COBBLESTONE_WALL = block("mossy_end_cobblestone_wall",
            () -> new WallBlock(cobble().forceSolidOn()));

    // ---- End Stone Bricks' missing forms (vanilla has the bricks and their stairs, slab and wall)
    public static final DeferredBlock<Block> CRACKED_END_STONE_BRICKS = block("cracked_end_stone_bricks", () -> new Block(like(Blocks.END_STONE_BRICKS)));
    public static final DeferredBlock<Block> CHISELED_END_STONE_BRICKS = block("chiseled_end_stone_bricks", () -> new Block(like(Blocks.END_STONE_BRICKS)));
    public static final DeferredBlock<Block> MOSSY_END_STONE_BRICKS = block("mossy_end_stone_bricks", () -> new Block(like(Blocks.END_STONE_BRICKS)));
    public static final DeferredBlock<StairBlock> MOSSY_END_STONE_BRICK_STAIRS = block("mossy_end_stone_brick_stairs",
            () -> new StairBlock(MOSSY_END_STONE_BRICKS.get().defaultBlockState(), like(Blocks.END_STONE_BRICK_STAIRS)));
    public static final DeferredBlock<SlabBlock> MOSSY_END_STONE_BRICK_SLAB = block("mossy_end_stone_brick_slab",
            () -> new SlabBlock(like(Blocks.END_STONE_BRICK_SLAB)));
    public static final DeferredBlock<WallBlock> MOSSY_END_STONE_BRICK_WALL = block("mossy_end_stone_brick_wall",
            () -> new WallBlock(like(Blocks.END_STONE_BRICK_WALL)));

    // ---- End Furnace: a furnace with an End Stone face
    public static final DeferredBlock<EndFurnaceBlock> END_FURNACE = block("end_furnace", () -> new EndFurnaceBlock(like(Blocks.FURNACE)));
    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EndFurnaceBlockEntity>> END_FURNACE_BLOCK_ENTITY =
            BLOCK_ENTITIES.register("end_furnace", () -> BlockEntityType.Builder.of(EndFurnaceBlockEntity::new, END_FURNACE.get()).build(null));

    // ---- the First's urn: a decorated pot of pale End Stone (scripts/end-urn.py)
    public static final DeferredBlock<FirstUrnBlock> FIRST_URN = block("first_urn", () -> new FirstUrnBlock(like(Blocks.DECORATED_POT).mapColor(net.minecraft.world.level.material.MapColor.SAND)));
    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FirstUrnBlockEntity>> FIRST_URN_BLOCK_ENTITY =
            BLOCK_ENTITIES.register("first_urn", () -> BlockEntityType.Builder.of(FirstUrnBlockEntity::new, FIRST_URN.get()).build(null));

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BLOCK_ENTITIES.register(bus);
        // NeoForge gives vanilla's furnace an item handler (pipes, funnels, conveyors); the End Furnace gets the same one.
        bus.addListener((net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent e) -> e.registerBlockEntity(
                net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK, END_FURNACE_BLOCK_ENTITY.get(),
                net.neoforged.neoforge.items.wrapper.SidedInvWrapper::new));
        // The same for the urn: vanilla's pot has one.
        bus.addListener((net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent e) -> e.registerBlockEntity(
                net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK, FIRST_URN_BLOCK_ENTITY.get(),
                (be, side) -> new net.neoforged.neoforge.items.wrapper.InvWrapper(be)));
    }
}
