package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.config.LookConfig;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.util.FastColor;

/**
 * The void at work (a Rift Gate crossed, a well answering, an altar spent): vanilla's reversed portal mote, which starts
 * unlit and only brightens as it shrinks away, so in the End's dark no one sees it. This one moves the same but is
 * full-bright from the start, larger, and violet to pale ({@code look.spark}).
 */
final class VoidSpark extends TextureSheetParticle {
    private final float size;

    VoidSpark(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites) {
        super(level, x, y, z);
        xd = vx;
        yd = vy;
        zd = vz;
        hasPhysics = false;
        lifetime = Math.max(1, (int) (LookConfig.SPARK_TICKS.i() * (0.75F + random.nextFloat() * 0.5F)));
        size = (float) (LookConfig.SPARK_SIZE.get() * (0.7F + random.nextFloat() * 0.6F));
        quadSize = size;
        int c = FastColor.ARGB32.lerp(random.nextFloat(), LookConfig.SPARK_FROM.i(), LookConfig.SPARK_TO.i());
        setColor((c >> 16 & 255) / 255F, (c >> 8 & 255) / 255F, (c & 255) / 255F);
        pickSprite(sprites);
    }

    @Override
    public void tick() {
        xo = x;
        yo = y;
        zo = z;
        if (age++ >= lifetime) {
            remove();
            return;
        }
        float f = (float) age / lifetime; // like vanilla's: it gathers speed as it goes
        x += xd * f;
        y += yd * f;
        z += zd * f;
        setPos(x, y, z);
    }

    @Override
    public float getQuadSize(float partial) {
        float f = Math.min(1F, (age + partial) / lifetime);
        return size * (1F - f * f);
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
