package io.github.rowena151.endoverhaul.fen;

import io.github.rowena151.endoverhaul.config.FenConfig;
import io.github.rowena151.endoverhaul.registry.ModFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Sealed tears and the tear-fall lift (change plan Dec 20, Breath Fen: "a real tear-fall column you can swim up, used as a
 * lift out of the hollow"). Tears whose column ends on solid ground (a pool on Fen Silt, a Rookery Stack's fall) are
 * sealed: nothing under them opens on the void, so they never carry you home. A sealed column at least
 * {@code breathFen.tearLiftColumn} tall lifts whatever is in it at {@code tearLiftSpeed}; crouching sinks. One out of a shut spring
 * lifts only players and what carries them ({@link #shutAbove}). Only a
 * one-wide fall lifts: a pool, however deep, is for swimming in. The lift is the block's doing, never the biome's.
 */
public final class VoidTearsLift {
    private VoidTearsLift() {}

    private static boolean tears(BlockState s) {
        return s.getFluidState().getType().isSame(ModFluids.VOID_TEARS.get());
    }

    /**
     * Whether the tears at {@code pos} end, going down, on solid ground (not the void, and never at or under the tear sea's
     * level). Tears still running down, or stopped by something they can't fill, end on the ground they are over.
     */
    public static boolean sealed(Level level, BlockPos pos) {
        BlockPos.MutableBlockPos p = pos.mutable();
        boolean running = !level.getFluidState(pos).isSource();
        while (true) {
            p.move(0, -1, 0);
            if (p.getY() < level.getMinBuildHeight() || level.dimension() == Level.END && p.getY() <= io.github.rowena151.endoverhaul.fluid.VoidTearsBlock.SEA_LEVEL) return false; // the End's sea is never sealed
            BlockState s = level.getBlockState(p);
            if (tears(s)) {
                running = !s.getFluidState().isSource();
                continue;
            }
            if (!s.getFluidState().isEmpty()) return false;
            if (s.isCollisionShapeFullBlock(level, p)) return true;
            if (!running) return false;
        }
    }

    /** How tall the column of tears through {@code pos} runs (up and down from it, up to 64). */
    public static int column(Level level, BlockPos pos) {
        int n = 1;
        BlockPos.MutableBlockPos p = pos.mutable();
        while (n < 64 && tears(level.getBlockState(p.move(0, 1, 0)))) n++;
        p.set(pos);
        while (n < 64 && tears(level.getBlockState(p.move(0, -1, 0)))) n++;
        return n;
    }

    /** Whether at least {@code least} blocks of the column of tears through {@code pos} stand alone, with no still tears beside them: a fall, not a pool. (A fall something disturbed spills sideways; it is still a fall.) */
    public static boolean fall(Level level, BlockPos pos, int least) {
        int n = alone(level, pos) ? 1 : 0;
        for (int step = -1; step <= 1; step += 2) {
            BlockPos.MutableBlockPos p = pos.mutable();
            for (int i = 0; i < 64 && n < least && tears(level.getBlockState(p.move(0, step, 0))); i++) if (alone(level, p)) n++;
        }
        return n >= least;
    }

    private static boolean alone(Level level, BlockPos pos) {
        for (var d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
            BlockState s = level.getBlockState(pos.relative(d));
            if (tears(s) && s.getFluidState().isSource()) return false;
        }
        return true;
    }

    /**
     * Whether the column of tears through {@code pos} comes out of a spring shut in on every side, as the Weep's in its horn.
     * Only a player gets off such a lift: anything else would lie in the spring for good, so the fall carries it down.
     */
    public static boolean shutAbove(Level level, BlockPos pos) {
        BlockPos.MutableBlockPos p = pos.mutable();
        int top = level.getMaxBuildHeight();
        while (p.getY() < top && tears(level.getBlockState(p))) p.move(0, 1, 0);
        if (!level.getBlockState(p).isCollisionShapeFullBlock(level, p)) return false;
        p.move(0, -1, 0);
        for (var d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
            BlockPos side = p.relative(d);
            if (!level.getBlockState(side).isCollisionShapeFullBlock(level, side)) return false;
        }
        return true;
    }

    /** Downward speed of what a fall out of a shut spring carries down, blocks a tick: more than a frog or a cube floats up by. */
    private static final double DOWN = 0.2;

    private static boolean carriesDown(Level level, BlockPos pos, Entity e) {
        if (e instanceof Player) return false;
        for (Entity rider : e.getIndirectPassengers()) if (rider instanceof Player) return false;
        return alone(level, pos) && shutAbove(level, pos);
    }

    /** Whether {@code e} touches a fall that carries it down (what floats up by itself must not then). */
    public static boolean carriedDown(Entity e) {
        if (FenConfig.tearLiftSpeed() <= 0) return false;
        Level level = e.level();
        for (BlockPos p : BlockPos.betweenClosed(BlockPos.containing(e.getBoundingBox().getMinPosition()), BlockPos.containing(e.getBoundingBox().getMaxPosition())))
            if (tears(level.getBlockState(p)) && fall(level, p, FenConfig.tearLiftColumn()) && sealed(level, p) && carriesDown(level, p, e)) return true;
        return false;
    }

    /** Lifts {@code e} in the sealed tears column at {@code pos}, if it is a tall enough fall; true if it did (or let it sink, or carried it down). */
    public static boolean lift(Level level, BlockPos pos, Entity e) {
        double speed = FenConfig.tearLiftSpeed();
        if (speed <= 0 || !fall(level, pos, FenConfig.tearLiftColumn())) return false;
        Vec3 v = e.getDeltaMovement();
        if (carriesDown(level, pos, e)) {
            e.setDeltaMovement(v.x, Math.min(v.y, -DOWN), v.z);
            e.resetFallDistance();
            return true;
        }
        double vy = e.isShiftKeyDown() ? Math.max(-speed * 0.5, v.y - 0.03) : Math.min(speed, v.y + 0.1);
        e.setDeltaMovement(v.x, vy, v.z);
        e.resetFallDistance();
        return true;
    }
}
