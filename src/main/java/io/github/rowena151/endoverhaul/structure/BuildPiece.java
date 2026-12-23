package io.github.rowena151.endoverhaul.structure;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;

/**
 * A structure piece built in code from an origin, clipped to the chunk being generated. Subclasses describe the
 * build with {@link #set} and {@link #fill} in coordinates relative to {@link #origin}.
 */
public abstract class BuildPiece extends StructurePiece {
    protected final BlockPos origin;
    protected final long seed;
    /**
     * The level and clip of the postProcess call running on this thread. A piece spanning several chunks is
     * post-processed for each of them, and C2ME may run those calls in parallel, so this is per thread, not per piece.
     */
    private static final ThreadLocal<WorldGenLevel> LEVEL = new ThreadLocal<>();
    private static final ThreadLocal<BoundingBox> CLIP = new ThreadLocal<>();

    protected BuildPiece(StructurePieceType type, BlockPos origin, long seed, BoundingBox box) {
        super(type, 0, box);
        this.origin = origin;
        this.seed = seed;
    }

    protected BuildPiece(StructurePieceType type, CompoundTag tag) {
        super(type, tag);
        this.origin = new BlockPos(tag.getInt("ox"), tag.getInt("oy"), tag.getInt("oz"));
        this.seed = tag.getLong("seed");
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        tag.putInt("ox", origin.getX());
        tag.putInt("oy", origin.getY());
        tag.putInt("oz", origin.getZ());
        tag.putLong("seed", seed);
    }

    /**
     * Runs {@link #build} with this thread's level and clip set, and puts back what was there before (nothing, as a
     * rule) once it is done, even if it throws: a C2ME or vanilla worker thread lives on, and must not keep the
     * WorldGenRegion (and its chunks) alive, nor hand a stale one to the next piece.
     */
    @Override
    public final void postProcess(WorldGenLevel level, net.minecraft.world.level.StructureManager structures,
            net.minecraft.world.level.chunk.ChunkGenerator gen, net.minecraft.util.RandomSource random, BoundingBox box,
            net.minecraft.world.level.ChunkPos chunk, BlockPos pivot) {
        WorldGenLevel outerLevel = LEVEL.get();
        BoundingBox outerClip = CLIP.get();
        LEVEL.set(level);
        CLIP.set(box);
        try {
            build(level, structures, gen, random, box, chunk, pivot);
        } finally {
            if (outerLevel == null) {
                LEVEL.remove();
                CLIP.remove();
            } else {
                LEVEL.set(outerLevel);
                CLIP.set(outerClip);
            }
        }
    }

    /** The piece's work for one chunk ({@code box} is the clip); {@link #level()} and the helpers are set while it runs. */
    protected abstract void build(WorldGenLevel level, net.minecraft.world.level.StructureManager structures,
            net.minecraft.world.level.chunk.ChunkGenerator gen, net.minecraft.util.RandomSource random, BoundingBox box,
            net.minecraft.world.level.ChunkPos chunk, BlockPos pivot);

    protected WorldGenLevel level() {
        return LEVEL.get();
    }

    protected BlockPos at(int x, int y, int z) {
        return origin.offset(x, y, z);
    }

    protected boolean inClip(int x, int y, int z) {
        return CLIP.get().isInside(at(x, y, z));
    }

    /** Whether column (x, z) lies within {@code margin} blocks of the clip: neighbouring chunks a feature may read. */
    protected boolean nearClip(int x, int z, int margin) {
        BlockPos p = at(x, 0, z);
        BoundingBox c = CLIP.get();
        return p.getX() >= c.minX() - margin && p.getX() <= c.maxX() + margin && p.getZ() >= c.minZ() - margin && p.getZ() <= c.maxZ() + margin;
    }

    protected void set(int x, int y, int z, BlockState state) {
        BlockPos p = at(x, y, z);
        if (CLIP.get().isInside(p)) LEVEL.get().setBlock(p, state, 2);
    }

    protected void fill(int x0, int y0, int z0, int x1, int y1, int z1, BlockState state) {
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++)
            for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++)
                for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) set(x, y, z, state);
    }

    /**
     * A foundation under a floor: fills the column at relative (x, z) from {@code yTop} downward with {@code state}
     * through air, fluid and plants until it meets solid ground, at most {@code max} blocks. Nothing outside the clip.
     */
    protected void foundation(int x, int yTop, int z, BlockState state, int max) {
        if (!inClip(x, yTop, z)) return;
        for (int y = yTop; y > yTop - max; y--) {
            BlockPos p = at(x, y, z);
            if (y <= LEVEL.get().getMinBuildHeight()) return;
            BlockState there = LEVEL.get().getBlockState(p);
            if (!there.isAir() && there.getFluidState().isEmpty() && there.isSolid()) return;
            LEVEL.get().setBlock(p, state, 2);
        }
    }

    /** Whether something solid already stands at (x, y, z), inside the part being built. */
    protected boolean solid(int x, int y, int z) {
        return inClip(x, y, z) && LEVEL.get().getBlockState(at(x, y, z)).isSolid();
    }

    /** A box with walls, floor and ceiling of {@code shell} and air inside. */
    protected void room(int x0, int y0, int z0, int x1, int y1, int z1, BlockState shell, BlockState air) {
        fill(x0, y0, z0, x1, y1, z1, shell);
        fill(x0 + 1, y0 + 1, z0 + 1, x1 - 1, y1 - 1, z1 - 1, air);
    }

    /** A Threshold frame's socket with its eye in: one of End Remastered's, or an Eye of Ender if {@code other} is null. */
    protected void frameEye(int x, int y, int z, BlockState socket, @javax.annotation.Nullable net.minecraft.world.item.Item other) {
        if (inClip(x, y, z)) io.github.rowena151.endoverhaul.block.ThresholdFrameBlock.putEye(level(), at(x, y, z), socket, other, 2);
    }

    /** Deterministic per-piece randomness, independent of chunk processing order. */
    protected double rand(int salt) {
        long h = seed ^ (salt * 0x9E3779B97F4A7C15L) ^ origin.asLong();
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        h ^= h >>> 31;
        return (h >>> 11) * 0x1.0p-53;
    }
}
