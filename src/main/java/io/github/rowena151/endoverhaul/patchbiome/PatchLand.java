package io.github.rowena151.endoverhaul.patchbiome;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/**
 * The island tops of one chunk that lie in a patch biome (V1-I), for its features: End Stone tops by the final surface
 * heightmap (it follows the rough terrain cut earlier in the chunk), the biome asked once per 4x4 quart column. Reads
 * only the chunk being decorated and the pieces of the structures round it, so it is safe on any world-gen thread.
 */
public final class PatchLand {
    /** Island top y per column (index x + z * 16 in the chunk), or {@link Integer#MIN_VALUE} where there is none in the biome. */
    final int[] tops = new int[256];
    /**
     * End Stone tops of End Wastes columns next to the patch (only from {@link #withSpill}), where a little of the patch's
     * cover spills over (w4 audit B1); {@link Integer#MIN_VALUE} elsewhere. Formations never stand on these.
     */
    final int[] spill = new int[256];
    /** Columns too near a structure or a Waymark Arch for anything to root there ({@link #GROWTH_CLEAR}). */
    private final boolean[] crowded = new boolean[256];
    final int x0, z0;
    int land, spilled;

    /** Whether column (x, z) of the chunk is too near a structure or a Waymark Arch for anything to grow there. */
    boolean crowded(int x, int z) {
        return crowded[x + z * 16];
    }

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
        var built = built(level, cx, cz);
        if (built == null) {
            java.util.Arrays.fill(p.tops, Integer.MIN_VALUE);
            java.util.Arrays.fill(p.spill, Integer.MIN_VALUE);
            return p;
        }
        var arches = io.github.rowena151.endoverhaul.worldgen.WaymarkArchWork.reaching(io.github.rowena151.endoverhaul.lattice.EndLattice.forSeed(level.getSeed()), cx, cz);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        byte[] in = new byte[16]; // 0 not asked, 1 in the biome, 2 not, 3 in the spill biome
        int minY = level.getMinBuildHeight(), maxY = level.getMaxBuildHeight();
        for (int i = 0; i < 256; i++) {
            p.tops[i] = Integer.MIN_VALUE;
            p.spill[i] = Integer.MIN_VALUE;
            int x = p.x0 + (i & 15), z = p.z0 + (i >> 4);
            p.crowded[i] = near(built, x, z, GROWTH_CLEAR) || io.github.rowena151.endoverhaul.worldgen.WaymarkArchWork.near(arches, x, z);
            if (p.crowded[i] && near(built, x, z, GROUND_CLEAR)) continue;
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

    /** Land columns at least {@code margin} blocks inside the chunk and well clear of any structure, as indexes: where growth may root. */
    java.util.List<Integer> inner(int margin) {
        java.util.List<Integer> out = new java.util.ArrayList<>();
        for (int i = 0; i < 256; i++) {
            int lx = i & 15, lz = i >> 4;
            if (tops[i] != Integer.MIN_VALUE && !crowded[i] && lx >= margin && lx <= 15 - margin && lz >= margin && lz <= 15 - margin) out.add(i);
        }
        return out;
    }

    /** Blocks round a structure's pieces whose ground stays as built. */
    private static final int GROUND_CLEAR = 2;
    /** Blocks round a structure's pieces where nothing roots: the widest growth, a Shard Crown, reaches 15 from its foot. */
    private static final int GROWTH_CLEAR = 16;

    private static boolean near(java.util.List<BoundingBox> built, int x, int z, int by) {
        for (BoundingBox b : built)
            if (x >= b.minX() - by && x <= b.maxX() + by && z >= b.minZ() - by && z <= b.maxZ() + by) return true;
        return false;
    }

    /**
     * Whether no structure on this chunk or those round it reaches down to {@code yTop} or below there: for growth under
     * the islands, where a quarry or a hall standing on an island's top is no reason to leave the underside bare
     * (2026-12-21: biomes anywhere put Obsidian Quarries over the Inverted Shelf, and its chandeliers went missing).
     */
    static boolean freeBelow(WorldGenLevel level, int cx, int cz, int yTop) {
        var built = built(level, cx, cz);
        if (built == null) return false;
        for (BoundingBox b : built) if (b.minY() <= yTop) return false;
        return true;
    }

    /**
     * The boxes of every structure piece over this chunk or those round it; null when one can't be known. A structure
     * keeps only the ground by its own pieces: a whole forest once stayed bare because a city stood on its island's far
     * side. Reads the pieces from their start chunks, as vanilla's own decoration does (the features step may read
     * starts up to 8 chunks out); a start farther than that can't be known. Thread safe: reads the region only.
     */
    public static java.util.List<BoundingBox> built(WorldGenLevel level, int cx, int cz) {
        BoundingBox area = new BoundingBox((cx - 1) << 4, Integer.MIN_VALUE, (cz - 1) << 4, ((cx + 2) << 4) - 1, Integer.MAX_VALUE, ((cz + 2) << 4) - 1);
        java.util.Set<StructureStart> starts = new java.util.LinkedHashSet<>();
        for (int i = -1; i <= 1; i++)
            for (int j = -1; j <= 1; j++) {
                if (!level.hasChunk(cx + i, cz + j)) continue;
                var c = level.getChunk(cx + i, cz + j);
                starts.addAll(c.getAllStarts().values());
                for (var e : c.getAllReferences().entrySet())
                    for (long ref : e.getValue()) {
                        ChunkPos p = new ChunkPos(ref);
                        if (Math.max(Math.abs(p.x - cx), Math.abs(p.z - cz)) > 8) return null;
                        var start = level.getChunk(p.x, p.z, ChunkStatus.STRUCTURE_STARTS).getStartForStructure(e.getKey());
                        if (start == null) return null;
                        starts.add(start);
                    }
            }
        java.util.List<BoundingBox> out = new java.util.ArrayList<>();
        for (StructureStart start : starts)
            if (start.isValid()) for (var piece : start.getPieces()) if (piece.getBoundingBox().intersects(area)) out.add(piece.getBoundingBox());
        return out;
    }
}
