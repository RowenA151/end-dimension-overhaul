package io.github.rowena151.endoverhaul.boss;

/** The Gathered's sums, free of the game: how many of its faces are out, what is in reach of which arm. */
public final class GatheredRules {
    private GatheredRules() {}

    /** Its faces, and so the parts its health falls into. */
    public static final int FACES = 7;

    /** How many are out at this {@code share} of its health: one for each seventh gone, the great one only in death. */
    public static int out(float share) {
        return Math.max(0, Math.min(FACES - 1, (int) Math.floor((1 - share) * FACES + 1e-4)));
    }

    /** Ticks it rests after a blow, with {@code out} faces gone: half as long with six. */
    public static int rest(int ticks, int out) {
        return Math.round(ticks * (1 - 0.5F * Math.min(out, FACES - 1) / (FACES - 1)));
    }

    /**
     * Whether something {@code ahead} and {@code aside} blocks off is in the way of its arm as that goes out to {@code reach}
     * and closes: a strip from its feet, wider at the hand.
     */
    public static boolean grasped(double ahead, double aside, double reach, double wide) {
        return ahead > 1.5 && ahead < reach + wide && Math.abs(aside) < (ahead > reach - 3 ? wide : wide * 0.55);
    }

    /** What of {@code points} of experience is kept, never more than there was. */
    public static int kept(int points, double share) {
        return (int) Math.max(0, Math.min(points, Math.round(points * share)));
    }

    /** All the experience in a level and the part of the next one: vanilla's own sums. */
    public static int points(int level, float progress) {
        int whole = level <= 16 ? level * level + 6 * level : level <= 31 ? (int) (2.5 * level * level - 40.5 * level + 360) : (int) (4.5 * level * level - 162.5 * level + 2220);
        int next = level >= 30 ? 112 + (level - 30) * 9 : level >= 15 ? 37 + (level - 15) * 5 : 7 + level * 2;
        return whole + Math.round(progress * next);
    }
}
