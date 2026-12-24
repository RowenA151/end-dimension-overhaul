package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * How creatures come back to their nests (Rowen 2026-12-23: they keep coming back, until a player destroys what brings
 * them back). In {@link EndOverhaulConfig}'s STARTUP spec under {@code homes}.
 */
public final class HomesConfig {
    private HomesConfig() {}

    /** Ticks between two random ticks of one block at vanilla's randomTickSpeed (3 of a section's 4,096 blocks a tick). */
    private static final double RANDOM_TICK = 4096 / 3.0;

    private static ModConfigSpec.IntValue MOTH_RETURN, MOTH_HATCH, SAC_EGG, STRETCH, ISLAND, NEST, TREE, REACH, ANGER, BEAT_LIVING, BEAT_WAITING, BEAT_NEAR, SEEN_RANGE, SEEN_FOR;
    private static ModConfigSpec.DoubleValue VEIL_DAYS, ELDER_DAYS, BONES, SEEN_ANGLE;

    static void define(ModConfigSpec.Builder b) {
        b.comment("Nests and what brings their creatures back. A wild nest makes up its losses slowly; one a player set down never does by itself.").push("homes");
        MOTH_RETURN = b.comment("Ticks a Lantern Hollow's roost takes to make up for one moth that was killed or taken away (one in-game day). Moths that only strayed are back sooner (roostRestockTicks).")
                .defineInRange("mothReturnTicks", 24000, 20, 10000000);
        MOTH_HATCH = b.comment("Average ticks between hatchings in a roost with 2 or more moths and a chorus flower near, wild or not.").defineInRange("mothHatchTicks", 24000, 20, 10000000);
        SAC_EGG = b.comment("Average ticks a wild Crawler Sac takes to grow back one egg.").defineInRange("sacEggTicks", 24000, 1400, 10000000);
        VEIL_DAYS = b.comment("In-game days after a Veilwing (both, of a pair) is killed until another takes its nest, while the nest's Brood Heart is whole. Ragwings: wildDragons.returnDays.").defineInRange("veilwingReturnDays", 20.0, 0.0, 10000.0);
        ELDER_DAYS = b.comment("The same for an Elder Wyrm that was killed or tamed.").defineInRange("elderWyrmReturnDays", 20.0, 0.0, 10000.0);
        STRETCH = b.comment("Side of the stretch of sky one Veilwing (or pair) lives in, blocks.").defineInRange("veilwingStretch", 1024, 256, 16384);
        ISLAND = b.comment("Smallest radius of an island a Veilwing nests on.").defineInRange("veilwingIsland", 8, 6, 19);
        NEST = b.comment("Radius of a Veilwing's nest, to the middle of its rim.").defineInRange("veilwingNest", 6, 6, 12);
        BONES = b.comment("Share of a Veilwing nest's boughs that are bones.").defineInRange("veilwingNestBones", 0.45, 0.0, 1.0);
        TREE = b.comment("How far round a player an old domain's Elder Wyrm looks for a large chorus tree to nest in.").defineInRange("elderTreeRange", 64, 8, 128);
        REACH = b.comment("How far from an empty nest's middle a Brood Heart may be set and still bring it to life.").defineInRange("heartReach", 8, 1, 32);
        ANGER = b.comment("Ticks a nest's owner goes after whoever broke or took its Brood Heart.").defineInRange("heartAngerTicks", 1200, 0, 72000);
        BEAT_LIVING = b.comment("Ticks between a Brood Heart's beats while its owner lives.").defineInRange("beatLiving", 80, 12, 1200);
        BEAT_WAITING = b.comment("Ticks between its beats right after its owner died...").defineInRange("beatWaiting", 120, 12, 1200);
        BEAT_NEAR = b.comment("...and just before the next one comes.").defineInRange("beatNear", 16, 12, 1200);
        SEEN_RANGE = b.comment("A creature of the deep that a player looks at from within this many blocks is not taken away by chance (0: it may be, as vanilla's).").defineInRange("seenRange", 112, 0, 256);
        SEEN_ANGLE = b.comment("How far from the middle of their view it may be and still count as looked at, degrees.").defineInRange("seenAngle", 60.0, 0.0, 180.0);
        SEEN_FOR = b.comment("Ticks for which it stays after they looked away, so that it is still there when they look back.").defineInRange("seenFor", 600, 0, 24000);
        b.pop();
    }

    private static int get(ModConfigSpec.IntValue v, int fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    private static double get(ModConfigSpec.DoubleValue v, double fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static int seenRange() { return get(SEEN_RANGE, 112); }
    public static int seenFor() { return get(SEEN_FOR, 600); }
    public static double seenAngle() { return get(SEEN_ANGLE, 60.0); }
    public static long veilwingReturnTicks() { return Math.round(get(VEIL_DAYS, 20.0) * 24000); }
    public static long elderReturnTicks() { return Math.round(get(ELDER_DAYS, 20.0) * 24000); }
    public static int veilwingStretch() { return get(STRETCH, 1024); }
    public static int veilwingIsland() { return get(ISLAND, 8); }
    public static int veilwingNest() { return get(NEST, 6); }
    public static double veilwingBones() { return get(BONES, 0.45); }
    public static int elderTreeRange() { return get(TREE, 64); }
    public static int heartReach() { return get(REACH, 8); }
    public static int angerTicks() { return get(ANGER, 1200); }
    public static int beatLiving() { return get(BEAT_LIVING, 80); }
    public static int beatWaiting() { return get(BEAT_WAITING, 120); }
    public static int beatNear() { return get(BEAT_NEAR, 16); }
    public static int mothReturnTicks() { return get(MOTH_RETURN, 24000); }
    public static int mothHatchTicks() { return get(MOTH_HATCH, 24000); }
    /** The chance on each random tick that a wild sac grows back an egg. */
    public static double sacEggChance() { return RANDOM_TICK / get(SAC_EGG, 24000); }
}
