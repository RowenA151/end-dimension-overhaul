package io.github.rowena151.endoverhaul.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.rowena151.endoverhaul.client.EnhanceLook;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Enhanced armor shows its enhancement on the body, over the armor and under the glint. Client only. */
@Mixin(HumanoidArmorLayer.class)
public abstract class HumanoidArmorEnhanceMixin {
    @Inject(method = "renderArmorPiece(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;ILnet/minecraft/client/model/HumanoidModel;FFFFFF)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;hasFoil()Z"))
    private void endoverhaul$enhancement(PoseStack pose, MultiBufferSource buffers, LivingEntity who, EquipmentSlot slot, int light, HumanoidModel<?> body, float swing, float amount, float partial, float age, float yaw, float pitch,
            CallbackInfo ci, @Local ItemStack stack, @Local Model model) {
        EnhanceLook.onArmor(pose, buffers, who, slot, light, model, stack, body);
    }
}
