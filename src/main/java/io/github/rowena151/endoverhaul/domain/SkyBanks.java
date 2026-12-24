package io.github.rowena151.endoverhaul.domain;

import java.util.ArrayList;
import java.util.List;

/**
 * The storm banks that wander the sky layer (docs/22), pure (no Minecraft types): the dragon domain's storm cloud
 * ({@link BreathDeck}) in loose banks at every height, not one deck. A few winds cross the sky, each carrying a grid of
 * places where a bank may gather; a bank rides its wind, climbs and sinks through the whole height of the layer,
 * thins away and gathers again somewhere else. Where each bank is depends only on the world's time, so every player sees
 * the same sky and the server can ask how thick the breath is anywhere ({@link #density}) without anything being sent.
 */
public final class SkyBanks {
    private SkyBanks() {}

    /**
     * @param cell     blocks: each wind holds at most one bank per square of this size
     * @param chance   chance such a square holds a bank (rolled again every life)
     * @param winds    how many winds cross the sky, evenly turned from each other
     * @param speed    a wind's mean speed, blocks a tick (each within 30% of it)
     * @param bottom   lowest y a bank's foot sinks to
     * @param top      highest y a bank's foot climbs to
     * @param climb    ticks a bank takes from the bottom to the top and back (each within a fifth of it)
     * @param life     ticks from a bank gathering to its being gone (each within a fifth of it)
     * @param lobesMin fewest storm cells in a bank
     * @param lobesMax most storm cells in a bank
     * @param strength 0..1: how stormy the banks are, on average (dark and towering, or thin and pale)
     * @param tall     a bank stands this many times as tall as the same cells do in a domain's flat deck: a thunderhead, not a sheet
     * @param salt     sets one sky of banks apart from another
     */
    public record Params(double cell, double chance, int winds, double speed, double bottom, double top, double climb, double life, int lobesMin, int lobesMax,
            double strength, double tall, long salt) {
        public static final Params DEFAULT = new Params(330, 0.85, 3, 0.07, 308, 412, 24000, 36000, 4, 14, 0.85, 1.7);
        /** The dragons' storm sea: the banks of one wind, broad, low and so close that they join into a domain's deck, with rents in it. */
        public static final Params SEA = new Params(150, 0.95, 1, 0.05, 298, 306, 24000, 72000, 14, 20, 0.95, 0.9, 0x3EA0D5L);

        public Params(double cell, double chance, int winds, double speed, double bottom, double top, double climb, double life, int lobesMin, int lobesMax, double strength, double tall) {
            this(cell, chance, winds, speed, bottom, top, climb, life, lobesMin, lobesMax, strength, tall, 0);
        }
    }

    /** One bank now: its middle, how much of it is there (0..1), how stormy it is, its wind's bearing, its cells and its shape's seed (its id). */
    public record Bank(double x, double y, double z, double weight, double strength, double bearing, int lobes, long shape) {}

    /** One storm cell of a bank: its centre from the bank's middle ({@code y} before {@link Params#tall}), how full grown it is and its shape's seed. */
    public record Lobe(double x, double y, double z, double grow, long shape) {}

    /** How far (blocks, across) a bank of the largest size may reach from its middle. */
    public static double reach(Params p) {
        return SPREAD * LONG * Math.sqrt(Math.max(1, p.lobesMax())) + 60;
    }

    /** A bank's half-width is this many blocks times the root of its cells; it is {@link #LONG} times that long and {@link #WIDE} times that wide. */
    private static final double SPREAD = 20, LONG = 1.5, WIDE = 0.85;
    private static final long SALT = 0x5B1D5A17L;

    /** Every bank whose middle is within {@code reach} blocks (across) of (x, z) at world time {@code time}. */
    public static List<Bank> near(double x, double z, double reach, double time, Params p) {
        List<Bank> out = new ArrayList<>();
        double cell = Math.max(32, p.cell());
        for (int w = 0; w < p.winds(); w++) {
            double[] wind = wind(w, p);
            // The grid moves with the wind: look from where this point is in the wind's own frame.
            double gx = wind[0] * time, gz = wind[1] * time, ux = x - gx, uz = z - gz;
            long i0 = (long) Math.floor((ux - reach) / cell), i1 = (long) Math.floor((ux + reach) / cell);
            long j0 = (long) Math.floor((uz - reach) / cell), j1 = (long) Math.floor((uz + reach) / cell);
            for (long i = i0; i <= i1; i++)
                for (long j = j0; j <= j1; j++) {
                    Bank b = bank(w, wind, i, j, gx, gz, cell, time, p);
                    if (b != null && Math.hypot(b.x() - x, b.z() - z) <= reach) out.add(b);
                }
        }
        return out;
    }

    /** Wind {@code w}'s motion, blocks a tick (x, z). */
    public static double[] wind(int w, Params p) {
        long s = BreathDeck.mix(SALT + p.salt(), w);
        double a = (w + 0.6 * (BreathDeck.unit(s, 1) - 0.5)) / Math.max(1, p.winds()) * Math.PI * 2 + 0.7, v = p.speed() * (0.7 + 0.6 * BreathDeck.unit(s, 2));
        return new double[] {Math.cos(a) * v, Math.sin(a) * v};
    }

    private static Bank bank(int w, double[] wind, long i, long j, double gx, double gz, double cell, double time, Params p) {
        // (One number at a time: near the world's middle mix(i, j) alone gives two squares the same bank.)
        long id = BreathDeck.mix(BreathDeck.mix(BreathDeck.mix(SALT + p.salt(), w), i), j);
        double turns = time / (Math.max(200, p.life()) * (0.8 + 0.4 * BreathDeck.unit(id, 1))) + BreathDeck.unit(id, 2);
        double trip = Math.floor(turns), life = turns - trip;
        long shape = BreathDeck.mix(id, (long) trip);
        if (BreathDeck.unit(shape, 1) >= p.chance()) return null;
        double weight = smooth(life / 0.15) * smooth((1 - life) / 0.15);
        if (weight <= 0.004) return null;
        // Up and down through the whole layer at an even pace, so at any moment banks hang at every height.
        double t = time / (Math.max(200, p.climb()) * (0.8 + 0.4 * BreathDeck.unit(id, 3))) + BreathDeck.unit(id, 4);
        double rise = Math.abs((t - Math.floor(t)) * 2 - 1);
        int lo = Math.max(1, p.lobesMin()), hi = Math.max(lo, p.lobesMax());
        double strength = clamp(p.strength() + 0.5 * (BreathDeck.unit(shape, 5) - 0.5));
        return new Bank((i + 0.1 + 0.8 * BreathDeck.unit(shape, 2)) * cell + gx, p.bottom() + Math.max(0, p.top() - p.bottom()) * rise,
                (j + 0.1 + 0.8 * BreathDeck.unit(shape, 3)) * cell + gz, weight, strength,
                Math.atan2(wind[1], wind[0]) + (BreathDeck.unit(shape, 6) - 0.5) * 1.2, lo + (int) (BreathDeck.unit(shape, 7) * (hi - lo + 0.999)), shape);
    }

    /**
     * A bank's storm cells, heaped like a thunderhead: a broad foot, longer down the wind than across it, fullest in the
     * middle, and every third cell piled on top of it there.
     */
    public static List<Lobe> lobes(Bank b) {
        List<Lobe> out = new ArrayList<>(b.lobes());
        double c = Math.cos(b.bearing()), s = Math.sin(b.bearing()), half = SPREAD * Math.sqrt(b.lobes());
        double turn = BreathDeck.unit(b.shape(), 8) * Math.PI * 2;
        for (int k = 0; k < b.lobes(); k++) {
            long id = BreathDeck.mix(b.shape(), 100 + k);
            boolean piled = k % 3 == 2;
            // Spread by the golden angle, so the foot is filled evenly without a grid showing.
            double out01 = Math.sqrt((k + 0.3) / b.lobes()) * (piled ? 0.45 : 1), a = turn + k * 2.39996 + 0.7 * (BreathDeck.unit(id, 1) - 0.5);
            double along = Math.cos(a) * out01 * half * LONG, side = Math.sin(a) * out01 * half * WIDE;
            double up = piled ? 9 + 11 * BreathDeck.unit(id, 3) : (BreathDeck.unit(id, 3) - 0.5) * 12;
            out.add(new Lobe(c * along - s * side, up, s * along + c * side, clamp((piled ? 0.8 : 1.0 - 0.45 * out01) + 0.2 * (BreathDeck.unit(id, 4) - 0.5)), id));
        }
        return out;
    }

    /** How thick the banks' breath is at a point (0 clear air .. 1 deep in a full bank). */
    public static double density(double x, double y, double z, double time, Params p) {
        if (y < p.bottom() - 40 * p.tall() || y > p.top() + 60 * p.tall()) return 0;
        double most = 0;
        for (Bank b : near(x, z, reach(p), time, p)) most = Math.max(most, density(b, x, y, z, p.tall()));
        return most;
    }

    /** {@link #density} of one bank. */
    public static double density(Bank b, double x, double y, double z, double tall) {
        double dy = y - b.y();
        double most = 0;
        for (Lobe l : lobes(b)) {
            // The body of a storm cell: its base and heaps, wider than tall, over its foot.
            double size = (0.5 + 0.5 * l.grow()) * (0.65 + 0.35 * b.strength());
            double ax = (x - b.x() - l.x()) / (36 * size), az = (z - b.z() - l.z()) / (36 * size), ay = (dy / tall - l.y() - 6 * size) / (16 * size);
            most = Math.max(most, smooth((1 - Math.sqrt(ax * ax + ay * ay + az * az)) / 0.5));
        }
        return most * b.weight();
    }

    private static double clamp(double v) {
        return Math.max(0, Math.min(1, v));
    }

    private static double smooth(double v) {
        double t = clamp(v);
        return t * t * (3 - 2 * t);
    }
}
