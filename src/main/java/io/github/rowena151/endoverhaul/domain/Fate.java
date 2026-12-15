package io.github.rowena151.endoverhaul.domain;

/**
 * What happens to a destabilised creature when its grace runs out, and how long that grace is. Pure, so it unit tests.
 */
public record Fate(long grace, Kind kind) {
    public enum Kind {
        /** Dies outright (Breath Grazers). */
        DIE,
        /** Sheds its shell (Shulkers become Shellless Shulkers; anything else fades). */
        SHED,
        /** Falls from the sky (Wyrms). */
        FALL,
        /** Shrinks back into what it grew from (an Ingestor into a Brewer); kept ones too, so a player's is not lost, only reduced. */
        SHRINK
    }

    /** Parses "grace:fate", e.g. "6000:die"; null if malformed. */
    public static Fate parse(String spec) {
        if (spec == null) return null;
        int i = spec.indexOf(':');
        if (i <= 0) return null;
        try {
            long grace = Long.parseLong(spec.substring(0, i).trim());
            Kind k = Kind.valueOf(spec.substring(i + 1).trim().toUpperCase(java.util.Locale.ROOT));
            return grace < 0 ? null : new Fate(grace, k);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** Ticks of grace left at {@code now} for a clock started at {@code since}; 0 or less means the fate is due. */
    public long remaining(long since, long now) {
        return grace - Math.max(0, now - since);
    }
}
