package io.github.rowena151.endfilm.mixin;

import io.github.rowena151.endfilm.Stagelight;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** The light that casts shadows stands where the shot wants it. */
@Pseudo
@Mixin(targets = "net.irisshaders.iris.shadows.ShadowMatrices", remap = false)
public class IrisShadowMixin {
    @ModifyVariable(method = "createBaselineModelViewMatrix", at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
    private static float endfilm$angle(float angle) {
        return Stagelight.angle(angle);
    }

    @ModifyVariable(method = "createBaselineModelViewMatrix", at = @At("HEAD"), argsOnly = true, ordinal = 1, require = 0)
    private static float endfilm$tilt(float tilt) {
        return Stagelight.tilt(tilt);
    }
}
