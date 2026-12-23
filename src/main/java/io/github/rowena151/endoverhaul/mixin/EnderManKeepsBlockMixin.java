package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.combat.WindUp;
import net.minecraft.world.entity.monster.EnderMan;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** An Enderman about to throw a block (endfolk/HurlGoal) doesn't absent-mindedly set it down first. */
@Mixin(targets = "net.minecraft.world.entity.monster.EnderMan$EndermanLeaveBlockGoal")
public abstract class EnderManKeepsBlockMixin {
    @Shadow @Final private EnderMan enderman;

    @Inject(method = "canUse", at = @At("HEAD"), cancellable = true)
    private void endoverhaul$holdsOn(CallbackInfoReturnable<Boolean> cir) {
        if (enderman.getCarriedBlock() != null && WindUp.of(enderman)) cir.setReturnValue(false);
    }
}
