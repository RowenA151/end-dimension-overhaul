package io.github.rowena151.endoverhaul.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.sound.DragonVoice;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.AbstractDragonPhaseInstance;
import net.minecraft.world.entity.boss.enderdragon.phases.DragonSittingAttackingPhase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The roar a cluster dragon gives on its perch before it breathes is its own. */
@Mixin(DragonSittingAttackingPhase.class)
public abstract class DragonPerchVoiceMixin extends AbstractDragonPhaseInstance {
    private DragonPerchVoiceMixin(EnderDragon dragon) {
        super(dragon);
    }

    @ModifyExpressionValue(method = "doClientTick", at = @At(value = "FIELD",
            target = "Lnet/minecraft/sounds/SoundEvents;ENDER_DRAGON_GROWL:Lnet/minecraft/sounds/SoundEvent;"))
    private SoundEvent endoverhaul$roar(SoundEvent vanilla) {
        return dragon instanceof ClusterDragon ? DragonVoice.of(dragon, ModSounds.CLUSTER_DRAGON_ROAR.get()) : vanilla;
    }
}
