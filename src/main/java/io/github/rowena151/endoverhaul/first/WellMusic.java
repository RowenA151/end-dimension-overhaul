package io.github.rowena151.endoverhaul.first;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * How horns and note blocks near a Void Well sway the First (docs/07, Offerings), pure. Each goat horn variant has its
 * own value (config {@code firstTable.hornGenerosity}); note blocks build up a sway note by note, by how a note sits
 * against the First's own F# (a note block's lowest note): unison and fifth count fully, fourths, thirds and sixths by
 * half, a semitone or the tritone against it. The pattern is only here; players hear it, nothing shows a number.
 */
public final class WellMusic {
    private WellMusic() {}

    /** Weight of each interval above F#, by semitone (0 = F#, 7 = C#). */
    private static final double[] CONSONANCE = {1, -1, 0, 0.5, 0.5, 0.5, -1, 1, 0.5, 0.5, 0, -1};

    /** How a note block note (0..24, vanilla's {@code note} state) sits with the First: -1 to 1. */
    public static double consonance(int note) {
        return CONSONANCE[Math.floorMod(note, 12)];
    }

    /**
     * The notes' sway after one more note: {@code current} (forgotten, 0, if {@code fresh} is false), plus the note's
     * consonance times {@code step}, kept within [-max, max].
     */
    public static double addNote(double current, boolean fresh, int note, double step, double max) {
        double g = (fresh ? current : 0) + consonance(note) * step;
        return Math.max(-max, Math.min(max, g));
    }

    /** A horn's value from the table (0 for one not listed). */
    public static double horn(String instrument, Map<String, Double> table) {
        Double v = table.get(instrument);
        return v == null ? 0 : v;
    }

    /** Parses {@code id=value} lines; bad lines are skipped, values kept within [-max, max]. */
    public static Map<String, Double> parseHorns(List<? extends String> lines, double max) {
        Map<String, Double> out = new HashMap<>();
        for (String line : lines) {
            int i = line.lastIndexOf('=');
            if (i <= 0) continue;
            try {
                double v = Double.parseDouble(line.substring(i + 1).trim());
                out.put(line.substring(0, i).trim(), Math.max(-max, Math.min(max, v)));
            } catch (NumberFormatException ignored) {
                // a bad line is no horn
            }
        }
        return Collections.unmodifiableMap(out);
    }
}
