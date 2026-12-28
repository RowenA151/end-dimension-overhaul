package io.github.rowena151.endoverhaul.gravity;

import io.github.rowena151.endoverhaul.fx.Motes;
import io.github.rowena151.endoverhaul.block.TooltipBlock;
import io.github.rowena151.endoverhaul.config.GravityConfig;
import io.github.rowena151.endoverhaul.registry.ModGravity;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * An Upfall Cluster: pearl-white crystal with a lilac core. It holds a flip field that runs the way it points (see
 * {@link Upfall}); mined it gives Upfall Shards (Silk Touch keeps it, and a placed one holds a small home field). In a
 * working field it slowly grows fresh shards, which glow and can be picked by hand, so shards are renewable, and pearl veins
 * into the End Stone round its foot, which carry the field further ({@link UpfallVeins}).
 */
public class UpfallClusterBlock extends TooltipBlock {
    public static final DirectionProperty FACING = DirectionalBlock.FACING;
    /** Grown in the world (set only by world gen): a bigger field, and only in the End. */
    public static final BooleanProperty NATURAL = BooleanProperty.create("natural");
    /** Fresh shards have grown on it. */
    public static final BooleanProperty RIPE = BooleanProperty.create("ripe");
    /** The longest beam, in {@link #SPAN_STEP}s: 72 blocks, up the tallest crystal tower on the lowest ground. */
    public static final int SPAN_MAX = 18;
    /** A narrow beam set by world gen beside something to climb: its length in {@link #SPAN_STEP}s of blocks (0: the usual field). */
    public static final IntegerProperty SPAN = IntegerProperty.create("span", 0, UpfallClusterBlock.SPAN_MAX);
    public static final int SPAN_STEP = 4;
    /** The thin beam in an End City tower's shaft: it doesn't flip whoever is in it but sets them down at each floor ({@link Shaft}). */
    public static final BooleanProperty SHAFT = BooleanProperty.create("shaft");
    private static final Map<Direction, VoxelShape> SHAPES = Map.of(
            Direction.UP, box(3, 0, 3, 13, 13, 13),
            Direction.DOWN, box(3, 3, 3, 13, 16, 13),
            Direction.NORTH, box(3, 3, 3, 13, 13, 16),
            Direction.SOUTH, box(3, 3, 0, 13, 13, 13),
            Direction.WEST, box(3, 3, 3, 16, 13, 13),
            Direction.EAST, box(0, 3, 3, 13, 13, 13));

    public UpfallClusterBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.DOWN).setValue(NATURAL, false).setValue(RIPE, false).setValue(SPAN, 0).setValue(SHAFT, false));
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation turn) {
        return state.setValue(FACING, turn.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING, NATURAL, RIPE, SPAN, SHAFT);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPES.get(state.getValue(FACING));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        BlockState s = defaultBlockState().setValue(FACING, ctx.getClickedFace());
        return canSurvive(s, ctx.getLevel(), ctx.getClickedPos()) ? s : null;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction on = state.getValue(FACING).getOpposite();
        return level.getBlockState(pos.relative(on)).isFaceSturdy(level, pos.relative(on), state.getValue(FACING));
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction dir, BlockState other, LevelAccessor level, BlockPos pos, BlockPos otherPos) {
        return dir == state.getValue(FACING).getOpposite() && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, dir, other, level, pos, otherPos);
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return !state.getValue(RIPE) || state.getValue(SPAN) == 0;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getValue(RIPE) && random.nextDouble() < GravityConfig.ripenChance() && Upfall.holdsField(level, pos, state))
            level.setBlock(pos, state.setValue(RIPE, true), 3);
        if (state.getValue(SPAN) == 0 && random.nextDouble() < GravityConfig.veinSpreadChance() && Upfall.holdsField(level, pos, state))
            UpfallVeins.spread(level, pos, state.getValue(FACING), random);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!state.getValue(RIPE)) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        int n = GravityConfig.harvestMin() + level.random.nextInt(GravityConfig.harvestMax() - GravityConfig.harvestMin() + 1);
        if (n > 0) popResource(level, pos, new ItemStack(ModGravity.UPFALL_SHARD.get(), n));
        level.setBlock(pos, state.setValue(RIPE, false), 3);
        level.playSound(null, pos, ModSounds.GRAVITY_CRYSTAL.getBreakSound(), SoundSource.BLOCKS, 0.8F, 1.0F);
        return InteractionResult.CONSUME;
    }

    @Override
    protected void spawnAfterBreak(BlockState state, ServerLevel level, BlockPos pos, ItemStack tool, boolean dropXp) {
        super.spawnAfterBreak(state, level, pos, tool, dropXp);
        dropShards(level, pos, tool);
    }

    /** Without Silk Touch, a mined Upfall block gives {@code shardDropMin}-{@code shardDropMax} shards, one more per Fortune level. */
    public static void dropShards(ServerLevel level, BlockPos pos, ItemStack tool) {
        var enchants = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        if (EnchantmentHelper.getItemEnchantmentLevel(enchants.getOrThrow(Enchantments.SILK_TOUCH), tool) > 0) return;
        int fortune = EnchantmentHelper.getItemEnchantmentLevel(enchants.getOrThrow(Enchantments.FORTUNE), tool);
        int n = GravityConfig.shardDropMin() + level.random.nextInt(GravityConfig.shardDropMax() - GravityConfig.shardDropMin() + 1) + fortune;
        if (n > 0) popResource(level, pos, new ItemStack(ModGravity.UPFALL_SHARD.get(), n));
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        super.onPlace(state, level, pos, old, moving);
        if (!level.isClientSide && old != state) Upfall.changed();
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moving) {
        if (!now.is(this) && level instanceof ServerLevel sl) Upfall.broken(sl, pos, state);
        super.onRemove(state, level, pos, now, moving);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!Upfall.holdsField(level, pos, state)) return;
        // Motes rise all through the field, so its column shows: how wide it is, and which way it runs.
        double[] sz = Upfall.size(level, pos, state);
        Direction way = state.getValue(FACING);
        boolean pushes = Push.pushes(state);
        for (int i = 0; i < GravityConfig.fieldMotes(); i++) {
            double along = random.nextDouble() * Math.min(sz[1], pushes ? 40 : 24), a = random.nextDouble() * 2 * Math.PI, r = sz[0] * Math.sqrt(random.nextDouble());
            double u = Math.cos(a) * r, v = Math.sin(a) * r;
            Direction.Axis ax = way.getAxis();
            double x = pos.getX() + 0.5 + way.getStepX() * along + (ax == Direction.Axis.X ? 0 : u);
            double y = pos.getY() + 0.5 + way.getStepY() * along + (ax == Direction.Axis.X ? u : ax == Direction.Axis.Z ? v : 0);
            double z = pos.getZ() + 0.5 + way.getStepZ() * along + (ax == Direction.Axis.Z ? 0 : v);
            if (Motes.room(level, x, y, z)) {
                double drift = 0.05 + random.nextDouble() * 0.05;
                if (pushes) level.addParticle(ParticleTypes.END_ROD, x, y, z, way.getStepX() * drift * 4, way.getStepY() * drift * 2, way.getStepZ() * drift * 4);
                else level.addParticle(ParticleTypes.END_ROD, x, y, z, 0.0, drift, 0.0);
            }
        }
    }
}
