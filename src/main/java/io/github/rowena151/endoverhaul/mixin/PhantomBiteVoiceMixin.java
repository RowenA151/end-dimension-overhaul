package io.github.rowena151.endoverhaul.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.rowena151.endoverhaul.entity.WyrmShadow;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** A Wyrm-shadow's bite plays its own sound in place of the Phantom's (level event 1039). */
@Mixin(targets = "net.minecraft.world.entity.monster.Phantom$PhantomSweepAttackGoal")
public abstract class PhantomBiteVoiceMixin {
    @Shadow
    @Final
    Phantom this$0;

    @WrapOperation(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;levelEvent(ILnet/minecraft/core/BlockPos;I)V"))
    private void endoverhaul$bite(Level level, int event, BlockPos pos, int data, Operation<Void> original) {
        if (this$0 instanceof WyrmShadow s && !s.snapped()) return;
        if (this$0 instanceof WyrmShadow s) s.playSound(ModSounds.WYRM_SHADOW_BITE.get(), 0.8F, 0.9F + s.getRandom().nextFloat() * 0.2F);
        else original.call(level, event, pos, data);
    }
}
