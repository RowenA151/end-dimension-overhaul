package io.github.rowena151.endfilm.mixin;

import io.github.rowena151.endfilm.Acting;
import io.github.rowena151.endoverhaul.anim.Anims;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A scene's fact "hold" keeps a creature in one of its clips, whatever it would do by itself. */
@Mixin(value = Anims.class, remap = false)
public class PoseMixin {
    @Inject(method = "tourPose", at = @At("HEAD"), cancellable = true)
    private static void endfilm$held(Entity e, CallbackInfoReturnable<String> ci) {
        String clip = Acting.HELD.get(e.getId());
        if (clip != null) ci.setReturnValue(clip);
    }
}
