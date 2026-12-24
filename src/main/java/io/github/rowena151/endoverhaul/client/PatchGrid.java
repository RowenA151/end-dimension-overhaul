package io.github.rowena151.endoverhaul.client;

import net.minecraft.util.Mth;

/** {@link Starveil#patch} for many places close together: the grid's own values are worked out once and kept while the window over them stays. */
final class PatchGrid {
    private int x0, z0, wide, deep;
    private float[] grid = {};

    /** Gets ready for every place within {@code reach} of {@code (x, z)}. */
    void over(double x, double z, double reach) {
        reach += 0.01; // the caller's own rounding must not step over the edge
        int nx = Mth.floor(x - reach), nz = Mth.floor(z - reach), w = Mth.floor(x + reach) + 2 - nx, d = Mth.floor(z + reach) + 2 - nz;
        if (nx == x0 && nz == z0 && w == wide && d == deep) return;
        x0 = nx;
        z0 = nz;
        wide = w;
        deep = d;
        if (grid.length < w * d) grid = new float[w * d];
        for (int j = 0; j < d; j++) for (int i = 0; i < w; i++) grid[j * w + i] = (float) Starveil.rnd(nx + i, nz + j);
    }

    /** The noise there, in [0, 1]. */
    float at(double x, double z) {
        int ix = Mth.floor(x), iz = Mth.floor(z), k = (iz - z0) * wide + ix - x0;
        float fx = (float) (x - ix), fz = (float) (z - iz);
        fx = fx * fx * (3 - 2 * fx);
        fz = fz * fz * (3 - 2 * fz);
        return Mth.lerp(fz, Mth.lerp(fx, grid[k], grid[k + 1]), Mth.lerp(fx, grid[k + wide], grid[k + wide + 1]));
    }
}
