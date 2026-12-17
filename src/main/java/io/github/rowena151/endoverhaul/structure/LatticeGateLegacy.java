package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.block.LatticePortalBlock;
import io.github.rowena151.endoverhaul.registry.ModLattice;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Lattice Gate as first built (a tapered disc, a brick court ringed with purpur, two camp stones), kept for gates
 * saved before {@link LatticeGateForms}: their chunks still to generate finish in the design they started in.
 */
final class LatticeGateLegacy {
    private LatticeGateLegacy() {}

    private static final int R = 9, VILLAGE_OFFSET = LatticeGatePiece.VILLAGE_OFFSET, RV = LatticeGatePiece.RV;

    static void build(LatticeGatePiece p) {
        for (int dx = -R; dx <= R + 1; dx++)
            for (int dz = -R; dz <= R + 1; dz++) {
                double r = Math.hypot(dx - 0.5, dz - 0.5);
                if (r > R) continue;
                int depth = Math.min(8, 1 + (int) Math.round(6 * (1 - r / R) + p.rand(dx * 41 + dz) * 1.5));
                p.fill(dx, -1 - depth, dz, dx, -2, dz, Blocks.END_STONE.defaultBlockState());
                p.set(dx, -1, dz, r > 4.5 ? Blocks.END_STONE.defaultBlockState() : r > 3.5 ? Blocks.PURPUR_BLOCK.defaultBlockState()
                        : p.rand(dx * 37 + dz * 11 + 900) < 0.2 ? io.github.rowena151.endoverhaul.registry.ModLith.WORN_END_STONE.get().defaultBlockState()
                        : Blocks.END_STONE_BRICKS.defaultBlockState());
                p.fill(dx, 0, dz, dx, 5, dz, Blocks.AIR.defaultBlockState());
            }
        if (p.village())
            for (int a = VILLAGE_OFFSET - RV; a <= VILLAGE_OFFSET + RV; a++)
                for (int c = -RV; c <= RV; c++) {
                    double r = Math.hypot(a - VILLAGE_OFFSET, c);
                    if (r > RV) continue;
                    int[] q = p.xz(a, c);
                    if (Math.hypot(q[0] - 0.5, q[1] - 0.5) <= R) continue;
                    int depth = Math.min(9, 1 + (int) Math.round(8 * (1 - r / RV) + p.rand(a * 43 + c * 7 + 5000) * 1.5));
                    p.fill(q[0], -1 - depth, q[1], q[0], -1, q[1], Blocks.END_STONE.defaultBlockState());
                    p.fill(q[0], 0, q[1], q[0], 5, q[1], Blocks.AIR.defaultBlockState());
                }
        BlockState frame = Blocks.CRYING_OBSIDIAN.defaultBlockState();
        for (int a = -1; a <= 2; a++) {
            p.put(a, -1, 0, frame);
            p.put(a, 3, 0, frame);
        }
        for (int y = 0; y <= 2; y++) {
            p.put(-1, y, 0, frame);
            p.put(2, y, 0, frame);
        }
        p.put(-1, 4, 0, Blocks.OCHRE_FROGLIGHT.defaultBlockState());
        p.put(2, 4, 0, Blocks.OCHRE_FROGLIGHT.defaultBlockState());
        BlockState portal = ModLattice.LATTICE_PORTAL.get().defaultBlockState()
                .setValue(LatticePortalBlock.AXIS, p.spansX() ? Direction.Axis.X : Direction.Axis.Z);
        for (int a = 0; a <= 1; a++)
            for (int y = 0; y <= 2; y++) p.put(a, y, 0, portal);
        BlockState vein = Blocks.SCULK_VEIN.defaultBlockState().setValue(net.minecraft.world.level.block.MultifaceBlock.getFaceProperty(Direction.DOWN), true);
        for (int i = 0; i < 14; i++) {
            double ang = p.rand(100 + i) * Math.PI * 2, d = 2.5 + p.rand(200 + i) * 5;
            int a = (int) Math.round(0.5 + Math.cos(ang) * d), c = (int) Math.round(0.5 + Math.sin(ang) * d);
            if (a >= -1 && a <= 2 && Math.abs(c) <= 4) continue;
            int[] q = p.xz(a, c);
            if (Math.hypot(q[0] - 0.5, q[1] - 0.5) > R - 1) continue;
            if (p.rand(300 + i) < 0.3) p.put(a, -1, c, Blocks.SCULK.defaultBlockState());
            else p.put(a, 0, c, vein);
        }
        for (int side = -1; side <= 1; side += 2) {
            int h = 2 + (int) (p.rand(60 + side) * 2);
            for (int y = 0; y < h; y++) p.put(side < 0 ? -2 : 3, y, side * 6, (y == h - 1 && p.rand(70 + side) < 0.5 ? Blocks.CRYING_OBSIDIAN : Blocks.OBSIDIAN).defaultBlockState());
            p.put(side < 0 ? -2 : 3, h, side * 6, Blocks.END_ROD.defaultBlockState());
        }
    }
}
