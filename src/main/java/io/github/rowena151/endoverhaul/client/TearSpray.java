package io.github.rowena151.endoverhaul.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;

/** A drop of the tear sea thrown up by something breaking its surface: lit from inside, it arcs and falls back in. */
final class TearSpray extends TextureSheetParticle {
    TearSpray(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites) {
        super(level, x, y, z);
        xd = vx;
        yd = vy;
        zd = vz;
        hasPhysics = false;
        gravity = 0.75F;
        friction = 0.985F;
        lifetime = 22 + random.nextInt(18);
        quadSize = 0.1F + random.nextFloat() * 0.15F;
        float pale = random.nextFloat();
        setColor(0.25F + 0.55F * pale, 0.85F + 0.15F * pale, 0.8F + 0.16F * pale); // the tears' own cyan, to nearly white
        pickSprite(sprites);
    }

    @Override
    public float getQuadSize(float partial) {
        float t = Math.min(1, (age + partial) / lifetime);
        return quadSize * (1 - t * t);
    }

    @Override
    protected int getLightColor(float partial) {
        return 0xF000F0;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_OPAQUE;
    }
}
