package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.AbstractDragonPhaseInstance;
import net.minecraft.world.entity.boss.enderdragon.phases.DragonHoldingPatternPhase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * The holding pattern reads its crystal count and its circling ring from the singleton fight, which a cluster dragon
 * does not have. A cluster dragon counts the crystals on its own pillars (it lands and strafes less often while they
 * stand) and circles the outer ring like vanilla's dragon does.
 */
@Mixin(DragonHoldingPatternPhase.class)
public abstract class DragonHoldingPatternMixin extends AbstractDragonPhaseInstance {
    @Shadow
    private boolean clockwise;

    private DragonHoldingPatternMixin(EnderDragon dragon) {
        super(dragon);
    }

    /** {@code int i = fight == null ? 0 : fight.getCrystalsAlive()}: the first int stored in the method, and only that store. */
    @ModifyVariable(method = "findNewTarget", at = @At(value = "STORE", ordinal = 0), ordinal = 0, allow = 1)
    private int endoverhaul$crystals(int vanilla) {
        return dragon instanceof ClusterDragon c ? c.crystalsAlive() : vanilla;
    }

    /** Vanilla without a fight folds the target into the inner ring; a cluster dragon keeps to the outer one. */
    @ModifyArg(method = "findNewTarget", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/boss/enderdragon/EnderDragon;findPath(IILnet/minecraft/world/level/pathfinder/Node;)Lnet/minecraft/world/level/pathfinder/Path;"),
            index = 1)
    private int endoverhaul$outerRing(int vanilla) {
        if (!(dragon instanceof ClusterDragon c)) return vanilla;
        return Math.floorMod(c.findClosestNode() + (clockwise ? 1 : -1), 12);
    }
}
