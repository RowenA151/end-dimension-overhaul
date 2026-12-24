package io.github.rowena151.endoverhaul.skylayer;

import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;

/**
 * What the sky's islands fill, column by column, read from their shapes a chunk at a time (route planners ask it before
 * any chunk exists). It keeps all it has read and is not thread safe: one plan, one instance.
 */
public final class SkySolid {
    private final ClusterLattice lattice;
    private final SkyLayout.Params sky;
    /** Per chunk, each column's filled heights as a bit set; null for a chunk with nothing in it. */
    private final Map<Long, java.util.BitSet[]> chunks = new HashMap<>();
    /** Per chunk, each column's highest block a rider can stand on: not what grows, lies or is poured there. */
    private final Map<Long, int[]> grounds = new HashMap<>();
    private static final java.util.Set<SkyShapes.Mat> NO_GROUND = java.util.EnumSet.of(SkyShapes.Mat.VINE, SkyShapes.Mat.VINE_RIPE, SkyShapes.Mat.VINE_TIP,
            SkyShapes.Mat.CRYSTAL_CLUSTER_DOWN, SkyShapes.Mat.BREATHBLOOM, SkyShapes.Mat.CHORUS, SkyShapes.Mat.CHORUS_FLOWER, SkyShapes.Mat.TEARS,
            SkyShapes.Mat.SPORE_PUFF, SkyShapes.Mat.DRIFT_CRYSTAL, SkyShapes.Mat.WYRM_EGG, SkyShapes.Mat.UPFALL_BEAM, SkyShapes.Mat.END_ROD, SkyShapes.Mat.CHAIN, SkyShapes.Mat.URN,
            SkyShapes.Mat.TATTERS, SkyShapes.Mat.TATTERS_TIP, SkyShapes.Mat.MOULT_URN,
            SkyShapes.Mat.RUIN_URN, SkyShapes.Mat.STAR_URN, SkyShapes.Mat.SHULKER, SkyShapes.Mat.YOKED, SkyShapes.Mat.STILLED, SkyShapes.Mat.WICK, SkyShapes.Mat.CITY_VAULT_NORTH, SkyShapes.Mat.CITY_VAULT_EAST, SkyShapes.Mat.CITY_VAULT_SOUTH, SkyShapes.Mat.CITY_VAULT_WEST,
            SkyShapes.Mat.SHIP_VAULT_NORTH, SkyShapes.Mat.SHIP_VAULT_EAST, SkyShapes.Mat.SHIP_VAULT_SOUTH, SkyShapes.Mat.SHIP_VAULT_WEST, SkyShapes.Mat.HEAD_NORTH, SkyShapes.Mat.HEAD_EAST, SkyShapes.Mat.HEAD_SOUTH, SkyShapes.Mat.HEAD_WEST,
            SkyShapes.Mat.HUSK_NORTH, SkyShapes.Mat.HUSK_EAST, SkyShapes.Mat.HUSK_SOUTH, SkyShapes.Mat.HUSK_WEST, SkyShapes.Mat.MAGENTA_PANE_X, SkyShapes.Mat.MAGENTA_PANE_Z, SkyShapes.Mat.PINK_PANE_X, SkyShapes.Mat.PINK_PANE_Z, SkyShapes.Mat.MENDER);

    public SkySolid(ClusterLattice lattice, SkyLayout.Params sky) {
        this.lattice = lattice;
        this.sky = sky;
    }

    @Nullable
    public java.util.BitSet column(int x, int z) {
        int x0 = x >> 4 << 4, z0 = z >> 4 << 4;
        long key = (long) x0 << 32 ^ z0 & 0xFFFFFFFFL;
        java.util.BitSet[] c = chunks.get(key);
        if (c == null && !chunks.containsKey(key)) {
            List<SkyShapes.Shape> shapes = SkyLayout.shapesNear(lattice, sky, x0, z0);
            if (!shapes.isEmpty()) {
                java.util.BitSet[] made = new java.util.BitSet[256];
                int[] ground = new int[256];
                Arrays.fill(ground, Integer.MIN_VALUE);
                for (SkyShapes.Shape s : shapes)
                    s.fill(x0, z0, (bx, by, bz, mat) -> {
                        int i = (bx & 15) << 4 | bz & 15;
                        if (by < 0) return;
                        if (made[i] == null) made[i] = new java.util.BitSet(512);
                        made[i].set(by);
                        if (!NO_GROUND.contains(mat)) ground[i] = Math.max(ground[i], by);
                    });
                grounds.put(key, ground);
                c = made;
            }
            chunks.put(key, c);
        }
        return c == null ? null : c[(x & 15) << 4 | z & 15];
    }

    /** The highest ground at (x, z); {@link Integer#MIN_VALUE} for a column with none. */
    public int top(double x, double z) {
        int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
        column(bx, bz);
        int[] g = grounds.get((long) (bx >> 4 << 4) << 32 ^ (bz >> 4 << 4) & 0xFFFFFFFFL);
        return g == null ? Integer.MIN_VALUE : g[(bx & 15) << 4 | bz & 15];
    }

    public boolean open(double x, double z, double half, double lo, double hi) {
        return over(x, z, half, lo, hi) == Double.NEGATIVE_INFINITY;
    }

    /**
     * With anything filled between {@code lo} and {@code hi} within {@code half} of (x, z): the top of what stands
     * there, straight up from it; minus infinity if it is all open.
     */
    public double over(double x, double z, double half, double lo, double hi) {
        double out = Double.NEGATIVE_INFINITY;
        for (int bx = (int) Math.floor(x - half); bx <= Math.floor(x + half); bx++)
            for (int bz = (int) Math.floor(z - half); bz <= Math.floor(z + half); bz++) {
                java.util.BitSet b = column(bx, bz);
                if (b == null) continue;
                int hit = b.nextSetBit(Math.max(0, (int) Math.floor(lo)));
                if (hit < 0 || hit > hi) continue;
                out = Math.max(out, b.nextClearBit(hit));
            }
        return out;
    }
}
