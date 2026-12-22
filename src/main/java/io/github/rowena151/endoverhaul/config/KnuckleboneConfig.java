package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** The Knucklebone (docs/21, the Bone Shoals). In {@link EndOverhaulConfig}'s STARTUP spec under {@code knucklebone}. */
public final class KnuckleboneConfig {
    private KnuckleboneConfig() {}

    private static ModConfigSpec.DoubleValue HEALTH, SPEED, DAMAGE, CHANCE, BLOCK_CHANCE, SHUT_DAMAGE;
    private static ModConfigSpec.IntValue XP, INTERVAL, MOST, SPAWN_NEAR, SPAWN_FAR, SHY, SHUT, ROUSE, ANGER, HOARD;

    /** Defines the section; called while the STARTUP spec is built. */
    static void define(ModConfigSpec.Builder b) {
        b.comment("The Knucklebone: a crab of the Bone Shoals that wears a loose bone of the fallen dragon, and hides in it.").push("knucklebone");
        INTERVAL = b.comment("Ticks between tries to bring one out near a player among a fallen dragon's bones (0: never).").defineInRange("spawnInterval", 600, 0, 1728000);
        CHANCE = b.comment("Chance such a try has of doing so.").defineInRange("spawnChance", 0.7, 0.0, 1.0);
        MOST = b.comment("Most of them about one skeleton at a time, of those in loaded chunks.").defineInRange("spawnCap", 7, 0, 256);
        SPAWN_NEAR = b.comment("Nearest to a player one turns up, blocks.").defineInRange("spawnNear", 14, 1, 128);
        SPAWN_FAR = b.comment("Farthest.").defineInRange("spawnFar", 48, 1, 128);
        BLOCK_CHANCE = b.comment("Share of them that turn up in a Bone Block rather than a knuckle of the dragon.").defineInRange("boneBlockShare", 0.2, 0.0, 1.0);
        HEALTH = b.comment("Health.").defineInRange("health", 14.0, 1.0, 1024.0);
        SPEED = b.comment("Movement speed.").defineInRange("movementSpeed", 0.2, 0.0, 2.0);
        DAMAGE = b.comment("Attack damage of its pinch (mobCombat.knucklebonePinch scales it).").defineInRange("attackDamage", 3.0, 0.0, 200.0);
        XP = b.comment("Experience it drops.").defineInRange("xp", 2, 0, 1000);
        SHY = b.comment("Blocks within which a player who does not sneak makes it hide (0: none).").defineInRange("shyRange", 6, 0, 32);
        SHUT = b.comment("Ticks it stays shut in its house once nothing frightens it any more.").defineInRange("shutTicks", 70, 1, 12000);
        SHUT_DAMAGE = b.comment("Share of a blow's damage that reaches it while it is shut in.").defineInRange("shutDamage", 0.15, 0.0, 1.0);
        ROUSE = b.comment("Blocks round one that is hurt within which the others come for whoever did it (0: none do).").defineInRange("rouseRange", 14, 0, 64);
        ANGER = b.comment("Ticks they stay angry.").defineInRange("angerTicks", 300, 1, 12000);
        HOARD = b.comment("Ticks after moving house before it has hoarded enough to move again.").defineInRange("hoardTicks", 24000, 0, 1728000);
        b.pop();
    }

    private static <T> T get(ModConfigSpec.ConfigValue<T> v, T fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static int spawnInterval() { return get(INTERVAL, 600); }
    public static double spawnChance() { return get(CHANCE, 0.7); }
    public static int spawnCap() { return get(MOST, 7); }
    public static int spawnNear() { return get(SPAWN_NEAR, 14); }
    public static int spawnFar() { return Math.max(spawnNear(), get(SPAWN_FAR, 48)); }
    public static double boneBlockShare() { return get(BLOCK_CHANCE, 0.2); }
    public static double health() { return get(HEALTH, 14.0); }
    public static double movementSpeed() { return get(SPEED, 0.2); }
    public static double attackDamage() { return get(DAMAGE, 3.0); }
    public static int xp() { return get(XP, 2); }
    public static int shyRange() { return get(SHY, 6); }
    public static int shutTicks() { return get(SHUT, 70); }
    public static double shutDamage() { return get(SHUT_DAMAGE, 0.15); }
    public static int rouseRange() { return get(ROUSE, 14); }
    public static int angerTicks() { return get(ANGER, 300); }
    public static int hoardTicks() { return get(HOARD, 24000); }
}
