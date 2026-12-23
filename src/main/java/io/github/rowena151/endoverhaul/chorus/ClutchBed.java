package io.github.rowena151.endoverhaul.chorus;

/**
 * The bed a brood Wyrm wore into the ground round her clutch (docs/11): she lay in one long coil about the nest, her body
 * pressed a trough a block deep and shouldered the stone up outside it, and when she left she swam off across the ground,
 * so the coil runs out in a winding trail that shallows away. Pure maths: no Minecraft types, the same for whoever asks.
 */
public final class ClutchBed {
    private ClutchBed() {}

    /** What the bed makes of a column. */
    public enum Part { NONE, TROUGH, BANK }

    /** Half the width of the trough her body left, and of trough and bank together. */
    static final double HALF = 1.1, BANK = 2.3;
    /** The coil's middle line where it begins, round the nest's rim, and how far out one turn brings it. */
    static final double INNER = 5.3, TURN = 2.7;
    /** How far the trail swings to a side, and the length of one swing there and back. */
    private static final double SWING = 2.2, WAVE = 11.0;

    /** The farthest from the nest's middle that a bed with a trail of {@code trail} blocks reaches. */
    public static int reach(int trail) {
        double out = INNER + TURN;
        return (int) Math.ceil(Math.max(Math.hypot(out + SWING, trail), out) + BANK);
    }

    /**
     * The part at offset (dx, dz) from the nest's middle.
     *
     * @param way   the angle at which the coil ends and she left
     * @param hand  1 or -1: which way round she lay
     * @param trail how far her trail runs from the coil
     */
    public static Part at(double dx, double dz, double way, int hand, int trail) {
        double cos = Math.cos(way), sin = Math.sin(way);
        double u = dx * cos + dz * sin, v = (-dx * sin + dz * cos) * hand; // the coil ends on +u, heading +v
        double r = Math.hypot(u, v), turned = Math.atan2(v, u) / (Math.PI * 2);
        if (turned <= 0) turned += 1; // 0 where it begins, 1 where she left
        double off = r - (INNER + TURN * turned);
        if (Math.abs(off) <= HALF) return Part.TROUGH;
        if (v > 0 && v <= trail) {
            double side = u - (INNER + TURN + SWING * Math.sin(v / WAVE * Math.PI * 2));
            double wide = HALF * Math.min(1, 2 * (1.25 - v / trail)); // it runs out thin
            if (Math.abs(side) <= wide) return Part.TROUGH;
        }
        return off > 0 && off <= BANK && !(v > 0 && v <= trail && Math.abs(u - INNER - TURN - SWING * Math.sin(v / WAVE * Math.PI * 2)) < HALF + 0.5) ? Part.BANK : Part.NONE;
    }
}
