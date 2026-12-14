package io.github.rowena151.endoverhaul.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.rowena151.endoverhaul.effect.Ascent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The client's jump-in-the-air check for opening wings: phantom wings count, as on the server. */
@Mixin(LocalPlayer.class)
public abstract class LocalPlayerWingsMixin {
    @ModifyExpressionValue(method = "aiStep", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;canElytraFly(Lnet/minecraft/world/entity/LivingEntity;)Z"))
    private boolean endoverhaul$wingsCanStart(boolean original) {
        return original || Ascent.hasWings((LivingEntity) (Object) this);
    }
}
