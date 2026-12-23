package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.entity.PartBoxes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The one place an entity's box changes: a body part passes it on to {@link PartBoxes}. */
@Mixin(Entity.class)
public abstract class EntityPartBoxMixin {
    @Inject(method = "setBoundingBox", at = @At("TAIL"))
    private void endoverhaul$partMoved(AABB box, CallbackInfo ci) {
        if (!(this instanceof PartBoxes.Kept part)) return;
        PartBoxes.Body body = part.endoverhaul$body();
        if (body != null) body.moved(part.endoverhaul$slot(), box);
    }
}
