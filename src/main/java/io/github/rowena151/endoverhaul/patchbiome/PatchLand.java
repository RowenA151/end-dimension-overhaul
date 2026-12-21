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
    /**
     * End Stone tops of End Wastes columns next to the patch (only from {@link #withSpill}), where a little of the patch's
     * cover spills over (w4 audit B1); {@link Integer#MIN_VALUE} elsewhere. Formations never stand on these.
     */
    final int[] spill = new int[256];
    final int x0, z0;
    int land, spilled;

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
        return of(level, cx, cz, biome, null, headroom);
    }

    /** End Wastes, the biome a patch's cover spills onto at its edge. */
    static final ResourceKey<Biome> END_WASTES = ResourceKey.create(net.minecraft.core.registries.Registries.BIOME,
            io.github.rowena151.endoverhaul.EndOverhaul.id("end_wastes"));

    /** {@link #of}, plus the End Wastes columns of the chunk in {@link #spill} (one biome read per quart column, as before). */
    static PatchLand withSpill(WorldGenLevel level, int cx, int cz, ResourceKey<Biome> biome, int headroom) {
        return of(level, cx, cz, biome, END_WASTES, headroom);
    }

    private static PatchLand of(WorldGenLevel level, int cx, int cz, ResourceKey<Biome> biome, ResourceKey<Biome> spillBiome, int headroom) {
        PatchLand p = new PatchLand(cx << 4, cz << 4);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        byte[] in = new byte[16]; // 0 not asked, 1 in the biome, 2 not, 3 in the spill biome
        int minY = level.getMinBuildHeight(), maxY = level.getMaxBuildHeight();
        for (int i = 0; i < 256; i++) {
            p.tops[i] = Integer.MIN_VALUE;
            p.spill[i] = Integer.MIN_VALUE;
            int x = p.x0 + (i & 15), z = p.z0 + (i >> 4);
            int y = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, Heightmap.Types.WORLD_SURFACE, x, z) - 1;
            if (y <= minY + 1 || y + headroom > maxY) continue;
            if (!level.getBlockState(m.set(x, y, z)).is(Blocks.END_STONE)) continue; // open sea, a structure, a pool
            int q = ((i & 15) >> 2) + ((i >> 4) >> 2) * 4;
            if (in[q] == 0) {
                var b = level.getBiome(m.set(x, y, z));
                in[q] = (byte) (b.is(biome) ? 1 : spillBiome != null && b.is(spillBiome) ? 3 : 2);
            }
            if (in[q] == 3) {
                p.spill[i] = y;
                p.spilled++;
            }
            if (in[q] != 1) continue;
            p.tops[i] = y;
            p.land++;
        }
        return p;
    }

    /**
     * A patch's depth ({@code depth(x, z)}, e.g. {@link io.github.rowena151.endoverhaul.worldgen.EndBiomes#patchDepth})
     * over the chunk's columns (index x + z * 16), sampled every 4 blocks on the chunk's corners and edges and blended
     * between: 25 asks a chunk, and neighbouring chunks share their edge samples, so the result agrees at the seams.
     */
    double[] depths(java.util.function.DoubleBinaryOperator depth) {
        double[] g = new double[25];
        for (int a = 0; a <= 4; a++)
            for (int b = 0; b <= 4; b++) g[a + b * 5] = depth.applyAsDouble(x0 + a * 4, z0 + b * 4);
        double[] out = new double[256];
        for (int i = 0; i < 256; i++) {
            int lx = i & 15, lz = i >> 4, a = lx >> 2, b = lz >> 2;
            double fx = (lx & 3) / 4.0, fz = (lz & 3) / 4.0;
            double v0 = g[a + b * 5] * (1 - fx) + g[a + 1 + b * 5] * fx, v1 = g[a + (b + 1) * 5] * (1 - fx) + g[a + 1 + (b + 1) * 5] * fx;
            out[i] = v0 * (1 - fz) + v1 * fz;
        }
        return out;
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
    /**
     * Whether no structure on this chunk or those round it reaches down to {@code yTop} or below there: {@link #free} for
     * growth under the islands, where a quarry or a hall standing on an island's top is no reason to leave the underside
     * bare (2026-12-21: biomes anywhere put Obsidian Quarries over the Inverted Shelf, and its chandeliers went missing).
     * Reads the structures' pieces from their start chunks, as vanilla's own decoration does (the features step may read
     * starts up to 8 chunks out); a start farther than that counts as reaching down. Thread safe: reads the region only.
     */
    static boolean freeBelow(WorldGenLevel level, int cx, int cz, int yTop) {
        int minX = (cx - 1) << 4, minZ = (cz - 1) << 4, maxX = ((cx + 2) << 4) - 1, maxZ = ((cz + 2) << 4) - 1;
        for (int i = -1; i <= 1; i++)
            for (int j = -1; j <= 1; j++) {
                if (!level.hasChunk(cx + i, cz + j)) continue;
                var c = level.getChunk(cx + i, cz + j);
                for (var start : c.getAllStarts().values())
                    if (reaches(start, minX, minZ, maxX, maxZ, yTop)) return false;
                for (var e : c.getAllReferences().entrySet())
                    for (long ref : e.getValue()) {
                        net.minecraft.world.level.ChunkPos p = new net.minecraft.world.level.ChunkPos(ref);
                        if (Math.max(Math.abs(p.x - cx), Math.abs(p.z - cz)) > 8) return false;
                        var start = level.getChunk(p.x, p.z, net.minecraft.world.level.chunk.status.ChunkStatus.STRUCTURE_STARTS).getStartForStructure(e.getKey());
                        if (start == null) return false;
                        if (reaches(start, minX, minZ, maxX, maxZ, yTop)) return false;
                    }
            }
        return true;
    }

    /** Whether a piece of {@code start} lies over the area (minX..maxX, minZ..maxZ) at {@code yTop} or below. */
    private static boolean reaches(net.minecraft.world.level.levelgen.structure.StructureStart start, int minX, int minZ, int maxX, int maxZ, int yTop) {
        if (!start.isValid()) return false;
        for (var piece : start.getPieces()) {
            var b = piece.getBoundingBox();
            if (b.minY() <= yTop && b.maxX() >= minX && b.minX() <= maxX && b.maxZ() >= minZ && b.minZ() <= maxZ) return true;
        }
        return false;
    }
}
