package io.github.rowena151.endoverhaul.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.rowena151.endoverhaul.client.EndLight;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * More Darkness counts the End as a place without a sky's light and draws all its land black where no lamp shines, over
 * the light {@link EndLight} gives it. Here it only takes a share of that dark ({@code look.light.moreDarkness}), so the
 * End is darker than without it and still readable. More Darkness is optional: skipped when it is absent (@Pseudo) or built differently (require 0).
 */
@Pseudo
@Mixin(targets = "com.payangar.moredarkness.darkness.DarknessCalculator", remap = false)
public abstract class MoreDarknessEndMixin {
    @ModifyReturnValue(method = "darken(III)I", at = @At("RETURN"), remap = false, require = 0)
    private static int endoverhaul$keepEndLight(int dark, int colour, int block, int sky) {
        return EndLight.keep(colour, dark);
    }
}
