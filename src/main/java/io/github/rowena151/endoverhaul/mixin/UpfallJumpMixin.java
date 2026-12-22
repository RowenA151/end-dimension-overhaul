package io.github.rowena151.endoverhaul.mixin;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Upfall (gravity/Upfall): with gravity reversed, a jump pushes away from the ceiling, downward, and a field lifts only so fast. */
@Mixin(LivingEntity.class)
public abstract class UpfallJumpMixin {
    @Inject(method = "jumpFromGround", at = @At("TAIL"))
    private void endoverhaul$jumpDown(CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        Vec3 v = self.getDeltaMovement();
        if (self.getGravity() < 0 && v.y > 0) self.setDeltaMovement(v.x, -v.y, v.z);
    }

    @Inject(method = "travel", at = @At("HEAD"))
    private void endoverhaul$steady(Vec3 input, CallbackInfo ci) {
        io.github.rowena151.endoverhaul.gravity.Upfall.steady((LivingEntity) (Object) this);
    }
}
