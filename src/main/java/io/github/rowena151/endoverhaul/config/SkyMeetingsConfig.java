package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** How the sky's creatures of different kinds meet (docs/22, "Who meets whom up there"), in {@link EndOverhaulConfig}'s spec under {@code skyMeetings}. */
public final class SkyMeetingsConfig {
    private SkyMeetingsConfig() {}

    private static ModConfigSpec.IntValue SHELTER_RANGE, SHELTER_TICKS, SHELTER_MOST, SHELTER_REST, BOW_RANGE, BOW_TICKS, BOW_REST, MOB_RANGE, MOB_WYRMS, MOB_PASSES, MOB_DRIVEN, SHY, MOB_REST, FOLLOW_RANGE;
    private static ModConfigSpec.DoubleValue BOW_SPEED, MOB_SPEED;

    static void define(ModConfigSpec.Builder b) {
        b.comment("How the sky's creatures of different kinds meet (docs/22).").push("skyMeetings");
        SHELTER_RANGE = b.comment("Frightened Moonfish hide among the tendrils of a giant Puffwisp this near, where no dragon follows them, blocks (0: they never do).").defineInRange("shelterRange", 48, 0, 128);
        SHELTER_TICKS = b.comment("Ticks they stay there after their fright is over.").defineInRange("shelterTicks", 160, 0, 72000);
        SHELTER_MOST = b.comment("Longest they stay there in all, however often they are frightened again, ticks.").defineInRange("shelterMost", 500, 1, 72000);
        SHELTER_REST = b.comment("Ticks before the same school hides again.").defineInRange("shelterRest", 1600, 0, 72000);
        SHY = b.comment("How near a dragon comes to one that hides there before it pulls out, blocks.").defineInRange("shyDistance", 14, 0, 64);
        BOW_RANGE = b.comment("Skyrays come and play before the bow of a Lith that drifts by this near, blocks (0: they never do).").defineInRange("bowRange", 48, 0, 128);
        BOW_TICKS = b.comment("Ticks they keep it up.").defineInRange("bowTicks", 700, 1, 72000);
        BOW_REST = b.comment("Ticks before the same school does it again.").defineInRange("bowRest", 2400, 0, 72000);
        BOW_SPEED = b.comment("Fastest they swim at it, blocks a tick.").defineInRange("bowSpeed", 0.5, 0.05, 3.0);
        MOB_RANGE = b.comment("Wyrms fly at a Veilwing that comes this near a brood rock until it leaves, blocks from its middle (0: they let it be).").defineInRange("mobRange", 44, 0, 128);
        MOB_WYRMS = b.comment("Most Wyrms at one Veilwing.").defineInRange("mobWyrms", 4, 1, 32);
        MOB_PASSES = b.comment("How often they come close past its back before it has had enough and goes.").defineInRange("mobPasses", 10, 1, 1024);
        MOB_DRIVEN = b.comment("How far off it goes then, blocks.").defineInRange("mobDriven", 110, 16, 512);
        MOB_SPEED = b.comment("Their speed meanwhile, blocks a tick (a Veilwing glides at 0.55).").defineInRange("mobSpeed", 0.9, 0.05, 3.0);
        MOB_REST = b.comment("Ticks a Veilwing driven off a brood is left alone.").defineInRange("mobRest", 1200, 0, 72000);
        FOLLOW_RANGE = b.comment("A flock of Onlookers follows a Veilwing or an Elder Wyrm this near with its eyes, unless a player is nearer, blocks (0: never).").defineInRange("eyesRange", 56, 0, 128);
        b.pop();
    }

    private static int i(ModConfigSpec.IntValue v, int d) {
        try {
            return v == null ? d : v.get();
        } catch (IllegalStateException e) {
            return d;
        }
    }

    private static double d(ModConfigSpec.DoubleValue v, double d) {
        try {
            return v == null ? d : v.get();
        } catch (IllegalStateException e) {
            return d;
        }
    }

    public static int shelterRange() { return i(SHELTER_RANGE, 48); }
    public static int shelterTicks() { return i(SHELTER_TICKS, 160); }
    public static int shelterMost() { return i(SHELTER_MOST, 500); }
    public static int shelterRest() { return i(SHELTER_REST, 1600); }
    public static int bowRange() { return i(BOW_RANGE, 48); }
    public static int bowTicks() { return i(BOW_TICKS, 700); }
    public static int bowRest() { return i(BOW_REST, 2400); }
    public static double bowSpeed() { return d(BOW_SPEED, 0.5); }
    public static int mobRange() { return i(MOB_RANGE, 44); }
    public static int mobWyrms() { return i(MOB_WYRMS, 4); }
    public static int mobPasses() { return i(MOB_PASSES, 10); }
    public static int mobDriven() { return i(MOB_DRIVEN, 110); }
    public static int shyDistance() { return i(SHY, 14); }
    public static double mobSpeed() { return d(MOB_SPEED, 0.9); }
    public static int mobRest() { return i(MOB_REST, 1200); }
    public static int eyesRange() { return i(FOLLOW_RANGE, 56); }
}
