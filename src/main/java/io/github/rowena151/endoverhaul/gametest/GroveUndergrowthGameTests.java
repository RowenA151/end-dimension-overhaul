package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.chorus.ChorusTreeFeature;
import io.github.rowena151.endoverhaul.chorus.ChorusType;
import io.github.rowena151.endoverhaul.chorus.GroveUndergrowth;
import io.github.rowena151.endoverhaul.registry.ModChorusWood;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What grows and lies between a Chorus Grove's trees (Dec 23). */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class GroveUndergrowthGameTests {
    private GroveUndergrowthGameTests() {}

    private static final int R = 9;

    /** A clean floor of End Stone in the plot's middle; returns the first block over it. */
    private static BlockPos floor(GameTestHelper h) {
        BlockPos base = h.absolutePos(new BlockPos(13, 3, 13));
        for (BlockPos q : BlockPos.betweenClosed(base.offset(-R, -1, -R), base.offset(R, 14, R)))
            h.getLevel().setBlock(q, (q.getY() < base.getY() ? Blocks.END_STONE : Blocks.AIR).defaultBlockState(), 2);
        return base;
    }

    private static boolean part(BlockState s) {
        return s.is(ModChorusWood.CHORUS_PITH.get()) || ChorusTreeFeature.overhead(s);
    }

    @GameTest(template = "empty27")
    public static void aYoungParasolHoldsTogether(GameTestHelper h) {
        var level = h.getLevel();
        for (int seed = 0; seed < 400; seed++) {
            BlockPos base = floor(h);
            h.assertTrue(GroveUndergrowth.young(level, base, RandomSource.create(seed * 0x9E3779B97F4A7C15L), ChorusType.PLAIN), "no young tree on open ground, seed " + seed);
            Set<BlockPos> all = new HashSet<>(), joined = new HashSet<>(Set.of(base));
            for (BlockPos q : BlockPos.betweenClosed(base.offset(-R, 0, -R), base.offset(R, 14, R))) if (part(level.getBlockState(q))) all.add(q.immutable());
            Deque<BlockPos> todo = new ArrayDeque<>(joined);
            while (!todo.isEmpty()) {
                BlockPos at = todo.poll();
                for (Direction d : Direction.values()) if (all.contains(at.relative(d)) && joined.add(at.relative(d))) todo.add(at.relative(d));
            }
            h.assertTrue(joined.size() == all.size() && all.size() >= 7, "seed " + seed + ": " + joined.size() + " of a young tree's " + all.size() + " blocks hold together");
            for (BlockPos q : all) h.assertTrue(Math.max(Math.abs(q.getX() - base.getX()), Math.abs(q.getZ() - base.getZ())) <= 4, "a young tree reaches past 4 blocks at " + q);
        }
        BlockPos base = floor(h);
        level.setBlock(base.above(2), Blocks.END_STONE.defaultBlockState(), 2);
        h.assertFalse(GroveUndergrowth.young(level, base, RandomSource.create(1), ChorusType.PLAIN), "a young tree grew into a roof");
        floor(h);
        h.succeed();
    }

    @GameTest(template = "empty27")
    public static void aFallenParasolShowsItsGeode(GameTestHelper h) {
        var level = h.getLevel();
        int seed = 0;
        for (Direction way : Direction.Plane.HORIZONTAL) {
            BlockPos base = floor(h), at = base.relative(way, -GroveUndergrowth.LENGTH / 2);
            GroveUndergrowth.lay(level, RandomSource.create(seed++), at, way, ChorusType.PLAIN);
            int wood = 0, amethyst = 0, clusters = 0;
            for (BlockPos q : BlockPos.betweenClosed(base.offset(-R, 0, -R), base.offset(R, 8, R))) {
                BlockState s = level.getBlockState(q);
                if (s.is(ModChorusWood.CHORUS_PITH.get())) wood++;
                if (s.is(Blocks.AMETHYST_BLOCK)) amethyst++;
                if (s.is(Blocks.AMETHYST_CLUSTER)) {
                    clusters++;
                    h.assertTrue(s.canSurvive(level, q), "a cluster hangs on nothing at " + q);
                }
                int along = (q.getX() - at.getX()) * way.getStepX() + (q.getZ() - at.getZ()) * way.getStepZ();
                if (part(s)) h.assertTrue(along >= 0 && along < GroveUndergrowth.LENGTH, "the fallen tree reaches out of its length at " + q);
            }
            h.assertTrue(wood >= 20 && amethyst == 2 && clusters == 2, "lying " + way + ": " + wood + " wood, " + amethyst + " amethyst, " + clusters + " clusters");
        }
        floor(h);
        h.succeed();
    }
}
