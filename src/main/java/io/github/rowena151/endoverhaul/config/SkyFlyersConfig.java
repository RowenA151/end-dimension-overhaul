package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The sky biomes' schools, flocks, drifts and wandering Liths (docs/22), in {@link EndOverhaulConfig}'s STARTUP spec
 * under {@code skyfish}, {@code skyOnlookers}, {@code skyPuffwisps} and {@code skyLiths}. Caps are per sky biome, single
 * creatures near one player.
 */
public final class SkyFlyersConfig {
    private SkyFlyersConfig() {}

    /** One kind's caps by sky biome, how often it comes, how many at once and how big its patch of air is. */
    public static final class Spawns {
        private ModConfigSpec.IntValue shoals, halo, cradle, roost, moult, interval, min, max, countMin, countMax, radius, height, lap;
        private ModConfigSpec.DoubleValue chance;
        private final int[] d;
        private final double dChance;

        private Spawns(double dChance, int... d) {
            this.dChance = dChance;
            this.d = d;
        }

        private void define(ModConfigSpec.Builder b) {
            shoals = b.comment("Most near one player in the Starward Shoals.").defineInRange("capShoals", d[0], 0, 128);
            halo = b.comment("Most near one player at a Halo.").defineInRange("capHalo", d[1], 0, 128);
            cradle = b.comment("Most near one player in the Wyrm Cradle.").defineInRange("capCradle", d[2], 0, 128);
            roost = b.comment("Most near one player at the High Roost.").defineInRange("capRoost", d[3], 0, 128);
            moult = b.comment("Most near one player in a Moult.").defineInRange("capMoult", d[12], 0, 128);
            interval = b.comment("Ticks between spawn tries near each player up there.").defineInRange("spawnInterval", d[4], 1, 24000);
            chance = b.comment("Chance per try (0: none spawn).").defineInRange("spawnChance", dChance, 0.0, 1.0);
            min = b.comment("Nearest (sideways) to a player they appear.").defineInRange("spawnMin", d[5], 8, 200);
            max = b.comment("Farthest (sideways) from a player they appear.").defineInRange("spawnMax", d[6], 8, 240);
            countMin = b.comment("Fewest that come together.").defineInRange("groupMin", d[7], 1, 64);
            countMax = b.comment("Most that come together.").defineInRange("groupMax", d[8], 1, 64);
            radius = b.comment("Blocks sideways from the middle of its own patch of air a group roams.").defineInRange("homeRadius", d[9], 4, 160);
            height = b.comment("Blocks over and under the middle of its patch a group roams.").defineInRange("homeHeight", d[10], 1, 64);
            lap = b.comment("Seconds a group takes to go once round its patch.").defineInRange("lapSeconds", d[11], 5, 3600);
        }

        public int capShoals() { return safe(shoals, d[0]); }
        public int capHalo() { return safe(halo, d[1]); }
        public int capCradle() { return safe(cradle, d[2]); }
        public int capRoost() { return safe(roost, d[3]); }
        public int capMoult() { return safe(moult, d[12]); }
        public int interval() { return safe(interval, d[4]); }
        public double chance() { return safeD(chance, dChance); }
        public int min() { return safe(min, d[5]); }
        public int max() { return safe(max, d[6]); }
        public int countMin() { return safe(countMin, d[7]); }
        public int countMax() { return safe(countMax, d[8]); }
        public int radius() { return safe(radius, d[9]); }
        public int height() { return safe(height, d[10]); }
        public int lap() { return safe(lap, d[11]); }
    }

    // capShoals, capHalo, capCradle, capRoost, interval, min, max, countMin, countMax, radius, height, lap, capMoult
    public static final Spawns SKYRAYS = new Spawns(0.6, 48, 24, 27, 24, 200, 40, 80, 12, 16, 40, 14, 55, 24);
    public static final Spawns MOONFISH = new Spawns(0.5, 27, 30, 18, 12, 180, 32, 72, 7, 12, 26, 12, 90, 0);
    public static final Spawns SKYLANCES = new Spawns(0.4, 14, 11, 18, 21, 260, 40, 80, 5, 8, 34, 24, 40, 14);
    public static final Spawns ONLOOKERS = new Spawns(0.35, 6, 6, 4, 3, 240, 40, 80, 3, 5, 24, 10, 80, 8);
    public static final Spawns PUFFWISPS = new Spawns(0.6, 20, 14, 12, 10, 160, 32, 72, 6, 10, 30, 14, 120, 0);

    private static ModConfigSpec.DoubleValue RAY_SPEED, MOON_SPEED, LANCE_SPEED, GLOAM_SPEED, LANCE_PUSH, LANCE_PUSH_MAX, RAY_SPREAD, RAY_MIN, RAY_MAX, WISP_MIN, WISP_MAX, GLIDE_BOUNCE, GLIDE_SPEED, COMPANY_SPEED, CARRY_VIEW, DART, CHASE, HEALTH, SPREAD, PUSH, PUSH_MAX, LIFT, LIFT_MAX, EYE_MIN, EYE_MAX, GIANT_CHANCE,
            GIANT_MIN, GIANT_MAX, GIANT_HEALTH, BOUNCE, LITH_CHANCE, LITH_SPEED, LITH_CLIMB;
    private static ModConfigSpec.IntValue FLEE, SCARED, FOLLOW, DRAFT_FISH, DRAFT_RANGE, SEEN, GIANT_GEL, GIANTS, COMPANY, COMPANY_REST, LINGER, LITH_CELL, LITH_MIN, LITH_MAX, LITH_STOPS, LITH_PAUSE, LITH_FIND;

    static void define(ModConfigSpec.Builder b) {
        b.comment("Skyfish (docs/22): Skyrays, Moonfish and Skylances, schooling in the open air of the sky biomes, and the Gloamfish of the deep void (see migration.undertow). Glide with a school and it carries you.").push("skyfish");
        RAY_SPEED = b.comment("Blocks a tick a school of Skyrays cruises at.").defineInRange("skyraySpeed", 0.24, 0.01, 2.0);
        MOON_SPEED = b.comment("Blocks a tick a school of Moonfish cruises at.").defineInRange("moonfishSpeed", 0.1, 0.01, 2.0);
        LANCE_SPEED = b.comment("Blocks a tick a school of Skylances cruises at.").defineInRange("skylanceSpeed", 0.3, 0.01, 2.0);
        GLOAM_SPEED = b.comment("Blocks a tick a school of Gloamfish cruises at.").defineInRange("gloamfishSpeed", 0.1, 0.01, 2.0);
        DART = b.comment("Blocks a tick a frightened skyfish darts at.").defineInRange("dartSpeed", 0.75, 0.01, 3.0);
        CHASE = b.comment("Blocks a tick a school on its migration can reach to keep up with a glider going its way.").defineInRange("escortSpeed", 1.75, 0.01, 3.0);
        HEALTH = b.comment("A skyfish's health.").defineInRange("health", 6.0, 1.0, 1024.0);
        SPREAD = b.comment("Blocks between neighbours in a school (Skyrays keep skyraySpacing, but on their flyways this).").defineInRange("spacing", 2.2, 0.5, 16.0);
        RAY_SPREAD = b.comment("Blocks between neighbours in the wedge a pack of Skyrays flies in.").defineInRange("skyraySpacing", 1.7, 0.5, 16.0);
        RAY_MIN = b.comment("Smallest size of a wild Skyray (1: plain).").defineInRange("skyrayScaleMin", 1.05, 0.1, 8.0);
        RAY_MAX = b.comment("Largest size of a wild Skyray.").defineInRange("skyrayScaleMax", 1.35, 0.1, 8.0);
        FLEE = b.comment("Blocks within which a school scatters from anything in the tag endoverhaul:skyfish_flee (dragons and Wyrms; 0: never).").defineInRange("fleeRange", 20, 0, 64);
        SCARED = b.comment("Ticks a school stays scattered before it forms up again.").defineInRange("scatterTicks", 70, 1, 1200);
        FOLLOW = b.comment("Blocks within which a school notices a player gliding its way (0: never). It never turns to follow them: it hurries along its own way for a while.").defineInRange("escortRange", 16, 0, 96);
        COMPANY = b.comment("Ticks a school in its own patch hurries along with such a glider.").defineInRange("companyTicks", 120, 0, 72000);
        COMPANY_REST = b.comment("Ticks after that before it takes an interest in anyone again.").defineInRange("companyRest", 900, 0, 72000);
        COMPANY_SPEED = b.comment("Blocks a tick it can reach meanwhile.").defineInRange("companySpeed", 0.8, 0.01, 3.0);
        LINGER = b.comment("Ticks the effect that Skyrays (Slipstream) or Moonfish (Buoyancy) give a glider lasts once they have left the school (0: none, they carry only those among them).").defineInRange("carryTicks", 160, 0, 72000);
        DRAFT_FISH = b.comment("Skyfish that must be near a gliding player for the school to carry them and give its effect (0: off). This and the push and lift below move the player, so each player's own config file sets theirs.").defineInRange("draftFish", 3, 0, 64);
        DRAFT_RANGE = b.comment("Blocks within which they count.").defineInRange("draftRange", 9, 1, 32);
        PUSH = b.comment("Skyrays: blocks a tick of speed gained each tick, the way the glider looks.").defineInRange("skyrayPush", 0.035, 0.0, 1.0);
        PUSH_MAX = b.comment("Skyrays: the speed (blocks a tick) past which they no longer push.").defineInRange("skyrayPushMax", 1.5, 0.0, 4.0);
        LIFT = b.comment("Moonfish: blocks a tick of climb gained each tick.").defineInRange("moonfishLift", 0.07, 0.0, 1.0);
        LIFT_MAX = b.comment("Moonfish: the climb (blocks a tick) past which they no longer lift.").defineInRange("moonfishLiftMax", 0.3, 0.0, 2.0);
        LANCE_PUSH = b.comment("Skylances: blocks a tick of speed gained each tick, the way the glider looks, while they look up.").defineInRange("skylancePush", 0.075, 0.0, 1.0);
        LANCE_PUSH_MAX = b.comment("Skylances: the speed (blocks a tick) past which they no longer push.").defineInRange("skylancePushMax", 0.9, 0.0, 4.0);
        CARRY_VIEW = b.comment("Client: how much wider the view opens while Skyrays carry you (scaled by the FOV Effects setting; 0: not at all).").defineInRange("carryView", 0.12, 0.0, 1.0);
        SEEN = b.comment("Client: blocks from which a skyfish is drawn (times the entity distance setting).").defineInRange("seenFrom", 112, 16, 256);
        b.push("skyrays");
        SKYRAYS.define(b);
        b.pop().push("moonfish");
        MOONFISH.define(b);
        b.pop().push("skylances");
        SKYLANCES.define(b);
        b.pop(2);

        b.comment("Flocks of small Onlookers in the sky biomes, circling a patch of air of their own, one full-size eye among them.").push("skyOnlookers");
        EYE_MIN = b.comment("Smallest size of a flock's small eyes (1: full size).").defineInRange("scaleMin", 0.4, 0.1, 4.0);
        EYE_MAX = b.comment("Largest size of a flock's small eyes.").defineInRange("scaleMax", 0.7, 0.1, 4.0);
        ONLOOKERS.define(b);
        b.pop();

        b.comment("Puffwisps in the sky biomes, drifting in groups of small ones, most with a giant or two whose sac throws whatever lands on it, or glides into it, back up.").push("skyPuffwisps");
        GIANT_CHANCE = b.comment("Chance that a group has a giant in it.").defineInRange("giantChance", 0.75, 0.0, 1.0);
        GIANTS = b.comment("Most giants in a group that has one.").defineInRange("giantsMax", 2, 1, 8);
        WISP_MIN = b.comment("Smallest size of a group's plain ones (1: as over the Wastes).").defineInRange("scaleMin", 0.5, 0.1, 1.9);
        WISP_MAX = b.comment("Largest size of a group's plain ones.").defineInRange("scaleMax", 1.3, 0.1, 1.9);
        GIANT_MIN = b.comment("Smallest size of a giant (1: a plain Puffwisp).").defineInRange("giantScaleMin", 5.0, 1.0, 15.0);
        GIANT_MAX = b.comment("Largest size of a giant.").defineInRange("giantScaleMax", 9.0, 1.0, 15.0);
        GIANT_HEALTH = b.comment("A giant's health.").defineInRange("giantHealth", 40.0, 1.0, 1024.0);
        GIANT_GEL = b.comment("Breath Gel a giant drops on top of a plain one's.").defineInRange("giantGel", 8, 0, 64);
        BOUNCE = b.comment("Blocks a tick a giant throws up whatever lands on it (0: no bounce; sneak to sink through). A player is thrown by their own config file's value.").defineInRange("bounce", 1.3, 0.0, 3.9);
        GLIDE_BOUNCE = b.comment("Blocks a tick upward a giant throws a player who glides into its sac; their wings stay open (0: no bounce; sneak to pass through). The player's own config file.").defineInRange("glideBounce", 1.5, 0.0, 3.9);
        GLIDE_SPEED = b.comment("The least speed (blocks a tick) forward they leave it with. The player's own config file.").defineInRange("glideBounceSpeed", 0.9, 0.0, 3.9);
        PUFFWISPS.define(b);
        b.pop();

        b.comment("Liths that wander the sky biomes on long, winding loops, calling at a few sky islands on the way.").push("skyLiths");
        LITH_CELL = b.comment("The sky is cut into squares this many blocks wide; each may hold one wandering Lith.").defineInRange("cell", 448, 256, 8192);
        LITH_CHANCE = b.comment("Chance that a square has one (0: none).").defineInRange("chance", 0.9, 0.0, 1.0);
        LITH_MIN = b.comment("Nearest its loop comes to its middle.").defineInRange("radiusMin", 90, 32, 1024);
        LITH_MAX = b.comment("Farthest its loop goes from its middle.").defineInRange("radiusMax", 230, 48, 1024);
        LITH_STOPS = b.comment("Most islands it calls at (it needs two at least).").defineInRange("stopsMax", 5, 2, 12);
        LITH_PAUSE = b.comment("Ticks it waits at each.").defineInRange("pauseTicks", 300, 20, 24000);
        LITH_SPEED = b.comment("Blocks a tick it drifts at.").defineInRange("speed", 0.16, 0.01, 1.0);
        LITH_CLIMB = b.comment("Steepest climb of a loop, blocks up a block along.").defineInRange("climbMax", 0.35, 0.05, 1.0);
        LITH_FIND = b.comment("Blocks from a player in the sky within which a square's loop is worked out.").defineInRange("findRange", 320, 64, 1024);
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

    public static double skyraySpeed() { return safeD(RAY_SPEED, 0.24); }
    public static double moonfishSpeed() { return safeD(MOON_SPEED, 0.1); }
    public static double skylanceSpeed() { return safeD(LANCE_SPEED, 0.3); }
    public static double gloamfishSpeed() { return safeD(GLOAM_SPEED, 0.1); }
    public static double skylancePush() { return safeD(LANCE_PUSH, 0.075); }
    public static double skylancePushMax() { return safeD(LANCE_PUSH_MAX, 0.9); }
    public static double dartSpeed() { return safeD(DART, 0.75); }
    public static double escortSpeed() { return safeD(CHASE, 1.75); }
    public static double fishHealth() { return safeD(HEALTH, 6.0); }
    public static double spacing() { return safeD(SPREAD, 2.2); }
    public static double skyraySpacing() { return safeD(RAY_SPREAD, 1.7); }
    public static double skyrayScaleMin() { return safeD(RAY_MIN, 1.05); }
    public static double skyrayScaleMax() { return safeD(RAY_MAX, 1.35); }
    public static int fleeRange() { return safe(FLEE, 20); }
    public static int scatterTicks() { return safe(SCARED, 70); }
    public static int escortRange() { return safe(FOLLOW, 16); }
    public static int companyTicks() { return safe(COMPANY, 120); }
    public static int companyRest() { return safe(COMPANY_REST, 900); }
    public static double companySpeed() { return safeD(COMPANY_SPEED, 0.8); }
    public static double carryView() { return safeD(CARRY_VIEW, 0.12); }
    public static int carryTicks() { return safe(LINGER, 160); }
    public static int draftFish() { return safe(DRAFT_FISH, 3); }
    public static int draftRange() { return safe(DRAFT_RANGE, 9); }
    public static int seenFrom() { return safe(SEEN, 112); }
    public static double skyrayPush() { return safeD(PUSH, 0.035); }
    public static double skyrayPushMax() { return safeD(PUSH_MAX, 1.5); }
    public static double moonfishLift() { return safeD(LIFT, 0.07); }
    public static double moonfishLiftMax() { return safeD(LIFT_MAX, 0.3); }
    public static double eyeScaleMin() { return safeD(EYE_MIN, 0.4); }
    public static double eyeScaleMax() { return safeD(EYE_MAX, 0.7); }
    public static double giantChance() { return safeD(GIANT_CHANCE, 0.75); }
    public static int giantsMax() { return safe(GIANTS, 2); }
    public static double wispScaleMin() { return safeD(WISP_MIN, 0.5); }
    public static double wispScaleMax() { return safeD(WISP_MAX, 1.3); }
    public static double glideBounce() { return safeD(GLIDE_BOUNCE, 1.5); }
    public static double glideBounceSpeed() { return safeD(GLIDE_SPEED, 0.9); }
    public static double giantScaleMin() { return safeD(GIANT_MIN, 5.0); }
    public static double giantScaleMax() { return safeD(GIANT_MAX, 9.0); }
    public static double giantHealth() { return safeD(GIANT_HEALTH, 40.0); }
    public static int giantGel() { return safe(GIANT_GEL, 8); }
    public static double bounce() { return safeD(BOUNCE, 1.3); }
    public static int lithCell() { return safe(LITH_CELL, 448); }
    public static double lithChance() { return safeD(LITH_CHANCE, 0.9); }
    public static int lithRadiusMin() { return safe(LITH_MIN, 90); }
    public static int lithRadiusMax() { return safe(LITH_MAX, 230); }
    public static int lithStopsMax() { return safe(LITH_STOPS, 5); }
    public static int lithPause() { return safe(LITH_PAUSE, 300); }
    public static double lithSpeed() { return safeD(LITH_SPEED, 0.16); }
    public static double lithClimb() { return safeD(LITH_CLIMB, 0.35); }
    public static int lithFindRange() { return safe(LITH_FIND, 320); }
}
