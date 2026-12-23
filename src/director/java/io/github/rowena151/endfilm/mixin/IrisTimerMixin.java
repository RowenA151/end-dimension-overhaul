package io.github.rowena151.endfilm.mixin;

import io.github.rowena151.endfilm.Director;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Water, clouds and exposure in a shader pack move by the film's clock, not by how long a frame takes to draw. */
@Pseudo
@Mixin(targets = "net.irisshaders.iris.uniforms.SystemTimeUniforms$Timer", remap = false)
public class IrisTimerMixin {
    @ModifyVariable(method = "beginFrame", at = @At("HEAD"), argsOnly = true, require = 0)
    private long endfilm$time(long nanos) {
        return Director.clockHeld() ? Director.nanos() : nanos;
    }
}
