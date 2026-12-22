package io.github.rowena151.endoverhaul.patchbiome;

import io.github.rowena151.endoverhaul.config.DuskcapConfig;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModGrowth;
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
        if (!state.getValue(LIT) || r.nextDouble() >= io.github.rowena151.endoverhaul.config.GrowthConfig.capSpore() || !level.getBlockState(pos.below()).isAir()) return;
        level.addParticle(ModGrowth.mote(ModGrowth.LILAC), pos.getX() + r.nextDouble(), pos.getY() - 0.05, pos.getZ() + r.nextDouble(),
                (r.nextDouble() - 0.5) * 0.01, -0.02 - r.nextDouble() * 0.02, (r.nextDouble() - 0.5) * 0.01);
    }

    /** A cap set down by hand in the End takes the live life's look soon (life catch-up, next tick, within its budget). */
    @Override
    protected void onPlace(BlockState state, net.minecraft.world.level.Level level, BlockPos pos, BlockState old, boolean moved) {
        if (!old.is(this) && level instanceof ServerLevel sl && sl.dimension() == net.minecraft.world.level.Level.END)
            io.github.rowena151.endoverhaul.life.LifeCatchup.settleSoon(sl, pos);
    }

    /**
     * Caps bounce (change plan Dec 20, Duskcap Forest): the fall turns back up ({@link #bounce}); crouch to land. A lit
     * cap takes the whole fall. A dim one (a dead forest) is stiffer: a lower bounce, and it takes only part of the fall
     * ({@code duskcapForest.dimCapFallDamage}).
     */
    @Override
    public void fallOn(net.minecraft.world.level.Level level, BlockState state, BlockPos pos, net.minecraft.world.entity.Entity entity, float fall) {
        if (bounce(state) <= 0 || entity.isSuppressingBounce()) {
            super.fallOn(level, state, pos, entity, fall);
            return;
        }
        entity.causeFallDamage(fall, state.getValue(LIT) ? 0.0F : (float) DuskcapConfig.dimCapFallDamage(), level.damageSources().fall());
        if (level instanceof ServerLevel sl) thump(sl, state, pos, entity, fall);
    }

    /** What lands knocks the spores loose: more of them, and a deeper thump, the harder it fell; a dim cap has none to give. */
    static void thump(ServerLevel level, BlockState state, BlockPos pos, net.minecraft.world.entity.Entity entity, float fall) {
        boolean lit = state.getValue(LIT);
        int n = (int) (Math.min(fall, 10) * io.github.rowena151.endoverhaul.config.GrowthConfig.bounceSpores());
        if (n <= 0) return;
        if (lit) level.sendParticles(ModGrowth.mote(ModGrowth.LILAC), entity.getX(), pos.getY() + 1.1, entity.getZ(), n, 0.7, 0.1, 0.7, 0.05);
        level.playSound(null, pos, io.github.rowena151.endoverhaul.registry.ModSounds.DUSKCAP.getFallSound(), net.minecraft.sounds.SoundSource.BLOCKS, lit ? 1.0F : 0.7F, (lit ? 1.1F : 0.9F) - 0.05F * Math.min(fall, 10));
    }

    @Override
    public void updateEntityAfterFallOn(net.minecraft.world.level.BlockGetter level, net.minecraft.world.entity.Entity entity) {
        net.minecraft.world.phys.Vec3 v = entity.getDeltaMovement();
        double back = bounce(level.getBlockState(entity.getOnPosLegacy()));
        if (back > 0 && v.y < 0 && !entity.isSuppressingBounce() && entity instanceof net.minecraft.world.entity.LivingEntity glider && glider.isFallFlying()) {
            // Still in the air, on both sides, or the landing would fold the wings.
            entity.setDeltaMovement(CapGlide.thrown(v, back));
            entity.setOnGround(false);
            return;
        }
        if (back <= 0 || entity.isSuppressingBounce() || v.y >= -DuskcapConfig.capBounceMinSpeed()) {
            super.updateEntityAfterFallOn(level, entity);
            return;
        }
        entity.setDeltaMovement(v.x, -v.y * back, v.z);
    }

    /** The share of a fall's speed this cap gives back upward: the most when lit, less when dim, 0 for anything else. Public for game tests. */
    public static double bounce(BlockState state) {
        if (!(state.getBlock() instanceof DuskcapBlock) || !DuskcapConfig.capBounce()) return 0;
        return state.getValue(LIT) ? DuskcapConfig.capBounceFactor() : DuskcapConfig.dimCapBounceFactor();
    }
}
