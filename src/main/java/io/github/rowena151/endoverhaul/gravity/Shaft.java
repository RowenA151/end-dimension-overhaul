package io.github.rowena151.endoverhaul.gravity;

import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The thin beam in an End City tower's shaft (docs/10): it carries one player up and down between the floors and holds them
 * at each, so they walk off onto it. Stepping in at its foot lifts one to the first floor; Jump takes them a floor up,
 * Sneak a floor down. Whoever falls in is caught, and set down at the floor below. At a floor it is like ground: one can
 * walk straight across the opening.
 *
 * <p>The floors come from the blocks round the beam alone ({@link #stops}), so one broken away is passed by. Only sums and
 * block reads here: the player's own client asks a {@link Rider} each tick ({@link Push}).
 */
public final class Shaft {
    private Shaft() {}

    /** How far over its crystal's foot a rider stands on it, about; the least height between two floors; and columns of floor round an opening that make it a landing. */
    private static final double TIP = 13 / 16.0;
    private static final int LEAST = 3, LANDING = 2;

    /** Feet heights a beam from the crystal at {@code crystal} sets riders down at, from its foot up, as far as {@code reach} blocks or the first thing in its way. */
    public static double[] stops(BlockGetter level, BlockPos crystal, int reach) {
        double[] out = new double[reach + 1];
        int n = 0;
        out[n++] = crystal.getY();
        BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
        for (int up = 1; up <= reach + 1; up++) {
            if (!open(level, q.setWithOffset(crystal, 0, up, 0))) break;
            // both the feet's cell and the head's must be free
            if (up > LEAST && landing(level, crystal, q, up - 1)) out[n++] = crystal.getY() + up - 1;
        }
        return Arrays.copyOf(out, n);
    }

    private static boolean open(BlockGetter level, BlockPos q) {
        return level.getBlockState(q).getCollisionShape(level, q).isEmpty();
    }

    /** The same for one's feet on a landing: moss on the floor is no hindrance. */
    private static boolean clear(BlockGetter level, BlockPos q) {
        VoxelShape s = level.getBlockState(q).getCollisionShape(level, q);
        return s.isEmpty() || s.max(Direction.Axis.Y) < 0.2;
    }

    /** Whether floor lies round the opening at {@code up} blocks over the crystal, with room to stand on it. */
    private static boolean landing(BlockGetter level, BlockPos crystal, BlockPos.MutableBlockPos q, int up) {
        int floor = 0;
        for (Direction d : Direction.Plane.HORIZONTAL)
            for (int corner = 0; corner < 2; corner++) {
                Direction side = d.getClockWise();
                int x = d.getStepX() + corner * side.getStepX(), z = d.getStepZ() + corner * side.getStepZ();
                BlockState s = level.getBlockState(q.setWithOffset(crystal, x, up - 1, z));
                VoxelShape top = s.getCollisionShape(level, q);
                if (top.isEmpty() || top.max(Direction.Axis.Y) != 1 || top.max(Direction.Axis.X) - top.min(Direction.Axis.X) < 0.9) continue;
                if (clear(level, q.setWithOffset(crystal, x, up, z)) && open(level, q.setWithOffset(crystal, x, up + 1, z))) floor++;
            }
        return floor >= LANDING;
    }

    /** What a beam is doing with its rider. */
    enum Mode { OUT, FOOT, HELD, MOVING }

    /** One player in one beam: what it does with them, tick by tick. Public for tests. */
    public static final class Rider {
        final BlockPos crystal;
        private final double top;
        Mode mode = Mode.OUT;
        /** The floor they are held at, or on their way to. */
        int at;
        /** Ticks until the keys are asked again, and how long nothing moved. */
        private int wait, stuck;
        private double lastY = Double.NaN;
        /** The floors, as last looked up, and when. */
        public double[] stops = {};
        long looked = Long.MIN_VALUE;
        /** Whether a key was used in it: then nobody needs telling. */
        boolean steered;
        /** Whether it set off or arrived this tick, for the sound and the hint. */
        boolean left, arrived;

        public Rider(BlockPos crystal, double top) {
            this.crystal = crystal;
            this.top = top;
        }

        /** Whether whoever is in it counts as standing: they walk as on ground, and no wings open. */
        public boolean stands() {
            return mode == Mode.HELD || mode == Mode.MOVING;
        }

        private void go(int to) {
            at = Math.clamp(to, 0, stops.length - 1);
            mode = Mode.MOVING;
            wait = 6;
            stuck = 0;
            left = true;
        }

        private void hold(int where) {
            at = where;
            mode = Mode.HELD;
            wait = 6;
            arrived = true;
        }

        /** The highest floor at or under {@code y}. */
        private int under(double y) {
            int i = 0;
            while (i + 1 < stops.length && stops[i + 1] <= y + 0.05) i++;
            return i;
        }

        /**
         * One tick: the speed for someone (dx, dz) off the beam's middle with feet at {@code y} and speed {@code v}, or null when it
         * leaves them to themselves.
         */
        public Vec3 step(double dx, double y, double dz, Vec3 v, boolean jump, boolean sneak) {
            left = arrived = false;
            int last = stops.length - 1;
            if (last < 1) {
                mode = Mode.OUT;
                return null; // nowhere to go: a stump of a beam
            }
            if (wait > 0) wait--;
            if (at > last) mode = Mode.OUT; // a floor went
            if (mode == Mode.OUT) {
                int s = under(y + 0.35);
                if (y < stops[0] + 1.2) {
                    mode = Mode.FOOT;
                    at = 0;
                    if (!sneak) go(1);
                } else if (s > 0 && Math.abs(stops[s] - y) < 0.4 && v.y > -0.6) hold(s);
                else go(under(y));
            }
            switch (mode) {
                case FOOT -> {
                    if (wait == 0 && jump) {
                        steered = true;
                        go(1);
                    }
                }
                case HELD -> {
                    if (Math.abs(stops[at] - y) > 0.6) go(under(y));
                    else if (wait == 0 && jump != sneak && (jump ? at < last : at > 0)) {
                        steered = true;
                        go(jump ? at + 1 : at - 1);
                    }
                }
                case MOVING -> {
                    if (wait == 0 && jump != sneak && (jump ? stops[at] < y - 0.5 && at < last : stops[at] > y + 0.5 && at > 0)) {
                        steered = true;
                        go(jump ? at + 1 : at - 1); // changed their mind
                    }
                }
                default -> {}
            }
            if (mode == Mode.MOVING) {
                double to = stops[at] - y;
                if (at == 0 && y <= stops[0] + TIP + 0.05) {
                    mode = Mode.FOOT;
                    wait = 10;
                    arrived = true;
                } else if (at > 0 && Math.abs(to) < 0.06) hold(at);
            }
            if (mode == Mode.FOOT) return null;
            if (mode == Mode.HELD) return new Vec3(v.x, Math.clamp(stops[at] - y, -0.3, 0.3), v.z);
            stuck = Math.abs(y - lastY) < 0.005 ? stuck + 1 : 0;
            lastY = y;
            boolean up = stops[at] > y;
            if (stuck > 30) go(up ? under(y) : Math.min(last, under(y) + 1)); // something is in the way
            double off = Math.hypot(dx, dz), pull = off < 1.0E-4 ? 0 : Math.min(0.3, off * 0.5) / off;
            double left = Math.abs(stops[at] - y), top = io.github.rowena151.endoverhaul.config.GravityConfig.shaftSpeed();
            double want = Math.min(FlipMath.push(left, top), Math.max(left, 0.02)), now = up ? v.y : -v.y;
            double speed = now < want ? Math.min(want, Math.max(0, now) + top * 0.15) : want;
            // drawn to the middle first, or the edge of the next opening is in the way; off the floor over the crystal's tip before that
            if (off > 0.18 && !(up && y < stops[0] + 1)) speed = 0;
            return new Vec3(-dx * pull, up ? speed : -speed, -dz * pull);
        }

        boolean in(double dx, double y, double dz, double radius) {
            double least = mode == Mode.MOVING ? radius + 0.5 : radius; // never dropped on the way
            return dx * dx + dz * dz <= least * least && y >= crystal.getY() - 0.1 && y <= top + 0.6;
        }
    }
}
