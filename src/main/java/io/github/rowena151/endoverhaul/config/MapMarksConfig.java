package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Portals on map mods (Rowen, 2026-12-22: "the portals need their own icons"): Map Atlases and Antique Atlas mark each
 * portal a player has seen. In {@link EndOverhaulConfig}'s STARTUP spec under {@code mapMarks}; does nothing without
 * either mod (compat/maps).
 */
public final class MapMarksConfig {
    private MapMarksConfig() {}

    private static ModConfigSpec.BooleanValue ENABLED;
    private static ModConfigSpec.IntValue SIGHT_RANGE, CLOSE_RANGE, SCAN_TICKS;

    /** Defines the section; called while the STARTUP spec is built. */
    static void define(ModConfigSpec.Builder b) {
        b.comment("Portal icons in Map Atlases (on the maps of the atlas a player carries) and Antique Atlas (through Surveyor).",
                "A portal is marked once a player sees it, and its icon goes when it is found gone.").push("mapMarks");
        ENABLED = b.comment("Whether portals are marked at all. Off, icons already on a map stay there.").define("enabled", true);
        SIGHT_RANGE = b.comment("How far off, in blocks, a portal in plain sight is marked.").defineInRange("sightRange", 24, 1, 64);
        CLOSE_RANGE = b.comment("Within this many blocks a portal is marked even when something stands in the way.").defineInRange("closeRange", 4, 0, 64);
        SCAN_TICKS = b.comment("Ticks between looks for portals round each player.").defineInRange("scanTicks", 20, 1, 1200);
        b.pop();
    }

    private static <T> T get(ModConfigSpec.ConfigValue<T> v, T fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static boolean enabled() { return get(ENABLED, true); }
    public static int sightRange() { return get(SIGHT_RANGE, 24); }
    public static int closeRange() { return get(CLOSE_RANGE, 4); }
    public static int scanTicks() { return get(SCAN_TICKS, 20); }
}
