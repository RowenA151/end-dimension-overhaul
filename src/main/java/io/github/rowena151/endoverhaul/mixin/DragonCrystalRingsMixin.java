package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * Vanilla lets the dragon use the outer node ring only while the singleton fight has crystals ({@code j = 12} skips it
 * otherwise). A cluster dragon asks its own pillars instead, so standing crystals keep it out wide. It also heals from
 * its own scattered pillars (see {@link #endoverhaul$crystalReach}).
 */
@Mixin(EnderDragon.class)
public abstract class DragonCrystalRingsMixin {
    @ModifyConstant(method = {"findClosestNode(DDD)I", "findPath"}, constant = @Constant(intValue = 12))
    private int endoverhaul$firstNode(int vanilla) {
        return (Object) this instanceof ClusterDragon c && c.crystalsAlive() > 0 ? 0 : vanilla;
    }

    /**
     * Vanilla heals from a crystal within 32 blocks; a cluster dragon's pillars scatter up to {@code pillarRingMax} from
     * its perch while it circles within 60 of it, so it reaches as far as its farthest pillar can be.
     */
    @ModifyConstant(method = "checkCrystals", constant = @Constant(doubleValue = 32.0))
    private double endoverhaul$crystalReach(double vanilla) {
        return (Object) this instanceof ClusterDragon ? ClusterDragon.crystalReach() : vanilla;
    }

    /** Heal-spill XP (docs/05): each time a crystal mends a cluster dragon, a little XP spills round that pillar. */
    @Inject(method = "checkCrystals", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/boss/enderdragon/EnderDragon;setHealth(F)V", shift = At.Shift.AFTER))
    private void endoverhaul$healSpill(CallbackInfo ci) {
        EnderDragon self = (EnderDragon) (Object) this;
        if (self instanceof ClusterDragon c && self.level() instanceof net.minecraft.server.level.ServerLevel server) c.spillHealXp(server, self.nearestCrystal);
    }
}
