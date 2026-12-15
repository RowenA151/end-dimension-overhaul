package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.shelf.DriftFields;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Arrows and thrown items arc flatter inside a Drift field (DriftFields.projectileGravity). Entity.getGravity is final
 * and the throwables override getDefaultGravity without calling up, so the change goes on the one method they all read.
 * The field answer is kept per projectile and looked up again only every {@code shelf.projectileCheckTicks}; a client's
 * copy keeps what the server last told it.
 */
@Mixin(Entity.class)
public abstract class DriftProjectileGravityMixin implements DriftFields.DriftProjectile {
    @Unique
    private int endoverhaul$driftCheckedAt = Integer.MIN_VALUE;
    @Unique
    private double endoverhaul$driftScale = 1.0;

    @Inject(method = "getGravity", at = @At("RETURN"), cancellable = true)
    private void endoverhaul$driftGravity(CallbackInfoReturnable<Double> cir) {
        double g = cir.getReturnValueD();
        if (g != 0.0) {
            double scaled = DriftFields.projectileGravity((Entity) (Object) this, g);
            if (scaled != g) cir.setReturnValue(scaled);
        }
    }

    @Override
    public int endoverhaul$driftCheckedAt() {
        return endoverhaul$driftCheckedAt;
    }

    @Override
    public double endoverhaul$driftScale() {
        return endoverhaul$driftScale;
    }

    @Override
    public void endoverhaul$setDrift(int at, double scale) {
        endoverhaul$driftCheckedAt = at;
        endoverhaul$driftScale = scale;
    }
}
