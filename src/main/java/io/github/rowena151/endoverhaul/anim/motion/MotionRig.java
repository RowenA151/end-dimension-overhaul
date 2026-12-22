package io.github.rowena151.endoverhaul.anim.motion;

import java.util.List;

/**
 * How a big creature's body carries itself: for each bone, how long it takes over a change of mind ({@link #settle}: the trunk
 * first, the end of the tail last) and how loosely it hangs on ({@link #freq}: skin, frills, spines and the tail follow
 * the bone they grow from, a little late and a little past it). Pure (no Minecraft types).
 */
public final class MotionRig {
    /** Bones whose name starts with {@code prefix}: seconds to take up half a change, and the spring they follow by (0 Hz: stiff). */
    public record Feel(String prefix, float settle, float freq, float damping) {}

    public final List<String> bones;
    final float[] settle, freq, damping;

    /** The first {@code feel} that fits a bone is its own; {@code trunk} seconds for the rest, so planted feet stay planted. */
    public MotionRig(List<String> bones, float trunk, List<Feel> feels) {
        this.bones = List.copyOf(bones);
        int n = bones.size();
        settle = new float[n];
        freq = new float[n];
        damping = new float[n];
        for (int i = 0; i < n; i++) {
            settle[i] = trunk;
            for (Feel f : feels) {
                if (!bones.get(i).startsWith(f.prefix)) continue;
                settle[i] = f.settle;
                freq[i] = f.freq;
                damping[i] = f.damping;
                break;
            }
        }
    }

    public int size() {
        return bones.size();
    }
}
