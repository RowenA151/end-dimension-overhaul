package io.github.rowena151.endoverhaul.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CryingObsidianBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Crying obsidian weeps more where living dragons give the End life (V1-I: the Obsidian Wastes' alive look): up to
 * {@code obsidian.weepBoost} times vanilla's tears at full live life, none extra where life is 0 or outside the End.
 */
@Mixin(CryingObsidianBlock.class)
public abstract class CryingObsidianLifeMixin {
    @Inject(method = "animateTick", at = @At("TAIL"))
    private void endoverhaul$weepByLife(BlockState state, Level level, BlockPos pos, RandomSource random, CallbackInfo ci) {
        if (level.dimension() != Level.END) return;
        double life = io.github.rowena151.endoverhaul.domain.DomainSync.clientLife(level.dimension(), pos.getX() + 0.5, pos.getZ() + 0.5);
        double extra = life * io.github.rowena151.endoverhaul.config.EndOverhaulConfig.obsidianWeepBoost();
        if (extra <= 0) return;
        int n = (int) extra + (random.nextDouble() < extra - (int) extra ? 1 : 0);
        for (int i = 0; i < n; i++) {
            if (random.nextInt(5) != 0) continue; // vanilla's own odds, per extra try
            Direction d = Direction.getRandom(random);
            if (d == Direction.UP) continue;
            BlockPos side = pos.relative(d);
            if (state.canOcclude() && level.getBlockState(side).isFaceSturdy(level, side, d.getOpposite())) continue;
            double x = d.getStepX() == 0 ? random.nextDouble() : 0.5 + d.getStepX() * 0.6;
            double y = d.getStepY() == 0 ? random.nextDouble() : 0.5 + d.getStepY() * 0.6;
            double z = d.getStepZ() == 0 ? random.nextDouble() : 0.5 + d.getStepZ() * 0.6;
            level.addParticle(ParticleTypes.DRIPPING_OBSIDIAN_TEAR, pos.getX() + x, pos.getY() + y, pos.getZ() + z, 0, 0, 0);
        }
    }
}
