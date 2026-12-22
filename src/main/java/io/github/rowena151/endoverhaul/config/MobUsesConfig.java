package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * What the End's creatures are good for, at home and taken somewhere else (Rowen 2026-12-22: "maybe worth taking out of that
 * biome and introducing into a different environment"). STARTUP, under {@code mobUses}.
 */
public final class MobUsesConfig {
    private MobUsesConfig() {}

    private static ModConfigSpec.IntValue TUNED_WATCH, TUNED_GLOW, TUNED_REST, TUNED_HOME, SHADOW_GUARD, LITH_BRUSH, LITH_BREATH, ORE_RANGE, ORE_DEPTH, ORE_WALK, ORE_POINT, ORE_STANCE, DON_TICKS, WEB_TICKS, KEPT_PATCH, MOTH_REST, ORE_VEIN, TUNED_CALL;
    private static ModConfigSpec.DoubleValue MOTH_CROP, FROG_XP, WISP_BUCKET, LITH_CLEAR, LED_SPEED;
    private static ModConfigSpec.BooleanValue KEEP_LED, SHADOW_BOTTLE, LITH_GROWN, LITH_ICE, FROG_PESTS, FISHER, DON, ANYWHERE_FORAGE, LEAD_FISH;

    static void define(ModConfigSpec.Builder b) {
        b.comment("What creatures do for a player who takes them along: ore-finding Shardmoles, moths in a crop field, fish in a bucket.").push("mobUses");
        KEEP_LED = b.comment("Whether a creature of the mod that a player has put on a lead, or that has ridden in a boat or minecart, is kept from then on",
                "(false: it despawns like a wild one once it is let go).").define("keepLed", true);
        ORE_RANGE = b.comment("Blocks to each side a Shardmole fed an Amethyst Shard feels for buried ore (0: it takes no shards).").defineInRange("shardmoleOreRange", 10, 0, 24);
        ORE_DEPTH = b.comment("Blocks below it feels (never above: it can only show what lies under it).").defineInRange("shardmoleOreDepth", 12, 1, 32);
        ORE_WALK = b.comment("Most ticks it takes to get to the ore before it gives up and spits the shard out.").defineInRange("shardmoleOreWalkTicks", 300, 20, 6000);
        ORE_STANCE = b.comment("Ticks it stands over the ore pointing at it, before it digs in.").defineInRange("shardmoleOreStanceTicks", 50, 0, 1200);
        ORE_POINT = b.comment("Ticks it stays dug in over the ore, throwing up bits of it.").defineInRange("shardmoleOrePointTicks", 400, 20, 12000);
        ANYWHERE_FORAGE = b.comment("Whether a fed Scutter also finds things in soil, sand, gravel and Nether ground (loot tables gameplay/scutter_forage_*).")
                .define("scutterForagesAnywhere", true);
        ORE_VEIN = b.comment("Blocks between ores of a kind that a Shardmole takes for one vein, shown once.").defineInRange("shardmoleOreVein", 4, 0, 16);
        MOTH_REST = b.comment("Ticks a Chorus Moth stays on a crop it tends before it goes on to the next.").defineInRange("mothCropRest", 80, 20, 24000);
        MOTH_CROP = b.comment("Chance a crop a Chorus Moth rests on by night grows a step (0: moths leave crops alone).").defineInRange("mothCropChance", 0.6, 0.0, 1.0);
        FROG_PESTS = b.comment("Whether Tear Frogs also eat Silverfish and the smallest Magma Cubes; a Magma Cube leaves a Void Froglight in the frog's colour.")
                .define("tearFrogEatsPests", true);
        FROG_XP = b.comment("Experience a Silverfish eaten by a Tear Frog leaves, on average.").defineInRange("tearFrogSilverfishXp", 1.0, 0.0, 100.0);
        FISHER = b.comment("Whether a Reedlance someone keeps leaves the fish it catches instead of swallowing it.").define("keptReedlanceShares", true);
        DON = b.comment("Whether a Shellless Shulker given a Shulker Shell turns back into a Shulker.").define("shelllessTakesShell", true);
        DON_TICKS = b.comment("Ticks it takes to.").defineInRange("shelllessDonTicks", 34, 1, 1200);
        WEB_TICKS = b.comment("Ticks before a Seam Crawler has web to give again, after Shears took a Cobweb off it as it lay sprawled (0: it never gives any).").defineInRange("crawlerWebTicks", 6000, 0, 1728000);
        WISP_BUCKET = b.comment("Size of the largest Deepwisp that fits in a Water Bucket (they are 0.8 and up; 0: none does).").defineInRange("deepwispBucketSize", 1.1, 0.0, 16.0);
        LEAD_FISH = b.comment("Whether a skyfish takes a lead; let go, it makes its patch of air there.").define("skyfishTakeLeads", true);
        LED_SPEED = b.comment("Most blocks a tick a led skyfish flies to keep up.").defineInRange("skyfishLedSpeed", 0.9, 0.05, 3.0);
        KEPT_PATCH = b.comment("Radius in blocks of the patch of air a skyfish keeps to where you let it go.").defineInRange("skyfishKeptPatch", 12, 3, 64);
        TUNED_WATCH = b.comment("Blocks within which a tuned Chime Crawler (one given an Amethyst Shard while it is hushed) rings when it sees a monster (0: none can be tuned).").defineInRange("tunedChimeWatch", 16, 0, 48);
        TUNED_GLOW = b.comment("Ticks the monsters it sees glow when it rings.").defineInRange("tunedChimeGlowTicks", 80, 0, 1200);
        TUNED_REST = b.comment("Ticks between two rings.").defineInRange("tunedChimeRest", 200, 20, 12000);
        TUNED_CALL = b.comment("Blocks at which a tuned Chime Crawler hears amethyst a player rings and comes to it (0: it never comes).").defineInRange("tunedChimeCall", 32, 0, 64);
        TUNED_HOME = b.comment("Blocks round the place it was tuned, let off a lead or last called to that it keeps to.").defineInRange("tunedChimeHome", 10, 2, 64);
        SHADOW_BOTTLE = b.comment("Whether a Wyrm Shadow that swoops at somebody holding a Glass Bottle goes into it, as a Potion of Invisibility.").define("shadowBottling", true);
        SHADOW_GUARD = b.comment("Blocks within which the shadow of a tended Wyrm goes for a monster that hunts a player (0: tended Wyrms' shadows are like any other).").defineInRange("tendedShadowGuard", 24, 0, 64);
        LITH_GROWN = b.comment("Whether Dragon's Breath poured on a Lith Mooring grows a Lith between it and the nearest free Mooring, in any dimension.").define("mooringsGrowLiths", true);
        LITH_BREATH = b.comment("Ticks of growing a bottle of Dragon's Breath saves a small Lith (it takes 24000).").defineInRange("lithBreathGrowth", 6000, 0, 24000);
        LITH_CLEAR = b.comment("Blocks a Lith's back is over a shore that is right at the water, so the water doesn't wash over it.").defineInRange("lithFreeboard", 0.4, 0.0, 1.0);
        LITH_ICE = b.comment("Whether a Lith breaks the ice that forms on water in its way (only while the mobGriefing game rule is on).").define("lithBreaksIce", true);
        LITH_BRUSH = b.comment("Ticks before a Lith has something to brush off again (0: never anything).").defineInRange("lithBrushTicks", 24000, 0, 1728000);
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
    public static int oreStanceTicks() { return get(ORE_STANCE, 50); }
    public static int orePointTicks() { return get(ORE_POINT, 400); }
    public static boolean foragesAnywhere() { return get(ANYWHERE_FORAGE, true); }
    public static int mothCropRest() { return get(MOTH_REST, 80); }
    public static double mothCropChance() { return get(MOTH_CROP, 0.6); }
    public static boolean frogPests() { return get(FROG_PESTS, true); }
    public static double frogXp() { return get(FROG_XP, 1.0); }
    public static boolean fisher() { return get(FISHER, true); }
    public static boolean takesShell() { return get(DON, true); }
    public static int crawlerWebTicks() { return get(WEB_TICKS, 6000); }
    public static double wispBucketSize() { return get(WISP_BUCKET, 1.1); }
    public static boolean leadFish() { return get(LEAD_FISH, true); }
    public static double ledSpeed() { return get(LED_SPEED, 0.9); }
    public static int keptPatch() { return get(KEPT_PATCH, 12); }
    public static int tunedWatch() { return get(TUNED_WATCH, 16); }
    public static int tunedGlowTicks() { return get(TUNED_GLOW, 80); }
    public static int tunedRest() { return get(TUNED_REST, 200); }
    public static int tunedCall() { return get(TUNED_CALL, 32); }
    public static int tunedHome() { return get(TUNED_HOME, 10); }
    public static boolean shadowBottling() { return get(SHADOW_BOTTLE, true); }
    public static int shadowGuard() { return get(SHADOW_GUARD, 24); }
    public static boolean mooringsGrowLiths() { return get(LITH_GROWN, true); }
    public static int lithBreathGrowth() { return get(LITH_BREATH, 6000); }
    public static double lithFreeboard() { return get(LITH_CLEAR, 0.4); }
    public static int oreVein() { return get(ORE_VEIN, 4); }
    public static boolean lithBreaksIce() { return get(LITH_ICE, true); }
    public static int lithBrushTicks() { return get(LITH_BRUSH, 24000); }
    public static int donTicks() { return get(DON_TICKS, 34); }
}
