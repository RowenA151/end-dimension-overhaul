package io.github.rowena151.endfilm.mixin;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.SingleQuadParticle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A mote that drifts past right before the lens would fill the picture like a flash: it is not drawn. */
@Mixin(SingleQuadParticle.class)
public class LensParticleMixin {
    private static final double NEAR = 2.5;

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void endfilm$clear(VertexConsumer into, Camera camera, float partial, CallbackInfo ci) {
        if (((Particle) (Object) this).getPos().distanceToSqr(camera.getPosition()) < NEAR * NEAR) ci.cancel();
    }
}
