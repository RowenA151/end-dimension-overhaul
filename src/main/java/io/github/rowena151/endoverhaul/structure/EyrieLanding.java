package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.Satellite;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModLith;
import io.github.rowena151.endoverhaul.rift.RiftLattice;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * The Eyrie's landing (eyrie_landing, an {@link ArrivalRoomPiece} with {@code eyrie: true}): the hub round the Eyrie
 * centre where the portal stands. Its shrines ({@link EyrieShrine}) hold the chained halves in a ring (every satellite's
 * link arrives here keyless; the chains hold only the way back), and the paths lead to the portal home; this lays the
 * worn paving that ties them together: a broken ring walk through the shrines and a path in from each shrine toward the
 * portal, both only over open ground, never over the Spire's forecourt. One or two shrines are grand arches
 * ({@link #grand}); the rest are light posts, so up to eleven halves round the portal stay a calm ring.
 */
public final class EyrieLanding {
    private EyrieLanding() {}

    /** How far below the floor a shrine's plinth is founded, at most. */
    public static final int FOUNDATION = 16;

    /** The landing piece's box round the Eyrie centre: the ring, its shrines' canopies, their foundations. */
    public static BoundingBox box(BlockPos c) {
        int r = RiftLattice.EYRIE_RING_WIDE + EyrieShrine.R + 2;
        return new BoundingBox(c.getX() - r, c.getY() - FOUNDATION - 4, c.getZ() - r, c.getX() + r, c.getY() + EyrieShrine.CLEAR + 1, c.getZ() + r);
    }

    /** The side of a shrine at (dx, dz) from the centre that faces away from it, toward its satellite. */
    public static Direction outward(int dx, int dz) {
        return Math.abs(dx) >= Math.abs(dz) ? (dx >= 0 ? Direction.EAST : Direction.WEST) : (dz >= 0 ? Direction.SOUTH : Direction.NORTH);
    }

    /** Reads the ground for {@link #ring}: the top solid block's relative y in a column (null over the void). */
    @FunctionalInterface
    public interface Ground {
        Integer top(int x, int z);
    }

    /** Whether relative (x, z) lies on the Spire's forecourt (or its edge), which the Spire paves itself. */
    static boolean court(int x, int z) {
        if (!EndOverhaulConfig.spire()) return false;
        int off = EndOverhaulConfig.spireOffset();
        return Math.abs(x) <= SpireBlueprint.COURT_HALF + 1 && z >= off + SpireBlueprint.COURT_Z0 - 1 && z <= off + SpireBlueprint.COURT_Z1 + 1;
    }

    /** Whether a shrine's 5x5 plinth at (dx, dz) from the centre would stand on the Spire's forecourt or rock. */
    public static boolean nearSpire(int dx, int dz) {
        if (!EndOverhaulConfig.spire()) return false;
        int off = EndOverhaulConfig.spireOffset();
        for (int x = dx - EyrieShrine.R; x <= dx + EyrieShrine.R; x++)
            for (int z = dz - EyrieShrine.R; z <= dz + EyrieShrine.R; z++)
                if (court(x, z) || SpireBlueprint.oct(x, z - off, SpireBlueprint.ROCK + 2)) return true;
        return false;
    }

    /**
     * Which halves (x, z pairs from the Eyrie centre) stand under a grand arch; the rest get the light post. The arch
     * goes to the half farthest from the Spire (it frames the view out from the portal), and with six or more halves a
     * second to the one most nearly across from it, at least a right angle round. Never a half by the Spire, whose
     * forecourt and tower stay clear. Pure in the positions, so the Spire and the landing agree.
     */
    public static boolean[] grand(int[] halves) {
        int n = halves.length / 2;
        boolean[] g = new boolean[n];
        int first = -1;
        for (int i = 0; i < n; i++) {
            if (nearSpire(halves[2 * i], halves[2 * i + 1])) continue;
            if (first < 0 || halves[2 * i + 1] < halves[2 * first + 1]
                    || halves[2 * i + 1] == halves[2 * first + 1] && Math.abs(halves[2 * i]) < Math.abs(halves[2 * first])) first = i;
        }
        if (first < 0) return g;
        g[first] = true;
        if (n < 6) return g;
        int second = -1;
        double best = 0; // the dot of the unit directions: at most 0 (a right angle or more)
        for (int i = 0; i < n; i++) {
            if (i == first || nearSpire(halves[2 * i], halves[2 * i + 1])) continue;
            double dot = (halves[2 * i] * (double) halves[2 * first] + halves[2 * i + 1] * (double) halves[2 * first + 1])
                    / (Math.hypot(halves[2 * i], halves[2 * i + 1]) * Math.hypot(halves[2 * first], halves[2 * first + 1]) + 1e-9);
            if (dot <= best) {
                best = dot;
                second = i;
            }
        }
        if (second >= 0) g[second] = true;
        return g;
    }

    private static double hash(long seed, int x, int z, int salt) {
        long h = seed ^ x * 0x9E3779B97F4A7C15L ^ z * 0xC2B2AE3D27D4EB4FL ^ salt * 0x165667B19E3779F9L;
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        return ((h ^ (h >>> 31)) >>> 11) * 0x1.0p-53;
    }

    /**
     * Lays the paving: the ring walk at the shrines' radius and a path in from each shrine to the portal's plaza, in
     * worn End Stone bricks with a void slate tile here and there, broken where the ground shows through (all void slate
     * read as holes in the pale ground, 2026-12-22). Replaces only the top block.
     */
    public static void ring(EyriePortal.Setter set, Ground ground, long seed, Cluster c, int endScale, int cx, int cz) {
        int ring = RiftLattice.eyrieRing(c), reach = ring + 1;
        for (int x = -reach; x <= reach; x++)
            for (int z = -reach; z <= reach; z++) {
                double d = Math.sqrt(x * x + z * z);
                boolean onRing = Math.abs(d - ring) <= 0.9;
                boolean onPath = false;
                if (!onRing && d >= 3 && d < ring)
                    for (Satellite s : c.satellites()) {
                        int[] h = RiftLattice.eyrieHalf(c, s, endScale);
                        double hx = h[0] - cx, hz = h[1] - cz, len = Math.sqrt(hx * hx + hz * hz);
                        if (len < 1) continue;
                        double along = (x * hx + z * hz) / len, across = Math.abs(x * hz - z * hx) / len;
                        if (along > 0 && across <= 0.7) onPath = true;
                    }
                if (!onRing && !onPath || court(x, z)) continue;
                double k = hash(seed, cx + x, cz + z, 1);
                if (k < 0.18) continue; // the ground shows through
                Integer y = ground.top(x, z);
                if (y == null || y > 2 || y < -4) continue;
                set.set(x, y, z, (k < 0.45 ? Blocks.END_STONE_BRICKS : k < 0.7 ? ModEndStone.CRACKED_END_STONE_BRICKS.get() : k < 0.86 ? ModLith.WORN_END_STONE.get()
                        : ModGround.VOID_SLATE_TILES.get()).defaultBlockState());
            }
    }
}
