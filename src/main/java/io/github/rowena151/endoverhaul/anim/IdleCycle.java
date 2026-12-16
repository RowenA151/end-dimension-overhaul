package io.github.rowena151.endoverhaul.anim;

/**
 * Which of a creature's idle clips it plays now (T13a). Time is cut into slots of {@code slotTicks}, offset per creature
 * so a herd never changes together; in each slot the main idle (0) plays with chance {@code mainShare}, else one of the
 * variations (a variation drawn again straight after itself steps on to the next one, so repeats are rare). Pure and deterministic, so the client needs no sync: every
 * viewer of one creature sees it pick the same clip.
 */
public final class IdleCycle {
    private IdleCycle() {}

    /** The clip index (0 the main idle, 1..variants-1 the variations) creature {@code seed} plays at {@code time}. */
    public static int pick(long time, int seed, int variants, int slotTicks, double mainShare) {
        if (variants <= 1) return 0;
        int slot = Math.max(1, slotTicks);
        long s = Math.floorDiv(time + offset(seed, slot), slot);
        int here = variation(s, seed, variants, mainShare);
        if (here == 0) return 0;
        int before = variation(s - 1, seed, variants, mainShare);
        // the same variation twice in a row reads as a loop: step on to the next one
        return here == before ? 1 + here % (variants - 1) : here;
    }

    /** How far through its current slot creature {@code seed} is at {@code time}, 0..1 (for easing a pick in and out). */
    public static double phase(long time, int seed, int slotTicks) {
        int slot = Math.max(1, slotTicks);
        return Math.floorMod(time + offset(seed, slot), (long) slot) / (double) slot;
    }

    private static int variation(long slot, int seed, int variants, double mainShare) {
        long h = mix(slot * 0x9E3779B97F4A7C15L ^ seed * 0xC2B2AE3D27D4EB4FL);
        double u = (h >>> 11) * 0x1.0p-53;
        if (u < mainShare) return 0;
        return 1 + (int) Math.floorMod(mix(h), (long) (variants - 1));
    }

    private static long offset(int seed, int slot) {
        return Math.floorMod(mix(seed * 0x632BE59BD9B4E019L), (long) slot);
    }

    private static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }
}
