package io.github.rowena151.endoverhaul.mixin;

import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.AbstractDragonPhaseInstance;
import net.minecraft.world.entity.boss.enderdragon.phases.DragonLandingApproachPhase;
import net.minecraft.world.entity.boss.enderdragon.phases.DragonTakeoffPhase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Vanilla's landing and takeoff phases pick flight nodes by coordinates relative to (0, 0). Shift them by the dragon's
 * fight origin so a dragon perched anywhere flies around its own perch. A vanilla dragon's origin is (0, 0): no change.
 */
@Mixin({DragonLandingApproachPhase.class, DragonTakeoffPhase.class})
public abstract class DragonPhaseOriginMixin extends AbstractDragonPhaseInstance {
    private DragonPhaseOriginMixin(EnderDragon dragon) {
        super(dragon);
    }

    @ModifyArg(method = "findNewTarget", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/boss/enderdragon/EnderDragon;findClosestNode(DDD)I"), index = 0)
    private double endoverhaul$nodeX(double x) {
        return x + dragon.getFightOrigin().getX();
    }

    @ModifyArg(method = "findNewTarget", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/boss/enderdragon/EnderDragon;findClosestNode(DDD)I"), index = 2)
    private double endoverhaul$nodeZ(double z) {
        return z + dragon.getFightOrigin().getZ();
    }
}
