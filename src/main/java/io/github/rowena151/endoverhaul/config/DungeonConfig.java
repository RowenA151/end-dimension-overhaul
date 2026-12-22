package io.github.rowena151.endoverhaul.config;

import io.github.rowena151.endoverhaul.dungeon.TrialRun;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The repeatable dungeons (change plan, Dec 21): the Trial Core's run (timer, waves, per-player cooldown), the Trial
 * Vault and the dungeon key. In {@link EndOverhaulConfig}'s STARTUP spec under {@code dungeons}; kept in its own class so
 * the big config file only gains a line. The themes (waves and loot per biome and life) are data:
 * {@code data/<ns>/dungeon_themes/*.json}.
 */
public final class DungeonConfig {
    private DungeonConfig() {}

    private static ModConfigSpec.BooleanValue ON, FIRST_KEY, WILD, WILD_KEYS, DRESS;
    private static ModConfigSpec.IntValue RUN_SECONDS, WAVE_DELAY, COOLDOWN_MINUTES, CLEAR_REST, FAIL_REST, ARENA, SPAWN_MIN, SPAWN_MAX, LEASH, ABANDON,
            WAVE_CAP, VAULT_SEARCH, ISLAND_RADIUS, CAVE_REACH, CAVE_DEPTH, CAVE_STEP, HAZARD_TICKS, BLINK_RANGE, BLINK_REARM, BEAM_INTERVAL, BEAM_WARN,
            SKIRT, TERRACE_STEP, GROUND_STEP, WILD_SPACING, WILD_TRIES, WILD_CAVE_CELLS, WILD_CLEAR, WILD_EYRIE, WILD_CENTRE, BLINK_WINDUP, BEAM_SHOW,
            DRESS_HEIGHT, RENDER_DISTANCE;
    private static ModConfigSpec.DoubleValue KEYED_FACTOR, KEYED_HEALTH, ALIVE_LIFE, CAVE_SHARE, BLINK_RADIUS, BEAM_WIDTH, BEAM_PUSH, BEAM_LIFT, BEAM_OFFSET, BEAM_HEIGHT,
            EDGE_WOBBLE, WEAR, RUBBLE, BROKEN_PILLARS, DRESS_LIGHTS, DRESS_LIGHTS_QUIET, SHAFT, SPILL;
    private static ModConfigSpec.ConfigValue<String> COMMON_LOOT, KEYED_LOOT;

    /** Defines the section; called while the STARTUP spec is built. */
    static void define(ModConfigSpec.Builder b) {
        b.comment("The repeatable dungeons (change plan, Dec 21), on the Trial Chamber model: right-click a dungeon's Trial Core to start a",
                "run (holding a Threshold Key makes it keyed: more creatures, tougher, better loot, and the key is used up). The run's waves",
                "come against one clock; clear them all and the Trial Vault opens once for each player who fought, who then waits out a",
                "cooldown at that dungeon. Which waves and loot a run gets comes from the theme table (data/<ns>/dungeon_themes) by the",
                "biome under the core (or a cave under or near its island) and the dragon life there.").push("dungeons");
        ON = b.comment("Whether Trial Cores start runs at all.").define("enabled", true);
        RUN_SECONDS = b.comment("Seconds a whole run has to clear every wave before it fails.").defineInRange("runSeconds", 360, 10, 7200);
        WAVE_DELAY = b.comment("Ticks between one wave falling and the next coming.").defineInRange("waveDelayTicks", 60, 0, 1200);
        COOLDOWN_MINUTES = b.comment("Minutes (game time) a player waits after clearing a dungeon before they can start it or be paid by its vault again.")
                .defineInRange("cooldownMinutes", 30, 0, 10080);
        CLEAR_REST = b.comment("Seconds a core rests after a cleared run before anyone (off cooldown) may start it again.").defineInRange("clearRestSeconds", 10, 0, 3600);
        FAIL_REST = b.comment("Seconds a core rests after a failed run.").defineInRange("failRestSeconds", 30, 0, 3600);
        ARENA = b.comment("Blocks round the core that count as its arena: players in it join the run; with none left a while the run fails.")
                .defineInRange("arenaRadius", 16, 4, 64);
        SPAWN_MIN = b.comment("Nearest to the core (blocks) a wave's creature comes in.").defineInRange("spawnRadiusMin", 4, 1, 32);
        SPAWN_MAX = b.comment("Farthest from the core (blocks) a wave's creature comes in.").defineInRange("spawnRadiusMax", 9, 1, 48);
        LEASH = b.comment("A wave's creature that strays this far from the core is brought back into the arena.").defineInRange("leashRadius", 28, 8, 128);
        ABANDON = b.comment("Seconds a run lasts with no living fighter in the arena before it fails.").defineInRange("abandonSeconds", 20, 1, 600);
        WAVE_CAP = b.comment("Most creatures one wave sends, whatever the theme and a keyed run ask.").defineInRange("waveCap", 16, 1, 64);
        KEYED_FACTOR = b.comment("A keyed run sends this many times each wave's creatures (rounded up).").defineInRange("keyedMobFactor", 1.5, 1.0, 5.0);
        KEYED_HEALTH = b.comment("A keyed run's creatures get this much more max health (0.5: +50%).").defineInRange("keyedHealthBonus", 0.5, 0.0, 10.0);
        ALIVE_LIFE = b.comment("Dragon life (0..1) at the core from which a run takes its biome's alive themes; below it, the quiet ones.")
                .defineInRange("aliveLife", 0.25, 0.0, 1.0);
        COMMON_LOOT = b.comment("Loot table every vault opening rolls besides its theme's (empty: none).")
                .define("commonLoot", "endoverhaul:dungeon/common", o -> o instanceof String s && (s.isEmpty() || ResourceLocation.tryParse(s) != null));
        KEYED_LOOT = b.comment("Loot table a keyed run's vault opening rolls on top (empty: none).")
                .define("keyedLoot", "endoverhaul:dungeon/keyed", o -> o instanceof String s && (s.isEmpty() || ResourceLocation.tryParse(s) != null));
        FIRST_KEY = b.comment("Whether a player's first cleared dungeon always pays out a Threshold Key (the key the arrival room's dragon portal asks for).")
                .define("firstClearKey", true);
        VAULT_SEARCH = b.comment("Blocks round a core its Trial Vaults are looked for in when a run is cleared (with none, the core pays out itself).")
                .defineInRange("vaultSearch", 16, 1, 48);
        ISLAND_RADIUS = b.comment("Radius of an offshoot dungeon's arena island, blocks (world gen; the offshoot gates themselves are riftExtras.*).")
                .defineInRange("islandRadius", 12, 8, 20);
        CAVE_REACH = b.comment("Blocks round a Trial Core (sideways) searched for a cave biome under or near its island, whose dungeon theme a share of",
                "its runs then take (the Chime Warren, Lantern Crypt, Upturned, Drowned Reliquary); 0: cave themes never come up.")
                .defineInRange("caveThemeReach", 96, 0, 256);
        CAVE_DEPTH = b.comment("Blocks under a Trial Core searched for a cave biome (never below the deep layer's top, which lies under everything).")
                .defineInRange("caveThemeDepth", 112, 8, 320);
        CAVE_STEP = b.comment("Blocks between the columns (and heights) sampled in that search.").defineInRange("caveThemeStep", 12, 4, 32);
        CAVE_SHARE = b.comment("Share of runs at a dungeon with a cave near it that take the cave's theme (the rest take the biome's own).")
                .defineInRange("caveThemeShare", 0.6, 0.0, 1.0);
        HAZARD_TICKS = b.comment("Ticks between checks of an arena's traps (blink traps and pushing beams, for themes that have them).")
                .defineInRange("hazardTicks", 2, 1, 20);
        BLINK_RADIUS = b.comment("Blocks from a blink trap's middle a player sets it off.").defineInRange("blinkTrapRadius", 1.0, 0.3, 4.0);
        BLINK_RANGE = b.comment("Farthest (blocks) a blink trap throws a player, like a chorus fruit.").defineInRange("blinkRange", 8, 2, 32);
        BLINK_REARM = b.comment("Seconds a blink trap stays spent before it can blink again.").defineInRange("blinkRearmSeconds", 6, 0, 600);
        BEAM_INTERVAL = b.comment("Seconds between one pushing beam firing and the next starting to glow.").defineInRange("beamIntervalSeconds", 7, 1, 600);
        BEAM_WARN = b.comment("Ticks a pushing beam glows along its line before it fires.").defineInRange("beamWarnTicks", 40, 0, 400);
        BEAM_WIDTH = b.comment("Blocks either side of a pushing beam's line a player is caught by it.").defineInRange("beamWidth", 1.25, 0.25, 8.0);
        BEAM_PUSH = b.comment("Sideways speed a pushing beam gives a caught player, away from the core (blocks a tick).").defineInRange("beamPush", 1.6, 0.0, 6.0);
        BEAM_LIFT = b.comment("Upward speed a pushing beam gives a caught player (blocks a tick).").defineInRange("beamLift", 0.35, 0.0, 2.0);
        BEAM_OFFSET = b.comment("Farthest a pushing beam's line passes from the core, as a share of the arena's radius.").defineInRange("beamOffset", 0.5, 0.0, 1.0);
        BEAM_HEIGHT = b.comment("Blocks over the arena's floor a pushing beam reaches: it is drawn that tall, and a player jumping or gliding over it is not caught.")
                .defineInRange("beamHeight", 2.6, 0.5, 16.0);
        SKIRT = b.comment("Width (blocks) of an arena's broken rim, where the floor steps down into the island's own ground (world gen).")
                .defineInRange("arenaSkirt", 5, 0, 10);
        TERRACE_STEP = b.comment("Height of each step of that rim's terraces, blocks (world gen).").defineInRange("arenaTerraceStep", 2, 1, 6);
        GROUND_STEP = b.comment("Blocks between the samples of the island's ground taken round an arena when it is planned (blended between; world gen).")
                .defineInRange("arenaGroundStep", 4, 1, 16);
        EDGE_WOBBLE = b.comment("How ragged an arena's outline is, as a share of its radius (world gen).").defineInRange("arenaEdgeWobble", 0.16, 0.0, 0.4);
        WEAR = b.comment("Share of an arena's floor worn: cracked, crumbled or grown over by the island's own ground (world gen).")
                .defineInRange("arenaWear", 0.22, 0.0, 1.0);
        RUBBLE = b.comment("Chance a column of an arena's rim carries rubble or the biome's dressing (world gen).").defineInRange("arenaRubble", 0.12, 0.0, 1.0);
        BROKEN_PILLARS = b.comment("Share of an arena's rim pillars that stand broken, their tops fallen beside them (world gen).")
                .defineInRange("arenaBrokenPillars", 0.35, 0.0, 1.0);
        DRESS = b.comment("Whether each theme's arena is built in its own layout and dressing (hanging roosts, crystal spires, chains, giant caps ...);",
                "false: every arena is the plain worn one in its biome's stone (world gen).").define("arenaDressing", true);
        DRESS_HEIGHT = b.comment("Blocks over an arena's floor its dressing may build, and the arena clears of terrain (world gen).")
                .defineInRange("arenaDressingHeight", 15, 9, 32);
        DRESS_LIGHTS = b.comment("Share of an arena dressing's lamps lit where the dragon life there is over aliveLife (world gen).")
                .defineInRange("arenaLightsAlive", 1.0, 0.0, 1.0);
        DRESS_LIGHTS_QUIET = b.comment("Share of an arena dressing's lamps lit in the quiet End (world gen).").defineInRange("arenaLightsQuiet", 0.45, 0.0, 1.0);
        WILD = b.comment("Whether free-standing arenas generate: one per wildSpacing square, no gate to it, the thirteen looks dealt over the squares so",
                "that every one lies within about three squares of anywhere (world gen; /locate structure endoverhaul:wild_dungeon).").define("wild", true);
        WILD_KEYS = b.comment("Whether a free-standing arena's vault may pay a Threshold Key (first clear or loot). Off: the key to the dragon is earned past the",
                "satellites' gates, not at whatever arena is nearest.").define("wildPaysKeys", false);
        WILD_SPACING = b.comment("One free-standing arena per square of this many End blocks (a whole number of chunks).").defineInRange("wildSpacing", 3200, 640, 20000);
        WILD_TRIES = b.comment("Spots tried in a square for one on the look's own ground (its biome); with none, any land it met is taken.")
                .defineInRange("wildTries", 4000, 1, 20000);
        WILD_CAVE_CELLS = b.comment("Cave cells looked through in a square for a hollow of the look's own kind, whose mouth the arena then stands beside.")
                .defineInRange("wildCaveCells", 160, 0, 4000);
        WILD_CLEAR = b.comment("Blocks a free-standing arena keeps clear of cities, relays, Keeper dungeons, gates, First wells and Big Spires.")
                .defineInRange("wildClearance", 24, 0, 256);
        WILD_EYRIE = b.comment("End blocks a free-standing arena keeps from an Eyrie.").defineInRange("wildEyrieClearance", 480, 0, 4000);
        WILD_CENTRE = b.comment("End blocks a free-standing arena keeps from the End's middle (the main island and its void).")
                .defineInRange("wildFromCentre", 1200, 0, 20000);
        BLINK_WINDUP = b.comment("Ticks between a player stepping on a blink trap and the blink: its ring closes and hums meanwhile, and stepping off in time",
                "saves them (0: at once).").defineInRange("blinkWindupTicks", 14, 0, 100);
        BEAM_SHOW = b.comment("Ticks a pushing beam stays drawn, bright, after it fires (it shoves only as it fires).").defineInRange("beamShowTicks", 10, 1, 60);
        RENDER_DISTANCE = b.comment("Blocks away a Trial Core's and Trial Vault's moving, glowing parts are drawn (client side; past it only their stone shows).")
                .defineInRange("trialRenderDistance", 96, 16, 256);
        SHAFT = b.comment("Height (blocks) of the column of light over a Trial Core while a trial runs; about two thirds of it while one waits (client side; 0: none).")
                .defineInRange("trialShaftHeight", 4.0, 0.0, 32.0);
        SPILL = b.comment("How far (blocks) light spills out of a Trial Vault that owes you an opening (client side; 0: none).")
                .defineInRange("trialSpillLength", 1.6, 0.0, 8.0);
        b.pop();
    }

    private static <T> T get(ModConfigSpec.ConfigValue<T> v, T fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static boolean enabled() { return get(ON, true); }
    public static int runTicks() { return get(RUN_SECONDS, 360) * 20; }
    public static int waveDelayTicks() { return get(WAVE_DELAY, 60); }
    public static int cooldownTicks() { return get(COOLDOWN_MINUTES, 30) * 60 * 20; }
    public static int clearRestTicks() { return get(CLEAR_REST, 10) * 20; }
    public static int failRestTicks() { return get(FAIL_REST, 30) * 20; }
    public static int arenaRadius() { return get(ARENA, 16); }
    public static int spawnRadiusMin() { return Math.min(get(SPAWN_MIN, 4), get(SPAWN_MAX, 9)); }
    public static int spawnRadiusMax() { return Math.max(get(SPAWN_MIN, 4), get(SPAWN_MAX, 9)); }
    public static int leashRadius() { return get(LEASH, 28); }
    public static int abandonTicks() { return get(ABANDON, 20) * 20; }
    public static int waveCap() { return get(WAVE_CAP, 16); }
    public static double keyedMobFactor() { return get(KEYED_FACTOR, 1.5); }
    public static double keyedHealthBonus() { return get(KEYED_HEALTH, 0.5); }
    public static double aliveLife() { return get(ALIVE_LIFE, 0.25); }
    public static String commonLoot() { return get(COMMON_LOOT, "endoverhaul:dungeon/common"); }
    public static String keyedLoot() { return get(KEYED_LOOT, "endoverhaul:dungeon/keyed"); }
    public static boolean firstClearKey() { return get(FIRST_KEY, true); }
    public static int vaultSearch() { return get(VAULT_SEARCH, 16); }
    public static int islandRadius() { return get(ISLAND_RADIUS, 12); }
    public static int caveThemeReach() { return get(CAVE_REACH, 96); }
    public static int caveThemeDepth() { return get(CAVE_DEPTH, 112); }
    public static int caveThemeStep() { return get(CAVE_STEP, 12); }
    public static double caveThemeShare() { return get(CAVE_SHARE, 0.6); }
    public static int hazardTicks() { return get(HAZARD_TICKS, 2); }
    public static double blinkTrapRadius() { return get(BLINK_RADIUS, 1.0); }
    public static int blinkRange() { return get(BLINK_RANGE, 8); }
    public static int blinkRearmTicks() { return get(BLINK_REARM, 6) * 20; }
    public static int beamIntervalTicks() { return get(BEAM_INTERVAL, 7) * 20; }
    public static int beamWarnTicks() { return get(BEAM_WARN, 40); }
    public static double beamWidth() { return get(BEAM_WIDTH, 1.25); }
    public static double beamPush() { return get(BEAM_PUSH, 1.6); }
    public static double beamLift() { return get(BEAM_LIFT, 0.35); }
    public static double beamHeight() { return get(BEAM_HEIGHT, 2.6); }
    public static double beamOffset() { return get(BEAM_OFFSET, 0.5); }
    public static int arenaSkirt() { return get(SKIRT, 5); }
    public static int arenaTerraceStep() { return get(TERRACE_STEP, 2); }
    public static int arenaGroundStep() { return get(GROUND_STEP, 4); }
    public static double arenaEdgeWobble() { return get(EDGE_WOBBLE, 0.16); }
    public static double arenaWear() { return get(WEAR, 0.22); }
    public static double arenaRubble() { return get(RUBBLE, 0.12); }
    public static int trialRenderDistance() { return get(RENDER_DISTANCE, 96); }
    public static double trialShaftHeight() { return get(SHAFT, 4.0); }
    public static double trialSpillLength() { return get(SPILL, 1.6); }
    public static double arenaBrokenPillars() { return get(BROKEN_PILLARS, 0.35); }

    public static boolean arenaDressing() { return get(DRESS, true); }
    public static int arenaDressingHeight() { return get(DRESS_HEIGHT, 15); }
    /** Share of a dressing's lamps lit, by whether life is over {@link #aliveLife}. */
    public static double arenaLights(boolean alive) { return alive ? get(DRESS_LIGHTS, 1.0) : get(DRESS_LIGHTS_QUIET, 0.45); }
    public static boolean wildEnabled() { return get(WILD, true); }
    public static boolean wildPaysKeys() { return get(WILD_KEYS, false); }
    /** The free-standing arenas' square in whole chunks. */
    public static int wildSpacingChunks() { return Math.max(40, get(WILD_SPACING, 3200) / 16); }
    public static int wildTries() { return get(WILD_TRIES, 4000); }
    public static int wildCaveCells() { return get(WILD_CAVE_CELLS, 160); }
    public static int wildClearance() { return get(WILD_CLEAR, 24); }
    public static int wildEyrieClear() { return get(WILD_EYRIE, 480); }
    public static int wildFromCentre() { return get(WILD_CENTRE, 1200); }
    public static int blinkWindupTicks() { return get(BLINK_WINDUP, 14); }
    public static int beamShowTicks() { return get(BEAM_SHOW, 10); }

    /** The run's rules from the config. */
    public static TrialRun.Rules rules() {
        return new TrialRun.Rules(runTicks(), cooldownTicks(), clearRestTicks(), failRestTicks());
    }
}
