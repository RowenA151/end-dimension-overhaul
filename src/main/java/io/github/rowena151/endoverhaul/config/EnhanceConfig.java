package io.github.rowena151.endoverhaul.config;

import io.github.rowena151.endoverhaul.config.DragonAttackConfig.Num;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Enhancements and the creatures that charge their materials ({@code enhance/}, docs/24), in {@link EndOverhaulConfig}'s STARTUP spec under {@code enhancements}. */
public final class EnhanceConfig {
    private EnhanceConfig() {}

    private static final int DAY = 24000;
    private static final List<Num> ALL = new ArrayList<>();

    /** A number for each level of an enhancement, I to III. */
    public record Levels(Num one, Num two, Num three) {
        /** What it is at {@code level}; 0 below I, and III's above it. */
        public double at(int level) {
            return level <= 0 ? 0 : (level == 1 ? one : level == 2 ? two : three).get();
        }

        public int ticks(int level) {
            return (int) Math.round(at(level));
        }
    }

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

    private static Levels levels(String section, String key, double one, double two, double three, double min, double max, String comment) {
        return new Levels(d(section, key + "1", one, min, max, comment + " At level I."), d(section, key + "2", two, min, max, "At level II."),
                d(section, key + "3", three, min, max, "At level III."));
    }

    private static Levels ticks(String section, String key, int one, int two, int three, String comment) {
        return new Levels(t(section, key + "1", one, 0, DAY, comment + " At level I."), t(section, key + "2", two, 0, DAY, "At level II."),
                t(section, key + "3", three, 0, DAY, "At level III."));
    }

    // ---- how many
    public static final Num HELD_SLOTS = t("slots", "held", 3, 1, 8, "Enhancements a weapon, tool or shield holds. A full one takes a new one for its oldest.");
    public static final Num WORN_SLOTS = t("slots", "worn", 1, 1, 8, "Enhancements one piece of armor holds. The same one on several worn pieces adds up.");
    public static final Num FULL_SWING = d("slots", "fullSwing", 0.9, 0.0, 1.0, "How far a swing must have recovered to throw, chain or hang what it hits (0 to 1).");

    // ---- Anchored
    public static final Num DRAW_RANGE = d("anchored", "shieldDrawRange", 6.0, 0.0, 32.0, "From level II a raised shield draws in loose items within this many blocks.");
    public static final Num RETURN_RANGE = d("anchored", "arrowReturnRange", 64.0, 0.0, 256.0, "An arrow that missed comes back from this far, blocks.");
    public static final Num RETURN_AFTER = t("anchored", "arrowReturnTicks", 15, 0, DAY, "Ticks it lies there first.");
    public static final Num RESCUE_BELOW = t("anchored", "rescueBelow", 8, 0, 60, "Blocks below the world's floor a wearer falls before the armor brings them back (the void hurts from 64 below).");
    public static final Num RESCUE_RANGE = t("anchored", "rescueRange", 64, 0, 512, "The most blocks away the last ground they stood on may be.");
    public static final Num RESCUE_LIFT = t("anchored", "rescueLift", 48, 0, 384, "With no such ground, the height over the world's floor they are lifted to instead, with Slow Falling.");
    public static final Num RESCUE_SLOW_FALL = t("anchored", "rescueSlowFallTicks", 300, 0, DAY, "Ticks of Slow Falling then. The armor rests only while it lasts.");
    public static final Num RESCUE_WEAR = t("anchored", "rescueDurability", 20, 0, 1000, "Durability each time costs.");
    public static final Levels RESCUE_REST = ticks("anchored", "rescueCooldownTicks", 3600, 2400, 1200, "Ticks before armor brings its wearer back from the void again.");

    // ---- Drift
    public static final Levels HANG = ticks("drift", "hangTicks", 20, 30, 40, "Ticks a struck or blocked attacker hangs in the air.");
    public static final Num HANG_LIFT = d("drift", "hangLift", 0.32, 0.0, 2.0, "How hard it is lifted off the ground, blocks a tick.");
    public static final Levels ARROWS = ticks("drift", "hangingArrows", 5, 7, 9, "Arrows shot while crouching that can hang in the air at once.");
    public static final Num ARROW_HANGS = t("drift", "arrowHangTicks", 400, 1, DAY, "Ticks an arrow hangs before it drops.");
    public static final Num STRAIGHT = t("drift", "straightTicks", 80, 0, DAY, "Ticks an arrow flies straight before it begins to drop.");
    public static final Num ARROWS_REACH = d("drift", "arrowReach", 48.0, 1.0, 128.0, "Hanging arrows within this many blocks go with your next shot.");
    public static final Levels FLOAT = levels("drift", "floatSpeed", 0.3, 0.2, 0.12, 0.04, 4.0, "Fastest you sink while you hold jump, blocks a tick.");

    // ---- Upfall
    public static final Num THROW = d("upfall", "throwBlocks", 3.0, 0.0, 64.0, "Blocks a full swing throws its target up.");
    public static final Num THROW_AXE = d("upfall", "throwBlocksAxe", 6.0, 0.0, 64.0, "The same for an axe, and a fully drawn shot.");
    public static final Num THROW_MACE = d("upfall", "throwBlocksMace", 10.0, 0.0, 64.0, "The same for a mace.");
    public static final Levels THROW_MORE = levels("upfall", "throwTimes", 1.0, 1.4, 1.8, 0.0, 10.0, "What those are multiplied by.");
    public static final Num THROW_REST = t("upfall", "throwCooldownTicks", 60, 0, DAY, "Ticks before the same target can be thrown again.");
    public static final Levels JUMPS = ticks("upfall", "airJumps", 1, 2, 3, "Extra jumps in the air before you must land.");
    public static final Num JUMP = d("upfall", "airJumpSpeed", 0.52, 0.0, 3.0, "How hard such a jump lifts you, blocks a tick (a jump off the ground: 0.42).");

    // ---- Chained
    public static final Levels STAKE = ticks("chained", "stakeTicks", 60, 80, 100, "Ticks a struck or blocked attacker is held by its chain.");
    public static final Levels REEL = levels("chained", "reelTimes", 1.0, 1.35, 1.7, 0.1, 10.0, "How fast a shot reels in what it hits, times gear.shotChain.reelSpeed.");
    public static final Levels STEADY = levels("chained", "steady", 0.4, 0.7, 1.0, 0.0, 1.0, "Share of a knock worn armor takes off. At III nothing lifts or drags the wearer either.");

    // ---- Pinned
    public static final Levels PIN = ticks("pinned", "pinTicks", 80, 120, 160, "Ticks a struck or blocked attacker can't teleport.");
    public static final Levels PIN_RANGE = levels("pinned", "wornRange", 4.0, 6.0, 8.0, 0.0, 64.0, "Blocks round the wearer in which no creature can teleport.");

    // ---- Rebound
    public static final Levels SWING_WINDOW = ticks("rebound", "swingTicks", 5, 7, 9, "Ticks from the start of a rested swing in which it sends a shot back.");
    public static final Levels SHIELD_WINDOW = ticks("rebound", "shieldTicks", 10, 13, 16, "Ticks from starting to raise a shield in which it does (a shield blocks from the fifth on).");
    public static final Levels BOUNCES = ticks("rebound", "bounces", 1, 2, 3, "Walls a shot bounces off before it sticks.");
    public static final Num BOUNCE_KEEPS = d("rebound", "bounceKeeps", 0.75, 0.05, 1.0, "Share of its speed a shot keeps at each.");
    public static final Levels GLANCE_REST = ticks("rebound", "glanceCooldownTicks", 40, 30, 20, "Ticks before a shot glances off a crouching wearer again.");

    // ---- Hushed
    public static final Levels AMBUSH = levels("hushed", "ambushTimes", 1.5, 1.75, 2.0, 1.0, 10.0, "What the first blow on something that isn't after anyone is multiplied by.");
    public static final Levels UNSEEN_SHOT = ticks("hushed", "unseenShotTicks", 40, 80, 120, "Ticks a creature that was shot doesn't notice who did it.");
    public static final Levels UNSEEN_SHIELD = ticks("hushed", "unseenShieldTicks", 40, 60, 80, "Ticks a blocked attacker loses you for.");
    public static final Levels VISIBLE = levels("hushed", "visibility", 0.5, 0.35, 0.2, 0.0, 1.0, "Share of the usual distance creatures notice a wearer from.");

    // ---- the creatures that charge a material
    public static final Num STILLED = t("charging", "stilledTicks", 120, 1, DAY, "Ticks a freed Stilled works a Dragon Scale in its hands.");
    public static final Num MOONFISH = t("charging", "moonfishTicks", 160, 1, DAY, "Ticks a Moonfish carries a Drift Crystal round in its bubble.");
    public static final Num SHARDMOLE = t("charging", "shardmoleTicks", 70, 1, DAY, "Ticks a Storm Shardmole takes over an Upfall Shard; the lightning comes halfway.");
    public static final Num CHAINBOUND = t("charging", "chainboundTicks", 70, 1, DAY, "Ticks a Chainbound Crawler worries a Chain it bit into.");
    public static final Num CHAINBOUND_REST = t("charging", "chainboundCooldownTicks", 400, 0, DAY, "Ticks before it bites into another.");
    public static final Num ENDERMAN = t("charging", "endermanTicks", 110, 1, DAY, "Ticks an Enderman holds a Pinstone and tries to teleport with it.");
    public static final Num KNUCKLEBONE = t("charging", "knuckleboneTicks", 150, 1, DAY, "Ticks a Knucklebone tries a Shulker Shell on for a house.");
    public static final Num SCUTTER = t("charging", "scutterTicks", 110, 1, DAY, "Ticks a Hushed Scutter rolls in Moth Dust.");

    // ---- the Breath Horn
    public static final Num HORN_DAMAGE = d("breathHorn", "damage", 3.0, 0.0, 100.0, "Damage each breath does, through armor.");
    public static final Num HORN_EVERY = t("breathHorn", "breathEveryTicks", 10, 1, 200, "Ticks between breaths while it is blown.");
    public static final Num HORN_REACH = d("breathHorn", "reach", 5.0, 0.5, 32.0, "How far the breath goes, blocks.");
    public static final Num HORN_ARC = d("breathHorn", "arc", 70.0, 1.0, 360.0, "How wide it is, degrees.");
    public static final Num HORN_BREATHS = t("breathHorn", "breathsPerBottle", 12, 1, 1000, "Breaths a bottle of Dragon's Breath fills it with.");

    static void define(ModConfigSpec.Builder b) {
        b.comment("Enhancements, the creatures that charge their materials, and the Breath Horn.").push("enhancements");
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
