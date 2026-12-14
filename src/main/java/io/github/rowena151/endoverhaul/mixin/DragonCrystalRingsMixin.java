package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * Vanilla lets the dragon use the outer node ring only while the singleton fight has crystals ({@code j = 12} skips it
 * otherwise). A cluster dragon asks its own pillars instead, so standing crystals keep it out wide.
 */
@Mixin(EnderDragon.class)
public abstract class DragonCrystalRingsMixin {
    @ModifyConstant(method = {"findClosestNode(DDD)I", "findPath"}, constant = @Constant(intValue = 12))
    private int endoverhaul$firstNode(int vanilla) {
        return (Object) this instanceof ClusterDragon c && c.crystalsAlive() > 0 ? 0 : vanilla;
    }
}
