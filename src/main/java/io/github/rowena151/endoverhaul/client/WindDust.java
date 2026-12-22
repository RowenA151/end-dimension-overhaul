package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Dust on the open land's wind: it streams the way it was pushed, bobbing a little, and fades in and out. Most of it is
 * specks; one in three is a wisp drawn out along its way, which is what shows which way the wind blows.
 */
public class WindDust extends TextureSheetParticle {
    private final float phase, full;
    /** Half a wisp's length in blocks, 0 for a speck. */
    private final float wisp;

    protected WindDust(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites, float r, float g, float b) {
        super(level, x, y, z);
        hasPhysics = false;
        gravity = 0;
        friction = 1;
        xd = vx;
        yd = vy;
        zd = vz;
        float shade = 0.85F + random.nextFloat() * 0.25F;
        setColor(Math.min(1, r * shade), Math.min(1, g * shade), Math.min(1, b * shade));
        lifetime = 30 + random.nextInt(35);
        wisp = random.nextInt(3) == 0 ? 0.8F + random.nextFloat() * 1.4F : 0;
        // the sprites fill only the middle of their quads: a speck comes out 5 to 10 hundredths of a block across, a wisp as thick
        quadSize = wisp > 0 ? 0.25F + random.nextFloat() * 0.2F : 0.12F + random.nextFloat() * 0.13F;
        setSprite(sprites.get(wisp > 0 ? 2 : random.nextInt(2), 2)); // the last sprite is the wisp
        phase = random.nextFloat() * 6.28F;
        full = 0.55F + random.nextFloat() * 0.35F;
        alpha = 0;
    }

    @Override
    public void tick() {
        super.tick();
        float t = age / (float) lifetime;
        alpha = full * Math.min(1, Math.min(t * 6, (1 - t) * 3));
        yd += Math.sin(age * 0.25 + phase) * 0.0025;
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partial) {
        if (wisp <= 0) {
            super.render(buffer, camera, partial);
            return;
        }
        Vec3 eye = camera.getPosition();
        float px = (float) (Mth.lerp(partial, xo, x) - eye.x), py = (float) (Mth.lerp(partial, yo, y) - eye.y), pz = (float) (Mth.lerp(partial, zo, z) - eye.z);
        Vector3f along = new Vector3f((float) xd, (float) yd, (float) zd);
        Vector3f side = new Vector3f(along).cross(px, py, pz);
        float near = Math.min(1, (px * px + py * py + pz * pz - 9) / 40); // one passing the eye would be a beam across the view
        if (near <= 0) return;
        if (along.lengthSquared() < 1.0E-8F || side.lengthSquared() < 1.0E-8F) return; // seen end on
        along.normalize(wisp);
        side.normalize(quadSize);
        int light = getLightColor(partial);
        vertex(buffer, px + along.x - side.x, py + along.y - side.y, pz + along.z - side.z, getU1(), getV1(), light, near);
        vertex(buffer, px + along.x + side.x, py + along.y + side.y, pz + along.z + side.z, getU1(), getV0(), light, near);
        vertex(buffer, px - along.x + side.x, py - along.y + side.y, pz - along.z + side.z, getU0(), getV0(), light, near);
        vertex(buffer, px - along.x - side.x, py - along.y - side.y, pz - along.z - side.z, getU0(), getV1(), light, near);
    }

    /** Never darker than a dim light of its own, or it would be lost against the End's night. */
    @Override
    protected int getLightColor(float partial) {
        int light = super.getLightColor(partial);
        return LightTexture.pack(Math.max(LightTexture.block(light), 11), LightTexture.sky(light));
    }

    private void vertex(VertexConsumer buffer, float vx, float vy, float vz, float u, float v, int light, float near) {
        buffer.addVertex(vx, vy, vz).setUv(u, v).setColor(rCol, gCol, bCol, alpha * near).setLight(light);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    /** One shade of dust. */
    public record Provider(SpriteSet sprites, float r, float g, float b) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
            return new WindDust(level, x, y, z, vx, vy, vz, sprites, r, g, b);
        }
    }
}
