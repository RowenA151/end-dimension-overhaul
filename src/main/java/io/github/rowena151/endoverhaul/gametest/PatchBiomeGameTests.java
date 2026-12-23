package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.patchbiome.DuskcapBlock;
import io.github.rowena151.endoverhaul.patchbiome.DuskcapFeature;
import io.github.rowena151.endoverhaul.patchbiome.DuskcapGlow;
import io.github.rowena151.endoverhaul.registry.ModPatchBiomes;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Duskcap Forest's mushrooms and the Duskcap's glow (docs/11, V1-I). End terrain itself is the smoke test's. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class PatchBiomeGameTests {
    private PatchBiomeGameTests() {}

    /** A lit cap cluster where no dragon gives life (the Overworld has none) goes dim all at once when settled; a dim one stays dim. */
    @GameTest(template = "empty5")
    public static void aDuskcapGoesDimWhereNoDragonGivesLife(GameTestHelper h) {
        BlockPos at = new BlockPos(2, 2, 2);
        var lit = ModPatchBiomes.DUSKCAP.get().defaultBlockState().setValue(DuskcapBlock.LIT, true);
        h.setBlock(at, lit);
        h.setBlock(at.east(), lit);
        h.setBlock(at.east().above(), lit); // joined by an edge
        var level = h.getLevel();
        BlockPos abs = h.absolutePos(at);
        h.assertTrue(level.getBlockState(abs).getLightEmission(level, abs) > 0, "a lit Duskcap gives no light");
        h.assertFalse(level.getBlockState(abs).isRandomlyTicking(), "a Duskcap still random ticks (it would flicker block by block)");
        var cluster = DuskcapGlow.settle(level, abs);
        h.assertTrue(cluster.size() == 3, "the cluster holds " + cluster.size() + " caps, not 3");
        for (BlockPos q : cluster) h.assertFalse(level.getBlockState(q).getValue(DuskcapBlock.LIT), "a Duskcap stayed lit with no life");
        h.assertTrue(level.getBlockState(abs).getLightEmission(level, abs) == 0, "a dim Duskcap still gives light");
        h.assertFalse(DuskcapBlock.glows(0), "a cap would glow at life 0");
        h.assertTrue(DuskcapBlock.glows(1), "a cap would not glow at full life");
        h.succeed();
    }

    /** A small Duskcap stalk is a pale stem under a cap, and leaves no mycelium under its foot (built over the plot's ceiling, then cleared). */
    @GameTest(template = "empty5")
    public static void aSmallDuskcapIsAStemUnderACap(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos foot = h.absolutePos(new BlockPos(2, 20, 2));
        level.setBlock(foot.below(), Blocks.MYCELIUM.defaultBlockState(), 3);
        try {
            h.assertTrue(DuskcapFeature.stalk(level, RandomSource.create(4), foot), "no stalk grew");
            h.assertTrue(level.getBlockState(foot).is(ModPatchBiomes.DUSKCAP_STEM.get()), "no stem at the foot");
            h.assertTrue(level.getBlockState(foot.below()).is(Blocks.END_STONE), "mycelium left under the stalk");
            int caps = 0;
            for (int y = 0; y <= 9; y++) {
                var s = level.getBlockState(foot.above(y));
                if (s.is(ModPatchBiomes.DUSKCAP.get())) {
                    caps++;
                    h.assertFalse(s.getValue(DuskcapBlock.LIT), "a cap grew lit (world gen grows them dim)");
                }
            }
            h.assertTrue(caps == 1, caps + " caps on the stalk's column");
        } finally {
            for (BlockPos q : BlockPos.betweenClosed(foot.offset(-2, -1, -2), foot.offset(2, 10, 2))) level.setBlock(q, Blocks.AIR.defaultBlockState(), 2);
        }
        h.succeed();
    }

    /** A giant Duskcap: a stalk as tall as asked and a broad cap over it, all joined; built high over the test plot, then cleared. */
    @GameTest(template = "empty5", timeoutTicks = 40)
    public static void aGiantDuskcapStandsTallUnderABroadCap(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos base = h.absolutePos(new BlockPos(2, 60, 2));
        level.setBlock(base.below(), Blocks.END_STONE.defaultBlockState(), 3);
        try {
            int height = 18;
            h.assertTrue(DuskcapFeature.giant(level, RandomSource.create(7), base, height), "no giant grew");
            h.assertTrue(level.getBlockState(base).is(ModPatchBiomes.DUSKCAP_STEM.get()), "no stem at the foot");
            int stem = 0, caps = 0, minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, topCap = Integer.MIN_VALUE;
            for (BlockPos q : BlockPos.betweenClosed(base.offset(-12, -1, -12), base.offset(12, height + 6, 12))) {
                var s = level.getBlockState(q);
                if (s.is(ModPatchBiomes.DUSKCAP_STEM.get())) stem++;
                else if (s.is(ModPatchBiomes.DUSKCAP.get())) {
                    caps++;
                    h.assertFalse(s.getValue(DuskcapBlock.LIT), "a cap grown dim is lit");
                    minX = Math.min(minX, q.getX());
                    maxX = Math.max(maxX, q.getX());
                    topCap = Math.max(topCap, q.getY());
                }
            }
            h.assertTrue(stem >= height * 4, "only " + stem + " stem blocks for a " + height + "-high 2x2 stalk");
            h.assertTrue(caps >= 60, "only " + caps + " cap blocks");
            h.assertTrue(maxX - minX >= 8, "the cap is only " + (maxX - minX + 1) + " wide");
            h.assertTrue(topCap >= base.getY() + height, "the cap sits below the stalk's top");
        } finally {
            for (BlockPos q : BlockPos.betweenClosed(base.offset(-12, -1, -12), base.offset(12, 30, 12))) level.setBlock(q, Blocks.AIR.defaultBlockState(), 2);
        }
        h.succeed();
    }
    /** Every wild giant, dome, bell or cup, is one joined piece with a cap over its stalk. */
    @GameTest(template = "empty5", timeoutTicks = 100)
    public static void everyShapeOfGiantHoldsTogether(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos base = h.absolutePos(new BlockPos(2, 110, 2)); // over the other tests' plots
        for (int seed = 0; seed < 24; seed++) {
            for (BlockPos q : BlockPos.betweenClosed(base.offset(-4, -1, -4), base.offset(4, -1, 4))) level.setBlock(q, Blocks.END_STONE.defaultBlockState(), 2);
            try {
                int height = 10 + seed % 14;
                DuskcapFeature.giant(level, RandomSource.create(seed), base, height);
                java.util.Set<BlockPos> grown = new java.util.HashSet<>();
                for (BlockPos q : BlockPos.betweenClosed(base.offset(-14, 0, -14), base.offset(14, height + 6, 14))) {
                    var s = level.getBlockState(q);
                    if (s.is(ModPatchBiomes.DUSKCAP_STEM.get()) || s.is(ModPatchBiomes.DUSKCAP.get())) grown.add(q.immutable());
                }
                java.util.ArrayDeque<BlockPos> next = new java.util.ArrayDeque<>(java.util.List.of(base));
                grown.remove(base);
                while (!next.isEmpty()) {
                    BlockPos p = next.poll();
                    for (BlockPos n : BlockPos.betweenClosed(p.offset(-1, -1, -1), p.offset(1, 1, 1))) if (grown.remove(n)) next.add(n.immutable());
                }
                grown.removeIf(q -> q.getY() < base.getY() + 3); // the young ones round its foot
                h.assertTrue(grown.isEmpty(), "giant " + seed + ", " + height + " high, has " + grown.size() + " loose blocks");
            } finally {
                for (BlockPos q : BlockPos.betweenClosed(base.offset(-14, -1, -14), base.offset(14, 34, 14))) level.setBlock(q, Blocks.AIR.defaultBlockState(), 2);
            }
        }
        h.succeed();
    }

    /** A fallen giant can be walked into, from its broken end to its cap, whichever way it lies. */
    @GameTest(template = "empty5", timeoutTicks = 100)
    public static void aFallenDuskcapIsHollow(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos base = h.absolutePos(new BlockPos(2, 160, 2)); // over the other tests' plots
        for (net.minecraft.core.Direction way : net.minecraft.core.Direction.Plane.HORIZONTAL) {
            for (BlockPos q : BlockPos.betweenClosed(base.offset(-18, -1, -18), base.offset(18, -1, 18))) level.setBlock(q, Blocks.END_STONE.defaultBlockState(), 2);
            try {
                io.github.rowena151.endoverhaul.patchbiome.DuskcapFloor.lay(level, RandomSource.create(way.get2DDataValue()), base, way);
                var across = way.getAxis() == net.minecraft.core.Direction.Axis.X ? net.minecraft.core.Direction.SOUTH : net.minecraft.core.Direction.EAST;
                int roof = 0, caps = 0;
                for (int a = 4; a < 13; a++)
                    for (int b = 1; b <= 2; b++) {
                        BlockPos p = base.relative(way, a).relative(across, b);
                        for (int k = 0; k < 2; k++) h.assertTrue(level.getBlockState(p.above(k)).getCollisionShape(level, p.above(k)).isEmpty(), "the stem is blocked at " + a + ", lying " + way);
                        if (level.getBlockState(p.above(2)).is(ModPatchBiomes.DUSKCAP_STEM.get())) roof++;
                    }
                for (BlockPos q : BlockPos.betweenClosed(base.offset(-18, 0, -18), base.offset(18, 12, 18))) {
                    if (!level.getBlockState(q).is(ModPatchBiomes.DUSKCAP.get())) continue;
                    caps++;
                    int along = (q.getX() - base.getX()) * way.getStepX() + (q.getZ() - base.getZ()) * way.getStepZ();
                    h.assertTrue(along >= 13 && along <= 15, "cap " + along + " blocks along");
                }
                h.assertTrue(roof >= 9, "only " + roof + " of 18 roof blocks");
                h.assertTrue(caps >= 60, "only " + caps + " cap blocks");
            } finally {
                for (BlockPos q : BlockPos.betweenClosed(base.offset(-18, -1, -18), base.offset(18, 12, 18))) level.setBlock(q, Blocks.AIR.defaultBlockState(), 2);
            }
        }
        h.succeed();
    }

    /**
     * A biome source built without the Inverted Shelf (an older data pack) still encodes (level.dat is written from it)
     * and comes back without one; with it, the biome survives the round trip.
     */
    @GameTest(template = "empty5")
    public static void aBiomeSourceWithoutTheInvertedShelfStillEncodes(GameTestHelper h) {
        var access = h.getLevel().registryAccess();
        var biomes = access.registryOrThrow(net.minecraft.core.registries.Registries.BIOME);
        var end = biomes.getHolderOrThrow(net.minecraft.world.level.biome.Biomes.THE_END);
        var ops = net.minecraft.resources.RegistryOps.create(net.minecraft.nbt.NbtOps.INSTANCE, access);
        var codec = io.github.rowena151.endoverhaul.worldgen.ClusterBiomeSource.CODEC.codec();
        var without = new io.github.rowena151.endoverhaul.worldgen.ClusterBiomeSource(end, end, end, end, java.util.Optional.empty(), java.util.Optional.empty(),
                java.util.Optional.empty(), java.util.Optional.empty());
        var tag = codec.encodeStart(ops, without).getOrThrow(e -> new AssertionError("encoding failed: " + e));
        var back = codec.parse(ops, tag).getOrThrow(e -> new AssertionError("decoding failed: " + e));
        h.assertFalse(back.hasInvertedShelf(), "a source without the Inverted Shelf came back with one");
        var inv = biomes.getHolderOrThrow(ModPatchBiomes.INVERTED_SHELF);
        var with = new io.github.rowena151.endoverhaul.worldgen.ClusterBiomeSource(end, end, end, end, java.util.Optional.empty(), java.util.Optional.empty(),
                java.util.Optional.empty(), java.util.Optional.empty(), java.util.Optional.of(inv));
        var back2 = codec.parse(ops, codec.encodeStart(ops, with).getOrThrow(e -> new AssertionError("encoding failed: " + e)))
                .getOrThrow(e -> new AssertionError("decoding failed: " + e));
        h.assertTrue(back2.hasInvertedShelf(), "the Inverted Shelf did not survive the round trip");
        h.succeed();
    }
}
