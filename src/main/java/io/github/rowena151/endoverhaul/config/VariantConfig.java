package io.github.rowena151.endoverhaul.config;

import io.github.rowena151.endoverhaul.config.DragonAttackConfig.Num;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.neoforged.neoforge.common.ModConfigSpec;

/** The variants of the sky and the deep ({@code variant/}, docs/12). In {@link EndOverhaulConfig}'s STARTUP spec under {@code variants}. */
public final class VariantConfig {
    private VariantConfig() {}

    private static final List<Num> ALL = new ArrayList<>();

    private static Num d(String section, String key, double def, double min, double max, String comment) {
        return add(new Num(section, key, def, min, max, false, comment));
    }

    private static Num t(String section, String key, int def, int min, int max, String comment) {
        return add(new Num(section, key, def, min, max, true, comment));
    }

    private static Num add(Num n) {
        ALL.add(n);
        return n;
    }

    private static final int DAY = 24000, LONG = 1728000;

    // ---- where they live
    public static final Num SKY_INTERVAL = t("skySpawns", "spawnInterval", 200, 1, LONG, "Ticks between tries to bring one of the sky's variants out near a player up there.");
    public static final Num SKY_CHANCE = d("skySpawns", "spawnChance", 0.6, 0.0, 1.0, "Chance such a try has of doing so (0: none live up there).");
    public static final Num GALE_SHOALS = t("skySpawns", "galeScutterShoals", 6, 0, 64, "Most Gale Scutters near one player in the Starward Shoals.");
    public static final Num GALE_HALO = t("skySpawns", "galeScutterHalo", 3, 0, 64, "At a Halo.");
    public static final Num GALE_MOULT = t("skySpawns", "galeScutterMoult", 3, 0, 64, "In a Moult.");
    public static final Num STORM_SHOALS = t("skySpawns", "stormShardmoleShoals", 3, 0, 64, "Most Storm Shardmoles near one player in the Starward Shoals.");
    public static final Num STORM_ROOST = t("skySpawns", "stormShardmoleRoost", 2, 0, 64, "At the High Roost.");
    public static final Num EGG_CRADLE = t("skySpawns", "eggshellCradle", 3, 0, 64, "Most Eggshell Knucklebones near one player in the Wyrm Cradle.");
    public static final Num DEEP_INTERVAL = t("deepSpawns", "spawnInterval", 300, 1, LONG, "Ticks between tries to bring one of the deep's variants out near a player in the Hushed Shoals.");
    public static final Num DEEP_CHANCE = d("deepSpawns", "spawnChance", 0.6, 0.0, 1.0, "Chance such a try has of doing so (0: none live down there).");
    public static final Num DEEP_NEAR = t("deepSpawns", "spawnNear", 18, 1, 128, "Nearest to a player one turns up, blocks.");
    public static final Num DEEP_FAR = t("deepSpawns", "spawnFar", 48, 1, 128, "Farthest.");
    public static final Num DEEP_TRIES = t("deepSpawns", "groundTries", 24, 1, 256, "Patches of sculk (16 blocks a side) it looks through at each try.");
    public static final Num HUSHED_SCUTTERS = t("deepSpawns", "hushedScutters", 4, 0, 64, "Most Hushed Scutters near one player.");
    public static final Num HUSHED_PEELED = t("deepSpawns", "hushedPeeled", 2, 0, 64, "Most Hushed Peeled near one player.");

    // ---- the Gale Scutter
    public static final Num GALE_NEAREST = d("galeScutter", "flightMin", 7.0, 1.0, 64.0, "Shortest way the wind carries a frightened one to other ground, blocks.");
    public static final Num GALE_FARTHEST = d("galeScutter", "flightMax", 28.0, 2.0, 96.0, "Longest.");
    public static final Num GALE_RISE = d("galeScutter", "flightRise", 9.0, 0.0, 64.0, "Most the other ground may lie higher or lower, blocks.");
    public static final Num GALE_GAP = d("galeScutter", "flightGap", 4.0, 1.0, 64.0, "How far the ground between must drop away for the other side to count as out of reach on foot, blocks.");
    public static final Num GALE_SPEED = d("galeScutter", "flightSpeed", 0.55, 0.1, 3.0, "How fast the wind carries it, blocks a tick.");
    public static final Num GALE_AGAIN = t("galeScutter", "flightCooldown", 160, 0, DAY, "Ticks after landing before the wind takes it again.");
    public static final Num GALE_FALL = d("galeScutter", "fallSpeed", 0.12, 0.01, 4.0, "Fastest it sinks through the air, blocks a tick.");
    public static final Num GALE_SLING = t("galeScutter", "slingStraightTicks", 30, 0, 1200, "Ticks one shot from a Pith Slingshot flies straight before it begins to drop.");

    // ---- the Storm Shardmole
    public static final Num STORM_RANGE = d("stormShardmole", "lightningRange", 24.0, 0.0, 128.0, "Blocks within which a lightning bolt comes to it instead (0: never).");
    public static final Num STORM_CHARGE = t("stormShardmole", "chargeTicks", 2400, 1, LONG, "Ticks it holds a charge. While it does it draws no other bolt.");
    public static final Num STORM_SHOCK = d("stormShardmole", "shockDamage", 5.0, 0.0, 200.0, "Damage to whoever strikes a charged one, which spends the charge.");
    public static final Num STORM_CLOUD = d("stormShardmole", "cloudChance", 0.04, 0.0, 1.0, "Chance, every five seconds in a storm bank, that a bolt finds it.");
    public static final Num STORM_REGROW = t("stormShardmole", "regrowTicks", DAY, 1, LONG, "Ticks its rods take to grow back once it has shed them. Lightning grows them at once.");
    public static final Num STORM_SHED = t("stormShardmole", "shedMin", 1, 0, 64, "Least Stormglass it sheds for a shard of amethyst.");
    public static final Num STORM_SHED_MOST = t("stormShardmole", "shedMax", 3, 0, 64, "Most.");
    public static final Num STORM_THICK = t("stormShardmole", "undersideDepth", 10, 0, 32, "Thickest ground it digs right through, to hang from the underside, blocks (0: never).");
    public static final Num STORM_CRAWL = d("stormShardmole", "undersideSpeed", 0.035, 0.0, 1.0, "How fast it walks there, blocks a tick.");

    // ---- the Eggshell Knucklebone
    public static final Num EGG_DRAW = d("eggshellKnucklebone", "wyrmDrawChance", 0.35, 0.0, 1.0, "Chance that a wild Wyrm's next drift is round one it can see.");

    // ---- the Hushed Scutter
    public static final Num ALARM_RANGE = d("hushedScutter", "alarmRange", 14.0, 0.0, 64.0, "Blocks within which it hears a monster coming, and rolls up (0: none).");
    public static final Num ALARM_AGAIN = t("hushedScutter", "alarmInterval", 80, 10, DAY, "Ticks between its warnings while the monster stays near.");
    public static final Num ALARM_USED = t("hushedScutter", "usedToTicks", 200, 1, LONG, "Ticks a monster that hunts nobody must have been near before it has grown used to it.");
    public static final Num ALARM_KNOWS = t("hushedScutter", "remembersTicks", 1200, 20, LONG, "Ticks it remembers one it no longer hears; after that the same one frightens it again.");

    // ---- the Hushed Peeled
    public static final Num HEARS = d("hushedPeeled", "hearingRange", 20.0, 0.0, 128.0, "Blocks within which it hears a player (0: it hears nothing).");
    public static final Num HEARS_CLOSE = d("hushedPeeled", "closeRange", 3.5, 0.0, 64.0, "A noise this near sets it on whoever made it at once, blocks.");
    public static final Num GRACE = t("hushedPeeled", "graceTicks", 30, 0, 1200, "Ticks after the first noise in which others don't count: time to stand still.");
    public static final Num FORGETS = t("hushedPeeled", "forgetTicks", 240, 1, DAY, "Ticks of quiet after which it thinks no more of a noise.");
    public static final Num LOSES = t("hushedPeeled", "loseTicks", 100, 1, DAY, "Ticks without a sound from its prey after which it has lost it.");
    public static final Num COMES = d("hushedPeeled", "listenSpeed", 1.0, 0.1, 4.0, "How fast it comes to a noise, as a share of its walk.");

    static void define(ModConfigSpec.Builder b) {
        b.comment("Variants of the End's creatures in the sky and the deep: the Gale Scutter, Storm Shardmole, Eggshell Knucklebone, Hushed Scutter and Hushed Peeled.").push("variants");
        Map<String, List<Num>> sections = new LinkedHashMap<>();
        for (Num n : ALL) sections.computeIfAbsent(n.section, k -> new ArrayList<>()).add(n);
        for (var e : sections.entrySet()) {
            b.push(e.getKey());
            for (Num n : e.getValue()) {
                b.comment(n.comment);
                n.value = n.integer ? b.defineInRange(n.key, (int) n.def, (int) n.min, (int) n.max) : b.defineInRange(n.key, n.def, n.min, n.max);
            }
            b.pop();
        }
        b.pop();
    }
}
