package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.AbstractDragonSittingPhase;
import net.minecraft.world.entity.boss.enderdragon.phases.DragonSittingFlamingPhase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * Dragon variants by age (docs/20): a cluster or wild dragon's perched breath lasts as long as its age gives it
 * ({@code dragonAge.*BreathLength}): vanilla's 200 ticks, both the phase's length and its cloud's, times that. A
 * young adult's is shorter, an old one's longer. A vanilla dragon is unchanged.
 */
@Mixin(DragonSittingFlamingPhase.class)
public abstract class DragonBreathAgeMixin extends AbstractDragonSittingPhase {
    private DragonBreathAgeMixin(EnderDragon dragon) {
        super(dragon);
    }

    @ModifyConstant(method = "doServerTick", constant = @Constant(intValue = 200), require = 1)
    private int endoverhaul$breathTicks(int ticks) {
        if (dragon instanceof ClusterDragon d) return Math.max(20, (int) Math.round(ticks * d.ageParams().breathLength()));
        return ticks;
    }
}
