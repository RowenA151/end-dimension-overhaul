package io.github.rowena151.endoverhaul.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.rowena151.endoverhaul.peeled.Peeled;
import net.minecraft.world.entity.monster.EnderMan;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A Peeled has lost the knack of dodging (it no longer teleports), so a projectile hits it like any other blow: its
 * EnderMan.hurt takes the plain-damage branch, not the dodge-and-refuse one. A splash potion counts as a projectile here
 * too, so Splash Harming hurts it.
 */
@Mixin(EnderMan.class)
public abstract class PeeledProjectileMixin {
    // ModifyExpressionValue, not Redirect: it chains with any other mod's change to the same call.
    @ModifyExpressionValue(method = "hurt", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/damagesource/DamageSource;is(Lnet/minecraft/tags/TagKey;)Z"))
    private boolean endoverhaul$peeledTakesProjectiles(boolean projectile) {
        return projectile && !((Object) this instanceof Peeled);
    }

    @ModifyExpressionValue(method = "hurt", at = @At(value = "CONSTANT", args = "classValue=net/minecraft/world/entity/projectile/ThrownPotion", ordinal = 0))
    private boolean endoverhaul$peeledTakesPotions(boolean potion) {
        return potion && !((Object) this instanceof Peeled);
    }
}
