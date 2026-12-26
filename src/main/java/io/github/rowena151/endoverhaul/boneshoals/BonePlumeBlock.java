package io.github.rowena151.endoverhaul.boneshoals;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.BoneShoalsConfig;
import io.github.rowena151.endoverhaul.registry.ModBoneShoals;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.context.BlockPlaceContext;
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
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * A Bone Plume: a worm that lives in old bone and holds a feathered, glowing crown out of it, like the tube worms on a whale's
 * bones. It draws in when a player comes near (a sneaking one gets much closer) or anything brushes it, and comes out again when they have gone. A
 * comparator reads it: 15 out, 0 drawn in.
 */
public class BonePlumeBlock extends DirectionalBlock {
    public static final MapCodec<BonePlumeBlock> CODEC = simpleCodec(BonePlumeBlock::new);
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    public static final TagKey<Block> GROWS_ON = TagKey.create(Registries.BLOCK, EndOverhaul.id("bone_plume_grows_on"));
    /** Ticks between looks round each player. */
    private static final int WATCH = 4;
    private static final Map<Direction, VoxelShape> OUT = shapes(5, 13), IN = shapes(6, 4);

    public BonePlumeBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP).setValue(OPEN, true));
    }

    /** A box as tall as {@code high} pixels out of the face it grows on, {@code in} pixels in from its sides. */
    private static Map<Direction, VoxelShape> shapes(int in, int high) {
        Map<Direction, VoxelShape> m = new EnumMap<>(Direction.class);
        int o = 16 - in, h = 16 - high;
        m.put(Direction.UP, Block.box(in, 0, in, o, high, o));
        m.put(Direction.DOWN, Block.box(in, h, in, o, 16, o));
        m.put(Direction.SOUTH, Block.box(in, in, 0, o, o, high));
        m.put(Direction.NORTH, Block.box(in, in, h, o, o, 16));
        m.put(Direction.EAST, Block.box(0, in, in, high, o, o));
        m.put(Direction.WEST, Block.box(h, in, in, 16, o, o));
        return m;
    }

    @Override
    protected MapCodec<? extends DirectionalBlock> codec() {
        return CODEC;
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
        b.add(FACING, OPEN);
    }

    public static int light(BlockState s) {
        return s.getValue(OPEN) ? BoneShoalsConfig.plumeLight() : 0;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return (state.getValue(OPEN) ? OUT : IN).get(state.getValue(FACING));
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction d = state.getValue(FACING);
        BlockPos on = pos.relative(d.getOpposite());
        BlockState s = level.getBlockState(on);
        return s.is(GROWS_ON) && s.isFaceSturdy(level, on, d);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        BlockState s = defaultBlockState().setValue(FACING, ctx.getClickedFace());
        return s.canSurvive(ctx.getLevel(), ctx.getClickedPos()) ? s : null;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction dir, BlockState other, LevelAccessor level, BlockPos pos, BlockPos otherPos) {
        return dir == state.getValue(FACING).getOpposite() && !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState() : super.updateShape(state, dir, other, level, pos, otherPos);
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return true;
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return state.getValue(OPEN) ? 15 : 0;
    }

    /** Draws an open plume in; it looks out again after {@code plumes.shutTicks}. */
    public static void shut(ServerLevel level, BlockPos pos, BlockState state) {
        if (!state.getValue(OPEN)) return;
        level.setBlock(pos, state.setValue(OPEN, false), Block.UPDATE_ALL);
        level.scheduleTick(pos, state.getBlock(), BoneShoalsConfig.plumeShutTicks() + level.random.nextInt(20));
        level.playSound(null, pos, ModSounds.BONE_PLUME_SHUT.get(), SoundSource.BLOCKS, 0.45F, 0.85F + level.random.nextFloat() * 0.35F);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource r) {
        if (state.getValue(OPEN)) return;
        boolean near = !level.getEntitiesOfClass(LivingEntity.class, new AABB(pos)).isEmpty();
        for (ServerPlayer p : level.players()) near = near || frightens(p, pos, 1);
        if (near) {
            level.scheduleTick(pos, this, BoneShoalsConfig.plumeShutTicks());
            return;
        }
        level.setBlock(pos, state.setValue(OPEN, true), Block.UPDATE_ALL);
        level.playSound(null, pos, ModSounds.BONE_PLUME_OPEN.get(), SoundSource.BLOCKS, 0.3F, 0.85F + r.nextFloat() * 0.35F);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity e) {
        if (level instanceof ServerLevel s && e instanceof LivingEntity && !e.isSpectator()) shut(s, pos, state);
    }

    /** Whether {@code p} is near enough to {@code pos}, with {@code more} blocks to spare. */
    private static boolean frightens(ServerPlayer p, BlockPos pos, double more) {
        double reach = reach(p);
        return reach > 0 && !p.isSpectator() && p.getBoundingBox().getCenter().distanceToSqr(pos.getCenter()) < (reach + more) * (reach + more);
    }

    private static double reach(ServerPlayer p) {
        return p.isShiftKeyDown() ? Math.min(BoneShoalsConfig.plumeNearSneaking(), BoneShoalsConfig.plumeNear()) : BoneShoalsConfig.plumeNear();
    }

    /** Every few ticks: the open plumes near each player draw in. */
    public static void onLevelTick(LevelTickEvent.Post e) {
        if (e.getLevel() instanceof ServerLevel level && level.getGameTime() % WATCH == 0) for (ServerPlayer p : level.players()) watch(level, p);
    }

    static void watch(ServerLevel level, ServerPlayer p) {
        double reach = reach(p);
        if (reach <= 0 || p.isSpectator()) return;
        var c = p.getBoundingBox().getCenter();
        BlockPos lo = BlockPos.containing(c.x - reach, c.y - reach, c.z - reach), hi = BlockPos.containing(c.x + reach, c.y + reach, c.z + reach);
        Block plume = ModBoneShoals.BONE_PLUME.get();
        for (int sx = lo.getX() >> 4; sx <= hi.getX() >> 4; sx++)
            for (int sz = lo.getZ() >> 4; sz <= hi.getZ() >> 4; sz++) {
                var chunk = level.getChunkSource().getChunkNow(sx, sz);
                if (chunk == null) continue;
                for (int sy = Math.max(level.getMinSection(), lo.getY() >> 4); sy <= Math.min(level.getMaxSection() - 1, hi.getY() >> 4); sy++) {
                    var section = chunk.getSection(chunk.getSectionIndexFromSectionY(sy));
                    // most sections hold none: their palette says so at once
                    if (section.hasOnlyAir() || !section.maybeHas(s -> s.is(plume))) continue;
                    int x0 = SectionPos.sectionToBlockCoord(sx), y0 = SectionPos.sectionToBlockCoord(sy), z0 = SectionPos.sectionToBlockCoord(sz);
                    for (int x = Math.max(lo.getX(), x0); x <= Math.min(hi.getX(), x0 + 15); x++)
                        for (int y = Math.max(lo.getY(), y0); y <= Math.min(hi.getY(), y0 + 15); y++)
                            for (int z = Math.max(lo.getZ(), z0); z <= Math.min(hi.getZ(), z0 + 15); z++) {
                                BlockState s = section.getBlockState(x & 15, y & 15, z & 15);
                                if (!s.is(plume) || !s.getValue(OPEN)) continue;
                                BlockPos at = new BlockPos(x, y, z);
                                if (frightens(p, at, 0)) shut(level, at, s);
                            }
                }
            }
    }
}
