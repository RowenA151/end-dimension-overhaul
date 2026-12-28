package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.rowena151.endoverhaul.config.LookConfig;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.EndRodParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.world.level.Level;

/** Vanilla's End Rod sparkle, but in the End one that drifts in front of your eyes fades out, instead of filling the view with a cross. */
final class ClearSparkle extends EndRodParticle {
    ClearSparkle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites) {
        super(level, x, y, z, vx, vy, vz, sprites);
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partial) {
        float left = level.dimension() == Level.END ? Haze.left(Haze.off(camera, x, y, z), LookConfig.SPARKLE_CLEAR.get()) : 1;
        if (left <= 0) return;
        float whole = alpha;
        alpha = whole * left;
        super.render(buffer, camera, partial);
        alpha = whole;
    }
}
