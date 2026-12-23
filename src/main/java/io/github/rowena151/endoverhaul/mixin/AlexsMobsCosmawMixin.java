package io.github.rowena151.endoverhaul.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.rowena151.endoverhaul.compat.AlexsMobsCompat;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A tamed Cosmaw catches its falling owner in the End before the tear sea carries them home.
 * Alex's Mobs is optional: skipped when it is absent (@Pseudo) or built differently (require 0).
 */
@Pseudo
@Mixin(targets = "com.github.alexthe666.alexsmobs.entity.EntityCosmaw$AIPickupOwner", remap = false)
public abstract class AlexsMobsCosmawMixin {
    @WrapOperation(method = "tick", remap = false, require = 0, at = @At(value = "INVOKE", remap = false, target = "Lnet/minecraft/world/entity/LivingEntity;getY()D"))
    private double endoverhaul$catchSooner(LivingEntity owner, Operation<Double> original) {
        return AlexsMobsCompat.fallHeight(owner, original.call(owner));
    }
}
