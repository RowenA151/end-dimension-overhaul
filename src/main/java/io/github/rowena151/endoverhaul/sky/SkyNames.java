package io.github.rowena151.endoverhaul.sky;

/**
 * Names for the lights in the sky, End-flavoured and pure: built from syllable tables, the same for the same world
 * and light every time (seeded from a hash of the world seed and the light's id), so every player on a server reads
 * the same name without it being stored. A player's own name for a light (SkyLore) takes its place.
 * <p>
 * Shapes: a single word of two or three syllables ("Vaelthar", "Ixomur"), one with an elided join ("Ael'ith"), or a
 * word and an epithet from the End's own things ("Ossar the Pale", "Coil of Zerith").
 */
public final class SkyNames {
    private SkyNames() {}

    /** Longest name generated (a player's own name may be longer, up to {@link #MAX_CUSTOM}). */
    public static final int MAX_LENGTH = 24;
    /** Longest name a player may give a light. */
    public static final int MAX_CUSTOM = 32;

    private static final String[] START = {
            "Vael", "Ix", "Thul", "Ash", "Ory", "Zer", "Kael", "Ul", "Yth", "Nar", "Esh", "Vor", "Ael", "Myr", "Quel", "Oth",
            "Zeph", "Sil", "Dra", "Lor", "Khar", "Ven", "Iss", "Oss", "Ner", "Sha", "Thae", "Vy", "Om", "Xer", "Elu", "Rhy",
            "Cael", "Mor", "Taz", "Ilu", "Grav", "Seth", "Pyr", "Wyl"};
    private static final String[] MIDDLE = {
            "a", "e", "i", "o", "u", "ae", "y", "ith", "ar", "el", "or", "un", "om", "ash", "eth", "ir", "ul", "an", "es", "ov"};
    private static final String[] END = {
            "thar", "mur", "ith", "esh", "ul", "ar", "oth", "yx", "en", "is", "aal", "ion", "ra", "eth", "uun", "ys",
            "or", "ael", "ix", "um", "ane", "eon", "ir", "ash", "orn", "iel", "yth", "amar", "erus", "ok", "il", "ess"};
    private static final String[] EPITHET = {
            "the Pale", "the Hollow", "the Drifting", "the Still", "the Far", "the Watcher", "the Unlit", "the Seam",
            "the Quiet", "the Long Fall"};
    private static final String[] THING = {
            "Coil", "Eye", "Crown", "Wake", "Thread", "Veil", "Lantern", "Spire", "Shard", "Gate", "Hush", "Scale"};

    /** The name of light {@code id} in the world whose name seed is {@code worldSeed}. */
    public static String generate(long worldSeed, long id) {
        Rng r = new Rng(worldSeed ^ mix(id + 0x5EED_1A7EL));
        String word = word(r);
        int shape = r.next(100);
        String name;
        if (shape < 14) name = word + " " + EPITHET[r.next(EPITHET.length)];
        else if (shape < 26) name = THING[r.next(THING.length)] + " of " + word;
        else name = word;
        if (name.length() > MAX_LENGTH) name = word;
        return name.length() > MAX_LENGTH ? name.substring(0, MAX_LENGTH) : name;
    }

    private static String word(Rng r) {
        String w = "";
        // No three vowels or three of one letter in a row across a join (they read as typing slips): drawn again.
        for (int tries = 0; tries < 16; tries++) {
            StringBuilder head = new StringBuilder(START[r.next(START.length)]);
            int roll = r.next(20), middles = roll < 8 ? 0 : roll < 17 ? 1 : 2;
            for (int i = 0; i < middles; i++) head.append(MIDDLE[r.next(MIDDLE.length)]);
            String end = END[r.next(END.length)];
            boolean elide = r.next(10) < 2;
            w = head + (elide ? "'" : "") + end;
            if (!joinsBadly(head, "") && !joinsBadly(elide ? end : head + end, "") && w.length() <= 14) return w;
        }
        return w;
    }

    private static boolean joinsBadly(CharSequence a, String b) {
        String s = (a.toString() + b).toLowerCase(java.util.Locale.ROOT);
        for (int i = 2; i < s.length(); i++) {
            char x = s.charAt(i - 2), y = s.charAt(i - 1), z = s.charAt(i);
            if (x == y && y == z) return true;
            if (vowel(x) && vowel(y) && vowel(z)) return true;
        }
        return false;
    }

    private static boolean vowel(char c) {
        return "aeiouy".indexOf(c) >= 0;
    }

    /** A player's name for a light, tidied: trimmed, control characters and section signs out, at most MAX_CUSTOM long; empty if nothing is left. */
    public static String tidy(String raw) {
        if (raw == null) return "";
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (c == '\u00A7') {
                i++; // a formatting code: the sign and the letter after it
                continue;
            }
            if (Character.isISOControl(c)) continue;
            b.append(c);
        }
        String s = b.toString().trim();
        return s.length() > MAX_CUSTOM ? s.substring(0, MAX_CUSTOM).trim() : s;
    }

    /** The world's name seed: the world seed hashed, so a client never learns the seed itself. */
    public static long nameSeed(long worldSeed) {
        return mix(worldSeed ^ 0x51C7_E11EL);
    }

    /** SplitMix64's finaliser. */
    public static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    private static final class Rng {
        private long state;

        Rng(long seed) {
            state = seed;
        }

        int next(int bound) {
            state += 0x9E3779B97F4A7C15L;
            return (int) Math.floorMod(mix(state), (long) bound);
        }
    }
}
