package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.AbstractDragonPhaseInstance;
import net.minecraft.world.entity.boss.enderdragon.phases.DragonHoldingPatternPhase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * The holding pattern lands and strafes less often while crystals stand; vanilla reads the count from the singleton
 * fight. A cluster dragon counts the crystals on its own pillars instead.
 */
@Mixin(DragonHoldingPatternPhase.class)
public abstract class DragonHoldingPatternMixin extends AbstractDragonPhaseInstance {
    private DragonHoldingPatternMixin(EnderDragon dragon) {
        super(dragon);
    }

    @ModifyVariable(method = "findNewTarget", at = @At(value = "STORE"), ordinal = 0)
    private int endoverhaul$crystals(int vanilla) {
        return dragon instanceof ClusterDragon c ? c.crystalsAlive() : vanilla;
    }
}
