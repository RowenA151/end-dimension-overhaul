package io.github.rowena151.endoverhaul.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.rowena151.endoverhaul.aberrant.Aberrant;
import io.github.rowena151.endoverhaul.peeled.Peeled;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.monster.EnderMan;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The Peeled and the Aberrant teleport with sounds of their own. Endermen themselves keep vanilla's. */
@Mixin(EnderMan.class)
public abstract class EnderManVoiceMixin {
    @ModifyExpressionValue(method = "teleport(DDD)Z", at = @At(value = "FIELD",
            target = "Lnet/minecraft/sounds/SoundEvents;ENDERMAN_TELEPORT:Lnet/minecraft/sounds/SoundEvent;"))
    private SoundEvent endoverhaul$teleport(SoundEvent vanilla) {
        if ((Object) this instanceof Peeled) return ModSounds.PEELED_TELEPORT.get();
        return (Object) this instanceof Aberrant ? ModSounds.ABERRANT_BLINK.get() : vanilla;
    }
}
