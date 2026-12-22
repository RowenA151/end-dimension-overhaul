package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.registry.ModCities;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModLith;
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
 * piece's seed: an arch of purpur pylons over the avenue crowned in ochre light, a henge of trilithons round the court
 * ({@link ArrivalCourtHenge}), or the ruin of an arch. Every form keeps the way through (a -1 to 2 for |c| up to 4)
 * clear.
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
            return Math.floorMod(c, 4) == 0 ? b(Blocks.END_STONE_BRICKS) : b(ModGround.VOID_SLATE_TILES.get());
        }
        if (r <= 2.6) return Math.floorMod(a + c, 2) == 0 ? b(ModGround.VOID_SLATE_TILES.get()) : b(ModGround.POLISHED_VOID_SLATE.get());
        if (r <= 3.6) return n < (form == RUIN ? 0.35 : 0.15) ? b(ModLith.WORN_END_STONE.get()) : b(Blocks.END_STONE_BRICKS);
        if (r <= 4.6) return form == RUIN && n < 0.3 ? b(ModCities.CRUMBLED_PURPUR.get()) : b(Blocks.PURPUR_BLOCK);
        if (r <= 5.6) return n < 0.12 ? b(ModGround.COBBLED_VOID_SLATE.get()) : n < 0.45 ? b(ModGround.POLISHED_VOID_SLATE.get()) : b(Blocks.END_STONE_BRICKS);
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

    // ---- the arch ----

    /** Purpur pylons either side of the fallen frame, buttressed and capped; the arch they carried lies broken beside the way. */
    private static void arch(ArrivalCourtPiece p) {
        for (int side = -1; side <= 1; side += 2) {
            int a = side < 0 ? -2 : 3, out = side; // out: away from the avenue along a
            pylon(p, a, 3);
            p.put(a, 4, 0, b(ModGround.VOID_SLATE_BRICKS.get()));
            // Buttresses across the plane and outward.
            for (int dc = -1; dc <= 1; dc += 2) {
                p.put(a, 0, dc, stair(p, ModGround.VOID_SLATE_BRICK_STAIRS.get(), 0, -dc, false));
                p.put(a, 1, dc, slab(ModGround.VOID_SLATE_BRICK_SLAB.get(), false));
            }
            p.put(a + out, 0, 0, b(ModGround.VOID_SLATE_BRICKS.get()));
            p.put(a + out, 1, 0, b(ModGround.VOID_SLATE_BRICKS.get()));
            p.put(a + out, 2, 0, stair(p, ModGround.VOID_SLATE_BRICK_STAIRS.get(), -out, 0, false));
            p.put(a + out * 2, 0, 0, stair(p, ModGround.VOID_SLATE_BRICK_STAIRS.get(), -out, 0, false));
            // The arch's springer, broken off where the span fell.
            p.put(a, 5, 0, stair(p, ModGround.VOID_SLATE_BRICK_STAIRS.get(), -out, 0, false));
            p.put(a, 4, -1, stair(p, ModGround.VOID_SLATE_BRICK_STAIRS.get(), 0, 1, true));
            p.put(a, 4, 1, stair(p, ModGround.VOID_SLATE_BRICK_STAIRS.get(), 0, -1, true));
            // Lamp posts along the avenue.
            for (int dc = -1; dc <= 1; dc += 2) lampPost(p, a, 4 * dc, 2);
        }
        // The arch's crown fell long ago: no span stands over the way (nothing here should read as a doorway). Its
        // stones lie either side of the avenue, the pale light among them still glowing.
        int fall = p.rand(9300) < 0.5 ? -1 : 1;
        int fa = fall < 0 ? -6 : 7; // clear of the pylons' buttresses
        rubble(p, fa, 0, -1, b(ModGround.VOID_SLATE_BRICKS.get()));
        rubble(p, fa, 0, 0, b(Blocks.CRYING_OBSIDIAN));
        rubble(p, fa, 0, 1, b(io.github.rowena151.endoverhaul.registry.ModTearPond.PALE_FROGLIGHT.get()));
        rubble(p, fa + fall, 0, 0, stair(p, ModGround.VOID_SLATE_BRICK_STAIRS.get(), -fall, 0, false));
        rubble(p, fa, 1, 0, slab(ModGround.POLISHED_VOID_SLATE_SLAB.get(), false));
        int oa = fall < 0 ? 5 : -4;
        rubble(p, oa, 0, 2, b(ModGround.VOID_SLATE_BRICKS.get()));
        rubble(p, oa, 0, -2, slab(ModGround.VOID_SLATE_BRICK_SLAB.get(), false));
    }

    /** A fallen stone, only where the ledge has ground under it. */
    private static void rubble(ArrivalCourtPiece p, int a, int y, int c, BlockState s) {
        if (p.onIsland(a, c)) p.put(a, y, c, s);
    }

    /** A pylon at (a, 0): a polished void slate base and purpur pillar up to {@code top}. */
    private static void pylon(ArrivalCourtPiece p, int a, int top) {
        p.put(a, 0, 0, b(ModGround.POLISHED_VOID_SLATE.get()));
        for (int y = 1; y <= top; y++) p.put(a, y, 0, b(Blocks.PURPUR_PILLAR));
    }

    /** A void slate post {@code h} high with an End Rod on it. */
    private static void lampPost(ArrivalCourtPiece p, int a, int c, int h) {
        p.put(a, 0, c, b(ModGround.POLISHED_VOID_SLATE.get()));
        for (int y = 1; y < h; y++) p.put(a, y, c, b(ModGround.POLISHED_VOID_SLATE_WALL.get()));
        p.put(a, h, c, rod(Direction.UP));
    }

    // ---- the ruin ----

    /** The arch fallen: broken pylons, a lintel and pillar drums lying in the court, rubble, chorus taking the edges. */
    private static void ruin(ArrivalCourtPiece p) {
        for (int side = -1; side <= 1; side += 2) {
            int a = side < 0 ? -2 : 3, out = side;
            int h = 1 + (int) (p.rand(5000 + side) * 3);
            pylon(p, a, h);
            p.put(a, h + 1, 0, p.rand(5010 + side) < 0.5 ? b(ModCities.CRUMBLED_PURPUR.get()) : slab(Blocks.PURPUR_SLAB, false));
            p.put(a + out, 0, 0, b(ModGround.COBBLED_VOID_SLATE.get()));
            p.put(a + out, 1, 0, stair(p, ModGround.COBBLED_VOID_SLATE_STAIRS.get(), -out, 0, false));
            for (int dc = -1; dc <= 1; dc += 2)
                if (p.rand(5020 + side * 3 + dc) < 0.6) p.put(a, 0, dc, slab(ModGround.VOID_SLATE_BRICK_SLAB.get(), false));
        }
        // Pillar drums fallen out of line, lying across the court on either side of the avenue.
        for (int k = 0; k < 2; k++) {
            int side = k == 0 ? -1 : 1;
            int a = side < 0 ? -5 - (int) (p.rand(5100) * 2) : 5 + (int) (p.rand(5101) * 2);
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
            p.put(-4, 0, c, stair(p, ModGround.VOID_SLATE_BRICK_STAIRS.get(), 1, 0, false));
            p.put(-3, 0, c, b(ModGround.VOID_SLATE_BRICKS.get()));
            if (p.rand(5210 + dc) < 0.5) p.put(-3, 1, c, slab(ModGround.VOID_SLATE_BRICK_SLAB.get(), false));
        }
        // Rubble and dead chorus round the edge of the court.
        BlockState flower = Blocks.CHORUS_FLOWER.defaultBlockState().setValue(ChorusFlowerBlock.AGE, ChorusFlowerBlock.DEAD_AGE);
        for (int i = 0; i < 16; i++) {
            double ang = p.rand(5300 + i) * Math.PI * 2, d = 3 + p.rand(5400 + i) * 4.5;
            int a = (int) Math.round(0.5 + Math.cos(ang) * d), c = (int) Math.round(Math.sin(ang) * d);
            if (onWay(a, c) || a >= -3 && a <= 4 && Math.abs(c) <= 1 || !p.onIsland(a, c)) continue;
            double m = p.rand(5500 + i);
            if (m < 0.4) p.put(a, 0, c, slab(m < 0.2 ? ModGround.COBBLED_VOID_SLATE_SLAB.get() : Blocks.PURPUR_SLAB, false));
            else if (m < 0.6) p.put(a, 0, c, b(ModCities.CRUMBLED_PURPUR.get()));
            else if (m < 0.75 && d > 5.5) {
                p.put(a, -1, c, b(Blocks.END_STONE));
                p.put(a, 0, c, flower);
            }
        }
    }
}
