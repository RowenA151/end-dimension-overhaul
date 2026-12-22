package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.config.LookConfig;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** A mote of breath a creature draws in: it gathers speed all the way to the mouth, bending a little, and is gone there. Full-bright, cyan to pale. */
final class DrawnMote extends TextureSheetParticle {
    private final Vec3 from, way, bend;
    private final float size;

    DrawnMote(ClientLevel level, Vec3 from, Vec3 to, SpriteSet sprites) {
        super(level, from.x, from.y, from.z);
        this.from = from;
        way = to.subtract(from);
        double len = way.length();
        bend = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).scale(len * 0.06);
        hasPhysics = false;
        lifetime = 8 + (int) (len * LookConfig.STIR_MOTE_TICKS.get()) + random.nextInt(4);
        size = LookConfig.STIR_MOTE.f() * (0.6F + random.nextFloat() * 0.8F);
        int c = FastColor.ARGB32.lerp(random.nextFloat(), LookConfig.BREATH_FROM.i(), LookConfig.BREATH_TO.i());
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
        double f = (double) age / lifetime, off = Math.sin(f * Math.PI);
        f *= f;
        setPos(from.x + way.x * f + bend.x * off, from.y + way.y * f + bend.y * off, from.z + way.z * f + bend.z * off);
    }

    @Override
    public float getQuadSize(float partial) {
        float f = Math.min(1F, (age + partial) / lifetime);
        // drawn out of whoever is looking, it must not fill their eyes
        var eye = net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        float near = (float) Math.min(1.0, Math.sqrt(eye.distanceToSqr(x, y, z)) / 8.0);
        return size * near * Math.min(1F, f * 5) * Mth.lerp(f, 1.1F, 0.7F);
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
