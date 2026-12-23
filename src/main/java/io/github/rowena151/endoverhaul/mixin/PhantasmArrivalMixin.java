package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * End's Phantasm moves every player who enters the End to 1280 65 0, whatever brought them, so that vanilla's outer
 * islands come first. In our End that takes away where a portal, a Phase or a trip through the Lattice led, and drops an
 * island there; the outer islands are open from the start anyway. Only that one step of it is left out.
 * Phantasm is optional: skipped when it is absent (@Pseudo) or built differently (require 0).
 */
@Pseudo
@Mixin(targets = "net.lyof.phantasm.setup.ModGameEvents", remap = false)
public abstract class PhantasmArrivalMixin {
    @Inject(method = "onPlayerChangedDimension", remap = false, require = 0, at = @At("HEAD"), cancellable = true)
    private static void endoverhaul$stayWhereTheWayLed(PlayerEvent.PlayerChangedDimensionEvent e, CallbackInfo ci) {
        if (EndOverhaulConfig.keepArrivals()) ci.cancel();
    }
}
