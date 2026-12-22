package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The First Margin's Waymast, causeway road and totem favour (Dec 21). In {@link EndOverhaulConfig}'s STARTUP spec
 * under {@code margin} (world gen reads the mast and waymarks); kept in its own class so the big config file only gains a line.
 */
public final class MarginConfig {
    private MarginConfig() {}

    private static ModConfigSpec.IntValue MAST, MAST_OLD, MAST_BORDER, MAST_OFFSET, WAYMARK_EVERY, ROAD_OVERHANG, TOTEM_ROLLS, SYNC_RANGE;
    private static ModConfigSpec.DoubleValue ROAD_SHARE;
    private static ModConfigSpec.BooleanValue MAST_ON, TOTEM_GROWS;

    static void define(ModConfigSpec.Builder b) {
        b.comment("The First Margin (Dec 21): the Waymast at each well's court, the broken road and milestones along the causeways, and the totem's favour.").push("margin");
        MAST_ON = b.comment("Whether wells raise a Waymast.").define("waymast", true);
        MAST = b.comment("Height of a common well's Waymast, plinth to lamp (capped at 16).").defineInRange("waymastHeight", 14, 4, 16);
        MAST_OLD = b.comment("Height of an old well's Waymast.").defineInRange("waymastHeightOld", 16, 4, 16);
        MAST_BORDER = b.comment("Height of a border well's Waymast: a broken stump with no cage.").defineInRange("waymastHeightBorder", 8, 2, 16);
        MAST_OFFSET = b.comment("Blocks from the Heart the Waymast stands, on the side of the well's longest causeway.").defineInRange("waymastOffset", 10, 6, 12);
        SYNC_RANGE = b.comment("Blocks within which a player is told each Waymast lamp's state for them (gold: an ask is open for you,",
                "cyan: you answered here today, dark: the well is dry or its First are gone).").defineInRange("waymastSyncRange", 160, 16, 512);
        WAYMARK_EVERY = b.comment("Every this many causeway stones carries a milestone beside the road, an End Rod on its top (0: none).").defineInRange("causewayWaymarkEvery", 5, 0, 64);
        ROAD_SHARE = b.comment("Share of a causeway's stones that still carry a span of the First's paved road (0: none).").defineInRange("causewayRoadShare", 0.8, 0.0, 1.0);
        ROAD_OVERHANG = b.comment("Most blocks a broken span reaches out over the void past its stone's edge.").defineInRange("causewayRoadOverhang", 4, 0, 6);
        TOTEM_GROWS = b.comment("Whether each ask answered at a well sets a block on its totem (the First build it up for the answers).").define("totemGrowsOnAnswer", true);
        TOTEM_ROLLS = b.comment("Extra reward rolls of an answered ask at a well whose totem stands at full height.").defineInRange("totemBonusRolls", 1, 0, 8);
        b.pop();
    }

    private static <T> T get(ModConfigSpec.ConfigValue<T> v, T fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static boolean waymast() { return get(MAST_ON, true); }
    public static int waymastHeight() { return Math.min(16, get(MAST, 14)); }
    public static int waymastHeightOld() { return Math.min(16, get(MAST_OLD, 16)); }
    public static int waymastHeightBorder() { return Math.min(16, get(MAST_BORDER, 8)); }
    public static int waymastOffset() { return get(MAST_OFFSET, 10); }
    public static int waymastSyncRange() { return get(SYNC_RANGE, 160); }
    public static int causewayWaymarkEvery() { return get(WAYMARK_EVERY, 5); }
    public static double causewayRoadShare() { return get(ROAD_SHARE, 0.8); }
    public static int causewayRoadOverhang() { return get(ROAD_OVERHANG, 4); }
    public static boolean totemGrowsOnAnswer() { return get(TOTEM_GROWS, true); }
    public static int totemBonusRolls() { return get(TOTEM_ROLLS, 1); }
}
