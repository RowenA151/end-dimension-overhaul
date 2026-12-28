package io.github.rowena151.endoverhaul.gametest;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import io.github.rowena151.endoverhaul.gravity.Shaft;
import io.github.rowena151.endoverhaul.gravity.UpfallClusterBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * Where a player on foot can get to with nothing but walking, jumping, ladders and the beams in towers' shafts: for checks and for the tour's climber.
 * A path is a list of {@link Spot}s, each one move from the last. Dev only.
 */
public final class FootPath {
    /** Standing (or hanging on a ladder) in the middle of a column, feet at {@code y}. */
    public record Spot(int x, double y, int z, boolean ladder) {
        public BlockPos block() {
            return BlockPos.containing(x + 0.5, y + 0.01, z + 0.5);
        }
    }

    /** The way found, or how near it came: {@code best} is the reached spot nearest the goal. */
    public record Result(@Nullable List<Spot> path, Spot best, java.util.Set<Spot> seen) {}

    private record Open(Spot spot, double rank) {}

    private static final double HALF = 0.3, TALL = 1.8, JUMP = 1.2, STEP = 0.6;
    private static final int DROP = 3;

    private final BlockGetter level;
    private final Map<Long, List<AABB>> shapes = new HashMap<>();

    /** The beams in towers' shafts one can ride, by their column, and the floors each sets riders down at. */
    private final Map<Long, double[]> shafts = new HashMap<>();

    public FootPath(BlockGetter level) {
        this(level, List.of());
    }

    /** {@code crystals}: of the beams that may be ridden ({@link Shaft}); one no longer there is left out. */
    public FootPath(BlockGetter level, List<BlockPos> crystals) {
        this.level = level;
        for (BlockPos c : crystals) {
            BlockState s = level.getBlockState(c);
            if (s.is(io.github.rowena151.endoverhaul.registry.ModGravity.UPFALL_CLUSTER.get()) && io.github.rowena151.endoverhaul.gravity.Push.shaft(s))
                shafts.put(BlockPos.asLong(c.getX(), 0, c.getZ()), Shaft.stops(level, c, s.getValue(UpfallClusterBlock.SPAN) * UpfallClusterBlock.SPAN_STEP));
        }
    }

    /** Whether the move from one spot to the next is a ride in a beam. */
    public static boolean ride(Spot from, Spot to) {
        return from.x == to.x && from.z == to.z && !from.ladder && !to.ladder && Math.abs(from.y - to.y) > 2.1;
    }

    /** Into a beam from beside it, and from one floor of it to the next. */
    private void rides(Spot s, List<Spot> out) {
        if (shafts.isEmpty() || s.ladder) return;
        double[] mine = shafts.get(BlockPos.asLong(s.x, 0, s.z));
        if (mine != null)
            for (int i = 0; i < mine.length; i++) {
                if (s.y < mine[i] - 0.1 || s.y > mine[i] + (i == 0 ? 1 : 0.1)) continue;
                if (i + 1 < mine.length) out.add(new Spot(s.x, mine[i + 1], s.z, false));
                if (i > 0) out.add(new Spot(s.x, mine[i - 1] + (i == 1 ? 13 / 16.0 : 0), s.z, false)); // down to the crystal, one stands on it
            }
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int x = s.x + d.getStepX(), z = s.z + d.getStepZ();
            double[] beside = shafts.get(BlockPos.asLong(x, 0, z));
            if (beside != null) for (double y : beside) if (Math.abs(s.y - y) < 0.1) out.add(new Spot(x, y, z, false));
        }
    }

    private List<AABB> shape(BlockPos q) {
        return shapes.computeIfAbsent(q.asLong(), k -> level.getBlockState(q).getCollisionShape(level, q, CollisionContext.empty()).toAabbs().stream().map(b -> b.move(q)).toList());
    }

    private boolean free(double cx, double y0, double y1, double cz) {
        AABB body = new AABB(cx - HALF, y0 + 0.001, cz - HALF, cx + HALF, y1, cz + HALF);
        for (BlockPos q : BlockPos.betweenClosed(BlockPos.containing(body.minX, body.minY - 1, body.minZ), BlockPos.containing(body.maxX, body.maxY, body.maxZ)))
            for (AABB b : shape(q)) if (b.intersects(body)) return false;
        return true;
    }

    /** The heights a player can stand at in a column, from {@code hi} down to {@code lo}. */
    private List<Double> floors(int x, int z, double lo, double hi) {
        List<Double> out = new ArrayList<>();
        AABB column = new AABB(x + 0.35, 0, z + 0.35, x + 0.65, 1, z + 0.65);
        for (int y = (int) Math.floor(hi); y >= Math.floor(lo) - 1; y--)
            for (AABB b : shape(new BlockPos(x, y, z)))
                if (b.maxY >= lo - 0.001 && b.maxY <= hi + 0.001 && b.maxX > column.minX && b.minX < column.maxX && b.maxZ > column.minZ && b.minZ < column.maxZ
                        && !out.contains(b.maxY) && free(x + 0.5, b.maxY, b.maxY + TALL, z + 0.5)) out.add(b.maxY);
        return out;
    }

    private boolean ladder(int x, double y, int z) {
        return level.getBlockState(BlockPos.containing(x + 0.5, y + 0.01, z + 0.5)).is(BlockTags.CLIMBABLE);
    }

    private List<Spot> next(Spot s) {
        List<Spot> out = new ArrayList<>();
        rides(s, out);
        double top = s.y + TALL;
        if (ladder(s.x, s.y, s.z)) {
            double up = Math.floor(s.y + 0.01) + 1, down = Math.ceil(s.y - 0.01) - 1;
            if (free(s.x + 0.5, s.y, up + TALL, s.z + 0.5)) {
                if (ladder(s.x, up, s.z)) out.add(new Spot(s.x, up, s.z, true));
                else {
                    // held against the wall it hangs on, a climber comes to stand on its own top edge
                    out.add(new Spot(s.x, up, s.z, false));
                    // or steps off onto what it hangs from
                    BlockState l = level.getBlockState(s.block());
                    if (l.hasProperty(LadderBlock.FACING)) {
                        Direction in = l.getValue(LadderBlock.FACING).getOpposite();
                        int x = s.x + in.getStepX(), z = s.z + in.getStepZ();
                        for (double y : floors(x, z, up - 0.1, up + 0.1)) out.add(new Spot(x, y, z, false));
                    }
                }
            }
            if (ladder(s.x, down, s.z) && free(s.x + 0.5, down, s.y + TALL, s.z + 0.5)) out.add(new Spot(s.x, down, s.z, true));
        }
        // on a ladder's thin top edge there is no footing for a leap or a step past a corner
        boolean perched = !s.ladder && s.y == Math.floor(s.y) && ladder(s.x, s.y - 1, s.z);
        boolean jumps = !s.ladder && !perched && free(s.x + 0.5, s.y, top + JUMP, s.z + 0.5);
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0 || perched && dx != 0 && dz != 0) continue;
                int x = s.x + dx, z = s.z + dz;
                // past a corner only when both its sides are open
                for (double y : floors(x, z, s.y - DROP, s.y + JUMP)) {
                    double high = Math.max(y, s.y);
                    if (y > s.y + STEP && !jumps || s.ladder && y > s.y + 0.1) continue;
                    if (!free(s.x + 0.5, s.y, high + TALL, s.z + 0.5) || !free(x + 0.5, y, high + TALL, z + 0.5) || !free(s.x + 0.5 + dx * 0.5, high, high + TALL, s.z + 0.5 + dz * 0.5)) continue;
                    if (dx != 0 && dz != 0 && (!free(s.x + 0.5 + dx, high, high + TALL, s.z + 0.5) || !free(s.x + 0.5, high, high + TALL, s.z + 0.5 + dz))) continue;
                    out.add(new Spot(x, y, z, false));
                }
                // off a floor into the ladder that comes up through it, which holds whoever steps over it
                double under = Math.floor(s.y + 0.01) - 1;
                if (!s.ladder && (dx == 0 || dz == 0) && ladder(x, under, z) && !ladder(x, under + 1, z) && free(x + 0.5, under, s.y + TALL, z + 0.5)) out.add(new Spot(x, under, z, true));
                if (dx == 0 || dz == 0 || free(s.x + 0.5 + dx * 0.5, s.y + 0.6, s.y + 0.6 + TALL, s.z + 0.5 + dz * 0.5))
                    for (double y : new double[] {Math.floor(s.y + 0.01), Math.floor(s.y + 0.01) + 1})
                        if (ladder(x, y, z) && y <= s.y + (jumps ? JUMP : 0.1) && free(x + 0.5, y, Math.max(y, s.y) + TALL, z + 0.5)) out.add(new Spot(x, y, z, true));
            }
        if (jumps)
            for (int dx = -3; dx <= 3; dx++)
                for (int dz = -3; dz <= 3; dz++) {
                    double d = Math.hypot(dx, dz);
                    if (Math.max(Math.abs(dx), Math.abs(dz)) < 2 || d > 3.2) continue;
                    for (double y : floors(s.x + dx, s.z + dz, s.y - 2, s.y + (d > 3 ? STEP : 1.05))) if (leap(s, dx, dz, y) || stride(s, dx, dz, y)) out.add(new Spot(s.x + dx, y, s.z + dz, false));
                }
        return out;
    }

    /** Whether a gap can be run off across without a jump, onto something a little lower. */
    private boolean stride(Spot s, int dx, int dz, double y) {
        if (y > s.y - 0.4 || Math.hypot(dx, dz) > 2.3) return false;
        for (int i = 1; i < 12; i++) {
            double t = i / 12.0;
            if (!free(s.x + 0.5 + dx * t, t > 0.4 ? y : s.y, s.y + TALL, s.z + 0.5 + dz * t) && !(t <= 0.75 && free(s.x + 0.5 + dx * t, s.y, s.y + TALL, s.z + 0.5 + dz * t))) return false;
        }
        return true;
    }

    /** Whether nothing stands in a running jump's way. */
    private boolean leap(Spot s, int dx, int dz, double y) {
        for (int i = 1; i < 12; i++) {
            double t = i / 12.0, arc = s.y + 4 * 1.2 * t * (1 - t), at = Math.max(arc, t > 0.5 ? y : s.y);
            if (!free(s.x + 0.5 + dx * t, at, at + TALL, s.z + 0.5 + dz * t)) return false;
        }
        return true;
    }

    /** The shortest way from {@code from} to a spot {@code there} takes, looking at no more than {@code limit} spots. */
    public Result find(Spot from, BlockPos goal, Predicate<Spot> there, int limit) {
        Map<Spot, Double> cost = new HashMap<>();
        Map<Spot, Spot> came = new HashMap<>();
        PriorityQueue<Open> open = new PriorityQueue<>((a, b) -> Double.compare(a.rank, b.rank));
        cost.put(from, 0.0);
        open.add(new Open(from, 0));
        Spot best = from;
        java.util.Set<Spot> done = new java.util.HashSet<>();
        while (!open.isEmpty() && done.size() < limit) {
            Spot s = open.poll().spot;
            if (!done.add(s)) continue;
            if (off(s, goal) < off(best, goal)) best = s;
            if (there.test(s)) {
                List<Spot> path = new ArrayList<>();
                for (Spot p = s; p != null; p = came.get(p)) path.add(p);
                Collections.reverse(path);
                return new Result(path, s, done);
            }
            for (Spot n : next(s)) {
                double d = Math.hypot(n.x - s.x, n.z - s.z), c = cost.get(s) + Math.max(d, Math.abs(n.y - s.y)) + (d > 1.5 ? 6 : 0) + (n.y > s.y + STEP ? 0.5 : 0);
                if (c >= cost.getOrDefault(n, Double.MAX_VALUE)) continue;
                cost.put(n, c);
                came.put(n, s);
                open.add(new Open(n, c + off(n, goal)));
            }
        }
        return new Result(null, best, done);
    }

    private static double off(Spot s, BlockPos goal) {
        return Math.sqrt(goal.distToCenterSqr(s.x + 0.5, s.y, s.z + 0.5));
    }

    /** The nearest place to stand to {@code at}, within {@code reach} columns and as far up or down. */
    @Nullable
    public Spot standing(BlockPos at, int reach) {
        Spot best = null;
        for (int dx = -reach; dx <= reach; dx++)
            for (int dz = -reach; dz <= reach; dz++)
                for (double y : floors(at.getX() + dx, at.getZ() + dz, at.getY() - reach, at.getY() + reach)) {
                    Spot s = new Spot(at.getX() + dx, y, at.getZ() + dz, false);
                    if (best == null || off(s, at) < off(best, at)) best = s;
                }
        return best;
    }
}
