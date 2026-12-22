package io.github.rowena151.endoverhaul.under;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.domain.HeartRegistry;
import io.github.rowena151.endoverhaul.registry.ModItems;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.joml.Vector3f;

/**
 * Heartvein (plan "Heart Hollow", Dec 21): a log of living vessels. It lives within {@code heartHollow.veinReach} of a
 * Dragon Heart (light 4, flaring on a cradle's beat); out of a Heart's reach it goes {@link #SPENT} (grey, dark) after
 * about {@code veinDieTicks}. Any cut drops a spent vein. A Dragon Scale used on a spent vein within a Heart's reach
 * wakes it (one scale a vein); a Heart Hollow's own veins ({@link #NATURAL}) live all through it while its Heart is in its cradle, and wake by themselves once a Heart is back. A
 * Heart on a 3x3 plate of living Heartvein is cradled: a life source ({@link HeartHollows}).
 */
public class HeartveinBlock extends RotatedPillarBlock {
    public static final MapCodec<HeartveinBlock> CODEC = simpleCodec(HeartveinBlock::new);
    public static final BooleanProperty SPENT = BooleanProperty.create("spent");
    public static final BooleanProperty NATURAL = BooleanProperty.create("natural");
    public static final BooleanProperty BEAT = BooleanProperty.create("beat");
    private static final Vector3f PULSE = new Vector3f(0.85F, 0.35F, 0.95F);

    public HeartveinBlock(BlockBehaviour.Properties props) {
        super(props);
        registerDefaultState(defaultBlockState().setValue(SPENT, true).setValue(NATURAL, false).setValue(BEAT, false));
    }

    @Override
    public MapCodec<? extends RotatedPillarBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        super.createBlockStateDefinition(b);
        b.add(SPENT, NATURAL, BEAT);
    }

    /** Light: none when spent, the beat's flare, else the living glow. */
    public static int light(BlockState s) {
        if (s.getValue(SPENT)) return 0;
        return s.getValue(BEAT) ? UnderConfig.beatLight() : UnderConfig.veinLight();
    }

    /** A living vein, as world gen sets it (natural: it wakes by itself). */
    public static BlockState living(Block b) {
        return b.defaultBlockState().setValue(SPENT, false).setValue(NATURAL, true);
    }

    /** Whether a Dragon Heart stands within {@code veinReach} of {@code pos}. */
    public static boolean heartNear(ServerLevel level, BlockPos pos) {
        int r = UnderConfig.veinReach();
        for (BlockPos h : HeartRegistry.get(level.getServer()).in(level.dimension().location().toString()))
            if (h.distSqr(pos) <= (double) r * r) return true;
        return false;
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return !state.getValue(SPENT) || state.getValue(NATURAL);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource r) {
        // a Heart Hollow's own veins reach far past veinReach (roots, limbs, the walls): they live and die with its cradled Heart
        boolean near = heartNear(level, pos) || state.getValue(NATURAL) && HeartHollows.fedByHollow(level, pos);
        if (!state.getValue(SPENT) && !near) {
            // a random tick comes about every 1365 ticks: this chance makes the vein last about veinDieTicks
            if (r.nextDouble() < Math.min(1, 1365.0 / Math.max(1, UnderConfig.veinDieTicks())))
                level.setBlock(pos, state.setValue(SPENT, true).setValue(BEAT, false), Block.UPDATE_ALL);
        } else if (state.getValue(SPENT) && state.getValue(NATURAL) && near) level.setBlock(pos, state.setValue(SPENT, false), Block.UPDATE_ALL);
        else if (!state.getValue(SPENT) && heartNear(level, pos) && r.nextDouble() < UnderConfig.pulsePodSproutChance()) sprout(level, pos, state, r);
    }

    /**
     * A living vein near a Heart sprouts a Pulse Pod on one of its open sides, where there is life enough and no other pod
     * within {@code pulsePodSpacing} (one pod to a vein, and a tree holds a dozen or so).
     */
    public static boolean sprout(ServerLevel level, BlockPos pos, BlockState vein, RandomSource r) {
        Direction side = Direction.Plane.HORIZONTAL.getRandomDirection(r);
        BlockPos at = pos.relative(side);
        if (!level.getBlockState(at).isAir() || !io.github.rowena151.endoverhaul.under.PulsePodBlock.thriving(level, at, vein)) return false;
        int s = UnderConfig.pulsePodSpacing();
        for (BlockPos q : BlockPos.betweenClosed(at.offset(-s, -s, -s), at.offset(s, s, s)))
            if (level.getBlockState(q).is(io.github.rowena151.endoverhaul.registry.ModUnder.PULSE_POD.get())) return false;
        level.setBlock(at, PulsePodBlock.pod(side.getOpposite(), 0), Block.UPDATE_ALL);
        return true;
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource r) {
        if (state.getValue(BEAT)) level.setBlock(pos, state.setValue(BEAT, false), Block.UPDATE_CLIENTS);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(ModItems.DRAGON_SCALE.get()) || !state.getValue(SPENT)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (level instanceof ServerLevel sl) {
            if (!heartNear(sl, pos)) return ItemInteractionResult.FAIL;
            level.setBlock(pos, state.setValue(SPENT, false), Block.UPDATE_ALL);
            if (!player.getAbilities().instabuild) stack.shrink(1);
            level.playSound(null, pos, ModSounds.HEARTVEIN_PULSE.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
            HeartHollows.onVeinWoken();
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
        if (state.getValue(SPENT)) return;
        // the beat, seen on every living vein: a pulse of motes in step with the world's clock
        if (level.getGameTime() % UnderConfig.beatTicks() < 3 && r.nextInt(3) == 0)
            level.addParticle(new DustParticleOptions(PULSE, 0.8F), pos.getX() + r.nextDouble(), pos.getY() + r.nextDouble(), pos.getZ() + r.nextDouble(), 0, 0.02, 0);
    }
}
