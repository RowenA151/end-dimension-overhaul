package io.github.rowena151.endoverhaul.gravity;

import io.github.rowena151.endoverhaul.config.GravityConfig;
import io.github.rowena151.endoverhaul.registry.ModGravity;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Pearl veins an Upfall Cluster grows into the End Stone round its foot (Rowen 2026-12-22: more crystals, and the effect
 * spreads into nearby blocks to reach further). Every Veined End Stone within {@code gravity.veinReach} of the foot widens and
 * lengthens the field, up to {@code veinBoost} at {@code veinsFull} of them. A cluster with a working field slowly grows
 * them; when it breaks, those no other cluster feeds fade back to End Stone.
 */
public final class UpfallVeins {
    private UpfallVeins() {}

    private record Key(ResourceKey<Level> level, BlockPos pos) {}

    private record Count(int veins, long until) {}

    /** Counts of late (server thread only): the ground changes slowly, and a crowd of crystals is looked up every second. */
    private static final Map<Key, Count> COUNTS = new HashMap<>();
    private static final int KEEP_TICKS = 100;

    /** Visits the blocks the cluster at {@code p} may vein: a round patch, one block up and down, about the one it stands on. */
    private static void patch(BlockPos p, Direction way, Consumer<BlockPos> each) {
        int r = GravityConfig.veinReach();
        BlockPos foot = p.relative(way.getOpposite());
        Direction.Axis ax = way.getAxis();
        for (int a = -1; a <= 1; a++)
            for (int u = -r; u <= r; u++)
                for (int v = -r; v <= r; v++) {
                    if (u * u + v * v > r * r + 1) continue;
                    each.accept(ax == Direction.Axis.X ? foot.offset(a, u, v) : ax == Direction.Axis.Y ? foot.offset(u, a, v) : foot.offset(u, v, a));
                }
    }

    private static boolean veined(BlockGetter level, BlockPos p) {
        return level.getBlockState(p).is(ModGravity.VEINED_END_STONE.get());
    }

    /** The veined blocks round the cluster at {@code p} now. */
    public static int count(Level level, BlockPos p, Direction way) {
        int[] n = {0};
        patch(p, way, q -> {
            if (level.isLoaded(q) && veined(level, q)) n[0]++;
        });
        return n[0];
    }

    /** How many times its bare size the veins make the field of the cluster at {@code p}. */
    static double scale(Level level, BlockPos p, Direction way) {
        int n;
        if (level instanceof ServerLevel) {
            long now = level.getGameTime();
            Key k = new Key(level.dimension(), p.immutable());
            Count c = COUNTS.get(k);
            if (c == null || now >= c.until() || now < c.until() - KEEP_TICKS) {
                if (COUNTS.size() > 4096) COUNTS.clear();
                COUNTS.put(k, c = new Count(count(level, p, way), now + KEEP_TICKS));
            }
            n = c.veins();
        } else n = count(level, p, way);
        return FlipMath.veinScale(n, GravityConfig.veinsFull(), GravityConfig.veinBoost());
    }

    /** Forgets the counts, so a crystal just set or broken shows its true reach at once. */
    static void forget() {
        COUNTS.clear();
    }

    /** The End Stone the cluster at {@code p} could vein next: in its patch, bare on some side, nothing growing on it, and touching the crystal's foot or another vein. */
    private static List<BlockPos> next(BlockGetter level, BlockPos p, Direction way, java.util.function.Predicate<BlockPos> may) {
        List<BlockPos> out = new ArrayList<>();
        BlockPos foot = p.relative(way.getOpposite());
        patch(p, way, q -> {
            if (!may.test(q) || !level.getBlockState(q).is(Blocks.END_STONE)) return;
            // chorus and crops need plain End Stone under them
            BlockState over = level.getBlockState(q.above());
            if (!over.isAir() && !over.isSolidRender(level, q.above()) && !over.is(ModGravity.UPFALL_CLUSTER.get()) && !over.is(ModGravity.UPFALL_CRYSTAL.get())) return;
            boolean bare = false, fed = q.equals(foot);
            for (Direction d : Direction.values()) {
                BlockPos by = q.relative(d);
                if (!may.test(by)) continue;
                BlockState s = level.getBlockState(by);
                bare |= !s.isSolidRender(level, by);
                fed |= by.equals(foot) || s.is(ModGravity.VEINED_END_STONE.get());
            }
            if (bare && fed) out.add(q);
        });
        return out;
    }

    /** The crystal's own foot first, then any. */
    private static BlockPos pick(List<BlockPos> room, BlockPos foot, RandomSource r) {
        return room.contains(foot) ? foot : room.get(r.nextInt(room.size()));
    }

    /** Grows one more vein round the cluster at {@code p}, if there is room for it. */
    public static boolean spread(ServerLevel level, BlockPos p, Direction way, RandomSource r) {
        if (count(level, p, way) >= GravityConfig.veinsFull()) return false;
        List<BlockPos> room = next(level, p, way, level::isLoaded);
        if (room.isEmpty()) return false;
        level.setBlock(pick(room, p.relative(way.getOpposite()), r), ModGravity.VEINED_END_STONE.get().defaultBlockState(), Block.UPDATE_ALL);
        return true;
    }

    /** World gen: the cluster at {@code p} starts with up to {@code veins} grown, all in its own chunk. */
    public static void grow(net.minecraft.world.level.WorldGenLevel level, BlockPos p, Direction way, int veins, RandomSource r) {
        int cx = p.getX() >> 4, cz = p.getZ() >> 4;
        for (int i = 0; i < veins; i++) {
            List<BlockPos> room = next(level, p, way, q -> q.getX() >> 4 == cx && q.getZ() >> 4 == cz);
            if (room.isEmpty()) return;
            level.setBlock(pick(room, p.relative(way.getOpposite()), r), ModGravity.VEINED_END_STONE.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** The cluster at {@code p} is gone: its veins fade one by one over the next seconds ({@link VeinedEndStoneBlock}). */
    static void starve(ServerLevel level, BlockPos p, Direction way) {
        patch(p, way, q -> {
            if (level.isLoaded(q) && veined(level, q)) level.scheduleTick(q, ModGravity.VEINED_END_STONE.get(), 20 + level.random.nextInt(100));
        });
    }

    /** Whether some cluster still feeds the vein at {@code q}. */
    static boolean fed(ServerLevel level, BlockPos q) {
        int r = GravityConfig.veinReach() + 2;
        for (BlockPos c : BlockPos.betweenClosed(q.offset(-r, -r, -r), q.offset(r, r, r))) {
            if (!level.isLoaded(c)) continue;
            BlockState s = level.getBlockState(c);
            if (!s.is(ModGravity.UPFALL_CLUSTER.get())) continue;
            boolean[] in = {false};
            patch(c, s.getValue(UpfallClusterBlock.FACING), v -> in[0] |= v.equals(q));
            if (in[0]) return true;
        }
        return false;
    }
}
