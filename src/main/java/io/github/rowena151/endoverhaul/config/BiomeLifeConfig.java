package io.github.rowena151.endoverhaul.config;

import java.util.List;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Something to find and something to fear in the thin biomes (docs/11, ticket w3-biomes, 2026-12-20): wayfarers' urns
 * on small cairns, Aberrants prowling the First Margin, Shellless Shulkers on the Crystal Shelf, Seam Crawlers in the
 * shade of dim Duskcaps, the Peeled and the Hollow on the Ribbons. In {@link EndOverhaulConfig}'s STARTUP spec under
 * {@code biomeLife}; kept in its own class so the big config file only gains a line.
 */
public final class BiomeLifeConfig {
    private BiomeLifeConfig() {}

    /** Biome id = share of its island chunks that hold an urn. */
    public static final List<String> DEFAULT_URNS = io.github.rowena151.endoverhaul.biomelife.UrnRules.DEFAULTS;

    private static ModConfigSpec.ConfigValue<List<? extends String>> URNS;
    private static ModConfigSpec.DoubleValue URN_MARKER, ABERRANT_CHANCE, SHELLLESS_CHANCE, CRAWLER_CHANCE;
    private static ModConfigSpec.IntValue URN_CAIRN, URN_TRIES, INTERVAL, RANGE_MIN, RANGE_MAX, CAP_RANGE, TRIES,
            ABERRANT_CAP, ABERRANT_WELL, SHELLLESS_CAP, SHELLLESS_GROUP, CRAWLER_CAP, CRAWLER_GROUP, CRAWLER_CAP_REACH, CRAWLER_LIGHT;
    private static ModConfigSpec.BooleanValue RIBBON_WANDERERS;

    /** Defines the section; called while the STARTUP spec is built. */
    static void define(ModConfigSpec.Builder b) {
        b.comment("Something to find and something to fear in the thin biomes (docs/11, 2026-12-20). Wayfarers' urns: a Decorated Pot on a",
                "small End Stone cairn, its loot from endoverhaul:pots/wayfarer_<biome path>. Natural spawns of existing mobs: Aberrants in",
                "the First Margin, Shellless Shulkers on the Crystal Shelf, Seam Crawlers under dim Duskcaps, the Peeled and Hollow on the Ribbons.")
                .push("biomeLife");
        URNS = b.comment("Biomes that hold wayfarers' urns, as biome=chance: the share of chunks with island ground in that biome that get one",
                "(each needs a loot table endoverhaul:pots/wayfarer_<biome path>). Empty turns the urns off.")
                .defineListAllowEmpty("urns", DEFAULT_URNS, () -> "endoverhaul:ribbons=0.05", o -> o instanceof String s && s.contains("="));
        URN_MARKER = b.comment("Chance an urn's cairn is topped with an End Rod (a light seen from afar).").defineInRange("urnMarkerChance", 0.5, 0.0, 1.0);
        URN_CAIRN = b.comment("Tallest an urn's cairn stands, in blocks (the pot stands beside it).").defineInRange("urnCairnHeight", 3, 1, 6);
        URN_TRIES = b.comment("Spots an urn chunk tries for level open ground before it gives up.").defineInRange("urnTries", 6, 1, 32);
        INTERVAL = b.comment("Ticks between spawn rolls for the biome spawns below (each player, each kind).").defineInRange("spawnInterval", 100, 1, 72000);
        RANGE_MIN = b.comment("Nearest a biome spawn lands to the player, in blocks.").defineInRange("spawnRangeMin", 24, 0, 128);
        RANGE_MAX = b.comment("Farthest a biome spawn lands from the player, in blocks.").defineInRange("spawnRangeMax", 48, 1, 128);
        CAP_RANGE = b.comment("Blocks round the player (and 64 up and down) the caps below count in.").defineInRange("capRange", 64, 8, 256);
        TRIES = b.comment("Columns one spawn roll looks at for a fitting spot.").defineInRange("spawnTries", 4, 1, 64);
        ABERRANT_CHANCE = b.comment("First Margin: chance per roll an Aberrant Enderman walks in (a First lost from its well; the First hunt it,",
                "and one laid to rest near them is a kindness to their well). Never on Peaceful.").defineInRange("marginAberrantChance", 0.05, 0.0, 1.0);
        ABERRANT_CAP = b.comment("First Margin: most Aberrants near a player (0 turns these spawns off).").defineInRange("marginAberrantCap", 1, 0, 16);
        ABERRANT_WELL = b.comment("First Margin: no Aberrant walks in closer than this to a Void Well.").defineInRange("marginAberrantWellDistance", 24, 0, 128);
        SHELLLESS_CHANCE = b.comment("Crystal Shelf: chance per roll a Shellless Shulker (a shulker that shed far out) hops in. Never on Peaceful.")
                .defineInRange("shelfShelllessChance", 0.06, 0.0, 1.0);
        SHELLLESS_CAP = b.comment("Crystal Shelf: most Shellless Shulkers near a player (0 turns these spawns off).").defineInRange("shelfShelllessCap", 2, 0, 16);
        SHELLLESS_GROUP = b.comment("Crystal Shelf: most Shellless Shulkers in one spawn.").defineInRange("shelfShelllessGroup", 2, 1, 8);
        CRAWLER_CHANCE = b.comment("Duskcap Forest: chance per roll a Seam Crawler comes up into the shade under a dim Duskcap (a glowing cap keeps",
                "them off: they shun light). Never on Peaceful.").defineInRange("duskcapCrawlerChance", 0.2, 0.0, 1.0);
        CRAWLER_CAP = b.comment("Duskcap Forest: most Seam Crawlers near a player before none come up (counts cave ones too; 0 turns these off).")
                .defineInRange("duskcapCrawlerCap", 3, 0, 16);
        CRAWLER_GROUP = b.comment("Duskcap Forest: most Seam Crawlers in one spawn.").defineInRange("duskcapCrawlerGroup", 2, 1, 8);
        CRAWLER_CAP_REACH = b.comment("Duskcap Forest: a spot counts as under a cap with a Duskcap block at most this far straight above it.")
                .defineInRange("duskcapCapReach", 32, 2, 64);
        CRAWLER_LIGHT = b.comment("Duskcap Forest: the spot must be darker than this (block light).").defineInRange("duskcapCrawlerLight", 6, 0, 15);
        RIBBON_WANDERERS = b.comment("Whether the Peeled and the Hollow walk the Ribbons too (as they walk the End Wastes).").define("ribbonWanderers", true);
        b.pop();
    }

    public static List<String> urns() {
        try {
            return URNS == null ? DEFAULT_URNS : List.copyOf(URNS.get());
        } catch (IllegalStateException e) {
            return DEFAULT_URNS;
        }
    }

    public static double urnMarkerChance() { return safeD(URN_MARKER, 0.5); }
    public static int urnCairnHeight() { return safe(URN_CAIRN, 3); }
    public static int urnTries() { return safe(URN_TRIES, 6); }
    public static int spawnInterval() { return safe(INTERVAL, 100); }
    public static int spawnRangeMin() { return safe(RANGE_MIN, 24); }
    public static int spawnRangeMax() { return Math.max(spawnRangeMin() + 1, safe(RANGE_MAX, 48)); }
    public static int capRange() { return safe(CAP_RANGE, 64); }
    public static int spawnTries() { return safe(TRIES, 4); }
    public static double marginAberrantChance() { return safeD(ABERRANT_CHANCE, 0.05); }
    public static int marginAberrantCap() { return safe(ABERRANT_CAP, 1); }
    public static int marginAberrantWellDistance() { return safe(ABERRANT_WELL, 24); }
    public static double shelfShelllessChance() { return safeD(SHELLLESS_CHANCE, 0.06); }
    public static int shelfShelllessCap() { return safe(SHELLLESS_CAP, 2); }
    public static int shelfShelllessGroup() { return safe(SHELLLESS_GROUP, 2); }
    public static double duskcapCrawlerChance() { return safeD(CRAWLER_CHANCE, 0.2); }
    public static int duskcapCrawlerCap() { return safe(CRAWLER_CAP, 3); }
    public static int duskcapCrawlerGroup() { return safe(CRAWLER_GROUP, 2); }
    public static int duskcapCapReach() { return safe(CRAWLER_CAP_REACH, 32); }
    public static int duskcapCrawlerLight() { return safe(CRAWLER_LIGHT, 6); }

    public static boolean ribbonWanderers() {
        try {
            return RIBBON_WANDERERS == null || RIBBON_WANDERERS.get();
        } catch (IllegalStateException e) {
            return true;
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
}
