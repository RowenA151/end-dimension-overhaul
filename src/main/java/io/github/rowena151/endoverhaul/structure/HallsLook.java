package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.dungeon.ArenaStyle;
import io.github.rowena151.endoverhaul.registry.ModChorusWood;
import io.github.rowena151.endoverhaul.registry.ModCities;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModPatchBiomes;
import io.github.rowena151.endoverhaul.registry.ModShelf;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import io.github.rowena151.endoverhaul.registry.ModWorldgen;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What a trial dungeon's halls are built of, by its {@link ArenaStyle}: floor, accent and pillars, the dado along the foot of
 * its End Stone brick walls, its stairs, parapets and lamps, and what grows on its floors and ceilings.
 */
record HallsLook(BlockState floor, BlockState worn, BlockState accent, BlockState pillar, BlockState dado, Block stairs, Block slab, Block fence, BlockState lamp,
        BlockState[] sprouts, BlockState[] hangs) {
    private static final BlockState[] NONE = {};

    private static BlockState b(Block block) {
        return block.defaultBlockState();
    }

    private static BlockState cluster(Block block, Direction to) {
        return b(block).setValue(AmethystClusterBlock.FACING, to);
    }

    /** Whether moss has come up its walls and over its floors: in patches, as a whole floor of it is only noise. */
    boolean mossy() {
        return dado.is(ModEndStone.MOSSY_END_STONE_BRICKS.get());
    }

    /** What stands at the foot of a wall ({@code u} picks), or null for nothing. */
    BlockState sprout(double u) {
        return sprouts.length == 0 ? null : sprouts[(int) (u * sprouts.length)];
    }

    /** What hangs from a ceiling, or null for nothing. */
    BlockState hang(double u) {
        return hangs.length == 0 ? null : hangs[(int) (u * hangs.length)];
    }

    /** What lies under an End City: the city's own purpur and amethyst over dark slate, worn under a Decaying one. */
    static HallsLook city(boolean worn) {
        BlockState crumbled = b(ModCities.CRUMBLED_PURPUR.get()), slate = b(ModGround.VOID_SLATE_BRICKS.get()), chain = b(Blocks.CHAIN).setValue(ChainBlock.AXIS, Direction.Axis.Y);
        return new HallsLook(b(Blocks.PURPUR_BLOCK), worn ? crumbled : b(Blocks.END_STONE_BRICKS), b(ModGround.POLISHED_VOID_SLATE.get()),
                worn ? b(Blocks.PURPUR_PILLAR) : b(Blocks.AMETHYST_BLOCK), slate, Blocks.PURPUR_STAIRS, Blocks.PURPUR_SLAB, Blocks.END_STONE_BRICK_WALL,
                b(ModTearPond.PALE_FROGLIGHT.get()), worn ? new BlockState[] {b(ModGround.BREATH_MOSS_CARPET.get())} : NONE, new BlockState[] {chain});
    }

    static HallsLook of(ArenaStyle style) {
        BlockState bricks = b(Blocks.END_STONE_BRICKS), slate = b(ModGround.VOID_SLATE_BRICKS.get()), tiles = b(ModGround.VOID_SLATE_TILES.get()),
                polished = b(ModGround.POLISHED_VOID_SLATE.get()), cobbled = b(ModGround.COBBLED_VOID_SLATE.get()), chiseled = b(ModEndStone.CHISELED_END_STONE_BRICKS.get()),
                mossy = b(ModEndStone.MOSSY_END_STONE_BRICKS.get()), mossyCobble = b(ModEndStone.MOSSY_END_COBBLESTONE.get()), cracked = b(ModEndStone.CRACKED_END_STONE_BRICKS.get()),
                purpur = b(Blocks.PURPUR_BLOCK), post = b(Blocks.PURPUR_PILLAR), pale = b(ModTearPond.PALE_FROGLIGHT.get()), teal = b(ModTearPond.TEAL_FROGLIGHT.get()),
                moss = b(ModGround.BREATH_MOSS_CARPET.get()), chain = b(Blocks.CHAIN).setValue(ChainBlock.AXIS, Direction.Axis.Y);
        Block brickStairs = Blocks.END_STONE_BRICK_STAIRS, slateStairs = ModGround.VOID_SLATE_BRICK_STAIRS.get(),
                brickWall = Blocks.END_STONE_BRICK_WALL, slateWall = ModGround.VOID_SLATE_BRICK_WALL.get(), mossyWall = ModEndStone.MOSSY_END_STONE_BRICK_WALL.get();
        Block brickSlab = Blocks.END_STONE_BRICK_SLAB, slateSlab = ModGround.VOID_SLATE_BRICK_SLAB.get();
        return switch (style) {
            case WAYFARER -> new HallsLook(tiles, cobbled, polished, slate, slate, slateStairs, slateSlab, slateWall, pale, NONE, new BlockState[] {chain});
            case CHAIN_FORGE -> new HallsLook(polished, cobbled, b(Blocks.OBSIDIAN), b(Blocks.OBSIDIAN), slate, slateStairs, slateSlab, slateWall, teal, NONE, new BlockState[] {chain});
            case CHIME_WARREN -> new HallsLook(b(Blocks.CALCITE), b(Blocks.SMOOTH_BASALT), b(Blocks.AMETHYST_BLOCK), b(Blocks.AMETHYST_BLOCK), b(Blocks.CALCITE), brickStairs, brickSlab, brickWall, pale,
                    new BlockState[] {cluster(Blocks.AMETHYST_CLUSTER, Direction.UP), cluster(Blocks.LARGE_AMETHYST_BUD, Direction.UP), cluster(Blocks.MEDIUM_AMETHYST_BUD, Direction.UP)},
                    new BlockState[] {cluster(Blocks.AMETHYST_CLUSTER, Direction.DOWN), cluster(Blocks.LARGE_AMETHYST_BUD, Direction.DOWN)});
            case DROWNED_CISTERN -> new HallsLook(bricks, mossyCobble, slate, b(ModUnder.WEEPING_STONE.get()), mossy, brickStairs, brickSlab, mossyWall, teal, new BlockState[] {moss}, NONE);
            case DROWNED_CURTAIN -> new HallsLook(slate, b(ModWorldgen.TENDRIL_MAT.get()), polished, b(ModGround.VOID_SLATE.get()), slate, slateStairs, slateSlab, slateWall, teal, NONE, new BlockState[] {chain});
            case FALLEN_SPIRE -> new HallsLook(bricks, cracked, purpur, post, purpur, Blocks.PURPUR_STAIRS, Blocks.PURPUR_SLAB, brickWall, pale, NONE, new BlockState[] {chain});
            case HIVE_SPIRE -> new HallsLook(purpur, cracked, chiseled, post, purpur, Blocks.PURPUR_STAIRS, Blocks.PURPUR_SLAB, brickWall, pale,
                    new BlockState[] {cluster(ModShelf.SMALL_SHELF_CRYSTAL_BUD.get(), Direction.UP), cluster(ModShelf.MEDIUM_SHELF_CRYSTAL_BUD.get(), Direction.UP), cluster(ModShelf.LARGE_SHELF_CRYSTAL_BUD.get(), Direction.UP)},
                    new BlockState[] {cluster(ModShelf.LARGE_SHELF_CRYSTAL_BUD.get(), Direction.DOWN), cluster(ModShelf.MEDIUM_SHELF_CRYSTAL_BUD.get(), Direction.DOWN)});
            case HOLLOW_PITH -> new HallsLook(b(ModChorusWood.CHORUS_PLANKS.get()), b(ModGround.CHORUS_LOAM.get()), b(ModChorusWood.STRIPPED_CHORUS_PITH.get()), b(ModChorusWood.CHORUS_PITH.get()),
                    b(ModChorusWood.CHORUS_PLANKS.get()), ModChorusWood.CHORUS_STAIRS.get(), ModChorusWood.CHORUS_SLAB.get(), ModChorusWood.CHORUS_FENCE.get(), pale, new BlockState[] {moss}, NONE);
            case LANTERN_CRYPT -> new HallsLook(tiles, cobbled, bricks, slate, slate, slateStairs, slateSlab, slateWall, pale, NONE, new BlockState[] {b(ModChorusWood.CHORUS_FENCE.get())});
            case LONG_ROAD -> new HallsLook(b(ModEndStone.END_COBBLESTONE.get()), mossyCobble, bricks, bricks, b(ModEndStone.END_COBBLESTONE.get()), ModEndStone.END_COBBLESTONE_STAIRS.get(), ModEndStone.END_COBBLESTONE_SLAB.get(),
                    ModEndStone.END_COBBLESTONE_WALL.get(), pale, new BlockState[] {moss}, NONE);
            case SPOREHALL -> new HallsLook(bricks, b(Blocks.MYCELIUM), b(ModPatchBiomes.DUSKCAP_STEM.get()), b(ModPatchBiomes.DUSKCAP_STEM.get()), mossy, brickStairs, brickSlab, mossyWall, pale,
                    new BlockState[] {b(ModPatchBiomes.DUSKCAP_SPROUTS.get()), moss}, NONE);
            case SUNKEN_RELIQUARY -> new HallsLook(bricks, cracked, chiseled, post, tiles, brickStairs, brickSlab, brickWall, teal, NONE, new BlockState[] {chain});
            case UPTURNED -> new HallsLook(b(ModShelf.SUSPENDED_END_STONE.get()), b(Blocks.END_STONE), purpur, post, purpur, Blocks.PURPUR_STAIRS, Blocks.PURPUR_SLAB, brickWall, pale, NONE,
                    new BlockState[] {cluster(ModShelf.LARGE_SHELF_CRYSTAL_BUD.get(), Direction.DOWN), cluster(ModShelf.SMALL_SHELF_CRYSTAL_BUD.get(), Direction.DOWN)});
        };
    }
}
