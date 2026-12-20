package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Small life pulls its weight (gameplay audit 2026-12-19, ticket D): the fed Scutter's finds, Void Froglights luring Void
 * Motes, frogs eating small Void Drifters, the Tear Frog's mite catch and bottling a tiny Tear Cube. In
 * {@link EndOverhaulConfig}'s STARTUP spec under {@code smallLife}; kept in its own class so the big config file only gains a line.
 */
public final class SmallLifeConfig {
    private SmallLifeConfig() {}

    private static ModConfigSpec.IntValue FED_TICKS, DIGS, DIG_COOLDOWN, FED_FORAGE, LURE_RANGE, LURE_CAP;
    private static ModConfigSpec.DoubleValue WILD_DIG, FRAGMENT, LURE_FADE, MITE_PEARL;
    private static ModConfigSpec.BooleanValue FROGS_EAT_DRIFTERS, CUBE_BOTTLING;

    /** Defines the section; called while the STARTUP spec is built. */
    static void define(ModConfigSpec.Builder b) {
        b.comment("Small life (docs/12, gameplay audit ticket D): what the End's small creatures give a player who deals with them.",
                "A Scutter fed Chorus Fruit noses the ground and digs things up (loot tables endoverhaul:gameplay/scutter_forage and",
                "scutter_forage_moss), Void Froglights draw Void Motes, frogs eat small Void Drifters for froglights, a Tear Frog's",
                "Endermite catch can leave a pearl, and a tiny Tear Cube can be caught in a glass bottle.").push("smallLife");
        FED_TICKS = b.comment("Ticks a Scutter stays fed after eating Chorus Fruit: it forages more often, digs up finds and does not shy from players.")
                .defineInRange("scutterFedTicks", 6000, 0, 240000);
        DIGS = b.comment("Finds one meal is good for (a fed Scutter with none left takes another fruit).").defineInRange("scutterDigsPerMeal", 2, 0, 64);
        DIG_COOLDOWN = b.comment("Fewest ticks between two of a Scutter's finds.").defineInRange("scutterDigCooldown", 600, 0, 72000);
        FED_FORAGE = b.comment("A fed Scutter with finds left stops to nose the ground about once in this many ticks (unfed: scutterForageInterval).")
                .defineInRange("scutterFedForageInterval", 40, 1, 72000);
        WILD_DIG = b.comment("Chance an unfed (wild) Scutter's foraging turns something up anyway.").defineInRange("scutterWildDigChance", 0.005, 0.0, 1.0);
        FRAGMENT = b.comment("Chance one of a Scutter's finds is an Architectural Fragment instead of the loot table's roll (a renewable",
                "Fragment besides the Dragon Scales a well buries; kept low so a pen of fed Scutters can't flood the Relay, Bundle and XP Altar recipes).").defineInRange("scutterFragmentChance", 0.02, 0.0, 1.0);
        LURE_RANGE = b.comment("Blocks within which a Void Froglight draws a drifting Void Mote to it (0 turns the lure off).").defineInRange("froglightLureRange", 8, 0, 32);
        LURE_FADE = b.comment("How fast a mote by a Void Froglight fades, as a share of the usual rate (it lingers in the light).")
                .defineInRange("froglightFadeShare", 0.25, 0.0, 1.0);
        LURE_CAP = b.comment("Most Void Motes gathering by one Void Froglight (or a cluster of them) in the End, as they do by Void Wells (0: froglights",
                "only hold motes that come by, none gather).").defineInRange("froglightMoteCap", 2, 0, 16);
        FROGS_EAT_DRIFTERS = b.comment("Whether frogs (Tear Frogs too) eat small or baby Void Drifters that are not named, leashed, ridden or from a bucket,",
                "leaving a Void Froglight in the frog's colour (pale for a vanilla frog).").define("frogsEatSmallDrifters", true);
        MITE_PEARL = b.comment("Chance an Endermite a Tear Frog eats leaves an Ender Pearl (besides its experience).").defineInRange("tearFrogMitePearlChance", 0.25, 0.0, 1.0);
        CUBE_BOTTLING = b.comment("Whether a glass bottle used on a tiny Tear Cube catches it as a Bottle of Void Tears (any dimension).")
                .define("tearCubeBottling", true);
        b.pop();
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

    private static boolean safeB(ModConfigSpec.BooleanValue v, boolean fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static int scutterFedTicks() { return safe(FED_TICKS, 6000); }
    public static int scutterDigsPerMeal() { return safe(DIGS, 2); }
    public static int scutterDigCooldown() { return safe(DIG_COOLDOWN, 600); }
    public static int scutterFedForageInterval() { return safe(FED_FORAGE, 40); }
    public static double scutterWildDigChance() { return safeD(WILD_DIG, 0.005); }
    public static double scutterFragmentChance() { return safeD(FRAGMENT, 0.02); }
    public static int froglightLureRange() { return safe(LURE_RANGE, 8); }
    public static double froglightFadeShare() { return safeD(LURE_FADE, 0.25); }
    public static int froglightMoteCap() { return safe(LURE_CAP, 2); }
    public static boolean frogsEatSmallDrifters() { return safeB(FROGS_EAT_DRIFTERS, true); }
    public static double tearFrogMitePearlChance() { return safeD(MITE_PEARL, 0.25); }
    public static boolean tearCubeBottling() { return safeB(CUBE_BOTTLING, true); }
}
