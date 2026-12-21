package io.github.rowena151.endoverhaul.patchbiome;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * A Duskcap's cap (the Duskcap Forest, docs/11, V1-I): the giant End mushroom's flesh. It glows where living dragons
 * give the spot life ({@code mushroom.glowLife}) and goes dim where they do not. World gen grows each cap lit or dim by
 * the seeded life; then life catch-up ({@link io.github.rowena151.endoverhaul.life.LifeRules}) switches a whole cap at
 * once by the live life, so a forest fades after its dragon is killed and wakes again if one returns. No random ticks:
 * no block-by-block flicker.
 */
public class DuskcapBlock extends Block {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    public DuskcapBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(LIT);
    }

    /** Whether a cap at End (x, z) with this much life should glow. */
    public static boolean glows(double life) {
        return io.github.rowena151.endoverhaul.life.LifeLook.glows(life, EndOverhaulConfig.mushroomGlowLife());
    }

    /** A glowing cap now and then lets a glowing spore fall from its underside (client). */
    @Override
    public void animateTick(BlockState state, net.minecraft.world.level.Level level, BlockPos pos, RandomSource r) {
        if (!state.getValue(LIT) || r.nextInt(10) != 0 || !level.getBlockState(pos.below()).isAir()) return;
        level.addParticle(net.minecraft.core.particles.ParticleTypes.END_ROD, pos.getX() + r.nextDouble(), pos.getY() - 0.05, pos.getZ() + r.nextDouble(),
                (r.nextDouble() - 0.5) * 0.01, -0.02 - r.nextDouble() * 0.02, (r.nextDouble() - 0.5) * 0.01);
    }

    /** A cap set down by hand in the End takes the live life's look soon (life catch-up, next tick, within its budget). */
    @Override
    protected void onPlace(BlockState state, net.minecraft.world.level.Level level, BlockPos pos, BlockState old, boolean moved) {
        if (!old.is(this) && level instanceof ServerLevel sl && sl.dimension() == net.minecraft.world.level.Level.END)
            io.github.rowena151.endoverhaul.life.LifeCatchup.settleSoon(sl, pos);
    }

    /**
     * Lit caps bounce (change plan Dec 20, Duskcap Forest): no fall damage, and the fall turns back up
     * ({@code duskcapForest.capBounceFactor}); crouch to land. A dim cap (a dead forest) is a plain block.
     */
    @Override
    public void fallOn(net.minecraft.world.level.Level level, BlockState state, BlockPos pos, net.minecraft.world.entity.Entity entity, float fall) {
        if (bouncy(state) && !entity.isSuppressingBounce()) entity.causeFallDamage(fall, 0.0F, level.damageSources().fall());
        else super.fallOn(level, state, pos, entity, fall);
    }

    @Override
    public void updateEntityAfterFallOn(net.minecraft.world.level.BlockGetter level, net.minecraft.world.entity.Entity entity) {
        net.minecraft.world.phys.Vec3 v = entity.getDeltaMovement();
        if (!bouncy(level.getBlockState(entity.getOnPosLegacy())) || entity.isSuppressingBounce() || v.y >= -io.github.rowena151.endoverhaul.config.DuskcapConfig.capBounceMinSpeed()) {
            super.updateEntityAfterFallOn(level, entity);
            return;
        }
        entity.setDeltaMovement(v.x, -v.y * io.github.rowena151.endoverhaul.config.DuskcapConfig.capBounceFactor(), v.z);
    }

    /** Whether this cap bounces: a Duskcap, lit, with bouncing on. Public for game tests. */
    public static boolean bouncy(BlockState state) {
        return state.getBlock() instanceof DuskcapBlock && state.getValue(LIT) && io.github.rowena151.endoverhaul.config.DuskcapConfig.capBounce();
    }
}
