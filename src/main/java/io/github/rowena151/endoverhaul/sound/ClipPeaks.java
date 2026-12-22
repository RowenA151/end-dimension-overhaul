package io.github.rowena151.endoverhaul.sound;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Where in a clip a body moves most: the moments a stretch, a shake or a nod is heard. Pure maths (no Minecraft types). */
public final class ClipPeaks {
    private ClipPeaks() {}

    /** Seconds between two samples of a clip's motion. */
    public static final float STEP = 0.05F;
    /** Least seconds between two moments, and how much of the strongest one's motion another must have. */
    private static final float APART = 0.5F, LEAST = 0.45F;

    /** Adds a bone's turn or shift by {@code amount} from {@code from} to {@code to} seconds to {@code motion}. */
    public static void add(float[] motion, float from, float to, float amount) {
        float speed = Math.abs(amount) / Math.max(STEP, to - from);
        int last = Math.min(motion.length - 1, (int) Math.ceil(to / STEP) - 1);
        for (int i = Math.max(0, (int) (from / STEP)); i <= last; i++) motion[i] += speed;
    }

    /** The {@code most} strongest moments, in seconds, in order; none for a clip that doesn't move. */
    public static List<Float> of(float[] motion, int most) {
        float[] smooth = new float[motion.length];
        float top = 0;
        for (int i = 0; i < motion.length; i++) {
            smooth[i] = (at(motion, i - 1) + 2 * motion[i] + at(motion, i + 1)) / 4;
            top = Math.max(top, smooth[i]);
        }
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < smooth.length; i++) if (smooth[i] > 0 && smooth[i] >= LEAST * top && smooth[i] >= at(smooth, i - 1) && smooth[i] >= at(smooth, i + 1)) order.add(i);
        order.sort(Comparator.comparingDouble(i -> -smooth[i])); // stable: of equals the earlier
        List<Float> out = new ArrayList<>();
        for (int i : order) {
            if (out.size() >= most) break;
            float t = (i + 0.5F) * STEP;
            if (out.stream().allMatch(o -> Math.abs(o - t) >= APART)) out.add(t);
        }
        out.sort(Comparator.naturalOrder());
        return out;
    }

    private static float at(float[] a, int i) {
        return i < 0 || i >= a.length ? 0 : a[i];
    }
}
