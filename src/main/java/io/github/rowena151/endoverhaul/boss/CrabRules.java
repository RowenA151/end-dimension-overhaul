package io.github.rowena151.endoverhaul.boss;

/** The Great Crab's sums, free of the game: which way its claws hang, how its house breaks, how it throws. */
public final class CrabRules {
    private CrabRules() {}

    /** Pieces of its house that can come off, in the order they do ({@link GreatCrab#PIECES}). */
    public static final int PIECES = 5;

    /** How many of them are gone at this {@code share} of its health: one at each sixth. */
    public static int broken(float share) {
        return Math.max(0, Math.min(PIECES, (int) Math.floor((1 - share) * (PIECES + 1) + 1e-4)));
    }

    /** 0 whole, 1 below two thirds of its health, 2 below one third. */
    public static int anger(float share) {
        return share <= 1 / 3F ? 2 : share <= 2 / 3F ? 1 : 0;
    }

    /** Where the point of its great claw is through the clip {@code toss}, every tenth of a second: right, up and ahead, in blocks (scripts/models/great_crab_anims.py). */
    private static final double[][] CLAW = {{2.05, 1.22, 5.70}, {1.96, 1.44, 5.57}, {1.44, 2.23, 5.20}, {0.74, 3.04, 4.57}, {0.18, 3.40, 4.07}, {-0.03, 3.48, 3.84}, {-0.03, 3.48, 3.84},
            {-0.03, 3.48, 3.84}, {-0.03, 3.48, 3.84}, {-0.03, 3.48, 3.84}, {-0.03, 3.48, 3.84}, {-0.04, 3.45, 3.86}, {-0.20, 2.95, 4.08}, {-0.15, 2.53, 4.34}, {1.24, 2.87, 4.75},
            {1.42, 5.10, 3.28}, {-1.33, 4.04, 2.43}};

    /** The claw's point {@code seconds} into {@code toss}: right, up, ahead. */
    public static double[] claw(double seconds) {
        double at = Math.max(0, Math.min(CLAW.length - 1.001, seconds * 10));
        int i = (int) at;
        double f = at - i;
        double[] out = new double[3];
        for (int k = 0; k < 3; k++) out[k] = CLAW[i][k] + (CLAW[i + 1][k] - CLAW[i][k]) * f;
        return out;
    }

    /** Ticks a throw over {@code blocks} takes. */
    public static int flight(double blocks) {
        return (int) Math.max(9, Math.min(38, 6 + blocks * 0.72));
    }

    /**
     * The speed along one axis that carries a thrown thing {@code far} blocks in {@code ticks}, with {@code gravity} pulling
     * the other way each tick and the air keeping {@code drag} of its speed, in the order vanilla does both.
     */
    public static double launch(double far, int ticks, double gravity, double drag) {
        double sum = (1 - Math.pow(drag, ticks)) / (1 - drag), fallen = 0, v = 0;
        for (int i = 0; i < ticks; i++) {
            fallen += v;
            v = v * drag - gravity;
        }
        return (far - fallen) / sum;
    }

    /** Whether a blow from {@code dx, dz} (from it to whoever struck) meets the house on its back; it faces {@code yaw} degrees. */
    public static boolean behind(double dx, double dz, float yaw) {
        double r = Math.toRadians(yaw), len = Math.sqrt(dx * dx + dz * dz);
        return len > 1e-4 && (-Math.sin(r) * dx + Math.cos(r) * dz) / len < -0.2;
    }
}
