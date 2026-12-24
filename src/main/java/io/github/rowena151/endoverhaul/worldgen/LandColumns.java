package io.github.rowena151.endoverhaul.worldgen;

import io.github.rowena151.endoverhaul.mixin.NoiseChunkInvoker;
import it.unimi.dsi.fastutil.objects.ObjectLists;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.Beardifier;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseChunk;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.NoiseSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.structure.pools.JigsawJunction;

/**
 * Where the rock is, for a plan made before the land: what {@link ChunkGenerator#getBaseColumn} tells, for many places near each other.
 * That works out a noise cell of 8 by 8 columns from top to bottom for each single column asked for; this keeps each cell, and works out
 * only the heights it is asked about. One plan's own: not for two threads, and not to be kept.
 */
public final class LandColumns {
    private final ChunkGenerator generator;
    private final LevelHeightAccessor heights;
    private final RandomState random;
    /** The noise's settings, or null for a generator without noise (a flat world), which is asked column by column. */
    private final NoiseGeneratorSettings settings;
    private final NoiseSettings noise;
    private final int wide, high, bottom;
    private final Map<Long, Cell> cells = new HashMap<>();
    private final Map<Long, NoiseColumn> columns = new HashMap<>();

    public LandColumns(ChunkGenerator generator, LevelHeightAccessor heights, RandomState random) {
        this.generator = generator;
        this.heights = heights;
        this.random = random;
        NoiseGeneratorSettings s = generator instanceof NoiseBasedChunkGenerator n ? n.generatorSettings().value() : null;
        settings = s != null && !s.isAquifersEnabled() && !s.oreVeinsEnabled() ? s : null;
        noise = settings == null ? null : settings.noiseSettings().clampToHeightAccessor(heights);
        wide = noise == null ? 1 : noise.getCellWidth();
        high = noise == null ? 1 : noise.getCellHeight();
        bottom = noise == null ? heights.getMinBuildHeight() : Math.floorDiv(noise.minY(), high) * high;
    }

    /** Whether the land has rock at (x, y, z): not air, not the sea. */
    public boolean solid(int x, int y, int z) {
        if (settings == null) return rock(columns.computeIfAbsent(key(x, z), k -> generator.getBaseColumn(x, z, heights, random)).getBlock(y));
        if (y < noise.minY() || y >= noise.minY() + noise.height()) return false;
        int cx = Math.floorDiv(x, wide), cz = Math.floorDiv(z, wide);
        return cells.computeIfAbsent(key(cx, cz), k -> new Cell(cx * wide, cz * wide)).solid(x - cx * wide, y - bottom, z - cz * wide);
    }

    /** The highest rock of a column, or below the world where it has none. */
    public int top(int x, int z) {
        int y = heights.getMaxBuildHeight() - 1;
        if (noise != null) y = Math.min(y, noise.minY() + noise.height() - 1);
        while (y >= heights.getMinBuildHeight() && !solid(x, y, z)) y--;
        return y;
    }

    private static boolean rock(BlockState s) {
        return !s.isAir() && s.getFluidState().isEmpty();
    }

    private static long key(int a, int b) {
        return (long) a << 32 | b & 0xFFFFFFFFL;
    }

    /** One noise cell, {@code wide} blocks across and as high as the world. */
    private final class Cell {
        private final NoiseChunk chunk;
        private final int x0, z0;
        /** By height in cells: a bit for each block that is rock; null until asked for. */
        private final long[][] rock = new long[Math.floorDiv(noise.height(), high)][];

        Cell(int x0, int z0) {
            this.x0 = x0;
            this.z0 = z0;
            Aquifer.FluidStatus dry = new Aquifer.FluidStatus(noise.minY(), Blocks.AIR.defaultBlockState()); // the sea is no rock either
            Beardifier nothingBuilt = new Beardifier(ObjectLists.<Beardifier.Rigid>emptyList().iterator(), ObjectLists.<JigsawJunction>emptyList().iterator());
            chunk = new NoiseChunk(1, random, x0, z0, noise, nothingBuilt, settings, (x, y, z) -> dry, Blender.empty());
            chunk.initializeForFirstCellX();
            chunk.advanceCellX(0);
        }

        boolean solid(int dx, int up, int dz) {
            int layer = up / high;
            if (layer >= rock.length) return false;
            if (rock[layer] == null) rock[layer] = read(layer);
            int bit = (up - layer * high) * wide * wide + dx * wide + dz;
            return (rock[layer][bit >> 6] >>> bit & 1) != 0;
        }

        private long[] read(int layer) {
            long[] bits = new long[(high * wide * wide + 63) / 64];
            chunk.selectCellYZ(layer, 0);
            int bit = 0;
            for (int dy = 0; dy < high; dy++) {
                chunk.updateForY(bottom + layer * high + dy, (double) dy / high);
                for (int dx = 0; dx < wide; dx++) {
                    chunk.updateForX(x0 + dx, (double) dx / wide);
                    for (int dz = 0; dz < wide; dz++, bit++) {
                        chunk.updateForZ(z0 + dz, (double) dz / wide);
                        BlockState s = ((NoiseChunkInvoker) chunk).endoverhaul$getInterpolatedState();
                        if (s == null) s = settings.defaultBlock();
                        if (LandColumns.rock(s)) bits[bit >> 6] |= 1L << bit;
                    }
                }
            }
            return bits;
        }
    }
}
