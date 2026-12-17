package io.github.rowena151.endoverhaul.domain;

/**
 * A placed Dragon Heart's breath as storm cells (V1-F), pure (no Minecraft types): a Heart keeps a few cells about it,
 * each born small at the Heart, drifting out on its own bearing (a new one every trip, turning a little as it goes),
 * gathering as it leaves and thinning away at the radius, then born again. Like the deck ({@link BreathDeck}) a cell
 * is a function of the world's time alone, so every player sees the same breath. Inside a domain the cells join the
 * deck at its height and thicken it near the Heart ({@link #feed}).
 */
public final class HeartClouds {
    private HeartClouds() {}

    /**
     * @param radius  blocks out to which a breath cloud drifts before it is gone
     * @param cells   cells about each Heart at once
     * @param cycle   ticks from the Heart out to the radius (each cell's own within a fifth of it)
     * @param density 0..1: how much of a cell is there at its fullest
     */
    public record Params(double radius, int cells, double cycle, double density) {
        public static final Params DEFAULT = new Params(96, 9, 2400, 0.7);
    }

    /** The seed of the Heart at block (x, y, z): its cells' lanes and shapes hang on it. */
    public static long seed(int x, int y, int z) {
        return BreathDeck.mix(BreathDeck.mix(x, z) ^ 0x4EA27L, y);
    }

    /**
     * Cell {@code index} of the Heart seeded {@code seed} at world time {@code time}: its place from the Heart (x, z,
     * blocks), how far out it is (life 0 at the Heart .. 1 at the radius), how much of it there is (0..1) and the seed of
     * its shape for this trip.
     */
    public static BreathDeck.Cell cell(long seed, int index, double time, Params p) {
        long id = BreathDeck.mix(seed, index);
        double period = Math.max(20, p.cycle()) * (0.8 + 0.4 * BreathDeck.unit(id, 1));
        double turns = time / period + BreathDeck.unit(id, 2);
        double trip = Math.floor(turns), life = turns - trip;
        long shape = BreathDeck.mix(id, (long) trip);
        // Lanes share the turn evenly, each trip leaning a little within its lane; it curls as it drifts.
        int n = Math.max(1, p.cells());
        double angle = (index + 0.5 + 0.7 * (BreathDeck.unit(shape, 3) - 0.5)) / n * Math.PI * 2 + life * 0.6;
        double r = Math.max(1, p.radius()) * (0.06 + 0.94 * Math.pow(life, 0.8));
        double weight = clamp(p.density()) * smooth(life / 0.18) * smooth((1 - life) / 0.35);
        return new BreathDeck.Cell(Math.cos(angle) * r, Math.sin(angle) * r, life, weight, shape);
    }

    /** How far through its gathering a cell is (0 a wisp at the Heart, 1 full grown by a third of the way out). */
    public static double grow(double life) {
        return Math.min(1.0, 0.25 + life * 2.5);
    }

    /**
     * How much a Heart {@code distance} blocks off adds to the deck's storm strength there: {@code feed} at the Heart,
     * falling to nothing at the radius.
     */
    public static double feed(double distance, Params p, double feed) {
        double t = clamp(1 - distance / Math.max(1, p.radius()));
        return feed * t * t * (3 - 2 * t);
    }

    private static double clamp(double v) {
        return Math.max(0, Math.min(1, v));
    }

    private static double smooth(double v) {
        double t = clamp(v);
        return t * t * (3 - 2 * t);
    }
}
