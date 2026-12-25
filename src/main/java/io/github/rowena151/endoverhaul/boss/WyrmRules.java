package io.github.rowena151.endoverhaul.boss;

/** The True Wyrm's measures and what follows from them (docs/25). Pure maths, shared by both sides, its model's script and the tests. */
public final class WyrmRules {
    private WyrmRules() {}

    /** Links of its body, blocks each, and how far behind the middle of its skull the first begins. */
    public static final int LINKS = 30;
    public static final double LINK = 2.6, NECK = 2.2, LENGTH = NECK + LINKS * LINK;
    /** The links its stars sit on, from its head back. */
    public static final int[] STARS = {6, 13, 20};
    /** Links with a piece of ground grown on them, and how much higher one stands there. */
    public static final int[] ISLETS = {9, 17};
    public static final double ISLET = 0.45;
    /** Half its thickness at the head, and the most of it anywhere (scripts/models/true_wyrm.py). */
    private static final double[][] THICK = {{0, 2.6, 2.4}, {0.1, 3.4, 3.2}, {0.3, 4.4, 3.8}, {0.55, 4.0, 3.4}, {0.8, 2.6, 2.4}, {1, 1.0, 1.2}};
    /** Ticks one link takes to roll all the way round, and how long after the one before it. */
    public static final double ROLL = 26, ROLL_LAG = 0.9;

    private static double thick(double behind, int of) {
        double u = Math.max(0, Math.min(1, (behind - NECK) / (LENGTH - NECK)));
        for (int i = 1; i < THICK.length; i++) {
            if (u > THICK[i][0]) continue;
            double t = (u - THICK[i - 1][0]) / (THICK[i][0] - THICK[i - 1][0]);
            t = t * t * (3 - 2 * t);
            return THICK[i - 1][of] + (THICK[i][of] - THICK[i - 1][of]) * t;
        }
        return THICK[THICK.length - 1][of];
    }

    /** How wide and how tall its trunk is {@code behind} blocks behind its head. */
    public static double width(double behind) {
        return thick(behind, 1);
    }

    public static double height(double behind) {
        return thick(behind, 2);
    }

    /** How far behind its head the middle of link {@code i} is. */
    public static double middle(int i) {
        return NECK + (i + 0.5) * LINK;
    }

    /** How high over the middle of its trunk one stands on its back there. */
    public static double back(double behind) {
        double y = height(behind) / 2 + 0.12;
        for (int i : ISLETS) {
            double off = Math.abs(behind - middle(i)) / LINK;
            y += ISLET * Math.max(0, Math.min(1, (1.25 - off) * 3));
        }
        return y;
    }

    /** How far round (0 to 360 degrees) link {@code i} has rolled {@code t} ticks after its head began to. */
    public static double roll(double i, double t) {
        double u = (t - Math.max(0, i) * ROLL_LAG) / ROLL;
        if (u <= 0 || u >= 1) return 0;
        return 360 * u * u * (3 - 2 * u);
    }

    /** Ticks until its last link has come round. */
    public static int rollEnds() {
        return (int) Math.ceil(ROLL + LINKS * ROLL_LAG);
    }

    /**
     * What of a blow counts: all of it and more on a star that burns, little on its scales while any star does, all of it once
     * none is left.
     */
    public static double share(boolean star, boolean thrown, boolean head, int burning, double onStar, double starThrown, double onHide, double onHead) {
        if (star) return onStar * (thrown ? starThrown : 1);
        if (burning == 0) return 1;
        return head ? onHead : onHide;
    }
}
