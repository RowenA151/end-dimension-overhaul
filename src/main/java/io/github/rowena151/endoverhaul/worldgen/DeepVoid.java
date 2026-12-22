package io.github.rowena151.endoverhaul.worldgen;

import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.migration.DeepAir;
import java.util.function.IntFunction;
import javax.annotation.Nullable;

/** The world's own deep void as the undertows see it (migration/DeepAir): under no island, and round the Hanging Waters. Thread safe. */
public final class DeepVoid {
    private DeepVoid() {}

    /** Makes a {@link DeepAir} from a route's lowest height; null when the deep layer is off. */
    @Nullable
    public static IntFunction<DeepAir> of(ClusterLattice l) {
        if (!UnderConfig.deepLayer().enabled()) return null;
        return bottom -> new DeepAir(DeepLayerDensity.layer(l), new DeepAir.Other() {
            @Override
            public boolean roofed(int x, int z) {
                return ClusterIslandsDensity.height(l, x, z) > 0;
            }

            @Override
            public boolean at(int x, int y, int z) {
                return HangingWatersSource.held(l, x, y, z) || DragonfallSource.filled(l, x, y, z);
            }
        }, bottom, io.github.rowena151.endoverhaul.config.MigrationConfig.undertowUnderShoals());
    }
}
