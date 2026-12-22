package io.github.rowena151.endoverhaul.chorus;

import io.github.rowena151.endoverhaul.config.GrowthConfig;
import io.github.rowena151.endoverhaul.registry.ModGrowth;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.Fluids;

/**
 * Chorus Fronds: the flat crowns of the pith trees (Rowen picked the Parasol shape, 2026-12-22). They carry the tree's
 * chorus type, which turns with the grove like any chorus ({@link GroveWither}); some are in bloom and drop that
 * type's fruit. Leaves for every rule that asks (heightmaps, hoes, shears), except that they never decay, like the
 * Nether's giant fungi.
 */
public class ChorusFrondsBlock extends LeavesBlock {
    public static final MapCodec<ChorusFrondsBlock> CODEC = simpleCodec(ChorusFrondsBlock::new);
    public static final EnumProperty<ChorusType> TYPE = EnumProperty.create("chorus", ChorusType.class);
    public static final BooleanProperty BLOOM = BooleanProperty.create("bloom");

    public ChorusFrondsBlock(Properties p) {
        super(p);
        registerDefaultState(defaultBlockState().setValue(PERSISTENT, true).setValue(TYPE, ChorusType.PLAIN).setValue(BLOOM, false));
    }

    @Override
    public MapCodec<? extends ChorusFrondsBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        super.createBlockStateDefinition(b);
        b.add(TYPE, BLOOM);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(WATERLOGGED, ctx.getLevel().getFluidState(ctx.getClickedPos()).is(Fluids.WATER));
    }

    @Override
    protected boolean isRandomlyTicking(BlockState s) {
        return false;
    }

    /** No distance to keep: fronds never decay. */
    @Override
    protected void tick(BlockState s, ServerLevel level, BlockPos pos, RandomSource r) {}

    @Override
    protected BlockState updateShape(BlockState s, Direction d, BlockState other, LevelAccessor level, BlockPos pos, BlockPos otherPos) {
        if (s.getValue(WATERLOGGED)) level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        return s;
    }

    /** Blossom falls from the crowns, thickest off fronds in bloom; a withered crown sheds all over. */
    @Override
    public void animateTick(BlockState s, net.minecraft.world.level.Level level, BlockPos pos, RandomSource r) {
        super.animateTick(s, level, pos, r);
        ChorusType type = s.getValue(TYPE);
        double chance = type == ChorusType.UNSTABLE ? GrowthConfig.petalWithered() : s.getValue(BLOOM) ? GrowthConfig.petalBloom() : GrowthConfig.petalPlain();
        if (r.nextDouble() >= chance || !level.getBlockState(pos.below()).isAir()) return;
        level.addParticle(ModGrowth.petal(petal(type)), pos.getX() + r.nextDouble(), pos.getY() - 0.05, pos.getZ() + r.nextDouble(), 0, 0, 0);
    }

    /** The colour of a crown's petals, from its fronds' texture. */
    private static int petal(ChorusType type) {
        return switch (type) {
            case PLAIN -> 0xE2B4EC;
            case UNSTABLE -> 0xE0449A;
            default -> 0xC4D2EE;
        };
    }
}
