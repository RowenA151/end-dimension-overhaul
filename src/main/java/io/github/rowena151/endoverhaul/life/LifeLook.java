package io.github.rowena151.endoverhaul.life;

/**
 * How alive a spot looks, as the blocks that follow life read it (pure: no Minecraft types). One look is a few small
 * fields, each the answer one family of conversion rules asks:
 * <ul>
 *   <li>{@code moss}: the Breath Fen's look (and Breath Moss's everywhere): dead below {@code mossDead}, alive at or above
 *   {@code mossAlive}, between unchanged;</li>
 *   <li>{@code grove}: Grove chorus withered below {@code groveWither}, plain again at or above {@code groveRevive};</li>
 *   <li>{@code fed}: an active domain or a Heart's zone (coral, Breathblooms);</li>
 *   <li>{@code deep}: the deep layer awake (life above at or over {@code deepAlive});</li>
 *   <li>{@code glow}: Duskcap caps lit (the dragons' life over {@code glowLife}, see {@link #glows}).</li>
 * </ul>
 * A chunk's <em>signature</em> packs the looks at {@link #SAMPLES} points over it. It is the "applied life" a chunk
 * stores: what its blocks show. A field "between" (no decision) never asks for a change, so {@link #merge} keeps what
 * the chunk already shows there.
 */
public final class LifeLook {
    private LifeLook() {}

    /** Sample points a chunk is read at: a 3 x 3 grid. */
    public static final int SAMPLES = 9;
    /** The sample grid's offsets in a chunk, blocks. */
    public static final int[] OFFSETS = {1, 8, 14};

    public static final int DEAD = 0, BETWEEN = 1, ALIVE = 2;
    private static final int BITS = 7;
    private static final int MOSS = 0, GROVE = 2, FED = 4, DEEP = 5, GLOW = 6;

    /** The thresholds every rule reads (config values, handed in). */
    public record Thresholds(double mossDead, double mossAlive, double groveWither, double groveRevive, double deepAlive, double genFenAlive, double glowLife) {}

    /** Whether a Duskcap glows at this much of the dragons' life: some life, and at least {@code glowLife}. */
    public static boolean glows(double life, double glowLife) {
        return life > 0 && life >= glowLife;
    }

    private static int three(double life, double dead, double alive) {
        if (life >= alive) return ALIVE;
        if (life < dead) return DEAD;
        return BETWEEN;
    }

    /**
     * The look at a spot with live life {@code life} (dragons, spots and Hearts), {@code fed} (active domain or Heart's
     * zone) and {@code deepLife} (the dragons' life alone, as the deep layer reads it).
     */
    public static int look(double life, boolean fed, double deepLife, Thresholds t) {
        return three(life, t.mossDead(), t.mossAlive()) << MOSS
                | three(life, t.groveWither(), t.groveRevive()) << GROVE
                | (fed ? 1 : 0) << FED
                | (deepLife >= t.deepAlive() ? 1 : 0) << DEEP
                | (glows(deepLife, t.glowLife()) ? 1 : 0) << GLOW;
    }

    /**
     * The look world gen laid down, from the seeded life ({@code potential}: every dragon alive) and whether a domain
     * covers the spot: a fen generated alive or dead by {@code genFenAlive}; Grove chorus always plain (gen grows it
     * plain, the live life withers it); coral and blooms fed inside a domain; the deep layer awake and Duskcaps lit by the
     * potential (world gen grows them so: {@link LifeRules#deepLook}, {@code DuskcapFeature}).
     */
    public static int genLook(double potential, boolean inDomain, Thresholds t) {
        return (potential >= t.genFenAlive() ? ALIVE : DEAD) << MOSS
                | ALIVE << GROVE
                | (inDomain ? 1 : 0) << FED
                | (potential >= t.deepAlive() ? 1 : 0) << DEEP
                | (glows(potential, t.glowLife()) ? 1 : 0) << GLOW;
    }

    public static int moss(int look) { return look >> MOSS & 3; }
    public static int grove(int look) { return look >> GROVE & 3; }
    public static boolean fed(int look) { return (look >> FED & 1) != 0; }
    public static boolean deep(int look) { return (look >> DEEP & 1) != 0; }
    public static boolean glow(int look) { return (look >> GLOW & 1) != 0; }

    /** The look a spot shows after a live look {@code live} is applied over {@code shown}: decided fields take the live value. */
    public static int merge(int shown, int live) {
        int out = live;
        if (moss(live) == BETWEEN) out = out & ~(3 << MOSS) | moss(shown) << MOSS;
        if (grove(live) == BETWEEN) out = out & ~(3 << GROVE) | grove(shown) << GROVE;
        return out;
    }

    /** Packs {@link #SAMPLES} looks into a signature. */
    public static long pack(int[] looks) {
        long s = 0;
        for (int i = 0; i < SAMPLES; i++) s |= (long) (looks[i] & ((1 << BITS) - 1)) << (i * BITS);
        return s;
    }

    public static int at(long signature, int i) {
        return (int) (signature >>> (i * BITS)) & ((1 << BITS) - 1);
    }

    /** The signature a chunk showing {@code shown} shows once the live signature {@code live} is applied. */
    public static long merge(long shown, long live) {
        int[] out = new int[SAMPLES];
        for (int i = 0; i < SAMPLES; i++) out[i] = merge(at(shown, i), at(live, i));
        return pack(out);
    }

    /** Whether a chunk showing {@code shown} must change for the live signature {@code live}. */
    public static boolean stale(long shown, long live) {
        return merge(shown, live) != shown;
    }

    /** How alive a look is (for the pace: dying or reviving). */
    static int aliveness(int look) {
        return moss(look) + grove(look) + (fed(look) ? 2 : 0) + (deep(look) ? 2 : 0) + (glow(look) ? 1 : 0);
    }

    /** Whether going from {@code shown} to {@code target} loses life anywhere (then the land dies at the dying pace). */
    public static boolean dying(long shown, long target) {
        for (int i = 0; i < SAMPLES; i++) {
            int a = at(shown, i), b = at(target, i);
            if (moss(b) < moss(a) || grove(b) < grove(a) || fed(a) && !fed(b) || deep(a) && !deep(b) || glow(a) && !glow(b)) return true;
        }
        return false;
    }

    /** Index of the sample nearest a chunk-local column (0..15, 0..15): the grid cell the column falls in. */
    public static int sampleOf(int lx, int lz) {
        return cell(lx) * 3 + cell(lz);
    }

    private static int cell(int l) {
        return l < 5 ? 0 : l < 11 ? 1 : 2;
    }
}
