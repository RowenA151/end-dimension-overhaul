package io.github.rowena151.endoverhaul.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;

/** A flake of shed dragon skin (docs/22, the Moult): it sinks slowly, rocking from side to side and turning over as it goes. */
public class SloughFlake extends TextureSheetParticle {
    private final float phase, spin;

    protected SloughFlake(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites) {
        super(level, x, y, z);
        pickSprite(sprites);
        phase = random.nextFloat() * 6.28F;
        spin = (random.nextFloat() - 0.5F) * 0.16F;
        gravity = 0.012F;
        friction = 0.94F;
        xd = vx + (random.nextDouble() - 0.5) * 0.02;
        yd = vy;
        zd = vz + (random.nextDouble() - 0.5) * 0.02;
        lifetime = 140 + random.nextInt(120);
        quadSize = 0.035F + random.nextFloat() * 0.045F;
        roll = oRoll = random.nextFloat() * 6.28F;
        alpha = 0;
    }

    @Override
    public void tick() {
        super.tick();
        xd += Math.cos(age * 0.11 + phase) * 0.0022;
        zd += Math.sin(age * 0.09 + phase) * 0.0022;
        oRoll = roll;
        if (!onGround) roll += spin * (1 + 0.6F * (float) Math.sin(age * 0.11 + phase));
        float t = age / (float) lifetime;
        alpha = 0.85F * Math.min(1, Math.min(t * 8, (1 - t) * 5));
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    /** Pale enough to be seen in the End's dark, without the glow of a mote. */
    @Override
    protected int getLightColor(float partial) {
        int light = super.getLightColor(partial);
        return Math.max(light & 0xFFFF, 0xB0) | Math.max(light >>> 16, 0xB0) << 16;
    }

    public record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
            return new SloughFlake(level, x, y, z, vx, vy, vz, sprites);
        }
    }
}
