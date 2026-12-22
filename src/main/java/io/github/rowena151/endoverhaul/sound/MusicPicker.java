package io.github.rowena151.endoverhaul.sound;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.DoubleSupplier;

/** Pure rules of the End's music (docs/16): which piece comes next, and how a creature's phrase is tuned to it. */
public final class MusicPicker {
    private MusicPicker() {}

    /** One of the pieces by weight, never one of the recent ones while another is left. Null when there is none. */
    public static String pick(Map<String, Integer> weights, Collection<String> recent, DoubleSupplier roll) {
        String got = roll(weights, recent, roll);
        return got != null ? got : roll(weights, java.util.List.of(), roll);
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
