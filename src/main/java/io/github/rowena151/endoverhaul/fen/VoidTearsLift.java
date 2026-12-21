package io.github.rowena151.endoverhaul.fen;

import io.github.rowena151.endoverhaul.config.FenConfig;
import io.github.rowena151.endoverhaul.registry.ModFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Sealed tears and the tear-fall lift (change plan Dec 20, Breath Fen: "a real tear-fall column you can swim up, used as a
 * lift out of the hollow"). Tears whose column ends on solid ground (a pool on Fen Silt, a Rookery Stack's fall) are
 * sealed: nothing under them opens on the void, so they never carry you home. A sealed column at least
 * {@code breathFen.tearLiftColumn} tall lifts whatever is in it at {@code tearLiftSpeed}; crouching sinks. The lift is
 * the block's doing, never the biome's.
 */
public final class VoidTearsLift {
    private VoidTearsLift() {}

    private static boolean tears(BlockState s) {
        return s.getFluidState().getType().isSame(ModFluids.VOID_TEARS.get());
    }

    /** Whether the tears at {@code pos} end, going down, on solid ground within 64 blocks (not the void, and never at or under the tear sea's level). */
    public static boolean sealed(Level level, BlockPos pos) {
        BlockPos.MutableBlockPos p = pos.mutable();
        for (int i = 0; i < 64; i++) {
            p.move(0, -1, 0);
            if (p.getY() < level.getMinBuildHeight() || level.dimension() == Level.END && p.getY() <= io.github.rowena151.endoverhaul.fluid.VoidTearsBlock.SEA_LEVEL) return false; // the End's sea is never sealed
            BlockState s = level.getBlockState(p);
            if (tears(s)) continue;
            return !s.getFluidState().isEmpty() ? false : s.isCollisionShapeFullBlock(level, p);
        }
        return false;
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

    /** Lifts {@code e} in the sealed tears column at {@code pos}, if it is tall enough; true if it did (or let it sink). */
    public static boolean lift(Level level, BlockPos pos, Entity e) {
        double speed = FenConfig.tearLiftSpeed();
        if (speed <= 0 || column(level, pos) < FenConfig.tearLiftColumn()) return false;
        Vec3 v = e.getDeltaMovement();
        double vy = e.isShiftKeyDown() ? Math.max(-speed * 0.5, v.y - 0.03) : Math.min(speed, v.y + 0.1);
        e.setDeltaMovement(v.x, vy, v.z);
        e.resetFallDistance();
        return true;
    }
}
