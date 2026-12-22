package io.github.rowena151.endoverhaul.anim.motion;

/**
 * When a big flyer beats its wings and when it lies on the air: a few beats, then a glide, as long as it can spare it; the harder
 * it climbs, turns or hangs in one place, the more it beats and the faster. Pure maths.
 */
public final class Wingbeat {
    /** Where in the beat its wings are (0..1, topmost at 0), and how much of the flight is gliding (0..1). */
    private float phase, glide;
    private boolean gliding;
    /** Beats left in this burst, or seconds left of this glide. */
    private float left = 3;
    private int turn;

    /**
     * @param effort 0 (falling, or carried) to 1 (all it has)
     * @param hang   how much it hangs in place, 0..1: no glide there
     * @param beat   seconds one easy beat takes
     */
    public void step(float dt, float effort, float hang, float beat, int seed) {
        phase += dt / beat * (0.86F + 0.45F * effort + 0.42F * hang) * (gliding ? 0.55F : 1);
        boolean top = phase >= 1;
        phase -= (float) Math.floor(phase);
        float chance = roll(seed, turn);
        if (gliding) {
            left -= dt;
            if (left <= 0 || effort > 0.72F || hang > 0.4F) {
                gliding = false;
                turn++;
                left = 2 + Math.round(3 * chance);
            }
        } else if (top) {
            left -= 1;
            if (left <= 0 && effort < 0.6F && hang < 0.3F) {
                gliding = true;
                turn++;
                left = (2.2F + 4.5F * chance) * (1.15F - effort);
            }
        }
        glide += ((gliding ? 1 : 0) - glide) * (1 - (float) Math.exp(-dt * (gliding ? 3.2F : 5.0F)));
    }

    public float phase() {
        return phase;
    }

    public float glide() {
        return glide;
    }

    /** A number from 0 to 1 that is the same every time it is asked. */
    static float roll(int seed, int n) {
        int h = seed * 0x9E3779B9 + n * 0x85EBCA6B;
        h ^= h >>> 15;
        h *= 0x2C1B3C6D;
        h ^= h >>> 13;
        return (h & 0xFFFF) / 65535F;
    }
}
