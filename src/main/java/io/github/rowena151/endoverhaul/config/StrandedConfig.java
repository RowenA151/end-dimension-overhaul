package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** {@link io.github.rowena151.endoverhaul.entity.StrandedEntities}: wild creatures whose land has unloaded. In {@link EndOverhaulConfig}'s spec under {@code strandedCreatures}. */
public final class StrandedConfig {
    private StrandedConfig() {}

    private static ModConfigSpec.IntValue EVERY;

    static void define(ModConfigSpec.Builder b) {
        b.push("strandedCreatures");
        EVERY = b.comment("Wild Wyrms, Grazers, Onlookers that gathered no XP and the like are never saved, and the game keeps what it won't save in memory when its land unloads.",
                        "Every this many ticks those in the End that were already left behind the last time are let go. 0: never.")
                .defineInRange("sweepEvery", 1200, 0, 72000);
        b.pop();
    }

    public static int sweepEvery() {
        try {
            return EVERY == null ? 1200 : EVERY.get();
        } catch (IllegalStateException e) {
            return 1200;
        }
    }
}
