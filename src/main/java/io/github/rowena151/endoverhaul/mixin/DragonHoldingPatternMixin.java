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
 * stand) and circles the outer ring like vanilla's dragon does; on patrol it flies its patrol's waypoints instead.
 */
@Mixin(DragonHoldingPatternPhase.class)
public abstract class DragonHoldingPatternMixin extends AbstractDragonPhaseInstance {
    @Shadow
    private boolean clockwise;
    @Shadow
    @org.jetbrains.annotations.Nullable
    private net.minecraft.world.phys.Vec3 targetLocation;
    @Shadow
    @org.jetbrains.annotations.Nullable
    private net.minecraft.world.level.pathfinder.Path currentPath;

    private DragonHoldingPatternMixin(EnderDragon dragon) {
        super(dragon);
    }

    /**
     * A cluster dragon on patrol steers for its patrol's waypoint (ClusterDragon advances it) instead of its circle:
     * vanilla's search for a new target (and the strafes and landings it rolls) waits until the patrol ends, when the
     * far waypoint is dropped so it finds its circle again.
     */
    @org.spongepowered.asm.mixin.injection.Inject(method = "doServerTick", at = @At("HEAD"), cancellable = true)
    private void endoverhaul$patrol(org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        if (!(dragon instanceof ClusterDragon c)) return;
        if (c.takePatrolReset()) {
            targetLocation = null;
            currentPath = null;
        }
        net.minecraft.world.phys.Vec3 patrol = c.patrolTarget();
        if (patrol != null) {
            targetLocation = patrol;
            currentPath = null;
            ci.cancel();
        }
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

    /**
     * A calm cluster dragon (at rest, unprovoked) sees no player to strafe: it only circles, and lands now and then. Nor
     * does one in a fight: its strafes are chosen with its other attacks (DragonAttacks), so they never break into a rest.
     */
    @ModifyVariable(method = "findNewTarget", at = @At("STORE"))
    private net.minecraft.world.entity.player.Player endoverhaul$calm(net.minecraft.world.entity.player.Player player) {
        return dragon instanceof ClusterDragon c && (c.calm() || c.attacks().directs()) ? null : player;
    }
}
