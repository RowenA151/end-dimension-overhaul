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
    private static ModConfigSpec.IntValue RUN_SECONDS, WAVE_DELAY, COOLDOWN_MINUTES, CLEAR_REST, FAIL_REST, ARENA, SPAWN_MIN, SPAWN_MAX, LEASH, STUCK, ABANDON,
            WAVE_CAP, PARTY_MOST, VAULT_SEARCH, ISLAND_RADIUS, CAVE_REACH, CAVE_DEPTH, CAVE_STEP, HAZARD_TICKS, FALL_TICKS, HANG_SECONDS, HANG_REST, BLINK_RANGE, BLINK_REARM, VOLLEY_INTERVAL, VOLLEY_WAVE, BEAM_WARN,
            RELIEF, SHULKERS, LIFT_TOP, SKIRT, TERRACE_STEP, GROUND_STEP, WILD_SPACING, WILD_TRIES, WILD_CAVE_CELLS, WILD_CLEAR, WILD_SATELLITE, WILD_EYRIE, WILD_CENTRE, BLINK_WINDUP, BEAM_SHOW,
            DRESS_HEIGHT, RENDER_DISTANCE, PRIZES_SHOWN, PRIZE_DISTANCE, PRIZE_TICKS, ARRIVE, LOSE_HEART, LAST_SECONDS, PULSE_WARN, PULSE_GAP, FALL_WARN, LIFT_WARN, ARRIVE_STAGGER, STRIKE_STAGGER;
    private static ModConfigSpec.DoubleValue KEYED_FACTOR, PARTY_FACTOR, KEYED_HEALTH, ALIVE_LIFE, CAVE_SHARE, BLINK_RADIUS, BEAM_WIDTH, BEAM_PUSH, BEAM_LIFT, BEAM_OFFSET, BEAM_HEIGHT,
            EDGE_WOBBLE, WEAR, RUBBLE, BROKEN_PILLARS, DRESS_LIGHTS, DRESS_LIGHTS_QUIET, LEAD_HEALTH, LEAD_SCALE, LEAD_DAMAGE, MOB_FACTOR, WAVE_HEALTH, WAVE_DAMAGE, ARMOR_PIERCE, SWIFT, PULSE_SPEED, PULSE_HEIGHT, PULSE_DAMAGE, PULSE_PUSH, PULSE_TOSS, FALL_RADIUS, FALL_DAMAGE, LIFT_RADIUS, LIFT_SPEED;
    private static ModConfigSpec.DoubleValue STORE_WARD;
    private static ModConfigSpec.IntValue TUNE_BEAT, TUNE_PAUSE, TUNE_HUM, TUNE_NEAR, TUNE_GLOW, TUNE_FALL, TUNE_CREDIT;
    private static ModConfigSpec.IntValue HALL_TRIES, COURT_SPOTS, SIDES_MIN, DEN_DWELLERS, SIDES_MAX, COURT_SLOPE;
    private static ModConfigSpec.DoubleValue WILD_DEEP, OPEN_ARENAS, SECOND_CHAMBER, HALL_ROCK, HALL_TENDRILS;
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
                .defineInRange("cooldownMinutes", 240, 0, 10080);
        CLEAR_REST = b.comment("Seconds a core rests after a cleared run before anyone (off cooldown) may start it again.").defineInRange("clearRestSeconds", 10, 0, 3600);
        FAIL_REST = b.comment("Seconds a core rests after a failed run.").defineInRange("failRestSeconds", 30, 0, 3600);
        ARENA = b.comment("Blocks round the core that count as its arena: players in it join the run; with none left a while the run fails.")
                .defineInRange("arenaRadius", 16, 4, 64);
        SPAWN_MIN = b.comment("Nearest to the core (blocks) a wave's creature comes in.").defineInRange("spawnRadiusMin", 4, 1, 32);
        SPAWN_MAX = b.comment("Farthest from the core (blocks) a wave's creature comes in.").defineInRange("spawnRadiusMax", 9, 1, 48);
        LEASH = b.comment("A wave's creature that strays this far from the core is brought back into the arena.").defineInRange("leashRadius", 28, 8, 128);
        STUCK = b.comment("Seconds a wave's creature may go without a blow given or taken and without coming closer to a fighter, out of their sight, before it is brought back beside the core (0: never), so none holds a wave up from behind a wall. In sight it gets four times as long.")
                .defineInRange("stuckSeconds", 10, 0, 600);
        ABANDON = b.comment("Seconds a run lasts with no living player in the arena before it fails. With nobody near enough to load the arena it waits, up to the run's own time limit.").defineInRange("abandonSeconds", 20, 1, 600);
        WAVE_CAP = b.comment("Most creatures one wave sends, whatever the theme, a keyed run and a group ask; the biggest squads give way first.").defineInRange("waveCap", 16, 1, 64);
        MOB_FACTOR = b.comment("Every run sends this many times each squad the theme asks for (rounded up; a leader still comes alone, a squad marked fixed keeps its count).").defineInRange("mobFactor", 1.4, 1.0, 5.0);
        WAVE_HEALTH = b.comment("Extra max health of every wave creature (0.5: +50%), so a squad lives long enough to strike.").defineInRange("waveHealthBonus", 0.5, 0.0, 10.0);
        WAVE_DAMAGE = b.comment("How much harder wave creatures hit with each wave after the first (0.2: +20% in the second, +40% in the third).")
                .defineInRange("waveDamageStep", 0.2, 0.0, 5.0);
        ARMOR_PIERCE = b.comment("Share of a player's armour a wave creature's blow goes through (0: none, 1: all of it). Without it a full set of enchanted",
                "diamond turns every blow into a scratch; enchantments and shields still count in full.").defineInRange("armorPierce", 0.5, 0.0, 1.0);
        PARTY_FACTOR = b.comment("Each player in the arena past the first, as a wave is called, brings this many times each squad more (0.5: half as many again; a leader still comes alone; rounded to the nearest, for a squad marked fixed down).")
                .defineInRange("partyMobFactor", 0.5, 0.0, 5.0);
        PARTY_MOST = b.comment("Most players a wave grows for.").defineInRange("partyMost", 4, 1, 64);
        KEYED_FACTOR = b.comment("A keyed run sends this many times each wave's creatures again (rounded up).").defineInRange("keyedMobFactor", 1.5, 1.0, 5.0);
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
        HANG_SECONDS = b.comment("Seconds a fighter may hang head-down over an arena during a run before they lose their hold (0: as long as they like).")
                .defineInRange("hangSeconds", 6, 0, 600);
        HANG_REST = b.comment("Seconds nothing flips a fighter who has lost their hold.").defineInRange("hangRestSeconds", 8, 0, 600);
        HAZARD_TICKS = b.comment("Ticks between checks of an arena's traps (blink traps and pushing beams, for themes that have them).")
                .defineInRange("hazardTicks", 2, 1, 20);
        BLINK_RADIUS = b.comment("Blocks from a blink trap's middle a player sets it off.").defineInRange("blinkTrapRadius", 1.0, 0.3, 4.0);
        BLINK_RANGE = b.comment("Farthest (blocks) a blink trap throws a player, like a chorus fruit.").defineInRange("blinkRange", 8, 2, 32);
        BLINK_REARM = b.comment("Seconds a blink trap stays spent before it can blink again.").defineInRange("blinkRearmSeconds", 6, 0, 600);
        VOLLEY_INTERVAL = b.comment("Seconds between one volley of an arena's traps (pushing beams, pulses, falls or lifts, taking turns) landing and the next being marked.")
                .defineInRange("volleyIntervalSeconds", 7, 1, 600);
        VOLLEY_WAVE = b.comment("The wave from which those volleys come (1: from the start). Until then a fighter meets the arena and its creatures alone.")
                .defineInRange("volleysFromWave", 2, 1, 20);
        PULSE_WARN = b.comment("Ticks the core drags the floor's grit to it before a pulse leaves it.").defineInRange("pulseWarnTicks", 30, 0, 200);
        PULSE_GAP = b.comment("Ticks between two pulses of one volley.").defineInRange("pulseGapTicks", 24, 1, 200);
        PULSE_SPEED = b.comment("How fast a pulse runs out over the floor, blocks a tick.").defineInRange("pulseSpeed", 0.35, 0.05, 3.0);
        PULSE_HEIGHT = b.comment("Height of a pulse over the floor, blocks: a player whose feet are over it as it passes has jumped it.").defineInRange("pulseHeight", 0.5, 0.1, 4.0);
        PULSE_DAMAGE = b.comment("Damage a pulse does to a player it catches (2 is one heart).").defineInRange("pulseDamage", 4.0, 0.0, 100.0);
        PULSE_PUSH = b.comment("How hard a pulse shoves whoever it catches away from the core, blocks a tick.").defineInRange("pulsePush", 0.5, 0.0, 4.0);
        PULSE_TOSS = b.comment("How hard a pulse throws whoever it catches up, blocks a tick.").defineInRange("pulseToss", 0.25, 0.0, 4.0);
        STRIKE_STAGGER = b.comment("Ticks between one fall or lift of a volley landing and the next.").defineInRange("strikeStaggerTicks", 4, 0, 200);
        FALL_WARN = b.comment("Ticks a falling block shakes loose, crumbs dropping where it will hit, before it lands.").defineInRange("fallWarnTicks", 34, 0, 200);
        FALL_TICKS = b.comment("Ticks a falling block takes to come down once it lets go, under open sky: so how high it hangs (a lower ceiling holds it lower).")
                .defineInRange("fallTicks", 14, 1, 30);
        FALL_RADIUS = b.comment("Blocks round its middle a falling block hits (it is drawn that big).").defineInRange("fallRadius", 1.4, 0.25, 6.0);
        FALL_DAMAGE = b.comment("Damage a falling block does to players and to the wave's creatures alike.").defineInRange("fallDamage", 6.0, 0.0, 100.0);
        LIFT_WARN = b.comment("Ticks the ground's grit floats up off a lift's spot before it goes off.").defineInRange("liftWarnTicks", 30, 0, 200);
        LIFT_RADIUS = b.comment("Blocks round its middle a lift throws players and creatures up.").defineInRange("liftRadius", 1.75, 0.25, 6.0);
        LIFT_SPEED = b.comment("Upward speed a lift gives, blocks a tick (1.0 is about six blocks up).").defineInRange("liftSpeed", 1.0, 0.0, 4.0);
        ARRIVE_STAGGER = b.comment("Ticks between one creature of a squad being marked and the next.").defineInRange("arriveStaggerTicks", 3, 0, 200);
        ARRIVE = b.comment("Ticks the floor stirs where a creature will step out before it comes in (0: at once).").defineInRange("arriveWarnTicks", 30, 0, 200);
        LEAD_HEALTH = b.comment("A wave leader's extra max health (1.0: twice as much).").defineInRange("leadHealthBonus", 1.0, 0.0, 10.0);
        LEAD_SCALE = b.comment("How much bigger a wave leader stands (0.35: a third bigger).").defineInRange("leadScaleBonus", 0.35, 0.0, 2.0);
        LEAD_DAMAGE = b.comment("A wave leader's extra attack damage (0.25: a quarter more).").defineInRange("leadDamageBonus", 0.25, 0.0, 10.0);
        LOSE_HEART = b.comment("Ticks the rest of a wave is weak and slow after its leader falls (0: they fight on).").defineInRange("loseHeartTicks", 120, 0, 2400);
        LAST_SECONDS = b.comment("Seconds left at which the light in the Trial Core flickers and it ticks aloud (0: never).").defineInRange("lastSeconds", 30, 0, 600);
        SWIFT = b.comment("Share of the clock that must be left at the clear for the vault to roll the arena's loot once more (1: never).")
                .defineInRange("swiftClearShare", 0.5, 0.0, 1.0);
        BEAM_WARN = b.comment("Ticks the wind rises along a pushing beam's line before its gust comes.").defineInRange("beamWarnTicks", 40, 0, 400);
        BEAM_WIDTH = b.comment("Blocks either side of a pushing beam's line a player is caught by it.").defineInRange("beamWidth", 1.25, 0.25, 8.0);
        BEAM_PUSH = b.comment("Speed a pushing beam gives a caught player, the way it blows (blocks a tick).").defineInRange("beamPush", 1.2, 0.0, 6.0);
        BEAM_LIFT = b.comment("Upward speed a pushing beam gives a caught player (blocks a tick).").defineInRange("beamLift", 0.35, 0.0, 2.0);
        BEAM_OFFSET = b.comment("Farthest a pushing beam's line passes from the core, as a share of the arena's radius.").defineInRange("beamOffset", 0.5, 0.0, 1.0);
        BEAM_HEIGHT = b.comment("Blocks over the ground a pushing beam reaches: its breath rolls that tall, and a player gliding over it is not caught, nor one in a trench two blocks deep or more.")
                .defineInRange("beamHeight", 2.6, 0.5, 16.0);
        SHULKERS = b.comment("Most Shulkers in one wave; any more a theme calls for come without their shells. Two would keep a fighter in the air.")
                .defineInRange("shulkersPerWave", 1, 0, 16);
        LIFT_TOP = b.comment("Blocks over the Trial Core at which Levitation lets go of a fighter: an open arena has no ceiling, and Shulkers would lift them until the trial gives them up (0: never).")
                .defineInRange("levitationTop", 7, 0, 64);
        RELIEF = b.comment("Most blocks an arena's floor rises over or sinks under its core: ridges, pits, trenches and steps, each look its own (0: every floor flat; world gen). The sky's dungeons have aerieRelief and observatoryRelief.")
                .defineInRange("arenaRelief", 3, 0, 3);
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
        WILD_KEYS = b.comment("Whether the vault of a free-standing dungeon, or of a gate dungeon's second chamber, may pay a Threshold Key (first clear or loot). Off: the key to the dragon is earned past the",
                "satellites' gates, not at whatever arena is nearest.").define("wildPaysKeys", false);
        WILD_SPACING = b.comment("One free-standing arena per square of this many End blocks (a whole number of chunks).").defineInRange("wildSpacing", 4800, 640, 20000);
        WILD_TRIES = b.comment("Spots tried in a square for one on the look's own ground (its biome); with none, any land it met is taken.")
                .defineInRange("wildTries", 4000, 1, 20000);
        WILD_DEEP = b.comment("Island height (as minecraft's own islands measure it) looked for at such a spot and along one side of it, so there is rock for halls",
                "under it; with no such spot on the look's own ground a thinner one is taken, whose dungeon may be an open arena (0: don't look).")
                .defineInRange("wildDeepIsland", 38.0, 0.0, 100.0);
        WILD_CAVE_CELLS = b.comment("Cave cells looked through in a square for a hollow of the look's own kind, whose mouth the arena then stands beside.")
                .defineInRange("wildCaveCells", 160, 0, 4000);
        WILD_CLEAR = b.comment("Blocks a free-standing arena keeps clear of cities, relays, Keeper dungeons, gates, First wells and Big Spires.")
                .defineInRange("wildClearance", 24, 0, 256);
        WILD_SATELLITE = b.comment("Blocks kept between a free-standing arena's edge and the ground a satellite's arrival room, its court and its waystones take up.")
                .defineInRange("wildSatelliteClearance", 4, 0, 256);
        WILD_EYRIE = b.comment("End blocks a free-standing arena keeps from an Eyrie.").defineInRange("wildEyrieClearance", 480, 0, 4000);
        WILD_CENTRE = b.comment("End blocks a free-standing arena keeps from the End's middle (the main island and its void).")
                .defineInRange("wildFromCentre", 1200, 0, 20000);
        BLINK_WINDUP = b.comment("Ticks between a player stepping on a blink trap and the blink: it gapes and hums meanwhile, and stepping off in time",
                "saves them (0: at once).").defineInRange("blinkWindupTicks", 14, 0, 100);
        BEAM_SHOW = b.comment("Ticks a pushing beam is seen after it fires, thinning from the fourth on, and its gust blows (it shoves only as it fires).").defineInRange("beamShowTicks", 10, 1, 60);
        RENDER_DISTANCE = b.comment("Blocks away a Trial Core's and Trial Vault's moving, glowing parts are drawn (client side; past it only their stone shows).")
                .defineInRange("trialRenderDistance", 96, 16, 256);
        PRIZES_SHOWN = b.comment("A Trial Vault shows the prizes it may hold, one after another: at most this many (0: only its crystal).").defineInRange("prizesShown", 8, 0, 32);
        PRIZE_DISTANCE = b.comment("Blocks away they are seen from; farther off the vault's crystal turns in their place. On a server, a vault is told its prizes when somebody comes this near and vaultSearch more.").defineInRange("prizeDistance", 12, 0, 64);
        PRIZE_TICKS = b.comment("Ticks each of them is shown (client side).").defineInRange("prizeTicks", 40, 10, 400);
        b.comment("The halls under a trial dungeon's court (Rowen, Dec 22): rooms joined door to door, one Trial chamber or two, side rooms with",
                "lesser vaults (world gen).").push("halls");
        OPEN_ARENAS = b.comment("Share of trial dungeons, by a satellite's gate or free-standing, that are an open arena on the surface instead of halls under it.",
                "One whose island is too thin for halls is an open arena too.").defineInRange("openArenaShare", 0.15, 0.0, 1.0);
        SECOND_CHAMBER = b.comment("Chance that a dungeon's halls lead on to a second Trial chamber (where there is room for it).").defineInRange("secondChamberChance", 0.3, 0.0, 1.0);
        SIDES_MIN = b.comment("Fewest side rooms off a dungeon's halls (the first always holds a Cracked Vault, the second is the den of whoever lives there now).").defineInRange("minSideRooms", 3, 1, 8);
        DEN_DWELLERS = b.comment("Creatures at home in the den of a dungeon's halls when it is found, of the kind that lives there now.").defineInRange("denDwellers", 1, 0, 4);
        STORE_WARD = b.comment("Chance that a Shellward still minds the Cracked Vault in a store or a cell row where one was left: the Keeper Chain-Forge,",
                "the Wayfarers' Ruin and an End City's undercroft.").defineInRange("storeWardChance", 0.5, 0.0, 1.0);
        SIDES_MAX = b.comment("Most side rooms. No two are alike, so a dungeon whose use needed only three kinds of room has three at most.").defineInRange("maxSideRooms", 5, 1, 8);
        HALL_TRIES = b.comment("Plans tried for each of the four ways a dungeon's stair could lead; the one lying deepest in rock is built.").defineInRange("tries", 10, 1, 32);
        COURT_SPOTS = b.comment("Spots round its site (up to some seventy blocks off) a free-standing dungeon's court is tried at.").defineInRange("courtSpots", 28, 1, 64);
        HALL_ROCK = b.comment("Least share of each room's place that must be rock already; what is open round it is walled off with End Stone.").defineInRange("solidGround", 0.4, 0.0, 1.0);
        HALL_TENDRILS = b.comment("Share of the Void Tendrils over a dungeon's room that hang inside it; the rest hang under the island.").defineInRange("tendrils", 0.1, 0.0, 1.0);
        COURT_SLOPE = b.comment("Most the ground may rise or fall (blocks) over the court at the halls' entrance.").defineInRange("courtSlope", 9, 1, 40);
        b.pop();
        b.comment("The Chime Warren's crystal bars, and the tune that opens its walled-up store (Rowen, Dec 24).").push("tune");
        TUNE_BEAT = b.comment("Ticks from one note of the tune to the next.").defineInRange("beat", 11, 2, 100);
        TUNE_PAUSE = b.comment("Ticks a player may pause between two notes before the chimes forget what was played.").defineInRange("pause", 160, 10, 72000);
        TUNE_HUM = b.comment("Ticks before the tune hums itself again to somebody who stays by it.").defineInRange("humEvery", 500, 20, 72000);
        TUNE_NEAR = b.comment("It hums for a player this near its door, blocks.").defineInRange("near", 7, 0, 32);
        TUNE_FALL = b.comment("Ticks between the courses of the wall as it comes down.").defineInRange("fall", 4, 1, 100);
        TUNE_CREDIT = b.comment("Players this near, in blocks, when it opens earn the advancement.").defineInRange("creditRadius", 16, 0, 64);
        TUNE_GLOW = b.comment("Ticks a bar of amethyst glows once it was rung (an upright one with crystal on its end, or a block hung from a chain, anywhere).").defineInRange("barGlow", 50, 1, 1200);
        b.pop();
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
    public static int cooldownTicks() { return get(COOLDOWN_MINUTES, 240) * 60 * 20; }
    public static int clearRestTicks() { return get(CLEAR_REST, 10) * 20; }
    public static int failRestTicks() { return get(FAIL_REST, 30) * 20; }
    public static int arenaRadius() { return get(ARENA, 16); }
    public static int spawnRadiusMin() { return Math.min(get(SPAWN_MIN, 4), get(SPAWN_MAX, 9)); }
    public static int spawnRadiusMax() { return Math.max(get(SPAWN_MIN, 4), get(SPAWN_MAX, 9)); }
    public static int leashRadius() { return get(LEASH, 28); }
    public static int stuckTicks() { return get(STUCK, 10) * 20; }
    public static int abandonTicks() { return get(ABANDON, 20) * 20; }
    public static int waveCap() { return get(WAVE_CAP, 16); }
    public static double mobFactor() { return get(MOB_FACTOR, 1.4); }
    public static double waveHealthBonus() { return get(WAVE_HEALTH, 0.5); }
    public static double waveDamageStep() { return get(WAVE_DAMAGE, 0.2); }
    public static double armorPierce() { return get(ARMOR_PIERCE, 0.5); }
    public static double partyMobFactor() { return get(PARTY_FACTOR, 0.5); }
    public static int partyMost() { return get(PARTY_MOST, 4); }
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
    public static int fallTicks() { return get(FALL_TICKS, 14); }
    public static int shulkersPerWave() { return get(SHULKERS, 1); }
    public static int levitationTop() { return get(LIFT_TOP, 7); }
    public static int arenaRelief() { return get(RELIEF, 3); }
    public static int hangTicks() { return get(HANG_SECONDS, 6) * 20; }
    public static int hangRestTicks() { return get(HANG_REST, 8) * 20; }
    public static int hazardTicks() { return get(HAZARD_TICKS, 2); }
    public static double blinkTrapRadius() { return get(BLINK_RADIUS, 1.0); }
    public static int blinkRange() { return get(BLINK_RANGE, 8); }
    public static int blinkRearmTicks() { return get(BLINK_REARM, 6) * 20; }
    public static int volleyIntervalTicks() { return get(VOLLEY_INTERVAL, 7) * 20; }
    public static int volleysFromWave() { return get(VOLLEY_WAVE, 2); }
    public static int pulseWarnTicks() { return get(PULSE_WARN, 30); }
    public static int pulseGapTicks() { return get(PULSE_GAP, 24); }
    public static double pulseSpeed() { return get(PULSE_SPEED, 0.35); }
    public static double pulseHeight() { return get(PULSE_HEIGHT, 0.5); }
    public static double pulseDamage() { return get(PULSE_DAMAGE, 4.0); }
    public static double pulsePush() { return get(PULSE_PUSH, 0.5); }
    public static double pulseToss() { return get(PULSE_TOSS, 0.25); }
    public static int strikeStaggerTicks() { return get(STRIKE_STAGGER, 4); }
    public static int arriveStaggerTicks() { return get(ARRIVE_STAGGER, 3); }
    public static int fallWarnTicks() { return get(FALL_WARN, 34); }
    public static double fallRadius() { return get(FALL_RADIUS, 1.4); }
    public static double fallDamage() { return get(FALL_DAMAGE, 6.0); }
    public static int liftWarnTicks() { return get(LIFT_WARN, 30); }
    public static double liftRadius() { return get(LIFT_RADIUS, 1.75); }
    public static double liftSpeed() { return get(LIFT_SPEED, 1.0); }
    public static int arriveWarnTicks() { return get(ARRIVE, 30); }
    public static double leadHealthBonus() { return get(LEAD_HEALTH, 1.0); }
    public static double leadScaleBonus() { return get(LEAD_SCALE, 0.35); }
    public static double leadDamageBonus() { return get(LEAD_DAMAGE, 0.25); }
    public static int loseHeartTicks() { return get(LOSE_HEART, 120); }
    public static int lastSeconds() { return get(LAST_SECONDS, 30); }
    public static double swiftClearShare() { return get(SWIFT, 0.5); }
    public static int beamWarnTicks() { return get(BEAM_WARN, 40); }
    public static double beamWidth() { return get(BEAM_WIDTH, 1.25); }
    public static double beamPush() { return get(BEAM_PUSH, 1.2); }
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
    public static int prizesShown() { return get(PRIZES_SHOWN, 8); }
    public static int prizeDistance() { return get(PRIZE_DISTANCE, 12); }
    public static int prizeTicks() { return get(PRIZE_TICKS, 40); }
    public static double arenaBrokenPillars() { return get(BROKEN_PILLARS, 0.35); }

    public static double hallTendrils() { return get(HALL_TENDRILS, 0.1); }
    public static double openArenaShare() { return get(OPEN_ARENAS, 0.15); }
    public static double secondChamberChance() { return get(SECOND_CHAMBER, 0.3); }
    public static int minSideRooms() { return get(SIDES_MIN, 3); }
    public static int maxSideRooms() { return Math.max(minSideRooms(), get(SIDES_MAX, 5)); }
    public static int courtSpots() { return get(COURT_SPOTS, 28); }
    public static double storeWard() { return get(STORE_WARD, 0.5); }
    public static int tuneBeat() { return get(TUNE_BEAT, 11); }
    public static int tunePause() { return get(TUNE_PAUSE, 160); }
    public static int tuneHum() { return get(TUNE_HUM, 500); }
    public static int tuneNear() { return get(TUNE_NEAR, 7); }
    public static int tuneFall() { return get(TUNE_FALL, 4); }
    public static int tuneCredit() { return get(TUNE_CREDIT, 16); }
    public static int tuneGlow() { return get(TUNE_GLOW, 50); }
    public static int denDwellers() { return get(DEN_DWELLERS, 1); }
    public static int hallTries() { return get(HALL_TRIES, 10); }
    public static double hallSolidGround() { return get(HALL_ROCK, 0.4); }
    public static int courtSlope() { return get(COURT_SLOPE, 9); }

    public static boolean arenaDressing() { return get(DRESS, true); }
    public static int arenaDressingHeight() { return get(DRESS_HEIGHT, 15); }
    /** Share of a dressing's lamps lit, by whether life is over {@link #aliveLife}. */
    public static double arenaLights(boolean alive) { return alive ? get(DRESS_LIGHTS, 1.0) : get(DRESS_LIGHTS_QUIET, 0.45); }
    public static boolean wildEnabled() { return get(WILD, true); }
    public static boolean wildPaysKeys() { return get(WILD_KEYS, false); }
    /** The free-standing arenas' square in whole chunks. */
    public static int wildSpacingChunks() { return Math.max(40, get(WILD_SPACING, 4800) / 16); }
    public static int wildTries() { return get(WILD_TRIES, 4000); }
    public static double wildDeepIsland() { return get(WILD_DEEP, 38.0); }
    public static int wildCaveCells() { return get(WILD_CAVE_CELLS, 160); }
    public static int wildClearance() { return get(WILD_CLEAR, 24); }
    public static int wildSatelliteClearance() { return get(WILD_SATELLITE, 4); }
    public static int wildEyrieClear() { return get(WILD_EYRIE, 480); }
    public static int wildFromCentre() { return get(WILD_CENTRE, 1200); }
    public static int blinkWindupTicks() { return get(BLINK_WINDUP, 14); }
    public static int beamShowTicks() { return get(BEAM_SHOW, 10); }

    /** The run's rules from the config. */
    public static TrialRun.Rules rules() {
        return new TrialRun.Rules(runTicks(), cooldownTicks(), clearRestTicks(), failRestTicks());
    }
}
