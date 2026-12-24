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
 * court that ties them together ({@link #paving}): a broken round walk through the shrines with a purpur kerb, a path in from
 * each toward the portal, a bench to watch the gates from, and the furrows the dragon's claws left across walk and bench, only over open ground, never over the Spire's forecourt. One or two shrines are grand arches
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

    /** The paving's half widths: of the ring walk with its purpur kerb outside, and of a path in from a shrine. */
    private static final double WALK = 1.5, PATH = 1.5;
    /** The dragon's rake across the court: how long each claw's furrow is to either side of the ring, and how far apart they run. */
    private static final double RAKE = 4.5, CLAWS = 2.5;

    /** The First's bench outside the walk, on the side the furrows cross: how far out it stands, and how far it runs to either side of them. */
    private static final double BENCH = 3.8, BENCH_RUN = 11.5;

    /** What the court has at a place; a bench stands on the ground as it is, its seat purpur like the kerb (brick is lost on End Stone), its ends whole blocks. */
    enum Paving { NONE, BRICK, KERB, FURROW, BENCH, BENCH_END }

    /**
     * The landing's court at (x, z) from the centre, pure in the seed and the halves: the First's round walk by which every
     * gate was reached, kerbed in purpur (which is what shows on End Stone from afar), a path in from each half to the
     * portal, both worn through in patches, and three furrows where the dragon came down across it, on the side away from the
     * Spire. There the First had a long bench, bowed with the walk, to sit and watch the gates; the furrows go straight
     * through it.
     */
    static Paving paving(long seed, int ring, int[] halves, int x, int z) {
        double d = Math.sqrt(x * x + z * z);
        // the furrows run across the ring, a little aslant, on a bearing within 50 degrees of straight out from the Spire
        double bearing = -Math.PI / 2 + (hash(seed, 0, 0, 5) - 0.5) * 1.75, lean = bearing + (hash(seed, 0, 0, 6) < 0.5 ? 0.45 : -0.45);
        double rx = x - Math.cos(bearing) * ring, rz = z - Math.sin(bearing) * ring;
        double along = rx * Math.cos(lean) + rz * Math.sin(lean), across = -rx * Math.sin(lean) + rz * Math.cos(lean);
        for (int claw = -1; claw <= 1; claw++)
            if (Math.abs(across - claw * CLAWS) <= 0.55 && Math.abs(along - claw * 0.8) <= RAKE - Math.abs(claw)) return Paving.FURROW;
        double off = d - ring;
        if (Math.abs(off - BENCH) <= 0.5) {
            double run = Math.abs(Math.IEEEremainder(Math.atan2(z, x) - bearing, 2 * Math.PI)) * (ring + BENCH);
            // between the claws and a block to either side of them nothing of it stands
            if (run <= BENCH_RUN && Math.abs(across) > CLAWS + 1.2) return run > BENCH_RUN - 1.5 ? Paving.BENCH_END : Paving.BENCH;
        }
        boolean onRing = Math.abs(off) <= WALK + 0.5;
        if (!onRing) {
            if (d >= ring || d < 3) return Paving.NONE;
            boolean onPath = false;
            for (int i = 0; i + 1 < halves.length && !onPath; i += 2) {
                double hx = halves[i], hz = halves[i + 1], len = Math.sqrt(hx * hx + hz * hz);
                onPath = len >= 1 && x * hx + z * hz > 0 && Math.abs(x * hz - z * hx) / len <= PATH;
            }
            if (!onPath) return Paving.NONE;
        }
        boolean kerb = onRing && off > WALK - 0.5;
        // worn through in patches, and torn wider round the furrows
        double worn = patch(seed, x, z) + (Math.abs(across) < CLAWS + 2 && Math.abs(along) < RAKE ? 0.2 : 0) - (kerb ? 0.08 : 0);
        return worn > 0.68 ? Paving.NONE : kerb ? Paving.KERB : Paving.BRICK;
    }

    /** Smooth noise in [0, 1) in patches about four blocks across. */
    private static double patch(long seed, int x, int z) {
        int s = 4, i = Math.floorDiv(x, s), j = Math.floorDiv(z, s);
        double u = (Math.floorMod(x, s) + 0.5) / s, v = (Math.floorMod(z, s) + 0.5) / s;
        u = u * u * (3 - 2 * u);
        v = v * v * (3 - 2 * v);
        double a = hash(seed, i, j, 7) * (1 - u) + hash(seed, i + 1, j, 7) * u, b = hash(seed, i, j + 1, 7) * (1 - u) + hash(seed, i + 1, j + 1, 7) * u;
        return a * (1 - v) + b * v;
    }

    /**
     * Lays the court ({@link #paving}) on the ground as it lies, a step up or down where that steps: End Stone Brick, some
     * cracked or worn, a purpur kerb, and scorched End Stone in the furrows. Replaces only the top block, or opens it.
     */
    public static void ring(EyriePortal.Setter set, Ground ground, long seed, Cluster c, int endScale, int cx, int cz) {
        int ring = RiftLattice.eyrieRing(c), reach = ring + 5, n = 0;
        int[] halves = new int[c.satellites().size() * 2];
        for (Satellite s : c.satellites()) {
            int[] h = RiftLattice.eyrieHalf(c, s, endScale);
            halves[n++] = h[0] - cx;
            halves[n++] = h[1] - cz;
        }
        for (int x = -reach; x <= reach; x++)
            for (int z = -reach; z <= reach; z++) {
                Paving p = paving(seed, ring, halves, x, z);
                if (p == Paving.NONE || court(x, z)) continue;
                Integer y = ground.top(x, z);
                if (y == null || y > 2 || y < -4) continue;
                if (p == Paving.FURROW) {
                    set.set(x, y, z, Blocks.AIR.defaultBlockState());
                    set.set(x, y - 1, z, ModGround.SCORCHED_END_STONE.get().defaultBlockState());
                    continue;
                }
                double k = hash(seed, cx + x, cz + z, 1);
                if (p == Paving.BENCH || p == Paving.BENCH_END) {
                    set.set(x, y + 1, z, (p == Paving.BENCH ? Blocks.PURPUR_SLAB : ModEndStone.CHISELED_END_STONE_BRICKS.get()).defaultBlockState());
                    continue;
                }
                set.set(x, y, z, (p == Paving.KERB ? Blocks.PURPUR_BLOCK : k < 0.62 ? Blocks.END_STONE_BRICKS : k < 0.88 ? ModEndStone.CRACKED_END_STONE_BRICKS.get() : ModLith.WORN_END_STONE.get()).defaultBlockState());
            }
    }
}
