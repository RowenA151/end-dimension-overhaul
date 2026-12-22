package io.github.rowena151.endoverhaul.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import io.github.rowena151.endoverhaul.gravity.Upfall;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Upfall (gravity/Upfall): with gravity reversed, the ceiling is the ground. A living entity whose gravity is below 0 is
 * on the ground when it bumps into something above it, and its fall counts upward. Runs on both sides, so the client's
 * prediction and the server agree.
 */
@Mixin(Entity.class)
public abstract class UpfallMoveMixin {
    @org.spongepowered.asm.mixin.Unique
    private boolean endoverhaul$flipped() {
        return (Object) this instanceof LivingEntity le && le.getGravity() < 0;
    }

    /** A head-down player's box changes height from the ceiling down, on the side that moves them. */
    @WrapMethod(method = "refreshDimensions")
    private void endoverhaul$growDown(Operation<Void> original) {
        Entity self = (Entity) (Object) this;
        if (!(self instanceof Player p)) {
            original.call();
            return;
        }
        float before = p.getBbHeight();
        original.call();
        double sink = p.isControlledByLocalInstance() ? -Upfall.sink(p, before) : 0;
        if (sink != 0) p.setPos(p.getX(), p.getY() - sink, p.getZ());
    }

    @ModifyArg(method = "move", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;setOnGroundWithMovement(ZLnet/minecraft/world/phys/Vec3;)V"), index = 0)
    private boolean endoverhaul$ceilingIsGround(boolean below) {
        if (!endoverhaul$flipped()) return below;
        Entity self = (Entity) (Object) this;
        return self.verticalCollision && !self.verticalCollisionBelow;
    }

    @ModifyArg(method = "move", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;checkFallDamage(DZLnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;)V"), index = 0)
    private double endoverhaul$fallUpward(double y) {
        return endoverhaul$flipped() ? -y : y;
    }
}
