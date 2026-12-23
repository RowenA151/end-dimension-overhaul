package io.github.rowena151.endoverhaul.fray;

import java.util.UUID;
import javax.annotation.Nullable;

/** The sums behind {@link Frays}, free of Minecraft types. Times are game ticks. */
public final class FrayRules {
    private FrayRules() {}

    /** Before any game time there is. */
    public static final long NEVER = Long.MIN_VALUE / 2;

    /**
     * Whether one struck by someone new turns on them: at once if it fights nobody, else only when {@code hold} ticks went
     * by with no blow between it and the one it is fighting, or a crowd would have it spinning on the spot.
     */
    public static boolean turns(boolean fighting, long now, long lastBlow, int hold) {
        return !fighting || now - lastBlow >= hold;
    }

    /** Whether it gives up on a foe it can't get at: {@code patience} ticks without a blow either way. */
    public static boolean tired(long now, long lastBlow, int patience) {
        return now - lastBlow > patience;
    }

    /** Which of two players had a hand in it last, within {@code window} ticks; null if neither did. */
    @Nullable
    public static UUID hand(@Nullable UUID one, long oneAt, @Nullable UUID other, long otherAt, long now, int window) {
        boolean a = one != null && now - oneAt <= window, b = other != null && now - otherAt <= window;
        if (a && b) return oneAt >= otherAt ? one : other;
        return a ? one : b ? other : null;
    }

    /** What of a blow of {@code hurt} lands on one with {@code health} left in a quarrel nobody dies of. */
    public static float spared(float hurt, float health) {
        return Math.max(0, Math.min(hurt, health - 1));
    }

    /** Whether one with {@code health} of {@code most} left gives way, at the share {@code yield} or its last two points. */
    public static boolean yields(float health, float most, double yield) {
        return health <= Math.max(2, most * yield);
    }

    /** What two creatures take when one is flung into the other at {@code speed} blocks a tick; 0 below {@code least}. */
    public static double crash(double speed, double least, double base, double perSpeed, double most) {
        return speed < least ? 0 : Math.min(most, base + (speed - least) * perSpeed);
    }

    /** How fast (level, blocks a tick) a knock of {@code strength} away from (x, z) leaves one that moved at (vx, vz): vanilla's sum. */
    public static double flung(double vx, double vz, double strength, double x, double z) {
        double l = Math.sqrt(x * x + z * z);
        if (strength <= 0 || l < 1.0E-5) return 0;
        return Math.hypot(vx / 2 - x / l * strength, vz / 2 - z / l * strength);
    }
}
