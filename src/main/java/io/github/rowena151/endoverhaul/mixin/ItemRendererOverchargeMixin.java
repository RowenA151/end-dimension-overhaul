package io.github.rowena151.endoverhaul.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexMultiConsumer;
import io.github.rowena151.endoverhaul.client.OverchargeRenderTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * An overcharged item draws the Overcharge shimmer in place of the enchantment glint (T16). It is put in where the glint is
 * asked for, not where the item renderer asks: Sodium and Fabric's renderer draw some models themselves, and ask there too. Client only.
 */
@Mixin(ItemRenderer.class)
public abstract class ItemRendererOverchargeMixin {
    /** Whether the item being drawn right now shimmers. Items are only drawn on the render thread. */
    @Unique
    private static boolean endoverhaul$shimmers;

    @WrapMethod(method = "render(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;ZLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IILnet/minecraft/client/resources/model/BakedModel;)V")
    private void endoverhaul$whatShimmers(ItemStack stack, ItemDisplayContext ctx, boolean left, PoseStack pose, MultiBufferSource buffers, int light, int overlay, BakedModel model, Operation<Void> original) {
        boolean outer = endoverhaul$shimmers;
        endoverhaul$shimmers = OverchargeRenderTypes.shimmers(stack);
        try {
            original.call(stack, ctx, left, pose, buffers, light, overlay, model);
        } finally {
            endoverhaul$shimmers = outer;
        }
    }

    @Inject(method = "getFoilBufferDirect", at = @At("HEAD"), cancellable = true)
    private static void endoverhaul$shimmerDirect(MultiBufferSource buffers, RenderType type, boolean noEntity, boolean glint, CallbackInfoReturnable<VertexConsumer> cir) {
        if (endoverhaul$shimmers && noEntity) cir.setReturnValue(VertexMultiConsumer.create(buffers.getBuffer(OverchargeRenderTypes.GLINT), buffers.getBuffer(type)));
    }

    @Inject(method = "getFoilBuffer", at = @At("HEAD"), cancellable = true)
    private static void endoverhaul$shimmer(MultiBufferSource buffers, RenderType type, boolean isItem, boolean glint, CallbackInfoReturnable<VertexConsumer> cir) {
        if (!endoverhaul$shimmers || !isItem) return;
        RenderType shimmer = Minecraft.useShaderTransparency() && type == Sheets.translucentItemSheet() ? OverchargeRenderTypes.GLINT_TRANSLUCENT : OverchargeRenderTypes.GLINT;
        cir.setReturnValue(VertexMultiConsumer.create(buffers.getBuffer(shimmer), buffers.getBuffer(type)));
    }
}
