package io.github.rowena151.endoverhaul.config;

import io.github.rowena151.endoverhaul.terrain.Dragonfall;
import net.neoforged.neoforge.common.ModConfigSpec;

/** The Bone Shoals (2026-12-22), in the STARTUP spec under {@code deepLayer.boneShoals}: the ground, the skeleton, its marrow and what grows on it. */
public final class BoneShoalsConfig {
    private BoneShoalsConfig() {}

    private static ModConfigSpec.BooleanValue ENABLED;
    private static ModConfigSpec.IntValue CELL, TRIES, SPLINTER_MIN, SPLINTER_MAX, BREATH, TRAVEL, GLOW, FULL_MOST, FULL_LIGHT, LIT_LIGHT, DIM_LIGHT, PLUME_LIGHT, PLUME_SHUT, MARROW_MOST, CREAK, INHALE, BLOW, BLOW_REACH, FOG, BREATH_LIGHT, BREATH_IDLE_LIGHT, OWN_EVERY, OWN_REST, OWN_INHALE, OWN_BLOW, OWN_REACH, OWN_MARROW, OWN_GLOW;
    private static ModConfigSpec.DoubleValue CHANCE, SCALE_MIN, SCALE_MAX, HALF, REACH, TOP, TOP_VARY, PLATE, CRACK, TILT, TROUGH, HEAVE, THICK_MIN, THICK_MAX, KEEL, GONE, BOTTOM;
    private static ModConfigSpec.DoubleValue MARROW_SHARE, FULL_CHANCE, DUST, BROKEN, BOULDER, BOULDER_MIN, BOULDER_MAX, SCRAP, SPLINTER, PLUMES, PLUME_CHANCE, PLUME_NEAR, PLUME_SNEAK, MARROW_HEAL, MARROW_HEALTH, BLOW_PUSH, OWN_PUSH, OWN_FULL;

    static void define(ModConfigSpec.Builder b) {
        Dragonfall.Settings d = Dragonfall.Settings.DEFAULT;
        b.comment("The Bone Shoals (2026-12-22): where a dragon fell through the deep layer. Shattered ground with its skeleton lying across it.").push("boneShoals");
        ENABLED = b.define("enabled", d.enabled());
        CELL = b.comment("Grid that may hold one fall a cell, blocks (never less than the length of the ground).").defineInRange("cell", d.cell(), 260, 8192);
        CHANCE = b.comment("Chance a cell holds one, where it has open void enough.").defineInRange("chance", d.chance(), 0.0, 1.0);
        TRIES = b.comment("Spots tried in a cell for one with open void enough.").defineInRange("tries", d.tries(), 1, 512);
        SCALE_MIN = b.comment("Smallest dragon (1: about 185 blocks from its horns to the tip of its tail).").defineInRange("scaleMin", d.scaleMin(), 0.5, 1.15);
        SCALE_MAX = b.comment("Greatest dragon.").defineInRange("scaleMax", d.scaleMax(), 0.5, 1.15);
        FOG = b.comment("Client: the fog's colour there, 0xRRGGBB: the pale haze of bone dust, in place of deepFogColor.").defineInRange("fogColor", 0x46525B, 0, 0xFFFFFF);
        b.comment("The shattered ground.").push("ground");
        HALF = b.comment("Half the length of the middle line the ground reaches out from, blocks at size 1 (no less than the skeleton needs).").defineInRange("half", d.half(), 38.0, 128.0);
        REACH = b.comment("How far the ground reaches from that line, blocks at size 1.").defineInRange("reach", d.reach(), 58.0, 128.0);
        TOP = b.comment("Height of the ground, y (higher, and the greatest ribs would stand past the deep layer).").defineInRange("top", d.top(), -50.0, -40.0);
        TOP_VARY = b.comment("How far one plate stands over or under it, blocks.").defineInRange("topVary", d.topVary(), 0.0, 8.0);
        PLATE = b.comment("Size of a plate, blocks.").defineInRange("plate", d.plate(), 6.0, 64.0);
        CRACK = b.comment("Widest crack between two plates, blocks (narrower by the body).").defineInRange("crack", d.crack(), 0.0, 16.0);
        TILT = b.comment("Steepest a plate leans, blocks up for each block across.").defineInRange("tilt", d.tilt(), 0.0, 1.0);
        TROUGH = b.comment("How deep the body struck into the ground, blocks.").defineInRange("trough", d.trough(), 0.0, 10.0);
        HEAVE = b.comment("How high the ground was thrown up beside it, blocks.").defineInRange("heave", d.heave(), 0.0, 16.0);
        THICK_MIN = b.comment("Thinnest plate, blocks.").defineInRange("thickMin", d.thickMin(), 1.0, 20.0);
        THICK_MAX = b.comment("Thickest plate, blocks.").defineInRange("thickMax", d.thickMax(), 1.0, 20.0);
        KEEL = b.comment("Deepest a plate's underside hangs below that, blocks.").defineInRange("keel", d.keel(), 0.0, 32.0);
        GONE = b.comment("Share of the plates at the edge that fell away.").defineInRange("gone", d.gone(), 0.0, 1.0);
        BOTTOM = b.comment("No rock hangs below this y.").defineInRange("bottomMin", d.bottomMin(), -56.0, -40.0);
        DUST = b.comment("Share of the ground under pale dust: End Stone ground to powder, in patches.").defineInRange("dustCover", 0.2, 0.0, 1.0);
        BROKEN = b.comment("Share of the ground that lies in rubble, in patches: Cobbled Void Slate, and End Cobblestone where the dust is.").defineInRange("brokenCover", 0.3, 0.0, 1.0);
        BOULDER = b.comment("Chance a chunk's ground holds a lump of the End Stone the dragon brought down with it.").defineInRange("boulderChance", 0.35, 0.0, 1.0);
        BOULDER_MIN = b.comment("Smallest such lump, blocks from its middle.").defineInRange("boulderMin", 1.3, 0.5, 3.0);
        BOULDER_MAX = b.comment("Greatest.").defineInRange("boulderMax", 2.8, 0.5, 3.0);
        SCRAP = b.comment("Chance a block of the ground carries a loose scrap of bone.").defineInRange("scrapChance", 0.004, 0.0, 1.0);
        SPLINTER = b.comment("Chance a chunk out of the skeleton's reach holds the end of a rib that flew off and stands in the ground.").defineInRange("splinterChance", 0.6, 0.0, 1.0);
        SPLINTER_MIN = b.comment("Shortest such rib end, blocks.").defineInRange("splinterMin", 5, 2, 16);
        SPLINTER_MAX = b.comment("Tallest.").defineInRange("splinterMax", 11, 2, 16);
        b.pop();
        b.comment("The marrow, and the breath still in the bones: a light that runs from the tail to the skull.").push("marrow");
        MARROW_SHARE = b.comment("Share of the bones' open faces with marrow showing, in streaks.").defineInRange("share", 0.07, 0.0, 1.0);
        BREATH = b.comment("Ticks from one breath to the next, while a player is there.").defineInRange("breathTicks", 3600, 200, 1728000);
        TRAVEL = b.comment("Ticks the light takes from the tail to the skull.").defineInRange("travelTicks", 260, 20, 2400);
        GLOW = b.comment("Ticks marrow stays lit once the light has reached it.").defineInRange("glowTicks", 500, 20, 24000);
        FULL_CHANCE = b.comment("Chance lit marrow swells full, to be scooped out by hand.").defineInRange("fullChance", 0.02, 0.0, 1.0);
        FULL_MOST = b.comment("Most full marrow one skeleton holds at a time; no more swells past it.").defineInRange("fullMost", 10, 0, 4096);
        FULL_LIGHT = b.comment("Light of full marrow.").defineInRange("fullLight", 11, 0, 15);
        LIT_LIGHT = b.comment("Light of marrow the breath has lit.").defineInRange("litLight", 8, 0, 15);
        DIM_LIGHT = b.comment("Light of marrow between breaths.").defineInRange("dimLight", 2, 0, 15);
        CREAK = b.comment("Ticks between the creaks of the bones as the light passes (0: none).").defineInRange("creakTicks", 26, 0, 1200);
        INHALE = b.comment("Ticks the jaws draw air in before they breathe out.").defineInRange("inhaleTicks", 60, 1, 1200);
        BLOW = b.comment("Ticks the breath goes on blowing.").defineInRange("blowTicks", 34, 1, 1200);
        BLOW_REACH = b.comment("How far the breath blows out of the skull's jaws, blocks (0: not at all).").defineInRange("blowReach", 18, 0, 64);
        BLOW_PUSH = b.comment("How hard it pushes whoever stands before the jaws: speed gained each tick, blocks a tick, at its strongest.").defineInRange("blowPush", 0.126, 0.0, 1.0);
        MARROW_HEAL = b.comment("Health Dragon Marrow gives back to the beast it is fed to.").defineInRange("heal", 20.0, 0.0, 1024.0);
        MARROW_HEALTH = b.comment("Greatest health each Dragon Marrow adds to a beast for good.").defineInRange("health", 4.0, 0.0, 1024.0);
        MARROW_MOST = b.comment("How many Dragon Marrow make one beast hardier; more only heal it.").defineInRange("most", 5, 0, 1024);
        b.pop();
        b.comment("Breath Bones: the dragon's breath comes from them. Set down anywhere, one breathes by itself out of its open end.").push("breathBone");
        OWN_EVERY = b.comment("Ticks between the breaths of one set down by a player.").defineInRange("every", 1200, 100, 1728000);
        OWN_REST = b.comment("Ticks it needs after a breath before a redstone signal gets another.").defineInRange("rest", 40, 0, 72000);
        OWN_INHALE = b.comment("Ticks it draws air in before it blows.").defineInRange("inhale", 16, 0, 200);
        OWN_BLOW = b.comment("Ticks it blows.").defineInRange("blow", 20, 1, 200);
        OWN_REACH = b.comment("How far it blows, blocks; a full block in the way stops it (0: not at all).").defineInRange("reach", 8, 0, 32);
        OWN_PUSH = b.comment("How hard it pushes: speed gained each tick, blocks a tick, at its strongest.").defineInRange("push", 0.12, 0.0, 1.0);
        OWN_MARROW = b.comment("How many bones its breath runs through, block to block from it, lighting the Marrow Bones among them.").defineInRange("marrow", 64, 0, 512);
        OWN_GLOW = b.comment("Ticks that marrow stays lit.").defineInRange("glow", 200, 1, 24000);
        OWN_FULL = b.comment("Chance one Marrow Bone among them swells full from a breath it takes by itself (never from one a signal gets out of it).").defineInRange("fullChance", 0.15, 0.0, 1.0);
        BREATH_IDLE_LIGHT = b.comment("Light of a Breath Bone.").defineInRange("light", 4, 0, 15);
        BREATH_LIGHT = b.comment("Light of one that breathes.").defineInRange("breathingLight", 9, 0, 15);
        b.pop();
        b.comment("Bone Plumes: feathered worms that live in the bones and draw in when someone comes near.").push("plumes");
        PLUMES = b.comment("Share of the bones where they grow.").defineInRange("cover", 0.3, 0.0, 1.0);
        PLUME_CHANCE = b.comment("Chance an open face of bone there carries one.").defineInRange("chance", 0.16, 0.0, 1.0);
        PLUME_NEAR = b.comment("How near a player comes before one draws in, blocks (0: never).").defineInRange("near", 4.5, 0.0, 12.0);
        PLUME_SNEAK = b.comment("The same for a player who sneaks.").defineInRange("nearSneaking", 1.4, 0.0, 12.0);
        PLUME_SHUT = b.comment("Ticks one stays drawn in after they have gone.").defineInRange("shutTicks", 50, 2, 12000);
        PLUME_LIGHT = b.comment("Light of an open plume (a shut one gives none).").defineInRange("light", 6, 0, 15);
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

    private static volatile Dragonfall.Settings settings;

    /** The shape maths' numbers (STARTUP: read once). */
    public static Dragonfall.Settings fall() {
        Dragonfall.Settings s = settings;
        if (s != null) return s;
        Dragonfall.Settings d = Dragonfall.Settings.DEFAULT;
        double far = (get(HALF, d.half()) + get(REACH, d.reach())) * Math.max(get(SCALE_MIN, d.scaleMin()), get(SCALE_MAX, d.scaleMax()));
        int cell = Math.max(get(CELL, d.cell()), (int) Math.ceil(2 * (far + 2))); // a fall past its own cell would be cut off at the line
        s = new Dragonfall.Settings(get(ENABLED, d.enabled()), cell, get(CHANCE, d.chance()), get(TRIES, d.tries()), get(SCALE_MIN, d.scaleMin()), get(SCALE_MAX, d.scaleMax()),
                get(HALF, d.half()), get(REACH, d.reach()), get(TOP, d.top()), get(TOP_VARY, d.topVary()), get(PLATE, d.plate()), get(CRACK, d.crack()), get(TILT, d.tilt()),
                get(TROUGH, d.trough()), get(HEAVE, d.heave()), get(THICK_MIN, d.thickMin()), get(THICK_MAX, d.thickMax()), get(KEEL, d.keel()), get(GONE, d.gone()), get(BOTTOM, d.bottomMin()));
        if (ENABLED != null) settings = s;
        return s;
    }

    public static int fogColor() { return get(FOG, 0x46525B); }
    public static double dustCover() { return get(DUST, 0.2); }
    public static double brokenCover() { return get(BROKEN, 0.3); }
    public static double boulderChance() { return get(BOULDER, 0.35); }
    public static double boulderMin() { return get(BOULDER_MIN, 1.3); }
    public static double boulderMax() { return Math.max(boulderMin(), get(BOULDER_MAX, 2.8)); }
    public static double splinterChance() { return get(SPLINTER, 0.6); }
    public static int splinterMin() { return get(SPLINTER_MIN, 5); }
    public static int splinterMax() { return get(SPLINTER_MAX, 11); }
    public static double scrapChance() { return get(SCRAP, 0.004); }
    public static double marrowShare() { return get(MARROW_SHARE, 0.07); }
    public static int breathTicks() { return Math.max(get(BREATH, 3600), travelTicks() + Math.max(glowTicks(), blowTicks()) + 20); }
    public static int travelTicks() { return get(TRAVEL, 260); }
    public static int glowTicks() { return get(GLOW, 500); }
    public static double fullChance() { return get(FULL_CHANCE, 0.02); }
    public static int fullMost() { return get(FULL_MOST, 10); }
    public static int fullLight() { return get(FULL_LIGHT, 11); }
    public static int litLight() { return get(LIT_LIGHT, 8); }
    public static int dimLight() { return get(DIM_LIGHT, 2); }
    public static int creakTicks() { return get(CREAK, 26); }
    public static int inhaleTicks() { return get(INHALE, 60); }
    public static int blowTicks() { return get(BLOW, 34); }
    public static int blowReach() { return get(BLOW_REACH, 18); }
    public static double blowPush() { return get(BLOW_PUSH, 0.126); }
    public static double marrowHeal() { return get(MARROW_HEAL, 20.0); }
    public static double marrowHealth() { return get(MARROW_HEALTH, 4.0); }
    public static int marrowMost() { return get(MARROW_MOST, 5); }
    public static int boneEvery() { return get(OWN_EVERY, 1200); }
    public static int boneRest() { return get(OWN_REST, 40); }
    public static int boneInhale() { return get(OWN_INHALE, 16); }
    public static int boneBlow() { return get(OWN_BLOW, 20); }
    public static int boneReach() { return get(OWN_REACH, 8); }
    public static double bonePush() { return get(OWN_PUSH, 0.12); }
    public static int boneMarrow() { return get(OWN_MARROW, 64); }
    public static int boneGlow() { return get(OWN_GLOW, 200); }
    public static double boneFullChance() { return get(OWN_FULL, 0.15); }
    public static int boneLight() { return get(BREATH_IDLE_LIGHT, 4); }
    public static int boneBreathingLight() { return get(BREATH_LIGHT, 9); }
    public static double plumeCover() { return get(PLUMES, 0.3); }
    public static double plumeChance() { return get(PLUME_CHANCE, 0.16); }
    public static double plumeNear() { return get(PLUME_NEAR, 4.5); }
    public static double plumeNearSneaking() { return get(PLUME_SNEAK, 1.4); }
    public static int plumeShutTicks() { return get(PLUME_SHUT, 50); }
    public static int plumeLight() { return get(PLUME_LIGHT, 6); }
}
