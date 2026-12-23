package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** {@link io.github.rowena151.endoverhaul.entity.IdleSpawns}: spawn tries that could never make anything. In {@link EndOverhaulConfig}'s spec under {@code idleSpawns}. */
public final class IdleSpawnConfig {
    private IdleSpawnConfig() {}

    private static ModConfigSpec.IntValue LOOK;

    static void define(ModConfigSpec.Builder b) {
        b.push("idleSpawns");
        LOOK = b.comment("No biome or structure of the End has bats, squid, fish or axolotls of vanilla's kinds to spawn, yet the game tries for each of them in every chunk near you, every tick.",
                        "It now tries only once in this many ticks, in case another mod adds some; once one does, it tries every tick again. 1: always every tick, as in vanilla.")
                .defineInRange("lookEvery", 20, 1, 1200);
        b.pop();
    }

    public static int lookEvery() {
        try {
            return LOOK == null ? 20 : LOOK.get();
        } catch (IllegalStateException e) {
            return 20;
        }
    }
}
