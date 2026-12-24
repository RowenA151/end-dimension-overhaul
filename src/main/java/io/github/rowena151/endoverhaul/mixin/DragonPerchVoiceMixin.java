package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.AbstractDragonPhaseInstance;
import net.minecraft.world.entity.boss.enderdragon.phases.DragonSittingAttackingPhase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The roar a cluster dragon gives on its perch before it breathes is its own, and given once: vanilla starts its short
 * growl on every tick of the phase, which with a roar this long is forty of them on top of each other.
 */
@Mixin(DragonSittingAttackingPhase.class)
public abstract class DragonPerchVoiceMixin extends AbstractDragonPhaseInstance {
    private DragonPerchVoiceMixin(EnderDragon dragon) {
        super(dragon);
    }

    /** Counted by the server only, and set back to 0 by begin() on both sides: the client counts its own ticks in it. */
    @Shadow
    private int attackingTicks;

    @Inject(method = "doClientTick", at = @At("HEAD"), cancellable = true)
    private void endoverhaul$roarOnce(CallbackInfo ci) {
        if (!(dragon instanceof ClusterDragon d)) return;
        if (attackingTicks++ == 0) d.roarOnPerch();
        ci.cancel();
    }
}
