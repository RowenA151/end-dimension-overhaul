package io.github.rowena151.endoverhaul.under;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Tearspout (plan "Deep layer"): a column of rising Void Tears from the sea up through a deep slab, or (a Great Spout)
 * up beside a big island. Not a fluid: nothing in it is carried home. It lifts whoever stands in it at
 * {@code deepLayer.spoutRise} (half that where the dragons above are gone; it never stops), crouching sinks you, and a
 * fall into it is caught at once with no fall damage. Hold a glass bottle in it to fill a Bottle of Void Tears. The
 * column's top blocks ({@link #CROWN}) throw a spray crown.
 *
 * <p>{@link #QUIET} follows the life above on random ticks, so both sides read the same speed from the state.
 */
public class TearspoutBlock extends Block {
    public static final MapCodec<TearspoutBlock> CODEC = simpleCodec(TearspoutBlock::new);
    public static final BooleanProperty QUIET = BooleanProperty.create("quiet");
    /** The top block of its column, where the tears break into spray. */
    public static final BooleanProperty CROWN = BooleanProperty.create("crown");

    public TearspoutBlock(BlockBehaviour.Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(QUIET, false).setValue(CROWN, false));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(QUIET, CROWN);
    }

    /** The column gives 7; an alive crown {@code deepLayer.spoutCrownLight} (read once, when block states are cached). */
    public static int light(BlockState s) {
        return s.getValue(CROWN) && !s.getValue(QUIET) ? UnderConfig.spoutCrownLight() : 7;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction dir, BlockState side, LevelAccessor level, BlockPos pos, BlockPos sidePos) {
        return dir == Direction.UP ? state.setValue(CROWN, !side.is(this)) : state;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return Shapes.empty();
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return Shapes.empty();
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected boolean skipRendering(BlockState state, BlockState adjacent, Direction dir) {
        return adjacent.is(this) || super.skipRendering(state, adjacent, dir);
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource r) {
        boolean quiet = DeepLife.quiet(level, pos);
        if (quiet != state.getValue(QUIET) && !io.github.rowena151.endoverhaul.life.LifeCatchup.holds(level, pos)) level.setBlock(pos, state.setValue(QUIET, quiet), Block.UPDATE_CLIENTS);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity e) {
        lift(e, level, state.getValue(QUIET));
    }

    /** One tick of lift for an entity in a spout (both sides; each moves what it controls). */
    public static void lift(Entity e, Level level, boolean quiet) {
        if (e.isSpectator() || e instanceof Player p && p.getAbilities().flying) return;
        if (!level.isClientSide && e.fallDistance > UnderConfig.spoutCatchSoundFall())
            level.playSound(null, e.getX(), e.getY(), e.getZ(), ModSounds.TEARSPOUT_CATCH.get(), SoundSource.BLOCKS, 1.0F, quiet ? 0.75F : 1.0F);
        e.resetFallDistance();
        if (!level.isClientSide && e instanceof net.minecraft.server.level.ServerPlayer sp && sp.connection != null)
            ((io.github.rowena151.endoverhaul.mixin.ServerGamePacketListenerAccessor) sp.connection).endoverhaul$setAboveGroundTickCount(0);
        boolean mine = level.isClientSide ? e.isControlledByLocalInstance() : !(e instanceof Player);
        if (!mine || e.isPassenger()) return;
        Vec3 v = e.getDeltaMovement();
        double rise = quiet ? UnderConfig.spoutRiseQuiet() : UnderConfig.spoutRise(), sink = UnderConfig.spoutSink(), accel = UnderConfig.spoutAcceleration();
        double vy = e.isShiftKeyDown() ? Math.max(-sink, Math.min(v.y, 0) - accel * 0.3) : Math.min(rise, Math.max(v.y, -sink) + accel);
        e.setDeltaMovement(v.x, vy, v.z);
        e.hasImpulse = true;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
        if (state.getValue(CROWN) && !state.getValue(QUIET)) {
            // the crown breaks outward: spray over its open sides, and now and then a glowing drop thrown up
            for (Direction d : Direction.Plane.HORIZONTAL) {
                if (level.getBlockState(pos.relative(d)).is(this)) continue;
                for (int i = 0; i < 2; i++) {
                    double along = r.nextDouble() - 0.5;
                    level.addParticle(io.github.rowena151.endoverhaul.registry.ModWeather.TEAR_DRIP.get(), pos.getX() + 0.5 + d.getStepX() * 0.55 + d.getStepZ() * along,
                            pos.getY() + 0.9 + r.nextDouble() * 0.4, pos.getZ() + 0.5 + d.getStepZ() * 0.55 + d.getStepX() * along,
                            d.getStepX() * (0.05 + r.nextDouble() * 0.1), 0.15 + r.nextDouble() * 0.2, d.getStepZ() * (0.05 + r.nextDouble() * 0.1));
                }
            }
            if (r.nextInt(3) == 0)
                level.addParticle(ParticleTypes.GLOW, pos.getX() + r.nextDouble(), pos.getY() + 1.1, pos.getZ() + r.nextDouble(), 0, 0.12 + r.nextDouble() * 0.1, 0);
        }
        if (r.nextInt(4) == 0)
            // not vanilla's bubbles: those are gone at once anywhere but in water
            level.addParticle(io.github.rowena151.endoverhaul.registry.ModWeather.SKY_BUBBLE.get(), pos.getX() + r.nextDouble(), pos.getY() + r.nextDouble(), pos.getZ() + r.nextDouble(),
                    0, (state.getValue(QUIET) ? 0.15 : 0.35) + r.nextDouble() * 0.1, 0);
    }
}
