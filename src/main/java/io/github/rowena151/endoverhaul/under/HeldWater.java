package io.github.rowena151.endoverhaul.under;

import io.github.rowena151.endoverhaul.config.HangingWatersConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.worldgen.HangingWatersSource;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;

/** What keeps the Hanging Waters up ({@code mixin/HeldWaterMixin}). */
public final class HeldWater {
    private HeldWater() {}

    /** Whether water at {@code from} must not flow to {@code to}: it hangs in the waters' shape, and that lies outside it. */
    public static boolean stops(BlockGetter level, BlockPos from, BlockPos to, Fluid fluid) {
        // the height first: every fluid in every world asks this
        if (from.getY() >= 0 || !(level instanceof ServerLevel s) || s.dimension() != Level.END || !fluid.is(FluidTags.WATER) || !HangingWatersConfig.holdWater()) return false;
        ClusterLattice l = EndLattice.activeOrNull();
        return l != null && HangingWatersSource.held(l, from.getX(), from.getY(), from.getZ()) && !HangingWatersSource.held(l, to.getX(), to.getY(), to.getZ());
    }
}
