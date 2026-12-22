package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.registry.ModCities;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModLith;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChorusFlowerBlock;
import net.minecraft.world.level.block.EndRodBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * The arrival court's dressing (the cut Lattice Gates' architecture), in the court's own frame: {@code a} across the
 * avenue (its middle two blocks are a 0 and 1, where the old gate's frame lies flat in the paving at a -1 to 2, c -2 to
 * 2), {@code c} along it (toward the arrival room is -c), y from the floor's top (the floor is y -1). Three forms by the
 * piece's seed: two tall pylons that carried an arch over the avenue, its span long fallen, a henge of trilithons round the court
 * ({@link ArrivalCourtHenge}), or the ruin of an arch. Every form keeps the way through (a -1 to 2 for |c| up to 4)
 * clear. The stones are pale (End Stone Bricks with purpur, void slate only as a thin footing), so the court shows
 * from the arrival room and the plain against the dark sky.
 */
final class ArrivalCourtForms {
    private ArrivalCourtForms() {}

    static final int ARCH = 0, HENGE = 1, RUIN = 2, FORMS = 3;

    static BlockState b(Block block) {
        return block.defaultBlockState();
    }

    /** A stair in the gate's frame: {@code da, dc} is the side its tall part is on. */
    static BlockState stair(ArrivalCourtPiece p, Block block, int da, int dc, boolean top) {
        return block.defaultBlockState().setValue(StairBlock.FACING, p.dir(da, dc)).setValue(StairBlock.HALF, top ? Half.TOP : Half.BOTTOM);
    }

    static BlockState slab(Block block, boolean top) {
        return block.defaultBlockState().setValue(SlabBlock.TYPE, top ? SlabType.TOP : SlabType.BOTTOM);
    }

    static BlockState rod(Direction d) {
        return Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, d);
    }

    /** Whether (a, c) is on the way through the gate or its frame's row, where nothing may stand. */
    static boolean onWay(int a, int c) {
        return a >= -1 && a <= 2 && Math.abs(c) <= 4;
    }

    /** The court's floor at (a, c), r from the court's middle: rings of void slate, bricks and purpur, worn ground beyond. */
    static BlockState floor(ArrivalCourtPiece p, int form, int a, int c, double r) {
        double n = p.rand(a * 37 + c * 11 + 900);
        boolean way = a >= -1 && a <= 2 && r <= 8.5;
        if (way && r > 5.5 && n < (r - 5.5) / 3.5) way = false; // the avenue frays into the ground
        if (way) {
            // End Stone kerbs and bands: plain End Stone stays the court's main stone, the void slate its inlay.
            if (a == -1 || a == 2) return n < 0.15 ? b(ModLith.WORN_END_STONE.get()) : b(Blocks.END_STONE_BRICKS);
            return Math.floorMod(c, 4) == 0 ? b(ModGround.VOID_SLATE_TILES.get()) : masonry(p, a, -1, c);
        }
        if (r <= 2.6) return Math.floorMod(a + c, 2) == 0 ? b(ModGround.VOID_SLATE_TILES.get()) : b(ModGround.POLISHED_VOID_SLATE.get());
        if (r <= 3.6) return n < (form == RUIN ? 0.35 : 0.15) ? b(ModLith.WORN_END_STONE.get()) : b(Blocks.END_STONE_BRICKS);
        if (r <= 4.6) return form == RUIN && n < 0.3 ? b(ModCities.CRUMBLED_PURPUR.get()) : b(Blocks.PURPUR_BLOCK);
        if (r <= 5.6) return n < 0.12 ? b(ModGround.POLISHED_VOID_SLATE.get()) : masonry(p, a, -1, c);
        if (r <= 6.6 && n < 0.45) return n < 0.2 ? b(Blocks.END_STONE_BRICKS) : b(ModLith.WORN_END_STONE.get());
        return n < 0.05 ? b(ModGround.CRUSTED_END_STONE.get()) : n < 0.22 ? b(ModLith.WORN_END_STONE.get()) : b(Blocks.END_STONE);
    }

    /** The island's body below the floor: end stone, veined with void slate deep down. */
    static BlockState under(ArrivalCourtPiece p, int a, int y, int c) {
        return y < -6 && p.rand(a * 53 + c * 29 + y * 7 + 7000) < 0.3 ? b(ModGround.VOID_SLATE.get()) : b(Blocks.END_STONE);
    }

    static void build(ArrivalCourtPiece p, int form) {
        switch (form) {
            case ARCH -> arch(p);
            case HENGE -> ArrivalCourtHenge.build(p);
            default -> ruin(p);
        }
    }

    /** The court's pale stone: End Stone Bricks, cracked here and there. */
    static BlockState masonry(ArrivalCourtPiece p, int a, int y, int c) {
        return p.rand(a * 131 + c * 17 + y * 7 + 9400) < 0.2 ? b(ModEndStone.CRACKED_END_STONE_BRICKS.get()) : b(Blocks.END_STONE_BRICKS);
    }

    // ---- the arch ----

    /** Two tall pylons either side of the fallen frame, the arch they carried broken off: one still whole to its springer, one snapped. */
    private static void arch(ArrivalCourtPiece p) {
        int snapped = p.rand(9310) < 0.5 ? -1 : 1;
        for (int side = -1; side <= 1; side += 2) {
            pylon(p, side, side == snapped ? 6 : 8, side != snapped);
            for (int dc = -1; dc <= 1; dc += 2) lampPost(p, side < 0 ? -2 : 3, 4 * dc, 2);
        }
        // The arch's crown fell long ago: no span stands over the way (nothing here should read as a doorway). Its
        // stones lie on the snapped pylon's side, one a curved piece still in one length, the pale light among them glowing.
        int fa = snapped < 0 ? -6 : 7; // clear of the pylons' feet
        rubble(p, fa, 0, -2, stair(p, Blocks.END_STONE_BRICK_STAIRS, 0, 1, false));
        rubble(p, fa, 0, -1, masonry(p, fa, 0, -1));
        rubble(p, fa, 1, -1, stair(p, Blocks.END_STONE_BRICK_STAIRS, 0, 1, false));
        rubble(p, fa, 0, 0, b(ModEndStone.CHISELED_END_STONE_BRICKS.get()));
        rubble(p, fa, 1, 0, slab(Blocks.PURPUR_SLAB, false));
        rubble(p, fa, 0, 1, b(ModTearPond.PALE_FROGLIGHT.get()));
        rubble(p, fa, 0, 2, stair(p, Blocks.END_STONE_BRICK_STAIRS, 0, -1, false));
        rubble(p, fa + snapped, 0, 0, stair(p, Blocks.END_STONE_BRICK_STAIRS, -snapped, 0, false));
        int oa = snapped < 0 ? 6 : -5;
        rubble(p, oa, 0, 3, masonry(p, oa, 0, 3));
        rubble(p, oa, 0, -3, slab(Blocks.END_STONE_BRICK_SLAB, false));
    }

    /** A fallen stone, only where the ledge has ground under it. */
    private static void rubble(ArrivalCourtPiece p, int a, int y, int c, BlockState s) {
        if (p.onIsland(a, c)) p.put(a, y, c, s);
    }

    /**
     * A pylon on {@code side} of the way, two deep and three wide, {@code h} high: a void slate footing in a stepped foot,
     * pale courses with a purpur pillar set in the face to the way, a pale light in it and a carved band. A whole one keeps
     * its purpur cap and the arch's springer reaching a block out over the way; a broken one ends in uneven courses.
     */
    private static void pylon(ArrivalCourtPiece p, int side, int h, boolean whole) {
        int a0 = side < 0 ? -2 : 3;
        for (int k = 0; k <= 1; k++)
            for (int c = -1; c <= 1; c++) {
                int a = a0 + side * k;
                p.put(a, 0, c, b(ModGround.POLISHED_VOID_SLATE.get()));
                int top = whole ? h : Math.max(2, h - (int) (p.rand(a * 19 + c * 5 + 9500) * 3.5));
                for (int y = 1; y < top; y++) {
                    boolean face = k == 0 && c == 0;
                    p.put(a, y, c, face && y == 3 ? b(ModTearPond.PALE_FROGLIGHT.get())
                            : y == 5 ? b(ModEndStone.CHISELED_END_STONE_BRICKS.get()) : face ? b(Blocks.PURPUR_PILLAR) : masonry(p, a, y, c));
                }
                if (whole) p.put(a, h, c, b(Blocks.PURPUR_BLOCK));
                else if (p.rand(a * 23 + c * 7 + 9510) < 0.6) p.put(a, top, c, slab(Blocks.END_STONE_BRICK_SLAB, false));
            }
        // The stepped foot, off the way.
        for (int k = 0; k <= 1; k++)
            for (int c = -2; c <= 2; c += 4) p.put(a0 + side * k, 0, c, stair(p, Blocks.END_STONE_BRICK_STAIRS, 0, -c / 2, false));
        for (int c = -1; c <= 1; c++) p.put(a0 + side * 2, 0, c, stair(p, Blocks.END_STONE_BRICK_STAIRS, -side, 0, false));
        if (!whole) return;
        for (int c = -1; c <= 1; c++) {
            p.put(a0 + side * 2, h, c, stair(p, Blocks.PURPUR_STAIRS, -side, 0, true));
            p.put(a0 + side, h + 1, c, slab(Blocks.PURPUR_SLAB, false));
        }
        for (int k = 0; k <= 1; k++)
            for (int c = -2; c <= 2; c += 4) p.put(a0 + side * k, h, c, stair(p, Blocks.PURPUR_STAIRS, 0, -c / 2, true));
        // The springer: where the span broke off.
        p.put(a0 - side, h, 0, stair(p, Blocks.END_STONE_BRICK_STAIRS, side, 0, true));
        p.put(a0 - side, h + 1, 0, masonry(p, a0 - side, h + 1, 0));
        p.put(a0, h + 1, 0, masonry(p, a0, h + 1, 0));
        p.put(a0, h + 2, 0, stair(p, Blocks.END_STONE_BRICK_STAIRS, -side, 0, false));
        p.put(a0 - 2 * side, h + 1, 0, stair(p, Blocks.END_STONE_BRICK_STAIRS, side, 0, true));
        p.put(a0 + side, h + 2, 0, rod(Direction.UP));
    }

    /** A pale post {@code h} high with an End Rod on it. */
    private static void lampPost(ArrivalCourtPiece p, int a, int c, int h) {
        p.put(a, 0, c, b(ModEndStone.CHISELED_END_STONE_BRICKS.get()));
        for (int y = 1; y < h; y++) p.put(a, y, c, b(Blocks.END_STONE_BRICK_WALL));
        p.put(a, h, c, rod(Direction.UP));
    }

    // ---- the ruin ----

    /** The arch fallen: broken pylons, a lintel and pillar drums lying in the court, rubble, chorus taking the edges. */
    private static void ruin(ArrivalCourtPiece p) {
        for (int side = -1; side <= 1; side += 2) {
            pylon(p, side, (side < 0 ? 5 : 7) + (int) (p.rand(5000 + side) * 2), false); // one side stands taller
        }
        // Pillar drums fallen out of line, lying across the court on either side of the avenue.
        for (int k = 0; k < 2; k++) {
            int side = k == 0 ? -1 : 1;
            int a = side < 0 ? -5 - (int) (p.rand(5100) * 2) : 6 + (int) (p.rand(5101) * 2);
            int c0 = 1 + (int) (p.rand(5110 + k) * 3);
            int len = 2 + (int) (p.rand(5120 + k) * 2);
            boolean alongC = p.rand(5130 + k) < 0.6;
            for (int i = 0; i < len; i++) {
                int pa = alongC ? a : a + side * i, pc = alongC ? side * (c0 + i) : side * c0;
                if (!p.onIsland(pa, pc)) break;
                p.put(pa, 0, pc, Blocks.PURPUR_PILLAR.defaultBlockState().setValue(RotatedPillarBlock.AXIS, p.axis(alongC)));
            }
        }
        // The lintel lying broken in front of the frame, off the way through.
        for (int dc = -1; dc <= 1; dc += 2) {
            int c = dc * (5 + (int) (p.rand(5200 + dc) * 2));
            if (!p.onIsland(-4, c)) continue;
            p.put(-4, 0, c, stair(p, Blocks.END_STONE_BRICK_STAIRS, 1, 0, false));
            p.put(-3, 0, c, b(ModEndStone.CHISELED_END_STONE_BRICKS.get()));
            if (p.rand(5210 + dc) < 0.5) p.put(-3, 1, c, slab(Blocks.END_STONE_BRICK_SLAB, false));
        }
        // Rubble and dead chorus round the edge of the court.
        BlockState flower = Blocks.CHORUS_FLOWER.defaultBlockState().setValue(ChorusFlowerBlock.AGE, ChorusFlowerBlock.DEAD_AGE);
        for (int i = 0; i < 16; i++) {
            double ang = p.rand(5300 + i) * Math.PI * 2, d = 3 + p.rand(5400 + i) * 4.5;
            int a = (int) Math.round(0.5 + Math.cos(ang) * d), c = (int) Math.round(Math.sin(ang) * d);
            if (onWay(a, c) || a >= -4 && a <= 5 && Math.abs(c) <= 2 || !p.onIsland(a, c)) continue;
            double m = p.rand(5500 + i);
            if (m < 0.4) p.put(a, 0, c, slab(m < 0.2 ? Blocks.END_STONE_BRICK_SLAB : Blocks.PURPUR_SLAB, false));
            else if (m < 0.6) p.put(a, 0, c, b(ModCities.CRUMBLED_PURPUR.get()));
            else if (m < 0.75 && d > 5.5) {
                p.put(a, -1, c, b(Blocks.END_STONE));
                p.put(a, 0, c, flower);
            }
        }
    }
}
