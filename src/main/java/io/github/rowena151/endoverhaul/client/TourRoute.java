package io.github.rowena151.endoverhaul.client;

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

/** Dev-only: the way a player on foot can take between two spots through the blocks that really stand there: steps, jumps of one, drops of three, a gap of one, and anything climbable. */
final class TourRoute {
    private TourRoute() {}

    private record Step(BlockPos at, double cost, double guess) {}

    /** From the cell {@code from} to one within {@code reach} of {@code to}, as the points the feet pass; null if there is no way. */
    static List<Vec3> find(ServerLevel l, BlockPos from, BlockPos to, double reach) {
        Map<BlockPos, BlockPos> before = new HashMap<>();
        Map<BlockPos, Double> best = new HashMap<>();
        PriorityQueue<Step> open = new PriorityQueue<>(java.util.Comparator.comparingDouble(Step::guess));
        open.add(new Step(from, 0, 0));
        best.put(from, 0.0);
        while (!open.isEmpty() && best.size() < 40_000) {
            Step s = open.poll();
            BlockPos p = s.at;
            if (s.cost > best.get(p)) continue;
            if (Vec3.atCenterOf(to).distanceTo(feet(l, p).add(0, 1.62, 0)) < reach && Math.abs(p.getY() - to.getY()) <= 1 && !climbs(l, p)) {
                List<Vec3> way = new ArrayList<>();
                for (BlockPos q = p; q != null; q = before.get(q)) way.add(feet(l, q));
                Collections.reverse(way);
                return way;
            }
            for (int dx = -2; dx <= 2; dx++)
                for (int dz = -2; dz <= 2; dz++) {
                    int far = Math.abs(dx) + Math.abs(dz);
                    boolean gap = Math.max(Math.abs(dx), Math.abs(dz)) == 2;
                    if (gap && far != 2) continue;
                    for (int dy = far == 0 || !gap ? 1 : 0; dy >= -3; dy--) {
                        if (far == 0 && Math.abs(dy) != 1) continue;
                        BlockPos q = p.offset(dx, dy, dz);
                        if (!goes(l, p, q, dx, dy, dz, gap)) continue;
                        double cost = s.cost + Math.sqrt(dx * dx + dz * dz) + Math.abs(dy) * 0.5 + (gap ? 6 : 0);
                        if (cost >= best.getOrDefault(q, Double.MAX_VALUE)) continue;
                        best.put(q, cost);
                        before.put(q, p);
                        open.add(new Step(q, cost, cost + Math.sqrt(q.distSqr(to))));
                    }
                }
        }
        return null;
    }

    private static boolean goes(ServerLevel l, BlockPos p, BlockPos q, int dx, int dy, int dz, boolean gap) {
        if (dx == 0 && dz == 0) return climbs(l, p) && (climbs(l, q) || dy < 0 && stands(l, q));
        if (!stands(l, q) && !climbs(l, q)) return false;
        double rise = feet(l, q).y - feet(l, p).y;
        if (rise > 1.1 || (rise > 0.6 || gap) && !free(l, p.above(2))) return false;
        // the body's way across, at the height of the higher end
        int high = Math.max(p.getY(), q.getY());
        for (int y = q.getY(); y <= high + 1; y++) if (y > q.getY() && !free(l, q.atY(y))) return false;
        BlockPos side = p.atY(high);
        if (gap) return free(l, side.offset(dx / 2, 0, dz / 2)) && free(l, side.offset(dx / 2, 1, dz / 2)) && free(l, side.offset(dx / 2, 2, dz / 2));
        if (dx != 0 && dz != 0) for (int y = 0; y <= 1; y++) if (!free(l, side.offset(dx, y, 0)) || !free(l, side.offset(0, y, dz))) return false;
        return true;
    }

    /** The nearest cell to {@code at} a player can stand in. */
    static BlockPos footing(ServerLevel l, BlockPos at, int round) {
        BlockPos best = null;
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-round, -6, -round), at.offset(round, 6, round)))
            if (stands(l, p) && (best == null || p.distSqr(at) < best.distSqr(at))) best = p.immutable();
        return best;
    }

    private static boolean free(ServerLevel l, BlockPos p) {
        return l.getBlockState(p).getCollisionShape(l, p).isEmpty();
    }

    private static boolean climbs(ServerLevel l, BlockPos p) {
        return l.getBlockState(p).is(BlockTags.CLIMBABLE);
    }

    private static double tall(ServerLevel l, BlockPos p) {
        var shape = l.getBlockState(p).getCollisionShape(l, p);
        return shape.isEmpty() ? 0 : shape.max(Direction.Axis.Y);
    }

    private static boolean stands(ServerLevel l, BlockPos p) {
        double in = tall(l, p);
        if (in > 0.6 || !free(l, p.above()) || in > 0.2 && !free(l, p.above(2))) return false;
        return in > 0 || Math.abs(tall(l, p.below()) - 1) < 0.01;
    }

    private static Vec3 feet(ServerLevel l, BlockPos p) {
        return Vec3.atBottomCenterOf(p).add(0, tall(l, p), 0);
    }
}
