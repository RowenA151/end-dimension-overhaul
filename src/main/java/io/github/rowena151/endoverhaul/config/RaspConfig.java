package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** The Rasp (docs/22), the Moult's gliding lizard. In {@link EndOverhaulConfig}'s STARTUP spec under {@code rasp}. */
public final class RaspConfig {
    private RaspConfig() {}

    private static ModConfigSpec.IntValue CAP, INTERVAL, MIN, MAX, GROUP_MIN, GROUP_MAX, XP, STAY_MIN, STAY_MAX, GLIDE_RANGE, WARY, DRAGON_RANGE, GROOM_TICKS, GROOM_HELP, MEAL, MEAL_MAX, MEND_TICKS, LET_GO;
    private static ModConfigSpec.DoubleValue CHANCE, HEALTH, CRAWL, GLIDE, RUNS, GROOMS;

    private static ModConfigSpec.IntValue ALARM;
    private static ModConfigSpec.IntValue TEMPT;
    private static ModConfigSpec.DoubleValue TEMPT_CLOSE;
    private static ModConfigSpec.IntValue GROOMERS;
    private static ModConfigSpec.DoubleValue GROOMED_SHED;
    private static ModConfigSpec.IntValue HEALS, COMPANY, SHOW, SHOW_COOLDOWN, TAGS, NAP, NAP_TICKS, RIDE_RANGE, RIDE_TICKS, LOOK;
    private static ModConfigSpec.DoubleValue RIDE_CHANCE, RIDE_SCALE;

    static void define(ModConfigSpec.Builder b) {
        b.comment("The Rasp: a small gliding lizard of the Moult. It clings to anything, scrapes loose skin off resting Veilwings and, fed Dragon Slough, rides on your back and mends your Elytra.").push("rasp");
        CAP = b.comment("Most near one player in a Moult.").defineInRange("cap", 8, 0, 64);
        INTERVAL = b.comment("Ticks between spawn tries near each player in the sky.").defineInRange("spawnInterval", 100, 1, 24000);
        CHANCE = b.comment("Chance per try (0: none spawn).").defineInRange("spawnChance", 0.6, 0.0, 1.0);
        MIN = b.comment("Nearest (sideways) to a player they appear.").defineInRange("spawnMin", 24, 8, 200);
        MAX = b.comment("Farthest (sideways) from a player they appear.").defineInRange("spawnMax", 72, 8, 240);
        GROUP_MIN = b.comment("Fewest that come together.").defineInRange("groupMin", 2, 1, 16);
        GROUP_MAX = b.comment("Most that come together.").defineInRange("groupMax", 3, 1, 16);
        HEALTH = b.comment("Health.").defineInRange("health", 8.0, 1.0, 1024.0);
        XP = b.comment("Experience it drops.").defineInRange("xp", 1, 0, 1000);
        CRAWL = b.comment("Blocks a tick it runs at over a surface.").defineInRange("crawlSpeed", 0.22, 0.01, 1.0);
        GLIDE = b.comment("Blocks a tick it glides at.").defineInRange("glideSpeed", 0.55, 0.05, 3.0);
        GLIDE_RANGE = b.comment("Blocks from its place it looks for one to glide to.").defineInRange("glideRange", 36, 6, 96);
        STAY_MIN = b.comment("Fewest ticks it lies still between two runs or glides.").defineInRange("stayMin", 50, 1, 24000);
        STAY_MAX = b.comment("Most ticks it lies still.").defineInRange("stayMax", 220, 1, 24000);
        RUNS = b.comment("Share of its moves that are a run along the surface rather than a glide.").defineInRange("runShare", 0.7, 0.0, 1.0);
        WARY = b.comment("Blocks within which a player sends it off (in Creative, sneaking, holding Dragon Slough or being its friend: never; 0: never at all).").defineInRange("waryRange", 5, 0, 32);
        DRAGON_RANGE = b.comment("Blocks within which it goes to a Veilwing at rest (0: never).").defineInRange("dragonRange", 48, 0, 96);
        GROOMS = b.comment("Chance per look about that it goes.").defineInRange("dragonChance", 0.6, 0.0, 1.0);
        GROOM_TICKS = b.comment("Ticks it works on one before it leaves.").defineInRange("groomTicks", 500, 20, 24000);
        GROOM_HELP = b.comment("Ticks of the Veilwing's own rubbing (skyLayer.moult.moultTicks) that each second of a Rasp's work is worth.").defineInRange("groomHelp", 40, 0, 72000);
        MEAL = b.comment("Durability one Dragon Slough lets it mend on the wings you wear.").defineInRange("mealMends", 120, 0, 100000);
        MEAL_MAX = b.comment("Most it can have eaten ahead, in durability.").defineInRange("mealMax", 480, 1, 100000);
        MEND_TICKS = b.comment("Ticks per point it mends.").defineInRange("mendTicks", 30, 1, 24000);
        ALARM = b.comment("Blocks round a startled one within which the others take off too.").defineInRange("alarmRange", 6, 0, 32);
        TEMPT = b.comment("Blocks within which one comes to a player holding what it eats.").defineInRange("temptRange", 12, 0, 32);
        TEMPT_CLOSE = b.comment("How near to the player's eyes it comes for it (0: it stays where it is and waits).").defineInRange("temptClose", 3.0, 0.0, 8.0);
        GROOMERS = b.comment("Most that work on one Veilwing at once.").defineInRange("groomers", 2, 0, 8);
        GROOMED_SHED = b.comment("Chance that a Veilwing groomed for a whole moult's worth (moultTicks) leaves a Dragon Scale with its skin.").defineInRange("groomedShedChance", 1.0, 0.0, 1.0);
        HEALS = b.comment("Health one Dragon Slough gives it back.").defineInRange("mealHeals", 4, 0, 1000);
        LET_GO = b.comment("Ticks you crouch and look straight up before it climbs off you.").defineInRange("letGoTicks", 20, 1, 1200);
        COMPANY = b.comment("Blocks within which it takes notice of another on the same face.").defineInRange("companyRange", 9, 1, 32);
        SHOW = b.comment("About how many ticks one with another near lets go by before the two show off to each other (0: never).").defineInRange("showInterval", 500, 0, 1728000);
        SHOW_COOLDOWN = b.comment("Ticks before it does so again.").defineInRange("showCooldown", 1000, 0, 1728000);
        TAGS = b.comment("How often the one that ran is caught before they stop (0: they don't chase each other).").defineInRange("tags", 4, 0, 64);
        NAP = b.comment("About how many ticks go by before it dozes off, beside another if there is one (0: never).").defineInRange("napInterval", 1200, 0, 1728000);
        NAP_TICKS = b.comment("Ticks it sleeps.").defineInRange("napTicks", 700, 1, 1728000);
        RIDE_RANGE = b.comment("Blocks within which it leaps onto a Skyray that flies by (0: never).").defineInRange("rideRange", 24, 0, 96);
        RIDE_CHANCE = b.comment("Chance per look about that it does.").defineInRange("rideChance", 0.35, 0.0, 1.0);
        RIDE_SCALE = b.comment("Smallest size of a Skyray that can carry one.").defineInRange("rideScale", 1.2, 0.0, 16.0);
        RIDE_TICKS = b.comment("Ticks it rides before it looks for somewhere to get off.").defineInRange("rideTicks", 500, 0, 1728000);
        LOOK = b.comment("Blocks over it at which it notices a dragon going by (0: never).").defineInRange("lookHeight", 48, 0, 256);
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

    public static int cap() { return i(CAP, 8); }
    public static int interval() { return i(INTERVAL, 100); }
    public static double chance() { return d(CHANCE, 0.6); }
    public static int spawnMin() { return i(MIN, 24); }
    public static int spawnMax() { return i(MAX, 72); }
    public static int groupMin() { return i(GROUP_MIN, 2); }
    public static int groupMax() { return i(GROUP_MAX, 3); }
    public static double health() { return d(HEALTH, 8); }
    public static int xp() { return i(XP, 1); }
    public static double crawl() { return d(CRAWL, 0.22); }
    public static double glide() { return d(GLIDE, 0.55); }
    public static int glideRange() { return i(GLIDE_RANGE, 36); }
    public static int stayMin() { return i(STAY_MIN, 50); }
    public static int stayMax() { return Math.max(stayMin(), i(STAY_MAX, 220)); }
    public static double runShare() { return d(RUNS, 0.7); }
    public static int wary() { return i(WARY, 5); }
    public static int dragonRange() { return i(DRAGON_RANGE, 48); }
    public static double dragonChance() { return d(GROOMS, 0.6); }
    public static int groomTicks() { return i(GROOM_TICKS, 500); }
    public static int groomHelp() { return i(GROOM_HELP, 40); }
    public static int meal() { return i(MEAL, 120); }
    public static int mealMax() { return i(MEAL_MAX, 480); }
    public static int mendTicks() { return i(MEND_TICKS, 30); }
    public static int letGo() { return i(LET_GO, 20); }

    public static int alarm() {
        return ALARM.get();
    }

    public static int tempt() {
        return TEMPT.get();
    }

    public static double temptClose() {
        return TEMPT_CLOSE.get();
    }

    public static int groomers() {
        return GROOMERS.get();
    }

    public static double groomedShed() {
        return GROOMED_SHED.get();
    }

    public static int heals() {
        return HEALS.get();
    }
    public static int companyRange() { return i(COMPANY, 9); }
    public static int showInterval() { return i(SHOW, 500); }
    public static int showCooldown() { return i(SHOW_COOLDOWN, 1000); }
    public static int tags() { return i(TAGS, 4); }
    public static int napInterval() { return i(NAP, 1200); }
    public static int napTicks() { return i(NAP_TICKS, 700); }
    public static int rideRange() { return i(RIDE_RANGE, 24); }
    public static double rideChance() { return d(RIDE_CHANCE, 0.35); }
    public static double rideScale() { return d(RIDE_SCALE, 1.2); }
    public static int rideTicks() { return i(RIDE_TICKS, 500); }
    public static int lookHeight() { return i(LOOK, 48); }
}
