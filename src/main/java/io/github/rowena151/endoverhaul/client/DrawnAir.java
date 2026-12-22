package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.config.LookConfig;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.util.FastColor;

/**
 * A mote of air a Breath Grazer sucks in: it gathers speed all the way to the mouth and is gone there. The "speed" it is
 * spawned with is how far off the mouth is. Full-bright, in the breath's cyan to pale; or in a void spark's violet, for
 * what other creatures pull into themselves.
 */
final class DrawnAir extends TextureSheetParticle {
    private final double fromX, fromY, fromZ;
    private final float size;

    DrawnAir(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, SpriteSet sprites, int one, int other) {
        super(level, x, y, z);
        fromX = x;
        fromY = y;
        fromZ = z;
        xd = dx;
        yd = dy;
        zd = dz;
        hasPhysics = false;
        lifetime = 8 + (int) (Math.sqrt(dx * dx + dy * dy + dz * dz) * 1.2) + random.nextInt(3);
        size = 0.05F + random.nextFloat() * 0.06F;
        alpha = 0.75F;
        int c = FastColor.ARGB32.lerp(random.nextFloat(), one, other);
        setColor((c >> 16 & 255) / 255F, (c >> 8 & 255) / 255F, (c & 255) / 255F);
        pickSprite(sprites);
    }

    static DrawnAir breath(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, SpriteSet sprites) {
        return new DrawnAir(level, x, y, z, dx, dy, dz, sprites, LookConfig.BREATH_FROM.i(), LookConfig.BREATH_TO.i());
    }

    static DrawnAir spark(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, SpriteSet sprites) {
        return new DrawnAir(level, x, y, z, dx, dy, dz, sprites, LookConfig.SPARK_FROM.i(), LookConfig.SPARK_TO.i());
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
        double f = (double) age / lifetime;
        f *= f;
        setPos(fromX + xd * f, fromY + yd * f, fromZ + zd * f);
    }

    @Override
    public float getQuadSize(float partial) {
        float f = Math.min(1F, (age + partial) / lifetime);
        return size * Math.min(1F, f * 5) * (1.15F - 0.5F * f);
    }

    @Override
    protected int getLightColor(float partial) {
        return 0xF000F0;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }
}
