package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.compat.SpyglassImprovementsCompat;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Spyglass Improvements (optional) zooms with its hotkey from a spyglass worn in a Curios slot, but its check looks only
 * for vanilla's spyglass. Here an Amethyst Spyglass worn there counts too, so Z zooms through it. Which glass the sky
 * then reads (range, First-sight's names) is worked out by {@code sky.Spyglasses}. Skipped when the mod is absent.
 */
@Pseudo
@Mixin(targets = "me.juancarloscp52.spyglass_improvements.neoforge.client.integratons.CuriosIntegration", remap = false)
public abstract class SpyglassImprovementsCuriosMixin {
    @Inject(method = "isPlayerUsingSpyglass", remap = false, require = 0, at = @At("RETURN"), cancellable = true)
    private void endoverhaul$otherGlass(Player player, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && SpyglassImprovementsCompat.wearsOtherGlass(player)) cir.setReturnValue(true);
    }
}
