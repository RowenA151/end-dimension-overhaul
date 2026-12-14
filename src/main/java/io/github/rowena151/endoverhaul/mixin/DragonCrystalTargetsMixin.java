package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.AbstractDragonPhaseInstance;
import net.minecraft.world.entity.boss.enderdragon.phases.DragonStrafePlayerPhase;
import net.minecraft.world.entity.boss.enderdragon.phases.DragonTakeoffPhase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Takeoff and strafing send vanilla's dragon to the outer ring while crystals stand; a cluster dragon counts its own. */
@Mixin({DragonTakeoffPhase.class, DragonStrafePlayerPhase.class})
public abstract class DragonCrystalTargetsMixin extends AbstractDragonPhaseInstance {
    private DragonCrystalTargetsMixin(EnderDragon dragon) {
        super(dragon);
    }

    @ModifyArg(method = {"findNewTarget"}, at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/world/entity/boss/enderdragon/EnderDragon;findPath(IILnet/minecraft/world/level/pathfinder/Node;)Lnet/minecraft/world/level/pathfinder/Path;"),
            index = 1)
    private int endoverhaul$outerRing(int vanilla) {
        return dragon instanceof ClusterDragon c && c.crystalsAlive() > 0 ? Math.floorMod(vanilla, 12) : vanilla;
    }
}
