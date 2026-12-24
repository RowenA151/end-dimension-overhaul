package io.github.rowena151.endfilm.mixin;

import io.github.rowena151.endfilm.Acting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

/** Lets a scene move the bones of a creature on top of the clip that plays. */
@Mixin(value = GeoModel.class, remap = false)
public class BonesMixin {
    @Inject(method = "handleAnimations", at = @At(value = "INVOKE", target = "Lsoftware/bernie/geckolib/animation/AnimationProcessor;preAnimationSetup(Lsoftware/bernie/geckolib/animation/AnimationState;D)V"))
    private void endfilm$clean(GeoAnimatable who, long id, AnimationState<?> state, float partial, CallbackInfo ci) {
        Acting.clean(this);
    }

    @Inject(method = "handleAnimations", at = @At("TAIL"))
    private void endfilm$bones(GeoAnimatable who, long id, AnimationState<?> state, float partial, CallbackInfo ci) {
        Acting.bones(this, who, ((GeoModel<?>) (Object) this)::getBone);
    }
}
