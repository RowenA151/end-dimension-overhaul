package io.github.rowena151.endoverhaul.dragon;

/**
 * Dragon variants by age (docs/20, "Dragon variants"): a dragon's look and strength follow how long its domain has
 * lived, in steps. Step 0 is a young adult (paler, quicker, shorter breath), the last step an old one (darker, scarred,
 * slower, longer and heavier breath); the steps between ease from one to the other. Pure maths, no Minecraft types.
 */
public final class DragonAge {
    private DragonAge() {}

    /** The look a step shows: its own texture (young, plain or old). */
    public static final int YOUNG = 0, ADULT = 1, OLD = 2;

    /**
     * The age step of a dragon whose domain has lived {@code ageTicks}: one step per {@code stepTicks}, from 0 up to
     * {@code steps} (the oldest). A negative age is step 0; no step length makes every dragon as old as it gets.
     */
    public static int step(long ageTicks, long stepTicks, int steps) {
        int top = Math.max(0, steps);
        if (ageTicks <= 0) return 0;
        if (stepTicks <= 0) return top;
        return (int) Math.min(top, ageTicks / stepTicks);
    }

    /** How far step {@code step} is from the youngest (0) to the oldest (1). With no steps every dragon is plain (0.5). */
    public static double share(int step, int steps) {
        if (steps <= 0) return 0.5;
        return Math.max(0, Math.min(1, step / (double) steps));
    }

    /** The look of step {@code step}: {@link #YOUNG} at step 0, {@link #OLD} at the last step, {@link #ADULT} between. */
    public static int look(int step, int steps) {
        if (steps <= 0) return ADULT;
        if (step <= 0) return YOUNG;
        if (step >= steps) return OLD;
        return ADULT;
    }

    /** A value eased from the young one to the old one by {@link #share}. */
    public static double at(double young, double old, int step, int steps) {
        double s = share(step, steps);
        return young + (old - young) * s;
    }

    /**
     * What age does to a dragon: its size (a share of its kind's size), its flying speed, its breath's length (how long
     * a breath cloud lasts) and its breath's weight (the cloud's radius), each a factor (1 is unchanged).
     */
    public record Params(double scale, double speed, double breathLength, double breathSize) {
        public static final Params PLAIN = new Params(1, 1, 1, 1);

        /** Step {@code step} of {@code steps}, eased from {@code young} to {@code old}. */
        public static Params at(int step, int steps, Params young, Params old) {
            return new Params(DragonAge.at(young.scale, old.scale, step, steps), DragonAge.at(young.speed, old.speed, step, steps),
                    DragonAge.at(young.breathLength, old.breathLength, step, steps), DragonAge.at(young.breathSize, old.breathSize, step, steps));
        }
    }

    /**
     * Ticks a domain's dragon has lived (the domain's age): since the world began for a domain whose dragon was never
     * killed (its state never changed since it was first recorded), else since its dragon last came back (a resummon or
     * a wild return), so a dragon that comes back starts young. -1 when its dragon is dead.
     */
    public static long ageTicks(boolean alive, long firstSeen, long stateSince, long now) {
        if (!alive) return -1;
        return stateSince == firstSeen ? now : now - stateSince;
    }
}
