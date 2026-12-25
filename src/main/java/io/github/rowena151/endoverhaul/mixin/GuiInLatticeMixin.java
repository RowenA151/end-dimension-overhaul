package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.client.LatticeClient;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphics;
import net.neoforged.neoforge.client.gui.GuiLayerManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * In the Lattice only the layers {@link LatticeClient} keeps are drawn: the events round them, in which other mods draw maps
 * and the like, are not sent, since the one after them can't be cancelled.
 */
@Mixin(value = GuiLayerManager.class, remap = false)
public abstract class GuiInLatticeMixin {
    @Shadow
    private void renderInner(GuiGraphics graphics, DeltaTracker partialTick) {}

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void endoverhaul$onlyTheSky(GuiGraphics graphics, DeltaTracker partialTick, CallbackInfo ci) {
        if (!LatticeClient.inLattice()) return;
        renderInner(graphics, partialTick);
        ci.cancel();
    }
}
