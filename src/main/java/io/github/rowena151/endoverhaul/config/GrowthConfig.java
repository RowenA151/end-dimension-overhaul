package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * What makes the growing biomes move (2026-12-22, Rowen: "alive"): blossom falling from the Grove's crowns, light drifting
 * through the Void Kelp Forest, plants that stir as something brushes through them. Client numbers, except {@code stir*}
 * and {@code bounceSpores} (the server sends those). In {@link EndOverhaulConfig}'s spec under {@code growth}; its own
 * class so the big config file only gains a line.
 */
public final class GrowthConfig {
    private GrowthConfig() {}

    private static ModConfigSpec.IntValue KELP_RANGE, STIR_MOTES, STIR_COOLDOWN, BOUNCE;
    private static ModConfigSpec.DoubleValue PETAL_BLOOM, PETAL_PLAIN, PETAL_DEAD, KELP_MOTES, POD_MOTE, CAP_SPORE, STIR, STIR_SPEED, STIR_SOUND;

    static void define(ModConfigSpec.Builder b) {
        b.comment("Movement in the growing biomes (2026-12-22): falling blossom, drifting light, plants that stir when brushed.").push("growth");
        PETAL_BLOOM = b.comment("Chance each time the game animates a blooming Chorus Frond with air under it that a petal falls.").defineInRange("petalBloomChance", 0.8, 0.0, 1.0);
        PETAL_PLAIN = b.comment("The same for a frond not in bloom.").defineInRange("petalChance", 0.2, 0.0, 1.0);
        PETAL_DEAD = b.comment("The same for any frond of a withered (Unstable) crown: a dying grove sheds.").defineInRange("petalWitheredChance", 0.25, 0.0, 1.0);
        KELP_MOTES = b.comment("Motes of light that Void Tendrils and Tendril Mats round you let go a tick (fewer where there are few: blockAir.voidTendrils).").defineInRange("kelpMotes", 2.5, 0.0, 20.0);
        KELP_RANGE = b.comment("Blocks round you within which they do.").defineInRange("kelpMoteRange", 24, 4, 40);
        POD_MOTE = b.comment("Chance each time the game animates a tendril with pods that it lets a mote go.").defineInRange("podMoteChance", 0.05, 0.0, 1.0);
        CAP_SPORE = b.comment("Chance each time the game animates a lit Duskcap cap with air under it that a spore falls.").defineInRange("capSporeChance", 0.08, 0.0, 1.0);
        STIR = b.comment("Chance a tick that a tendril or Driftvine stirs (light and a rustle) while something moves through it.").defineInRange("stirChance", 0.25, 0.0, 1.0);
        STIR_SPEED = b.comment("Least speed (blocks a tick) that stirs a plant.").defineInRange("stirSpeed", 0.04, 0.0, 4.0);
        STIR_COOLDOWN = b.comment("Ticks after one creature stirs a plant before it can stir any again.").defineInRange("stirCooldown", 30, 0, 1200);
        STIR_MOTES = b.comment("Motes shaken loose when a plant stirs.").defineInRange("stirMotes", 3, 0, 32);
        STIR_SOUND = b.comment("Share of the stirs you hear.").defineInRange("stirSoundShare", 0.4, 0.0, 1.0);
        BOUNCE = b.comment("Spores thrown up from a lit Duskcap cap for each block something fell onto it (at most ten blocks' worth).").defineInRange("bounceSpores", 4, 0, 32);
        b.pop();
    }

    private static <T> T get(ModConfigSpec.ConfigValue<T> v, T fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static double petalBloom() { return get(PETAL_BLOOM, 0.8); }
    public static double petalPlain() { return get(PETAL_PLAIN, 0.2); }
    public static double petalWithered() { return get(PETAL_DEAD, 0.25); }
    public static double kelpMotes() { return get(KELP_MOTES, 2.5); }
    public static int kelpRange() { return get(KELP_RANGE, 24); }
    public static double podMote() { return get(POD_MOTE, 0.05); }
    public static double capSpore() { return get(CAP_SPORE, 0.08); }
    public static double stirChance() { return get(STIR, 0.25); }
    public static double stirSpeed() { return get(STIR_SPEED, 0.04); }
    public static int stirCooldown() { return get(STIR_COOLDOWN, 30); }
    public static int stirMotes() { return get(STIR_MOTES, 3); }
    public static double stirSound() { return get(STIR_SOUND, 0.4); }
    public static int bounceSpores() { return get(BOUNCE, 4); }
}
