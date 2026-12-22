package io.github.rowena151.endoverhaul.worldgen;

import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * A density function that can lay itself over a whole noise cell at once ({@link TerrainStackDensity}). Most of the End
 * is open void, and each of its shapes (caves, spires, the deep layer) fills only a band of heights or a few columns: a
 * cell the shape can't reach is left alone with one test, where asking it block by block cost more than all the noise
 * (perf pass 2026-12-22: over half of a chunk's generation).
 *
 * <p>The answer must be exactly what {@link DensityFunction#compute} gives at each block.
 */
interface CellFold extends DensityFunction {
    /** Whether the stack takes the max of what is under it and this (else the min). */
    boolean foldsMax();

    /** Takes the max (or min) of every value in {@code a} and this function at that block, leaving out blocks it can't change. */
    void fold(double[] a, Cell cell);

    /** Whether a block's place alone gives its value: {@link #fold} then never asks the cell's provider for anything. */
    default boolean byPlace() {
        return true;
    }

    /** A noise cell: {@code w} x {@code h} x {@code w} blocks up from its lowest corner, all in one chunk. */
    final class Cell {
        int x0, y0, z0, w, h;
        /** Puts vanilla's own functions (interpolators) at a block: {@code provider.forIndex(index)}. */
        ContextProvider provider;
        double[] scratch = new double[0];

        /** The highest y in the cell. */
        int yTop() {
            return y0 + h - 1;
        }

        /** The place of a block in the cell's array: from the top layer down, then by x, then by z (as {@code NoiseChunk} fills it). */
        int index(int dx, int dy, int dz) {
            return ((h - 1 - dy) * w + dx) * w + dz;
        }

        /** Lays out the {@code w} x {@code h} x {@code w} cell block (x, y, z) lies in (both powers of two), with no provider. */
        void around(int x, int y, int z, int w, int h) {
            this.w = w;
            this.h = h;
            x0 = x & -w;
            y0 = y & -h;
            z0 = z & -w;
            provider = null;
        }

        /** Lays out this cell from the array's first and last blocks; false when they aren't such a cell or it crosses a chunk's edge. */
        boolean set(ContextProvider p, int length) {
            FunctionContext c = p.forIndex(0);
            int ax = c.blockX(), ay = c.blockY(), az = c.blockZ();
            c = p.forIndex(length - 1);
            w = c.blockX() - ax + 1;
            h = ay - c.blockY() + 1;
            x0 = ax;
            y0 = c.blockY();
            z0 = az;
            provider = p;
            return w > 0 && h > 0 && c.blockZ() - az + 1 == w && w * w * h == length && ax >> 4 == ax + w - 1 >> 4 && az >> 4 == az + w - 1 >> 4;
        }
    }
}
