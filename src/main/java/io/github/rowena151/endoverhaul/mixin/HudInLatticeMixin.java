package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.client.LatticeClient;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.neoforged.neoforge.client.gui.GuiLayerManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** What mods hang on the end of the HUD itself (Fabric's HUD callback, for one) is not drawn in the Lattice; the layers are {@link GuiInLatticeMixin}'s. */
@Mixin(value = Gui.class, priority = 100)
public abstract class HudInLatticeMixin {
    @Shadow
    @Final
    private GuiLayerManager layerManager;

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void endoverhaul$onlyTheSky(GuiGraphics graphics, DeltaTracker partialTick, CallbackInfo ci) {
        if (!LatticeClient.inLattice()) return;
        layerManager.render(graphics, partialTick);
        ci.cancel();
    }
}
