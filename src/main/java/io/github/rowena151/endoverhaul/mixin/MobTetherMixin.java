package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.mount.Tether;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A Tether Lead (T17) does not snap where a lead would (more than 10 blocks out): see {@link Tether#holdFar}. */
@Mixin(Mob.class)
public abstract class MobTetherMixin {
    @Inject(method = "leashTooFarBehaviour", at = @At("HEAD"), cancellable = true)
    private void endoverhaul$holdTether(CallbackInfo ci) {
        if (Tether.holdFar((Mob) (Object) this)) ci.cancel();
    }
}
