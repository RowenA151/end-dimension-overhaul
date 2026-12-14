package io.github.rowena151.endoverhaul.mixin;

import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.AbstractDragonPhaseInstance;
import net.minecraft.world.entity.boss.enderdragon.phases.DragonLandingApproachPhase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** The landing approach comes in opposite the nearest player, measured from (0, 0); measure it from the perch. */
@Mixin(DragonLandingApproachPhase.class)
public abstract class DragonLandingApproachMixin extends AbstractDragonPhaseInstance {
    private DragonLandingApproachMixin(EnderDragon dragon) {
        super(dragon);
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
