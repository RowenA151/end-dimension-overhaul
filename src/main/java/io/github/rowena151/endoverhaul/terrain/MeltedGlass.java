package io.github.rowena151.endoverhaul.terrain;

/**
 * The parts of a patch of glass melted into the ground (the Obsidian Wastes): burnt stone thinning out round it, a rim
 * thrown up in broken arcs, the sheet itself, and a sunk heart that cooled last and weeps. Pure maths, a
 * function of the column's own rank in the patch field, so chunks agree at their seams.
 */
public final class MeltedGlass {
    private MeltedGlass() {}

    public enum Part { NONE, SCORCHED, RIM, SHEET, HEART }

    /**
     * How the glass is made.
     *
     * @param scorch share of the ground round the glass that may be burnt, as a multiple of the glass's own share
     * @param rim    outer part of a sheet that may stand up as a rim, 0..1 of the way in
     * @param arcs   share of that rim that does
     * @param heart  how far into a sheet its sunk heart starts, 0..1 (1: none)
     */
    public record Settings(double scorch, double rim, double arcs, double heart) {}

    /**
     * What column is, by its {@code rank} in the patch field (0..1, evenly spread; the top {@code share} is glass).
     *
     * @param arc    a slow noise's rank here, 0..1: which stretches of rim stand up
     * @param dither a hash of the column, 0..1: how the burnt stone thins out
     */
    public static Part part(Settings s, double rank, double share, double arc, double dither) {
        if (share <= 0) return Part.NONE;
        double in = in(rank, share);
        if (in > 0) return in < s.rim() ? arc < s.arcs() ? Part.RIM : Part.SHEET : in > s.heart() ? Part.HEART : Part.SHEET;
        double out = -in / Math.max(1e-9, s.scorch());
        return s.scorch() > 0 && out < 1 && dither < 1 - out * out ? Part.SCORCHED : Part.NONE;
    }

    /** How far into its sheet a column lies: 0 at the glass's edge, 1 at the deepest, negative outside. */
    public static double in(double rank, double share) {
        return (rank - (1 - share)) / share;
    }

    /**
     * The chance that a glass block here weeps: {@code crying} of all the glass, gathered in the deepest part of the sheets,
     * whole in the middle and scattered round it, so it reads as one glow and not as specks.
     */
    public static double crying(double crying, double in) {
        if (crying <= 0) return 0;
        return Math.max(0, Math.min(1, (in - (1 - 1.5 * crying)) / crying));
    }
}
