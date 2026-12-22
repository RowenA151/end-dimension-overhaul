package io.github.rowena151.endoverhaul.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.rowena151.endoverhaul.entity.WyrmShadow;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.monster.Phantom;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A Wyrm-shadow's wings are its own, not a Phantom's. */
@Mixin(Phantom.class)
public abstract class PhantomVoiceMixin {
    @ModifyExpressionValue(method = "tick", at = @At(value = "FIELD",
            target = "Lnet/minecraft/sounds/SoundEvents;PHANTOM_FLAP:Lnet/minecraft/sounds/SoundEvent;"))
    private SoundEvent endoverhaul$flap(SoundEvent vanilla) {
        return (Object) this instanceof WyrmShadow ? ModSounds.WYRM_SHADOW_FLAP.get() : vanilla;
    }
}
