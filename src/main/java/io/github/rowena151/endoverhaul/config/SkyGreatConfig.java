package io.github.rowena151.endoverhaul.config;

import io.github.rowena151.endoverhaul.skylayer.SkyGreat;
import net.neoforged.neoforge.common.ModConfigSpec;

/** The Great Shoals ({@link SkyGreat}), in {@link SkyConfig}'s section under {@code skyLayer.greatShoals}. */
final class SkyGreatConfig {
    private SkyGreatConfig() {}

    private static final SkyGreat.Params D = SkyGreat.Params.DEFAULT;
    private static ModConfigSpec.IntValue CELL, LENGTH_MIN, LENGTH_MAX, WIDTH_MIN, WIDTH_MAX, STONES, CHORUS, HOARD;
    private static ModConfigSpec.DoubleValue CHANCE, MOSS, BLOOMS;

    static void define(ModConfigSpec.Builder b) {
        b.comment("The Great Shoals (docs/22): the few large islands of the Starward Shoals.").push("greatShoals");
        CELL = b.comment("At most one per square of this many End blocks.").defineInRange("greatCell", D.cell(), 256, 8192);
        CHANCE = b.comment("Chance a square holds one.").defineInRange("greatChance", D.chance(), 0.0, 1.0);
        LENGTH_MIN = b.comment("Half its length from nose to tail, least, blocks.").defineInRange("greatLengthMin", D.lengthMin(), 40, 72);
        LENGTH_MAX = b.comment("Half its length, most.").defineInRange("greatLengthMax", D.lengthMax(), 40, 72);
        WIDTH_MIN = b.comment("Half its width, least, blocks.").defineInRange("greatWidthMin", D.widthMin(), 16, 32);
        WIDTH_MAX = b.comment("Half its width, most.").defineInRange("greatWidthMax", D.widthMax(), 16, 32);
        STONES = b.comment("Small islets off each of its flanks, most.").defineInRange("greatStones", D.stones(), 0, 8);
        CHORUS = b.comment("Chorus plants on its back, most.").defineInRange("greatChorus", D.chorus(), 0, 24);
        MOSS = b.comment("How much of its sheltered side Breath Moss grows on (0 none, 1 all).").defineInRange("greatMoss", D.moss(), 0.0, 1.0);
        BLOOMS = b.comment("Chance a Breathbloom stands on a block of that moss.").defineInRange("greatBreathbloomChance", D.blooms(), 0.0, 1.0);
        HOARD = b.comment("Veins of Hoard Crystal in the walls of its cave.").defineInRange("greatHoardVeins", D.hoard(), 0, 8);
        b.pop();
    }

    static SkyGreat.Params params() {
        int length = i(LENGTH_MIN, D.lengthMin()), width = i(WIDTH_MIN, D.widthMin());
        return new SkyGreat.Params(i(CELL, D.cell()), d(CHANCE, D.chance()), length, Math.max(length, i(LENGTH_MAX, D.lengthMax())), width, Math.max(width, i(WIDTH_MAX, D.widthMax())),
                i(STONES, D.stones()), i(CHORUS, D.chorus()), d(MOSS, D.moss()), d(BLOOMS, D.blooms()), i(HOARD, D.hoard()));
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
}
