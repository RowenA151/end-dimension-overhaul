package io.github.rowena151.endoverhaul.migration;

import io.github.rowena151.endoverhaul.terrain.DeepLayer;
import javax.annotation.Nullable;

/**
 * What stands in the way in the deep void (docs/22), for the Gloamfish's undertows: the deep layer's shoals, shards and
 * stacks from their own maths, with room under a shoal for what hangs there, the columns of the Tearspouts, and whatever
 * else {@link Other} names. Pure maths; not thread safe (a new one for each route).
 */
public final class DeepAir implements RouteFinder.Filled {
    /** What else fills the deep void; the world's is worldgen/DeepVoid. */
    public interface Other {
        /** Whether an island stands over (x, z): no route goes there. */
        boolean roofed(int x, int z);

        /** Whether something but the deep layer's rock is at (x, y, z). */
        default boolean at(int x, int y, int z) {
            return false;
        }
    }

    public final DeepLayer layer;
    private final Other other;
    private final int bottom, hang;
    private final DeepLayer.Column col = new DeepLayer.Column();

    /**
     * @param bottom the lowest height a route may use, as its {@link RouteFinder} has it
     * @param hang blocks kept clear under a shoal: its drips, vines and End Rods
     */
    public DeepAir(DeepLayer layer, Other other, int bottom, int hang) {
        this.hang = hang;
        this.layer = layer;
        this.other = other;
        this.bottom = bottom;
    }

    @Override
    public long mask(int cellX, int cellZ) {
        int c = RouteFinder.CELL, x0 = cellX * c, z0 = cellZ * c;
        if (other.roofed(x0 + c / 2, z0 + c / 2)) return -1L;
        long m = 1; // the lowest cell always, so nothing swims in the sea
        for (int x = x0; x < x0 + c; x++)
            for (int z = z0; z < z0 + c; z++) {
                if (layer.inHole(x, z)) return -1L;
                layer.column(x, z, col);
                for (int k = 0; k < 64 && bottom + k * c < 32; k++) {
                    if ((m >>> k & 1) != 0) continue;
                    for (int y = bottom + k * c; y < bottom + (k + 1) * c; y++)
                        if (rock(y) || other.at(x, y, z)) {
                            m |= 1L << k;
                            break;
                        }
                }
            }
        return m;
    }

    private boolean rock(int y) {
        for (int i = 0; i < col.n; i++) if (y >= col.lo[i] - hang && y <= col.hi[i]) return true;
        return col.stack != null && layer.density(col, y) > 0;
    }

    /** The highest ground over (x, z), or NaN. */
    public double top(double x, double z) {
        layer.column((int) Math.floor(x), (int) Math.floor(z), col);
        return col.top();
    }

    /**
     * The shoal in the {@code cell}-block square (i, j) that an undertow should call at: the widest that is out in the open,
     * has no Tearspout and stands {@code in} blocks inside the square; null for none.
     */
    @Nullable
    public DeepLayer.Slab landing(int i, int j, int cell, int in) {
        int g = layer.settings().cell();
        DeepLayer.Slab best = null;
        for (int a = Math.floorDiv(i * cell, g); a <= Math.floorDiv((i + 1) * cell, g); a++)
            for (int b = Math.floorDiv(j * cell, g); b <= Math.floorDiv((j + 1) * cell, g); b++) {
                DeepLayer.Slab s = layer.slab(a, b);
                if (s == null || s.hasSpout() || best != null && s.r() <= best.r()) continue;
                if (s.x() < i * cell + in || s.x() >= (i + 1) * cell - in || s.z() < j * cell + in || s.z() >= (j + 1) * cell - in) continue;
                if (!other.roofed((int) s.x(), (int) s.z())) best = s;
            }
        return best;
    }
}
