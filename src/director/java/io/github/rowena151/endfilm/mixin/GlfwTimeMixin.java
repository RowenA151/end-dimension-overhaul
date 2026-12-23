package io.github.rowena151.endfilm.mixin;

import com.mojang.blaze3d.Blaze3D;
import io.github.rowena151.endfilm.Director;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** What animates by the window's own clock follows the film's clock. */
@Mixin(value = Blaze3D.class, remap = false)
public class GlfwTimeMixin {
    @Inject(method = "getTime", at = @At("HEAD"), cancellable = true)
    private static void endfilm$time(CallbackInfoReturnable<Double> cir) {
        if (Director.clockHeld()) cir.setReturnValue(Director.nanos() / 1.0E9);
    }
}
