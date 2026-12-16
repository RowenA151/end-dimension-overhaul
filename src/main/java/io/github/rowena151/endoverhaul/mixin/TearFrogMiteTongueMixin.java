package io.github.rowena151.endoverhaul.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.rowena151.endoverhaul.pond.TearFrog;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.entity.animal.frog.ShootTongue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A Tear Frog's tongue also takes Endermites (T11). */
@Mixin(ShootTongue.class)
public abstract class TearFrogMiteTongueMixin {
    @WrapOperation(method = "checkExtraStartConditions(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/animal/frog/Frog;)Z",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/animal/frog/Frog;canEat(Lnet/minecraft/world/entity/LivingEntity;)Z"))
    private boolean endoverhaul$mites(LivingEntity target, Operation<Boolean> original, ServerLevel level, Frog owner) {
        return TearFrog.eatsExtra(owner, target) || original.call(target);
    }
}
