package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.client.EndFolkPoses;
import net.minecraft.client.model.EndermanModel;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** An Enderman's gestures (endfolk/Gestures) over its model's own pose. */
@Mixin(EndermanModel.class)
public abstract class EndermanModelPoseMixin<T extends LivingEntity> {
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void endoverhaul$gesture(T who, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch, CallbackInfo ci) {
        EndFolkPoses.afterVanilla((EndermanModel<?>) (Object) this, who, age - who.tickCount);
    }
}
