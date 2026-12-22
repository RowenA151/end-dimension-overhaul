package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * What the End's creatures are good for, at home and taken somewhere else (Rowen 2026-12-22: "maybe worth taking out of that
 * biome and introducing into a different environment"). STARTUP, under {@code mobUses}.
 */
public final class MobUsesConfig {
    private MobUsesConfig() {}

    private static ModConfigSpec.IntValue ORE_RANGE, ORE_DEPTH, ORE_WALK, ORE_POINT, DON_TICKS;
    private static ModConfigSpec.DoubleValue MOTH_CROP, FROG_XP;
    private static ModConfigSpec.BooleanValue KEEP_LED, FROG_PESTS, FISHER, DON, ANYWHERE_FORAGE;

    static void define(ModConfigSpec.Builder b) {
        b.comment("What creatures do for a player who takes them along: ore-finding Shardmoles, moths in a crop field, fish in a bucket.").push("mobUses");
        KEEP_LED = b.comment("Whether a creature of the mod that a player has put on a lead, or that has ridden in a boat or minecart, is kept from then on",
                "(false: it despawns like a wild one once it is let go).").define("keepLed", true);
        ORE_RANGE = b.comment("Blocks to each side a Shardmole fed an Amethyst Shard feels for buried ore (0: it takes no shards).").defineInRange("shardmoleOreRange", 10, 0, 24);
        ORE_DEPTH = b.comment("Blocks below it feels (never above: it can only show what lies under it).").defineInRange("shardmoleOreDepth", 12, 1, 32);
        ORE_WALK = b.comment("Most ticks it takes to get to the ore before it gives up and spits the shard out.").defineInRange("shardmoleOreWalkTicks", 300, 20, 6000);
        ORE_POINT = b.comment("Ticks it stays dug in over the ore, throwing up bits of it.").defineInRange("shardmoleOrePointTicks", 400, 20, 12000);
        ANYWHERE_FORAGE = b.comment("Whether a fed Scutter also finds things in soil, sand, gravel and Nether ground (loot tables gameplay/scutter_forage_*).")
                .define("scutterForagesAnywhere", true);
        MOTH_CROP = b.comment("Chance a crop a Chorus Moth rests on by night grows a step (0: moths leave crops alone).").defineInRange("mothCropChance", 0.6, 0.0, 1.0);
        FROG_PESTS = b.comment("Whether Tear Frogs also eat Silverfish and the smallest Magma Cubes; a Magma Cube leaves a Void Froglight in the frog's colour.")
                .define("tearFrogEatsPests", true);
        FROG_XP = b.comment("Experience a Silverfish eaten by a Tear Frog leaves, on average.").defineInRange("tearFrogSilverfishXp", 1.0, 0.0, 100.0);
        FISHER = b.comment("Whether a Reedlance someone keeps leaves the fish it catches instead of swallowing it.").define("keptReedlanceShares", true);
        DON = b.comment("Whether a Shellless Shulker given a Shulker Shell turns back into a Shulker.").define("shelllessTakesShell", true);
        DON_TICKS = b.comment("Ticks it takes to.").defineInRange("shelllessDonTicks", 40, 1, 1200);
        b.pop();
    }

    private static <T> T get(ModConfigSpec.ConfigValue<T> v, T fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static boolean keepLed() { return get(KEEP_LED, true); }
    public static int oreRange() { return get(ORE_RANGE, 10); }
    public static int oreDepth() { return get(ORE_DEPTH, 12); }
    public static int oreWalkTicks() { return get(ORE_WALK, 300); }
    public static int orePointTicks() { return get(ORE_POINT, 400); }
    public static boolean foragesAnywhere() { return get(ANYWHERE_FORAGE, true); }
    public static double mothCropChance() { return get(MOTH_CROP, 0.6); }
    public static boolean frogPests() { return get(FROG_PESTS, true); }
    public static double frogXp() { return get(FROG_XP, 1.0); }
    public static boolean fisher() { return get(FISHER, true); }
    public static boolean takesShell() { return get(DON, true); }
    public static int donTicks() { return get(DON_TICKS, 40); }
}
