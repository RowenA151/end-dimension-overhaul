package io.github.rowena151.endoverhaul.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import io.github.rowena151.endoverhaul.gravity.Upfall;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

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

    /** Crouching is told to the server just before the first higher step: its box must be short by then, or it refuses the step. */
    @Inject(method = "setShiftKeyDown", at = @At("TAIL"))
    private void endoverhaul$crouchAtOnce(boolean down, CallbackInfo ci) {
        if (down && (Object) this instanceof ServerPlayer p && p.getPose() == Pose.STANDING && !p.isPassenger() && Upfall.headDown(p)) p.setPose(Pose.CROUCHING);
    }

    /** A head-down player grows from the ceiling down, on their own client (the server follows its position). */
    @WrapMethod(method = "refreshDimensions")
    private void endoverhaul$growDown(Operation<Void> original) {
        Entity self = (Entity) (Object) this;
        if (!(self instanceof Player p) || !p.isLocalPlayer()) {
            original.call();
            return;
        }
        double sink = Upfall.sink(p, p.getDimensions(p.getPose()).height());
        original.call();
        if (sink > 0) p.setPos(p.getX(), p.getY() - sink, p.getZ());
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
