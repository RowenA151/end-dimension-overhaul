package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The Aberrant Enderman's hunt (audit 2 ticket E), in {@link EndOverhaulConfig}'s STARTUP spec under {@code aberrant}:
 * it hunts by sight, blink-strikes behind you after a telegraphed wind-up (a dodge leaves it dazed), and now and then
 * shrieks Darkness. Kept in its own class so the big config file only gains a line.
 */
public final class AberrantConfig {
    private AberrantConfig() {}

    private static ModConfigSpec.BooleanValue HUNT, BLINK, SHRIEK, SHARD, PEACEFUL;
    private static ModConfigSpec.IntValue BLINK_WINDUP, BLINK_COOLDOWN, DAZE, SHRIEK_COOLDOWN, SHRIEK_WINDUP, SHRIEK_TICKS, FIRST_BLINK;
    private static ModConfigSpec.DoubleValue SIGHT, BLINK_MIN, BLINK_MAX, BEHIND, LEAD, REACH, LED_REACH, BLINK_DAMAGE, DAZE_SCALE, SHRIEK_RADIUS;

    /** Defines the section; called while the STARTUP spec is built. */
    static void define(ModConfigSpec.Builder b) {
        b.comment("Aberrant Endermen (audit 2 ticket E): First caught in a resummoned domain hunt players. They need no stare: seeing you is enough.",
                "Their blink-strike is telegraphed: sparks stream off them and pile up into their shape behind you with a scream, then they land there",
                "and swing. Step away from it and they hit nothing and stand dazed, taking more damage. Now and then they shriek Darkness on",
                "players close by, after a rising wail; holding an Echo Shard (the First's mourning token) keeps it off you.").push("aberrant");
        HUNT = b.comment("Whether Aberrants hunt any player they see within sightRange (false: they wait to be stared at, as Endermen do).").define("huntBySight", true);
        SIGHT = b.comment("Blocks within which an Aberrant that sees a player hunts it.").defineInRange("sightRange", 16.0, 1.0, 64.0);
        BLINK = b.comment("Whether Aberrants blink-strike.").define("blinkStrike", true);
        BLINK_MIN = b.comment("Nearest a hunted player may be for a blink-strike (closer, it just swings).").defineInRange("blinkMinRange", 3.5, 0.0, 64.0);
        BLINK_MAX = b.comment("Farthest a hunted player may be for a blink-strike.").defineInRange("blinkMaxRange", 14.0, 1.0, 64.0);
        BLINK_WINDUP = b.comment("Ticks it pours itself across (sparks, scream, the Aberrant crouched) before it blinks there and swings.")
                .defineInRange("blinkWindup", 14, 1, 200);
        BEHIND = b.comment("Blocks behind the player it lands.").defineInRange("blinkBehind", 1.4, 0.5, 8.0);
        LEAD = b.comment("How far ahead of a walking player it reckons as it picks that spot, as a share of the way they would go before it lands (0: where they are when it starts). It never reckons them past itself, nor through a wall.")
                .defineInRange("blinkLead", 1.0, 0.0, 2.0);
        REACH = b.comment("A player farther than this from the spot when the Aberrant lands has dodged it.").defineInRange("blinkReach", 2.8, 0.5, 8.0);
        LED_REACH = b.comment("Where it reckoned with a player's walk, one who ends up farther than this from where that walk would have taken them has dodged it too: stop or turn aside in time.").defineInRange("blinkLedReach", 1.6, 0.5, 8.0);
        BLINK_DAMAGE = b.comment("A blink-strike's damage as a share of the Aberrant's normal hit.").defineInRange("blinkDamageScale", 1.0, 0.0, 10.0);
        BLINK_COOLDOWN = b.comment("Fewest ticks between two blink-strikes of one Aberrant.").defineInRange("blinkCooldown", 100, 0, 24000);
        FIRST_BLINK = b.comment("Ticks after it starts hunting before an Aberrant's first blink-strike (it shows itself first).")
                .defineInRange("firstBlinkDelay", 20, 0, 24000);
        DAZE = b.comment("Ticks an Aberrant stands dazed after its blink-strike hit nothing.").defineInRange("dazeTicks", 30, 0, 1200);
        DAZE_SCALE = b.comment("Damage a dazed Aberrant takes, as a share of the hit.").defineInRange("dazeDamageScale", 1.5, 1.0, 10.0);
        SHRIEK = b.comment("Whether Aberrants shriek Darkness.").define("shriek", true);
        SHRIEK_COOLDOWN = b.comment("Fewest ticks between two shrieks of one Aberrant (the first comes this long after it starts hunting).")
                .defineInRange("shriekCooldown", 300, 1, 72000);
        SHRIEK_WINDUP = b.comment("Ticks of rising wail before a shriek goes off.").defineInRange("shriekWindup", 30, 1, 400);
        SHRIEK_RADIUS = b.comment("Blocks round the Aberrant within which its shriek darkens players.").defineInRange("shriekRadius", 8.0, 1.0, 64.0);
        SHRIEK_TICKS = b.comment("Ticks of Darkness a shriek gives.").defineInRange("shriekTicks", 60, 1, 2400);
        SHARD = b.comment("Whether a player holding an Echo Shard (either hand) is spared the shriek.").define("echoShardWards", true);
        PEACEFUL = b.comment("Whether a persistent Aberrant (every converted First is) stays on Peaceful, standing harmless, instead of being deleted.")
                .define("keepOnPeaceful", true);
        b.pop();
    }

    private static boolean safeB(ModConfigSpec.BooleanValue v, boolean fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    private static int safe(ModConfigSpec.IntValue v, int fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    private static double safeD(ModConfigSpec.DoubleValue v, double fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static boolean huntBySight() { return safeB(HUNT, true); }
    public static double sightRange() { return safeD(SIGHT, 16.0); }
    public static boolean blinkStrike() { return safeB(BLINK, true); }
    public static double blinkMinRange() { return safeD(BLINK_MIN, 3.5); }
    public static double blinkMaxRange() { return Math.max(blinkMinRange(), safeD(BLINK_MAX, 14.0)); }
    public static int blinkWindup() { return safe(BLINK_WINDUP, 14); }
    public static double blinkLead() { return safeD(LEAD, 1.0); }
    public static double blinkBehind() { return safeD(BEHIND, 1.4); }
    public static double blinkReach() { return safeD(REACH, 2.8); }
    public static double blinkLedReach() { return safeD(LED_REACH, 1.6); }
    public static double blinkDamageScale() { return safeD(BLINK_DAMAGE, 1.0); }
    public static int blinkCooldown() { return safe(BLINK_COOLDOWN, 100); }
    public static int firstBlinkDelay() { return safe(FIRST_BLINK, 20); }
    public static int dazeTicks() { return safe(DAZE, 30); }
    public static double dazeDamageScale() { return safeD(DAZE_SCALE, 1.5); }
    public static boolean shriek() { return safeB(SHRIEK, true); }
    public static int shriekCooldown() { return safe(SHRIEK_COOLDOWN, 300); }
    public static int shriekWindup() { return safe(SHRIEK_WINDUP, 30); }
    public static double shriekRadius() { return safeD(SHRIEK_RADIUS, 8.0); }
    public static int shriekTicks() { return safe(SHRIEK_TICKS, 60); }
    public static boolean echoShardWards() { return safeB(SHARD, true); }
    public static boolean keepOnPeaceful() { return safeB(PEACEFUL, true); }
}
