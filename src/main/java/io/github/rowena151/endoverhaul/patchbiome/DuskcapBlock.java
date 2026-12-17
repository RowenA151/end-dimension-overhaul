package io.github.rowena151.endoverhaul.patchbiome;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.domain.Domains;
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
 * give the spot life and goes dim where they do not. World gen sets it by the seeded life ({@code mushroom.glowLife});
 * after that a random tick follows the live life value, so a cap fades after its dragon is killed and wakes again if
 * one returns.
 */
public class DuskcapBlock extends Block {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    public DuskcapBlock(Properties properties) {
        super(properties.randomTicks());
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

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        boolean want = glows(Domains.life(level, pos.getX() + 0.5, pos.getZ() + 0.5));
        if (state.getValue(LIT) != want) level.setBlock(pos, state.setValue(LIT, want), Block.UPDATE_CLIENTS);
    }
}
