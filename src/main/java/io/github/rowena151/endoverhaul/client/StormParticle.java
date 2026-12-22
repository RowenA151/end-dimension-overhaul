package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * A Dragon Storm's particles ({@link StormGround}), both drawn as a streak along the way they move, turned to the camera:
 * dust the wind carries (lit by the world, stopped by blocks) and a strike's sparks (full-bright, arcing down again).
 */
public class StormParticle extends TextureSheetParticle {
    private final boolean spark;

    protected StormParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites, boolean spark) {
        super(level, x, y, z);
        this.spark = spark;
        pickSprite(sprites);
        setSize(0.05F, 0.05F);
        xd = vx;
        yd = vy;
        zd = vz;
        friction = spark ? 0.93F : 0.99F;
        gravity = spark ? 0.35F : 0.05F;
        lifetime = spark ? 10 + random.nextInt(10) : 22 + random.nextInt(20);
        quadSize = spark ? 0.05F + random.nextFloat() * 0.03F : 0.05F + random.nextFloat() * 0.06F;
        alpha = spark ? 1 : 0;
    }

    @Override
    public void tick() {
        super.tick();
        float t = age / (float) lifetime;
        alpha = spark ? Math.min(1, (1 - t) * 2.5F) : Math.min(1, Math.min(t * 5, (1 - t) * 3)) * 0.8F;
        // Dust caught against a wall or fallen to the ground is done; a spark just winks out where it lands.
        if (onGround || !spark && xd * xd + zd * zd < 1.0E-4) remove();
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partial) {
        Vec3 cam = camera.getPosition();
        Vec3 at = new Vec3(Mth.lerp(partial, xo, x) - cam.x, Mth.lerp(partial, yo, y) - cam.y, Mth.lerp(partial, zo, z) - cam.z);
        Vec3 way = new Vec3(xd, yd, zd);
        double speed = way.length();
        if (speed < 1.0E-4) return;
        double half = quadSize + speed * (spark ? 0.9 : 1.4);
        Vec3 along = way.scale(half / speed), side = along.cross(at);
        if (side.lengthSqr() < 1.0E-8) return; // flying straight at the eye
        side = side.normalize().scale(quadSize);
        int light = getLightColor(partial);
        // Wound to face the eye (particles are drawn with their backs culled).
        vertex(buffer, at.add(along).subtract(side), getU1(), getV1(), light);
        vertex(buffer, at.add(along).add(side), getU1(), getV0(), light);
        vertex(buffer, at.subtract(along).add(side), getU0(), getV0(), light);
        vertex(buffer, at.subtract(along).subtract(side), getU0(), getV1(), light);
    }

    private void vertex(VertexConsumer buffer, Vec3 p, float u, float v, int light) {
        buffer.addVertex((float) p.x, (float) p.y, (float) p.z).setUv(u, v).setColor(rCol, gCol, bCol, alpha).setLight(light);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    protected int getLightColor(float partial) {
        if (spark) return 0xF000F0;
        // The End's ground is dark: dust keeps a little of the storm's own light, so it shows against it.
        int light = super.getLightColor(partial);
        return light & 0xF00000 | Math.max(light & 0xF0, 0x70);
    }

    public record Provider(SpriteSet sprites, boolean spark) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
            return new StormParticle(level, x, y, z, vx, vy, vz, sprites, spark);
        }
    }
}
