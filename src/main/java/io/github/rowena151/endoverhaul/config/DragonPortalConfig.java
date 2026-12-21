package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The arrival room's gate to the dragon (change plan 2026-12-20, Rowen: "locked until the player gets a key from one of the
 * offshoot dungeons, so players learn the mechanics first"). In {@link EndOverhaulConfig}'s STARTUP spec under
 * {@code dragonPortal} (world gen reads it to show the seal); kept in its own class so the big config file only gains a line.
 */
public final class DragonPortalConfig {
    private DragonPortalConfig() {}

    private static ModConfigSpec.BooleanValue LOCK;
    /** Game tests: null follows the config. */
    public static Boolean lockOverride;

    /** Defines the section; called while the STARTUP spec is built. */
    static void define(ModConfigSpec.Builder b) {
        b.comment("The satellite arrival room's Rift Gate half to the dragon's Eyrie. With the lock on it stays sealed (and shows chains)",
                "until a player uses an item tagged #endoverhaul:dragon_portal_keys on it; a Trial Key or the dragon's death also opens it.",
                "The main stronghold's End portal still drops players straight into the fight. New worlds show the seal; the lock itself is read live.")
                .push("dragonPortal");
        LOCK = b.comment("Whether the arrival room's gate to the dragon starts sealed.").define("lock", true);
        b.pop();
    }

    private static <T> T get(ModConfigSpec.ConfigValue<T> v, T fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static boolean lock() {
        return lockOverride != null ? lockOverride : get(LOCK, true);
    }
}
