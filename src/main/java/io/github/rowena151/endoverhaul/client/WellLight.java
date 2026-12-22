package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.rowena151.endoverhaul.config.LookConfig;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

/** The light that stands over a well as it answers: a soft upright shaft that swells and sinks back, always turned to the eye. */
final class WellLight extends TextureSheetParticle {
    /** Across the shaft: its place from the middle and its brightness. Up it: the same, as shares of its height. */
    private static final float[][] ACROSS = {{-1, 0}, {-0.35F, 0.45F}, {0, 1}, {0.35F, 0.45F}, {1, 0}}, UP = {{0, 0.9F}, {0.15F, 1}, {0.5F, 0.45F}, {1, 0}};
    private final float height, wide;

    WellLight(ClientLevel level, double x, double y, double z, SpriteSet sprites) {
        super(level, x, y, z);
        hasPhysics = false;
        lifetime = LookConfig.WELL_LIGHT_TICKS.i();
        height = LookConfig.WELL_LIGHT_HEIGHT.f();
        wide = LookConfig.WELL_LIGHT_WIDTH.f();
        setBoundingBox(new AABB(x - wide, y, z - wide, x + wide, y + height, z + wide));
        setColor(0xC8 / 255F, 1, 0xF6 / 255F);
        setSprite(sprites.get(0, 1));
    }

    @Override
    public void tick() {
        if (age++ >= lifetime) remove();
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partial) {
        var eye = camera.getPosition();
        float t = Mth.clamp((age + partial) / lifetime, 0, 1), swell = Math.min(1, t * 5) * (1 - Mth.clamp((t - 0.4F) / 0.6F, 0, 1));
        swell = swell * swell * (3 - 2 * swell);
        float strength = LookConfig.WELL_LIGHT.f() * swell;
        if (strength <= 0.003F) return;
        double dx = x - eye.x, dz = z - eye.z, d = Math.sqrt(dx * dx + dz * dz);
        if (d < 0.05) return;
        float sx = (float) (-dz / d) * wide * (0.6F + 0.4F * swell), sz = (float) (dx / d) * wide * (0.6F + 0.4F * swell), tall = height * (0.7F + 0.3F * swell);
        float px = (float) dx, py = (float) (y - eye.y), pz = (float) dz, u = (getU0() + getU1()) / 2, v = (getV0() + getV1()) / 2;
        for (int i = 0; i + 1 < ACROSS.length; i++)
            for (int j = 0; j + 1 < UP.length; j++)
                for (int c = 0; c < 4; c++) {
                    float[] a = ACROSS[i + (c == 1 || c == 2 ? 1 : 0)], h = UP[j + (c >= 2 ? 1 : 0)];
                    buffer.addVertex(px + sx * a[0], py + tall * h[0], pz + sz * a[0]).setUv(u, v).setColor(rCol, gCol, bCol, strength * a[1] * h[1]).setLight(0xF000F0);
                }
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }
}
