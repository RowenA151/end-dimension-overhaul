package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.item.DriftingEyeItem;
import net.minecraft.world.entity.projectile.EyeOfEnder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A Drifting Ender Eye's flight ends its own way: it never shatters, and never drops into the void. */
@Mixin(EyeOfEnder.class)
public abstract class EyeOfEnderLandingMixin {
    @Inject(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/projectile/EyeOfEnder;playSound(Lnet/minecraft/sounds/SoundEvent;FF)V"), cancellable = true)
    private void endoverhaul$land(CallbackInfo ci) {
        EyeOfEnder self = (EyeOfEnder) (Object) this;
        if (DriftingEyeItem.isDrifting(self)) {
            DriftingEyeItem.land(self);
            ci.cancel();
        }
    }
}
