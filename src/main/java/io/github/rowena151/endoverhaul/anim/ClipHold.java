package io.github.rowena151.endoverhaul.anim;

import java.util.Set;

/**
 * Keeps a creature in one gait. Its speed on the client comes in steps, so one hurrying along near the speed where its
 * walk becomes a run asks for the one and the other by turns, several times a second; every change starts the clip from
 * its beginning, and the legs seem to freeze. So a new gait (or an idle after one) has to be asked for a moment
 * without a break, and a gait or a rest it has only just left, longer. Setting off again never waits longer, or it
 * would glide in its idle. Attacks, deaths, leaps and the like begin at once, and so does whatever follows a freeze, a
 * fall or a paddle. No Minecraft types, so it unit tests.
 */
public final class ClipHold {
    /** Ticks a new gait has to be wanted; the same for going back to the one it left within {@link #RECENT} ticks. */
    static final int NEW = 2, BACK = 8, RECENT = 30;
    private static final Set<String> MOVING = Set.of("walk", "sidle_left", "sidle_right", "run", "stalk", "scurry", "scuttle", "flee", "stride", "trot", "gallop", "slither",
            "drift", "fly", "swim", "cruise", "turn_left", "turn_right", "free_walk", "walk_load", "stretch_walk", "stretch_walk_elder", "led", "giant_drift");
    private static final Set<String> STILL = Set.of("hover", "combat_stance", "giant_idle", "consider", "listen");
    /** Entered as a gait is, but left at once: it stays in them no longer than they are true. */
    private static final Set<String> BRIEF = Set.of("freeze", "fall", "paddle", "reel", "land", "stagger", "pitch", "regain", "recover", "rock");
    /** Begun at once. */
    private static final Set<String> SUDDEN = Set.of("freeze", "reel", "land", "stagger", "pitch", "regain", "recover", "rock");

    private String left = "", asked = "";
    private long leftAt = Long.MIN_VALUE / 2, askedAt;

    /** Whether to go from {@code now} (null: nothing yet) to {@code wanted}, the clips' full names, at {@code tick}. */
    public boolean change(String now, String wanted, long tick) {
        if (wanted.equals(now)) {
            asked = "";
            return true;
        }
        if (now != null && gait(now) && gait(wanted) && !BRIEF.contains(last(now)) && !SUDDEN.contains(last(wanted))) {
            if (!wanted.equals(asked) || tick < askedAt) {
                asked = wanted;
                askedAt = tick;
            }
            boolean back = moving(now) && wanted.equals(left) && tick - leftAt < RECENT;
            if (tick - askedAt < (back ? BACK : NEW)) return false;
        }
        left = now == null ? "" : now;
        leftAt = tick;
        asked = "";
        return true;
    }

    /** A clip that carries it along: its legs are going. */
    static boolean moving(String clip) {
        return MOVING.contains(last(clip));
    }

    /** What it does by itself, moving or resting; everything else is an action. */
    static boolean gait(String clip) {
        String c = last(clip);
        return c.startsWith("idle") || c.startsWith("free_") || MOVING.contains(c) || STILL.contains(c) || BRIEF.contains(c);
    }

    private static String last(String clip) {
        return clip.substring(clip.lastIndexOf('.') + 1);
    }
}
