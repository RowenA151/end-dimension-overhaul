package io.github.rowena151.endoverhaul.anim;

/**
 * How hard a blow has thrown a walker. The server works it out from the speed it leaves with and tells the clients
 * ({@link Floored}), so weight counts by itself: the same blow gives a heavy one less of it. No Minecraft types, so it unit tests.
 */
public enum Throws {
    /** Not to speak of. */
    NONE(null, null),
    /** A plain hit: a step or two back. */
    LIGHT("stagger", "regain"),
    /** A sprinting hit, Knockback and the like: off its feet and down. */
    HARD("reel", "recover"),
    /** From behind. */
    FORWARD("pitch", "land");

    /** Blocks a tick below which it isn't thrown, and below which it goes on the way it was going. */
    static final double FEW = 0.06, ASTRAY = 0.15;

    /** Its clip in the air, and the one that puts it back on its feet (scripts/models/thrown.py). */
    public final String air, rise;

    Throws(String air, String rise) {
        this.air = air;
        this.rise = rise;
    }

    /**
     * @param speed     over the ground, blocks a tick
     * @param forward   the part of it the way its body faces
     * @param sinceDown ticks since it was last put down; it isn't again within {@code rest}
     * @param hardFrom  the speed that puts it down (0: nothing does)
     */
    public static Throws of(double speed, double forward, long sinceDown, double hardFrom, int rest) {
        if (speed < FEW) return NONE;
        if (forward > 0.5 * speed) return speed > ASTRAY ? FORWARD : NONE;
        return hardFrom > 0 && speed >= hardFrom && sinceDown >= rest ? HARD : LIGHT;
    }
}
