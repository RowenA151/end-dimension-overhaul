package io.github.rowena151.endoverhaul.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.rowena151.endoverhaul.client.OverchargeRenderTypes;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Overcharged armour, worn, draws the Overcharge shimmer in place of the enchantment glint (T16). Client only. */
@Mixin(HumanoidArmorLayer.class)
public abstract class HumanoidArmorOverchargeMixin {
    @WrapOperation(method = "renderArmorPiece(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;ILnet/minecraft/client/model/HumanoidModel;FFFFFF)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/layers/HumanoidArmorLayer;renderGlint(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/client/model/Model;)V"))
    private void endoverhaul$shimmer(HumanoidArmorLayer<?, ?, ?> layer, PoseStack pose, MultiBufferSource buffers, int light, net.minecraft.client.model.Model model,
            Operation<Void> original, @Local ItemStack stack) {
        if (!OverchargeRenderTypes.shimmers(stack)) {
            original.call(layer, pose, buffers, light, model);
            return;
        }
        model.renderToBuffer(pose, buffers.getBuffer(OverchargeRenderTypes.ARMOR_GLINT), light, OverlayTexture.NO_OVERLAY);
    }
}
