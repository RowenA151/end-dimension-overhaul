package io.github.rowena151.endoverhaul.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.rowena151.endoverhaul.client.EnhanceLook;
import io.github.rowena151.endoverhaul.enhance.Enhancements;
import javax.annotation.Nullable;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Enhanced gear shows its enhancements, whatever model it is drawn with and whoever draws it: Sodium and Fabric's renderer draw
 * some models themselves and leave the method halfway (every item, with Continuity's glowing textures). So the item's place is
 * noted before that, and the look is drawn once the method is done. Client only.
 */
@Mixin(ItemRenderer.class)
public abstract class ItemRendererEnhanceMixin {
    @Unique
    @Nullable
    private PoseStack.Pose endoverhaul$place;
    @Unique
    @Nullable
    private BakedModel endoverhaul$model;

    @WrapMethod(method = "render(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;ZLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IILnet/minecraft/client/resources/model/BakedModel;)V")
    private void endoverhaul$enhancements(ItemStack stack, ItemDisplayContext ctx, boolean left, PoseStack pose, MultiBufferSource buffers, int light, int overlay, BakedModel model, Operation<Void> original) {
        if (Enhancements.on(stack).all().isEmpty()) {
            original.call(stack, ctx, left, pose, buffers, light, overlay, model);
            return;
        }
        PoseStack.Pose outerPlace = endoverhaul$place; // an item drawn inside another one
        BakedModel outerModel = endoverhaul$model;
        endoverhaul$place = null;
        original.call(stack, ctx, left, pose, buffers, light, overlay, model);
        PoseStack.Pose place = endoverhaul$place;
        BakedModel drawn = endoverhaul$model;
        endoverhaul$place = outerPlace;
        endoverhaul$model = outerModel;
        if (place == null || drawn == null) return;
        ((PoseStackAccessor) pose).endoverhaul$poses().addLast(place);
        EnhanceLook.onItem(stack, ctx, pose, buffers, light, overlay, drawn);
        pose.popPose();
    }

    @Inject(method = "render(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;ZLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IILnet/minecraft/client/resources/model/BakedModel;)V",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V", shift = At.Shift.AFTER))
    private void endoverhaul$note(ItemStack stack, ItemDisplayContext ctx, boolean left, PoseStack pose, MultiBufferSource buffers, int light, int overlay, BakedModel model, CallbackInfo ci) {
        if (Enhancements.on(stack).all().isEmpty()) return;
        endoverhaul$place = pose.last().copy();
        endoverhaul$model = model;
    }
}
