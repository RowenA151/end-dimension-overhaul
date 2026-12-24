package io.github.rowena151.endoverhaul.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.rowena151.endoverhaul.gravity.Upfall;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Whoever gets off a mount that stands on a ceiling is set down under that ceiling, not on the mount's upper side, in the rock (Upfall). */
@Mixin(LivingEntity.class)
public abstract class UpfallDismountMixin {
    @WrapOperation(method = "dismountVehicle", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;getDismountLocationForPassenger(Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 endoverhaul$offUnderTheCeiling(Entity mount, LivingEntity rider, Operation<Vec3> original) {
        if (!Upfall.headDown(mount)) return original.call(mount, rider);
        return new Vec3(mount.getX(), mount.getBoundingBox().maxY - rider.getBbHeight(), mount.getZ());
    }
}
