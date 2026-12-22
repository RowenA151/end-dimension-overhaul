package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.AbstractDragonPhaseInstance;
import net.minecraft.world.entity.boss.enderdragon.phases.DragonTakeoffPhase;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A cluster dragon rises clear of its nest before vanilla's takeoff picks a way out, which ends it 10 blocks off the perch. */
@Mixin(DragonTakeoffPhase.class)
public abstract class DragonTakeoffMixin extends AbstractDragonPhaseInstance {
    @Shadow
    @Nullable
    private Vec3 targetLocation;

    private DragonTakeoffMixin(EnderDragon dragon) {
        super(dragon);
    }

    @Inject(method = "doServerTick", at = @At("HEAD"), cancellable = true)
    private void endoverhaul$rise(CallbackInfo ci) {
        if (!(dragon instanceof ClusterDragon c) || !c.liftingOff()) return;
        targetLocation = c.position().add(0, 20, 0); // vanilla moves a dragon only while its phase has somewhere to go
        ci.cancel();
    }
}
