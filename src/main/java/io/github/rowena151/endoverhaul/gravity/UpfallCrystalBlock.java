package io.github.rowena151.endoverhaul.gravity;

import io.github.rowena151.endoverhaul.block.TooltipBlock;
import io.github.rowena151.endoverhaul.config.GravityConfig;
import io.github.rowena151.endoverhaul.fx.Motes;
import java.util.Collection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Upfall Crystal: the pearl prisms of an Upfall Chandelier. It takes most of the weight off everyone near it, wherever it
 * stands ({@link Lightness}); the flip belongs to the clusters at its tips. Stood on end or hung it is one crystal, whoever
 * built it ({@link Part}, read off the blocks round it). Mined, it gives Upfall Shards (Silk Touch keeps the block).
 */
public class UpfallCrystalBlock extends TooltipBlock {
    /** Which part of a crystal a block is. */
    public enum Part implements StringRepresentable {
        /** Set in among other blocks: crystal in the mass. */
        ROUGH,
        /** The end that grows out of a floor, or out of a ceiling, with small ones round it. */
        FOOT, HEAD,
        SHAFT,
        /** The free end, up or down. */
        TIP, DROP,
        /** An end with something on it, such as a cluster or a vine: broken off, uneven. */
        BROKEN, BROKEN_DOWN,
        /** A crystal of one block, on a floor or under a ceiling. */
        STUB, STUB_DOWN;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }

        /** The part with crystal over ({@code up}) or under it ({@code down}), {@code over} and {@code under} it where there is none, and {@code beside} it something whole. */
        public static Part of(boolean up, boolean down, End over, End under, boolean beside) {
            if (up && down) return SHAFT;
            if (down) return over == End.ROCK ? HEAD : over == End.THING ? BROKEN : TIP;
            if (up) return under == End.ROCK ? FOOT : under == End.THING ? BROKEN_DOWN : DROP;
            if (beside || over == End.ROCK == (under == End.ROCK)) return ROUGH;
            return under == End.ROCK ? STUB : STUB_DOWN;
        }
    }

    /** What lies past a crystal's end: a whole block, open air, or something small. */
    public enum End { ROCK, AIR, THING }

    public static final EnumProperty<Part> PART = EnumProperty.create("part", Part.class);
    private static final VoxelShape SHAFT = box(1, 0, 1, 15, 16, 15),
            POINT = Shapes.or(box(1, 0, 1, 15, 4, 15), box(3, 4, 3, 13, 9, 13), box(5, 9, 5, 11, 15, 11)),
            POINT_DOWN = Shapes.or(box(1, 12, 1, 15, 16, 15), box(3, 7, 3, 13, 12, 13), box(5, 1, 5, 11, 7, 11));

    public UpfallCrystalBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(PART, Part.ROUGH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(PART);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return switch (state.getValue(PART)) {
            case ROUGH -> Shapes.block();
            case TIP, STUB -> POINT;
            case DROP, STUB_DOWN -> POINT_DOWN;
            default -> SHAFT;
        };
    }

    /** What stands on a crystal or grows from its sides holds as on a whole block. */
    @Override
    protected VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
        return Shapes.block();
    }

    @Override
    protected VoxelShape getVisualShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return Shapes.empty(); // one sees into it: the camera behind a player isn't pushed in by it
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return state.getValue(PART) != Part.ROUGH;
    }

    /** Two rough ones side by side hide the faces between them. */
    @Override
    protected boolean skipRendering(BlockState state, BlockState by, Direction side) {
        return state.getValue(PART) == Part.ROUGH && by.is(this) && by.getValue(PART) == Part.ROUGH;
    }

    private End end(BlockGetter level, BlockPos at, Direction side) {
        BlockState s = level.getBlockState(at);
        return s.isAir() || !s.getFluidState().isEmpty() && s.getCollisionShape(level, at).isEmpty() ? End.AIR : s.isFaceSturdy(level, at, side) ? End.ROCK : End.THING;
    }

    /** The state a crystal at {@code pos} should have among its neighbours. */
    public BlockState fit(BlockGetter level, BlockPos pos) {
        boolean up = level.getBlockState(pos.above()).is(this), down = level.getBlockState(pos.below()).is(this), beside = false;
        if (!up && !down) for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos at = pos.relative(d);
            BlockState s = level.getBlockState(at);
            // another that stands on end is a neighbour, not a floor
            beside |= s.is(this) ? !level.getBlockState(at.above()).is(this) && !level.getBlockState(at.below()).is(this) : s.isFaceSturdy(level, at, d.getOpposite());
        }
        Part p = Part.of(up, down, up ? End.AIR : end(level, pos.above(), Direction.DOWN), down ? End.AIR : end(level, pos.below(), Direction.UP), beside);
        return defaultBlockState().setValue(PART, p);
    }

    /** World gen tells no neighbours: once all the crystal of a feature or room stands, gives each block its part. */
    public static void fit(LevelAccessor level, Collection<BlockPos> crystal) {
        for (BlockPos p : crystal) {
            BlockState was = level.getBlockState(p);
            if (!(was.getBlock() instanceof UpfallCrystalBlock b)) continue;
            BlockState is = b.fit(level, p);
            if (is != was) level.setBlock(p, is, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return fit(ctx.getLevel(), ctx.getClickedPos());
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction dir, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos at) {
        return fit(level, pos);
    }

    @Override
    protected void spawnAfterBreak(BlockState state, ServerLevel level, BlockPos pos, ItemStack tool, boolean dropXp) {
        super.spawnAfterBreak(state, level, pos, tool, dropXp);
        UpfallClusterBlock.dropShards(level, pos, tool);
    }

    /** Motes drift up off it and through the air it lightens. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextDouble() >= GravityConfig.lightMotes()) return;
        double reach = 1 + random.nextDouble() * (GravityConfig.lightReach() - 1), a = random.nextDouble() * 2 * Math.PI;
        double x = pos.getX() + 0.5 + Math.cos(a) * reach, y = pos.getY() + random.nextDouble() * 1.5, z = pos.getZ() + 0.5 + Math.sin(a) * reach;
        if (Motes.room(level, x, y, z)) level.addParticle(ParticleTypes.END_ROD, x, y, z, 0, 0.02 + random.nextDouble() * 0.03, 0);
    }
}
