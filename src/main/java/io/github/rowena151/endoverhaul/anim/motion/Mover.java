package io.github.rowena151.endoverhaul.anim.motion;

import java.util.Arrays;

/**
 * Keeps one creature's pose moving without a break. Each frame: {@link #begin}, weigh clips into {@link #pose()}, say
 * {@link #turned} if what they show has changed for something else, add overlays after {@link #settle}, then {@link #finish}.
 *
 * <p>A change of clip is not a fade between two clips: the difference between where the body was, and how fast it was going, and
 * where the new clip has it, is carried over and dies away, quickly in the trunk and slowly down the tail. So nothing ever
 * jumps, whatever moment it changes at, and nothing stops dead before it starts the next thing. Loose bones then hang on
 * springs, which is where the follow-through comes from.
 */
public final class Mover {
    private static final float TURN = (float) (2 * Math.PI);
    /** Longer than this between frames and it is simply somewhere else (seconds). */
    private static final float GAP = 0.6F;

    private final MotionRig rig;
    private final float[] pose, base, baseSpeed, off, offSpeed, spring, springSpeed, out;
    private boolean fresh = true, changed;
    private float dt;

    public Mover(MotionRig rig) {
        this.rig = rig;
        int n = rig.size() * 9;
        pose = new float[n];
        base = new float[n];
        baseSpeed = new float[n];
        off = new float[n];
        offSpeed = new float[n];
        spring = new float[n];
        springSpeed = new float[n];
        out = new float[n];
    }

    /** The pose being put together this frame. */
    public float[] pose() {
        return pose;
    }

    /** The finished pose, as of the last {@link #finish}. */
    public float[] out() {
        return out;
    }

    public void begin(float seconds) {
        if (seconds > GAP || seconds < 0) fresh = true;
        dt = Math.max(0, Math.min(seconds, GAP));
        Arrays.fill(pose, 0);
    }

    /** What is in the pose now is another move than last frame's. */
    public void turned() {
        changed = true;
    }

    /** Eases the base pose over any change; overlays added after this keep their own timing. */
    public void settle() {
        int n = pose.length;
        if (fresh) {
            Arrays.fill(off, 0);
            Arrays.fill(offSpeed, 0);
        } else if (changed) {
            for (int i = 0; i < n; i++) {
                float d = base[i] - pose[i];
                if (i % 9 < 3) {
                    float whole = TURN * Math.round(d / TURN); // the short way round, and its spring with it
                    d -= whole;
                    base[i] -= whole;
                    spring[i] -= whole;
                }
                off[i] = d;
                offSpeed[i] = baseSpeed[i];
            }
        }
        changed = false;
        for (int i = 0; i < n; i++) {
            if (!fresh && dt > 0 && (off[i] != 0 || offSpeed[i] != 0)) {
                // a critically damped spring back to nothing, solved exactly
                float w = 1.678F / Math.max(0.01F, rig.settle[i / 9]);
                float e = (float) Math.exp(-w * dt), j = offSpeed[i] + w * off[i];
                float x = (off[i] + j * dt) * e;
                offSpeed[i] = (offSpeed[i] - w * j * dt) * e;
                off[i] = Math.abs(x) < 1e-6F && Math.abs(offSpeed[i]) < 1e-5F ? 0 : x;
                if (off[i] == 0) offSpeed[i] = 0;
            }
            float v = pose[i] + off[i];
            if (dt > 0 && !fresh) baseSpeed[i] = (v - base[i]) / dt;
            else if (fresh) baseSpeed[i] = 0;
            base[i] = v;
            pose[i] = v;
        }
    }

    /** Hangs the loose bones on their springs; {@link #out()} is then what to draw. */
    public void finish() {
        System.arraycopy(pose, 0, out, 0, pose.length);
        int steps = Math.max(1, (int) Math.ceil(dt / 0.008F));
        float h = dt / steps;
        for (int b = 0; b < rig.size(); b++) {
            float f = rig.freq[b];
            if (f <= 0) continue;
            float w = TURN * f, d = 2 * rig.damping[b] * w;
            for (int i = b * 9; i < b * 9 + 3; i++) {
                if (fresh) {
                    spring[i] = pose[i];
                    springSpeed[i] = 0;
                    continue;
                }
                float x = spring[i], v = springSpeed[i], to = pose[i];
                for (int s = 0; s < steps; s++) {
                    v += (w * w * (to - x) - d * v) * h;
                    x += v * h;
                }
                spring[i] = x;
                springSpeed[i] = v;
                out[i] = x;
            }
        }
        if (dt > 0 || fresh) fresh = false;
    }
}
