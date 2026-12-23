package io.github.rowena151.endoverhaul.client;

import java.util.Arrays;

/**
 * The outline of a creature as the light sees it, on a square grid lying flat round it ({@link DragonShade}): cells of
 * {@link #CELL} blocks, 1 where its body is before the light and 0 where not. Four-cornered sides are laid on one by one,
 * then the whole is softened. Pure maths.
 */
final class ShadeGrid {
    static final int SIZE = 64;
    static final float CELL = 0.5F;
    /** How far from the middle it reaches each way, blocks. */
    static final float REACH = SIZE * CELL / 2;

    private float[] cells = new float[SIZE * SIZE], spare = new float[SIZE * SIZE];
    /** What is not empty: the first and last cell each way (empty: last under first). */
    int minX = SIZE, minZ = SIZE, maxX = -1, maxZ = -1;

    void clear() {
        Arrays.fill(cells, 0);
        minX = minZ = SIZE;
        maxX = maxZ = -1;
    }

    boolean empty() {
        return maxX < minX;
    }

    private static float cell(float v) {
        return v / CELL + SIZE / 2F;
    }

    /** Lays the four-cornered side a b c d on it (blocks from the middle, in order round the side). */
    void side(float ax, float az, float bx, float bz, float cx, float cz, float dx, float dz) {
        ax = cell(ax); az = cell(az); bx = cell(bx); bz = cell(bz); cx = cell(cx); cz = cell(cz); dx = cell(dx); dz = cell(dz);
        int x0 = Math.max(0, (int) Math.min(Math.min(ax, bx), Math.min(cx, dx))), x1 = Math.min(SIZE - 1, (int) Math.max(Math.max(ax, bx), Math.max(cx, dx)));
        int z0 = Math.max(0, (int) Math.min(Math.min(az, bz), Math.min(cz, dz))), z1 = Math.min(SIZE - 1, (int) Math.max(Math.max(az, bz), Math.max(cz, dz)));
        if (x1 < x0 || z1 < z0) return;
        // a side seen on edge, or smaller than a cell, still marks the cells it passes through
        point((ax + bx + cx + dx) / 4, (az + bz + cz + dz) / 4);
        for (int z = z0; z <= z1; z++)
            for (int x = x0; x <= x1; x++) {
                if (cells[z * SIZE + x] == 1) continue;
                float px = x + 0.5F, pz = z + 0.5F;
                float e = turn(ax, az, bx, bz, px, pz), f = turn(bx, bz, cx, cz, px, pz), g = turn(cx, cz, dx, dz, px, pz), h = turn(dx, dz, ax, az, px, pz);
                if (e >= 0 && f >= 0 && g >= 0 && h >= 0 || e <= 0 && f <= 0 && g <= 0 && h <= 0) mark(x, z);
            }
    }

    private static float turn(float ax, float az, float bx, float bz, float px, float pz) {
        return (bx - ax) * (pz - az) - (bz - az) * (px - ax);
    }

    private void point(float x, float z) {
        if (x >= 0 && z >= 0 && x < SIZE && z < SIZE) mark((int) x, (int) z);
    }

    private void mark(int x, int z) {
        cells[z * SIZE + x] = 1;
        minX = Math.min(minX, x);
        maxX = Math.max(maxX, x);
        minZ = Math.min(minZ, z);
        maxZ = Math.max(maxZ, z);
    }

    /** Softens its edge, {@code times} cells wide. */
    void soften(int times) {
        for (int n = 0; n < times && !empty(); n++) {
            minX = Math.max(0, minX - 1);
            minZ = Math.max(0, minZ - 1);
            maxX = Math.min(SIZE - 1, maxX + 1);
            maxZ = Math.min(SIZE - 1, maxZ + 1);
            Arrays.fill(spare, 0);
            for (int z = minZ; z <= maxZ; z++) for (int x = minX; x <= maxX; x++) spare[z * SIZE + x] = (get(x - 1, z) + 2 * get(x, z) + get(x + 1, z)) / 4;
            float[] was = cells;
            cells = spare;
            spare = was;
            Arrays.fill(spare, 0);
            for (int z = minZ; z <= maxZ; z++) for (int x = minX; x <= maxX; x++) spare[z * SIZE + x] = (get(x, z - 1) + 2 * get(x, z) + get(x, z + 1)) / 4;
            was = cells;
            cells = spare;
            spare = was;
        }
    }

    private float get(int x, int z) {
        return x < 0 || z < 0 || x >= SIZE || z >= SIZE ? 0 : cells[z * SIZE + x];
    }

    /** How dark it is at ({@code x}, {@code z}) blocks from the middle, 0..1, smooth between the cells. */
    float at(float x, float z) {
        float fx = cell(x) - 0.5F, fz = cell(z) - 0.5F;
        if (fx < minX - 1 || fz < minZ - 1 || fx > maxX + 1 || fz > maxZ + 1) return 0;
        int ix = (int) Math.floor(fx), iz = (int) Math.floor(fz);
        float u = fx - ix, v = fz - iz;
        return (get(ix, iz) * (1 - u) + get(ix + 1, iz) * u) * (1 - v) + (get(ix, iz + 1) * (1 - u) + get(ix + 1, iz + 1) * u) * v;
    }
}
