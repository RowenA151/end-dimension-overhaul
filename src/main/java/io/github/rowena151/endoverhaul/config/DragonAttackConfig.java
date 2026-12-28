package io.github.rowena151.endoverhaul.config;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The dragon's three phases and fourteen attacks (change plan 2026-12-20; mock-up "dragon attacks"). In
 * {@link EndOverhaulConfig}'s STARTUP spec under {@code dragonAttacks}, one sub-section per attack; kept in its own
 * class so the big config file only gains a line. Damage is raw health at Normal difficulty (a player has 20).
 */
public final class DragonAttackConfig {
    private DragonAttackConfig() {}

    /** One number: its section ("" for the top), key, default, range and comment; read with {@link #get}/{@link #i}. */
    public static final class Num {
        final String section, key, comment;
        final double def, min, max;
        final boolean integer;
        ModConfigSpec.ConfigValue<? extends Number> value;

        Num(String section, String key, double def, double min, double max, boolean integer, String comment) {
            this.section = section;
            this.key = key;
            this.def = def;
            this.min = min;
            this.max = max;
            this.integer = integer;
            this.comment = comment;
        }

        public double get() {
            try {
                return value == null ? def : value.get().doubleValue();
            } catch (IllegalStateException e) {
                return def;
            }
        }

        public int i() {
            return (int) Math.round(get());
        }

        public float f() {
            return (float) get();
        }
    }

    private static final List<Num> ALL = new ArrayList<>();

    private static Num d(String section, String key, double def, double min, double max, String comment) {
        Num n = new Num(section, key, def, min, max, false, comment);
        ALL.add(n);
        return n;
    }

    private static Num t(String section, String key, int def, int min, int max, String comment) {
        Num n = new Num(section, key, def, min, max, true, comment);
        ALL.add(n);
        return n;
    }

    private static ModConfigSpec.BooleanValue ENABLED, AGE_SCALE, ROTATE, WILD, DEFLECT;

    // ---- every attack ----
    public static final Num MIN_TELEGRAPH = t("", "minTelegraphTicks", 20, 0, 400, "No telegraph is shorter than this, after age scaling.");
    public static final Num LINK = t("", "linkTicks", 12, 0, 1200, "Its attacks come in strings: ticks between two attacks of one string.");
    /** By how far the fight has built (DragonFightPlan#rank): Tower Watch, the Hunt, Unbound. */
    public static final Num[] STRING = {
            t("", "stringTowerWatch", 1, 1, 8, "Attacks in a string in Tower Watch (and for a wild dragon). An attack that leaves it low or grounded ends its string early."),
            t("", "stringHunt", 2, 1, 8, "Attacks in a string in the Hunt (and for a cornered wild dragon)."),
            t("", "stringUnbound", 3, 1, 8, "Attacks in a string in phase 3.")};
    public static final Num[] BREATHER = {
            t("", "breatherTowerWatch", 40, 0, 1200, "Ticks of rest after a string in Tower Watch (and for a wild dragon)."),
            t("", "breatherHunt", 70, 0, 1200, "Ticks of rest after a string in the Hunt (and for a cornered wild dragon)."),
            t("", "breatherUnbound", 80, 0, 1200, "Ticks of rest after a string in phase 3.")};
    public static final Num FLIGHT = t("", "flightTicks", 180, 40, 2400,
            "Ticks a Breath Strafe or a Lane Charge may take to line up before it is called off, so the fight never goes slack.");
    public static final Num TURN = t("", "phaseRoarTicks", 50, 0, 400,
            "As its fight enters a new phase it stops to roar this long, hurting nobody, then opens with that phase's own attack. 0: no roar.");
    // ---- what it does between them (dragon.DragonAttacks.Beat) ----
    public static final Num SIZE_UP = t("", "sizeUpTicks", 35, 0, 400,
            "At the end of a rest it now and then hangs in the air this long, its eyes on whoever it goes for next. It adds nothing to the rest. 0: never.");
    public static final Num SIZE_UP_CHANCE = d("", "sizeUpChance", 0.5, 0.0, 1.0, "Chance of that before a string of attacks.");
    public static final Num DOUBT = d("", "secondThoughtChance", 0.12, 0.0, 1.0, "Chance that, having sized someone up, it thinks better of it, turns away and rests once more.");
    public static final Num RECOIL = d("", "recoilShare", 0.06, 0.0, 1.0,
            "Hurt this share of its health within two seconds between two attacks, it is knocked off its line and shakes itself. 0: never. An attack under way is not cut short.");
    public static final Num RECOIL_TICKS = t("", "recoilTicks", 26, 1, 200, "How long that takes.");
    public static final Num RECOIL_EVERY = t("", "recoilEveryTicks", 300, 0, 12000, "Ticks before a blow can do it again.");
    public static final Num RECOIL_THROW = d("", "recoilThrow", 9.0, 0.0, 32.0, "How far such a blow throws it.");
    public static final Num GLOAT = t("", "gloatTicks", 50, 0, 400, "Having killed someone it flies over them and roars this long. 0: it does not. With no one left to fight it goes home either way.");
    public static final Num GLOAT_HEIGHT = d("", "gloatHeight", 12.0, 0.0, 64.0, "How high over them.");
    public static final Num GLOAT_REACH = d("", "gloatReach", 48.0, 0.0, 256.0, "Someone who fell farther off than this (into the void, say) it roars after from where it is.");
    public static final Num APPROACH = t("", "approachTicks", 80, 0, 400, "It flies into place at most this long before an attack's telegraph begins, so an attack never starts without it.");
    public static final Num APPROACH_SPEED = d("", "approachSpeed", 1.6, 0.2, 4.0, "Its speed flying into place, blocks a tick.");
    public static final Num PHASE3 = d("", "phase3Health", 0.35, 0.0, 1.0, "Phase 3 (Unbound) starts at this share of its health. There is no health floor in any phase.");
    public static final Num P3_LAND = t("", "phase3LandEveryTicks", 900, 0, 24000,
            "In phase 3 it comes down to its perch for a short ground window at least this often (Rowen: it still lands in phase 3). 0: only its usual perch cycle.");
    public static final Num PERCH_BREATHS = t("", "perchBreaths", 2, 1, 16,
            "Breaths it breathes on its perch, about 12 seconds each, before it takes off again (vanilla 4), unless it is hurt enough to leave sooner.");
    public static final Num RANGE = d("", "attackRange", 112.0, 8.0, 512.0, "A fighter farther than this from the dragon is not attacked.");
    public static final Num MARKER_RANGE = d("", "markerRange", 128.0, 16.0, 512.0, "Its attacks' breath and sparks are sent only to players this close.");
    public static final Num GUST = t("", "gustTicks", 10, 2, 200, "The wind it drives ahead of a rake or a charge comes in gusts, one every this many ticks.");
    public static final Num WILD_CORNER = d("", "wildCornerHealth", 0.3, 0.0, 1.0, "A wild dragon under this share of its health adds Starfall Dive and Breath Sweep.");
    public static final Num WILD_RADIUS = d("", "wildRadiusScale", 0.7, 0.1, 4.0, "A wild dragon's attack shapes are this size.");
    public static final Num WILD_DAMAGE = d("", "wildDamageScale", 0.75, 0.0, 4.0, "A wild dragon's attacks do this share of their damage.");
    public static final Num WILD_COOLDOWN = d("", "wildCooldownScale", 1.2, 0.1, 10.0, "A wild dragon's cooldowns are this long.");

    public static final Num HEALTH = d("", "health", 300.0, 1.0, 1024.0, "An Eyrie dragon's health for one fighter (vanilla's has 200): it comes within reach far more often than vanilla's. A wild dragon's is wildDragons.health.");
    // ---- down on open ground (dragon.DragonGround), in reach of swords ----
    public static final Num GROUND_STAY = t("ground", "stayTicks", 120, 0, 2400, "Its towers down (and a wild dragon always), it lands on open ground by a fighter after each string of attacks and stays this long. 0: never.");
    public static final Num GROUND_HURT = d("ground", "leaveHurtShare", 0.1, 0.01, 1.0, "It is up again as soon as it has lost this share of its health there.");
    public static final Num GROUND_TOWERS = t("ground", "towersEveryTicks", 1200, 0, 72000, "While its towers stand it comes down like that only this often, and only if someone is on the ground. 0: never.");
    public static final Num GROUND_PERCH = t("ground", "perchFallbackTicks", 400, 0, 72000, "With no safe ground near anyone it uses its perch instead, if it last sat there at least this long ago.");
    public static final Num GROUND_NEAR = d("ground", "nearest", 9.0, 0.0, 64.0, "It lands no nearer to them than this, blocks.");
    public static final Num GROUND_FAR = d("ground", "farthest", 24.0, 1.0, 96.0, "And no farther.");
    public static final Num GROUND_ROOM = d("ground", "roomRadius", 5.0, 1.0, 16.0, "The ground must be whole and flat this far round it (a full-sized dragon).");
    public static final Num GROUND_UNEVEN = t("ground", "unevenness", 2, 0, 8, "Flat: no more than this many blocks between its highest and its lowest.");
    public static final Num GROUND_HEIGHT = d("ground", "heightApart", 8.0, 0.0, 64.0, "And no more than this over or under whoever it lands by, so never on a roof or a tower.");
    public static final Num GROUND_NEST = d("ground", "nestClear", 18.0, 0.0, 64.0, "It keeps this far off its nest.");
    public static final Num GROUND_TOWER = d("ground", "towerClear", 11.0, 0.0, 64.0, "And off a standing tower's crystal.");
    public static final Num GROUND_TURN = d("ground", "turnSpeed", 2.5, 0.0, 20.0, "Degrees a tick it turns after whoever is near while it stands.");
    public static final Num GROUND_FIRST = t("ground", "firstBlowTicks", 15, 0, 1200, "Ticks on its feet before its first blow.");
    public static final Num BLOW_REST = t("ground", "blowRestTicks", 24, 0, 1200, "Ticks between two blows.");
    public static final Num BLOW_LOCK = t("ground", "blowLockTicks", 7, 0, 100, "Its bite follows whom it is for until this many ticks before it lands.");
    public static final Num BITE_DAMAGE = d("ground", "biteDamage", 9.0, 0.0, 100.0, "Its jaws, before it: its neck draws back for a second first.");
    public static final Num BITE_REACH = d("ground", "biteReach", 10.0, 1.0, 32.0, "How far ahead of it they reach (a full-sized dragon, from its middle).");
    public static final Num BITE_WIDTH = d("ground", "biteWidth", 2.2, 0.1, 16.0, "How far to either side of its middle line they strike: a step aside is enough.");
    public static final Num BITE_ANGLE = d("ground", "biteAngle", 40.0, 1.0, 90.0, "Degrees off its nose within which it bites.");
    public static final Num TAIL_WIDTH = d("ground", "tailWidth", 2.4, 0.1, 16.0, "How far to either side of its middle line its tail strikes.");
    public static final Num TAIL_ANGLE = d("ground", "tailAngle", 130.0, 90.0, 179.0, "Degrees off its nose beyond which it uses its tail.");
    public static final Num WING_BEHIND = d("ground", "wingBehind", 4.0, 0.0, 32.0, "How far behind its middle its wings still strike.");
    public static final Num BLOW_HEIGHT = d("ground", "blowHeight", 4.0, 0.5, 32.0, "How far over or under its feet it strikes at anybody.");
    public static final Num BITE_PUSH = d("ground", "bitePush", 0.4, 0.0, 4.0, "How hard they throw.");
    public static final Num TAIL_DAMAGE = d("ground", "tailDamage", 8.0, 0.0, 100.0, "Its tail, behind it: lifted high, then slapped down flat.");
    public static final Num TAIL_REACH = d("ground", "tailReach", 12.0, 1.0, 32.0, "How far behind it reaches.");
    public static final Num TAIL_PUSH = d("ground", "tailPush", 0.6, 0.0, 4.0, "How hard it throws.");
    public static final Num WING_DAMAGE = d("ground", "wingDamage", 5.0, 0.0, 100.0, "Its wings, beside it and under it: hauled up, then beaten down together.");
    public static final Num WING_REACH = d("ground", "wingReach", 8.0, 1.0, 32.0, "How far round it they reach.");
    public static final Num WING_PUSH = d("ground", "wingPush", 1.1, 0.0, 4.0, "How hard they throw.");
    // ---- on its perch ----
    public static final Num PERCH_WAIT = t("perch", "waitTicks", 240, 0, 2400, "In a fight it waits this long on its perch for someone to come before it leaves.");
    public static final Num PERCH_DOWN_MIN = t("perch", "towersDownEveryMin", 1200, 200, 72000, "Its towers down, it lands on its perch at least this often (dragon.perchEveryMin while they stand) ...");
    public static final Num PERCH_DOWN_MAX = t("perch", "towersDownEveryMax", 1800, 200, 72000, "... or as seldom as this.");

    // ---- phase 1, Tower Watch ----
    public static final Num STRAFE_CD = t("breathStrafe", "cooldown", 100, 0, 12000, "Ticks before it is picked again (vanilla's strafe and fireball, with the strafe telegraph).");
    public static final Num STORM_TELE = t("stormCall", "telegraphTicks", 40, 1, 400, "Static gathers on each strike spot this long before the first bolt falls: the ground creeps up and spits sparks.");
    public static final Num STORM_SPACING = t("stormCall", "spacingTicks", 6, 0, 100, "The bolts fall this many ticks apart, in order.");
    public static final Num STORM_BOLT = d("stormCall", "boltDamage", 6.0, 0.0, 100.0, "Damage of a bolt to anyone in its ring (the bolts never set fire).");
    public static final Num STORM_RADIUS = d("stormCall", "radius", 2.5, 0.5, 16.0, "A strike spot's radius.");
    public static final Num STORM_RINGS = t("stormCall", "rings", 3, 1, 32, "Strike spots.");
    public static final Num STORM_PER = t("stormCall", "ringsPerFighter", 1, 0, 16, "Extra strike spots for each fighter past the first.");
    public static final Num STORM_SPREAD = d("stormCall", "spread", 8.0, 0.0, 64.0, "Spots past one per fighter fall within this of a fighter.");
    public static final Num STORM_CD = t("stormCall", "cooldown", 400, 0, 12000, "Ticks before it is picked again.");
    public static final Num SWEEP_T_TELE = t("towerSweep", "telegraphTicks", 40, 1, 400, "Banking to line up and a shriek, while the wind off its wings strips chips from the band of tower it will sweep.");
    public static final Num SWEEP_T_LOCK = t("towerSweep", "lockTicks", 20, 0, 400, "The band it will sweep follows a climber on their way up (led, on a lift) until this many ticks before the sweep.");
    public static final Num SWEEP_T_DAMAGE = d("towerSweep", "damage", 14.0, 0.0, 100.0, "Damage to a climber in the band.");
    public static final Num SWEEP_T_PUSH = d("towerSweep", "pushIntoTower", 0.6, 0.0, 4.0, "The hit pushes the climber this hard into the tower, never off it.");
    public static final Num SWEEP_T_BAND = d("towerSweep", "band", 3.0, 1.0, 16.0, "Height of the band it sweeps.");
    public static final Num SWEEP_T_HEIGHT = d("towerSweep", "triggerHeight", 6.0, 1.0, 64.0, "Only at a climber this far up a tower (above the ground round it).");
    public static final Num SWEEP_T_REACH = d("towerSweep", "towerReach", 6.0, 1.0, 16.0, "A climber within this of a tower crystal's column is on that tower.");
    public static final Num SWEEP_T_STANDOFF = d("towerSweep", "standOff", 14.0, 4.0, 64.0, "It hangs this far out from the tower while it sweeps.");
    public static final Num SWEEP_T_CLOSE = d("towerSweep", "strikeDistance", 8.5, 4.0, 64.0, "It comes this near the tower's axis as its tail swings round, or as near as a thick tower lets it.");
    public static final Num SWEEP_T_RUSH = d("towerSweep", "rushSpeed", 0.5, 0.05, 4.0, "How fast it comes in, blocks a tick.");
    public static final Num SWEEP_T_CD = t("towerSweep", "cooldown", 300, 0, 12000, "Ticks before it is picked again.");

    // ---- phase 2, the Hunt ----
    public static final Num LANE_WIDTH = d("laneCharge", "laneWidth", 3.0, 1.0, 16.0, "Width of the ground its wind tears at before a charge.");
    public static final Num LANE_TICKS = t("laneCharge", "laneTicks", 20, 1, 200, "That wind blows for the wind-up's last this many ticks.");
    public static final Num LANE_CD = t("laneCharge", "cooldown", 200, 0, 12000, "Ticks before it is picked again.");
    public static final Num BS_TELE = t("breathSweep", "telegraphTicks", 30, 1, 400, "The long inhale, its head turned to the side it will start at and breath spilling down there.");
    public static final Num BS_HEIGHT = d("breathSweep", "hoverHeight", 12.0, 2.0, 64.0, "It hovers this high over the ground while it sweeps.");
    public static final Num BS_DPS = d("breathSweep", "streamDps", 7.0, 0.0, 100.0, "Damage a second to anyone in the stream.");
    public static final Num BS_WIDTH = d("breathSweep", "streamWidth", 3.0, 0.5, 16.0, "The stream's width.");
    public static final Num BS_ARC = d("breathSweep", "arcDegrees", 120.0, 10.0, 360.0, "How far the stream turns.");
    public static final Num BS_LENGTH = d("breathSweep", "length", 22.0, 4.0, 64.0, "The stream's reach.");
    public static final Num BS_TICKS = t("breathSweep", "sweepTicks", 60, 10, 400, "How long the sweep takes.");
    public static final Num BS_BLIND = d("breathSweep", "blindRadius", 4.0, 0.0, 16.0, "Under its chest, within this, the stream does not reach.");
    public static final Num BS_POOL_DPS = d("breathSweep", "poolDps", 2.0, 0.0, 100.0, "Damage a second in the breath pools it leaves.");
    public static final Num BS_POOL_TICKS = t("breathSweep", "poolTicks", 100, 0, 1200, "How long its pools last.");
    public static final Num BS_POOL_R = d("breathSweep", "poolRadius", 2.5, 0.5, 8.0, "A pool's radius.");
    public static final Num BS_CD = t("breathSweep", "cooldown", 300, 0, 12000, "Ticks before it is picked again.");
    public static final Num RAKE_TELE = t("talonRake", "telegraphTicks", 30, 1, 400, "Legs drop, talons spread, a rising shriek, and gusts along the two strips its talons will tear.");
    public static final Num RAKE_DAMAGE = d("talonRake", "damage", 13.0, 0.0, 100.0, "Damage to anyone in a strip as it passes.");
    public static final Num RAKE_STRIP = d("talonRake", "stripWidth", 2.5, 0.5, 16.0, "Each strip's width.");
    public static final Num RAKE_GAP = d("talonRake", "gap", 4.0, 0.0, 16.0, "The safe gap under its belly between the strips.");
    public static final Num RAKE_HEIGHT = d("talonRake", "passHeight", 4.0, 1.0, 32.0, "How high over the ground a full-sized dragon passes; a smaller one passes lower.");
    public static final Num RAKE_LENGTH = d("talonRake", "passLength", 30.0, 8.0, 128.0, "How long its pass is (centred on the target).");
    public static final Num RAKE_SPEED = d("talonRake", "passSpeed", 1.2, 0.2, 4.0, "Its speed on the pass, blocks a tick.");
    public static final Num RAKE_SECOND = d("talonRake", "secondPassHealth", 0.6, 0.0, 1.0, "At or under this share of its health it turns and rakes again, across the first pass. 0: never.");
    public static final Num RAKE_SECOND_TELE = t("talonRake", "secondTelegraphTicks", 24, 1, 400, "The second pass's warning.");
    public static final Num RAKE_DOWN = t("talonRake", "downTicks", 60, 0, 1200, "Its last pass ends with it on the ground for this long, where that is flat and open. 0: it flies on.");
    public static final Num RAKE_CD = t("talonRake", "cooldown", 240, 0, 12000, "Ticks before it is picked again.");
    public static final Num DD_TELE = t("downdraft", "telegraphTicks", 30, 1, 400, "Wings rise and hold, sucking the dust up under it; it rises again before each beat.");
    public static final Num DD_BEATS = t("downdraft", "beats", 3, 1, 16, "Wing beats.");
    public static final Num DD_EVERY = t("downdraft", "beatEvery", 20, 10, 200, "Ticks between beats.");
    public static final Num DD_DAMAGE = d("downdraft", "damagePerBeat", 3.0, 0.0, 100.0, "Damage of a beat to anyone standing under it (none crouching).");
    public static final Num DD_RADIUS = d("downdraft", "radius", 10.0, 2.0, 32.0, "How far out a beat reaches.");
    public static final Num DD_PUSH = d("downdraft", "push", 3.0, 0.0, 8.0, "How hard a beat pushes outward.");
    public static final Num DD_CROUCH = d("downdraft", "crouchPushShare", 0.2, 0.0, 1.0, "Share of the push someone crouching takes.");
    public static final Num DD_HEIGHT = d("downdraft", "hoverHeight", 8.0, 2.0, 32.0, "It hovers this high while it beats.");
    public static final Num DD_LOW = t("downdraft", "lowHoverTicks", 80, 0, 400, "Afterwards it hangs low this long: an opening for arrows, and its legs are in reach of swords.");
    public static final Num DD_CD = t("downdraft", "cooldown", 360, 0, 12000, "Ticks before it is picked again.");
    public static final Num GC_TELE = t("groundingChain", "telegraphTicks", 20, 1, 400, "Its chin glows pale gold and a chain rattles before it spits.");
    public static final Num GC_DAMAGE = d("groundingChain", "damage", 2.0, 0.0, 100.0, "Damage of the chain when it catches (never fall damage).");
    public static final Num GC_SPEED = d("groundingChain", "chainSpeed", 1.4, 0.2, 4.0, "The drawn chain's speed, blocks a tick.");
    public static final Num GC_HEIGHT = d("groundingChain", "minHeight", 10.0, 0.0, 64.0, "Only at fliers, or players this far over the ground.");
    public static final Num GC_RANGE = d("groundingChain", "range", 80.0, 4.0, 256.0, "It goes for no flier farther off than this. While its chain rattles it flies after them.");
    public static final Num GC_GAIN = d("groundingChain", "gain", 1.2, 0.0, 4.0, "The chain flies at least this much faster than whoever it is after, blocks a tick: they turn or take cover, never just outrun it.");
    public static final Num GC_TOP = d("groundingChain", "topSpeed", 4.0, 0.2, 8.0, "And at most this fast.");
    public static final Num GC_REACH = d("groundingChain", "reach", 180.0, 4.0, 512.0, "It falls slack after flying this far.");
    public static final Num GC_STANDOFF = d("groundingChain", "standoff", 20.0, 0.0, 128.0, "How near it flies up to them while the chain rattles, blocks.");
    public static final Num GC_WAIT = t("groundingChain", "waitTicks", 60, 5, 400, "Longest it waits to see whether its chain catches before it goes on: whoever is caught it can then set upon.");
    public static final Num GC_FOLD = t("groundingChain", "elytraFoldTicks", 100, 0, 1200, "A caught glider's wings stay folded this long.");
    public static final Num GC_CD = t("groundingChain", "cooldown", 200, 0, 12000, "Ticks before it is picked again.");

    // ---- phase 3, Unbound ----
    public static final Num DIVE_CLIMB = d("starfallDive", "climb", 45.0, 8.0, 128.0, "It climbs this high over its target before it dives.");
    public static final Num DIVE_TELE = t("starfallDive", "telegraphTicks", 40, 1, 400, "Its lines flare and the ground under its target trembles, harder and harder.");
    public static final Num DIVE_LOCK = t("starfallDive", "lockTicks", 20, 0, 400, "The trembling ground follows its target until this many ticks before the telegraph ends, then stays put: the moment to run.");
    public static final Num DIVE_WAVE_DELAY = t("starfallDive", "waveDelayTicks", 6, 0, 100, "The shock starts to run this long after it lands, so it can be seen coming.");
    public static final Num DIVE_WAVE = t("starfallDive", "waveTicks", 12, 1, 100, "The shock runs along the ground from innerRadius to outerRadius over this long; jump it.");
    public static final Num DIVE_INNER = d("starfallDive", "innerDamage", 16.0, 0.0, 100.0, "Damage within innerRadius of where it lands.");
    public static final Num DIVE_INNER_R = d("starfallDive", "innerRadius", 6.0, 1.0, 32.0, "The inner radius.");
    public static final Num DIVE_OUTER = d("starfallDive", "outerDamage", 7.0, 0.0, 100.0, "Damage of the shock to anyone standing on the ground as it passes.");
    public static final Num DIVE_OUTER_R = d("starfallDive", "outerRadius", 10.0, 1.0, 32.0, "The outer radius.");
    public static final Num DIVE_SPEED = d("starfallDive", "diveSpeed", 2.5, 0.5, 6.0, "Its speed in the dive, blocks a tick.");
    public static final Num DIVE_RECOVER = t("starfallDive", "recoverTicks", 100, 0, 400, "It stays down this long after landing: in reach of swords.");
    public static final Num DIVE_STAGGER = t("starfallDive", "staggerTicks", 80, 0, 400, "A dive into a tower staggers it this long.");
    public static final Num DIVE_CD = t("starfallDive", "cooldown", 320, 0, 12000, "Ticks before it is picked again.");
    public static final Num BAR_HEIGHT = d("abyssBarrage", "hoverHeight", 30.0, 4.0, 96.0, "It circles this high while it throws.");
    public static final Num BAR_ORBS = t("abyssBarrage", "orbs", 6, 1, 64, "Orbs.");
    public static final Num BAR_PER = t("abyssBarrage", "orbsPerFighter", 2, 0, 16, "Extra orbs for each fighter past the first.");
    public static final Num BAR_RISE = d("abyssBarrage", "lobRise", 6.0, 0.0, 64.0, "Each orb rises this high out of its mouth before it falls.");
    public static final Num BAR_WARN = t("abyssBarrage", "warnTicks", 30, 1, 400, "Each orb is spat this long before it lands, in sight the whole way, the ground trembling under it.");
    public static final Num BAR_SPACING = t("abyssBarrage", "spacingTicks", 5, 1, 100, "Orbs land this many ticks apart, in order.");
    public static final Num BAR_DAMAGE = d("abyssBarrage", "orbDamage", 5.0, 0.0, 100.0, "Damage of an orb to anyone it lands on.");
    public static final Num BAR_R = d("abyssBarrage", "orbRadius", 2.8, 0.5, 16.0, "How far round it an orb splashes.");
    public static final Num BAR_SPREAD = d("abyssBarrage", "spread", 10.0, 0.0, 64.0, "Orbs past one per fighter fall within this of a fighter.");
    public static final Num BAR_POOL_DPS = d("abyssBarrage", "poolDps", 2.0, 0.0, 100.0, "Damage a second in an orb's pool.");
    public static final Num BAR_POOL_TICKS = t("abyssBarrage", "poolTicks", 80, 0, 1200, "How long an orb's pool lasts.");
    public static final Num BAR_CD = t("abyssBarrage", "cooldown", 300, 0, 12000, "Ticks before it is picked again.");
    public static final Num SP_HEIGHT = d("spiralBreath", "hoverHeight", 15.0, 4.0, 64.0, "It rises this high over its perch.");
    public static final Num SP_TELE = t("spiralBreath", "telegraphTicks", 40, 1, 400, "The long inhale, breath creeping out along the ground where its arms will burn and drifting the way they will turn.");
    public static final Num SP_DAMAGE = d("spiralBreath", "touchDamage", 5.0, 0.0, 100.0, "Damage of an arm's touch.");
    public static final Num SP_REHIT = t("spiralBreath", "rehitTicks", 10, 1, 200, "The same player is hurt again no sooner than this.");
    public static final Num SP_ARMS = t("spiralBreath", "arms", 2, 1, 8, "Arms.");
    public static final Num SP_SPEED = d("spiralBreath", "degPerSec", 90.0, 5.0, 720.0, "How fast the arms turn, degrees a second.");
    public static final Num SP_RADIUS = d("spiralBreath", "radius", 27.0, 4.0, 96.0, "The arms' reach.");
    public static final Num SP_WIDTH = d("spiralBreath", "armWidth", 2.5, 0.5, 16.0, "An arm's width.");
    public static final Num SP_CLEAR = d("spiralBreath", "clearRadius", 3.0, 0.0, 16.0, "Under it, within this, the arms do not reach.");
    public static final Num SP_TICKS = t("spiralBreath", "ticks", 80, 10, 1200, "How long the arms turn.");
    public static final Num SP_CD = t("spiralBreath", "cooldown", 400, 0, 12000, "Ticks before it is picked again.");
    public static final Num TH_COIL = t("anchorThrash", "coilTicks", 20, 0, 400, "Chained by an anchor, it coils this long before it first thrashes.");
    public static final Num TH_DAMAGE = d("anchorThrash", "thrashDamage", 9.0, 0.0, 100.0, "Damage of a thrash to anyone within thrashRadius of its body.");
    public static final Num TH_RADIUS = d("anchorThrash", "thrashRadius", 8.0, 1.0, 32.0, "A thrash's reach.");
    public static final Num TH_EVERY = t("anchorThrash", "thrashEvery", 30, 10, 400, "Ticks between thrashes.");
    public static final Num TH_FLASH = t("anchorThrash", "flashTicks", 10, 1, 100, "It bunches up this long before each thrash, its lines flaring.");
    public static final Num TH_PUSH = d("anchorThrash", "push", 1.5, 0.0, 8.0, "How hard a thrash throws.");
    public static final Num TH_HEAD = d("anchorThrash", "headMultiplier", 1.5, 1.0, 10.0, "While chained, blows to its glowing head do this much more.");
    public static final Num LB_FIRST = d("lastBreath", "firstAt", 0.15, 0.0, 1.0, "It first uses Last Breath at this share of its health, then whenever it is ready.");
    public static final Num LB_HEIGHT = d("lastBreath", "height", 40.0, 8.0, 128.0, "It hangs this high over its perch.");
    public static final Num LB_CHARGE = t("lastBreath", "chargeTicks", 100, 20, 1200, "Its throat glows this long, five rising chimes, before it breathes.");
    public static final Num LB_DAMAGE = d("lastBreath", "damageInSight", 14.0, 0.0, 100.0, "Damage to anyone it can see when it breathes.");
    public static final Num LB_WIDTH = d("lastBreath", "width", 2.6, 0.2, 16.0, "How wide its torrent is, blocks.");
    public static final Num LB_SHOW = t("lastBreath", "breathTicks", 14, 1, 200, "Ticks it goes on breathing: the torrent hurts as it comes, and is seen this long.");
    public static final Num LB_COVER = t("lastBreath", "coverBlocks", 2, 1, 16, "This many solid blocks between its head and you is cover.");
    public static final Num LB_RANGE = d("lastBreath", "range", 96.0, 8.0, 512.0, "Its reach.");
    public static final Num LB_CD = t("lastBreath", "cooldown", 1200, 0, 24000, "Ticks before it is used again.");

    /** Defines the section; called while the STARTUP spec is built. */
    static void define(ModConfigSpec.Builder b) {
        b.comment("The dragon's fight: three phases (Tower Watch while a crystal stands, the Hunt, Unbound at phase3Health; no health floor;",
                "in every phase it still lands on its perch now and then), fourteen attacks, each telegraphed (cyan: breath, or where a hit",
                "lands, pale gold chains; never fire) with a counter. Wild dragons use a subset; young dragons never attack.")
                .push("dragonAttacks");
        ENABLED = b.comment("Whether the dragon uses the new attacks at all (off: vanilla's strafes and charges only).").define("enabled", true);
        AGE_SCALE = b.comment("Telegraphs last longer on a slow (old) dragon and shorter on a fast (young) one: base / age speed.").define("telegraphAgeScale", true);
        ROTATE = b.comment("The next attack prefers a fighter it did not aim at last.").define("rotateTargets", true);
        WILD = b.comment("Whether wild dragons use their subset of the attacks (Breath Strafe, Lane Charge, Talon Rake, Grounding Chain;",
                "cornered, Starfall Dive and Breath Sweep). Hunting whoever hurt their young, they only strafe and charge.").define("wildAttacks", true);
        Map<String, List<Num>> sections = new LinkedHashMap<>();
        for (Num n : ALL) sections.computeIfAbsent(n.section, k -> new ArrayList<>()).add(n);
        for (var e : sections.entrySet()) {
            if (!e.getKey().isEmpty()) b.push(e.getKey());
            for (Num n : e.getValue()) {
                if (n.section.equals("downdraft") && n.key.equals("lowHoverTicks"))
                    DEFLECT = b.comment("A beat throws arrows and other projectiles near it back.").define("deflectProjectiles", true);
                n.value = n.integer ? b.comment(n.comment).defineInRange(n.key, (int) n.def, (int) n.min, (int) n.max)
                        : b.comment(n.comment).defineInRange(n.key, n.def, n.min, n.max);
            }
            if (!e.getKey().isEmpty()) b.pop();
        }
        b.pop();
    }

    private static boolean safeB(ModConfigSpec.BooleanValue v, boolean fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    /** Tests: null follows the config. */
    public static Boolean enabledOverride;

    public static boolean enabled() { return enabledOverride != null ? enabledOverride : safeB(ENABLED, true); }
    public static boolean telegraphAgeScale() { return safeB(AGE_SCALE, true); }
    public static boolean rotateTargets() { return safeB(ROTATE, true); }
    public static boolean wildAttacks() { return safeB(WILD, true); }
    public static boolean deflectProjectiles() { return safeB(DEFLECT, true); }
}
