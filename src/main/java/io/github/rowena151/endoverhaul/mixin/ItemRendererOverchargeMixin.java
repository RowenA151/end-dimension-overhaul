package io.github.rowena151.endoverhaul.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexMultiConsumer;
import io.github.rowena151.endoverhaul.client.OverchargeRenderTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** An overcharged item draws the Overcharge shimmer in place of the enchantment glint (T16). Client only. */
@Mixin(ItemRenderer.class)
public abstract class ItemRendererOverchargeMixin {
    @WrapOperation(method = "render(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;ZLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IILnet/minecraft/client/resources/model/BakedModel;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/ItemRenderer;getFoilBufferDirect(Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/renderer/RenderType;ZZ)Lcom/mojang/blaze3d/vertex/VertexConsumer;"))
    private VertexConsumer endoverhaul$shimmerDirect(MultiBufferSource buffers, RenderType type, boolean noEntity, boolean glint, Operation<VertexConsumer> original,
            @Local(argsOnly = true) ItemStack stack) {
        if (!OverchargeRenderTypes.shimmers(stack)) return original.call(buffers, type, noEntity, glint);
        return VertexMultiConsumer.create(buffers.getBuffer(OverchargeRenderTypes.GLINT), buffers.getBuffer(type));
    }

    @WrapOperation(method = "render(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;ZLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IILnet/minecraft/client/resources/model/BakedModel;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/ItemRenderer;getFoilBuffer(Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/renderer/RenderType;ZZ)Lcom/mojang/blaze3d/vertex/VertexConsumer;"))
    private VertexConsumer endoverhaul$shimmer(MultiBufferSource buffers, RenderType type, boolean isItem, boolean glint, Operation<VertexConsumer> original,
            @Local(argsOnly = true) ItemStack stack) {
        if (!OverchargeRenderTypes.shimmers(stack)) return original.call(buffers, type, isItem, glint);
        RenderType shimmer = Minecraft.useShaderTransparency() && type == Sheets.translucentItemSheet() ? OverchargeRenderTypes.GLINT_TRANSLUCENT : OverchargeRenderTypes.GLINT;
        return VertexMultiConsumer.create(buffers.getBuffer(shimmer), buffers.getBuffer(type));
    }
}
