package io.github.rowena151.endoverhaul.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.rowena151.endoverhaul.pinstone.Dodge;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.monster.EnderMan;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * An Enderman dodges a shot by teleporting, so one that can't teleport can't dodge ({@link Dodge}): a projectile then hits
 * it like any other blow, by EnderMan.hurt's plain-damage branch, not the dodge-and-refuse one. A splash potion counts as
 * a projectile here too, so Splash Harming hurts it.
 */
@Mixin(EnderMan.class)
public abstract class EnderManDodgeMixin {
    // ModifyExpressionValue, not Redirect: it chains with any other mod's change to the same call.
    @ModifyExpressionValue(method = "hurt", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/damagesource/DamageSource;is(Lnet/minecraft/tags/TagKey;)Z"))
    private boolean endoverhaul$takesProjectiles(boolean projectile, @Local(argsOnly = true) DamageSource source) {
        return projectile && Dodge.can((EnderMan) (Object) this, source.getDirectEntity());
    }

    /** Nor does it jump away hurt from a shot that pins but has no shooter (a dispenser's): the tip only takes hold after the blow. */
    @WrapOperation(method = "hurt", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/monster/EnderMan;teleport()Z", ordinal = 0))
    private boolean endoverhaul$staysHurt(EnderMan man, Operation<Boolean> teleport, @Local(argsOnly = true) DamageSource source) {
        return Dodge.can(man, source.getDirectEntity()) && teleport.call(man);
    }

    @ModifyExpressionValue(method = "hurt", at = @At(value = "CONSTANT", args = "classValue=net/minecraft/world/entity/projectile/ThrownPotion", ordinal = 0))
    private boolean endoverhaul$takesPotions(boolean potion, @Local(argsOnly = true) DamageSource source) {
        return potion && Dodge.can((EnderMan) (Object) this, source.getDirectEntity());
    }
}
