package io.github.rowena151.endoverhaul.sound;

import java.util.Set;

/**
 * Creatures whose sounds ring notes, all of one scale of five notes an octave (scripts/sound_samples.py, {@code key}), so
 * that a crowd of them is a chord and not a clang (Rowen 2026-12-25). It only holds while each is played as recorded or
 * moved by a step of that scale: never at a random pitch. Pure data (no Minecraft types).
 */
public final class Tuned {
    private Tuned() {}

    private static final Set<String> CREATURES = Set.of("chime_crawler");
    private static final int[] SCALE = {0, 2, 4, 7, 9};
    /** The pitch of a young one: a fifth up. */
    public static final float YOUNG = 1.5F;

    /** Whether {@code creature} (by its name in {@link SmallTable}) is one of them. */
    public static boolean is(String creature) {
        return CREATURES.contains(creature);
    }

    /** The pitch that moves a sound {@code steps} steps of the scale up, or down if negative; five are an octave. Only for a sound that is one note and its octaves. */
    public static float step(int steps) {
        return (float) Math.pow(2, Math.floorDiv(steps, SCALE.length) + SCALE[Math.floorMod(steps, SCALE.length)] / 12.0);
    }
}
