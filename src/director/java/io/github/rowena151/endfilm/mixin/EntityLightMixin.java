package io.github.rowena151.endfilm.mixin;

import io.github.rowena151.endfilm.Director;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** An actor's {@code light}: at least that much lamp light falls on it, as from the lantern it carries. */
@Mixin(EntityRenderDispatcher.class)
public class EntityLightMixin {
    @Inject(method = "getPackedLightCoords", at = @At("RETURN"), cancellable = true)
    private void endfilm$light(Entity entity, float partial, CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(Director.lit(entity, cir.getReturnValue()));
    }
}
