package io.github.rowena151.endoverhaul.under;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.domain.Domains;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Vector3f;

/**
 * A Pulse Pod (plan "Heart Hollow", Dec 21) hanging on the side of a Heartvein, {@link #FACING} toward the vein, like
 * cocoa on a log. It ripens over {@link #AGE} 0 to 2 ({@code heartHollow.pulsePodGrowChance} a random tick) while its
 * vein is living and the life where it hangs is at least {@code pulsePodMinLife}; living veins near a Heart sprout new
 * pods ({@link HeartveinBlock}). A ripe pod glows; right-click it to pick the pod (it stays, unripe), break it for the
 * same. The pod item is food (Regeneration), breeds Breath Grazers, brews Regeneration from an Awkward Potion and is a
 * Wellkeeper ask.
 */
public class PulsePodBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<PulsePodBlock> CODEC = simpleCodec(PulsePodBlock::new);
    public static final int MAX_AGE = 2;
    public static final IntegerProperty AGE = BlockStateProperties.AGE_2;
    private static final Vector3f GLOW = new Vector3f(0.25F, 0.9F, 0.82F);

    // The pod's box at each age, facing south (its vein to the south), as cocoa's.
    private static final VoxelShape[] SOUTH = {Block.box(6, 7, 11, 10, 12, 15), Block.box(5, 5, 9, 11, 12, 15), Block.box(4, 3, 7, 12, 12, 15)};
    private static final VoxelShape[] NORTH = {Block.box(6, 7, 1, 10, 12, 5), Block.box(5, 5, 1, 11, 12, 7), Block.box(4, 3, 1, 12, 12, 9)};
    private static final VoxelShape[] EAST = {Block.box(11, 7, 6, 15, 12, 10), Block.box(9, 5, 5, 15, 12, 11), Block.box(7, 3, 4, 15, 12, 12)};
    private static final VoxelShape[] WEST = {Block.box(1, 7, 6, 5, 12, 10), Block.box(1, 5, 5, 7, 12, 11), Block.box(1, 3, 4, 9, 12, 12)};

    public PulsePodBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(AGE, 0));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING, AGE);
    }

    /** Light: a ripe pod glows ({@code pulsePodLight}), an unripe one a little. */
    public static int light(BlockState s) {
        return s.getValue(AGE) >= MAX_AGE ? UnderConfig.pulsePodLight() : UnderConfig.pulsePodYoungLight();
    }

    /** A pod of {@code age} hanging on the vein to its {@code toVein} side. */
    public static BlockState pod(Direction toVein, int age) {
        return ModUnder.PULSE_POD.get().defaultBlockState().setValue(FACING, toVein).setValue(AGE, Math.max(0, Math.min(MAX_AGE, age)));
    }

    /** Whether {@code s} is a Heartvein a pod can hang on (any vein; it only ripens on a living one). */
    public static boolean holds(BlockState s) {
        return s.is(ModUnder.HEARTVEIN.get());
    }

    /** Whether the vein a pod hangs on is alive. */
    public static boolean veinLiving(BlockState vein) {
        return holds(vein) && !vein.getValue(HeartveinBlock.SPENT);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return holds(level.getBlockState(pos.relative(state.getValue(FACING))));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        LevelReader level = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos();
        for (Direction d : ctx.getNearestLookingDirections()) {
            if (!d.getAxis().isHorizontal()) continue;
            BlockState s = defaultBlockState().setValue(FACING, d);
            if (s.canSurvive(level, pos)) return s;
        }
        return null;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction dir, BlockState other, LevelAccessor level, BlockPos pos, BlockPos otherPos) {
        return dir == state.getValue(FACING) && !state.canSurvive(level, pos) ? net.minecraft.world.level.block.Blocks.AIR.defaultBlockState()
                : super.updateShape(state, dir, other, level, pos, otherPos);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        int a = state.getValue(AGE);
        return switch (state.getValue(FACING)) {
            case NORTH -> NORTH[a];
            case EAST -> EAST[a];
            case WEST -> WEST[a];
            default -> SOUTH[a];
        };
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return state.getValue(AGE) < MAX_AGE;
    }

    /** Whether a pod at {@code pos} on {@code vein} may ripen or sprout: a living vein, and life enough where it hangs. */
    public static boolean thriving(ServerLevel level, BlockPos pos, BlockState vein) {
        return veinLiving(vein) && Domains.life(level, pos.getX() + 0.5, pos.getZ() + 0.5) >= UnderConfig.pulsePodMinLife();
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource r) {
        if (r.nextDouble() >= UnderConfig.pulsePodGrowChance()) return;
        if (!thriving(level, pos, level.getBlockState(pos.relative(state.getValue(FACING))))) return;
        level.setBlock(pos, state.setValue(AGE, state.getValue(AGE) + 1), Block.UPDATE_CLIENTS);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (state.getValue(AGE) < MAX_AGE) return InteractionResult.PASS;
        if (!level.isClientSide) {
            Block.popResourceFromFace(level, pos, hit.getDirection(), new ItemStack(ModUnder.PULSE_POD_ITEM.get()));
            level.setBlock(pos, state.setValue(AGE, 0), Block.UPDATE_ALL);
            level.playSound(null, pos, ModSounds.CHORUS_PICK.get(), SoundSource.BLOCKS, 1.0F, 0.8F + level.random.nextFloat() * 0.3F);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
        // a ripe pod pulses with the Heart's beat: a cyan mote off it on the beat
        if (state.getValue(AGE) < MAX_AGE || level.getGameTime() % UnderConfig.beatTicks() >= 3 || r.nextInt(3) != 0) return;
        level.addParticle(new DustParticleOptions(GLOW, 0.7F), pos.getX() + 0.3 + r.nextDouble() * 0.4, pos.getY() + 0.3 + r.nextDouble() * 0.3,
                pos.getZ() + 0.3 + r.nextDouble() * 0.4, 0, 0.015, 0);
    }
}
