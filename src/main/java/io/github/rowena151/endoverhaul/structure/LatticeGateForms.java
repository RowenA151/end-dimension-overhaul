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
 * The Lattice Gate island's dressing, in the gate's own frame: {@code a} along the portal's plane (the portal fills a 0
 * and 1, its crying obsidian frame a -1 to 2 and y -1 to 3), {@code c} across it, y from the floor's top (the floor is
 * y -1). Three forms by the piece's seed: an arch of purpur pylons crowned in ochre light, a henge of trilithons round
 * the court ({@link LatticeGateHenge}), or the ruin of an arch. Every form keeps the frame's plane clear of anything but the frame (a portal
 * goes out beside anything else), the way through (a 0 to 1 for |c| up to 4) and the arrival stand at (1, 3).
 */
final class LatticeGateForms {
    private LatticeGateForms() {}

    static final int ARCH = 0, HENGE = 1, RUIN = 2, FORMS = 3;

    static BlockState b(Block block) {
        return block.defaultBlockState();
    }

    /** A stair in the gate's frame: {@code da, dc} is the side its tall part is on. */
    static BlockState stair(LatticeGatePiece p, Block block, int da, int dc, boolean top) {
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
    static BlockState floor(LatticeGatePiece p, int form, int a, int c, double r) {
        double n = p.rand(a * 37 + c * 11 + 900);
        boolean way = a >= -1 && a <= 2 && r <= 8.5;
        if (way && r > 5.5 && n < (r - 5.5) / 3.5) way = false; // the avenue frays into the ground
        if (way) {
            if (a == -1 || a == 2) return n < 0.15 && form == RUIN ? b(ModGround.COBBLED_VOID_SLATE.get()) : b(ModGround.POLISHED_VOID_SLATE.get());
            return Math.floorMod(c, 4) == 0 ? b(ModGround.POLISHED_VOID_SLATE.get()) : b(ModGround.VOID_SLATE_TILES.get());
        }
        if (r <= 2.6) return Math.floorMod(a + c, 2) == 0 ? b(ModGround.VOID_SLATE_TILES.get()) : b(ModGround.POLISHED_VOID_SLATE.get());
        if (r <= 3.6) return n < (form == RUIN ? 0.35 : 0.15) ? b(ModLith.WORN_END_STONE.get()) : b(Blocks.END_STONE_BRICKS);
        if (r <= 4.6) return form == RUIN && n < 0.3 ? b(ModCities.CRUMBLED_PURPUR.get()) : b(Blocks.PURPUR_BLOCK);
        if (r <= 5.6) return n < 0.12 ? b(ModGround.COBBLED_VOID_SLATE.get()) : b(ModGround.POLISHED_VOID_SLATE.get());
        if (r <= 6.6 && n < 0.45) return n < 0.2 ? b(Blocks.END_STONE_BRICKS) : b(ModLith.WORN_END_STONE.get());
        return n < 0.05 ? b(ModGround.CRUSTED_END_STONE.get()) : n < 0.22 ? b(ModLith.WORN_END_STONE.get()) : b(Blocks.END_STONE);
    }

    /** The island's body below the floor: end stone, veined with void slate deep down. */
    static BlockState under(LatticeGatePiece p, int a, int y, int c) {
        return y < -6 && p.rand(a * 53 + c * 29 + y * 7 + 7000) < 0.3 ? b(ModGround.VOID_SLATE.get()) : b(Blocks.END_STONE);
    }

    static void build(LatticeGatePiece p, int form) {
        switch (form) {
            case ARCH -> arch(p);
            case HENGE -> {
                if (p.henge2()) LatticeGateHenge.build(p);
                else hengeFirst(p);
            }
            default -> ruin(p);
        }
    }

    // ---- the arch ----

    /** Purpur pylons either side of the frame, buttressed, carrying a stepped void slate arch crowned with ochre light. */
    private static void arch(LatticeGatePiece p) {
        for (int side = -1; side <= 1; side += 2) {
            int a = side < 0 ? -2 : 3, out = side; // out: away from the portal along a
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
            // The arch steps up and in over the frame's lights.
            p.put(a, 5, 0, stair(p, ModGround.VOID_SLATE_BRICK_STAIRS.get(), -out, 0, false));
            p.put(a, 4, -1, stair(p, ModGround.VOID_SLATE_BRICK_STAIRS.get(), 0, 1, true));
            p.put(a, 4, 1, stair(p, ModGround.VOID_SLATE_BRICK_STAIRS.get(), 0, -1, true));
            int fa = side < 0 ? -1 : 2; // over the frame's corner light
            p.put(fa, 5, 0, b(ModGround.VOID_SLATE_BRICKS.get()));
            p.put(fa, 6, 0, stair(p, ModGround.POLISHED_VOID_SLATE_STAIRS.get(), -out, 0, false));
            // Lamp posts along the avenue.
            for (int dc = -1; dc <= 1; dc += 2) lampPost(p, a, 4 * dc, 2);
        }
        for (int a = 0; a <= 1; a++) {
            p.put(a, 4, 0, b(Blocks.CRYING_OBSIDIAN));
            p.put(a, 5, 0, b(ModGround.VOID_SLATE_BRICKS.get()));
            p.put(a, 6, 0, b(Blocks.OCHRE_FROGLIGHT));
            p.put(a, 7, 0, slab(ModGround.POLISHED_VOID_SLATE_SLAB.get(), false));
            p.put(a, 4, -1, stair(p, ModGround.VOID_SLATE_BRICK_STAIRS.get(), 0, 1, true));
            p.put(a, 4, 1, stair(p, ModGround.VOID_SLATE_BRICK_STAIRS.get(), 0, -1, true));
        }
        p.put(-1, 4, -1, stair(p, ModGround.VOID_SLATE_BRICK_STAIRS.get(), 0, 1, true));
        p.put(-1, 4, 1, stair(p, ModGround.VOID_SLATE_BRICK_STAIRS.get(), 0, -1, true));
        p.put(2, 4, -1, stair(p, ModGround.VOID_SLATE_BRICK_STAIRS.get(), 0, 1, true));
        p.put(2, 4, 1, stair(p, ModGround.VOID_SLATE_BRICK_STAIRS.get(), 0, -1, true));
    }

    /** A pylon at (a, 0): a polished void slate base and purpur pillar up to {@code top}. */
    private static void pylon(LatticeGatePiece p, int a, int top) {
        p.put(a, 0, 0, b(ModGround.POLISHED_VOID_SLATE.get()));
        for (int y = 1; y <= top; y++) p.put(a, y, 0, b(Blocks.PURPUR_PILLAR));
    }

    /** A void slate post {@code h} high with an End Rod on it. */
    private static void lampPost(LatticeGatePiece p, int a, int c, int h) {
        p.put(a, 0, c, b(ModGround.POLISHED_VOID_SLATE.get()));
        for (int y = 1; y < h; y++) p.put(a, y, c, b(ModGround.POLISHED_VOID_SLATE_WALL.get()));
        p.put(a, h, c, rod(Direction.UP));
    }

    // ---- the henge ----

    /**
     * The first henge (gates saved before {@link LatticeGateHenge}, kept so a half-built one never splices two designs):
     * low obsidian posts beside the frame and a ring of standing stones round the court, the gaps on the way through
     * left open; with a village on the island only the far half of the ring stands (the village has its own stones).
     */
    private static void hengeFirst(LatticeGatePiece p) {
        for (int side = -1; side <= 1; side += 2) {
            int a = side < 0 ? -2 : 3;
            p.put(a, 0, 0, b(ModGround.VOID_SLATE_BRICKS.get()));
            p.put(a, 1, 0, b(Blocks.OBSIDIAN));
            p.put(a, 2, 0, b(Blocks.OBSIDIAN));
            p.put(a, 3, 0, b(Blocks.CRYING_OBSIDIAN));
            p.put(a, 4, 0, rod(Direction.UP));
            for (int dc = -1; dc <= 1; dc += 2) p.put(a, 0, dc, stair(p, ModGround.POLISHED_VOID_SLATE_STAIRS.get(), 0, -dc, false));
        }
        int stones = 10;
        double turn = p.rand(4100) * Math.PI / stones;
        for (int i = 0; i < stones; i++) {
            double ang = turn + i * 2 * Math.PI / stones;
            double r = 7 + p.rand(4200 + i) * 0.8;
            int a = (int) Math.round(0.5 + Math.cos(ang) * r), c = (int) Math.round(Math.sin(ang) * r);
            if (a >= -2 && a <= 3) continue; // the avenue's gap, both ways
            if (p.village() && a > 0) continue;
            if (!p.onIsland(a, c) || !p.onIsland(a + (Math.cos(ang) > 0 ? 1 : -1), c)) continue; // never over the rim
            int h = 2 + (int) (p.rand(4300 + i) * 3);
            for (int y = 0; y < h; y++) {
                double m = p.rand(4400 + i * 7 + y);
                p.put(a, y, c, y == 0 ? b(ModGround.VOID_SLATE_BRICKS.get()) : m < 0.55 ? b(Blocks.OBSIDIAN) : m < 0.8 ? b(ModGround.POLISHED_VOID_SLATE.get()) : b(Blocks.CRYING_OBSIDIAN));
            }
            double cap = p.rand(4500 + i);
            if (cap < 0.35) p.put(a, h, c, rod(Direction.UP));
            else if (cap < 0.7) p.put(a, h, c, slab(ModGround.POLISHED_VOID_SLATE_SLAB.get(), false));
            // A fallen chip at its foot, and sculk where the First stood.
            int fa = a + (Math.cos(ang) > 0 ? 1 : -1);
            if (p.rand(4600 + i) < 0.5) p.put(fa, 0, c, slab(ModGround.COBBLED_VOID_SLATE_SLAB.get(), false));
            if (p.rand(4700 + i) < 0.5) p.put(a, -1, c + (c > 0 ? -1 : 1), b(Blocks.SCULK));
        }
    }

    // ---- the ruin ----

    /** The arch fallen: broken pylons, a lintel and pillar drums lying in the court, rubble, chorus taking the edges. */
    private static void ruin(LatticeGatePiece p) {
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
            if (p.village() && side > 0) continue; // the village's way in runs over that side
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
            if (onWay(a, c) || a >= -3 && a <= 4 && Math.abs(c) <= 1 || !p.onIsland(a, c) || p.village() && a > 2) continue;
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
