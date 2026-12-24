package io.github.rowena151.endoverhaul.config;

import io.github.rowena151.endoverhaul.skylayer.SkyRuins;
import net.neoforged.neoforge.common.ModConfigSpec;

/** The sky's small ruins ({@link SkyRuins}), in {@link SkyConfig}'s section under {@code skyLayer.ruins}. */
final class SkyRuinsConfig {
    private SkyRuinsConfig() {}

    private static final SkyRuins.Params D = SkyRuins.Params.DEFAULT;
    private static ModConfigSpec.DoubleValue CHANCE, TOWER, MOORING, WICK, TURRET;
    private static ModConfigSpec.IntValue SHULKERS, URNS;

    static void define(ModConfigSpec.Builder b) {
        b.comment("The ruins adrift in the Starward Shoals (docs/22).").push("ruins");
        CHANCE = b.comment("Chance a chain of islets has a ruin beside its largest one (where there is room).").defineInRange("ruinChance", D.chance(), 0.0, 1.0);
        TOWER = b.comment("Weight of the Torn Tower: a piece of an End City tower with its cracked vault.").defineInRange("tornTowerWeight", D.tornTower(), 0.0, 100.0);
        MOORING = b.comment("Weight of the Slipped Mooring: an islet with a great chain hanging through it (only where it hangs clear of the storms).").defineInRange("slippedMooringWeight", D.slippedMooring(), 0.0, 100.0);
        SHULKERS = b.comment("Shulkers in a Torn Tower.").defineInRange("tornTowerShulkers", D.shulkers(), 0, 4);
        URNS = b.comment("The First's Urns with loot at the end of a mooring's chain.").defineInRange("mooringUrns", D.urns(), 0, 4);
        WICK = b.comment("Chance a Wick is still chained to its lamp at the top of a Torn Tower.").defineInRange("tornTowerWickChance", D.wick(), 0.0, 1.0);
        TURRET = b.comment("Chance the next tower's foot still floats off the end of a Torn Tower's bridge, with one of the First's Urns.").defineInRange("tornTowerTurretChance", D.turret(), 0.0, 1.0);
        b.pop();
    }

    static SkyRuins.Params params() {
        return new SkyRuins.Params(d(CHANCE, D.chance()), d(TOWER, D.tornTower()), d(MOORING, D.slippedMooring()), i(SHULKERS, D.shulkers()), i(URNS, D.urns()), d(WICK, D.wick()), d(TURRET, D.turret()));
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
