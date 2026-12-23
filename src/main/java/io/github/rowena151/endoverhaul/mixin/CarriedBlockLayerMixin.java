package io.github.rowena151.endoverhaul.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.rowena151.endoverhaul.client.EndFolkPoses;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.CarriedBlockLayer;
import net.minecraft.world.entity.monster.EnderMan;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The block an Enderman carries goes where its hands go, and is gone from them once it is thrown. */
@Mixin(CarriedBlockLayer.class)
public abstract class CarriedBlockLayerMixin {
    @Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/monster/EnderMan;FFFFFF)V",
            at = @At("HEAD"), cancellable = true)
    private void endoverhaul$letGo(PoseStack pose, MultiBufferSource buffers, int light, EnderMan man, float limbSwing, float limbSwingAmount, float partial, float age, float headYaw, float headPitch, CallbackInfo ci) {
        if (EndFolkPoses.thrown(man, partial)) ci.cancel();
    }

    @Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/monster/EnderMan;FFFFFF)V",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", shift = At.Shift.AFTER))
    private void endoverhaul$inItsHands(PoseStack pose, MultiBufferSource buffers, int light, EnderMan man, float limbSwing, float limbSwingAmount, float partial, float age, float headYaw, float headPitch, CallbackInfo ci) {
        float[] by = EndFolkPoses.blockShift(man, partial);
        if (by != null) pose.translate(0, by[0], by[1]);
    }
}
