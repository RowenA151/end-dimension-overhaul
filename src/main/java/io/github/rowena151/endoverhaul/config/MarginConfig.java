package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The First Margin's Waymast, causeway road and totem favour (Dec 21), and the land round its wells (Dec 23). In {@link EndOverhaulConfig}'s STARTUP spec
 * under {@code margin} (world gen reads the mast and waymarks); kept in its own class so the big config file only gains a line.
 */
public final class MarginConfig {
    private MarginConfig() {}

    private static ModConfigSpec.IntValue MAST, MAST_OLD, MAST_BORDER, MAST_OFFSET, WAYMARK_EVERY, ROAD_OVERHANG, PYLONS, ARCH, TOTEM_ROLLS, SYNC_RANGE, ISLAND, RIPPLE_RINGS;
    private static ModConfigSpec.DoubleValue ROAD_SHARE, ISLAND_PEAK, ISLAND_BAYS, RIPPLE_FROM, RIPPLE_WAVE, RIPPLE_HEIGHT, CHORUS_GAP, CHORUS_SHARE, PREY;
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
        ROAD_OVERHANG = b.comment("Most blocks a broken span reaches out over the void past its stone's edge.").defineInRange("causewayRoadOverhang", 7, 0, 10);
        ARCH = b.comment("Blocks the foot of a broken arch is deep where it springs from its stone (0: none).").defineInRange("causewayArchDepth", 5, 0, 10);
        PYLONS = b.comment("Height of the shafts of the two pylons by the road on each stone (0: none).").defineInRange("causewayPylonHeight", 6, 0, 12);
        TOTEM_GROWS = b.comment("Whether each ask answered at a well sets a block on its totem (the First build it up for the answers).").define("totemGrowsOnAnswer", true);
        TOTEM_ROLLS = b.comment("Extra reward rolls of an answered ask at a well whose totem stands at full height.").defineInRange("totemBonusRolls", 1, 0, 8);
        ISLAND = b.comment("Radius of the island every standing well has under it, blocks, before its ragged edge (0: none, a well over the void stands on a small islet).",
                "Dec 23: most wells stood alone on a disc 24 blocks across.").defineInRange("wellIslandRadius", 46, 0, 96);
        ISLAND_BAYS = b.comment("How far bays and capes reach into and out of that island's shore, share of its radius.").defineInRange("wellIslandBays", 0.2, 0.0, 0.4);
        ISLAND_PEAK = b.comment("How high that island's middle stands, in the island field's units (80: a full plateau).").defineInRange("wellIslandPeak", 66.0, 20.0, 80.0);
        RIPPLE_RINGS = b.comment("Low rings in the ground round a well, one outside the other, where its beat has run out through the End Stone (0: none).").defineInRange("rippleRings", 3, 0, 8);
        RIPPLE_FROM = b.comment("Blocks from the Heart to the first ring.").defineInRange("rippleFrom", 18.0, 16.0, 64.0);
        RIPPLE_WAVE = b.comment("Blocks from one ring to the next.").defineInRange("rippleWave", 7.0, 4.0, 24.0);
        RIPPLE_HEIGHT = b.comment("Height of the first ring, blocks; they get lower outward.").defineInRange("rippleHeight", 2.0, 0.5, 4.0);
        CHORUS_GAP = b.comment("Wild chorus has sprung up along the crest of the second ring, where the beat lets its spores fall: blocks along it from one place to the next.").defineInRange("ringChorusGap", 7.0, 3.0, 32.0);
        CHORUS_SHARE = b.comment("Share of those places where a plant still stands (0: none).").defineInRange("ringChorusShare", 0.65, 0.0, 1.0);
        PREY = b.comment("Chorus Moths and Scutters also live in the Margin, at this share of their spawn chance at home (0: none).").defineInRange("preyShare", 0.6, 0.0, 1.0);
        b.pop();
    }

    private static <T> T get(ModConfigSpec.ConfigValue<T> v, T fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static int wellIslandRadius() { return get(ISLAND, 46); }
    public static double wellIslandBays() { return get(ISLAND_BAYS, 0.2); }
    public static double wellIslandPeak() { return get(ISLAND_PEAK, 66.0); }
    public static io.github.rowena151.endoverhaul.terrain.WellRipples.Settings ripples() {
        return new io.github.rowena151.endoverhaul.terrain.WellRipples.Settings(get(RIPPLE_FROM, 18.0), get(RIPPLE_WAVE, 7.0), get(RIPPLE_RINGS, 3), get(RIPPLE_HEIGHT, 2.0));
    }
    public static double ringChorusGap() { return get(CHORUS_GAP, 7.0); }
    public static double ringChorusShare() { return get(CHORUS_SHARE, 0.65); }
    public static double preyShare() { return get(PREY, 0.6); }
    public static boolean waymast() { return get(MAST_ON, true); }
    public static int waymastHeight() { return Math.min(16, get(MAST, 14)); }
    public static int waymastHeightOld() { return Math.min(16, get(MAST_OLD, 16)); }
    public static int waymastHeightBorder() { return Math.min(16, get(MAST_BORDER, 8)); }
    public static int waymastOffset() { return get(MAST_OFFSET, 10); }
    public static int waymastSyncRange() { return get(SYNC_RANGE, 160); }
    public static int causewayWaymarkEvery() { return get(WAYMARK_EVERY, 5); }
    public static double causewayRoadShare() { return get(ROAD_SHARE, 0.8); }
    public static int causewayRoadOverhang() { return get(ROAD_OVERHANG, 7); }
    public static int causewayArchDepth() { return get(ARCH, 5); }
    public static int causewayPylonHeight() { return get(PYLONS, 6); }
    public static boolean totemGrowsOnAnswer() { return get(TOTEM_GROWS, true); }
    public static int totemBonusRolls() { return get(TOTEM_ROLLS, 1); }
}
