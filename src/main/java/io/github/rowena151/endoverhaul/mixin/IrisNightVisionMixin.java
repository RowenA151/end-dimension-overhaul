package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.client.CloseFog;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The deep layer and the sky biomes under a shader pack: packs light the End by their own measure, and many leave land with no light on it
 * wholly black, where the game shows it dim. They all know night vision, so there they are told of a little of it
 * ({@link CloseFog#packLight}). Iris is not compiled against: with none, or one that works some other way, this does nothing.
 */
@Pseudo
@Mixin(targets = "net.irisshaders.iris.uniforms.CommonUniforms", remap = false)
public abstract class IrisNightVisionMixin {
    @Inject(method = "getNightVision()F", at = @At("RETURN"), cancellable = true, require = 0, remap = false)
    private static void endoverhaul$deepLight(CallbackInfoReturnable<Float> ci) {
        float light = CloseFog.packLight();
        if (light > ci.getReturnValueF()) ci.setReturnValue(light);
    }
}
