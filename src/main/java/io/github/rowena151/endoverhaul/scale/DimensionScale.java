package io.github.rowena151.endoverhaul.scale;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * The dimension hierarchy: each dimension has a level, and every step up multiplies coordinates by {@code base}.
 * Vanilla: Nether -1, Overworld 0, End 1, so 1 Nether block = 8 Overworld = 64 End. Modded dimensions can be
 * inserted at any level (fractional levels are allowed, e.g. 0.5 for ×√8 between Overworld and End).
 * Pure Java; dimension ids are plain strings like "minecraft:overworld".
 */
public final class DimensionScale {
    public static final String NETHER = "minecraft:the_nether";
    public static final String OVERWORLD = "minecraft:overworld";
    public static final String END = "minecraft:the_end";

    private final double base;
    private final Map<String, Double> levels;

    public DimensionScale(double base, Map<String, Double> levels) {
        if (base <= 1) throw new IllegalArgumentException("base must be greater than 1");
        this.base = base;
        this.levels = Collections.unmodifiableMap(new LinkedHashMap<>(levels));
    }

    public static DimensionScale vanilla() {
        Map<String, Double> m = new LinkedHashMap<>();
        m.put(NETHER, -1.0);
        m.put(OVERWORLD, 0.0);
        m.put(END, 1.0);
        return new DimensionScale(8, m);
    }

    /** Parses entries like "minecraft:the_nether=-1"; bad entries are skipped and reported to {@code onError}. */
    public static DimensionScale parse(double base, Iterable<? extends String> entries, java.util.function.Consumer<String> onError) {
        Map<String, Double> m = new LinkedHashMap<>();
        for (String e : entries) {
            int eq = e.lastIndexOf('=');
            if (eq <= 0) {
                onError.accept(e);
                continue;
            }
            try {
                m.put(e.substring(0, eq).trim(), Double.parseDouble(e.substring(eq + 1).trim()));
            } catch (NumberFormatException ex) {
                onError.accept(e);
            }
        }
        return new DimensionScale(base, m);
    }

    public boolean knows(String dim) {
        return levels.containsKey(dim);
    }

    public Optional<Double> level(String dim) {
        return Optional.ofNullable(levels.get(dim));
    }

    public Map<String, Double> levels() {
        return levels;
    }

    /** Multiplier that turns a coordinate in {@code from} into one in {@code to}; empty if either is unknown. */
    public Optional<Double> factor(String from, String to) {
        Double a = levels.get(from), b = levels.get(to);
        if (a == null || b == null) return Optional.empty();
        return Optional.of(Math.pow(base, b - a));
    }

    /** {@link #factor} with an extra charge multiplier applied to the step count (Phase potion charges). */
    public Optional<Double> factor(String from, String to, double charge) {
        Double a = levels.get(from), b = levels.get(to);
        if (a == null || b == null) return Optional.empty();
        return Optional.of(Math.pow(base, b - a) * Math.pow(charge, Math.signum(b - a)));
    }

    public Optional<double[]> scale(String from, String to, double x, double z) {
        return factor(from, to).map(f -> new double[] {x * f, z * f});
    }

    /** The dimension one level above (+1) or below (-1) {@code dim}, by nearest level in that direction. */
    public Optional<String> neighbour(String dim, int direction) {
        Double l = levels.get(dim);
        if (l == null) return Optional.empty();
        String best = null;
        double bestGap = Double.MAX_VALUE;
        for (Map.Entry<String, Double> e : levels.entrySet()) {
            double gap = (e.getValue() - l) * Math.signum(direction);
            if (gap > 0 && gap < bestGap) {
                bestGap = gap;
                best = e.getKey();
            }
        }
        return Optional.ofNullable(best);
    }
}
