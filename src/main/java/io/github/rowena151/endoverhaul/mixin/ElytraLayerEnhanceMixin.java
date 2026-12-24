package io.github.rowena151.endoverhaul.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.rowena151.endoverhaul.client.EnhanceLook;
import net.minecraft.client.model.ElytraModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.ElytraLayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** An enhanced Elytra shows its enhancement on the wings. Client only. */
@Mixin(ElytraLayer.class)
public abstract class ElytraLayerEnhanceMixin<T extends LivingEntity> {
    @Shadow @Final private ElytraModel<T> elytraModel;

    @Shadow
    public abstract boolean shouldRender(ItemStack stack, T entity);

    @Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V", at = @At("TAIL"))
    private void endoverhaul$enhancement(PoseStack pose, MultiBufferSource buffers, int light, T who, float swing, float amount, float partial, float age, float yaw, float pitch, CallbackInfo ci) {
        if (shouldRender(who.getItemBySlot(EquipmentSlot.CHEST), who)) EnhanceLook.onWings(pose, buffers, who, light, elytraModel);
    }
}
