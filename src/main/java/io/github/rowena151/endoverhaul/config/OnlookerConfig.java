package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The Onlooker's numbers (docs/19), in {@link EndOverhaulConfig}'s STARTUP spec under {@code onlooker}. Kept in their
 * own class so the big config file only gains a line.
 */
public final class OnlookerConfig {
    private OnlookerConfig() {}

    private static ModConfigSpec.IntValue CAP, DEEP_CAP, DEATH_RANGE, WARN_RANGE, STRAY_RANGE, STRAY_CLEAR, STRAY_MAX, STRAY_CHECK, BLINK_RANGE, WATCH_RANGE, HOLLOW_RANGE, KEEP_MIN, KEEP_MAX, CRUISE_MIN,
            CRUISE_MAX, SPAWN_INTERVAL, SPAWN_RANGE, SPAWN_MIN, SPAWN_MAX, WELL_DISTANCE, DEEP_GROUP_MIN, DEEP_GROUP_MAX, ENDERMAN_RANGE,
            ENDERMAN_CHECK, DESPAWN_RANGE,
            CROWD_MOST, CROWD_RANGE, CROWD_CHECK, BED_TRIP,
            MAKERS, MAKER_RETURN, BED_WAKE, BED_NEAR, BED_FAR, BED_RISE, BED_RADIUS, BED_START, BED_MOST, BED_WATCH, BED_FEED, FIRST_WALK, FEED_RANGE, FEED_TICKS, SCULK_XP, SCULK_RECOVER, WILD_FEED, FULL_XP, POUR_XP, CARRIER_RANGE, KEEP_REACH, GUARD_RANGE, BEAM_RANGE, BEAM_AIM, BEAM_TICKS, BEAM_REST, BEAM_HIT, ANGER;
    private static ModConfigSpec.DoubleValue SPILL, SPAWN_CHANCE, HEALTH, SPEED, BEAM_STEP, BEAM_DAMAGE, CARRIER_CHANCE;

    /** Defines the section; called while the STARTUP spec is built. */
    static void define(ModConfigSpec.Builder b) {
        b.comment("The Onlooker (docs/19): a great drifting eye. It draws XP out of sculk (never a block of it) and sets it into Hoard",
                "Crystals by the First's wells, guards those with a beam, and puts the XP of whoever dies in its sight into a stone.").push("onlooker");
        CAP = b.comment("Most Onlookers near one player (within spawnRange) outside the deep Wastes.").defineInRange("cap", 2, 0, 16);
        DEEP_CAP = b.comment("Most Onlookers near one player in the deep Wastes, where they drift in twos and threes.").defineInRange("deepCap", 4, 0, 16);
        DEATH_RANGE = b.comment("Blocks from an Onlooker (with a clear line to it) within which a dying player's whole XP bar is set into a stone where they fell (0: off).").defineInRange("deathRange", 48, 0, 256);
        WARN_RANGE = b.comment("Blocks from the player it watches within which a hostile creature draws an Onlooker's eye (the warning).").defineInRange("warnRange", 16, 0, 64);
        STRAY_RANGE = b.comment("Blocks round an Onlooker within which stray XP orbs (in its view) drift up into the eye.").defineInRange("strayRange", 24, 0, 64);
        STRAY_CLEAR = b.comment("Orbs with a player this close are left alone, so farms and fights are unaffected.").defineInRange("strayPlayerClear", 8, 0, 64);
        STRAY_MAX = b.comment("Most XP (points) one Onlooker carries, from stray orbs and from sculk.").defineInRange("strayMax", 1395, 0, 100000);
        STRAY_CHECK = b.comment("Ticks between an Onlooker's looks for stray orbs.").defineInRange("strayCheckTicks", 10, 1, 200);
        SPILL = b.comment("Share of its stray XP an Onlooker spills when hit (it then blinks away).").defineInRange("spillShare", 0.25, 0.0, 1.0);
        BLINK_RANGE = b.comment("Blocks an Onlooker blinks away when hit.").defineInRange("blinkRange", 16, 0, 64);
        WATCH_RANGE = b.comment("Blocks within which an Onlooker watches the nearest player.").defineInRange("watchRange", 48, 4, 128);
        HOLLOW_RANGE = b.comment("Blocks within which an Onlooker shadows a Hollow, ahead of watching any player.").defineInRange("hollowRange", 64, 0, 128);
        KEEP_MIN = b.comment("Nearest an Onlooker drifts to the player or Hollow it watches.").defineInRange("keepMin", 12, 2, 64);
        KEEP_MAX = b.comment("Farthest an Onlooker lets the player or Hollow it watches get before it follows.").defineInRange("keepMax", 24, 4, 96);
        CRUISE_MIN = b.comment("Lowest height over the ground under it an Onlooker drifts at.").defineInRange("cruiseMin", 14, 2, 96);
        CRUISE_MAX = b.comment("Highest height over the ground under it an Onlooker drifts at.").defineInRange("cruiseMax", 30, 2, 128);
        SPAWN_INTERVAL = b.comment("Ticks between spawn tries near each player in the End.").defineInRange("spawnInterval", 200, 1, 24000);
        SPAWN_CHANCE = b.comment("Chance per try that an Onlooker drifts in, when there is room under the cap (0: none spawn).").defineInRange("spawnChance", 0.6, 0.0, 1.0);
        SPAWN_RANGE = b.comment("Blocks round a player within which Onlookers count toward the cap.").defineInRange("spawnRange", 128, 16, 256);
        SPAWN_MIN = b.comment("Nearest (sideways) to a player an Onlooker spawns.").defineInRange("spawnMin", 48, 8, 200);
        SPAWN_MAX = b.comment("Farthest (sideways) from a player an Onlooker spawns.").defineInRange("spawnMax", 112, 8, 240);
        WELL_DISTANCE = b.comment("Blocks from a First well's Void Well an Onlooker keeps away (it never spawns nearer, and only drifts there full, to join a crystal bed).").defineInRange("wellDistance", 96, 0, 512);
        DEEP_GROUP_MIN = b.comment("Fewest Onlookers that drift in together in the deep Wastes.").defineInRange("deepGroupMin", 2, 1, 8);
        DEEP_GROUP_MAX = b.comment("Most Onlookers that drift in together in the deep Wastes.").defineInRange("deepGroupMax", 3, 1, 8);
        ENDERMAN_RANGE = b.comment("Blocks round an Onlooker within which an Enderman it sees turns and walks away (0: off).").defineInRange("endermanRange", 16, 0, 64);
        ENDERMAN_CHECK = b.comment("Ticks between an Onlooker's looks for Endermen.").defineInRange("endermanCheckTicks", 20, 1, 400);
        DESPAWN_RANGE = b.comment("A wild Onlooker (not of a crystal bed, not named, no XP of its own gathering in it) farther than this from every player fades away.").defineInRange("despawnRange", 160, 32, 512);
        CROWD_MOST = b.comment("Most wild Onlookers that stay for the XP they gathered within crowdRange of each other. Past that the one with the least sets its XP into a",
                "stone on the ground, or gives it to the others over the void, and may fade again.").defineInRange("crowdMost", 4, 1, 64);
        CROWD_RANGE = b.comment("Blocks within which those count.").defineInRange("crowdRange", 128, 16, 256);
        CROWD_CHECK = b.comment("Ticks between an Onlooker's counts of those.").defineInRange("crowdCheckTicks", 200, 20, 24000);
        HEALTH = b.comment("An Onlooker's health.").defineInRange("health", 20.0, 1.0, 1024.0);
        SPEED = b.comment("An Onlooker's cruising speed, blocks a tick (twice this when far behind what it watches).").defineInRange("flyingSpeed", 0.12, 0.005, 1.0);
        MAKERS = b.comment("Onlookers that belong to each First well's crystal bed (0: no beds).").defineInRange("makers", 3, 0, 8);
        MAKER_RETURN = b.comment("Ticks until another Onlooker comes to a bed that lost one.").defineInRange("makerReturnTicks", 24000, 20, 2400000);
        BED_WAKE = b.comment("Blocks from a well within which a player must be for its bed's Onlookers to go about their work.").defineInRange("bedWakeRange", 96, 16, 256);
        BED_NEAR = b.comment("Nearest a crystal bed lies to its well.").defineInRange("bedNear", 9, 4, 64);
        BED_FAR = b.comment("Farthest a crystal bed lies from its well.").defineInRange("bedFar", 40, 4, 96);
        BED_RISE = b.comment("Most blocks a crystal bed lies above or below its well: the islets round a well hang at every height.").defineInRange("bedRise", 26, 0, 64);
        BED_RADIUS = b.comment("Blocks from its middle a crystal bed reaches.").defineInRange("bedRadius", 3, 1, 8);
        BED_START = b.comment("Crystals already in a bed when a player first comes to it.").defineInRange("bedStart", 3, 0, 32);
        BED_MOST = b.comment("Most crystals in a bed. With that many its Onlookers make no more, but go on adding charges to those there.").defineInRange("bedMost", 7, 1, 64);
        BED_TRIP = b.comment("Most charges a full bed's Onlookers add to its crystals after one trip to the sculk, for hoardCrystalChargeXp each.").defineInRange("bedTripCharges", 4, 0, 16);
        BED_WATCH = b.comment("Ticks a bed's Onlookers hang over it between trips to the sculk.").defineInRange("bedWatchTicks", 2400, 20, 2400000);
        BED_FEED = b.comment("Most ticks one trip down to the sculk takes.").defineInRange("bedFeedTicks", 700, 20, 24000);
        FIRST_WALK = b.comment("Ticks a First has to walk to the stone it picked before an Onlooker starts to fill it.").defineInRange("firstWalkTicks", 160, 0, 2400);
        FEED_RANGE = b.comment("Blocks round a well (or round a wild Onlooker) within which they look for sculk.").defineInRange("feedRange", 24, 4, 48);
        FEED_TICKS = b.comment("Ticks an Onlooker draws on one block of sculk before going on to the next.").defineInRange("feedTicks", 40, 2, 1200);
        SCULK_XP = b.comment("XP one block of sculk gives an Onlooker. The block itself never changes.").defineInRange("sculkXp", 20, 0, 1000);
        SCULK_RECOVER = b.comment("Ticks until a block of sculk that was drawn on has XP to give again.").defineInRange("sculkRecoverTicks", 12000, 1, 2400000);
        WILD_FEED = b.comment("Ticks between a wild Onlooker's looks for sculk to sweep down on.").defineInRange("wildFeedInterval", 400, 20, 240000);
        FULL_XP = b.comment("XP an Onlooker carries when it counts as full: it glows green and makes for a crystal bed.").defineInRange("fullXp", 160, 1, 100000);
        POUR_XP = b.comment("XP a tick an Onlooker pours into the stone it fills.").defineInRange("pourXp", 1, 1, 1000);
        CARRIER_RANGE = b.comment("Blocks within which a full wild Onlooker makes for a First's well (0: it stays).").defineInRange("carrierRange", 1500, 0, 20000);
        KEEP_REACH = b.comment("Blocks sideways within which a stone to keep a player's XP is looked for (twice this downward).").defineInRange("keepReach", 6, 1, 16);
        GUARD_RANGE = b.comment("Blocks within which a bed's Onlookers turn on whoever mines it in their sight.").defineInRange("guardRange", 40, 0, 96);
        BEAM_RANGE = b.comment("Blocks an Onlooker's beam reaches (0: they never fire).").defineInRange("beamRange", 36, 0, 96);
        BEAM_AIM = b.comment("Ticks an Onlooker's pupil closes and gathers dust before it fires.").defineInRange("beamAimTicks", 30, 5, 200);
        BEAM_TICKS = b.comment("Ticks its beam lasts.").defineInRange("beamTicks", 40, 1, 400);
        BEAM_REST = b.comment("Ticks it rests between beams.").defineInRange("beamRestTicks", 50, 0, 1200);
        BEAM_HIT = b.comment("Ticks between what its beam does to whoever stands in it.").defineInRange("beamHitTicks", 10, 1, 100);
        ANGER = b.comment("Ticks an Onlooker goes on after it last saw whom it is angry at.").defineInRange("angerTicks", 120, 0, 24000);
        BEAM_STEP = b.comment("Blocks a tick its beam moves after its target (a walk is 0.22, a sprint 0.28).").defineInRange("beamStep", 0.19, 0.01, 4.0);
        BEAM_DAMAGE = b.comment("Damage its beam does to a player with no XP left to take.").defineInRange("beamDamage", 3.0, 0.0, 100.0);
        CARRIER_CHANCE = b.comment("Chance that an Onlooker drifting in over the Wastes comes full, on its way to a well.").defineInRange("carrierChance", 0.2, 0.0, 1.0);
        b.pop();
    }

    private static int safe(ModConfigSpec.IntValue v, int fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    private static double safeD(ModConfigSpec.DoubleValue v, double fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static int cap() { return safe(CAP, 2); }
    public static int deepCap() { return safe(DEEP_CAP, 4); }
    public static int deathRange() { return safe(DEATH_RANGE, 48); }
    public static int warnRange() { return safe(WARN_RANGE, 16); }
    public static int strayRange() { return safe(STRAY_RANGE, 24); }
    public static int strayPlayerClear() { return safe(STRAY_CLEAR, 8); }
    public static int strayMax() { return safe(STRAY_MAX, 1395); }
    public static int strayCheckTicks() { return safe(STRAY_CHECK, 10); }
    public static double spillShare() { return safeD(SPILL, 0.25); }
    public static int blinkRange() { return safe(BLINK_RANGE, 16); }
    public static int watchRange() { return safe(WATCH_RANGE, 48); }
    public static int hollowRange() { return safe(HOLLOW_RANGE, 64); }
    public static int keepMin() { return safe(KEEP_MIN, 12); }
    public static int keepMax() { return Math.max(keepMin() + 2, safe(KEEP_MAX, 24)); }
    public static int cruiseMin() { return safe(CRUISE_MIN, 14); }
    public static int cruiseMax() { return Math.max(cruiseMin(), safe(CRUISE_MAX, 30)); }
    public static int spawnInterval() { return safe(SPAWN_INTERVAL, 200); }
    public static double spawnChance() { return safeD(SPAWN_CHANCE, 0.6); }
    public static int spawnRange() { return safe(SPAWN_RANGE, 128); }
    public static int spawnMin() { return safe(SPAWN_MIN, 48); }
    public static int spawnMax() { return Math.max(spawnMin(), safe(SPAWN_MAX, 112)); }
    public static int wellDistance() { return safe(WELL_DISTANCE, 96); }
    public static int deepGroupMin() { return safe(DEEP_GROUP_MIN, 2); }
    public static int deepGroupMax() { return Math.max(deepGroupMin(), safe(DEEP_GROUP_MAX, 3)); }
    public static int endermanRange() { return safe(ENDERMAN_RANGE, 16); }
    public static int endermanCheckTicks() { return safe(ENDERMAN_CHECK, 20); }
    public static int despawnRange() { return safe(DESPAWN_RANGE, 160); }
    public static int crowdMost() { return safe(CROWD_MOST, 4); }
    public static int crowdRange() { return safe(CROWD_RANGE, 128); }
    public static int crowdCheckTicks() { return safe(CROWD_CHECK, 200); }
    public static int bedTripCharges() { return safe(BED_TRIP, 4); }
    public static double health() { return safeD(HEALTH, 20.0); }
    public static double flyingSpeed() { return safeD(SPEED, 0.12); }
    public static int makers() { return safe(MAKERS, 3); }
    public static int makerReturnTicks() { return safe(MAKER_RETURN, 24000); }
    public static int bedWakeRange() { return safe(BED_WAKE, 96); }
    public static int bedRise() { return safe(BED_RISE, 26); }
    public static int bedNear() { return safe(BED_NEAR, 9); }
    public static int bedFar() { return Math.max(bedNear(), safe(BED_FAR, 40)); }
    public static int bedRadius() { return safe(BED_RADIUS, 3); }
    public static int bedStart() { return safe(BED_START, 3); }
    public static int bedMost() { return safe(BED_MOST, 7); }
    public static int bedWatchTicks() { return safe(BED_WATCH, 2400); }
    public static int bedFeedTicks() { return safe(BED_FEED, 700); }
    public static int firstWalkTicks() { return safe(FIRST_WALK, 160); }
    public static int feedRange() { return safe(FEED_RANGE, 24); }
    public static int feedTicks() { return safe(FEED_TICKS, 40); }
    public static int sculkXp() { return safe(SCULK_XP, 20); }
    public static int sculkRecoverTicks() { return safe(SCULK_RECOVER, 12000); }
    public static int wildFeedInterval() { return safe(WILD_FEED, 400); }
    public static int fullXp() { return safe(FULL_XP, 160); }
    public static int pourXp() { return safe(POUR_XP, 1); }
    public static int carrierRange() { return safe(CARRIER_RANGE, 1500); }
    public static int keepReach() { return safe(KEEP_REACH, 6); }
    public static int guardRange() { return safe(GUARD_RANGE, 40); }
    public static int beamRange() { return safe(BEAM_RANGE, 36); }
    public static int beamAimTicks() { return safe(BEAM_AIM, 30); }
    public static int beamTicks() { return safe(BEAM_TICKS, 40); }
    public static int beamRestTicks() { return safe(BEAM_REST, 50); }
    public static int beamHitTicks() { return safe(BEAM_HIT, 10); }
    public static int angerTicks() { return safe(ANGER, 120); }
    public static double beamStep() { return safeD(BEAM_STEP, 0.19); }
    public static double beamDamage() { return safeD(BEAM_DAMAGE, 3.0); }
    public static double carrierChance() { return safeD(CARRIER_CHANCE, 0.2); }
}
