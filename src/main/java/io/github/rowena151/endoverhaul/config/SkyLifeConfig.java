package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The sky's dragons and Wyrms (docs/22, "The dragons' sky"; Rowen 2026-12-22: "all the sky biomes are the dragon's
 * domain"), in {@link EndOverhaulConfig}'s STARTUP spec under {@code skyLife}.
 */
public final class SkyLifeConfig {
    private SkyLifeConfig() {}

    /** Caps are in this order: High Roost, Halo, Wyrm Cradle, Starward Shoals, Moult ({@code SkyLayout.Biome}). */
    private static final String[] BIOMES = {"Roost", "Halo", "Cradle", "Shoals", "Moult"};
    private static final int[] DRAGON_CAPS = {1, 1, 1, 1, 1}, WYRM_CAPS = {5, 4, 8, 4, 3}, ELDER_CAPS = {1, 0, 1, 0, 0};
    private static final ModConfigSpec.IntValue[] DRAGON_CAP = new ModConfigSpec.IntValue[5], WYRM_CAP = new ModConfigSpec.IntValue[5], ELDER_CAP = new ModConfigSpec.IntValue[5];
    private static ModConfigSpec.IntValue DRAGON_EVERY, WYRM_EVERY, ELDER_EVERY, DRAGON_MIN, DRAGON_MAX, WYRM_MIN, WYRM_MAX, WYRM_SKEIN,
            ELDER_MIN, ELDER_MAX, DESPAWN, XP, CIRCLE_MIN, CIRCLE_MAX, OVER_MIN, OVER_MAX, SOAR_MIN, SOAR_MAX, PERCH_MIN, PERCH_MAX, ESCORT_RANGE, ESCORT_TICKS, VISIT_STILL, VISIT_TICKS,
            ESCORT_RADIUS, WARY, NOTICE, SNAP, AGGRO, ATTACK_EVERY, BREATHS, INHALE, REAR, STOOP_LOCK, MISS_TICKS, FURY_GAP, LANDMARK_RANGE, WYRM_FAR, TOP, WYRM_DRIFT, ELDER_FAR, OVER_PLAYER, HOME_FOLLOW, HOME_LEAD, HUNT_R, HUNT_H, HUNT_FAR, STOOP_MAX, BREATH_MIN, COOLDOWN, WARN;
    private static ModConfigSpec.DoubleValue ELDER_CHANCE, SCALE, HEALTH, SPEED, HUNT_SPEED, STOOP_SPEED, STOOP_REACH, FURY, MISS_SPEED, DAMAGE, PERCH_CHANCE, NEST_CHANCE, HOME_CHANCE, HOME_SHED, HOME_SPEED, ESCORT_CHANCE, SHED, WYRM_SPEED;

    private static ModConfigSpec.IntValue GUARD_RANGE, GUARDS, ELDER_ODDS, SLIP_EVERY, SLIP_RANGE, BREATH_TICKS, SLIP_TICKS, GIVE_UP, ROUND_RANGE, KIN, KIN_RANGE, WYRM_COOLDOWN, WYRM_SEEN, SHADOW_SEEN, RASP_SEEN;
    private static ModConfigSpec.DoubleValue BREATH_SPREAD, RUSH, WEAVE;
    private static ModConfigSpec.IntValue FEED_RANGE, FEED_TICKS, CARRY, MARK_TICKS, PAIR_RANGE, PAIR_TICKS, SLEEP_TICKS;
    private static ModConfigSpec.DoubleValue TOSS, PAIR_GAP, PAIR_OVER, DRAGON_CHANCE, COUPLE, BROOD_DRAW, FEED, PAIR, SLEEP, WYRM_CHASE, WYRM_REST, ELDER_TRAIN, VISIT_OFF, VISIT_MOVE, VISIT_STARTLE;

    static void define(ModConfigSpec.Builder b) {
        b.comment("The dragons' sky (docs/22): sky dragons, Wyrms and Elder Wyrms that fly in the sky biomes round a player who is up there,",
                "whatever has become of the domain below.").push("skyLife");
        for (int i = 0; i < BIOMES.length; i++) {
            DRAGON_CAP[i] = b.comment("Most sky dragons near a player (0: none; dragonCoupleChance may bring one more).").defineInRange("dragons" + BIOMES[i], DRAGON_CAPS[i], 0, 32);
            WYRM_CAP[i] = b.comment("Most Wyrms near a player (0: none).").defineInRange("wyrms" + BIOMES[i], WYRM_CAPS[i], 0, 64);
            ELDER_CAP[i] = b.comment("Most wild Elder Wyrms near a player (0: none).").defineInRange("elderWyrms" + BIOMES[i], ELDER_CAPS[i], 0, 16);
        }
        DRAGON_EVERY = b.comment("Ticks between tries for a sky dragon, per player.").defineInRange("dragonInterval", 200, 1, 72000);
        DRAGON_CHANCE = b.comment("Chance such a try brings the one that lives there, if it is not about: with the interval, how soon a player who comes up sees it.").defineInRange("dragonChance", 0.2, 0.0, 1.0);
        COUPLE = b.comment("Chance that a sky dragon comes with a second at its shoulder.").defineInRange("dragonCoupleChance", 0.15, 0.0, 1.0);
        WYRM_EVERY = b.comment("Ticks between tries for Wyrms, per player.").defineInRange("wyrmInterval", 60, 1, 72000);
        ELDER_EVERY = b.comment("Ticks between tries for an Elder Wyrm, per player.").defineInRange("elderWyrmInterval", 600, 1, 72000);
        ELDER_CHANCE = b.comment("Chance one such try brings an Elder Wyrm.").defineInRange("elderWyrmChance", 0.25, 0.0, 1.0);
        DRAGON_MIN = b.comment("Nearest a sky dragon appears to a player, blocks.").defineInRange("dragonSpawnMin", 48, 8, 512);
        DRAGON_MAX = b.comment("Farthest a sky dragon appears from a player, blocks (the farthest ticking spot is tried first).").defineInRange("dragonSpawnMax", 144, 16, 512);
        WYRM_MIN = b.comment("Nearest sky Wyrms appear to a player, blocks.").defineInRange("wyrmSpawnMin", 24, 4, 256);
        WYRM_MAX = b.comment("Farthest sky Wyrms appear from a player, blocks.").defineInRange("wyrmSpawnMax", 64, 8, 256);
        WYRM_SEEN = b.comment("Client: blocks from which a Wyrm is drawn (times the entity distance setting).").defineInRange("wyrmSeenFrom", 128, 16, 256);
        SHADOW_SEEN = b.comment("Client: blocks from which a Wyrm Shadow is drawn (times the entity distance setting).").defineInRange("wyrmShadowSeenFrom", 80, 16, 256);
        RASP_SEEN = b.comment("Client: blocks from which a Rasp is drawn (times the entity distance setting).").defineInRange("raspSeenFrom", 72, 16, 256);
        WYRM_SKEIN = b.comment("Most Wyrms that appear together.").defineInRange("wyrmSkein", 3, 1, 16);
        ELDER_MIN = b.comment("Nearest a sky Elder Wyrm appears to a player, blocks.").defineInRange("elderWyrmSpawnMin", 32, 4, 256);
        ELDER_MAX = b.comment("Farthest a sky Elder Wyrm appears from a player, blocks.").defineInRange("elderWyrmSpawnMax", 80, 8, 256);
        WYRM_SPEED = b.comment("How fast Wyrms swim through the sky, as a multiple of their drift below.").defineInRange("wyrmSkySpeed", 5.0, 0.1, 20.0);
        WYRM_FAR = b.comment("Farthest a Wyrm in the sky goes in one drift, blocks.").defineInRange("wyrmSkyReach", 20, 6, 48);

        TOP = b.comment("Highest y the dragons and Wyrms of the sky fly to (the End ends at 447).").defineInRange("flightCeiling", 438, 320, 2000);
        WYRM_DRIFT = b.comment("A Wyrm at rest in the sky sets off again with one chance in this many, each time it looks (40 below).").defineInRange("wyrmSkyDriftChance", 10, 1, 1000);
        ELDER_FAR = b.comment("Farthest a wild Elder Wyrm in the sky goes in one drift, blocks.").defineInRange("elderWyrmSkyReach", 26, 10, 64);
        SCALE = b.comment("How big a sky dragon is, as a share of the Eyrie dragon (a wild one is 0.6).").defineInRange("dragonScale", 0.8, 0.1, 1.5);
        HEALTH = b.comment("A sky dragon's health.").defineInRange("dragonHealth", 120.0, 1.0, 1024.0);
        XP = b.comment("Experience a sky dragon gives when a player kills it.").defineInRange("dragonXp", 30, 0, 10000);
        SPEED = b.comment("A sky dragon's gliding speed, blocks a tick.").defineInRange("dragonSpeed", 0.55, 0.05, 3.0);
        HUNT_SPEED = b.comment("A sky dragon's speed while it hunts whoever hurt it, blocks a tick.").defineInRange("dragonHuntSpeed", 0.8, 0.05, 3.0);
        STOOP_SPEED = b.comment("A sky dragon's speed in a stoop at its quarry, blocks a tick.").defineInRange("dragonStoopSpeed", 1.2, 0.05, 4.0);
        CIRCLE_MIN = b.comment("Smallest circle a sky dragon flies, blocks.").defineInRange("dragonCircleMin", 30, 12, 256);
        CIRCLE_MAX = b.comment("Widest circle a sky dragon flies, blocks.").defineInRange("dragonCircleMax", 64, 12, 256);
        OVER_MIN = b.comment("Least a sky dragon flies over the island it circles, blocks.").defineInRange("dragonHeightMin", 5, 0, 128);
        OVER_MAX = b.comment("Most a sky dragon flies over the island it circles, blocks.").defineInRange("dragonHeightMax", 20, 0, 128);
        SOAR_MIN = b.comment("Fewest ticks a sky dragon keeps to one circle.").defineInRange("dragonSoarMin", 400, 20, 72000);
        SOAR_MAX = b.comment("Most ticks a sky dragon keeps to one circle.").defineInRange("dragonSoarMax", 1000, 20, 72000);
        LANDMARK_RANGE = b.comment("How far off a sky dragon looks for the next island to circle, blocks.").defineInRange("dragonIslandRange", 128, 16, 512);
        PERCH_CHANCE = b.comment("Chance that a sky dragon done with a circle comes down on the island to perch.").defineInRange("dragonPerchChance", 0.4, 0.0, 1.0);
        NEST_CHANCE = b.comment("Chance that a sky dragon with the Elder Perch in reach picks its nest as the next to circle, over the other islands.").defineInRange("dragonNestChance", 0.35, 0.0, 1.0);
        HOME_CHANCE = b.comment("Chance that a sky dragon done with a circle flies home to its nest. Done looking a player over, or with a meal, it always does (0: it never goes home by itself).").defineInRange("dragonHomeChance", 0.15, 0.0, 1.0);
        HOME_SPEED = b.comment("Fastest it flies home, blocks a tick: it keeps ahead of a player who comes after it, and slows down for one who falls behind.").defineInRange("dragonHomeSpeed", 1.4, 0.05, 4.0);
        HOME_FOLLOW = b.comment("How far behind a player may fall before it turns back to them, blocks.").defineInRange("dragonHomeFollow", 128, 16, 512);
        HOME_LEAD = b.comment("How far ahead of a player who comes after it it keeps, blocks.").defineInRange("dragonHomeLead", 32, 8, 128);
        HOME_SHED = b.comment("Chance a sky dragon leaves a Dragon Scale when it rises from its own nest of its own accord. Sent up from there by a player it leaves none.").defineInRange("dragonHomeShedChance", 0.5, 0.0, 1.0);
        PERCH_MIN = b.comment("Fewest ticks a sky dragon sits perched.").defineInRange("dragonPerchMin", 400, 20, 72000);
        PERCH_MAX = b.comment("Most ticks a sky dragon sits perched.").defineInRange("dragonPerchMax", 1200, 20, 72000);
        SHED = b.comment("Chance a sky dragon leaves a Dragon Scale on the perch it rises from.").defineInRange("dragonShedChance", 0.25, 0.0, 1.0);
        NOTICE = b.comment("Already this near its side it raises its head at them, growls once and watches them (0: it does not). One who sneaks gets nearer, for both (dragonMood.sneakShare).")
                .defineInRange("dragonNoticeDistance", 28, 0, 256);
        SNAP = b.comment("A fish that came this near its jaws and still got away: they snap shut on nothing (0: they do not).").defineInRange("dragonSnapDistance", 8, 0, 32);
        WARY = b.comment("A perched sky dragon rises when a player comes this near its side, and circles them (0: it stays).").defineInRange("dragonWaryDistance", 10, 0, 128);
        WARN = b.comment("Ticks it stands over them with its wings up and its beak clapping before it goes; whoever backs off in that time is let be (0: it goes at once).").defineInRange("dragonWarnTicks", 50, 0, 1200);
        ESCORT_CHANCE = b.comment("Chance that a sky dragon done with a circle goes to look a player over, circling them.").defineInRange("dragonEscortChance", 0.35, 0.0, 1.0);
        ESCORT_RANGE = b.comment("Farthest a player may be for that, blocks.").defineInRange("dragonEscortRange", 128, 8, 512);
        ESCORT_TICKS = b.comment("Ticks it circles them.").defineInRange("dragonEscortTicks", 320, 20, 72000);
        VISIT_STILL = b.comment("Ticks a player it circles must stand still before a sky dragon comes down beside them to sniff at them (0: never).").defineInRange("dragonVisitStillTicks", 100, 0, 72000);
        VISIT_TICKS = b.comment("Ticks it stays beside them (its sniff is over after 215).").defineInRange("dragonVisitTicks", 240, 215, 72000);
        VISIT_MOVE = b.comment("Standing still is going no farther than this in half a second (sneaking is 0.65).").defineInRange("dragonVisitStillDistance", 0.3, 0.0, 16.0);
        VISIT_OFF = b.comment("How far from them its side comes down, blocks.").defineInRange("dragonVisitDistance", 3.0, 0.0, 32.0);
        VISIT_STARTLE = b.comment("A player it sits beside who goes farther than this in half a second (walking is 2.2, sprinting 2.8) sends it up.").defineInRange("dragonVisitStartle", 2.5, 0.1, 64.0);
        ESCORT_RADIUS = b.comment("How wide it circles them, blocks.").defineInRange("dragonEscortRadius", 24, 8, 128);
        DAMAGE = b.comment("What a sky dragon's stoop does to its quarry.").defineInRange("dragonDamage", 8.0, 0.0, 1024.0);
        AGGRO = b.comment("Ticks a sky dragon hunts whoever hurt it, from the last hurt (0: it never fights back).").defineInRange("dragonAngerTicks", 700, 0, 72000);
        ATTACK_EVERY = b.comment("Ticks a hunting sky dragon circles between two of its attacks.").defineInRange("dragonAttackInterval", 70, 10, 72000);
        BREATHS = b.comment("Breaths it spits before each stoop.").defineInRange("dragonBreathsPerStoop", 2, 0, 64);
        INHALE = b.comment("Ticks it draws breath, air streaming into its jaws, before it spits.").defineInRange("dragonInhaleTicks", 14, 1, 200);
        RUSH = b.comment("How fast an angry Wyrm in the sky comes at someone far off, blocks a tick (near them, and on the ground, flyerCombat's circleSpeed).").defineInRange("wyrmSkyRush", 0.75, 0.05, 2.0);
        WEAVE = b.comment("How far it snakes from side to side as it comes, as a share of that speed.").defineInRange("wyrmSkyWeave", 0.8, 0.0, 2.0);
        SLIP_TICKS = b.comment("Ticks such a roll takes.").defineInRange("dragonSlipTicks", 12, 2, 100);
        GIVE_UP = b.comment("How far off an angry Wyrm in the sky lets you be, blocks (48 over the ground).").defineInRange("wyrmSkyGiveUp", 80, 8, 128);
        ROUND_RANGE = b.comment("How far round the nearest player the islands lie that a wild Elder Wyrm of the sky goes to in turn, blocks.").defineInRange("elderWyrmRoundRange", 80, 32, 256);
        KIN = b.comment("Most wild Wyrms in the sky that are after a player at once because one of them was struck, that one included (1: each for itself).").defineInRange("wyrmKin", 3, 1, 32);
        KIN_RANGE = b.comment("How far off a Wyrm of the sky still comes to help one that was struck, blocks.").defineInRange("wyrmKinRange", 32, 4, 128);
        WYRM_COOLDOWN = b.comment("Ticks after a player killed a Wyrm in the sky during which no more come to them and to whoever was near.").defineInRange("wyrmKillCooldown", 2400, 0, 72000);
        SLIP_EVERY = b.comment("Ticks at least between two times a hunting sky dragon rolls away from under an arrow; not while it draws breath, rears up, falls or labours (0: never).").defineInRange("dragonSlipInterval", 90, 0, 72000);
        SLIP_RANGE = b.comment("How far off it sees an arrow coming, blocks.").defineInRange("dragonSlipRange", 36, 4, 96);
        BREATH_TICKS = b.comment("Ticks its breath lies where it lands: the islands up there are small (vanilla's fireball: 600).").defineInRange("dragonBreathTicks", 160, 1, 72000);
        BREATH_SPREAD = b.comment("How wide that breath has spread by then, blocks from its middle; it starts at 3 (vanilla's fireball: 7).").defineInRange("dragonBreathSpread", 4.5, 0.5, 16.0);
        REAR = b.comment("Ticks it rears up and hangs in the air, roaring, before it stoops.").defineInRange("dragonRearTicks", 26, 1, 200);
        STOOP_LOCK = b.comment("The spot it stoops at stays where it is from this many ticks before it falls: get clear of it.").defineInRange("dragonStoopLock", 8, 0, 200);
        STOOP_REACH = b.comment("How far from that spot, blocks, it still strikes as it comes down.").defineInRange("dragonStoopReach", 4.0, 0.5, 32.0);
        MISS_TICKS = b.comment("Ticks it labours back up after a stoop that caught nobody, slow and near: the time to strike it.").defineInRange("dragonMissTicks", 50, 0, 1200);
        MISS_SPEED = b.comment("Its speed meanwhile, blocks a tick.").defineInRange("dragonMissSpeed", 0.25, 0.05, 3.0);
        FURY = b.comment("Below this share of its health it stoops twice in a row. 0: never.").defineInRange("dragonFuryBelow", 0.5, 0.0, 1.0);
        FURY_GAP = b.comment("Ticks between the end of the first of those stoops and its rearing up for the second.").defineInRange("dragonFuryGap", 30, 0, 1200);
        OVER_PLAYER = b.comment("How far over a player it circles them, blocks.").defineInRange("dragonEscortHeight", 7, 0, 64);
        HUNT_R = b.comment("How wide it circles its quarry between stoops, blocks.").defineInRange("dragonHuntRadius", 28, 8, 128);
        HUNT_H = b.comment("How far over its quarry it circles, blocks.").defineInRange("dragonHuntHeight", 14, 0, 64);
        HUNT_FAR = b.comment("It gives up on a quarry farther off than this, blocks.").defineInRange("dragonHuntRange", 128, 16, 512);
        STOOP_MAX = b.comment("Ticks before it breaks off a stoop that has not landed.").defineInRange("dragonStoopTicks", 80, 10, 1200);
        BREATH_MIN = b.comment("It spits no breath at a quarry nearer than this, blocks.").defineInRange("dragonBreathDistance", 14, 0, 128);
        COOLDOWN = b.comment("Ticks after a player near it saw a sky dragon killed before another comes to them (0: at once).").defineInRange("dragonKillCooldown", 12000, 0, 1728000);
        GUARD_RANGE = b.comment("A player who breaks a wild Wyrm Egg in the sky is set upon by the Wyrms within this many blocks.").defineInRange("eggGuardRange", 32, 0, 128);
        GUARDS = b.comment("Most Wyrms that turn on them for one egg, the nearest first (0: none do).").defineInRange("eggGuards", 4, 0, 64);
        BROOD_DRAW = b.comment("Chance that a Wyrm in the sky with a brood rock near makes its next drift round it.").defineInRange("broodDrawChance", 0.4, 0.0, 1.0);
        FEED = b.comment("Chance that a sky dragon done with a circle goes after a skyfish, if a school is in reach.").defineInRange("dragonFeedChance", 0.35, 0.0, 1.0);
        FEED_RANGE = b.comment("How far off it sees one, blocks.").defineInRange("dragonFeedRange", 80, 0, 256);
        FEED_TICKS = b.comment("Ticks before it gives a skyfish up.").defineInRange("dragonFeedTicks", 260, 20, 72000);
        CARRY = b.comment("Ticks it carries a catch in its jaws before it eats it.").defineInRange("dragonCarryTicks", 140, 60, 72000);
        MARK_TICKS = b.comment("Ticks it slows and holds its wings up, its eyes on one skyfish, before it rolls over into its stoop; fewer when the fish is near (0: it drops at once).").defineInRange("dragonMarkTicks", 40, 0, 200);
        TOSS = b.comment("How high it throws its catch before it swallows it, blocks.").defineInRange("dragonTossHeight", 5.0, 0.0, 16.0);
        PAIR = b.comment("Chance that a sky dragon done with a circle falls in beside another that is near.").defineInRange("dragonPairChance", 0.35, 0.0, 1.0);
        PAIR_RANGE = b.comment("How near that other must be, blocks.").defineInRange("dragonPairRange", 96, 8, 512);
        PAIR_TICKS = b.comment("Ticks two sky dragons fly together.").defineInRange("dragonPairTicks", 640, 20, 72000);
        PAIR_GAP = b.comment("How far beside the other it flies, in its own widths: their wings reach 0.75 of one to either side.").defineInRange("dragonPairGap", 1.8, 1.5, 6.0);
        PAIR_OVER = b.comment("How high over the other's back it rolls to take the lead, blocks (0: it only peels away).").defineInRange("dragonPairOver", 17.0, 0.0, 48.0);
        SLEEP = b.comment("Chance that a sky dragon come down to perch curls up and sleeps there.").defineInRange("dragonSleepChance", 0.4, 0.0, 1.0);
        SLEEP_TICKS = b.comment("Ticks it sleeps, if nobody wakes it.").defineInRange("dragonSleepTicks", 1600, 20, 72000);
        WYRM_REST = b.comment("Share of wyrm.restChance at which a Wyrm in the sky curls up in a nook: up there they are out to be seen.").defineInRange("wyrmSkyRest", 0.3, 0.0, 1.0);
        ELDER_TRAIN = b.comment("Chance that a Wyrm in the sky with a wild Elder Wyrm near makes its next drift to its side.").defineInRange("elderTrainChance", 0.6, 0.0, 1.0);
        ELDER_ODDS = b.comment("An Elder Wyrm in the sky sets off again with a chance of 1 in this many each time it looks, every other tick (over land it is 1 in 50).").defineInRange("elderWyrmSkyDriftChance", 8, 1, 1000);
        WYRM_CHASE = b.comment("Chance that a Wyrm in the sky with a skyfish near spends its next drift chasing it.").defineInRange("wyrmChaseChance", 0.3, 0.0, 1.0);
        DESPAWN = b.comment("A wild sky dragon with no player this near is gone, blocks.").defineInRange("dragonDespawnDistance", 208, 32, 1024);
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

    /** Caps by {@code SkyLayout.Biome} ordinal. */
    public static int dragonCap(int biome) { return i(DRAGON_CAP[biome], DRAGON_CAPS[biome]); }
    public static int wyrmCap(int biome) { return i(WYRM_CAP[biome], WYRM_CAPS[biome]); }
    public static int elderCap(int biome) { return i(ELDER_CAP[biome], ELDER_CAPS[biome]); }
    public static int dragonInterval() { return i(DRAGON_EVERY, 200); }
    public static double dragonChance() { return d(DRAGON_CHANCE, 0.2); }
    public static double coupleChance() { return d(COUPLE, 0.15); }
    public static int wyrmInterval() { return i(WYRM_EVERY, 60); }
    public static int elderInterval() { return i(ELDER_EVERY, 600); }
    public static double elderChance() { return d(ELDER_CHANCE, 0.25); }
    public static int dragonSpawnMin() { return i(DRAGON_MIN, 48); }
    public static int dragonSpawnMax() { return Math.max(dragonSpawnMin(), i(DRAGON_MAX, 144)); }
    public static int wyrmSpawnMin() { return i(WYRM_MIN, 24); }
    public static int wyrmSpawnMax() { return Math.max(wyrmSpawnMin(), i(WYRM_MAX, 64)); }
    public static int wyrmSeenFrom() { return i(WYRM_SEEN, 128); }
    public static int shadowSeenFrom() { return i(SHADOW_SEEN, 80); }
    public static int raspSeenFrom() { return i(RASP_SEEN, 72); }
    public static int wyrmSkein() { return i(WYRM_SKEIN, 3); }
    public static int elderSpawnMin() { return i(ELDER_MIN, 32); }
    public static int elderSpawnMax() { return Math.max(elderSpawnMin(), i(ELDER_MAX, 80)); }
    public static double wyrmSkySpeed() { return d(WYRM_SPEED, 5.0); }
    public static int wyrmSkyReach() { return i(WYRM_FAR, 20); }
    public static double scale() { return d(SCALE, 0.8); }
    public static double health() { return d(HEALTH, 120.0); }
    public static int xp() { return i(XP, 30); }
    public static double speed() { return d(SPEED, 0.55); }
    public static double huntSpeed() { return d(HUNT_SPEED, 0.8); }
    public static double stoopSpeed() { return d(STOOP_SPEED, 1.2); }
    public static int circleMin() { return i(CIRCLE_MIN, 30); }
    public static int circleMax() { return Math.max(circleMin(), i(CIRCLE_MAX, 64)); }
    public static int heightMin() { return i(OVER_MIN, 5); }
    public static int heightMax() { return Math.max(heightMin(), i(OVER_MAX, 20)); }
    public static int soarMin() { return i(SOAR_MIN, 400); }
    public static int soarMax() { return Math.max(soarMin(), i(SOAR_MAX, 1000)); }
    public static int islandRange() { return i(LANDMARK_RANGE, 128); }
    public static double perchChance() { return d(PERCH_CHANCE, 0.4); }
    public static int perchMin() { return i(PERCH_MIN, 400); }
    public static int perchMax() { return Math.max(perchMin(), i(PERCH_MAX, 1200)); }
    public static double shedChance() { return d(SHED, 0.25); }
    public static int snapDistance() { return i(SNAP, 8); }
    public static int noticeDistance() { return i(NOTICE, 28); }
    public static int warnTicks() { return i(WARN, 50); }
    public static int waryDistance() { return i(WARY, 10); }
    public static double escortChance() { return d(ESCORT_CHANCE, 0.35); }
    public static int escortRange() { return i(ESCORT_RANGE, 128); }
    public static int visitStill() { return i(VISIT_STILL, 100); }
    public static int visitTicks() { return i(VISIT_TICKS, 240); }
    public static double visitDistance() { return d(VISIT_OFF, 3.0); }
    public static double visitMove() { return d(VISIT_MOVE, 0.3); }
    public static double visitStartle() { return d(VISIT_STARTLE, 2.5); }
    public static int escortTicks() { return i(ESCORT_TICKS, 320); }
    public static int escortRadius() { return i(ESCORT_RADIUS, 24); }
    public static double damage() { return d(DAMAGE, 8.0); }
    public static int angerTicks() { return i(AGGRO, 700); }
    public static int attackInterval() { return i(ATTACK_EVERY, 70); }
    public static int breathsPerStoop() { return i(BREATHS, 2); }
    public static int inhaleTicks() { return i(INHALE, 14); }
    public static int rearTicks() { return i(REAR, 26); }
    public static int stoopLock() { return Math.min(rearTicks(), i(STOOP_LOCK, 8)); }
    public static double stoopReach() { return d(STOOP_REACH, 4.0); }
    public static int missTicks() { return i(MISS_TICKS, 50); }
    public static double missSpeed() { return d(MISS_SPEED, 0.25); }
    public static double furyBelow() { return d(FURY, 0.5); }
    public static int furyGap() { return i(FURY_GAP, 30); }
    public static int despawnDistance() { return i(DESPAWN, 208); }
    public static int flightCeiling() { return i(TOP, 438); }
    public static int wyrmDriftOdds() { return i(WYRM_DRIFT, 10); }
    public static int elderDriftOdds() { return i(ELDER_ODDS, 8); }
    public static int elderReach() { return i(ELDER_FAR, 26); }
    public static int escortHeight() { return i(OVER_PLAYER, 7); }
    public static double wyrmSkyRush() { return d(RUSH, 0.75); }
    public static double wyrmSkyWeave() { return d(WEAVE, 0.8); }
    public static int slipTicks() { return i(SLIP_TICKS, 12); }
    public static int wyrmSkyGiveUp() { return i(GIVE_UP, 80); }
    public static int elderRoundRange() { return i(ROUND_RANGE, 80); }
    public static int wyrmKin() { return i(KIN, 3); }
    public static int wyrmKinRange() { return i(KIN_RANGE, 32); }
    public static int wyrmKillCooldown() { return i(WYRM_COOLDOWN, 2400); }
    public static int slipInterval() { return i(SLIP_EVERY, 90); }
    public static int slipRange() { return i(SLIP_RANGE, 36); }
    public static int breathTicks() { return i(BREATH_TICKS, 160); }
    public static double breathSpread() { return d(BREATH_SPREAD, 4.5); }
    public static int huntRadius() { return i(HUNT_R, 28); }
    public static int huntHeight() { return i(HUNT_H, 14); }
    public static int huntRange() { return i(HUNT_FAR, 128); }
    public static int stoopTicks() { return i(STOOP_MAX, 80); }
    public static int breathDistance() { return i(BREATH_MIN, 14); }
    public static int killCooldown() { return i(COOLDOWN, 12000); }
    public static int eggGuardRange() { return i(GUARD_RANGE, 32); }
    public static int eggGuards() { return i(GUARDS, 4); }
    public static double broodDrawChance() { return d(BROOD_DRAW, 0.4); }
    public static double feedChance() { return d(FEED, 0.35); }
    public static int feedRange() { return i(FEED_RANGE, 80); }
    public static int feedTicks() { return i(FEED_TICKS, 260); }
    public static int carryTicks() { return i(CARRY, 140); }
    public static int markTicks() { return i(MARK_TICKS, 40); }
    public static double tossHeight() { return d(TOSS, 5.0); }
    public static double pairGap() { return d(PAIR_GAP, 1.8); }
    public static double pairOver() { return d(PAIR_OVER, 17.0); }
    public static double pairChance() { return d(PAIR, 0.35); }
    public static int pairRange() { return i(PAIR_RANGE, 96); }
    public static int pairTicks() { return i(PAIR_TICKS, 640); }
    public static double sleepChance() { return d(SLEEP, 0.4); }
    public static int sleepTicks() { return i(SLEEP_TICKS, 1600); }
    public static double wyrmSkyRest() { return d(WYRM_REST, 0.3); }
    public static double elderTrain() { return d(ELDER_TRAIN, 0.6); }
    public static double wyrmChaseChance() { return d(WYRM_CHASE, 0.3); }
    public static double nestChance() { return d(NEST_CHANCE, 0.35); }
    public static double homeChance() { return d(HOME_CHANCE, 0.15); }
    public static double homeSpeed() { return d(HOME_SPEED, 1.4); }
    public static double homeShed() { return d(HOME_SHED, 0.5); }
    public static int homeLead() { return i(HOME_LEAD, 32); }
    public static int homeFollow() { return i(HOME_FOLLOW, 128); }
}
