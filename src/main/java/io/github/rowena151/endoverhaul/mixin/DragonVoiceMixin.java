package io.github.rowena151.endoverhaul.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.sound.DragonVoice;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A cluster dragon's growl on the wing is its own, not vanilla's. */
@Mixin(EnderDragon.class)
public abstract class DragonVoiceMixin {
    @ModifyExpressionValue(method = "aiStep", at = @At(value = "FIELD",
            target = "Lnet/minecraft/sounds/SoundEvents;ENDER_DRAGON_GROWL:Lnet/minecraft/sounds/SoundEvent;"))
    private SoundEvent endoverhaul$growl(SoundEvent vanilla) {
        return (Object) this instanceof ClusterDragon d ? DragonVoice.of(d, ModSounds.CLUSTER_DRAGON_GROWL.get()) : vanilla;
    }
}
