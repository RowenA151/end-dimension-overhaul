package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.travel.PortalFrame;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Where the Eyrie's own portal stands: the 3x3 End frame, always lit, where the cluster's stronghold portal arrives and
 * the way home from the Eyrie (the dragon makes no portal of its own). Today it sits in the Eyrie arrival room; the
 * Eyrie Spire (T13) moves it into its forecourt: change {@link #corner} and call {@link #build} from there, and travel
 * follows (it finds the frame through {@link #corner}).
 */
public final class EyriePortal {
    private EyriePortal() {}

    /** The opening is vanilla's size. */
    public static final int SIZE = 3;
    /** The opening's north-west corner, relative to the Eyrie point (the arrival room's centre): east of where you stand. */
    public static final int CORNER_DX = 2, CORNER_DZ = -1;

    /** End (x, z) of the opening's north-west corner for cluster {@code c}. */
    public static int[] corner(Cluster c, int endScale) {
        return new int[] {c.centerX() * endScale + CORNER_DX, c.centerZ() * endScale + CORNER_DZ};
    }

    /** A block setter in some piece's own coordinates (a structure piece's {@code set}). */
    @FunctionalInterface
    public interface Setter {
        void set(int x, int y, int z, BlockState state);
    }

    /** Builds the frame (every Eye in, facing inward) and its lit opening, the opening's north-west corner at (x, y, z). */
    public static void build(Setter set, int x, int y, int z) {
        PortalFrame f = new PortalFrame(new BlockPos(x, y, z), SIZE);
        for (BlockPos r : f.ring()) set.set(r.getX(), r.getY(), r.getZ(), f.litFrameState(r));
        for (BlockPos o : f.opening()) set.set(o.getX(), o.getY(), o.getZ(), f.portalState());
    }
}
