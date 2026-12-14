package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.registry.ModFirst;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * A campsite, not a settlement: a 3×3 Void Well around its Heart in an end stone brick rim, three or four leaning
 * obsidian stones, and sculk grown where the First have stood.
 */
public class FirstVillagePiece extends BuildPiece {
    public static final int R = 9;

    public FirstVillagePiece(BlockPos center, long seed) {
        super(ModFirst.VILLAGE_PIECE.get(), center, seed,
                new BoundingBox(center.getX() - R, center.getY() - 8, center.getZ() - R, center.getX() + R, center.getY() + 8, center.getZ() + R));
    }

    public FirstVillagePiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModFirst.VILLAGE_PIECE.get(), tag);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator gen, RandomSource random,
            BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        begin(level, box);
        // The well: rim, surface, heart, and a floor under it.
        fill(-2, -2, -2, 2, -1, 2, Blocks.END_STONE.defaultBlockState());
        fill(-1, -1, -1, 1, -1, 1, Blocks.OBSIDIAN.defaultBlockState());
        fill(-2, 0, -2, 2, 0, 2, Blocks.END_STONE_BRICKS.defaultBlockState());
        fill(-1, 0, -1, 1, 0, 1, ModFirst.VOID_WELL.get().defaultBlockState());
        fill(-2, 1, -2, 2, 4, 2, Blocks.AIR.defaultBlockState());
        BlockPos heart = at(0, 0, 0);
        if (inClip(0, 0, 0)) {
            level.getChunk(heart).removeBlockEntity(heart); // a proto chunk keeps a stale block entity otherwise
            set(0, 0, 0, ModFirst.WELL_HEART.get().defaultBlockState());
        }
        // Standing stones.
        int stones = 3 + (int) (rand(1) * 2);
        for (int i = 0; i < stones; i++) {
            double a = (i + rand(10 + i) * 0.6) * Math.PI * 2 / stones;
            int r = 6 + (int) (rand(20 + i) * 2);
            int sx = (int) Math.round(Math.cos(a) * r), sz = (int) Math.round(Math.sin(a) * r);
            int top = surface(sx, sz);
            if (top < -100) continue;
            int h = 2 + (int) (rand(30 + i) * 2);
            for (int y = 0; y < h; y++) set(sx, top + 1 + y, sz, (y == h - 1 && rand(40 + i) < 0.5 ? Blocks.CRYING_OBSIDIAN : Blocks.OBSIDIAN).defaultBlockState());
        }
        // Sculk where the First have stood.
        for (int i = 0; i < 18; i++) {
            double a = rand(100 + i) * Math.PI * 2, d = 3 + rand(200 + i) * 5;
            int sx = (int) Math.round(Math.cos(a) * d), sz = (int) Math.round(Math.sin(a) * d);
            int top = surface(sx, sz);
            if (top < -100) continue;
            if (rand(300 + i) < 0.4) set(sx, top, sz, Blocks.SCULK.defaultBlockState());
            else set(sx, top + 1, sz, Blocks.SCULK_VEIN.defaultBlockState().setValue(MultifaceBlock.getFaceProperty(Direction.DOWN), true));
        }
        // Sometimes an End Respawn Anchor, uncharged, at the way in: between the first two stones.
        if (rand(500) < io.github.rowena151.endoverhaul.config.EndOverhaulConfig.anchorVillageChance()) {
            double a = (rand(10) * 0.6 + 1 + rand(11) * 0.6) / 2 * Math.PI * 2 / stones;
            int ax = (int) Math.round(Math.cos(a) * 6), az = (int) Math.round(Math.sin(a) * 6);
            int top = surface(ax, az);
            if (top > -100) set(ax, top + 1, az, ModFirst.END_RESPAWN_ANCHOR.get().defaultBlockState());
        }
    }

    /** Relative y of the ground at relative (x, z) if it is in this chunk and near the well's level, else -1 sentinel (negative). */
    private int surface(int x, int z) {
        BlockPos p = at(x, 0, z);
        if (!inClip(x, 0, z)) return -1000;
        int y = level().getHeight(Heightmap.Types.OCEAN_FLOOR, p.getX(), p.getZ()) - 1 - origin.getY();
        return Math.abs(y) <= 4 && level().getBlockState(at(x, y, z)).is(Blocks.END_STONE) ? y : -1000;
    }
}
