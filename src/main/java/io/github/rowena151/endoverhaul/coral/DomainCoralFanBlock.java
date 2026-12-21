package io.github.rowena151.endoverhaul.coral;

import io.github.rowena151.endoverhaul.block.TooltipBlock;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Domain Coral fan on the floor (ecosystem v2): lives and bleaches exactly as the {@code domain_coral} plant does.
 * Living fans glow faintly; shears take them, and one crafts into Coral Dust. A bleached fan crafts into Bone Meal.
 * {@code counterpart} is the same fan in the other state (living to bleached and back).
 */
public class DomainCoralFanBlock extends TooltipBlock {
    private static final VoxelShape SHAPE = Block.box(2, 0, 2, 14, 4, 14);
    private final boolean living;
    private final Supplier<? extends Block> counterpart;

    public DomainCoralFanBlock(boolean living, Supplier<? extends Block> counterpart, Properties p) {
        super(p);
        this.living = living;
        this.counterpart = counterpart;
    }

    public boolean living() {
        return living;
    }

    /** The same fan in the other state (living to bleached and back). */
    public Block counterpart() {
        return counterpart.get();
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return DomainCoralBlock.ground(level.getBlockState(pos.below()));
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction dir, BlockState other, LevelAccessor level, BlockPos pos, BlockPos otherPos) {
        return dir == Direction.DOWN && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState() : super.updateShape(state, dir, other, level, pos, otherPos);
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return true;
    }

    /** Coral Dust wakes a bleached fan where living coral could live (as on the coral plant). */
    @Override
    protected net.minecraft.world.ItemInteractionResult useItemOn(net.minecraft.world.item.ItemStack held, BlockState state, net.minecraft.world.level.Level level,
            BlockPos pos, net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand, net.minecraft.world.phys.BlockHitResult hit) {
        if (living || !held.is(io.github.rowena151.endoverhaul.registry.ModCoral.CORAL_DUST.get()))
            return net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        return DomainCoralBlock.wake(held, level, pos, player, counterpart.get().withPropertiesOf(state));
    }

    /** As the coral plant: living fans bleach when nothing feeds them (on the domain's timetable); bleached ones wake when fed. */
    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource r) {
        boolean fed = DomainCoralBlock.fed(level, pos);
        if (living ? !fed && DomainCoralBlock.bleachDue(level, pos) : fed && r.nextDouble() < EndOverhaulConfig.coralRegrowChance())
            level.setBlock(pos, counterpart.get().withPropertiesOf(state), Block.UPDATE_ALL);
    }
}
