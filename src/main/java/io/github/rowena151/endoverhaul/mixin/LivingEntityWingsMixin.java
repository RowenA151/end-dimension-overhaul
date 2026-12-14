package io.github.rowena151.endoverhaul.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.rowena151.endoverhaul.effect.Ascent;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Potion of Ascent's phantom wings keep a player fall-flying with any chestplate or none, so armour stays on. Added to the item's own answer, so other mods' wings still work. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityWingsMixin {
    @ModifyExpressionValue(method = "updateFallFlying", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;canElytraFly(Lnet/minecraft/world/entity/LivingEntity;)Z"))
    private boolean endoverhaul$wingsCanFly(boolean original) {
        return original || Ascent.hasWings((LivingEntity) (Object) this);
    }

    @ModifyExpressionValue(method = "updateFallFlying", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;elytraFlightTick(Lnet/minecraft/world/entity/LivingEntity;I)Z"))
    private boolean endoverhaul$wingsFlightTick(boolean original) {
        return original || Ascent.hasWings((LivingEntity) (Object) this);
    }
}
