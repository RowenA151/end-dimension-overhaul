package io.github.rowena151.endfilm.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.rowena151.endfilm.Director;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lets a scene turn a whole actor about its middle (a tumble, a banked turn), whatever draws it. */
@Mixin(EntityRenderDispatcher.class)
public class EntityTurnMixin {
    @Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;render(Lnet/minecraft/world/entity/Entity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"))
    private void endfilm$turn(Entity entity, double x, double y, double z, float yaw, float partial, PoseStack pose, MultiBufferSource buffer, int light, CallbackInfo ci) {
        Director.turn(entity, pose);
    }
}
