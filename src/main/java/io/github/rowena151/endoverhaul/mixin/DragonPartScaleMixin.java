package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import net.minecraft.world.entity.boss.EnderDragonPart;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A smaller cluster dragon (a wild one, {@code wildDragons.renderScale}) places its part hit boxes (head, neck, body,
 * tail, wings) at vanilla's offsets times its scale, about its own position, as its model is drawn scaled about that
 * point; the parts' sizes follow in {@link DragonPartSizeMixin}. Runs on both sides, so hits and knockback match what
 * is drawn.
 */
@Mixin(EnderDragon.class)
public abstract class DragonPartScaleMixin {
    @Inject(method = "tickPart", at = @At("HEAD"), cancellable = true)
    private void endoverhaul$scalePart(EnderDragonPart part, double dx, double dy, double dz, CallbackInfo ci) {
        if (!((Object) this instanceof ClusterDragon d)) return;
        float s = d.renderScale();
        if (s == 1.0F) return;
        part.setPos(d.getX() + dx * s, d.getY() + dy * s, d.getZ() + dz * s);
        ci.cancel();
    }
}
