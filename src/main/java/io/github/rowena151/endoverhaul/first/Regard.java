package io.github.rowena151.endoverhaul.first;

/**
 * What a well's First make of one player: a score that gifts raise (only so much a day, so it takes days) and harm
 * lowers, drifting back to nothing over time. Pure; the Well Heart keeps one for each player.
 */
public final class Regard {
    /** How the First treat a player: they turn from one who wronged them, watch a stranger, bow to one they know, and gather to a friend. */
    public enum Tier {
        WRONGED("wronged"), STRANGER("stranger"), KNOWN("known"), FRIEND("friend");

        private final String id;

        Tier(String id) {
            this.id = id;
        }

        public String id() {
            return id;
        }
    }

    public static final int DAY = 24000;

    private double score;
    /** When the score was last brought up to date, and when the day its gains count toward began. */
    private long at, dayStart;
    private double gainedToday;

    public Regard(double score, long at, long dayStart, double gainedToday) {
        this.score = score;
        this.at = at;
        this.dayStart = dayStart;
        this.gainedToday = gainedToday;
    }

    /** Lets the score drift toward nothing for the time gone by. */
    private void settle(long now, double fadePerDay) {
        if (now > at) {
            double f = (now - at) / (double) DAY * Math.max(0, fadePerDay);
            score = score > 0 ? Math.max(0, score - f) : Math.min(0, score + f);
        }
        at = now;
    }

    public double score(long now, double fadePerDay) {
        settle(now, fadePerDay);
        return score;
    }

    /** A kindness worth {@code by}, of which at most {@code perDay} counts in a day; never past {@code max}. */
    public void please(long now, double by, double perDay, double max, double fadePerDay) {
        settle(now, fadePerDay);
        if (now < dayStart || now - dayStart >= DAY) {
            dayStart = now;
            gainedToday = 0;
        }
        double g = Math.max(0, Math.min(by, perDay - gainedToday));
        gainedToday += g;
        score = Math.max(score, Math.min(max, score + g));
    }

    /** Harm worth {@code by}: all of it counts, down to {@code -max}. */
    public void wrong(long now, double by, double max, double fadePerDay) {
        settle(now, fadePerDay);
        score = Math.max(-max, score - Math.max(0, by));
    }

    public static Tier tier(double score, double wronged, double known, double friend) {
        if (score <= -wronged) return Tier.WRONGED;
        if (score >= friend) return Tier.FRIEND;
        return score >= known ? Tier.KNOWN : Tier.STRANGER;
    }

    public double rawScore() {
        return score;
    }

    public long at() {
        return at;
    }

    public long dayStart() {
        return dayStart;
    }

    public double gainedToday() {
        return gainedToday;
    }
}
