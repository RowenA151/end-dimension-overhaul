package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.lattice.VerticalBiomeRule;
import io.github.rowena151.endoverhaul.lattice.VerticalBiomeRules;
import io.github.rowena151.endoverhaul.registry.ModPatchBiomes;
import io.github.rowena151.endoverhaul.worldgen.ClusterBiomeSource;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.biome.Biomes;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The End's biome source picks a biome by height where a registered {@link VerticalBiomeRule} claims the quart (docs/21). */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class VerticalBiomeGameTests {
    private VerticalBiomeGameTests() {}

    private static final String TEST_RULE = "endoverhaul:test_band";

    /**
     * A test-only rule (every zone, y 0..15, x >= 0) paired with the Inverted Shelf: its quarts get that biome, quarts
     * above, below or west of it keep the 2D biome, a source that does not pair the rule ignores it, and the pairing
     * survives the codec round trip (level.dat is written from it).
     */
    @GameTest(template = "empty5")
    public static void aVerticalRuleClaimsItsBandOnly(GameTestHelper h) {
        var access = h.getLevel().registryAccess();
        var biomes = access.registryOrThrow(Registries.BIOME);
        var end = biomes.getHolderOrThrow(Biomes.THE_END);
        var cave = biomes.getHolderOrThrow(ModPatchBiomes.INVERTED_SHELF);
        h.assertTrue(EndLattice.activeOrNull() != null, "no active lattice on the game-test server");
        VerticalBiomeRules.GLOBAL.register(VerticalBiomeRule.of(TEST_RULE, EnumSet.allOf(EndZones.Zone.class), 0, 15, (l, x, y, z) -> x >= 0));
        try {
            var with = new ClusterBiomeSource(end, end, end, end, Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(),
                    Optional.empty(), Optional.empty(), List.of(new ClusterBiomeSource.Vertical(TEST_RULE, cave)));
            var without = new ClusterBiomeSource(end, end, end, end, Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty());
            var sampler = net.minecraft.world.level.biome.Climate.empty();
            // quart y 0..3 centre on block y 2..14: inside; quart 4 (y 18) and -1 (y -2) are outside
            h.assertTrue(with.getNoiseBiome(10, 0, 10, sampler).is(ModPatchBiomes.INVERTED_SHELF), "quart y 0 not claimed");
            h.assertTrue(with.getNoiseBiome(10, 3, 10, sampler).is(ModPatchBiomes.INVERTED_SHELF), "quart y 3 not claimed");
            h.assertFalse(with.getNoiseBiome(10, 4, 10, sampler).is(ModPatchBiomes.INVERTED_SHELF), "quart y 4 claimed above the band");
            h.assertFalse(with.getNoiseBiome(10, -1, 10, sampler).is(ModPatchBiomes.INVERTED_SHELF), "quart y -1 claimed below the band");
            h.assertFalse(with.getNoiseBiome(-10, 1, 10, sampler).is(ModPatchBiomes.INVERTED_SHELF), "the predicate was ignored");
            h.assertFalse(without.getNoiseBiome(10, 1, 10, sampler).is(ModPatchBiomes.INVERTED_SHELF), "a source without the pairing used the rule");
            h.assertTrue(with.possibleBiomes().contains(cave), "the vertical biome is not among the possible biomes");

            var ops = net.minecraft.resources.RegistryOps.create(net.minecraft.nbt.NbtOps.INSTANCE, access);
            var codec = ClusterBiomeSource.CODEC.codec();
            var back = codec.parse(ops, codec.encodeStart(ops, with).getOrThrow(e -> new AssertionError("encoding failed: " + e)))
                    .getOrThrow(e -> new AssertionError("decoding failed: " + e));
            h.assertTrue(back.getNoiseBiome(10, 1, 10, sampler).is(ModPatchBiomes.INVERTED_SHELF), "the pairing did not survive the round trip");
        } finally {
            VerticalBiomeRules.GLOBAL.unregister(TEST_RULE);
        }
        h.succeed();
    }
}
