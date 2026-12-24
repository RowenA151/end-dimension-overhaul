package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.client.PackedFrames;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import software.bernie.geckolib.animation.keyframe.Keyframe;
import software.bernie.geckolib.animation.keyframe.KeyframeStack;
import software.bernie.geckolib.loading.json.typeadapter.BakedAnimationsAdapter;
import software.bernie.geckolib.loading.math.MathValue;

/** Animations are kept as plain numbers from the moment they are read: see {@link PackedFrames}. Another GeckoLib may have no such method: then they stay as they are. */
@Mixin(value = BakedAnimationsAdapter.class, remap = false)
abstract class PackedFramesMixin {
    @Inject(method = "buildKeyframeStack", at = @At("RETURN"), cancellable = true, require = 0)
    private void endoverhaul$pack(CallbackInfoReturnable<KeyframeStack<Keyframe<MathValue>>> cir) {
        cir.setReturnValue(PackedFrames.pack(cir.getReturnValue()));
    }
}
