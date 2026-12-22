package io.github.rowena151.endoverhaul.patchbiome;

import io.github.rowena151.endoverhaul.config.DuskcapConfig;
import io.github.rowena151.endoverhaul.domain.Destabilisation;
import io.github.rowena151.endoverhaul.domain.Domains;
import io.github.rowena151.endoverhaul.registry.ModMaterials;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The Spore Puff (change plan Dec 20, Duskcap Forest): a pale spore pod on the Duskcap Forest's mycelium. Walk into it
 * or hit it and it bursts: everything within {@code duskcapForest.puffReach} gets a short Levitation (about 9 blocks up)
 * and then Slow Falling. A burst puff regrows after {@code puffRegrowTicks} where the spot is alive (a living domain's
 * life over {@code mushroom.glowLife}, or a placed Heart's zone), or anywhere on a Breath Gel charge: use Breath Gel on
 * it to give it {@code puffGelCharges} regrowths (the home puff). The effects come from the block, never the biome.
 */
public class SporePuffBlock extends Block {
    public static final BooleanProperty CHARGED = BooleanProperty.create("charged");
    /** Breath Gel regrowths left. */
    public static final IntegerProperty GEL = IntegerProperty.create("gel", 0, 15);

    private static final VoxelShape FULL = Block.box(3, 0, 3, 13, 8, 13), SPENT = Block.box(5, 0, 5, 11, 2, 11);

    public SporePuffBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(CHARGED, true).setValue(GEL, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(CHARGED, GEL);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return state.getValue(CHARGED) ? FULL : SPENT;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return net.minecraft.world.phys.shapes.Shapes.empty();
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction dir, BlockState other, LevelAccessor level, BlockPos pos, BlockPos otherPos) {
        return dir == Direction.DOWN && !canSurvive(state, level, pos) ? net.minecraft.world.level.block.Blocks.AIR.defaultBlockState()
                : super.updateShape(state, dir, other, level, pos, otherPos);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level instanceof ServerLevel sl && entity instanceof LivingEntity && state.getValue(CHARGED)) burst(sl, pos, state);
    }

    @Override
    protected void attack(BlockState state, Level level, BlockPos pos, Player player) {
        if (level instanceof ServerLevel sl && state.getValue(CHARGED)) burst(sl, pos, state);
    }

    /** Bursts a charged puff: lifts what stands in it and starts its regrowth. Public for game tests. */
    public static void burst(ServerLevel level, BlockPos pos, BlockState state) {
        double reach = DuskcapConfig.puffReach();
        int lift = DuskcapConfig.puffLiftTicks();
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(pos).inflate(reach))) {
            e.addEffect(new MobEffectInstance(MobEffects.LEVITATION, lift, DuskcapConfig.puffLiftAmplifier(), false, true));
            int fall = DuskcapConfig.puffSlowFallTicks();
            if (fall > 0) e.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, lift + fall, 0, false, true));
        }
        level.setBlock(pos, state.setValue(CHARGED, false), Block.UPDATE_ALL);
        level.scheduleTick(pos, state.getBlock(), DuskcapConfig.puffRegrowTicks());
        level.playSound(null, pos, ModSounds.SPORE_PUFF_BURST.get(), SoundSource.BLOCKS, 0.8F, 1.0F);
        level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 0.4, pos.getZ() + 0.5, 12, 0.3, 0.3, 0.3, 0.05);
    }

    /** Regrowth: alive ground regrows it free; elsewhere a Breath Gel charge pays; in the End with neither it waits and tries again. */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(CHARGED)) return;
        if (alive(level, pos)) level.setBlock(pos, state.setValue(CHARGED, true), Block.UPDATE_ALL);
        else if (state.getValue(GEL) > 0) level.setBlock(pos, state.setValue(CHARGED, true).setValue(GEL, state.getValue(GEL) - 1), Block.UPDATE_ALL);
        else if (level.dimension() == Level.END) level.scheduleTick(pos, this, DuskcapConfig.puffRegrowTicks());
    }

    /** Whether a puff regrows here free: a living domain (the Duskcaps' glow life) or a placed Heart's zone. Public for tests. */
    public static boolean alive(ServerLevel level, BlockPos pos) {
        if (level.dimension() == Level.END && DuskcapBlock.glows(Domains.life(level, pos.getX() + 0.5, pos.getZ() + 0.5))) return true;
        return Destabilisation.inHeartZone(level, Vec3.atCenterOf(pos));
    }

    /** Breath Gel gives the puff its Breath Gel regrowths (the home puff), and starts a spent one regrowing. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(ModMaterials.BREATH_GEL.get())) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        int charges = Math.min(15, DuskcapConfig.puffGelCharges());
        if (state.getValue(GEL) >= charges) return ItemInteractionResult.CONSUME;
        if (!level.isClientSide) {
            level.setBlock(pos, state.setValue(GEL, charges), Block.UPDATE_ALL);
            if (!state.getValue(CHARGED)) level.scheduleTick(pos, this, DuskcapConfig.puffRegrowTicks());
            stack.consume(1, player);
            level.playSound(null, pos, ModSounds.SPORE_CLUMP_SQUASH.get(), SoundSource.BLOCKS, 0.8F, 1.0F);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
        if (!state.getValue(CHARGED) || r.nextInt(6) != 0) return;
        level.addParticle(ParticleTypes.END_ROD, pos.getX() + 0.3 + r.nextDouble() * 0.4, pos.getY() + 0.55, pos.getZ() + 0.3 + r.nextDouble() * 0.4, 0, 0.01, 0);
    }
}
