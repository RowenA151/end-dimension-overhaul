package io.github.rowena151.endoverhaul.under;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.mixin.LivingEntityJumpingAccessor;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * Breathing Slate (plan "Deep Breach", Dec 21): Void Slate with cyan cracks that exhales a draft straight up through open
 * air. Natural vents (one per breach ledge, {@link #NATURAL}) reach {@code deepBreach.ventReach}; a placed one (Silk
 * Touch) reaches {@code placedReach}, anywhere in the End: the block gives the lift, not the biome. Slate stacked on slate adds nothing: the
 * draft rises from the stack's foot.
 *
 * <p>In a draft you hold jump to rise at {@code ventLift} ({@code ventLiftQuiet} where the dragons above are gone),
 * crouch to sink, or drift slowly down, and you take no fall damage. It carries players, their mounts, items and Void
 * Drifters. A draft is an entity-tick check (a scan down for slate with clear air between), not a block column.
 */
public class BreathingSlateBlock extends Block {
    public static final MapCodec<BreathingSlateBlock> CODEC = simpleCodec(BreathingSlateBlock::new);
    public static final BooleanProperty NATURAL = BooleanProperty.create("natural");
    public static final BooleanProperty QUIET = BooleanProperty.create("quiet");

    public BreathingSlateBlock(BlockBehaviour.Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(NATURAL, false).setValue(QUIET, false));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(NATURAL, QUIET);
    }

    /** Laid where it is quiet it breathes weakly at once, not strongly until its first random tick. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(QUIET, ctx.getLevel() instanceof ServerLevel level && DeepLife.quiet(level, ctx.getClickedPos()));
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource r) {
        boolean quiet = DeepLife.quiet(level, pos);
        if (quiet != state.getValue(QUIET) && !io.github.rowena151.endoverhaul.life.LifeCatchup.holds(level, pos)) level.setBlock(pos, state.setValue(QUIET, quiet), Block.UPDATE_CLIENTS);
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return true;
    }

    /** Whether a vent breathes: anywhere in the End, whatever the biome (the breath is the block's own, and a player may move it). */
    public static boolean works(Level level) {
        return level.dimension() == Level.END;
    }

    /** How far up a vent's draft reaches. */
    public static int reach(BlockState state) {
        return state.getValue(NATURAL) ? UnderConfig.ventReach() : UnderConfig.placedVentReach();
    }

    /**
     * The vent whose draft holds {@code e} now, or null: the first non-air block under it, within the longest reach,
     * that is Breathing Slate; the draft rises from the foot of a stack of slate.
     */
    public static BlockState draftUnder(Entity e) {
        Level level = e.level();
        int reachMax = Math.max(UnderConfig.ventReach(), UnderConfig.placedVentReach());
        BlockPos.MutableBlockPos m = BlockPos.containing(e.getX(), e.getY() + 0.01, e.getZ()).mutable();
        int y0 = m.getY();
        for (int i = 0; i <= reachMax + 1; i++) {
            BlockState st = level.getBlockState(m.setY(y0 - i));
            if (st.isAir()) continue;
            if (!st.is(ModUnder.BREATHING_SLATE.get())) return null;
            // the foot of the stack: stacking adds nothing
            int foot = y0 - i;
            while (level.getBlockState(m.setY(foot - 1)).is(ModUnder.BREATHING_SLATE.get())) foot--;
            BlockState footState = level.getBlockState(m.setY(foot));
            if (e.getY() - (foot + 1) > reach(footState)) return null;
            return footState;
        }
        return null;
    }

    /** Entity tick: carries players, their mounts, items and Void Drifters standing in a draft. */
    public static void onTick(EntityTickEvent.Post event) {
        Entity e = event.getEntity();
        if (!works(e.level()) || e.isSpectator()) return;
        boolean rider = e.getControllingPassenger() instanceof Player;
        if (!(e instanceof Player || e instanceof ItemEntity || e instanceof io.github.rowena151.endoverhaul.entity.VoidDrifter || rider)) return;
        if (e.isPassenger() || e instanceof Player p && p.getAbilities().flying) return;
        BlockState vent = draftUnder(e);
        if (vent == null) return;
        lift(e, vent.getValue(QUIET));
    }

    private static boolean jumping(Entity e) {
        Entity who = e.getControllingPassenger() instanceof Player p ? p : e;
        return who instanceof LivingEntity le && ((LivingEntityJumpingAccessor) le).endoverhaul$jumping();
    }

    /** One tick of draft for an entity over a vent (both sides; each moves what it controls). */
    public static void lift(Entity e, boolean quiet) {
        e.resetFallDistance();
        Level level = e.level();
        if (!level.isClientSide && e instanceof net.minecraft.server.level.ServerPlayer sp && sp.connection != null)
            ((io.github.rowena151.endoverhaul.mixin.ServerGamePacketListenerAccessor) sp.connection).endoverhaul$setAboveGroundTickCount(0);
        boolean mine = level.isClientSide ? e.isControlledByLocalInstance() : !(e instanceof Player) && !(e.getControllingPassenger() instanceof Player);
        if (!mine) return;
        boolean steered = e instanceof Player || e.getControllingPassenger() instanceof Player;
        Vec3 v = e.getDeltaMovement();
        double rise = quiet ? UnderConfig.ventLiftQuiet() : UnderConfig.ventLift(), accel = UnderConfig.ventAcceleration();
        boolean sinking = e.isShiftKeyDown() || e.getControllingPassenger() instanceof Player p && p.isShiftKeyDown();
        double vy;
        if (sinking) vy = Math.max(-UnderConfig.ventSink(), Math.min(v.y, 0) - accel * 0.5);
        else if (!steered || jumping(e)) vy = Math.min(rise, v.y + accel);
        else vy = Math.max(v.y, -UnderConfig.ventDrift());
        e.setDeltaMovement(v.x, vy, v.z);
        e.hasImpulse = true;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
        if (!level.getBlockState(pos.above()).isAir() || !works(level)) return;
        boolean quiet = state.getValue(QUIET);
        int n = quiet ? 1 : 2;
        for (int i = 0; i < n; i++) {
            if (quiet && r.nextInt(2) == 0) continue;
            // (vanilla's ash takes no speed: it sinks, whatever way the draft goes)
            var p = quiet ? ModWeather.ABYSS_BREATH.get() : ParticleTypes.END_ROD;
            level.addAlwaysVisibleParticle(p, pos.getX() + 0.2 + r.nextDouble() * 0.6, pos.getY() + 1.05, pos.getZ() + 0.2 + r.nextDouble() * 0.6,
                    0, quiet ? 0.04 : 0.12 + r.nextDouble() * 0.06, 0);
        }
    }
}
