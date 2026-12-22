package io.github.rowena151.endoverhaul.under;

import io.github.rowena151.endoverhaul.config.HangingWatersConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.terrain.HangingWaters;
import io.github.rowena151.endoverhaul.worldgen.HangingWatersSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.event.EventHooks;

/** What keeps the Hanging Waters up ({@code mixin/HeldWaterMixin}). */
public final class HeldWater {
    private HeldWater() {}

    /** Whether water at {@code from} must not flow to {@code to}: it hangs in the waters' shape, and that lies outside it. */
    public static boolean stops(BlockGetter level, BlockPos from, BlockPos to, Fluid fluid) {
        // the height first: every fluid in every world asks this
        if (from.getY() >= HangingWaters.TOP_MAX || !(level instanceof ServerLevel s) || s.dimension() != Level.END || !fluid.is(FluidTags.WATER) || !HangingWatersConfig.holdWater()) return false;
        ClusterLattice l = EndLattice.activeOrNull();
        return l != null && HangingWatersSource.held(l, from.getX(), from.getY(), from.getZ()) && !HangingWatersSource.held(l, to.getX(), to.getY(), to.getZ());
    }

    /**
     * Whether flowing water at {@code pos} settles as a source though nothing holds it from below: a block scooped out of a
     * body's underside, with two sources beside it (vanilla's rule but for the floor).
     */
    public static boolean settles(Level level, BlockPos pos, Fluid fluid) {
        if (pos.getY() >= HangingWaters.TOP_MAX || level.dimension() != Level.END || !fluid.is(FluidTags.WATER) || !HangingWatersConfig.holdWater()) return false;
        ClusterLattice l = EndLattice.activeOrNull();
        if (l == null || !HangingWatersSource.body(l, pos.getX(), pos.getY(), pos.getZ())) return false;
        int sources = 0;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos p = pos.relative(d);
            var s = level.getBlockState(p);
            if (s.getFluidState().isSource() && s.getFluidState().is(FluidTags.WATER) && EventHooks.canCreateFluidSource(level, p, s)) sources++;
        }
        return sources >= 2;
    }
}
