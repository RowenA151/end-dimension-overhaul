package io.github.rowena151.endoverhaul.mixin;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import io.github.rowena151.endoverhaul.client.EndLight;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Creatures in the End are lit from the side its blocks are ({@link EndLight}). */
@Mixin(Lighting.class)
public abstract class LightingEndMixin {
    @Inject(method = "setupLevel", at = @At("TAIL"))
    private static void endoverhaul$endLight(CallbackInfo ci) {
        Vector3f[] lights = EndLight.creatures();
        if (lights != null) RenderSystem.setupLevelDiffuseLighting(lights[0], lights[1]);
    }
}
