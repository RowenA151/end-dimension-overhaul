package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.client.LatticeClient;
import java.util.List;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphics;
import net.neoforged.neoforge.client.gui.GuiLayerManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * In the Lattice only the layers {@link LatticeClient#KEEP_LAYERS} names are drawn, and the events round the game's layers
 * are not sent at all: other mods draw maps and hearts in them, some even in one that was cancelled (Animated Hearts).
 */
@Mixin(value = GuiLayerManager.class, remap = false)
public abstract class GuiInLatticeMixin {
    @Shadow
    @Final
    private List<GuiLayerManager.NamedLayer> layers;

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void endoverhaul$onlyTheSky(GuiGraphics graphics, DeltaTracker partialTick, CallbackInfo ci) {
        if (!LatticeClient.inLattice()) return;
        graphics.pose().pushPose();
        for (var layer : layers) {
            if (LatticeClient.KEEP_LAYERS.contains(layer.name())) layer.layer().render(graphics, partialTick);
            graphics.pose().translate(0.0F, 0.0F, GuiLayerManager.Z_SEPARATION);
        }
        graphics.pose().popPose();
        ci.cancel();
    }
}
