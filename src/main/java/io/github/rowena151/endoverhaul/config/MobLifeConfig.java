package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * What the End's creatures do when nobody is fighting ({@code alive/}, Rowen 2026-12-22): herds, alarms, greetings, play,
 * sleep, curiosity, dread of dragons and small hunts. In {@link EndOverhaulConfig}'s STARTUP spec under {@code mobLife}.
 */
public final class MobLifeConfig {
    private MobLifeConfig() {}

    private static ModConfigSpec.BooleanValue ENABLED;
    private static ModConfigSpec.IntValue HERD_RANGE, HERD_SPREAD, HEAR_RANGE, NOTICE_TICKS, NOTICE_COOLDOWN, ALARM_COOLDOWN, CALL_INTERVAL, GREET_INTERVAL, GREET_COOLDOWN, PLAY_INTERVAL, PLAY_TICKS, CURIOUS_INTERVAL, CURIOUS_RANGE, CURIOUS_COOLDOWN, DOZE_AFTER, DOZE_INTERVAL, DOZE_TICKS, WAKE_RANGE, DREAD_RANGE, DREAD_TICKS, DREAD_COOLDOWN, SATED_TICKS, STALK_RANGE, MOTH_LIGHT_RANGE, MOTH_LIGHT_LEVEL, MOTH_LIGHT_CAP, POD_RANGE, BREACH_INTERVAL, POD_BOLT_TICKS, FROG_ANSWER_RANGE, FROG_HUSH_RANGE, FROG_HUSH_TICKS, ONLOOKER_HEAR_RANGE, ONLOOKER_GLANCE_TICKS, MOTE_SCATTER_RANGE, ENCOUNTER_COOLDOWN, WAKE_LOOK_TICKS, LITH_BREACH_INTERVAL, DEATH_LOOK_RANGE, GREET_TICKS, GREET_WAIT, HUNTER_SIGHT, DREAD_LOW, DREAD_HIGH, BOLT_TICKS, DUCK_RANGE, DUCK_TICKS, MOTH_DOZE_TICKS, CUBE_RIDE_TICKS, WYRM_DANCE_TICKS, WYRM_WELCOME_AFTER, LITH_WAIT_TICKS, LITH_WAIT_RANGE, LITH_GREET_RANGE, CUBE_COMPANY_RANGE, WYRM_DANCE_RANGE, WYRM_DANCE_RISE, FISH_NOTICE_RANGE, FISH_PLAY_INTERVAL, FISH_PLAY_SPREAD, FISH_SEEN, FISH_GREET_RANGE, FISH_PLAY_RANGE, FISH_LOOK_HEIGHT, FISH_START_COOLDOWN, FISH_LOOK_COOLDOWN, FOLK_SEEN, FOLK_NOTICE_RANGE, FOLK_START_COOLDOWN, FOLK_GREET_RANGE, FOLK_AWAY_RANGE, FOLK_MISS_TICKS, FOLK_HOME_RANGE, MANNERS_SEEN, MANNERS_NOTICE_RANGE, MANNERS_START_COOLDOWN, MANNERS_GREET_RANGE, RAIN_LOOK, SUNRISE, FIRE_RANGE, ANTIC_COOLDOWN, ANTIC_GAP, ANTIC_FORGET, ANTIC_CROWD, PASTIME_GAP, PASTIME_COOLDOWN, ANTIC_GRACE, ANTIC_WARN_COOLDOWN, GAZE_HOLDS, GAZE_TIRES;
    private static ModConfigSpec.DoubleValue YOUNG_CHANCE, ENCOUNTER_RATE, MOTE_SLEEPER_CHANCE, BOLT_SPEED, BREACH_POWER, FIRST_COMER_BOOST, MOTH_DOZE_CHANCE, WYRM_REST_COMPANY, KELP_LIFE, SHELF_LIFE, ANTIC_RATE, PASTIME_RATE, PASTIME_SIGHT;

    /** Defines the section; called while the STARTUP spec is built. */
    static void define(ModConfigSpec.Builder b) {
        b.comment("Creatures aware of each other, of you and of dragons overhead.").push("mobLife");
        ENABLED = b.comment("The whole of it. Off, each creature goes about alone as before.").define("enabled", true);
        ANTIC_RATE = b.comment("How often creatures do something of their own about a player who turns up, comes close, crouches twice, stares, jumps about or leaves, as a multiple (0: never).").defineInRange("anticRate", 1.0, 0.0, 100.0);
        ANTIC_COOLDOWN = b.comment("About how many ticks before one creature does the same thing again.").defineInRange("anticCooldown", 1800, 0, 720000);
        ANTIC_GAP = b.comment("Fewest ticks between two different ones by the same creature.").defineInRange("anticGap", 160, 0, 720000);
        ANTIC_FORGET = b.comment("Ticks out of its sight after which a player is new to it again.").defineInRange("anticForgetTicks", 2400, 20, 720000);
        ANTIC_GRACE = b.comment("Ticks a Crawler that has shown itself to somebody leaves them to back off in, before it goes for them.").defineInRange("anticGrace", 30, 0, 1200);
        ANTIC_WARN_COOLDOWN = b.comment("Ticks before a Shellless or a Shellward that made itself big at a player before going for them does so again.").defineInRange("anticWarnCooldown", 1200, 0, 720000);
        GAZE_HOLDS = b.comment("Ticks a look that is not its foe's takes to hold a Custodian still.").defineInRange("custodianLookHolds", 40, 0, 72000);
        GAZE_TIRES = b.comment("Ticks after which such a look no longer holds it.").defineInRange("custodianLookTires", 140, 0, 72000);
        ANTIC_CROWD = b.comment("Most of a kind that are at such a thing at once, near each other.").defineInRange("anticCrowd", 2, 1, 64);
        PASTIME_RATE = b.comment("How often creatures do something with themselves (look over an edge, scratch on a wall, poke at a flower), as a multiple (0: never).").defineInRange("pastimeRate", 1.0, 0.0, 100.0);
        PASTIME_GAP = b.comment("About how many ticks between two such things by the same creature.").defineInRange("pastimeGap", 160, 0, 720000);
        PASTIME_COOLDOWN = b.comment("About how many ticks before one creature does the same one again.").defineInRange("pastimeCooldown", 1500, 0, 720000);
        PASTIME_SIGHT = b.comment("Blocks within which a player must be for creatures to bother.").defineInRange("pastimeSight", 40.0, 0.0, 256.0);
        HERD_RANGE = b.comment("Blocks within which creatures of a kind count as one herd: they keep together, share alarms and answer calls.").defineInRange("herdRange", 16, 0, 48);
        HERD_SPREAD = b.comment("Blocks a herd member may be from the one that leads before it walks back to it.").defineInRange("herdSpread", 7, 2, 48);
        HEAR_RANGE = b.comment("Blocks within which a creature hears a block broken, a door, a landing (game event tag endoverhaul:startling) and turns to it (0: deaf).").defineInRange("hearRange", 12, 0, 48);
        NOTICE_TICKS = b.comment("Ticks it stares toward a sound.").defineInRange("noticeTicks", 45, 1, 600);
        NOTICE_COOLDOWN = b.comment("Fewest ticks between two sounds the same creature turns to.").defineInRange("noticeCooldown", 100, 0, 72000);
        ALARM_COOLDOWN = b.comment("Fewest ticks between two times an alarm sends the same creature running.").defineInRange("alarmCooldown", 200, 20, 72000);
        CALL_INTERVAL = b.comment("A creature calls to its kind about once in this many ticks, and one that hears it looks up and answers (0: never).").defineInRange("callInterval", 1200, 0, 720000);
        GREET_INTERVAL = b.comment("Two of a kind that are close and free walk up and greet each other about once in this many ticks (0: never).").defineInRange("greetInterval", 900, 0, 720000);
        GREET_COOLDOWN = b.comment("Fewest ticks between two greetings by the same creature.").defineInRange("greetCooldown", 2400, 0, 720000);
        PLAY_INTERVAL = b.comment("A young one starts a chase about once in this many ticks (0: never).").defineInRange("playInterval", 400, 0, 720000);
        PLAY_TICKS = b.comment("Ticks a chase lasts.").defineInRange("playTicks", 240, 20, 6000);
        CURIOUS_INTERVAL = b.comment("A curious creature comes to look at a player who stands still about once in this many ticks (0: never).").defineInRange("curiousInterval", 160, 0, 720000);
        CURIOUS_RANGE = b.comment("Blocks from which a curious creature comes over.").defineInRange("curiousRange", 12, 1, 48);
        CURIOUS_COOLDOWN = b.comment("Fewest ticks before the same creature is curious again.").defineInRange("curiousCooldown", 1800, 0, 720000);
        DOZE_AFTER = b.comment("Ticks without a disturbance before a creature may lie down to sleep (0: they never sleep).").defineInRange("dozeAfter", 1600, 0, 720000);
        DOZE_INTERVAL = b.comment("Once undisturbed for that long, it lies down about once in this many ticks.").defineInRange("dozeInterval", 500, 1, 720000);
        DOZE_TICKS = b.comment("Longest sleep, ticks (the shortest is a third of it).").defineInRange("dozeTicks", 2400, 60, 720000);
        WAKE_RANGE = b.comment("Blocks from which a player who is not sneaking wakes a sleeper.").defineInRange("wakeRange", 7, 0, 48);
        DREAD_RANGE = b.comment("Blocks to the side within which a dragon passing overhead makes small creatures freeze, curl up or dig in (0: never).").defineInRange("dreadRange", 36, 0, 128);
        DREAD_TICKS = b.comment("Longest they hold still for one, ticks.").defineInRange("dreadTicks", 140, 20, 6000);
        DREAD_COOLDOWN = b.comment("Fewest ticks before a dragon overhead stills the same creature again, so a herd under a nest still lives.").defineInRange("dreadCooldown", 3600, 0, 720000);
        SATED_TICKS = b.comment("Ticks a Seam Crawler that has caught small prey leaves the rest alone.").defineInRange("satedTicks", 6000, 0, 720000);
        STALK_RANGE = b.comment("Blocks from which a Seam Crawler with no player about goes after small prey (entity tag endoverhaul:crawler_prey; 0: never).").defineInRange("stalkRange", 12, 0, 48);
        MOTH_LIGHT_RANGE = b.comment("Blocks from which Chorus Moths come to a light, or their food, in a player's hand (0: never).").defineInRange("mothLightRange", 14, 0, 48);
        MOTH_LIGHT_LEVEL = b.comment("Least light a held block must give to draw a moth.").defineInRange("mothLightLevel", 7, 1, 15);
        MOTH_LIGHT_CAP = b.comment("Most moths round one player's light or food.").defineInRange("mothLightCap", 5, 0, 64);
        POD_RANGE = b.comment("Blocks within which Void Drifters swim as one pod (0: each alone).").defineInRange("podRange", 18, 0, 48);
        BREACH_INTERVAL = b.comment("A wild Void Drifter leaps clear of the tears about once in this many ticks, and its pod after it (0: never).").defineInRange("breachInterval", 2400, 0, 720000);
        POD_BOLT_TICKS = b.comment("Ticks a pod swims hard away when one of it is hurt.").defineInRange("podBoltTicks", 120, 0, 6000);
        FROG_ANSWER_RANGE = b.comment("Blocks from which Tear Frogs answer one that croaks (0: never).").defineInRange("frogAnswerRange", 16, 0, 48);
        FROG_HUSH_RANGE = b.comment("Blocks within which a player walking up, not sneaking, silences Tear Frogs and sends wild ones to the pool (0: never).").defineInRange("frogHushRange", 6, 0, 48);
        FROG_HUSH_TICKS = b.comment("Ticks they stay silent.").defineInRange("frogHushTicks", 160, 0, 72000);
        ONLOOKER_HEAR_RANGE = b.comment("Blocks from which an Onlooker turns to a noise (0: deaf).").defineInRange("onlookerHearRange", 40, 0, 96);
        ONLOOKER_GLANCE_TICKS = b.comment("Ticks an Onlooker looks at where a noise came from.").defineInRange("onlookerGlanceTicks", 50, 1, 600);
        MOTE_SCATTER_RANGE = b.comment("Blocks within which Void Motes are flung about by somebody running through them, or by a noise (0: never).").defineInRange("moteScatterRange", 3, 0, 16);
        DEATH_LOOK_RANGE = b.comment("Blocks within which Onlookers turn to the place where a great creature died.").defineInRange("deathLookRange", 48, 1, 128);
        BREACH_POWER = b.comment("How hard a Void Drifter leaps clear of the tears of its own accord, as a share of a ridden one's full leap.").defineInRange("breachPower", 0.28, 0.05, 1.0);
        FIRST_COMER_BOOST = b.comment("Scutters, Chorus Moths and Shardmoles: how many times likelier a group is to turn up while there are none of its kind near a player (1: no likelier).").defineInRange("firstComerBoost", 4.0, 1.0, 100.0);
        KELP_LIFE = b.comment("How alive the Void Kelp Forest is by itself, far from any dragon: Scutters come as often and Endermen as seldom as in a domain this alive (0: only a dragon counts).").defineInRange("kelpLife", 1.0, 0.0, 1.0);
        SHELF_LIFE = b.comment("The same for the Crystal Shelf, whose crystals need no dragon: its Shardmoles.").defineInRange("shelfLife", 0.7, 0.0, 1.0);
        ENCOUNTER_RATE = b.comment("How often creatures of different kinds that meet do something together, as a multiple (0: never).").defineInRange("encounterRate", 1.0, 0.0, 100.0);
        ENCOUNTER_COOLDOWN = b.comment("About how many ticks before the same creature does it again.").defineInRange("encounterCooldown", 4800, 0, 720000);
        RAIN_LOOK = b.comment("The End has no weather and no day. Where there is some: ticks one of its creatures stares up at the first drops of a rain before it goes to find a roof (0: rain is nothing to it).").defineInRange("rainLookTicks", 60, 0, 1200);
        SUNRISE = b.comment("Ticks one of the End's creatures stands and looks at the sun come up, once a day (0: never).").defineInRange("sunriseTicks", 160, 0, 1200);
        FIRE_RANGE = b.comment("Blocks from which one that means to sleep goes to a lit campfire to lie by it (0: never).").defineInRange("campfireRange", 8, 0, 16);
        LITH_BREACH_INTERVAL = b.comment("Under a passing Lith a Void Drifter leaps about once in this many ticks (0: no more than elsewhere).").defineInRange("lithBreachInterval", 240, 0, 720000);
        WAKE_LOOK_TICKS = b.comment("Ticks every Onlooker in range looks at the place where a great creature died (entity tag endoverhaul:watched_over; 0: never).").defineInRange("deathLookTicks", 300, 0, 72000);
        MOTE_SLEEPER_CHANCE = b.comment("Chance a drifting Void Mote's next stop is over a sleeping creature near it.").defineInRange("moteSleeperChance", 0.35, 0.0, 1.0);
        GREET_TICKS = b.comment("Ticks two that greet stand face to face.").defineInRange("greetTicks", 60, 1, 6000);
        GREET_WAIT = b.comment("Ticks they give each other to walk up before they let it be.").defineInRange("greetWait", 220, 20, 6000);
        HUNTER_SIGHT = b.comment("Blocks from which a herd member sees a hunter turn on it, and bolts.").defineInRange("hunterSight", 12, 0, 48);
        DREAD_LOW = b.comment("A dragon must be more than this many blocks above a creature to count as overhead.").defineInRange("dreadLow", 5, 0, 512);
        DREAD_HIGH = b.comment("And less than this many.").defineInRange("dreadHigh", 96, 1, 1024);
        BOLT_TICKS = b.comment("Longest a bolting creature runs, ticks.").defineInRange("boltTicks", 60, 20, 6000);
        BOLT_SPEED = b.comment("How fast it runs, times its walk.").defineInRange("boltSpeed", 1.4, 0.1, 4.0);
        YOUNG_CHANCE = b.comment("Chance one of a wild group is young, when a grown one of its kind is already there.").defineInRange("youngChance", 0.25, 0.0, 1.0);
        DUCK_RANGE = b.comment("Blocks within which End Brewers duck when one of them bursts out as an Ingestor (0: never).").defineInRange("duckRange", 10, 0, 48);
        DUCK_TICKS = b.comment("Ticks they stay down.").defineInRange("duckTicks", 32, 8, 600);
        MOTH_DOZE_CHANCE = b.comment("Chance a Chorus Moth that lands on a flower or an End Rod with nobody about sleeps there; twice that beside one that sleeps (0: never).").defineInRange("mothDozeChance", 0.35, 0.0, 1.0);
        MOTH_DOZE_TICKS = b.comment("Longest a moth sleeps, ticks (the shortest is a third of it).").defineInRange("mothDozeTicks", 1200, 60, 720000);
        CUBE_RIDE_TICKS = b.comment("Longest a small Tear Cube rides about on the back of one twice its size or more, ticks (0: never).").defineInRange("cubeRideTicks", 700, 0, 72000);
        WYRM_DANCE_TICKS = b.comment("Ticks two Wyrms that meet spiral up round each other (how often: greetInterval).").defineInRange("wyrmDanceTicks", 320, 40, 6000);
        CUBE_COMPANY_RANGE = b.comment("Blocks within which two Tear Cubes that cannot join look for each other's company.").defineInRange("cubeCompanyRange", 9, 1, 48);
        WYRM_DANCE_RANGE = b.comment("Blocks within which a Wyrm finds another to spiral up with.").defineInRange("wyrmDanceRange", 14, 1, 64);
        WYRM_DANCE_RISE = b.comment("Blocks they rise as they do.").defineInRange("wyrmDanceRise", 6, 0, 48);
        WYRM_REST_COMPANY = b.comment("How many times likelier a Wyrm goes to rest where another already sleeps (1: no likelier).").defineInRange("wyrmRestCompany", 3.0, 0.0, 100.0);
        WYRM_WELCOME_AFTER = b.comment("A tended Wyrm that has seen nobody for this many ticks comes down and circles whoever comes home (0: never).").defineInRange("wyrmWelcomeAfter", 2400, 0, 720000);
        LITH_WAIT_TICKS = b.comment("Longest a Lith about to leave waits for a player who is on the way to it, ticks (0: it waits for nobody).").defineInRange("lithWaitTicks", 160, 0, 6000);
        LITH_WAIT_RANGE = b.comment("Blocks from which it sees them coming.").defineInRange("lithWaitRange", 14, 1, 64);
        LITH_GREET_RANGE = b.comment("Blocks within which two Liths that pass greet each other (0: never).").defineInRange("lithGreetRange", 28, 0, 96);
        FISH_NOTICE_RANGE = b.comment("Blocks from which a skyfish or a fish of the Hanging Waters starts at a player who comes up, not sneaking (0: never).").defineInRange("fishNoticeRange", 7, 0, 48);
        FISH_PLAY_INTERVAL = b.comment("One of them starts a game about once in this many ticks (0: never).").defineInRange("fishPlayInterval", 2400, 0, 720000);
        FISH_PLAY_SPREAD = b.comment("Most of those beside it that join in.").defineInRange("fishPlaySpread", 4, 0, 40);
        FISH_SEEN = b.comment("Blocks within which somebody must be for the fish of the sky and the Hanging Waters to keep company at all.").defineInRange("fishSeenRange", 40, 0, 128);
        FISH_GREET_RANGE = b.comment("Blocks between two of them that greet (how often: greetInterval).").defineInRange("fishGreetRange", 5, 1, 48);
        FISH_PLAY_RANGE = b.comment("Blocks from one that starts a game to those that join in.").defineInRange("fishPlayRange", 6, 1, 48);
        FISH_LOOK_HEIGHT = b.comment("Blocks over them within which they look up at a player or something big that passes (0: never).").defineInRange("fishLookHeight", 18, 0, 64);
        FISH_START_COOLDOWN = b.comment("Fewest ticks between two times the same fish starts at somebody.").defineInRange("fishStartCooldown", 300, 0, 72000);
        FISH_LOOK_COOLDOWN = b.comment("Fewest ticks between two times it looks up.").defineInRange("fishLookCooldown", 900, 0, 72000);
        FOLK_SEEN = b.comment("Blocks within which somebody must be for the Yoked, Wicks and Stilled of the End Cities to keep company at all.").defineInRange("folkSeenRange", 40, 0, 128);
        FOLK_NOTICE_RANGE = b.comment("Blocks from which one of them starts at a stranger who walks up, not sneaking (0: never).").defineInRange("folkNoticeRange", 8, 0, 48);
        FOLK_START_COOLDOWN = b.comment("Fewest ticks between two times the same one starts at somebody.").defineInRange("folkStartCooldown", 600, 0, 72000);
        FOLK_GREET_RANGE = b.comment("Blocks between two of them that greet (how often: greetInterval; 0: never).").defineInRange("folkGreetRange", 7, 0, 48);
        FOLK_AWAY_RANGE = b.comment("Blocks beyond which the friend of a freed Yoked or Wick counts as gone.").defineInRange("folkAwayRange", 32, 1, 256);
        FOLK_MISS_TICKS = b.comment("Ticks they must have been gone for it to be glad when they come home (0: it never shows it).").defineInRange("folkMissTicks", 2400, 0, 720000);
        FOLK_HOME_RANGE = b.comment("Blocks from which it is.").defineInRange("folkHomeRange", 10, 1, 48);
        MANNERS_SEEN = b.comment("Blocks within which somebody must be for the First, Hollows, Peeled, Custodians, Threshold Keepers, Shellwards and Onlookers to look round at all.").defineInRange("mannersSeenRange", 40, 0, 128);
        MANNERS_NOTICE_RANGE = b.comment("Blocks from which one of them starts at a stranger who walks up, not sneaking (0: never).").defineInRange("mannersNoticeRange", 12, 0, 48);
        MANNERS_START_COOLDOWN = b.comment("Fewest ticks between two times the same one starts at a noise or at somebody (0: it never does).").defineInRange("mannersStartCooldown", 400, 0, 72000);
        MANNERS_GREET_RANGE = b.comment("Blocks between two of them that greet (how often: greetInterval; 0: never).").defineInRange("mannersGreetRange", 7, 0, 48);
        b.pop();
    }

    private static <T> T safe(ModConfigSpec.ConfigValue<T> v, T fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static boolean enabled() { return safe(ENABLED, true); }
    public static int herdRange() { return safe(HERD_RANGE, 16); }
    public static int herdSpread() { return safe(HERD_SPREAD, 7); }
    public static int hearRange() { return safe(HEAR_RANGE, 12); }
    public static int noticeTicks() { return safe(NOTICE_TICKS, 45); }
    public static int noticeCooldown() { return safe(NOTICE_COOLDOWN, 100); }
    public static int alarmCooldown() { return safe(ALARM_COOLDOWN, 200); }
    public static int callInterval() { return safe(CALL_INTERVAL, 1200); }
    public static int greetInterval() { return safe(GREET_INTERVAL, 900); }
    public static int greetCooldown() { return safe(GREET_COOLDOWN, 2400); }
    public static int playInterval() { return safe(PLAY_INTERVAL, 400); }
    public static int playTicks() { return safe(PLAY_TICKS, 240); }
    public static int curiousInterval() { return safe(CURIOUS_INTERVAL, 160); }
    public static int curiousRange() { return safe(CURIOUS_RANGE, 12); }
    public static int curiousCooldown() { return safe(CURIOUS_COOLDOWN, 1800); }
    public static int dozeAfter() { return safe(DOZE_AFTER, 1600); }
    public static int dozeInterval() { return safe(DOZE_INTERVAL, 500); }
    public static int dozeTicks() { return safe(DOZE_TICKS, 2400); }
    public static int wakeRange() { return safe(WAKE_RANGE, 7); }
    public static int dreadRange() { return safe(DREAD_RANGE, 36); }
    public static int dreadTicks() { return safe(DREAD_TICKS, 140); }
    public static int dreadCooldown() { return safe(DREAD_COOLDOWN, 3600); }
    public static int satedTicks() { return safe(SATED_TICKS, 6000); }
    public static int stalkRange() { return safe(STALK_RANGE, 12); }
    public static int mothLightRange() { return safe(MOTH_LIGHT_RANGE, 14); }
    public static int mothLightLevel() { return safe(MOTH_LIGHT_LEVEL, 7); }
    public static int mothLightCap() { return safe(MOTH_LIGHT_CAP, 5); }
    public static int podRange() { return safe(POD_RANGE, 18); }
    public static int breachInterval() { return safe(BREACH_INTERVAL, 2400); }
    public static int podBoltTicks() { return safe(POD_BOLT_TICKS, 120); }
    public static int frogAnswerRange() { return safe(FROG_ANSWER_RANGE, 16); }
    public static int frogHushRange() { return safe(FROG_HUSH_RANGE, 6); }
    public static int frogHushTicks() { return safe(FROG_HUSH_TICKS, 160); }
    public static int onlookerHearRange() { return safe(ONLOOKER_HEAR_RANGE, 40); }
    public static int onlookerGlanceTicks() { return safe(ONLOOKER_GLANCE_TICKS, 50); }
    public static int moteScatterRange() { return safe(MOTE_SCATTER_RANGE, 3); }
    public static int deathLookRange() { return safe(DEATH_LOOK_RANGE, 48); }
    public static double breachPower() { return safe(BREACH_POWER, 0.28); }
    public static double kelpLife() { return safe(KELP_LIFE, 1.0); }
    public static double shelfLife() { return safe(SHELF_LIFE, 0.7); }
    public static boolean anyOwnLife() { return kelpLife() > 0 || shelfLife() > 0; }
    public static double firstComerBoost() { return enabled() ? safe(FIRST_COMER_BOOST, 4.0) : 1; }
    public static double encounterRate() { return enabled() ? safe(ENCOUNTER_RATE, 1.0) : 0; }
    public static int encounterCooldown() { return safe(ENCOUNTER_COOLDOWN, 4800); }
    public static int lithBreachInterval() { return safe(LITH_BREACH_INTERVAL, 240); }
    public static int deathLookTicks() { return safe(WAKE_LOOK_TICKS, 300); }
    public static double moteSleeperChance() { return enabled() ? safe(MOTE_SLEEPER_CHANCE, 0.35) : 0; }
    public static int rainLookTicks() { return safe(RAIN_LOOK, 60); }
    public static int sunriseTicks() { return safe(SUNRISE, 160); }
    public static int campfireRange() { return safe(FIRE_RANGE, 8); }
    public static int greetTicks() { return safe(GREET_TICKS, 60); }
    public static int greetWait() { return safe(GREET_WAIT, 220); }
    public static int hunterSight() { return safe(HUNTER_SIGHT, 12); }
    public static int dreadLow() { return safe(DREAD_LOW, 5); }
    public static int dreadHigh() { return safe(DREAD_HIGH, 96); }
    public static int boltTicks() { return safe(BOLT_TICKS, 60); }
    public static double boltSpeed() { return safe(BOLT_SPEED, 1.4); }
    public static int duckRange() { return safe(DUCK_RANGE, 10); }
    public static int duckTicks() { return safe(DUCK_TICKS, 32); }
    public static double mothDozeChance() { return enabled() ? safe(MOTH_DOZE_CHANCE, 0.35) : 0; }
    public static int mothDozeTicks() { return safe(MOTH_DOZE_TICKS, 1200); }
    public static int cubeRideTicks() { return enabled() ? safe(CUBE_RIDE_TICKS, 700) : 0; }
    public static int wyrmDanceTicks() { return safe(WYRM_DANCE_TICKS, 320); }
    public static int cubeCompanyRange() { return safe(CUBE_COMPANY_RANGE, 9); }
    public static int wyrmDanceRange() { return safe(WYRM_DANCE_RANGE, 14); }
    public static int wyrmDanceRise() { return safe(WYRM_DANCE_RISE, 6); }
    public static double wyrmRestCompany() { return safe(WYRM_REST_COMPANY, 3.0); }
    public static int wyrmWelcomeAfter() { return safe(WYRM_WELCOME_AFTER, 2400); }
    public static int lithWaitTicks() { return enabled() ? safe(LITH_WAIT_TICKS, 160) : 0; }
    public static int lithWaitRange() { return safe(LITH_WAIT_RANGE, 14); }
    public static int lithGreetRange() { return enabled() ? safe(LITH_GREET_RANGE, 28) : 0; }
    public static int fishNoticeRange() { return safe(FISH_NOTICE_RANGE, 7); }
    public static int fishPlayInterval() { return safe(FISH_PLAY_INTERVAL, 2400); }
    public static int fishPlaySpread() { return safe(FISH_PLAY_SPREAD, 4); }
    public static int fishSeenRange() { return safe(FISH_SEEN, 40); }
    public static int fishGreetRange() { return safe(FISH_GREET_RANGE, 5); }
    public static int fishPlayRange() { return safe(FISH_PLAY_RANGE, 6); }
    public static int fishLookHeight() { return safe(FISH_LOOK_HEIGHT, 18); }
    public static int fishStartCooldown() { return safe(FISH_START_COOLDOWN, 300); }
    public static int fishLookCooldown() { return safe(FISH_LOOK_COOLDOWN, 900); }
    public static int folkSeenRange() { return safe(FOLK_SEEN, 40); }
    public static int folkNoticeRange() { return safe(FOLK_NOTICE_RANGE, 8); }
    public static int folkStartCooldown() { return safe(FOLK_START_COOLDOWN, 600); }
    public static int folkGreetRange() { return safe(FOLK_GREET_RANGE, 7); }
    public static int folkAwayRange() { return safe(FOLK_AWAY_RANGE, 32); }
    public static int folkMissTicks() { return safe(FOLK_MISS_TICKS, 2400); }
    public static int folkHomeRange() { return safe(FOLK_HOME_RANGE, 10); }
    public static int mannersSeenRange() { return safe(MANNERS_SEEN, 40); }
    public static int mannersNoticeRange() { return safe(MANNERS_NOTICE_RANGE, 12); }
    public static int mannersStartCooldown() { return safe(MANNERS_START_COOLDOWN, 400); }
    public static int mannersGreetRange() { return safe(MANNERS_GREET_RANGE, 7); }
    public static double youngChance() { return safe(YOUNG_CHANCE, 0.25); }
    public static double anticRate() { return enabled() ? safe(ANTIC_RATE, 1.0) : 0; }
    public static int anticCooldown() { return safe(ANTIC_COOLDOWN, 1800); }
    public static int anticGap() { return safe(ANTIC_GAP, 160); }
    public static int anticForgetTicks() { return safe(ANTIC_FORGET, 2400); }
    public static int anticGrace() { return safe(ANTIC_GRACE, 30); }
    public static int anticWarnCooldown() { return safe(ANTIC_WARN_COOLDOWN, 1200); }
    public static int custodianLookHolds() { return safe(GAZE_HOLDS, 40); }
    public static int custodianLookTires() { return safe(GAZE_TIRES, 140); }
    public static double pastimeRate() { return enabled() ? safe(PASTIME_RATE, 1.0) : 0; }
    public static int pastimeGap() { return safe(PASTIME_GAP, 160); }
    public static int pastimeCooldown() { return safe(PASTIME_COOLDOWN, 1500); }
    public static double pastimeSight() { return safe(PASTIME_SIGHT, 40.0); }
    public static int anticCrowd() { return safe(ANTIC_CROWD, 2); }
}
