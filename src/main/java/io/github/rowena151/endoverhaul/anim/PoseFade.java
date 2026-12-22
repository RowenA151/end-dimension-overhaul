package io.github.rowena151.endoverhaul.anim;

/**
 * Lets a creature out of a clip gently. When a clip that lay over the rest ends or is dropped, GeckoLib shows what is under
 * it at once, and the body jumps there. This remembers the pose shown last, and carries what is left of the difference on
 * for a moment, dying away. A pose is nine numbers a bone: turn x, y, z (radians), shift x, y, z (pixels), scale x, y, z.
 * Pure maths (no Minecraft or GeckoLib types).
 */
public final class PoseFade {
    /** A part flung farther than this many pixels was put there for a reason (a burrow, a leap): it isn't dragged back. */
    static final float FAR = 20;
    private static final float TURN = (float) (Math.PI * 2);

    private float[] shown, left;
    private float last = Float.NaN, since;

    /**
     * One frame. {@code pose} is what the clips give; what is left of an older pose is added to it.
     *
     * @param time    seconds, going forward; after a gap or a step back it starts afresh
     * @param dropped whether a clip over the rest ended since the last frame
     * @param length  seconds the difference takes to die away
     */
    public void frame(float[] pose, float time, boolean dropped, float length) {
        if (shown != null && shown.length != pose.length) shown = null;
        boolean afresh = shown == null || !(time >= last) || time - last > 0.5F;
        if (afresh) left = null;
        else if (dropped && length > 0) {
            left = new float[pose.length];
            for (int b = 0; b < pose.length; b += 9) {
                boolean far = false;
                for (int i = 3; i < 6; i++) far |= Math.abs(shown[b + i] - pose[b + i]) > FAR;
                if (far) continue;
                for (int i = 0; i < 9; i++) {
                    float d = shown[b + i] - pose[b + i];
                    left[b + i] = i < 3 ? d - TURN * Math.round(d / TURN) : d; // a whole turn round is no difference
                }
            }
            since = last;
        }
        last = time;
        if (left != null) {
            float u = length <= 0 ? 1 : (time - since) / length;
            if (u >= 1) left = null;
            else {
                float w = 1 - u * u * (3 - 2 * u);
                for (int i = 0; i < pose.length; i++) {
                    pose[i] += left[i] * w;
                    if (i % 9 > 5 && pose[i] < 0) pose[i] = 0; // never inside out
                }
            }
        }
        if (shown == null) shown = new float[pose.length];
        System.arraycopy(pose, 0, shown, 0, pose.length);
    }

    /** Whether it still carries something on. */
    public boolean fading() {
        return left != null;
    }
}
