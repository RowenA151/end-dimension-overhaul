package io.github.rowena151.endoverhaul.domain;

/**
 * How a domain's storm comes apart when its dragon dies and gathers again when one returns, pure maths (no Minecraft
 * types). A death tears a hole in the deck over the Eyrie that widens until it has crossed the rim; what it leaves are a
 * few pale scraps of cloud that thin away as the domain's life fades. A dragon that rises again closes the hole, from the
 * rim in to the Eyrie. Everything is a function of the state and the ticks since it changed, so every player sees the
 * same sky, also after a rejoin.
 */
public final class StormBreak {
    private StormBreak() {}

    /** What a domain's storm is doing. */
    public enum Phase {
        /** Whole: its dragon has lived long enough. */
        WHOLE,
        /** Its dragon rose (again) a moment ago: the storm closes in from the rim. */
        GATHERING,
        /** Its dragon is dead: the storm opens from the Eyrie. */
        BREAKING;

        private static final Phase[] ALL = values();

        public static Phase byOrdinal(int i) {
            return i >= 0 && i < ALL.length ? ALL[i] : WHOLE;
        }
    }

    /**
     * @param breakTicks  ticks the hole takes from the Eyrie to past the rim
     * @param gatherTicks ticks a new dragon's storm takes from the rim to the Eyrie
     * @param fadeTicks   ticks after a death until the last scraps are gone (the domain's life fades as long)
     * @param scraps      the storm's strength left behind the hole's edge (0: a clear sky at once)
     * @param edge        blocks over which the deck thins at the hole's edge
     */
    public record Params(int breakTicks, int gatherTicks, long fadeTicks, double scraps, double edge) {
        public static final Params DEFAULT = new Params(3600, 2400, 72000, 0.22, 180);
    }

    /** How the storm stands: {@code hole} 0 (whole) .. 1 (open past the rim), and the strength left inside it. */
    public record Sky(double hole, double scraps) {
        public static final Sky WHOLE = new Sky(0, 1);

        public boolean whole() {
            return hole <= 0;
        }
    }

    /** The storm {@code elapsed} ticks into {@code phase}. */
    public static Sky sky(Phase phase, double elapsed, Params p) {
        double t = Math.max(0, elapsed);
        return switch (phase) {
            case WHOLE -> Sky.WHOLE;
            case GATHERING -> {
                double left = p.gatherTicks() <= 0 ? 0 : clamp(1 - t / p.gatherTicks());
                yield left <= 0 ? Sky.WHOLE : new Sky(left, clamp(p.scraps()));
            }
            case BREAKING -> new Sky(p.breakTicks() <= 0 ? 1 : clamp(t / p.breakTicks()),
                    clamp(p.scraps()) * (p.fadeTicks() <= 0 ? 0 : clamp(1 - t / p.fadeTicks())));
        };
    }

    /**
     * The storm {@code elapsed} ticks into {@code phase}, for someone who saw it stand at {@code from} when the phase began:
     * a dragon raised while the storm still broke closes the hole from where it was, and one killed while it gathered opens
     * it again from there. The scraps come and go over the first quarter of the phase, never at once.
     */
    public static Sky sky(Phase phase, double elapsed, Params p, Sky from) {
        Sky s = sky(phase, elapsed, p);
        if (from.whole() || phase == Phase.WHOLE) return s;
        int ticks = phase == Phase.BREAKING ? p.breakTicks() : p.gatherTicks();
        if (ticks <= 0) return s;
        double hole = phase == Phase.BREAKING ? from.hole() + (1 - from.hole()) * s.hole() : from.hole() * s.hole();
        double in = clamp(Math.max(0, elapsed) / (ticks * 0.25));
        return hole <= 0 ? Sky.WHOLE : new Sky(hole, from.scraps() + (s.scraps() - from.scraps()) * in);
    }

    /** Whether a dead dragon's storm still shows anything {@code elapsed} ticks after its death. */
    public static boolean shows(double elapsed, Params p) {
        return elapsed < Math.max(p.breakTicks(), p.scraps() > 0 ? p.fadeTicks() : 0);
    }

    /** The radius of the hole's edge (where the deck is half gone) in a domain of {@code radius}, blocks; below 0 none has opened yet. */
    public static double edgeAt(Sky s, double radius, Params p) {
        double half = Math.max(1, p.edge()) * 0.5;
        return -half + s.hole() * (radius + 2 * half);
    }

    /** 0..1: how much of the storm stands {@code dist} blocks from the domain's centre. */
    public static double at(Sky s, double dist, double radius, Params p) {
        return s.whole() ? 1 : s.scraps() + (1 - s.scraps()) * standing(s, dist, radius, p);
    }

    /** 0..1: {@link #at} without the scraps: 0 where the hole has passed. */
    public static double standing(Sky s, double dist, double radius, Params p) {
        if (s.whole()) return 1;
        double edge = Math.max(1, p.edge()), t = clamp((dist - edgeAt(s, radius, p)) / edge + 0.5);
        return t * t * (3 - 2 * t);
    }

    /** 0..1: how near {@code dist} is to the hole's edge as it tears open or closes: the torn edge flickers with lightning. */
    public static double rim(Sky s, double dist, double radius, Params p) {
        if (s.whole() || s.hole() >= 1) return 0;
        double edge = Math.max(1, p.edge());
        return clamp(1 - Math.abs(dist - edgeAt(s, radius, p) - edge * 0.5) / edge);
    }

    /** The share of a cell's opacity that is kept where {@code at} of the storm stands: full but for the last of it. */
    public static double weight(double at) {
        return clamp(at / 0.15);
    }

    private static double clamp(double v) {
        return Math.max(0, Math.min(1, v));
    }
}
