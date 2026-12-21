package io.github.rowena151.endoverhaul.dragon;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * A wild dragon's nest (V1-A): kept minimal on purpose (the nest bowls belong to the structures work), a low broken
 * ring of End Stone and Obsidian heaped on the island's ground round the spot the dragon perches on. Laid once, by the
 * server, when its dragon first rises; never in world gen.
 */
public final class WildNest {
    private WildNest() {}

    /**
     * Lays the nest round End (x, z) and returns the ground it centres on (the dragon's perch), or null over the void.
     * Only replaces air on top of solid ground, so it never cuts into anything built.
     */
    public static BlockPos lay(ServerLevel end, int x, int z) {
        int y = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        if (y <= end.getMinBuildHeight() + 10) return null;
        int r = EndOverhaulConfig.wildNestRadius();
        long seed = end.getSeed() ^ ((long) x * 0x9E3779B97F4A7C15L) ^ ((long) z * 0xC2B2AE3D27D4EB4FL);
        for (int dx = -r; dx <= r; dx++)
            for (int dz = -r; dz <= r; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d > r + 0.5 || d < r - 1.5) continue;
                double k = hash(seed, dx, dz);
                if (k < 0.2) continue; // a gap in the ring
                int gx = x + dx, gz = z + dz;
                int top = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, gx, gz);
                if (Math.abs(top - y) > 3) continue; // off the island's edge or up a slope: leave it
                BlockState block = k < 0.4 ? Blocks.OBSIDIAN.defaultBlockState() : Blocks.END_STONE.defaultBlockState();
                int h = k > 0.75 ? 2 : 1;
                for (int i = 0; i < h; i++) {
                    BlockPos at = new BlockPos(gx, top + i, gz);
                    if (end.getBlockState(at).isAir()) end.setBlock(at, block, Block.UPDATE_CLIENTS);
                }
            }
        return new BlockPos(x, y, z);
    }

    private static double hash(long seed, int x, int z) {
        long h = seed ^ x * 0x632BE59BD9B4E019L ^ z * 0x165667B19E3779F9L;
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        return ((h ^ (h >>> 31)) >>> 11) * 0x1.0p-53;
    }
}
