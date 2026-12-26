package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.rowena151.endoverhaul.fx.Motes;
import net.minecraft.client.Camera;
import io.github.rowena151.endoverhaul.weather.MoteRiver;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;

/**
 * The weather's glowing motes (T14), full-bright and fading in and out. An ember falls, swaying, and flickers like a
 * spark; a swarm mote given a sideways push swims a Mote Swarm river ({@link MoteRiver}), one given none rises
 * gently (the glint over a mote set down as a light).
 */
public class WeatherParticle extends TextureSheetParticle {
    private final boolean river;
    private final double speed;
    private final float phase;

    protected WeatherParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites, boolean swarm) {
        super(level, x, y, z);
        pickSprite(sprites);
        hasPhysics = false;
        gravity = 0;
        friction = 1.0F;
        phase = random.nextFloat() * 6.28F;
        river = swarm && (vx != 0 || vz != 0);
        speed = Math.hypot(vx, vz);
        xd = vx;
        yd = vy;
        zd = vz;
        lifetime = swarm ? 160 + random.nextInt(100) : 100 + random.nextInt(80);
        quadSize = swarm ? 0.12F + random.nextFloat() * 0.08F : 0.1F + random.nextFloat() * 0.06F;
        alpha = 0;
    }

    @Override
    public void tick() {
        super.tick();
        float t = age / (float) lifetime;
        alpha = Math.min(1.0F, Math.min(t * 6.0F, (1.0F - t) * 4.0F)) * 0.9F;
        if (river) {
            double[] f = MoteRiver.flow(x, z, level.getGameTime());
            xd = f[0] * speed;
            zd = f[1] * speed;
            yd = Math.sin(age * 0.08 + phase) * 0.006;
        } else if (speed > 0) {
            // an ember: a slow sway on its drift
            xd += Math.sin(age * 0.1 + phase) * 0.0015;
            zd += Math.cos(age * 0.09 + phase) * 0.0015;
            if (random.nextInt(4) == 0) alpha *= 0.35F;
        }
    }

    /** Right before the eye it would be a flat blob over half the view: there it fades out. */
    @Override
    public void render(VertexConsumer buffer, Camera camera, float partial) {
        float own = alpha;
        alpha *= Motes.near(Math.sqrt(camera.getPosition().distanceToSqr(x, y, z)));
        if (alpha > 0.004F) super.render(buffer, camera, partial);
        alpha = own;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    protected int getLightColor(float partial) {
        return 0xF000F0;
    }

    public record Provider(SpriteSet sprites, boolean swarm) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
            return new WeatherParticle(level, x, y, z, vx, vy, vz, sprites, swarm);
        }
    }
}
