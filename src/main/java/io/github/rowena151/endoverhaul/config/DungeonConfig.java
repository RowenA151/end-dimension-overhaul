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

    private static ModConfigSpec.BooleanValue ON, FIRST_KEY;
    private static ModConfigSpec.IntValue RUN_SECONDS, WAVE_DELAY, COOLDOWN_MINUTES, CLEAR_REST, FAIL_REST, ARENA, SPAWN_MIN, SPAWN_MAX, LEASH, ABANDON,
            WAVE_CAP, VAULT_SEARCH, ISLAND_RADIUS;
    private static ModConfigSpec.DoubleValue KEYED_FACTOR, KEYED_HEALTH, ALIVE_LIFE;
    private static ModConfigSpec.ConfigValue<String> COMMON_LOOT, KEYED_LOOT;

    /** Defines the section; called while the STARTUP spec is built. */
    static void define(ModConfigSpec.Builder b) {
        b.comment("The repeatable dungeons (change plan, Dec 21), on the Trial Chamber model: right-click a dungeon's Trial Core to start a",
                "run (holding a Threshold Key makes it keyed: more creatures, tougher, better loot, and the key is used up). The run's waves",
                "come against one clock; clear them all and the Trial Vault opens once for each player who fought, who then waits out a",
                "cooldown at that dungeon. Which waves and loot a run gets comes from the theme table (data/<ns>/dungeon_themes) by the",
                "biome under the core and the dragon life there.").push("dungeons");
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

    /** The run's rules from the config. */
    public static TrialRun.Rules rules() {
        return new TrialRun.Rules(runTicks(), cooldownTicks(), clearRestTicks(), failRestTicks());
    }
}
