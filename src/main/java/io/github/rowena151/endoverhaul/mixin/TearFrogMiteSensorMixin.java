package io.github.rowena151.endoverhaul.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.rowena151.endoverhaul.pond.TearFrog;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.sensing.FrogAttackablesSensor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A Tear Frog's sensor also finds Endermites (T11); vanilla frogs' food tag is left alone. */
@Mixin(FrogAttackablesSensor.class)
public abstract class TearFrogMiteSensorMixin {
    @WrapOperation(method = "isMatchingEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/animal/frog/Frog;canEat(Lnet/minecraft/world/entity/LivingEntity;)Z"))
    private boolean endoverhaul$mites(LivingEntity target, Operation<Boolean> original, LivingEntity attacker, LivingEntity sensed) {
        return TearFrog.eatsExtra(attacker, target) || original.call(target);
    }
}
