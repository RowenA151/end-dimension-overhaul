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
 * give the spot life ({@code mushroom.glowLife}) and goes dim where they do not. World gen grows every cap dim; then
 * {@link DuskcapGlow} switches a whole cap at once by the live life, when its chunk loads and now and then after, so a
 * forest fades after its dragon is killed and wakes again if one returns. No random ticks: no block-by-block flicker.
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
        return life > 0 && life >= EndOverhaulConfig.mushroomGlowLife();
    }

    /** A glowing cap now and then lets a glowing spore fall from its underside (client). */
    @Override
    public void animateTick(BlockState state, net.minecraft.world.level.Level level, BlockPos pos, RandomSource r) {
        if (!state.getValue(LIT) || r.nextInt(10) != 0 || !level.getBlockState(pos.below()).isAir()) return;
        level.addParticle(net.minecraft.core.particles.ParticleTypes.END_ROD, pos.getX() + r.nextDouble(), pos.getY() - 0.05, pos.getZ() + r.nextDouble(),
                (r.nextDouble() - 0.5) * 0.01, -0.02 - r.nextDouble() * 0.02, (r.nextDouble() - 0.5) * 0.01);
    }

    /** A cap set down by hand in the End is checked soon, like a loaded chunk's. */
    @Override
    protected void onPlace(BlockState state, net.minecraft.world.level.Level level, BlockPos pos, BlockState old, boolean moved) {
        if (!old.is(this) && level instanceof ServerLevel sl && sl.dimension() == net.minecraft.world.level.Level.END)
            DuskcapGlow.track(new net.minecraft.world.level.ChunkPos(pos));
    }
}
