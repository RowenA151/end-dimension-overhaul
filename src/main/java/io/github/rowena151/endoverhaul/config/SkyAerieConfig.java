package io.github.rowena151.endoverhaul.config;

import io.github.rowena151.endoverhaul.skylayer.SkyAerie;
import net.neoforged.neoforge.common.ModConfigSpec;

/** The High Roost's dungeon ({@link SkyAerie}), in {@link SkyConfig}'s section under {@code skyLayer.elderAerie}. */
final class SkyAerieConfig {
    private SkyAerieConfig() {}

    private static final SkyAerie.Params D = SkyAerie.Params.DEFAULT;
    private static ModConfigSpec.DoubleValue CHANCE, HOLLOW, CROWN, CAGE, HOARD, CAPTIVE;
    private static ModConfigSpec.IntValue GAP, EGGS, URNS, RELIEF;

    static void define(ModConfigSpec.Builder b) {
        b.comment("The Elder Aerie (docs/22): a Trial Core dungeon beside the main crag of a High Roost.").push("elderAerie");
        CHANCE = b.comment("Chance a High Roost has an Elder Aerie.").defineInRange("aerieChance", D.chance(), 0.0, 1.0);
        GAP = b.comment("Open air between the main crag's rim and the Aerie, blocks (a broken causeway crosses it).").defineInRange("aerieGap", D.gap(), 8, 64);
        HOLLOW = b.comment("Weight of the Hollow Crag form: a cave behind a mouth of teeth.").defineInRange("hollowCragWeight", D.hollowCrag(), 0.0, 100.0);
        CROWN = b.comment("Weight of the Claw Crown form: an open nest ringed by great claws.").defineInRange("clawCrownWeight", D.clawCrown(), 0.0, 100.0);
        CAGE = b.comment("Weight of the Hanging Ribcage form: nests inside a dead elder's ribs.").defineInRange("hangingRibcageWeight", D.hangingRibcage(), 0.0, 100.0);
        EGGS = b.comment("Wyrm Eggs in an Aerie's side nest.").defineInRange("aerieEggs", D.eggs(), 0, 6);
        URNS = b.comment("The First's Urns with loot in an Aerie.").defineInRange("aerieUrns", D.urns(), 0, 4);
        RELIEF = b.comment("Most blocks the arena floor of an Aerie rises or sinks (0: flat).").defineInRange("aerieRelief", D.relief(), 0, 3);
        HOARD = b.comment("Chance an Aerie keeps a hoard: a cracked vault in one of its side nests or dens.").defineInRange("aerieHoardChance", D.hoard(), 0.0, 1.0);
        CAPTIVE = b.comment("Chance one of the Yoked still stands in an Aerie's yard, where the First who hauled stone for its Wyrm were kept.").defineInRange("aerieCaptiveChance", D.captive(), 0.0, 1.0);
        b.pop();
    }

    static SkyAerie.Params params() {
        return new SkyAerie.Params(d(CHANCE, D.chance()), i(GAP, D.gap()), d(HOLLOW, D.hollowCrag()), d(CROWN, D.clawCrown()), d(CAGE, D.hangingRibcage()),
                i(EGGS, D.eggs()), i(URNS, D.urns()), i(RELIEF, D.relief()), d(HOARD, D.hoard()), d(CAPTIVE, D.captive()));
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
