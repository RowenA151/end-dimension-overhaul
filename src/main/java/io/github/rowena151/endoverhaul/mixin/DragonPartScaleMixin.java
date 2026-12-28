package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import net.minecraft.world.entity.boss.EnderDragonPart;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A cluster dragon's part hit boxes (head, neck, body, legs, tail, wings) lie on what is drawn of it in the pose it is in
 * ({@link io.github.rowena151.endoverhaul.dragon.DragonBoxes}), not at vanilla's offsets, which are a flying vanilla
 * dragon's in every pose. Their sizes follow in {@link DragonPartSizeMixin}. Runs on both sides.
 */
@Mixin(EnderDragon.class)
public abstract class DragonPartScaleMixin {
    @Inject(method = "tickPart", at = @At("HEAD"), cancellable = true)
    private void endoverhaul$layPart(EnderDragonPart part, double dx, double dy, double dz, CallbackInfo ci) {
        if (!((Object) this instanceof ClusterDragon d)) return;
        if (part == d.getSubEntities()[io.github.rowena151.endoverhaul.dragon.DragonBoxes.Part.BODY.ordinal()]) d.layParts(); // the first of a tick
        ci.cancel();
    }
}
