package io.github.rowena151.endfilm.mixin;

import com.mojang.blaze3d.platform.GlUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Without a graphics card the driver tells of a few MB of video memory, or none, whatever there is; Iris then refuses packs with large buffers. */
@Pseudo
@Mixin(targets = "net.irisshaders.iris.gl.IrisRenderSystem", remap = false)
public class IrisMemoryMixin {
    @Inject(method = "getVRAM", at = @At("RETURN"), cancellable = true, require = 0)
    private static void endfilm$memory(CallbackInfoReturnable<Long> cir) {
        if (GlUtil.getRenderer().contains("llvmpipe")) cir.setReturnValue(4L << 30);
    }
}
