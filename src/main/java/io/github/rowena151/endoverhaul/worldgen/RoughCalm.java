package io.github.rowena151.endoverhaul.worldgen;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.shelf.CathedralSites;
import io.github.rowena151.endoverhaul.shelf.CrystalCathedralFeature;
import io.github.rowena151.endoverhaul.terrain.CellCache;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * How much of the Wastes' roughness ({@link RoughWastesFeature}) each column of a chunk takes, 0 to 1. Whole chunks are left
 * alone (a domain's, a lifted island's, one with a hanging range), and so is the ground of a structure; shears and steps used
 * to stop dead at their edges, which left straight walls 2 to 6 blocks high along the chunk grid (Dec 24, seen from above).
 * Now they die away toward them. Chunks are judged by the seed alone and structures by the starts every chunk round them can
 * see, so neighbours agree on their shared edge.
 */
final class RoughCalm {
    private static volatile Still last;

    /** The roughness at each chunk's middle, NaN for one left alone, worked out once each. */
    private record Still(ClusterLattice lattice, CellCache<Double> chunks) {}

    private final List<double[]> boxes = new ArrayList<>(); // x0, z0, x1, z1, blocks to keep off
    private final double fade = EndOverhaulConfig.roughFade();
    /** The zone's roughness at the middles of the chunk and the eight round it (0 where a zone has none). */
    private final double[] zones = new double[9];
    private int x0, z0;

    private RoughCalm() {}

    static void clearCaches() {
        last = null;
    }

    private static double chunk(ClusterLattice l, int cx, int cz) {
        Still s = last;
        if (s == null || s.lattice != l) last = s = new Still(l, new CellCache<>(65536, (a, b) -> {
            EndZones.Zone zone = RoughWastesFeature.zone(l, (a << 4) + 8, (b << 4) + 8);
            double rough = RoughWastesFeature.roughness(zone);
            return rough <= 0 || zone == EndZones.Zone.RIBBON || TallTerrainDensity.liftedIn(l, a, b) || TallTerrainDensity.hangingIn(l, a, b) ? Double.NaN : rough;
        }));
        return s.chunks.get(cx, cz);
    }

    static boolean still(ClusterLattice l, int cx, int cz) {
        return Double.isNaN(chunk(l, cx, cz));
    }

    /**
     * What lies round the chunk being decorated, or null where nothing in it may be roughened. Structures
     * are known from 8 chunks off, no further: a building that reaches over 96 blocks from its start chunk could be missed by
     * the chunk nine away, whose rough ground then doesn't fade toward it.
     */
    @Nullable
    static RoughCalm round(WorldGenLevel level, ClusterLattice l, int cx, int cz) {
        if (still(l, cx, cz)) return null;
        RoughCalm c = new RoughCalm();
        c.x0 = cx << 4;
        c.z0 = cz << 4;
        for (int i = 0; i < 9; i++) {
            double rough = chunk(l, cx + i / 3 - 1, cz + i % 3 - 1);
            c.zones[i] = Double.isNaN(rough) ? 0 : rough;
        }
        int r = (int) Math.ceil(c.fade / 16);
        for (int i = -r; i <= r; i++)
            for (int j = -r; j <= r; j++)
                if (still(l, cx + i, cz + j)) c.boxes.add(new double[] {(cx + i) << 4, (cz + j) << 4, ((cx + i) << 4) + 16, ((cz + j) << 4) + 16, 0});
        int clear = EndOverhaulConfig.roughStructureClear(), far = clear + (int) Math.ceil(c.fade), x0 = cx << 4, z0 = cz << 4;
        for (int i = -8; i <= 8; i++) // the starts a decorating chunk may ask for
            for (int j = -8; j <= 8; j++) {
                if (!level.hasChunk(cx + i, cz + j)) continue;
                for (var start : level.getChunk(cx + i, cz + j, ChunkStatus.STRUCTURE_STARTS).getAllStarts().values()) {
                    if (!start.isValid()) continue;
                    BoundingBox b = start.getBoundingBox();
                    if (b.intersects(x0 - far, z0 - far, x0 + 15 + far, z0 + 15 + far)) c.boxes.add(new double[] {b.minX(), b.minZ(), b.maxX() + 1, b.maxZ() + 1, clear});
                }
            }
        // a Crystal Cathedral is no structure, but people walk up to it from every side
        for (int[] s : CathedralSites.around(l, x0 + 8, z0 + 8, far + CrystalCathedralFeature.REACH + 8)) {
            int w = CrystalCathedralFeature.REACH;
            c.boxes.add(new double[] {s[0] - w, s[1] - w, s[0] + w + 1, s[1] + w + 1, clear});
        }
        return c;
    }

    /** The zones' roughness at column (x, z), eased from chunk middle to chunk middle: a chunk of its own would end in a wall where the zone changes. */
    double rough(int x, int z) {
        double u = (x + 0.5 - x0 + 8) / 16, v = (z + 0.5 - z0 + 8) / 16; // 0.5 to 1.5 across the chunk; 1 is its middle
        int i = u < 1 ? 0 : 1, j = v < 1 ? 0 : 1;
        double a = u - i, b = v - j;
        return (zones[i * 3 + j] * (1 - b) + zones[i * 3 + j + 1] * b) * (1 - a) + (zones[i * 3 + 3 + j] * (1 - b) + zones[i * 3 + 4 + j] * b) * a;
    }

    /** The share of the roughness column (x, z) takes: 0 on ground left alone, 1 from {@code fade} blocks off it. */
    double at(int x, int z) {
        double least = fade, px = x + 0.5, pz = z + 0.5;
        for (double[] b : boxes) {
            double dx = Math.max(0, Math.max(b[0] - px, px - b[2])), dz = Math.max(0, Math.max(b[1] - pz, pz - b[3]));
            double d = Math.sqrt(dx * dx + dz * dz) - b[4];
            if (d <= 0) return 0;
            least = Math.min(least, d);
        }
        return least / fade;
    }
}
