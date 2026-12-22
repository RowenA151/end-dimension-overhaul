package io.github.rowena151.endoverhaul.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.ColorParticleOption;

/** A blossom petal off a Parasol's crown: it swings from side to side as it falls, turning, and lies a moment where it lands. */
public class PetalParticle extends TextureSheetParticle {
    private final float phase, swing, spin;

    protected PetalParticle(ClientLevel level, double x, double y, double z, ColorParticleOption o, SpriteSet sprites) {
        super(level, x, y, z);
        pickSprite(sprites);
        setSize(0.05F, 0.05F);
        phase = random.nextFloat() * 6.28F;
        swing = 0.012F + random.nextFloat() * 0.012F;
        spin = (random.nextBoolean() ? 1 : -1) * (0.03F + random.nextFloat() * 0.05F);
        roll = oRoll = random.nextFloat() * 6.28F;
        gravity = 0;
        friction = 1;
        lifetime = 260 + random.nextInt(120);
        quadSize = 0.1F + random.nextFloat() * 0.06F;
        float shade = 0.85F + random.nextFloat() * 0.15F;
        setColor(o.getRed() * shade, o.getGreen() * shade, o.getBlue() * shade);
    }

    @Override
    public void tick() {
        oRoll = roll;
        if (onGround) {
            if (lifetime - age > 40) lifetime = age + 40;
        } else {
            // fastest at the middle of each swing, slowest at its ends, as a leaf falls
            double s = age * 0.11 + phase;
            xd = Math.cos(s) * swing * 1.6;
            zd = Math.sin(s * 0.7) * swing;
            yd = -0.022 - 0.022 * Math.abs(Math.cos(s));
            roll += spin;
        }
        alpha = Math.min(1, (lifetime - age) / 20.0F);
        super.tick();
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    /** Never darker than a dim lamp's light: blossom has to read against the End's night. */
    @Override
    protected int getLightColor(float partial) {
        int l = super.getLightColor(partial);
        return l & ~0xFFFF | Math.max(l & 0xFFFF, 12 << 4);
    }

    public record Provider(SpriteSet sprites) implements ParticleProvider<ColorParticleOption> {
        @Override
        public Particle createParticle(ColorParticleOption o, ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
            return new PetalParticle(level, x, y, z, o, sprites);
        }
    }
}
