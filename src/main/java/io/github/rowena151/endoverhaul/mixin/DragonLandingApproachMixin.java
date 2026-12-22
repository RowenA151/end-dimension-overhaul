package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.AbstractDragonPhaseInstance;
import net.minecraft.world.entity.boss.enderdragon.phases.DragonLandingApproachPhase;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The landing approach comes in opposite the nearest player, measured from (0, 0); measure it from the perch. In a fight a
 * cluster dragon leaves it out: it flew half round the towers first, 12 seconds in which nothing happened, and its own
 * way down (ClusterDragon.glide) starts from anywhere.
 */
@Mixin(DragonLandingApproachPhase.class)
public abstract class DragonLandingApproachMixin extends AbstractDragonPhaseInstance {
    private DragonLandingApproachMixin(EnderDragon dragon) {
        super(dragon);
    }

    @Inject(method = "doServerTick", at = @At("HEAD"), cancellable = true)
    private void endoverhaul$straightDown(CallbackInfo ci) {
        if (!(dragon instanceof ClusterDragon c) || c.calm() || !c.attacks().directs()) return;
        c.getPhaseManager().setPhase(EnderDragonPhase.LANDING);
        ci.cancel();
    }

    @ModifyArg(method = "findNewTarget", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;<init>(DDD)V", ordinal = 0), index = 0)
    private double endoverhaul$playerX(double x) {
        return x - dragon.getFightOrigin().getX();
    }

    @ModifyArg(method = "findNewTarget", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;<init>(DDD)V", ordinal = 0), index = 2)
    private double endoverhaul$playerZ(double z) {
        return z - dragon.getFightOrigin().getZ();
    }
}
