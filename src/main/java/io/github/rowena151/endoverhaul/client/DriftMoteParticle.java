package io.github.rowena151.endoverhaul.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.ColorParticleOption;

/** A mote of living light (kelp, pods, Duskcap spores, the fen's breath): full bright, wandering on slow water, dimming and brightening as it goes. */
public class DriftMoteParticle extends TextureSheetParticle {
    private final double driftX, driftY, driftZ;
    private final float phase;

    protected DriftMoteParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, ColorParticleOption o, SpriteSet sprites) {
        super(level, x, y, z);
        pickSprite(sprites);
        hasPhysics = false;
        gravity = 0;
        friction = 1;
        driftX = vx;
        driftY = vy;
        driftZ = vz;
        phase = random.nextFloat() * 6.28F;
        lifetime = 120 + random.nextInt(100);
        quadSize = 0.04F + random.nextFloat() * 0.05F;
        setColor(o.getRed(), o.getGreen(), o.getBlue());
        alpha = 0;
    }

    @Override
    public void tick() {
        double s = age * 0.05 + phase;
        xd = driftX + Math.sin(s) * 0.008;
        yd = driftY + Math.sin(s * 1.7) * 0.004;
        zd = driftZ + Math.cos(s * 0.8) * 0.008;
        super.tick();
        float t = age / (float) lifetime, glow = 0.7F + 0.3F * (float) Math.sin(age * 0.17F + phase);
        alpha = Math.max(0, Math.min(1, Math.min(t * 8, (1 - t) * 4))) * glow;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    protected int getLightColor(float partial) {
        return 0xF000F0;
    }

    public record Provider(SpriteSet sprites) implements ParticleProvider<ColorParticleOption> {
        @Override
        public Particle createParticle(ColorParticleOption o, ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
            return new DriftMoteParticle(level, x, y, z, vx, vy, vz, o, sprites);
        }
    }
}
