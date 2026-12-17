package io.github.rowena151.endoverhaul.chorus;

import io.github.rowena151.endoverhaul.bloom.GroveFloorBlock;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * A Grove Sprout of one chorus type (Rowen, 2026-12-16): roots only in Breath Moss and grows with bone meal, like a
 * sapling. A single sprout grows a chorus plant of its type; four of the same type in a 2x2 grow a pith tree of that
 * type, in one of its two shapes.
 */
public class GroveSproutBlock extends GroveFloorBlock implements BonemealableBlock {
    private final Supplier<ChorusType> type;

    public GroveSproutBlock(Properties p, VoxelShape shape, @Nullable TagKey<Block> soil, Supplier<ChorusType> type) {
        super(p, shape, soil);
        this.type = type;
    }

    public ChorusType type() {
        return type.get();
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        return true;
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource r, BlockPos pos, BlockState state) {
        return r.nextDouble() < EndOverhaulConfig.sproutBonemealChance();
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource r, BlockPos pos, BlockState state) {
        grow(level, pos, r);
    }

    /** The north-west corner of a 2x2 of this sprout that includes {@code pos}, or null. */
    public @Nullable BlockPos square(LevelReader level, BlockPos pos) {
        for (int dx = -1; dx <= 0; dx++)
            for (int dz = -1; dz <= 0; dz++) {
                BlockPos c = pos.offset(dx, 0, dz);
                if (level.getBlockState(c).is(this) && level.getBlockState(c.east()).is(this) && level.getBlockState(c.south()).is(this)
                        && level.getBlockState(c.south().east()).is(this)) return c;
            }
        return null;
    }

    /** Grows the sprout at {@code pos}: a pith tree from a 2x2, else a chorus plant. Returns whether it grew. Public for tests. */
    public boolean grow(ServerLevel level, BlockPos pos, RandomSource r) {
        BlockState self = level.getBlockState(pos);
        if (!self.is(this)) return false;
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockPos c = square(level, pos);
        if (c != null) {
            BlockPos[] four = {c, c.east(), c.south(), c.south().east()};
            for (BlockPos q : four) level.setBlock(q, air, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            ChorusTreeFeature.Shape shape = r.nextDouble() < EndOverhaulConfig.treeStalkShare() ? ChorusTreeFeature.Shape.FORK : ChorusTreeFeature.Shape.GREAT;
            // The trunk centres on the square's south-east sprout; a 2x2 of saplings is a 2x2 of trunk at the foot.
            if (ChorusTreeFeature.grow(level, c.south().east(), r, type(), shape, true)) {
                level.playSound(null, pos, SoundEvents.CHORUS_FLOWER_GROW, SoundSource.BLOCKS, 1.0F, 0.7F);
                return true;
            }
            for (BlockPos q : four) if (level.getBlockState(q).isAir()) level.setBlock(q, self, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            return false;
        }
        level.setBlock(pos, air, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        if (!ChorusGrowth.grow(level, pos, r, EndOverhaulConfig.sproutChorusSpread(), type())) {
            level.setBlock(pos, self, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            return false;
        }
        level.playSound(null, pos, SoundEvents.CHORUS_FLOWER_GROW, SoundSource.BLOCKS, 1.0F, 1.0F);
        return true;
    }
}
