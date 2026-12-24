package io.github.rowena151.endoverhaul.config;

import io.github.rowena151.endoverhaul.skylayer.SkyDressing;
import net.neoforged.neoforge.common.ModConfigSpec;

/** What lies and grows on the sky's islands ({@link SkyDressing}), in {@link SkyConfig}'s section under {@code skyLayer.dressing}. */
final class SkyDressingConfig {
    private SkyDressingConfig() {}

    private static final SkyDressing.Params D = SkyDressing.Params.DEFAULT;
    private static ModConfigSpec.IntValue SCORCH, HOARD, VINE_LENGTH, CRYSTALS, COTS_MIN, COTS_MAX, PEBBLES;
    private static ModConfigSpec.DoubleValue BONES, VINES, SPIRES, BLOOMS, CHORUS, POOLS, PUFFS, ARCHES, NEEDLES, CLEFTS, SWELL;

    static void define(ModConfigSpec.Builder b) {
        b.comment("What lies and grows on the sky's islands (docs/22, \"On the islands\").").push("dressing");
        SCORCH = b.comment("High Roost: patches of End Stone burnt by dragon fire on each crag.").defineInRange("scorchPerCrag", D.scorchFans(), 0, 12);
        HOARD = b.comment("High Roost: veins of Hoard Crystal in the underside of each crag.").defineInRange("hoardVeinsPerCrag", D.hoardVeins(), 0, 12);
        BONES = b.comment("High Roost: chance a crag that is not the main one carries the bones of a dragon's meal.").defineInRange("preyBonesChance", D.preyBones(), 0.0, 1.0);
        VINES = b.comment("Chance a Driftvine hangs from a block of a crag's underside (twice that under brood rocks and islets).").defineInRange("driftvineChance", D.vines(), 0.0, 0.5);
        VINE_LENGTH = b.comment("Longest such Driftvine, blocks.").defineInRange("driftvineLength", D.vineLength(), 0, 24);
        CRYSTALS = b.comment("The Halo: most natural Drift Crystals on one ring, two to a gap, on its brinks.").defineInRange("haloCrystalsPerRing", D.haloCrystals(), 0, 32);
        SPIRES = b.comment("The Halo: chance a Shelf Crystal spire hangs from a block of a ring's underside.").defineInRange("haloSpireChance", D.haloSpires(), 0.0, 1.0);
        SWELL = b.comment("The Halo: blocks a ring widens by where it is widest, halfway between two gaps (0: thin all the way round).").defineInRange("haloSwell", D.haloSwell(), 0.0, 8.0);
        COTS_MIN = b.comment("The Wyrm Cradle: fewest cots (small stones with a hollow Wyrms rest in) round a brood rock.").defineInRange("cotsMin", D.cotsMin(), 0, 12);
        COTS_MAX = b.comment("The Wyrm Cradle: most cots round a brood rock.").defineInRange("cotsMax", D.cotsMax(), 0, 12);
        BLOOMS = b.comment("The Wyrm Cradle: chance a Breathbloom stands on a block of a brood rock's moss.").defineInRange("breathbloomChance", D.cradleBlooms(), 0.0, 1.0);
        CHORUS = b.comment("The Starward Shoals: share of large islets with chorus.").defineInRange("chorusShare", D.chorusShare(), 0.0, 1.0);
        POOLS = b.comment("The Starward Shoals: share of large islets with a tear pool.").defineInRange("poolShare", D.poolShare(), 0.0, 1.0);
        PUFFS = b.comment("The Starward Shoals: share of small islets with no Drift Crystal that carry a Spore Puff.").defineInRange("sporePuffShare", D.sporePuffs(), 0.0, 1.0);
        ARCHES = b.comment("The Starward Shoals: share of large islets with a wind-worn arch across them.").defineInRange("archShare", D.arches(), 0.0, 1.0);
        NEEDLES = b.comment("The Starward Shoals: share of large islets with leaning needles of rock, an End Rod alight on each.").defineInRange("needleShare", D.needles(), 0.0, 1.0);
        CLEFTS = b.comment("The Starward Shoals: share of the bare large islets left that are split by a cleft with Shelf Crystal along its floor.").defineInRange("cleftShare", D.clefts(), 0.0, 1.0);
        PEBBLES = b.comment("The Starward Shoals: broken stones trailing behind a large islet.").defineInRange("pebbles", D.pebbles(), 0, 24);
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

    static SkyDressing.Params params(int skyBottom) {
        int cots = i(COTS_MIN, D.cotsMin());
        return new SkyDressing.Params(i(SCORCH, D.scorchFans()), i(HOARD, D.hoardVeins()), d(BONES, D.preyBones()), d(VINES, D.vines()), i(VINE_LENGTH, D.vineLength()), EndOverhaulConfig.driftvineGenBerries(), skyBottom,
                i(CRYSTALS, D.haloCrystals()), d(SPIRES, D.haloSpires()), cots, Math.max(cots, i(COTS_MAX, D.cotsMax())), d(BLOOMS, D.cradleBlooms()),
                d(CHORUS, D.chorusShare()), d(POOLS, D.poolShare()), d(PUFFS, D.sporePuffs()),
                d(ARCHES, D.arches()), d(NEEDLES, D.needles()), d(CLEFTS, D.clefts()), i(PEBBLES, D.pebbles()), d(SWELL, D.haloSwell()));
    }
}
