package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.compat.IrisPlain;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The Lattice is drawn without a shader pack, whichever is on: a pack takes it for the Overworld and lays its own haze and
 * clouds over it (Better Voxels). Iris is not compiled against: with none, or one that works some other way, this does nothing.
 */
@Pseudo
@Mixin(targets = "net.irisshaders.iris.Iris", remap = false)
public abstract class IrisLatticeMixin {
    @Inject(method = "createPipeline", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void endoverhaul$plainLattice(@Coerce Object dimension, CallbackInfoReturnable<Object> ci) {
        if (!"endoverhaul:lattice".equals(String.valueOf(dimension))) return;
        Object plain = IrisPlain.pipeline();
        if (plain != null) ci.setReturnValue(plain);
    }
}
