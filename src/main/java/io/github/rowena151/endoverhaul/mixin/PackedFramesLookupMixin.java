package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.client.PackedFrames;
import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.keyframe.Keyframe;
import software.bernie.geckolib.animation.keyframe.KeyframeLocation;
import software.bernie.geckolib.loading.math.MathValue;

/** GeckoLib adds up the lengths of a clip's keyframes from the first to the one it needs, for every axis of every bone in every frame: {@link PackedFrames#at} need not. */
@Mixin(value = AnimationController.class, remap = false)
abstract class PackedFramesLookupMixin {
    @Inject(method = "getCurrentKeyFrameLocation", at = @At("HEAD"), cancellable = true, require = 0)
    private void endoverhaul$find(List<Keyframe<MathValue>> frames, double tick, CallbackInfoReturnable<KeyframeLocation<Keyframe<MathValue>>> cir) {
        if (frames instanceof PackedFrames packed) cir.setReturnValue(packed.at(tick));
    }
}
