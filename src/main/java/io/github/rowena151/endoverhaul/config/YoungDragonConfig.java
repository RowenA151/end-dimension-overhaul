package io.github.rowena151.endoverhaul.config;

import io.github.rowena151.endoverhaul.dragon.DragonAge;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Young dragons and dragon ages (docs/20), in {@link EndOverhaulConfig}'s STARTUP spec under {@code youngDragons} and
 * {@code dragonAge}. Kept in their own class so the big config file only gains a line.
 */
public final class YoungDragonConfig {
    private YoungDragonConfig() {}

    private static ModConfigSpec.BooleanValue ON;
    private static ModConfigSpec.IntValue MIN_STEP, MAX, TRIES, SAMPLES, CHECK, APPEAR, CIRCLE, ROAM, HEIGHT_MIN, HEIGHT_MAX, GLIDE_MIN, GLIDE_MAX, PERCH_MIN,
            PERCH_MAX, FLEE_DISTANCE, WATCH_DISTANCE, STARTLE, POUNCE_RANGE, ANGER, CALL, LEAVE, MOURN, POSTS, STEPS, AGE_CHECK, FED_CALM, FED_SHED, XP, POUNCE_EVERY, NAP_AFTER, NAP_TICKS, BEG_EVERY;
    private static ModConfigSpec.DoubleValue RADIUS, RIM_MIN, RIM_MAX, CLEARANCE, REACH, SCALE, HEALTH, SPEED, FLEE_SPEED, STEP_DAYS, Y_SCALE, O_SCALE,
            Y_SPEED, O_SPEED, Y_BREATH, O_BREATH, Y_SIZE, O_SIZE, POUNCE, NAP, BEG_RANGE;

    /** Defines the sections; called while the STARTUP spec is built. */
    static void define(ModConfigSpec.Builder b) {
        b.comment("Young dragons (docs/20): wildlife at old living wild nests. Each settles on an island at the rim of its parent's domain,",
                "on the side away from other dragons, and makes a small domain of its own (life, grounding, breath) by a wild domain's rules.",
                "They glide and perch, flee players and never fight; fed a Grazer Flank or Raw Voidfish one calms and now and then sheds a Wing Membrane.",
                "Hurting one sends its parent after you.").push("youngDragons");
        ON = b.comment("Whether old wild nests have young dragons.").define("enabled", true);
        MIN_STEP = b.comment("Age step (dragonAge) a wild dragon must have reached before young settle round its nest.").defineInRange("minAgeStep", 3, 0, 64);
        MAX = b.comment("Most young dragons one nest has (each old nest has 1..max).").defineInRange("max", 2, 0, YOUNG_MAX);
        RADIUS = b.comment("A young dragon's domain radius, as a share of a wild dragon's (lattice.wildRadius).").defineInRange("radiusShare", 0.33, 0.05, 1.0);
        RIM_MIN = b.comment("Nearest a young dragon settles to its parent's nest, as a share of the parent's domain radius.").defineInRange("rimMin", 0.95, 0.3, 3.0);
        RIM_MAX = b.comment("Farthest a young dragon settles from its parent's nest, as a share of the parent's domain radius.").defineInRange("rimMax", 1.2, 0.3, 3.0);
        CLEARANCE = b.comment("A young domain keeps this many times the two radii from any other dragon's domain centre (1: they just don't overlap).")
                .defineInRange("clearance", 1.05, 1.0, 3.0);
        TRIES = b.comment("Bearings round the nest tried for each young dragon (the side away from other dragons first).").defineInRange("tries", 24, 1, 360);
        SAMPLES = b.comment("Distances across the rim tried on each bearing before the next bearing (more finds islands more often).")
                .defineInRange("rimSamples", 4, 1, 32);
        REACH = b.comment("A player within this share of an old nest's domain radius (End blocks) makes its young settle, if they have not yet.")
                .defineInRange("settleReach", 1.5, 0.1, 10.0);
        CHECK = b.comment("Ticks between the server's checks for nests to settle young round, young to show and faded young domains.")
                .defineInRange("checkTicks", 100, 1, 24000);
        APPEAR = b.comment("A young dragon appears on its island when a player comes within this many blocks of it (its chunk loaded).")
                .defineInRange("appearDistance", 160, 16, 1024);
        SCALE = b.comment("How big a young dragon is, as a share of the Eyrie dragon (its model and hit box).").defineInRange("renderScale", 0.25, 0.05, 1.0);
        HEALTH = b.comment("A young dragon's health.").defineInRange("health", 24.0, 1.0, 1024.0);
        SPEED = b.comment("A young dragon's gliding speed, blocks a tick.").defineInRange("speed", 0.35, 0.01, 2.0);
        FLEE_SPEED = b.comment("A young dragon's speed fleeing a player, blocks a tick.").defineInRange("fleeSpeed", 0.75, 0.01, 3.0);
        FLEE_DISTANCE = b.comment("A young dragon flees a player who comes within this many blocks.").defineInRange("fleeDistance", 20, 0, 128);
        WATCH_DISTANCE = b.comment("Blocks within which players and other creatures catch a young dragon's eye: its head follows them (0: nothing does).").defineInRange("watchDistance", 40, 0, 128);
        STARTLE = b.comment("Ticks a perched young dragon stares at a player who comes near, frozen, before it flees; one within half fleeDistance it flees at once (0: it always does).")
                .defineInRange("startleTicks", 14, 0, 200);
        POUNCE = b.comment("Chance each second that a perched young dragon pounces at a small creature near it, in play: it never hurts them.").defineInRange("pounceChance", 0.04, 0.0, 1.0);
        POUNCE_RANGE = b.comment("How near that creature must be, blocks.").defineInRange("pounceRange", 12, 1, 48);
        POUNCE_EVERY = b.comment("Least ticks between two pounces.").defineInRange("pounceEvery", 300, 60, 24000);
        NAP = b.comment("Chance each second that a perched young dragon nobody bothers curls up and naps.").defineInRange("napChance", 0.03, 0.0, 1.0);
        NAP_AFTER = b.comment("Ticks it sits awake before it may nap.").defineInRange("napAfter", 100, 0, 24000);
        NAP_TICKS = b.comment("Longest nap, ticks. Its food held out, or whoever fed it walking off, wakes it sooner.").defineInRange("napTicks", 600, 20, 24000);
        BEG_RANGE = b.comment("How near someone must hold its food for it to beg, blocks.").defineInRange("begRange", 14.0, 0.0, 64.0);
        BEG_EVERY = b.comment("Ticks between two times it begs.").defineInRange("begEvery", 110, 40, 24000);
        CIRCLE = b.comment("Radius of the circles a young dragon glides round its island.").defineInRange("circleRadius", 22, 4, 128);
        ROAM = b.comment("Farthest a young dragon strays from its island (fleeing included).").defineInRange("roamRadius", 56, 8, 256);
        HEIGHT_MIN = b.comment("Lowest a gliding young dragon flies over its island's ground.").defineInRange("glideHeightMin", 12, 2, 128);
        HEIGHT_MAX = b.comment("Highest a gliding young dragon flies over its island's ground.").defineInRange("glideHeightMax", 28, 2, 160);
        GLIDE_MIN = b.comment("Fewest ticks a young dragon glides before it perches.").defineInRange("glideMin", 400, 20, 72000);
        GLIDE_MAX = b.comment("Most ticks a young dragon glides before it perches.").defineInRange("glideMax", 1200, 20, 72000);
        PERCH_MIN = b.comment("Fewest ticks a young dragon sits perched.").defineInRange("perchMin", 300, 20, 72000);
        PERCH_MAX = b.comment("Most ticks a young dragon sits perched.").defineInRange("perchMax", 900, 20, 72000);
        ANGER = b.comment("Ticks the parent hunts whoever hurt one of its young, from the last hurt.").defineInRange("angerTicks", 900, 20, 72000);
        CALL = b.comment("A parent farther than this from whoever hurt its young comes in this far from them (out of the sky).")
                .defineInRange("callDistance", 112, 32, 512);
        LEAVE = b.comment("Ticks a young dragon flies off, scattering, after its parent dies, before it is gone.").defineInRange("leaveTicks", 200, 20, 2400);
        MOURN = b.comment("Ticks a young dragon hangs in the air calling to its slain parent before it flies off (0: it leaves at once).").defineInRange("mournTicks", 110, 0, 2400);
        POSTS = b.comment("Chain Posts a young dragon plants round its island when it first appears (its domain's grounding).").defineInRange("posts", 3, 0, 32);
        FED_CALM = b.comment("Ticks a young dragon fed a Grazer Flank or Raw Voidfish (#endoverhaul:young_dragon_food) stays calm: it flees no one and stays on its perch.",
                "A player crouching with its food in hand never startles it.").defineInRange("fedCalmTicks", 2400, 0, 72000);
        FED_SHED = b.comment("Fewest ticks between two Wing Membranes a young dragon sheds when fed (fed sooner, it eats and calms but sheds nothing).")
                .defineInRange("fedShedTicks", 24000, 0, 7200000);
        XP = b.comment("Experience a young dragon gives when a player kills it (its drops are its loot table).").defineInRange("xp", 10, 0, 10000);
        b.pop();

        b.comment("Dragon variants by age (docs/20): a dragon's look and strength follow how long its domain has lived (since the world began,",
                "or since it was resummoned or returned), in steps. Step 0 is young (paler, quicker, shorter breath), the last step old (darker,",
                "scarred, slower, longer and heavier breath); steps between ease from one to the other. Young dragons are younger still.").push("dragonAge");
        STEP_DAYS = b.comment("In-game days a domain must live for each age step.").defineInRange("stepDays", 8.0, 0.0, 10000.0);
        STEPS = b.comment("The oldest step (0: every dragon looks and flies the same).").defineInRange("steps", 3, 0, 64);
        AGE_CHECK = b.comment("Ticks between a dragon's looks at its domain's age.").defineInRange("checkTicks", 100, 1, 24000);
        Y_SCALE = b.comment("A young adult's size, as a share of its kind's.").defineInRange("youngScale", 0.92, 0.3, 2.0);
        O_SCALE = b.comment("An old dragon's size, as a share of its kind's.").defineInRange("oldScale", 1.08, 0.3, 2.0);
        Y_SPEED = b.comment("A young adult's flying speed, as a share of its kind's.").defineInRange("youngSpeed", 1.15, 0.2, 3.0);
        O_SPEED = b.comment("An old dragon's flying speed, as a share of its kind's.").defineInRange("oldSpeed", 0.85, 0.2, 3.0);
        Y_BREATH = b.comment("How long a young adult's breath clouds last, as a share of vanilla's.").defineInRange("youngBreathLength", 0.7, 0.1, 5.0);
        O_BREATH = b.comment("How long an old dragon's breath clouds last, as a share of vanilla's.").defineInRange("oldBreathLength", 1.5, 0.1, 5.0);
        Y_SIZE = b.comment("How wide a young adult's breath clouds spread, as a share of vanilla's.").defineInRange("youngBreathSize", 0.85, 0.1, 5.0);
        O_SIZE = b.comment("How wide (heavy) an old dragon's breath clouds spread, as a share of vanilla's.").defineInRange("oldBreathSize", 1.3, 0.1, 5.0);
        b.pop();
    }

    private static final int YOUNG_MAX = io.github.rowena151.endoverhaul.lattice.Domain.YOUNG_SLOTS - 1;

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

    private static boolean safeB(ModConfigSpec.BooleanValue v, boolean fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static boolean enabled() { return safeB(ON, true); }
    public static int minAgeStep() { return safe(MIN_STEP, 3); }
    public static int max() { return safe(MAX, 2); }
    public static double radiusShare() { return safeD(RADIUS, 0.33); }
    public static double rimMin() { return safeD(RIM_MIN, 0.95); }
    public static double rimMax() { return safeD(RIM_MAX, 1.2); }
    public static double clearance() { return safeD(CLEARANCE, 1.05); }
    public static int tries() { return safe(TRIES, 24); }
    public static int rimSamples() { return safe(SAMPLES, 4); }
    public static double settleReach() { return safeD(REACH, 1.5); }
    public static int checkTicks() { return safe(CHECK, 100); }
    public static int appearDistance() { return safe(APPEAR, 160); }
    public static double renderScale() { return safeD(SCALE, 0.25); }
    public static double health() { return safeD(HEALTH, 24.0); }
    public static double speed() { return safeD(SPEED, 0.35); }
    public static double fleeSpeed() { return safeD(FLEE_SPEED, 0.75); }
    public static int startleTicks() { return safe(STARTLE, 14); }
    public static double pounceChance() { return safeD(POUNCE, 0.04); }
    public static double napChance() { return safeD(NAP, 0.03); }
    public static int napAfter() { return safe(NAP_AFTER, 100); }
    public static int napTicks() { return safe(NAP_TICKS, 600); }
    public static double begRange() { return safeD(BEG_RANGE, 14.0); }
    public static int begEvery() { return safe(BEG_EVERY, 110); }
    public static int pounceEvery() { return safe(POUNCE_EVERY, 300); }
    public static int pounceRange() { return safe(POUNCE_RANGE, 12); }
    public static int watchDistance() { return safe(WATCH_DISTANCE, 40); }
    public static int fleeDistance() { return safe(FLEE_DISTANCE, 20); }
    public static int circleRadius() { return safe(CIRCLE, 22); }
    public static int roamRadius() { return safe(ROAM, 56); }
    public static int glideHeightMin() { return safe(HEIGHT_MIN, 12); }
    public static int glideHeightMax() { return Math.max(glideHeightMin(), safe(HEIGHT_MAX, 28)); }
    public static int glideMin() { return safe(GLIDE_MIN, 400); }
    public static int glideMax() { return Math.max(glideMin(), safe(GLIDE_MAX, 1200)); }
    public static int perchMin() { return safe(PERCH_MIN, 300); }
    public static int perchMax() { return Math.max(perchMin(), safe(PERCH_MAX, 900)); }
    public static int angerTicks() { return safe(ANGER, 900); }
    public static int callDistance() { return safe(CALL, 112); }
    public static int mournTicks() { return safe(MOURN, 110); }
    public static int leaveTicks() { return safe(LEAVE, 200); }
    public static int posts() { return safe(POSTS, 3); }
    public static int fedCalmTicks() { return safe(FED_CALM, 2400); }
    public static int fedShedTicks() { return safe(FED_SHED, 24000); }
    public static int xp() { return safe(XP, 10); }

    public static long ageStepTicks() { return Math.round(safeD(STEP_DAYS, 8.0) * 24000L); }
    public static int ageSteps() { return safe(STEPS, 3); }
    public static int ageCheckTicks() { return safe(AGE_CHECK, 100); }

    public static DragonAge.Params youngAdult() {
        return new DragonAge.Params(safeD(Y_SCALE, 0.92), safeD(Y_SPEED, 1.15), safeD(Y_BREATH, 0.7), safeD(Y_SIZE, 0.85));
    }

    public static DragonAge.Params old() {
        return new DragonAge.Params(safeD(O_SCALE, 1.08), safeD(O_SPEED, 0.85), safeD(O_BREATH, 1.5), safeD(O_SIZE, 1.3));
    }

    /** What age step {@code step} does to a dragon. */
    public static DragonAge.Params params(int step) {
        return DragonAge.Params.at(step, ageSteps(), youngAdult(), old());
    }
}
