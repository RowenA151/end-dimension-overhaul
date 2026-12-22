package io.github.rowena151.endoverhaul.config;

import io.github.rowena151.endoverhaul.skylayer.SkyMoult;
import net.neoforged.neoforge.common.ModConfigSpec;

/** The Moult ({@link SkyMoult}) and what its skins are good for, in {@link SkyConfig}'s section under {@code skyLayer.moult}. */
public final class SkyMoultConfig {
    private SkyMoultConfig() {}

    private static final SkyMoult.Params D = SkyMoult.Params.DEFAULT;
    private static ModConfigSpec.IntValue CELL, RADIUS, NEEDLES_MIN, NEEDLES_MAX, STUMPS, DECK_MIN, DECK_MAX, URNS, SCALES,
            GROW_REACH, RUB_TICKS, GROW_BLOCKS, HUSK_TICKS, HUSK_COOLDOWN, HUSK_RANGE;
    private static ModConfigSpec.DoubleValue CHANCE, SWAGS, FLAGS, TATTERS, HOLES, TURNS, PERCH, SHED, HUSK_HEALTH, BOUNCE;

    static void define(ModConfigSpec.Builder b) {
        b.comment("The Moult (docs/22): a stand of needles hung with the skins dragons shed there.").push("moult");
        CELL = b.comment("At most one Moult per square of this many End blocks.").defineInRange("moultCell", D.cell(), 320, 16384);
        CHANCE = b.comment("Chance a square holds one.").defineInRange("moultChance", D.chance(), 0.0, 1.0);
        RADIUS = b.comment("Its biome's radius, End blocks (the needles stand 26 inside it at least).").defineInRange("moultRadius", D.radius(), 64, 128);
        NEEDLES_MIN = b.comment("Fewest needles.").defineInRange("needlesMin", D.needlesMin(), 4, 24);
        NEEDLES_MAX = b.comment("Most needles.").defineInRange("needlesMax", D.needlesMax(), 4, 24);
        STUMPS = b.comment("Needles broken off to a flat top, where a dragon can sit.").defineInRange("brokenNeedles", D.stumps(), 1, 8);
        DECK_MIN = b.comment("Lowest y the skins round the great needle hang at.").defineInRange("skinsMin", D.deckMin(), 344, 384);
        DECK_MAX = b.comment("Highest y the skins round the great needle hang at.").defineInRange("skinsMax", D.deckMax(), 344, 384);
        SWAGS = b.comment("Chance that two needles near each other are joined by a skin besides those that join them all.").defineInRange("extraSkins", D.swags(), 0.0, 1.0);
        FLAGS = b.comment("Chance of each torn sheet that may stream from a needle.").defineInRange("sheetChance", D.flags(), 0.0, 1.0);
        TATTERS = b.comment("Chance a rag hangs from a block of a skin's underside.").defineInRange("tatterChance", D.tatters(), 0.0, 1.0);
        HOLES = b.comment("How worn the skins are (0: whole; never worn along the way walked).").defineInRange("skinWear", D.holes(), 0.0, 0.6);
        TURNS = b.comment("Times the Great Skin winds round the great needle.").defineInRange("greatSkinTurns", D.turns(), 1.5, 3.5);
        URNS = b.comment("The First's Urns in the Great Skin's throat.").defineInRange("moultUrns", D.urns(), 0, 4);
        SCALES = b.comment("Scale Piles in the Great Skin and, half as many, on each broken needle.").defineInRange("moultScalePiles", D.scales(), 0, 8);
        PERCH = b.comment("Chance that a Veilwing done with a circle in a Moult comes down to shed (elsewhere: skyLife.dragonPerchChance).").defineInRange("moultPerchChance", 0.8, 0.0, 1.0);
        SHED = b.comment("Chance that a Veilwing leaves a Dragon Scale where it shed (elsewhere: skyLife.dragonShedChance).").defineInRange("moultShedChance", 0.5, 0.0, 1.0);
        RUB_TICKS = b.comment("Ticks a Veilwing must sit in a Moult before its old skin is off.").defineInRange("moultTicks", 200, 0, 72000);
        GROW_REACH = b.comment("A Veilwing that sheds hangs new skin where some is missing within this many blocks of it.").defineInRange("skinRenewReach", 48, 0, 96);
        GROW_BLOCKS = b.comment("Most blocks of new skin one visit hangs (0: none).").defineInRange("skinRenewBlocks", 96, 0, 4096);
        BOUNCE = b.comment("Dragon Slough: how much of a fall it gives back (0: none, 1: a slime block's). It never hurts to land on.").defineInRange("sloughSpring", 0.35, 0.0, 1.0);
        HUSK_TICKS = b.comment("Second Skin: ticks the empty skin stands and draws your hunters.").defineInRange("secondSkinTicks", 200, 20, 12000);
        HUSK_COOLDOWN = b.comment("Second Skin: ticks before you can slip out of another.").defineInRange("secondSkinCooldown", 600, 0, 72000);
        HUSK_RANGE = b.comment("Second Skin: hunters within this many blocks turn on the skin.").defineInRange("secondSkinRange", 48, 4, 128);
        HUSK_HEALTH = b.comment("Second Skin: how much the empty skin takes before it bursts.").defineInRange("secondSkinHealth", 20.0, 1.0, 1024.0);
        b.pop();
    }

    static SkyMoult.Params params() {
        int n = i(NEEDLES_MIN, D.needlesMin()), deck = i(DECK_MIN, D.deckMin());
        return new SkyMoult.Params(i(CELL, D.cell()), d(CHANCE, D.chance()), i(RADIUS, D.radius()), n, Math.max(n, i(NEEDLES_MAX, D.needlesMax())), i(STUMPS, D.stumps()),
                deck, Math.max(deck, i(DECK_MAX, D.deckMax())), d(SWAGS, D.swags()), d(FLAGS, D.flags()), d(TATTERS, D.tatters()), d(HOLES, D.holes()), d(TURNS, D.turns()),
                i(URNS, D.urns()), i(SCALES, D.scales()));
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

    public static double perchChance() { return d(PERCH, 0.8); }
    public static double shedChance() { return d(SHED, 0.5); }
    public static int rubTicks() { return i(RUB_TICKS, 200); }
    public static int renewReach() { return i(GROW_REACH, 48); }
    public static int renewBlocks() { return i(GROW_BLOCKS, 96); }
    public static double spring() { return d(BOUNCE, 0.35); }
    public static int huskTicks() { return i(HUSK_TICKS, 200); }
    public static int huskCooldown() { return i(HUSK_COOLDOWN, 600); }
    public static int huskRange() { return i(HUSK_RANGE, 48); }
    public static double huskHealth() { return d(HUSK_HEALTH, 20); }
}
