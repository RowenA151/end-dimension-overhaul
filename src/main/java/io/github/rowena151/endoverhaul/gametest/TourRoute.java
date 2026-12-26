package io.github.rowena151.endoverhaul.gametest;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.phys.Vec3;

/** Dev-only: the way a player on foot can take between two spots through the blocks that really stand there: steps, jumps of one up, drops of three, gaps of up to two, and anything climbable. */
public final class TourRoute {
    private TourRoute() {}

    private record Step(BlockPos at, double cost, double guess) {}

    /** The most cells it looks at before it gives up. */
    private static final int MOST = 60_000;

    /** Cells the bot has failed to step into. */
    public static final java.util.Set<BlockPos> avoid = new java.util.HashSet<>();

    /** After a search that found no way: the nearest it came, and the highest. */
    public static BlockPos nearest, highest;

    /** From the cell {@code from} to one within {@code reach} of {@code to} and about level with it, as the points the feet pass; null if there is no way. */
    public static List<Vec3> find(ServerLevel l, BlockPos from, BlockPos to, double reach) {
        return find(l, from, to, reach, 1);
    }

    public static List<Vec3> find(ServerLevel l, BlockPos from, BlockPos to, double reach, int level) {
        Map<BlockPos, BlockPos> before = new HashMap<>();
        Map<BlockPos, Double> best = new HashMap<>();
        PriorityQueue<Step> open = new PriorityQueue<>(java.util.Comparator.comparingDouble(Step::guess));
        open.add(new Step(from, 0, 0));
        best.put(from, 0.0);
        while (!open.isEmpty() && best.size() < MOST) {
            Step s = open.poll();
            BlockPos p = s.at;
            if (s.cost > best.get(p)) continue;
            if (Vec3.atCenterOf(to).distanceTo(feet(l, p).add(0, 1.62, 0)) < reach && Math.abs(p.getY() - to.getY()) <= level && !climbs(l, p)) {
                List<Vec3> way = new ArrayList<>();
                for (BlockPos q = p; q != null; q = before.get(q)) way.add(feet(l, q));
                Collections.reverse(way);
                return way;
            }
            for (int dx = -3; dx <= 3; dx++)
                for (int dz = -3; dz <= 3; dz++) {
                    double far = Math.hypot(dx, dz);
                    boolean gap = far > 1.5;
                    if (far > 3) continue;
                    for (int dy = gap && far > 2.3 ? 0 : 1; dy >= (gap ? -2 : -3); dy--) {
                        if (far == 0 && Math.abs(dy) != 1) continue;
                        BlockPos q = p.offset(dx, dy, dz);
                        if (!l.isLoaded(q) || avoid.contains(q) || !goes(l, p, q, dx, dy, dz, gap)) continue;
                        double cost = s.cost + far + Math.abs(dy) * 0.5 + (gap ? 6 : 0) + (dx != 0 && dz != 0 && climbs(l, p) ? 4 : 0); // off a ladder straight, not past its corner
                        if (cost >= best.getOrDefault(q, Double.MAX_VALUE)) continue;
                        best.put(q, cost);
                        before.put(q, p);
                        open.add(new Step(q, cost, cost + Math.sqrt(q.distSqr(to))));
                    }
                }
        }
        nearest = best.keySet().stream().min(java.util.Comparator.comparingDouble(q -> q.distSqr(to))).orElse(from);
        highest = best.keySet().stream().max(java.util.Comparator.comparingInt(BlockPos::getY)).orElse(from);
        return null;
    }

    private static boolean goes(ServerLevel l, BlockPos p, BlockPos q, int dx, int dy, int dz, boolean gap) {
        if (dx == 0 && dz == 0) return climbs(l, p) && (climbs(l, q) || dy < 0 && stands(l, q));
        if (!stands(l, q) && !climbs(l, q)) return false;
        if (gap && (climbs(l, p) || climbs(l, q))) return false;
        double rise = feet(l, q).y - feet(l, p).y - (climbs(l, p) ? 0.5 : 0); // off a ladder's top the feet are higher
        if (rise > 1.2 || (rise > 0.6 || gap) && !free(l, p.above(2))) return false;
        if (dy > 0 && climbs(l, p) && !(free(l, p.above()) && free(l, p.above(2)))) return false; // under a ledge: its head is stopped before its feet are up
        // the body's way across, at the height of the higher end
        int high = Math.max(p.getY(), q.getY());
        for (int y = q.getY() + 1; y <= high + 1; y++) if (!free(l, q.atY(y))) return false;
        BlockPos side = p.atY(high);
        if (!gap && dx != 0 && dz != 0) // round a corner it slides along the wall, if the other side is open
            return free(l, side.offset(dx, 0, 0)) && free(l, side.offset(dx, 1, 0)) || free(l, side.offset(0, 0, dz)) && free(l, side.offset(0, 1, dz));
        // no corner of the body, 0.6 wide, meets a block between the two; it may come down onto the far cell's edge at the end of a leap
        for (double t = 0.1; t < 0.95; t += 0.1)
            for (int k = 0; k < 4; k++) {
                int x = (int) Math.floor(0.5 + dx * t + (k < 2 ? 0.29 : -0.29)), z = (int) Math.floor(0.5 + dz * t + (k % 2 == 0 ? 0.29 : -0.29));
                if (x == 0 && z == 0) continue;
                for (int y = 0; y <= (gap ? 2 : 1); y++) if (!(y == 2 && Math.hypot(dx, dz) < 2.3 ? over(l, side.offset(x, y, z)) : free(l, side.offset(x, y, z))) && !(y == 0 && x == dx && z == dz)) return false;
            }
        return true;
    }

    /** The nearest cell to {@code at} a player can stand in. */
    public static BlockPos footing(ServerLevel l, BlockPos at, int round) {
        return footing(l, at, round, 6);
    }

    public static BlockPos footing(ServerLevel l, BlockPos at, int round, int high) {
        BlockPos best = null;
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-round, -high, -round), at.offset(round, high, round)))
            if (stands(l, p) && (best == null || p.distSqr(at) < best.distSqr(at))) best = p.immutable();
        return best;
    }

    private static boolean free(ServerLevel l, BlockPos p) {
        return climbs(l, p) || l.getBlockState(p).getCollisionShape(l, p).isEmpty();
    }

    /** Whether a short jump goes under what is in {@code p}: nothing, or only a block's upper half. */
    private static boolean over(ServerLevel l, BlockPos p) {
        return free(l, p) || l.getBlockState(p).getCollisionShape(l, p).min(Direction.Axis.Y) >= 0.5;
    }

    public static boolean climbs(ServerLevel l, BlockPos p) {
        return l.getBlockState(p).is(BlockTags.CLIMBABLE);
    }

    private static double tall(ServerLevel l, BlockPos p) {
        var shape = l.getBlockState(p).getCollisionShape(l, p);
        return shape.isEmpty() || climbs(l, p) ? 0 : shape.max(Direction.Axis.Y);
    }

    private static boolean stands(ServerLevel l, BlockPos p) {
        double in = tall(l, p);
        if (in > 0.65 || !free(l, p.above()) || in > 0.2 && !free(l, p.above(2)) || !l.getFluidState(p).isEmpty()) return false;
        return in > 0 || Math.abs(tall(l, p.below()) - 1) < 0.01;
    }

    private static Vec3 feet(ServerLevel l, BlockPos p) {
        return Vec3.atBottomCenterOf(p).add(0, tall(l, p), 0);
    }
}
