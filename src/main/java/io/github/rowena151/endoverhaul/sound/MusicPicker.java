package io.github.rowena151.endoverhaul.sound;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.DoubleSupplier;

/** Pure rules of the End's music (docs/16): which piece comes next, and how a creature's phrase is tuned to it. */
public final class MusicPicker {
    private MusicPicker() {}

    /**
     * One of the pieces by weight, none of the recent ones (oldest first) while another is left; with too few pieces the oldest
     * may return first, so the last one never follows itself unless it is alone. Null when there is none.
     */
    public static String pick(Map<String, Integer> weights, Collection<String> recent, DoubleSupplier roll) {
        List<String> without = new ArrayList<>(recent);
        String got = roll(weights, without, roll);
        while (got == null && !without.isEmpty()) {
            without.removeFirst();
            got = roll(weights, without, roll);
        }
        return got;
    }

    private static String roll(Map<String, Integer> weights, Collection<String> without, DoubleSupplier roll) {
        double total = 0;
        for (var e : weights.entrySet()) if (!without.contains(e.getKey())) total += e.getValue();
        double at = roll.getAsDouble() * total;
        String last = null;
        for (var e : weights.entrySet()) {
            if (without.contains(e.getKey()) || e.getValue() <= 0) continue;
            last = e.getKey();
            if ((at -= e.getValue()) < 0) return last;
        }
        return last;
    }

    /** Two moods at once: the first counts {@code share} times. */
    public static Map<String, Integer> blend(Map<String, Integer> first, int share, Map<String, Integer> second) {
        Map<String, Integer> out = new LinkedHashMap<>(second);
        first.forEach((k, w) -> out.merge(k, w * share, Integer::sum));
        return out;
    }

    /** Playback speed that moves a phrase on the white notes into a piece's key, {@code key} semitones off C major. */
    public static float pitch(int key) {
        return (float) Math.pow(2, key / 12.0);
    }

    /** One step of a volume toward its goal, taking {@code ticks} for the whole way. */
    public static float ease(float now, float goal, int ticks) {
        float step = 1.0F / Math.max(1, ticks);
        return goal > now ? Math.min(goal, now + step) : Math.max(goal, now - step);
    }
}
