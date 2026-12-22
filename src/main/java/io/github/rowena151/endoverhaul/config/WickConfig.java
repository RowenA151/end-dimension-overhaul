package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** The Wick (docs/12): the End Cities' caged lights. In {@link EndOverhaulConfig}'s STARTUP spec under {@code wick} (world gen reads it). */
public final class WickConfig {
    private WickConfig() {}

    private static ModConfigSpec.DoubleValue ROOM_CHANCE, DECAYED_CHANCE, HEALTH, SPEED, LEAD_BY;
    private static ModConfigSpec.IntValue XP, HOME, CAGED_LIGHT, LIGHT, BLINK, WARN_DROP, WARN_AHEAD, WARN_TICKS, WARN_REST, HEAL, COWER, COWER_LIGHT, CHECK;

    /** Defines the section; called while the STARTUP spec is built. */
    static void define(ModConfigSpec.Builder b) {
        b.comment("The Wick: small, gentle Enderman-kin the dragons keep in the End Cities as lamps. Open its cage and it follows you, lights your way",
                "and stops you at an edge. It never fights.").push("wick");
        ROOM_CHANCE = b.comment("Chance that a room of a Domain City without one of the Stilled has one (0: none generate).").defineInRange("roomChance", 0.18, 0.0, 1.0);
        DECAYED_CHANCE = b.comment("Chance that such a room of a Decaying City has one, its cage already open.").defineInRange("decayedRoomChance", 0.05, 0.0, 1.0);
        HEALTH = b.comment("Health.").defineInRange("health", 20.0, 1.0, 1024.0);
        SPEED = b.comment("Movement speed at a run; the default keeps up with a sprinting player.").defineInRange("movementSpeed", 0.36, 0.0, 2.0);
        XP = b.comment("Experience it drops.").defineInRange("xp", 0, 0, 1000);
        HOME = b.comment("Blocks from its place a caged one can walk on its chain.").defineInRange("chainLength", 3, 1, 32);
        CAGED_LIGHT = b.comment("Light a caged one gives (0: none).").defineInRange("cagedLight", 7, 0, 15);
        LIGHT = b.comment("Light a free one gives (0: none).").defineInRange("light", 14, 0, 15);
        LEAD_BY = b.comment("Blocks it walks ahead of you.").defineInRange("leadBy", 3.0, 0.0, 16.0);
        BLINK = b.comment("Blocks away from you at which it blinks to your side (0: never).").defineInRange("blinkRange", 18, 0, 128);
        WARN_DROP = b.comment("Depth in blocks from which a drop is one it warns you of (0: it never does).").defineInRange("warnDrop", 8, 0, 256);
        WARN_AHEAD = b.comment("Blocks ahead of you it looks for such a drop.").defineInRange("warnAhead", 5, 1, 16);
        WARN_TICKS = b.comment("Ticks it holds its lamp out over an edge.").defineInRange("warnTicks", 80, 1, 12000);
        WARN_REST = b.comment("Ticks before it warns you again.").defineInRange("warnRestTicks", 200, 0, 24000);
        HEAL = b.comment("Ticks in which it gets a point of health back (0: never).").defineInRange("healTicks", 100, 0, 24000);
        COWER_LIGHT = b.comment("Most light one gives while it cowers, folded up over its lamp.").defineInRange("cowerLight", 3, 0, 15);
        COWER = b.comment("Blocks within which a monster that hunts someone makes it cower (0: none).").defineInRange("cowerRange", 6, 0, 32);
        CHECK = b.comment("Ticks between its looks at whether its dragon still lives.").defineInRange("checkTicks", 40, 1, 24000);
        b.pop();
    }

    private static <T> T get(ModConfigSpec.ConfigValue<T> v, T fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static double roomChance() { return get(ROOM_CHANCE, 0.18); }
    public static double decayedRoomChance() { return get(DECAYED_CHANCE, 0.05); }
    public static double health() { return get(HEALTH, 20.0); }
    public static double movementSpeed() { return get(SPEED, 0.36); }
    public static int xp() { return get(XP, 0); }
    public static int chainLength() { return get(HOME, 3); }
    public static int cagedLight() { return get(CAGED_LIGHT, 7); }
    public static int light() { return get(LIGHT, 14); }
    public static double leadBy() { return get(LEAD_BY, 3.0); }
    public static int blinkRange() { return get(BLINK, 18); }
    public static int warnDrop() { return get(WARN_DROP, 8); }
    public static int warnAhead() { return get(WARN_AHEAD, 5); }
    public static int warnTicks() { return get(WARN_TICKS, 80); }
    public static int warnRestTicks() { return get(WARN_REST, 200); }
    public static int healTicks() { return get(HEAL, 100); }
    public static int cowerLight() { return get(COWER_LIGHT, 3); }
    public static int cowerRange() { return get(COWER, 6); }
    public static int checkTicks() { return get(CHECK, 40); }
}
