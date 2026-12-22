package io.github.rowena151.endoverhaul.anim.motion;

import java.util.List;

/**
 * One clip as the {@link Mover} reads it: for each bone it moves, its keys, added to a pose at any time and weight. A pose
 * is nine numbers a bone: turn x, y, z (radians, as GeckoLib bakes them), shift x, y, z (pixels), and scale x, y, z less one,
 * so that every part of it can be weighed and added. Pure maths (no Minecraft or GeckoLib types).
 */
public record MotionClip(String name, float length, List<Track> tracks) {
    /** One bone's turn (part 0), shift (3) or scale (6): {@code times} in seconds, {@code values} three to a key. */
    public record Track(int bone, int part, float[] times, float[] values) {
        void add(float t, float weight, float[] pose, boolean over) {
            int n = times.length, at = bone * 9 + part;
            int lo = 0, hi = n - 1;
            if (t <= times[0]) hi = 0;
            else if (t >= times[hi]) lo = hi;
            else while (hi - lo > 1) {
                int mid = (lo + hi) >>> 1;
                if (times[mid] <= t) lo = mid;
                else hi = mid;
            }
            float k = lo == hi ? 0 : (t - times[lo]) / (times[hi] - times[lo]);
            for (int i = 0; i < 3; i++) {
                float a = values[lo * 3 + i], b = values[hi * 3 + i];
                float v = weight * (a + (b - a) * k);
                // laid over a pose, a size is a share of the size it has: two squints at once still leave an eye
                pose[at + i] = over && part == 6 ? (1 + pose[at + i]) * (1 + v) - 1 : pose[at + i] + v;
            }
        }
    }

    /** Adds this clip at {@code t} seconds to {@code pose}. */
    public void add(float t, float weight, float[] pose) {
        if (weight == 0) return;
        for (Track track : tracks) track.add(t, weight, pose, false);
    }

    /** Lays this clip at {@code t} seconds over a finished {@code pose}. */
    public void lay(float t, float weight, float[] pose) {
        if (weight == 0) return;
        for (Track track : tracks) track.add(t, weight, pose, true);
    }

    /** As {@link #lay}, going round. */
    public void layLoop(float t, float weight, float[] pose) {
        lay(round(t), weight, pose);
    }

    /** As {@link #add}, going round. */
    public void addLoop(float t, float weight, float[] pose) {
        add(round(t), weight, pose);
    }

    private float round(float t) {
        float u = length <= 0 ? 0 : t % length;
        return u < 0 ? u + length : u;
    }
}
