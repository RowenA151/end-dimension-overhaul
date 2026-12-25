package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.client.LatticeClient;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Pop-ups (advancements, recipes) wait for the end of a ride through the Lattice: they stay queued and show on arrival. */
@Mixin(ToastComponent.class)
public abstract class ToastsInLatticeMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void endoverhaul$waitOutTheRide(GuiGraphics graphics, CallbackInfo ci) {
        if (LatticeClient.inLattice()) ci.cancel();
    }
}
