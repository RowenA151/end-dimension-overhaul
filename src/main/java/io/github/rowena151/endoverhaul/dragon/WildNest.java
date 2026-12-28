package io.github.rowena151.endoverhaul.dragon;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModChorusWood;
import io.github.rowena151.endoverhaul.registry.ModDragon;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModHoard;
import io.github.rowena151.endoverhaul.registry.ModHomes;
import io.github.rowena151.endoverhaul.skylayer.SkyGround;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntBinaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * Lays a Ragwing's nest ({@link RagwingNest}) on its island's ground, round the spot the dragon perches on. Done by the
 * server when its dragon first rises, and again when a new one takes the nest (what is gone comes back, what stands
 * stays); never in world gen.
 */
public final class WildNest {
    private WildNest() {}

    public static final ResourceKey<LootTable> URN_LOOT = ResourceKey.create(Registries.LOOT_TABLE, EndOverhaul.id("pots/ragwing_nest"));
    /** How far the ground may fall away under the rim and still be filled up to it, or rise over the middle. */
    private static final int DIP = 4;

    /**
     * Lays the nest round End (x, z) and returns the ground it centres on (the dragon's perch), or null over the void.
     * Only replaces air over solid ground, so it never cuts into anything built.
     */
    public static BlockPos lay(ServerLevel end, int x, int z) {
        int y = ground(end, x, z);
        if (y <= end.getMinBuildHeight() + 10) return null;
        BlockPos nest = new BlockPos(x, y, z);
        lay(end, nest, plan(end.getSeed(), x, z), (gx, gz) -> ground(end, gx, gz), false);
        return nest;
    }

    /** Lays {@code plan} round {@code nest}; {@code heights} is the first air over the land in a column, {@code sky} a Veilwing's, lined with moss. */
    public static void lay(ServerLevel end, BlockPos nest, RagwingNest.Plan plan, IntBinaryOperator heights, boolean sky) {
        int x = nest.getX(), y = nest.getY(), z = nest.getZ();
        Map<Long, Integer> ground = new HashMap<>();
        for (var c : plan.cells())
            ground.computeIfAbsent(RagwingNest.key(c.x(), 0, c.z()), k -> heights.applyAsInt(x + c.x(), z + c.z()));
        List<int[]> under = new ArrayList<>();
        for (var c : plan.cells()) {
            int rise = ground.get(RagwingNest.key(c.x(), 0, c.z())) - y;
            if (!c.stands() && c.y() == 0 && Math.abs(rise) <= DIP) under.add(new int[] {c.x(), c.z(), rise});
        }
        double[] lean = RagwingNest.lean(under);
        for (var c : plan.cells()) {
            int top = ground.get(RagwingNest.key(c.x(), 0, c.z()));
            if (Math.abs(top - y) > DIP) continue; // off the island's edge or up a slope: leave it
            BlockPos at = new BlockPos(x + c.x(), (c.stands() ? top : y + (int) Math.round(lean[0] * c.x() + lean[1] * c.z() + lean[2])) + c.y(), z + c.z());
            BlockState state = sky && c.kind() == RagwingNest.Kind.LITTER ? ModGround.BREATH_MOSS_CARPET.get().defaultBlockState() : state(c, end.getSeed(), at);
            if (!end.getBlockState(at).isAir() || !state.canSurvive(end, at)) continue;
            end.setBlock(at, state, Block.UPDATE_CLIENTS);
            if (c.kind() == RagwingNest.Kind.URN) RandomizableContainer.setBlockEntityLootTable(end, RandomSource.create(end.getSeed() ^ at.asLong()), at, URN_LOOT);
            // the lowest course rests on the ground, not over a dip in it
            if (!c.stands() && c.y() == 0) for (BlockPos p = at.below(); p.getY() >= top && end.getBlockState(p).isAir(); p = p.below()) end.setBlock(p, state, Block.UPDATE_CLIENTS);
        }
    }

    /** The first air over the land at End (x, z), under whatever of a nest already lies there: a second lay must not stack on the first. */
    public static int ground(ServerLevel end, int x, int z) {
        int top = SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        return under(end, x, top - 1, z);
    }

    /** The first air over the land at or under {@code from}, under whatever of a nest lies on it. */
    public static int under(ServerLevel end, int x, int from, int z) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, from, z);
        while (p.getY() > end.getMinBuildHeight() && ofNest(end.getBlockState(p))) {
            // under the nest's block: on to the next thing below, over any air a bough bridges
            do p.move(Direction.DOWN); while (p.getY() > end.getMinBuildHeight() && end.getBlockState(p).isAir());
        }
        return p.getY() + 1;
    }

    /** What lies loose in a nest: a heart may take its place. */
    public static boolean loose(BlockState s) {
        return s.is(ModChorusWood.CHORUS_LITTER.get()) || s.is(ModDragon.SCALE_PILE.get());
    }

    /** From the nest's middle to the middle of its rim. */
    public static int radius() {
        return EndOverhaulConfig.wildNestRadius();
    }

    private static boolean ofNest(BlockState s) {
        return s.is(ModHomes.BROOD_HEART.get()) || s.is(ModChorusWood.CHORUS_WOOD.get()) || s.is(Blocks.BONE_BLOCK) || s.is(Blocks.PURPUR_PILLAR) || s.is(Blocks.END_ROD)
                || s.is(ModChorusWood.CHORUS_LITTER.get()) || s.is(ModDragon.SCALE_PILE.get()) || s.is(ModHoard.HOARD_CRYSTAL.get()) || s.is(ModEndStone.FIRST_URN.get());
    }

    /** The nest at End (x, z): the same each time. */
    public static RagwingNest.Plan plan(long seed, int x, int z) {
        return RagwingNest.plan(key(seed, x, z), EndOverhaulConfig.wildNestRadius(),
                EndOverhaulConfig.wildNestBones(), EndOverhaulConfig.wildNestSpoils());
    }

    private static long key(long seed, int x, int z) {
        return seed ^ ((long) x * 0x9E3779B97F4A7C15L) ^ ((long) z * 0xC2B2AE3D27D4EB4FL);
    }

    /** The angle of the low side of the nest at End (x, z), where its dragon comes and goes. Pure: safe in world gen. */
    public static double way(long seed, int x, int z) {
        return RagwingNest.way(key(seed, x, z));
    }

    private static BlockState state(RagwingNest.Cell c, long seed, BlockPos at) {
        return switch (c.kind()) {
            case BOUGH -> ModChorusWood.CHORUS_WOOD.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis(c));
            case BONE -> Blocks.BONE_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis(c));
            case PILLAR -> Blocks.PURPUR_PILLAR.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis(c));
            case LAMP -> Blocks.END_ROD.defaultBlockState();
            case LITTER -> ModChorusWood.CHORUS_LITTER.get().defaultBlockState();
            case SCALES -> ModDragon.SCALE_PILE.get().defaultBlockState();
            case HOARD -> io.github.rowena151.endoverhaul.hoard.HoardCrystalBlock.natural(seed, at);
            case URN -> ModEndStone.FIRST_URN.get().defaultBlockState();
        };
    }

    private static Direction.Axis axis(RagwingNest.Cell c) {
        return switch (c.axis()) {
            case X -> Direction.Axis.X;
            case Y -> Direction.Axis.Y;
            case Z -> Direction.Axis.Z;
        };
    }
}
