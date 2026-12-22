package io.github.rowena151.endoverhaul.mixin;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Upfall (gravity/Upfall): with gravity reversed, a jump pushes away from the ceiling, downward, a field lifts only so fast, and a glide turns upside down. */
@Mixin(LivingEntity.class)
public abstract class UpfallJumpMixin {
    @Inject(method = "jumpFromGround", at = @At("TAIL"))
    private void endoverhaul$jumpDown(CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        Vec3 v = self.getDeltaMovement();
        if (self.getGravity() < 0 && v.y > 0) self.setDeltaMovement(v.x, -v.y, v.z);
    }

    /** The glide's new speed, before it moves: the first speed set in travel's Elytra branch. */
    @ModifyArg(method = "travel", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/world/entity/LivingEntity;setDeltaMovement(Lnet/minecraft/world/phys/Vec3;)V"),
            slice = @Slice(from = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;checkSlowFallDistance()V")))
    private Vec3 endoverhaul$glide(Vec3 vanilla) {
        return io.github.rowena151.endoverhaul.gravity.Upfall.glide((LivingEntity) (Object) this, vanilla);
    }

    @Inject(method = "travel", at = @At("HEAD"))
    private void endoverhaul$steady(Vec3 input, CallbackInfo ci) {
        io.github.rowena151.endoverhaul.gravity.Upfall.steady((LivingEntity) (Object) this);
    }
}
