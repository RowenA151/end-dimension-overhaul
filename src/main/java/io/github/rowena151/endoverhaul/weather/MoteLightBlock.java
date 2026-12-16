package io.github.rowena151.endoverhaul.weather;

import io.github.rowena151.endoverhaul.registry.ModMotes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Bottled Void Mote set down on a block: the caught mote is a small, steady light. Breaking it gives the bottled
 * mote back (its loot table), so it can still be let go or burned in an End Respawn Anchor.
 */
public class MoteLightBlock extends Block {
    private static final VoxelShape SHAPE = Block.box(5, 0, 5, 11, 10, 11);

    public MoteLightBlock(Properties p) {
        super(p);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return canSupportCenter(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction dir, BlockState other, LevelAccessor level, BlockPos pos, BlockPos otherPos) {
        return dir == Direction.DOWN && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState() : super.updateShape(state, dir, other, level, pos, otherPos);
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return new ItemStack(ModMotes.BOTTLED_VOID_MOTE.get());
    }

    /** Now and then a glint rises from the bottle. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
        if (r.nextInt(6) != 0) return;
        level.addParticle(io.github.rowena151.endoverhaul.registry.ModWeather.SWARM_MOTE.get(), pos.getX() + 0.5 + (r.nextDouble() - 0.5) * 0.2,
                pos.getY() + 0.55, pos.getZ() + 0.5 + (r.nextDouble() - 0.5) * 0.2, 0, 0.01, 0);
    }
}
