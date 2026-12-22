package io.github.rowena151.endoverhaul.skylayer;

import io.github.rowena151.endoverhaul.config.SkyConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * "Ground below the veil" (docs/22). The End's heightmaps now also see the sky islands (a crag's top at y 400 is the
 * column's surface), but spawns, landings, wyrm and dragon heights, lightning and the like mean the islands' ground.
 * {@link #height} is a drop-in for {@code level.getHeight(type, x, z)}: in the End, where the heightmap stands over
 * {@code skyLayer.groundCeiling}, it scans down from the ceiling for the first block the heightmap counts; everywhere
 * else (other dimensions, the 99% of columns with nothing in the sky) it is the heightmap itself, one array read.
 */
public final class SkyGround {
    private SkyGround() {}

    private static boolean isEnd(LevelReader level) {
        if (level instanceof Level l) return l.dimension() == Level.END;
        if (level instanceof WorldGenLevel w) return w.getLevel().dimension() == Level.END;
        return false;
    }

    /** As {@code level.getHeight(type, x, z)}, but never a sky island's top in the End. */
    public static int height(LevelReader level, Heightmap.Types type, int x, int z) {
        int h = level.getHeight(type, x, z);
        int ceiling = SkyConfig.groundCeiling();
        if (h <= ceiling + 1 || !isEnd(level)) return h;
        return scan(level, type, x, z, Math.min(h - 1, ceiling));
    }

    /** As {@code level.getHeightmapPos(type, pos)}, ground below the veil. */
    public static BlockPos heightmapPos(LevelReader level, Heightmap.Types type, BlockPos pos) {
        return new BlockPos(pos.getX(), height(level, type, pos.getX(), pos.getZ()), pos.getZ());
    }

    /** As {@code chunk.getHeight(type, localX, localZ)} for an End chunk: the heightmap's top (y of the block), below the veil. */
    public static int chunkHeight(ChunkAccess chunk, Heightmap.Types type, int lx, int lz) {
        int h = chunk.getHeight(type, lx, lz);
        int ceiling = SkyConfig.groundCeiling();
        if (h <= ceiling) return h;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(chunk.getPos().getMinBlockX() + lx, Math.min(h - 1, ceiling), chunk.getPos().getMinBlockZ() + lz);
        for (; p.getY() >= chunk.getMinBuildHeight(); p.move(0, -1, 0))
            if (type.isOpaque().test(chunk.getBlockState(p))) return p.getY();
        return chunk.getMinBuildHeight() - 1;
    }

    /** Whether column (x, z) of the End has anything in its sky (the heightmap stands over the ground ceiling). */
    public static boolean skyAbove(LevelReader level, int x, int z) {
        return level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) > SkyConfig.groundCeiling() + 1 && isEnd(level);
    }

    /** Whether End column (x, z) lies in a Halo, where a landing may stand on the rings (a trip to a Fixed Star comes out there). */
    public static boolean haloLanding(net.minecraft.server.level.ServerLevel level, int x, int z) {
        if (level.dimension() != Level.END) return false;
        var lattice = io.github.rowena151.endoverhaul.lattice.EndLattice.get(level.getServer());
        return SkyLayout.haloAt(lattice, SkyConfig.layout(), x, z, 0) != null;
    }

    private static int scan(LevelReader level, Heightmap.Types type, int x, int z, int from) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, from, z);
        for (; p.getY() >= level.getMinBuildHeight(); p.move(0, -1, 0))
            if (type.isOpaque().test(level.getBlockState(p))) return p.getY() + 1;
        return level.getMinBuildHeight();
    }
}
