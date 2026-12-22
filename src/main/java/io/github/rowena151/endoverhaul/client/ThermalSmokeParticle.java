package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.config.SkyConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.CampfireSmokeParticle;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** A puff of a Breath Thermal: vanilla's campfire smoke, pale as the End's breath, thickening and thinning out in place of popping in. */
public class ThermalSmokeParticle extends CampfireSmokeParticle {
    private static final float FULL = 0.85F;

    protected ThermalSmokeParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
        super(level, x, y, z, vx, vy, vz, true);
        lifetime = SkyConfig.thermalPuffTicks();
        scale((float) SkyConfig.thermalPuffSize() * (0.6F + 0.8F * random.nextFloat()));
        hasPhysics = false;
        float shade = 0.88F + random.nextFloat() * 0.12F;
        setColor(0.87F * shade, 0.90F * shade, shade); // the sprites are a warm grey: cooled to a pale lilac
        fade();
    }

    @Override
    public void tick() {
        super.tick();
        fade();
    }

    /** Lit by itself: the open sky of the End has no light, and unlit smoke reads as ash. */
    @Override
    protected int getLightColor(float partial) {
        return 0xF000F0;
    }

    /** Opens out as it goes, as smoke does. */
    @Override
    public float getQuadSize(float partial) {
        return quadSize * (0.7F + 0.6F * Math.min(1, (age + partial) / lifetime));
    }

    private void fade() {
        float t = age / (float) lifetime;
        // thin right at the eye, so whoever rides the column sees out of it
        double off = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceTo(new Vec3(x, y, z));
        float near = Mth.clamp((float) (off - 1.5) / 5, 0, 1);
        // and gone where the plain fog would have made it the sky's colour: over the clouds behind it that showed as a string of teal dots
        float far = FarLand.airy() ? 1 : Mth.clamp((1 - (float) off / (Minecraft.getInstance().options.getEffectiveRenderDistance() * 16)) * 4, 0, 1);
        alpha = Math.max(0.01F, FULL * near * far * Mth.clamp(Math.min(t * 6, (1 - t) * 3), 0, 1));
    }

    public record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
            var puff = new ThermalSmokeParticle(level, x, y, z, vx, vy, vz);
            puff.pickSprite(sprites);
            return puff;
        }
    }
}
