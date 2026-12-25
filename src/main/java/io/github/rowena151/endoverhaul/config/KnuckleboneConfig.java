package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** The Knucklebone (docs/21, the Bone Shoals). In {@link EndOverhaulConfig}'s STARTUP spec under {@code knucklebone}. */
public final class KnuckleboneConfig {
    private KnuckleboneConfig() {}

    private static ModConfigSpec.DoubleValue HEALTH, SPEED, DAMAGE, CHANCE, BLOCK_CHANCE, SHUT_DAMAGE, TRADE, VISIT_NEAR, SKY_CHANCE;
    private static ModConfigSpec.IntValue XP, INTERVAL, MOST, SPAWN_NEAR, SPAWN_FAR, SHY, SHUT, ROUSE, ANGER, HOARD, MEET_RANGE, MEET, MEET_COOLDOWN, CURIOUS, CURIOUS_TICKS, CURIOUS_COOLDOWN, SCUTTLE, PAUSE, DUCKS, SEAM, DRUM, SKY_INTERVAL, CAP_ROOST, CAP_CRADLE, CAP_MOULT, CAP_SHOALS, CAP_HALO, SKY_GROUP, SKY_NEAR, SKY_FAR, SKY_REACH, SKY_TRIES;

    /** Defines the section; called while the STARTUP spec is built. */
    static void define(ModConfigSpec.Builder b) {
        b.comment("The Knucklebone: a crab of the Bone Shoals and the sky's islands that wears a loose bone of a dead dragon, and hides in it.").push("knucklebone");
        INTERVAL = b.comment("Ticks between tries to bring one out near a player among a fallen dragon's bones (0: never).").defineInRange("spawnInterval", 600, 0, 1728000);
        CHANCE = b.comment("Chance such a try has of doing so.").defineInRange("spawnChance", 0.7, 0.0, 1.0);
        MOST = b.comment("Most of them about one skeleton at a time, of those in loaded chunks.").defineInRange("spawnCap", 7, 0, 256);
        SPAWN_NEAR = b.comment("Nearest to a player one turns up, blocks.").defineInRange("spawnNear", 14, 1, 128);
        SPAWN_FAR = b.comment("Farthest.").defineInRange("spawnFar", 48, 1, 128);
        BLOCK_CHANCE = b.comment("Share of them that turn up in a Bone Block rather than a knuckle of the dragon.").defineInRange("boneBlockShare", 0.2, 0.0, 1.0);
        HEALTH = b.comment("Health.").defineInRange("health", 14.0, 1.0, 1024.0);
        SPEED = b.comment("Movement speed.").defineInRange("movementSpeed", 0.2, 0.0, 2.0);
        DAMAGE = b.comment("Attack damage of its pinch (mobCombat.knucklebonePinch scales it).").defineInRange("attackDamage", 3.0, 0.0, 200.0);
        XP = b.comment("Experience it drops.").defineInRange("xp", 2, 0, 1000);
        SHY = b.comment("Blocks within which a player who does not sneak makes it hide (0: none).").defineInRange("shyRange", 6, 0, 32);
        SHUT = b.comment("Ticks it stays shut in its house once nothing frightens it any more.").defineInRange("shutTicks", 70, 1, 12000);
        SHUT_DAMAGE = b.comment("Share of a blow's damage that reaches it while it is shut in.").defineInRange("shutDamage", 0.15, 0.0, 1.0);
        ROUSE = b.comment("Blocks round one that is hurt within which the others come for whoever did it (0: none do).").defineInRange("rouseRange", 14, 0, 64);
        ANGER = b.comment("Ticks they stay angry.").defineInRange("angerTicks", 300, 1, 12000);
        HOARD = b.comment("Ticks after moving house before it has hoarded enough to move again.").defineInRange("hoardTicks", 24000, 0, 1728000);
        MEET_RANGE = b.comment("Blocks within which two at peace come together to greet.").defineInRange("meetRange", 9, 1, 32);
        MEET = b.comment("About how many ticks one with another near lets go by before it does (0: never).").defineInRange("meetInterval", 400, 0, 1728000);
        MEET_COOLDOWN = b.comment("Ticks, on average, before it greets again.").defineInRange("meetCooldown", 1200, 1, 1728000);
        TRADE = b.comment("Chance that two in houses of different kinds then trade: each walks into the other's. Only for show: house and hoard stay where they are.").defineInRange("tradeChance", 0.7, 0.0, 1.0);
        CURIOUS = b.comment("Blocks within which it comes to look at somebody who sneaks and keeps still (0: never).").defineInRange("curiousRange", 9, 0, 32);
        CURIOUS_TICKS = b.comment("Ticks they have to keep still.").defineInRange("curiousTicks", 60, 0, 12000);
        CURIOUS_COOLDOWN = b.comment("Ticks before it comes again.").defineInRange("curiousCooldown", 900, 1, 1728000);
        SCUTTLE = b.comment("Ticks it scuttles toward them at a time.").defineInRange("visitScuttleTicks", 11, 2, 200);
        PAUSE = b.comment("Ticks it then stands and looks at them with its eyes up (at least as long as that takes, about 25).").defineInRange("visitPauseTicks", 26, 1, 1200);
        VISIT_NEAR = b.comment("How near it comes before it looks up at their face, blocks.").defineInRange("visitNear", 1.35, 1.0, 8.0);
        DUCKS = b.comment("How often it ducks because they stirred before it leaves them alone.").defineInRange("visitDucks", 3, 1, 100);
        SEAM = b.comment("Blocks within which a Seam Crawler makes it hide (0: none).").defineInRange("seamRange", 5, 0, 32);
        DRUM = b.comment("Blocks round marrow the breath passes in which it knocks on its house in answer (0: never).").defineInRange("drumRange", 10, 0, 32);
        b.comment("Knucklebones on the islands of the sky biomes (docs/22), most of them where dragons left bones.").push("sky");
        SKY_CHANCE = b.comment("Chance such a try has of doing so (0: none live up there).").defineInRange("spawnChance", 0.7, 0.0, 1.0);
        SKY_INTERVAL = b.comment("Ticks between tries to bring one out near a player up there.").defineInRange("spawnInterval", 200, 1, 1728000);
        CAP_ROOST = b.comment("Most near one player at the High Roost, by the bones of the old dragon.").defineInRange("capRoost", 6, 0, 64);
        CAP_CRADLE = b.comment("Most near one player in the Wyrm Cradle, whose nests are woven of long bones.").defineInRange("capCradle", 6, 0, 64);
        CAP_MOULT = b.comment("Most near one player in a Moult.").defineInRange("capMoult", 3, 0, 64);
        CAP_SHOALS = b.comment("Most near one player in the Starward Shoals.").defineInRange("capShoals", 3, 0, 64);
        CAP_HALO = b.comment("Most near one player at a Halo.").defineInRange("capHalo", 2, 0, 64);
        SKY_GROUP = b.comment("Most that come at once.").defineInRange("groupMax", 2, 1, 16);
        SKY_NEAR = b.comment("Nearest to a player one turns up, blocks.").defineInRange("spawnNear", 20, 1, 200);
        SKY_FAR = b.comment("Farthest its patch of air is looked for (sideways).").defineInRange("spawnFar", 64, 1, 240);
        SKY_REACH = b.comment("Blocks round that patch in which it looks for ground.").defineInRange("groundReach", 20, 1, 48);
        SKY_TRIES = b.comment("Spots of ground it tries there; one by bones wins.").defineInRange("groundTries", 40, 1, 256);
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

    public static int spawnInterval() { return get(INTERVAL, 600); }
    public static double spawnChance() { return get(CHANCE, 0.7); }
    public static int spawnCap() { return get(MOST, 7); }
    public static int spawnNear() { return get(SPAWN_NEAR, 14); }
    public static int spawnFar() { return Math.max(spawnNear(), get(SPAWN_FAR, 48)); }
    public static double boneBlockShare() { return get(BLOCK_CHANCE, 0.2); }
    public static double health() { return get(HEALTH, 14.0); }
    public static double movementSpeed() { return get(SPEED, 0.2); }
    public static double attackDamage() { return get(DAMAGE, 3.0); }
    public static int xp() { return get(XP, 2); }
    public static int shyRange() { return get(SHY, 6); }
    public static int shutTicks() { return get(SHUT, 70); }
    public static double shutDamage() { return get(SHUT_DAMAGE, 0.15); }
    public static int rouseRange() { return get(ROUSE, 14); }
    public static int angerTicks() { return get(ANGER, 300); }
    public static int hoardTicks() { return get(HOARD, 24000); }
    public static int meetRange() { return get(MEET_RANGE, 9); }
    public static int meetInterval() { return get(MEET, 400); }
    public static int meetCooldown() { return get(MEET_COOLDOWN, 1200); }
    public static double tradeChance() { return get(TRADE, 0.7); }
    public static int curiousRange() { return get(CURIOUS, 9); }
    public static int curiousTicks() { return get(CURIOUS_TICKS, 60); }
    public static int curiousCooldown() { return get(CURIOUS_COOLDOWN, 900); }
    public static int visitScuttle() { return get(SCUTTLE, 11); }
    public static int visitPause() { return get(PAUSE, 26); }
    public static int visitDucks() { return get(DUCKS, 3); }
    public static double visitNear() { return get(VISIT_NEAR, 1.35); }
    public static int seamRange() { return get(SEAM, 5); }
    public static int drumRange() { return get(DRUM, 10); }
    public static double skyChance() { return get(SKY_CHANCE, 0.7); }
    public static int skyInterval() { return get(SKY_INTERVAL, 200); }
    public static int capRoost() { return get(CAP_ROOST, 6); }
    public static int capCradle() { return get(CAP_CRADLE, 6); }
    public static int capMoult() { return get(CAP_MOULT, 3); }
    public static int capShoals() { return get(CAP_SHOALS, 3); }
    public static int capHalo() { return get(CAP_HALO, 2); }
    public static int skyGroup() { return get(SKY_GROUP, 2); }
    public static int skyNear() { return get(SKY_NEAR, 20); }
    public static int skyFar() { return Math.max(skyNear(), get(SKY_FAR, 64)); }
    public static int skyReach() { return get(SKY_REACH, 20); }
    public static int skyTries() { return get(SKY_TRIES, 40); }
}
