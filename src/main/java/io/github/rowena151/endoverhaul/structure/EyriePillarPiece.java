package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.dragon.DragonArena;
import io.github.rowena151.endoverhaul.registry.ModDragon;
import io.github.rowena151.endoverhaul.registry.ModGround;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * One crystal pillar: an obsidian shaft veined with crying obsidian, rooted in the ground by fins on a plinth of void
 * slate, a corbelled collar under its bedrock top, an End Crystal on the top; the two shortest are caged. The origin is
 * the pillar's axis at the perch floor's height, so the top stands {@code height} over the perch floor, where the fight
 * and the resummon look for it.
 */
public class EyriePillarPiece extends BuildPiece {
    /** A base this low means the pillar's foot found no ground (it hangs; its sites are on land, so it should not). */
    public static final int UNGROUNDED = -64;
    private final int index, radius, height, base;
    private final boolean caged;

    public EyriePillarPiece(BlockPos origin, long seed, int index, DragonArena.Pillar p, int base) {
        super(ModDragon.EYRIE_PILLAR_PIECE.get(), origin, seed, box(origin, p.radius(), p.height(), base));
        this.index = index;
        this.radius = p.radius();
        this.height = p.height();
        this.caged = p.caged();
        this.base = base;
    }

    public EyriePillarPiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModDragon.EYRIE_PILLAR_PIECE.get(), tag);
        this.index = tag.getInt("index");
        this.radius = tag.getInt("radius");
        this.height = tag.getInt("height");
        this.caged = tag.getBoolean("caged");
        this.base = tag.getInt("base");
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super.addAdditionalSaveData(ctx, tag);
        tag.putInt("index", index);
        tag.putInt("radius", radius);
        tag.putInt("height", height);
        tag.putBoolean("caged", caged);
        tag.putInt("base", base);
    }

    private static BoundingBox box(BlockPos o, int radius, int height, int base) {
        int r = radius + 3;
        return new BoundingBox(o.getX() - r, o.getY() + base - 8, o.getZ() - r, o.getX() + r, o.getY() + height + 5, o.getZ() + r);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator gen, RandomSource random,
            BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        begin(level, box);
        shaft();
        set(0, height, 0, Blocks.BEDROCK.defaultBlockState());
        set(0, height + 1, 0, Blocks.FIRE.defaultBlockState());
        if (caged) cage();
        if (inClip(0, height + 1, 0)) {
            EndCrystal crystal = EntityType.END_CRYSTAL.create(level.getLevel());
            if (crystal != null) {
                BlockPos at = at(0, height + 1, 0);
                crystal.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0.0F, 0.0F);
                crystal.setShowBottom(true);
                level.addFreshEntity(crystal);
            }
        }
    }

    private void shaft() {
        int r = radius, h = height;
        BlockState obsidian = Blocks.OBSIDIAN.defaultBlockState(), crying = Blocks.CRYING_OBSIDIAN.defaultBlockState();
        boolean grounded = base > UNGROUNDED;
        int foot = base + 4;
        int vein = (int) (rand(7100 + index) * 4);
        for (int x = -r; x <= r; x++)
            for (int z = -r; z <= r; z++) {
                if (x * x + z * z > r * r + 1 || !inClip(x, 0, z)) continue;
                boolean rim = x * x + z * z > (r - 1) * (r - 1) + 1;
                // a vein runs up one face: crying obsidian in broken runs
                boolean onVein = rim && (vein == 0 ? x == r : vein == 1 ? x == -r : vein == 2 ? z == r : z == -r);
                for (int y = base; y < h; y++) {
                    boolean cry = onVein ? Math.floorMod(y * 7 + index, 11) < 4 : rim && rand(7200 + index * 977 + x * 131 + z * 17 + y * 3) < .04;
                    set(x, y, z, cry ? crying : obsidian);
                }
            }
        BlockState slateBricks = ModGround.VOID_SLATE_BRICKS.get().defaultBlockState();
        BlockState polished = ModGround.POLISHED_VOID_SLATE.get().defaultBlockState();
        // The collar: void slate brick corbels under a polished ring two blocks below the top.
        for (int x = -r - 1; x <= r + 1; x++)
            for (int z = -r - 1; z <= r + 1; z++) {
                int d2 = x * x + z * z;
                if (d2 <= r * r + 1 || d2 > (r + 1) * (r + 1) + 1) continue;
                set(x, h - 2, z, polished);
                set(x, h - 3, z, ModGround.VOID_SLATE_BRICK_STAIRS.get().defaultBlockState()
                        .setValue(StairBlock.FACING, inwardOf(x, z)).setValue(StairBlock.HALF, Half.TOP));
            }
        if (!grounded) return;
        // The roots: four fins stepping out from the shaft (one per pillar may be broken off), on a plinth of void slate.
        int finTop = foot + Math.max(3, (h - foot) / 5);
        int broken = rand(7400 + index) < .5 ? (int) (rand(7410 + index) * 4) : -1;
        int d = 0;
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            boolean stub = d++ == broken;
            for (int k = 1; k <= 2; k++) {
                int x = dir.getStepX() * (r + k), z = dir.getStepZ() * (r + k);
                if (!inClip(x, 0, z)) continue;
                BlockPos g = surface(x, foot + 3, z);
                // no fin over a drop: only where the ground is near the pillar's foot
                if (g == null || g.getY() - origin.getY() < foot - 5) continue;
                int top = stub ? foot + 1 : k == 1 ? finTop : foot + 2;
                int from = Math.min(foot, g.getY() - origin.getY() + 1);
                fill(x, from, z, x, top, z, obsidian);
                if (!stub) set(x, top + 1, z, ModGround.POLISHED_VOID_SLATE_STAIRS.get().defaultBlockState().setValue(StairBlock.FACING, dir.getOpposite()));
            }
        }
        for (int x = -r - 2; x <= r + 2; x++)
            for (int z = -r - 2; z <= r + 2; z++) {
                int d2 = x * x + z * z;
                if (d2 <= r * r + 1 || d2 > (r + 2) * (r + 2) + 1 || !inClip(x, 0, z)) continue;
                BlockPos g = surface(x, foot + 3, z);
                if (g == null) continue;
                int y = g.getY() - origin.getY();
                if (y < foot - 4 || y > foot + 2) continue;
                if (!level().getBlockState(g.above()).isAir()) continue;
                boolean outer = d2 > (r + 1) * (r + 1) + 1;
                if (outer && rand(7500 + x * 31 + z) < .35) continue; // a ragged plinth, not a ring
                set(x, y + 1, z, outer
                        ? ModGround.VOID_SLATE_BRICK_STAIRS.get().defaultBlockState().setValue(StairBlock.FACING, inwardOf(x, z))
                        : rand(7300 + x * 31 + z) < .3 ? polished : slateBricks);
            }
    }

    private void cage() {
        for (int x = -2; x <= 2; x++)
            for (int z = -2; z <= 2; z++)
                for (int y = 0; y <= 3; y++) {
                    boolean side = Math.abs(x) == 2 || Math.abs(z) == 2;
                    if (y == 3 || side) {
                        BlockState bars = Blocks.IRON_BARS.defaultBlockState()
                                .setValue(IronBarsBlock.NORTH, z != -2 || y == 3).setValue(IronBarsBlock.SOUTH, z != 2 || y == 3)
                                .setValue(IronBarsBlock.WEST, x != -2 || y == 3).setValue(IronBarsBlock.EAST, x != 2 || y == 3);
                        set(x, height + y, z, bars);
                    }
                }
    }

    /** The horizontal side facing the axis from (x, z). */
    private static Direction inwardOf(int x, int z) {
        return Math.abs(x) >= Math.abs(z) ? (x > 0 ? Direction.WEST : Direction.EAST) : (z > 0 ? Direction.NORTH : Direction.SOUTH);
    }

    /** The surface block of column (x, z) at or below dy, scanning down through air; null if none within reach. */
    private BlockPos surface(int x, int dy, int z) {
        BlockPos.MutableBlockPos p = at(x, dy, z).mutable();
        for (int k = 0; k < 48 && level().getBlockState(p).isAir(); k++) p.move(0, -1, 0);
        return level().getBlockState(p).isAir() ? null : p.immutable();
    }
}
