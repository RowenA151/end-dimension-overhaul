package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.block.LatticePortalBlock;
import io.github.rowena151.endoverhaul.registry.ModLattice;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * A Lattice Gate island: a tapered end stone disc, an end stone brick court, and a crying obsidian frame holding a
 * 2×3 portal (origin = the portal's lower-left block on the floor's level; the floor is one below). Ochre froglights
 * crown the frame: gates are amber in the sky.
 */
public class LatticeGatePiece extends BuildPiece {
    private static final int R = 9;
    /** With a First village: its well stands this far along the portal's plane from the portal, on an island of radius {@link #RV}. */
    public static final int VILLAGE_OFFSET = 17, RV = 18;
    private final boolean spansX;
    /** Whether a First village shares the island (the village itself is its own piece). */
    private final boolean village;

    public LatticeGatePiece(BlockPos portal, long seed, boolean spansX, boolean village) {
        super(ModLattice.GATE_PIECE.get(), portal, seed, box(portal, spansX, village));
        this.spansX = spansX;
        this.village = village;
    }

    private static BoundingBox box(BlockPos portal, boolean spansX, boolean village) {
        int aMax = village ? VILLAGE_OFFSET + RV + 1 : R + 1, cR = village ? RV + 1 : R + 1;
        return spansX ? new BoundingBox(portal.getX() - R, portal.getY() - 10, portal.getZ() - cR, portal.getX() + aMax, portal.getY() + 6, portal.getZ() + cR)
                : new BoundingBox(portal.getX() - cR, portal.getY() - 10, portal.getZ() - R, portal.getX() + cR, portal.getY() + 6, portal.getZ() + aMax);
    }

    /** The well of the gate's village: along the portal's plane, its surface level with the gate's floor. */
    public static BlockPos villageCentre(BlockPos portal, boolean spansX) {
        return spansX ? portal.offset(VILLAGE_OFFSET, -1, 0) : portal.offset(0, -1, VILLAGE_OFFSET);
    }

    public LatticeGatePiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModLattice.GATE_PIECE.get(), tag);
        this.spansX = tag.getBoolean("spansX");
        this.village = tag.getBoolean("village");
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super.addAdditionalSaveData(ctx, tag);
        tag.putBoolean("spansX", spansX);
        tag.putBoolean("village", village);
    }

    /** Offset along the portal's plane (a) and across it (c) to piece-relative x, z. */
    private int[] xz(int a, int c) {
        return spansX ? new int[] {a, c} : new int[] {c, a};
    }

    private void put(int a, int y, int c, BlockState s) {
        int[] p = xz(a, c);
        set(p[0], y, p[1], s);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator gen, RandomSource random,
            BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        begin(level, box);
        // The island, centred on the portal's middle (0.5 along the plane).
        for (int dx = -R; dx <= R + 1; dx++)
            for (int dz = -R; dz <= R + 1; dz++) {
                double r = Math.hypot(dx - 0.5, dz - 0.5);
                if (r > R) continue;
                int depth = Math.min(8, 1 + (int) Math.round(6 * (1 - r / R) + rand(dx * 41 + dz) * 1.5));
                fill(dx, -1 - depth, dz, dx, -2, dz, Blocks.END_STONE.defaultBlockState());
                // The court: end stone bricks ringed with purpur, worn smooth here and there where the First wait.
                set(dx, -1, dz, r > 4.5 ? Blocks.END_STONE.defaultBlockState() : r > 3.5 ? Blocks.PURPUR_BLOCK.defaultBlockState()
                        : rand(dx * 37 + dz * 11 + 900) < 0.2 ? io.github.rowena151.endoverhaul.registry.ModLith.WORN_END_STONE.get().defaultBlockState()
                        : Blocks.END_STONE_BRICKS.defaultBlockState());
                fill(dx, 0, dz, dx, 5, dz, Blocks.AIR.defaultBlockState());
            }
        // The village's ground: a wider disc along the plane, joined to the gate's, its top an end stone floor at the same level.
        if (village)
            for (int a = VILLAGE_OFFSET - RV; a <= VILLAGE_OFFSET + RV; a++)
                for (int c = -RV; c <= RV; c++) {
                    double r = Math.hypot(a - VILLAGE_OFFSET, c);
                    if (r > RV) continue;
                    int[] p = xz(a, c);
                    if (Math.hypot(p[0] - 0.5, p[1] - 0.5) <= R) continue; // the gate's own disc
                    int depth = Math.min(9, 1 + (int) Math.round(8 * (1 - r / RV) + rand(a * 43 + c * 7 + 5000) * 1.5));
                    fill(p[0], -1 - depth, p[1], p[0], -1, p[1], Blocks.END_STONE.defaultBlockState());
                    fill(p[0], 0, p[1], p[0], 5, p[1], Blocks.AIR.defaultBlockState());
                }
        BlockState frame = Blocks.CRYING_OBSIDIAN.defaultBlockState();
        for (int a = -1; a <= 2; a++) {
            put(a, -1, 0, frame);
            put(a, 3, 0, frame);
        }
        for (int y = 0; y <= 2; y++) {
            put(-1, y, 0, frame);
            put(2, y, 0, frame);
        }
        put(-1, 4, 0, Blocks.OCHRE_FROGLIGHT.defaultBlockState());
        put(2, 4, 0, Blocks.OCHRE_FROGLIGHT.defaultBlockState());
        BlockState portal = ModLattice.LATTICE_PORTAL.get().defaultBlockState()
                .setValue(LatticePortalBlock.AXIS, spansX ? Direction.Axis.X : Direction.Axis.Z);
        for (int a = 0; a <= 1; a++)
            for (int y = 0; y <= 2; y++) put(a, y, 0, portal);
        // A First camp: the First come to the gates (Rowen: Lattice Gates by their villages and camps). Two standing
        // stones either side of the way through, and sculk where they wait.
        BlockState vein = Blocks.SCULK_VEIN.defaultBlockState().setValue(net.minecraft.world.level.block.MultifaceBlock.getFaceProperty(Direction.DOWN), true);
        for (int i = 0; i < 14; i++) {
            double ang = rand(100 + i) * Math.PI * 2, d = 2.5 + rand(200 + i) * 5;
            int a = (int) Math.round(0.5 + Math.cos(ang) * d), c = (int) Math.round(0.5 + Math.sin(ang) * d);
            if (a >= -1 && a <= 2 && Math.abs(c) <= 4) continue; // never on the frame or the way through (arrivals stand at c 3)
            int[] p = xz(a, c);
            if (Math.hypot(p[0] - 0.5, p[1] - 0.5) > R - 1) continue;
            if (rand(300 + i) < 0.3) put(a, -1, c, Blocks.SCULK.defaultBlockState());
            else put(a, 0, c, vein);
        }
        for (int side = -1; side <= 1; side += 2) {
            int h = 2 + (int) (rand(60 + side) * 2);
            for (int y = 0; y < h; y++) put(side < 0 ? -2 : 3, y, side * 6, (y == h - 1 && rand(70 + side) < 0.5 ? Blocks.CRYING_OBSIDIAN : Blocks.OBSIDIAN).defaultBlockState());
            put(side < 0 ? -2 : 3, h, side * 6, Blocks.END_ROD.defaultBlockState()); // a light on each stone, to find the camp by
        }
    }
}
