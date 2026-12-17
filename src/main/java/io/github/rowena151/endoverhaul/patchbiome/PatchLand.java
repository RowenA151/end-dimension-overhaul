package io.github.rowena151.endoverhaul.patchbiome;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * The island tops of one chunk that lie in a patch biome (V1-I), for its features: End Stone tops by the final surface
 * heightmap (it follows the rough terrain cut earlier in the chunk), the biome asked once per 4x4 quart column. Reads
 * only the chunk being decorated, so it is safe on any world-gen thread.
 */
final class PatchLand {
    /** Island top y per column (index x + z * 16 in the chunk), or {@link Integer#MIN_VALUE} where there is none in the biome. */
    final int[] tops = new int[256];
    final int x0, z0;
    int land;

    private PatchLand(int x0, int z0) {
        this.x0 = x0;
        this.z0 = z0;
    }

    /** Headroom the Obsidian Wastes' growth needs over an island top: columns closer to the build limit are left alone. */
    static final int OBSIDIAN_HEADROOM = 33;

    /**
     * The chunk's tops in {@code biome}, leaving out columns with less than {@code headroom} blocks from the top block
     * to the build limit (the tallest thing a feature grows there must fit: top + headroom <= max build height).
     */
    static PatchLand of(WorldGenLevel level, int cx, int cz, ResourceKey<Biome> biome, int headroom) {
        PatchLand p = new PatchLand(cx << 4, cz << 4);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        byte[] in = new byte[16]; // 0 not asked, 1 in the biome, 2 not
        int minY = level.getMinBuildHeight(), maxY = level.getMaxBuildHeight();
        for (int i = 0; i < 256; i++) {
            p.tops[i] = Integer.MIN_VALUE;
            int x = p.x0 + (i & 15), z = p.z0 + (i >> 4);
            int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
            if (y <= minY + 1 || y + headroom > maxY) continue;
            if (!level.getBlockState(m.set(x, y, z)).is(Blocks.END_STONE)) continue; // open sea, a structure, a pool
            int q = ((i & 15) >> 2) + ((i >> 4) >> 2) * 4;
            if (in[q] == 0) in[q] = (byte) (level.getBiome(m.set(x, y, z)).is(biome) ? 1 : 2);
            if (in[q] != 1) continue;
            p.tops[i] = y;
            p.land++;
        }
        return p;
    }

    int top(int lx, int lz) {
        return tops[lx + lz * 16];
    }

    /** Land columns at least {@code margin} blocks inside the chunk, as indexes. */
    java.util.List<Integer> inner(int margin) {
        java.util.List<Integer> out = new java.util.ArrayList<>();
        for (int i = 0; i < 256; i++) {
            int lx = i & 15, lz = i >> 4;
            if (tops[i] != Integer.MIN_VALUE && lx >= margin && lx <= 15 - margin && lz >= margin && lz <= 15 - margin) out.add(i);
        }
        return out;
    }

    /** Whether no structure starts or references lie on this chunk or those round it (their ground stays as built). */
    static boolean free(WorldGenLevel level, int cx, int cz) {
        for (int i = -1; i <= 1; i++)
            for (int j = -1; j <= 1; j++) {
                if (!level.hasChunk(cx + i, cz + j)) continue;
                var c = level.getChunk(cx + i, cz + j);
                if (!c.getAllReferences().isEmpty() || !c.getAllStarts().isEmpty()) return false;
            }
        return true;
    }
}
