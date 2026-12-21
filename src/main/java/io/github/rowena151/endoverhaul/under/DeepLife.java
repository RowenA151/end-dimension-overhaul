package io.github.rowena151.endoverhaul.under;

import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.domain.Domains;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/**
 * Alive or quiet underground (plan "Deep layer"): the life of the dragons above (same x, z), read on the server when a
 * block's random tick asks. Biomes give no effects; the blocks themselves (moss, spouts) show and do it.
 */
public final class DeepLife {
    private DeepLife() {}

    /** Whether the spot is quiet: outside the End, or life above under {@code deepLayer.aliveLife}. */
    public static boolean quiet(ServerLevel level, BlockPos pos) {
        if (level.dimension() != Level.END) return true;
        return Domains.life(level, pos.getX() + 0.5, pos.getZ() + 0.5) < UnderConfig.aliveLife();
    }
}
