package io.github.rowena151.endoverhaul.skylayer;

import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.skylayer.SkyShapes.Mat;
import java.util.ArrayDeque;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** A piece of the sky as the feature lays it, and where a player on foot can get to in it. */
record SkyWalk(Map<At, Mat> blocks) {
    static final Set<Mat> VINES = EnumSet.of(Mat.VINE, Mat.VINE_RIPE, Mat.VINE_TIP);

    record At(int x, int y, int z) {}

    /** Every chunk within {@code far} of End (x, z). */
    static SkyWalk of(ClusterLattice l, SkyLayout.Params p, int x, int z, int far) {
        Map<At, Mat> out = new HashMap<>();
        for (int cx = (x - far) >> 4; cx <= (x + far) >> 4; cx++)
            for (int cz = (z - far) >> 4; cz <= (z + far) >> 4; cz++)
                for (SkyShapes.Shape s : SkyLayout.shapesNear(l, p, cx << 4, cz << 4)) s.fill(cx << 4, cz << 4, (bx, by, bz, m) -> out.put(new At(bx, by, bz), m));
        return new SkyWalk(out);
    }

    boolean solid(int x, int y, int z) {
        Mat m = blocks.get(new At(x, y, z));
        return m != null && !VINES.contains(m) && m != Mat.SHULKER;
    }

    /** Whether a player can be with their feet at (x, y, z): on the ground there, or holding on to a vine. */
    boolean hold(int x, int y, int z) {
        return !solid(x, y, z) && !solid(x, y + 1, z) && (solid(x, y - 1, z) || VINES.contains(blocks.get(new At(x, y, z))));
    }

    /** Every place a player can get to from {@code from}: steps, climbs of one, jumps over two blocks, drops of three, and up and down a vine. */
    Set<At> reach(At from) {
        Set<At> seen = new HashSet<>(Set.of(from));
        ArrayDeque<At> next = new ArrayDeque<>(seen);
        while (!next.isEmpty()) {
            At p = next.poll();
            for (int dx = -3; dx <= 3; dx++)
                for (int dz = -3; dz <= 3; dz++)
                    for (int dy = 1; dy >= -3; dy--) {
                        double d = Math.hypot(dx, dz);
                        if (d > 3.2 || d == 0 && dy == 0) continue;
                        At q = new At(p.x + dx, p.y + dy, p.z + dz);
                        if (!hold(q.x, q.y, q.z) || dy > 0 && solid(p.x, p.y + 2, p.z)) continue;
                        int mx = p.x + Math.round(dx / 2f), mz = p.z + Math.round(dz / 2f), hi = Math.max(p.y, q.y);
                        if (d > 1.5 && (solid(mx, hi, mz) || solid(mx, hi + 1, mz) || solid(p.x, p.y + 2, p.z))) continue;
                        if (seen.add(q)) next.add(q);
                    }
        }
        return seen;
    }
}
