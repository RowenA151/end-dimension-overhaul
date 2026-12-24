package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.combat.WindUp;
import io.github.rowena151.endoverhaul.enhance.Charging;
import net.minecraft.world.entity.monster.EnderMan;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** An Enderman about to throw a block (endfolk/HurlGoal), or charging a Pinstone, doesn't absent-mindedly set it down first, or pick up another. */
@Mixin(targets = {"net.minecraft.world.entity.monster.EnderMan$EndermanLeaveBlockGoal", "net.minecraft.world.entity.monster.EnderMan$EndermanTakeBlockGoal"})
public abstract class EnderManKeepsBlockMixin {
    @Shadow(remap = false) @Final private EnderMan enderman; // two targets: Mixin takes no remapped shadow then

    @Inject(method = "canUse", at = @At("HEAD"), cancellable = true)
    private void endoverhaul$holdsOn(CallbackInfoReturnable<Boolean> cir) {
        if (WindUp.of(enderman) || Charging.busy(enderman)) cir.setReturnValue(false);
    }
}
