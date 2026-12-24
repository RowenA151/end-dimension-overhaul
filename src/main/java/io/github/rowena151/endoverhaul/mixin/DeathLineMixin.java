package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.entity.DeathLines;
import net.minecraft.network.chat.Component;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The End's hunters have death messages of their own ({@link DeathLines}). */
@Mixin(DamageSource.class)
public abstract class DeathLineMixin {
    @Inject(method = "getLocalizedDeathMessage", at = @At("HEAD"), cancellable = true)
    private void endoverhaul$ownLine(LivingEntity victim, CallbackInfoReturnable<Component> cir) {
        Component line = DeathLines.of((DamageSource) (Object) this, victim);
        if (line != null) cir.setReturnValue(line);
    }
}
