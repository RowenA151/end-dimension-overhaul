package io.github.rowena151.endoverhaul.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.rowena151.endoverhaul.effect.Ascent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A player under Potion of Ascent may open phantom wings (jump in the air) without an elytra. */
@Mixin(Player.class)
public abstract class PlayerWingsMixin {
    @ModifyExpressionValue(method = "tryToStartFallFlying", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;canElytraFly(Lnet/minecraft/world/entity/LivingEntity;)Z"))
    private boolean endoverhaul$wingsCanStart(boolean original) {
        return original || Ascent.hasWings((LivingEntity) (Object) this);
    }
}
