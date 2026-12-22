package io.github.rowena151.endoverhaul.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;

/** A bubble in the open air: thrown out, it slows, wobbles upward and pops at a time of its own. Cyan to pale, lit from within. */
public class SkyBubbleParticle extends TextureSheetParticle {
    private static final int POP = 5;
    private final SpriteSet sprites;
    private final float sway = random.nextFloat() * Mth.TWO_PI, size;

    private SkyBubbleParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites) {
        super(level, x, y, z);
        this.sprites = sprites;
        xd = vx;
        yd = vy;
        zd = vz;
        hasPhysics = false;
        lifetime = 16 + random.nextInt(34);
        size = 0.045F + random.nextFloat() * 0.065F;
        quadSize = size;
        float pale = random.nextFloat();
        setColor(Mth.lerp(pale, 0.45F, 0.9F), 1.0F, Mth.lerp(pale, 0.92F, 0.98F));
        setSprite(sprites.get(0, 5));
    }

    @Override
    public void tick() {
        xo = x;
        yo = y;
        zo = z;
        int left = lifetime - age++;
        if (left <= 0) {
            remove();
            return;
        }
        if (left <= POP) { // popping where it is
            setSprite(sprites.get(1 + POP - left, 5));
            quadSize = size * 1.5F;
            return;
        }
        xd = xd * 0.86 + Math.sin(sway + age * 0.35) * 0.0035;
        zd = zd * 0.86 + Math.cos(sway + age * 0.31) * 0.0035;
        yd = yd * 0.86 + 0.0055;
        move(xd, yd, zd);
    }

    @Override
    public float getQuadSize(float partial) {
        return quadSize * Math.min(1, (age + partial) / 3);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    protected int getLightColor(float partial) {
        return 0xF000F0;
    }

    public record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
            return new SkyBubbleParticle(level, x, y, z, vx, vy, vz, sprites);
        }
    }
}
