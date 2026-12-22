package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The First's days (2026-12-22): their own round of work, vigil and stillness, how they meet and mend each other, and
 * what a well's First remember of each player. In {@link EndOverhaulConfig}'s STARTUP spec under {@code firstDays} and
 * {@code firstRegard}.
 */
public final class FirstDaysConfig {
    private FirstDaysConfig() {}

    private static ModConfigSpec.BooleanValue DAYS_ON, REGARD_ON;
    private static ModConfigSpec.IntValue DAY, VIGIL, STILL, VIGIL_ROUND, RIM, MEET, MEND, KIN_MOURN, GREET_COOLDOWN, HOLD, SEARCH, MOTE_NOD;
    private static ModConfigSpec.DoubleValue VIGIL_GEN, MEND_HEAL, GREET_RANGE, GIFT, ASK, TRINKET, ABERRANT, PER_DAY, HURT, KILL, FADE, MAX, WRONGED, KNOWN, FRIEND,
            WRONGED_GEN, KNOWN_GEN, FRIEND_GEN;

    static void define(ModConfigSpec.Builder b) {
        b.comment("The First's days at their well (docs/07): they work, stand a vigil round the well together, then are still, each in its own",
                "place. The End has no sun, so every well keeps its own time.").push("firstDays");
        DAYS_ON = b.comment("Whether the First keep days (off: no vigils or still spells; chores, meetings and mending go on).").define("enabled", true);
        DAY = b.comment("Ticks in one of their days.").defineInRange("dayTicks", 9600, 200, 1000000);
        VIGIL = b.comment("Ticks of the day they stand round the well in vigil.").defineInRange("vigilTicks", 1200, 0, 1000000);
        STILL = b.comment("Ticks at the day's end they are still: the Mourner at its grave cairn, the Elder at the totem, the Mender by the chorus.").defineInRange("stillTicks", 2400, 0, 1000000);
        VIGIL_ROUND = b.comment("Ticks the vigil's gesture takes to pass once round the ring, one of the First after another.").defineInRange("vigilRoundTicks", 240, 20, 12000);
        VIGIL_GEN = b.comment("Generosity a vigil adds to offerings while it lasts.").defineInRange("vigilGenerosity", 0.15, 0.0, 2.0);
        RIM = b.comment("Average ticks between a Wellkeeper's rounds of the rim, tending the liquid (0: never).").defineInRange("rimIntervalTicks", 700, 0, 1000000);
        MEET = b.comment("Average ticks between one First walking over to greet another (0: never).").defineInRange("meetIntervalTicks", 900, 0, 1000000);
        MEND = b.comment("Average ticks between a Mender looking for hurt kin to mend (0: never).").defineInRange("mendIntervalTicks", 160, 0, 1000000);
        MEND_HEAL = b.comment("Health a Mender gives back each time.").defineInRange("mendHealth", 8.0, 0.0, 1000.0);
        HOLD = b.comment("Ticks an offering hangs over the liquid while the First turn to it, before the well answers (0: it answers at once).").defineInRange("offeringHoldTicks", 50, 0, 1200);
        SEARCH = b.comment("Ticks a First bends over the spot where a Shardmole it hunted dug itself in, searching the ground, before it gives up (0: it just turns away).").defineInRange("searchTicks", 140, 0, 24000);
        MOTE_NOD = b.comment("Ticks the First by a well turn to watch a Void Mote let out of its bottle there; the nearest of them nods (0: they take no notice).").defineInRange("moteWatchTicks", 80, 0, 24000);
        KIN_MOURN = b.comment("Ticks the First near one that dies stand and mourn it (0: they don't).").defineInRange("kinMournTicks", 240, 0, 24000);
        b.pop();
        b.comment("What a well's First remember of each player: gifts raise it (over days), harm lowers it, and it fades with time. It shows in how",
                "they meet you: they turn from one who wronged them, watch a stranger, bow to one they know and gather to a friend.").push("firstRegard");
        REGARD_ON = b.comment("Whether the First remember players.").define("enabled", true);
        GREET_RANGE = b.comment("Blocks within which one of the First greets a player who comes to the well (or turns from one).").defineInRange("greetRange", 8.0, 0.0, 32.0);
        GREET_COOLDOWN = b.comment("Ticks before a well greets the same player again.").defineInRange("greetCooldownTicks", 3600, 20, 1000000);
        GIFT = b.comment("Regard an offering the well takes earns.").defineInRange("offering", 1.0, 0.0, 100.0);
        ASK = b.comment("Regard an answered ask earns.").defineInRange("ask", 3.0, 0.0, 100.0);
        TRINKET = b.comment("Regard a First Trinket handed over earns.").defineInRange("trinket", 2.0, 0.0, 100.0);
        ABERRANT = b.comment("Regard an Aberrant laid to rest in their sight earns.").defineInRange("aberrant", 3.0, 0.0, 100.0);
        PER_DAY = b.comment("Most regard one player gains at a well in a day (24000 ticks).").defineInRange("perDay", 4.0, 0.0, 1000.0);
        HURT = b.comment("Regard lost for striking one of the First, after any good regard is wiped out; it always leaves them wronged.").defineInRange("hurt", 4.0, 0.0, 100.0);
        KILL = b.comment("Regard lost for killing one, counted the same way.").defineInRange("kill", 10.0, 0.0, 100.0);
        FADE = b.comment("Regard, good or bad, that fades in a day.").defineInRange("fadePerDay", 0.5, 0.0, 100.0);
        MAX = b.comment("Most regard either way.").defineInRange("max", 16.0, 0.0, 1000.0);
        WRONGED = b.comment("They turn from a player this far below nothing.").defineInRange("wrongedAt", 3.0, 0.1, 1000.0);
        KNOWN = b.comment("They know a player from this much regard.").defineInRange("knownAt", 3.0, 0.1, 1000.0);
        FRIEND = b.comment("A player is their friend from this much.").defineInRange("friendAt", 9.0, 0.1, 1000.0);
        WRONGED_GEN = b.comment("Generosity taken from the offerings of a player who wronged them.").defineInRange("wrongedGenerosity", 0.3, 0.0, 2.0);
        KNOWN_GEN = b.comment("Generosity added to the offerings of one they know.").defineInRange("knownGenerosity", 0.05, 0.0, 2.0);
        FRIEND_GEN = b.comment("Generosity added to a friend's offerings.").defineInRange("friendGenerosity", 0.15, 0.0, 2.0);
        b.pop();
    }

    private static <T> T get(ModConfigSpec.ConfigValue<T> v, T fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static boolean daysOn() { return get(DAYS_ON, true); }
    public static int dayTicks() { return get(DAY, 9600); }
    public static int vigilTicks() { return get(VIGIL, 1200); }
    public static int stillTicks() { return get(STILL, 2400); }
    public static int vigilRoundTicks() { return get(VIGIL_ROUND, 240); }
    public static double vigilGenerosity() { return get(VIGIL_GEN, 0.15); }
    public static int rimIntervalTicks() { return get(RIM, 700); }
    public static int meetIntervalTicks() { return get(MEET, 900); }
    public static int mendIntervalTicks() { return get(MEND, 160); }
    public static double mendHealth() { return get(MEND_HEAL, 8.0); }
    public static int offeringHoldTicks() { return get(HOLD, 50); }
    public static int searchTicks() { return get(SEARCH, 140); }
    public static int moteWatchTicks() { return get(MOTE_NOD, 80); }
    public static int kinMournTicks() { return get(KIN_MOURN, 240); }
    public static boolean regardOn() { return get(REGARD_ON, true); }
    public static double greetRange() { return get(GREET_RANGE, 8.0); }
    public static int greetCooldownTicks() { return get(GREET_COOLDOWN, 3600); }
    public static double offeringRegard() { return get(GIFT, 1.0); }
    public static double askRegard() { return get(ASK, 3.0); }
    public static double trinketRegard() { return get(TRINKET, 2.0); }
    public static double aberrantRegard() { return get(ABERRANT, 3.0); }
    public static double regardPerDay() { return get(PER_DAY, 4.0); }
    public static double hurtRegard() { return get(HURT, 4.0); }
    public static double killRegard() { return get(KILL, 10.0); }
    public static double regardFade() { return get(FADE, 0.5); }
    public static double regardMax() { return get(MAX, 16.0); }
    public static double wrongedAt() { return get(WRONGED, 3.0); }
    public static double knownAt() { return get(KNOWN, 3.0); }
    public static double friendAt() { return get(FRIEND, 9.0); }

    /** What a player's standing adds to (or takes from) the generosity of their offerings. */
    public static double generosity(io.github.rowena151.endoverhaul.first.Regard.Tier t) {
        return switch (t) {
            case WRONGED -> -get(WRONGED_GEN, 0.3);
            case STRANGER -> 0;
            case KNOWN -> get(KNOWN_GEN, 0.05);
            case FRIEND -> get(FRIEND_GEN, 0.15);
        };
    }
}
