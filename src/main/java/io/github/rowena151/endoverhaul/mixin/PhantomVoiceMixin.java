package io.github.rowena151.endoverhaul.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.rowena151.endoverhaul.entity.WyrmShadow;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.sound.MotionSounds;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.monster.Phantom;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A Wyrm-shadow's wings are its own, not a Phantom's. */
@Mixin(Phantom.class)
public abstract class PhantomVoiceMixin {
    @ModifyExpressionValue(method = "tick", at = @At(value = "FIELD",
            target = "Lnet/minecraft/sounds/SoundEvents;PHANTOM_FLAP:Lnet/minecraft/sounds/SoundEvent;"))
    private SoundEvent endoverhaul$flap(SoundEvent vanilla) {
        if (!((Object) this instanceof WyrmShadow shadow)) return vanilla;
        // drawn, its wings sound as they beat (MotionSounds); this clock is for one behind you
        return MotionSounds.drawn(shadow) ? SoundEvents.EMPTY : ModSounds.WYRM_SHADOW_FLAP.get();
    }
}
