package io.github.rowena151.endoverhaul.crawler;

import io.github.rowena151.endoverhaul.chorus.ChargedChorus;
import io.github.rowena151.endoverhaul.chorus.ChorusType;
import io.github.rowena151.endoverhaul.chorus.StabilisedChorusFlowerBlock;
import io.github.rowena151.endoverhaul.chorus.StabilisedChorusPlantBlock;
import io.github.rowena151.endoverhaul.chorus.UnstableChorusPlantBlock;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.entity.BreathGrazer;
import io.github.rowena151.endoverhaul.registry.ModChorus;
import io.github.rowena151.endoverhaul.registry.ModCrawlers;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChorusFlowerBlock;
import net.minecraft.world.level.block.ChorusPlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.TriState;

/**
 * What a Chorus Crawler does to chorus: the chunk it last fed in is "tended" for a while (one timestamp on a chunk
 * attachment, so nothing ticks per block), and a tended Stabilised Chorus flower grows stabilised there without a
 * domain. A crafted hive's Crawlers weave the one plant their hive tends: they turn it stable or unstable from the root
 * up, one plain block at a time, then charge its ripe buds ({@link ChargedChorus}). Wild Crawlers never change a plant.
 */
public final class Tending {
    private Tending() {}

    /** Stable space: an active domain or a placed Heart's zone, where chorus already grows stabilised. */
    public static boolean stableSpace(ServerLevel level, BlockPos pos) {
        return BreathGrazer.nourishing(level, Vec3.atCenterOf(pos));
    }

    /** Marks {@code pos}'s chunk as fed in now. */
    public static void tend(ServerLevel level, BlockPos pos) {
        LevelChunk chunk = level.getChunkAt(pos);
        chunk.setData(ModCrawlers.TENDED.get(), level.getGameTime());
        chunk.setUnsaved(true);
    }

    /** Whether a Crawler fed in {@code pos}'s chunk within the last {@code crawler.untendedDays}. */
    public static boolean tended(ServerLevel level, BlockPos pos) {
        int days = EndOverhaulConfig.crawlerUntendedDays();
        if (days <= 0 || !level.isLoaded(pos)) return false;
        Long t = level.getChunkAt(pos).getExistingDataOrNull(ModCrawlers.TENDED);
        return t != null && t > 0 && level.getGameTime() - t < days * 24000L;
    }

    public static boolean isChorus(BlockState s) {
        return s.getBlock() instanceof ChorusPlantBlock || s.getBlock() instanceof ChorusFlowerBlock;
    }

    /** Stalks a crafted hive's Crawlers cut and carry home. */
    public static final net.minecraft.tags.TagKey<Block> CUTS = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.BLOCK, io.github.rowena151.endoverhaul.EndOverhaul.id("chorus_crawler_cuts"));

    /** Whether a stalk can be cut at {@code pos}: one of its own kind stands on its lowest block, so it grows again. */
    public static boolean cuttable(BlockGetter level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        return s.is(CUTS) && level.getBlockState(pos.below()).is(s.getBlock()) && !level.getBlockState(pos.below(2)).is(s.getBlock());
    }

    /** Where a Crawler can stand to cut the stalk at {@code pos}, the nearest to {@code from}: open ground beside its lowest block; null if there is none. */
    @Nullable
    public static BlockPos besideStalk(BlockGetter level, BlockPos pos, Vec3 from) {
        BlockPos best = null;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos q = pos.below().relative(d);
            if (level.getBlockState(q).isAir() && !level.getBlockState(q.below()).getCollisionShape(level, q.below()).isEmpty()
                    && (best == null || q.distToCenterSqr(from) < best.distToCenterSqr(from))) best = q;
        }
        return best;
    }

    public static boolean isStabilised(BlockState s) {
        return s.is(ModChorus.STABILISED_CHORUS_PLANT.get()) || s.is(ModChorus.STABILISED_CHORUS_FLOWER.get());
    }

    /** Unstable chorus: only a crafted hive's Crawlers work it, and it never turns back. */
    public static boolean isUnstable(BlockState s) {
        return s.is(ModChorus.UNSTABLE_CHORUS_PLANT.get()) || s.is(ModChorus.UNSTABLE_CHORUS_FLOWER.get());
    }

    /** Plain chorus: vanilla's own stems and flowers, neither stabilised nor unstable. */
    public static boolean isPlain(BlockState s) {
        return isChorus(s) && !isStabilised(s) && !isUnstable(s);
    }

    /** The chorus blocks joined to {@code start} (stems and flowers of either kind), at most {@code limit}. */
    public static List<BlockPos> plant(BlockGetter level, BlockPos start, int limit) {
        List<BlockPos> out = new ArrayList<>();
        if (!isChorus(level.getBlockState(start))) return out;
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> todo = new ArrayDeque<>();
        todo.add(start.immutable());
        seen.add(start.immutable());
        while (!todo.isEmpty() && out.size() < limit) {
            BlockPos p = todo.poll();
            out.add(p);
            for (Direction d : Direction.values()) {
                BlockPos q = p.relative(d);
                if (seen.add(q) && (!(level instanceof net.minecraft.world.level.Level l) || l.isLoaded(q)) && isChorus(level.getBlockState(q))) todo.add(q);
            }
        }
        return out;
    }

    /** The plant's root: its lowest block (the first found of the lowest). */
    public static BlockPos root(List<BlockPos> plant) {
        BlockPos best = plant.get(0);
        for (BlockPos p : plant) if (p.getY() < best.getY()) best = p;
        return best;
    }

    /** The plant's lowest plain block (stable and unstable chorus is never turned), or null if none is left. */
    @Nullable
    public static BlockPos nextToTurn(BlockGetter level, List<BlockPos> plant) {
        BlockPos pick = null;
        for (BlockPos p : plant) {
            if (!isPlain(level.getBlockState(p))) continue;
            if (pick == null || p.getY() < pick.getY()) pick = p;
        }
        return pick;
    }

    /** What a hive's Crawlers can weave: plain chorus to turn, or a ripe stable or unstable bud to charge. */
    public static boolean weavable(BlockState s) {
        return isPlain(s) || ChargedChorus.chargeable(s);
    }

    /**
     * Turns the plain chorus block at {@code pick} stable or unstable. Stable: a stem into a stem, a flower into a
     * ripe flower, both tended outside stable space (they drop plain fruit) ; the built
     * flower can't continue a wild shape. Unstable: the same shape and age in unstable chorus.
     */
    public static boolean turn(ServerLevel level, BlockPos pick, ChorusType to) {
        BlockState s = level.getBlockState(pick);
        if (!isPlain(s) || to == ChorusType.PLAIN) return false;
        boolean flower = s.getBlock() instanceof ChorusFlowerBlock, tended = !stableSpace(level, pick);
        BlockState turned;
        if (to == ChorusType.UNSTABLE)
            turned = flower ? ChorusType.turned(s, to) : UnstableChorusPlantBlock.connections(level, pick, to.plant().defaultBlockState());
        else if (flower)
            turned = to.flower().defaultBlockState().setValue(ChorusFlowerBlock.AGE, StabilisedChorusFlowerBlock.RIPE).setValue(StabilisedChorusFlowerBlock.TENDED, tended);
        else turned = StabilisedChorusPlantBlock.connections(level, pick, to.plant().defaultBlockState().setValue(StabilisedChorusPlantBlock.TENDED, tended));
        level.setBlock(pick, turned, Block.UPDATE_ALL);
        return true;
    }

    /** Charges the ripe stable or unstable bud at {@code bud}. */
    public static boolean charge(ServerLevel level, BlockPos bud) {
        BlockState s = level.getBlockState(bud);
        return ChargedChorus.chargeable(s) && level.setBlock(bud, s.setValue(ChargedChorus.CHARGED, true), Block.UPDATE_ALL);
    }

    private static boolean stem(BlockState s) {
        return s.getBlock() instanceof ChorusPlantBlock;
    }

    /** Vanilla's ChorusPlantBlock.canSurvive, with any chorus stem counting as its own kind. */
    public static boolean stemSurvives(BlockState state, LevelReader level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        boolean capped = !level.getBlockState(pos.above()).isAir() && !below.isAir();
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos side = pos.relative(d);
            if (stem(level.getBlockState(side))) {
                if (capped) return false;
                BlockState under = level.getBlockState(side.below());
                if (stem(under) || under.is(io.github.rowena151.endoverhaul.registry.ModGround.END_GROUND)) return true;
            }
        }
        TriState soil = below.canSustainPlant(level, pos.below(), Direction.UP, state);
        if (!soil.isDefault()) return soil.isTrue();
        return stem(below) || below.is(Blocks.END_STONE);
    }

    /** Vanilla's ChorusFlowerBlock.canSurvive, with any chorus stem counting as its plant. */
    public static boolean flowerSurvives(BlockState state, LevelReader level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        TriState soil = below.canSustainPlant(level, pos.below(), Direction.UP, state);
        if (!soil.isDefault()) return soil.isTrue();
        if (stem(below) || below.is(Blocks.END_STONE)) return true;
        if (!below.isAir()) return false;
        boolean held = false;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockState s = level.getBlockState(pos.relative(d));
            if (stem(s)) {
                if (held) return false;
                held = true;
            } else if (!s.isAir()) return false;
        }
        return held;
    }
}
