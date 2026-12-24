package io.github.rowena151.endoverhaul.terrain;

/**
 * The Breath Fen's shape and looks (docs/20, 2026-12-19), pure maths: no Minecraft types, so any world-gen thread gets
 * the same answer and it unit tests. A fen patch ({@link io.github.rowena151.endoverhaul.lattice.EndZones#fenDepth})
 * sinks low hollows into the middles of big islands; their floors are Breath Moss and tear pools. How alive the fen
 * looks is the live life value's business (the blocks and the client), never this class's: world gen only decides
 * what is there.
 */
public final class BreathFen {
    private BreathFen() {}

    /**
     * The hollows' numbers.
     *
     * @param maxDepth   deepest a hollow sinks below the island's top, blocks
     * @param edgeRamp   patch-rank units over which a hollow deepens in from the patch's edge (larger is gentler)
     * @param minRadius  islands smaller than this (radius, blocks) get no hollow
     * @param fullRadius islands this big or bigger get the full depth
     * @param rimF       island height (vanilla island-height units, 80 a plateau) where hollowing starts; the rim stays whole
     * @param fullF      island height from which the hollow is full depth
     * @param basinScale rough size of one hollow inside a patch, blocks (the basin noise's grid)
     * @param basinShare share of the depth the basin noise decides (the rest is the patch's own bowl)
     * @param solidBelow least solid rock left under a hollow's floor in a column; thinner rock (a ribbon, an arch) is left alone
     */
    public record Settings(double maxDepth, double edgeRamp, double minRadius, double fullRadius, double rimF, double fullF, int basinScale,
            double basinShare, int solidBelow) {
        public static final Settings DEFAULT = new Settings(8, 0.045, 28, 56, 24, 60, 44, 0.6, 6);
    }

    /**
     * How deep the hollow is at a column, blocks (fractional; round with {@link #blocks}): 0 outside a patch, on small
     * islands, on an island's rim and where the clearance {@code mask} (0..1: structures, perches, paths, wells) is 0.
     *
     * @param depth  how far into a Fen patch the column lies, patch-rank units (positive inside)
     * @param f      the island height value at the column (vanilla units)
     * @param radius the radius of the island the column belongs to, blocks
     * @param mask   the V1-J clearance mask, 0..1
     * @param basin  the basin noise at the column, 0..1
     */
    public static double hollow(Settings s, double depth, double f, double radius, double mask, double basin) {
        if (!(depth > 0) || !(mask > 0) || s.maxDepth() <= 0) return 0;
        double edge = smooth(depth / Math.max(1e-6, s.edgeRamp()));
        double big = smooth((radius - s.minRadius()) / Math.max(1e-6, s.fullRadius() - s.minRadius()));
        double thick = smooth((f - s.rimF()) / Math.max(1e-6, s.fullF() - s.rimF()));
        double b = 1 - s.basinShare() + s.basinShare() * Math.max(0, Math.min(1, basin));
        return s.maxDepth() * edge * big * thick * Math.min(1, mask) * b;
    }

    /**
     * A hollow cut into terraced rings (change plan Dec 20: "hollows become 4-5 terraced rings of pools"): the hollow's
     * share of {@code maxDepth} picks one of {@code steps} whole steps, each {@code height} blocks, so the floor is flat
     * rings with a lip between. Rounds a little toward the deeper step, so the deepest ring has room. 0 stays 0; with
     * no steps the plain rounded depth.
     */
    public static int terraced(double hollow, double maxDepth, int steps, int height) {
        if (!(hollow > 0) || maxDepth <= 0) return 0;
        if (steps <= 0) return blocks(hollow);
        int level = (int) Math.floor(Math.min(1, hollow / maxDepth) * steps + 0.35);
        return Math.max(0, Math.min(steps, level)) * Math.max(1, height);
    }

    /** A hollow's depth in whole blocks. */
    public static int blocks(double hollow) {
        return (int) Math.floor(hollow + 0.5);
    }

    /** How strongly a column belongs to the fen, 0..1: what its moss cover follows (thin over {@code ramp} rank units at a patch's edge). */
    public static double strength(double ramp, double depth, double mask) {
        if (!(depth > 0) || !(mask > 0)) return 0;
        return smooth(depth / Math.max(1e-6, ramp)) * Math.min(1, mask);
    }

    /**
     * Whether a column's floor is moss: the moss covers up to {@code share} of a fen's floor, less toward its edge, in
     * ragged patches ({@code n}, 0..1, a blend of fine noise and a per-block hash). End Stone shows through the rest.
     */
    public static boolean moss(double strength, double share, double n) {
        return n < share * Math.pow(Math.max(0, Math.min(1, strength)), 0.7);
    }

    /** How a fen looks at a life value: alive at or above {@code aliveLife}, dead below {@code deadLife}, unchanged between. */
    public enum Look { ALIVE, DEAD, BETWEEN }

    public static Look look(double life, double deadLife, double aliveLife) {
        if (life >= aliveLife) return Look.ALIVE;
        if (life < deadLife) return Look.DEAD;
        return Look.BETWEEN;
    }

    /**
     * Whether a grey moss block at a spot crumbles to bare stone when dead: a fixed share of spots ({@code crumbleShare})
     * by a per-block hash {@code h} (0..1), so a dead fen is patchy grey and stone, never all stone, and some grey moss is
     * always left to come back to life.
     */
    public static boolean crumbles(double h, double crumbleShare) {
        return h < crumbleShare;
    }

    static double smooth(double t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }
}
