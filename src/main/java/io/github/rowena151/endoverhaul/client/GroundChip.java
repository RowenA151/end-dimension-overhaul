package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.rowena151.endoverhaul.config.LookConfig;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * A bit of the ground, as a small tumbling block in that block's own texture: shaken loose, thrown up, blown along or
 * dragged off by a creature's power ({@link StirFx}). It moves by itself and lands on the height it came from, with no
 * collision checks, so a patch of them costs little.
 */
final class GroundChip extends TextureSheetParticle {
    /** The six faces: outward normal, then the two edges that turn counterclockwise seen from outside. */
    private static final int[][] FACES = {
            {0, 1, 0, 0, 0, 1, 1, 0, 0}, {0, -1, 0, 1, 0, 0, 0, 0, 1}, {1, 0, 0, 0, 1, 0, 0, 0, 1},
            {-1, 0, 0, 0, 0, 1, 0, 1, 0}, {0, 0, 1, 1, 0, 0, 0, 1, 0}, {0, 0, -1, 0, 1, 0, 1, 0, 0}};

    private final double fromX, fromY, fromZ, floor;
    private final Vector3f axis;
    private final float spin, u0, v0;
    private float turn, oldTurn, half;
    /** Where it is being dragged to, from where it lay; null: it is thrown. */
    private Vec3 drag;
    private boolean down;
    /** The colour of the dust this ground gives. */
    private final int dust;

    GroundChip(ClientLevel level, double x, double y, double z, BlockPos of, BlockState state, double floor) {
        super(level, x, y, z);
        this.floor = floor;
        fromX = x;
        fromY = y;
        fromZ = z;
        hasPhysics = false;
        var mc = Minecraft.getInstance();
        setSprite(mc.getBlockRenderer().getBlockModelShaper().getParticleIcon(state));
        int map = state.getMapColor(level, of).col;
        dust = net.minecraft.util.FastColor.ARGB32.lerp(0.35F, map, 0xFFFFFF);
        int tint = mc.getBlockColors().getColor(state, level, of, 0);
        if (tint != -1) setColor((tint >> 16 & 255) / 255F, (tint >> 8 & 255) / 255F, (tint & 255) / 255F);
        axis = new Vector3f((float) random.nextGaussian(), (float) random.nextGaussian(), (float) random.nextGaussian() + 0.01F).normalize();
        spin = (0.1F + random.nextFloat() * 0.35F) * (random.nextBoolean() ? 1 : -1);
        turn = oldTurn = random.nextFloat() * Mth.TWO_PI;
        u0 = random.nextInt(12) / 16F;
        v0 = random.nextInt(12) / 16F;
        // mostly small, a few large
        float k = random.nextFloat();
        half = LookConfig.STIR_SIZE.f() * (0.35F + 0.65F * k * k) / 2;
        gravity = 0.045F;
        friction = 0.98F;
        lifetime = 24 + random.nextInt(10);
    }

    /** A puff of the same ground's dust, going the same way more slowly. */
    Billow dust(net.minecraft.client.particle.SpriteSet sprites) {
        return Billow.dust(level, x, y + 0.2, z, xd * 0.6, Math.min(yd, 0.1) * 0.5, zd * 0.6, sprites, dust);
    }

    void hop(double vx, double vz, double up) {
        xd = vx + (random.nextDouble() - 0.5) * 0.06;
        yd = up;
        zd = vz + (random.nextDouble() - 0.5) * 0.06;
    }

    void thrown(double outX, double outZ, double power) {
        double out = 0.04 + random.nextDouble() * 0.14 * power;
        hop(outX * out, outZ * out, 0.18 + random.nextDouble() * 0.3 * power);
        half *= 1.0F + (float) power * 0.8F;
        lifetime = 36 + random.nextInt(24);
    }

    void skim(Vec3 way, double speed) {
        xd = way.x * speed + (random.nextDouble() - 0.5) * 0.08;
        zd = way.z * speed + (random.nextDouble() - 0.5) * 0.08;
        yd = 0.06 + random.nextDouble() * 0.16;
        gravity = 0.02F;
        friction = 0.95F;
    }

    void fly(Vec3 to) {
        Vec3 d = to.subtract(x, y, z);
        double len = d.length(), reach = Math.min(len, LookConfig.STIR_DRAG.get() * (0.6 + random.nextDouble() * 0.4));
        drag = len < 0.01 ? Vec3.ZERO : d.scale(reach / len);
        lifetime = 14 + (int) (reach * 0.8) + random.nextInt(8);
    }

    @Override
    public void tick() {
        xo = x;
        yo = y;
        zo = z;
        oldTurn = turn;
        if (age++ >= lifetime) {
            remove();
            return;
        }
        if (drag != null) { // it shivers loose, then goes faster and faster
            double f = (double) age / lifetime;
            f *= f;
            setPos(fromX + drag.x * f, fromY + drag.y * f, fromZ + drag.z * f);
            turn += spin;
            return;
        }
        if (down) return;
        yd -= gravity;
        xd *= friction;
        zd *= friction;
        setPos(x + xd, y + yd, z + zd);
        turn += spin;
        if (yd < 0 && y <= floor + half) {
            setPos(x, floor + half * 0.8, z);
            down = true;
            lifetime = Math.min(lifetime, age + 10 + random.nextInt(8));
        }
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partial) {
        Vec3 cam = camera.getPosition();
        float px = (float) (Mth.lerp(partial, xo, x) - cam.x), py = (float) (Mth.lerp(partial, yo, y) - cam.y), pz = (float) (Mth.lerp(partial, zo, z) - cam.z);
        float left = (lifetime - age - partial) / 6F, h = half * Mth.clamp(left, 0, 1);
        if (h <= 0.001F) return;
        var q = new Quaternionf().rotationAxis(Mth.lerp(partial, oldTurn, turn), axis);
        int light = getLightColor(partial);
        float a0 = sprite.getU(u0), a1 = sprite.getU(u0 + 0.25F), b0 = sprite.getV(v0), b1 = sprite.getV(v0 + 0.25F);
        var n = new Vector3f();
        var s = new Vector3f();
        var t = new Vector3f();
        for (int[] f : FACES) {
            n.set(f[0], f[1], f[2]).rotate(q);
            if (n.x * (px + n.x * h) + n.y * (py + n.y * h) + n.z * (pz + n.z * h) >= 0) continue; // its back is to the eye
            s.set(f[3], f[4], f[5]).rotate(q);
            t.set(f[6], f[7], f[8]).rotate(q);
            float shade = 0.72F + 0.28F * n.y; // lit from above, as blocks are
            corner(buffer, px, py, pz, h, n, s, t, -1, -1, a0, b1, shade, light);
            corner(buffer, px, py, pz, h, n, s, t, 1, -1, a1, b1, shade, light);
            corner(buffer, px, py, pz, h, n, s, t, 1, 1, a1, b0, shade, light);
            corner(buffer, px, py, pz, h, n, s, t, -1, 1, a0, b0, shade, light);
        }
    }

    private void corner(VertexConsumer c, float x, float y, float z, float h, Vector3f n, Vector3f s, Vector3f t, int i, int j, float u, float v, float shade, int light) {
        c.addVertex(x + (n.x + s.x * i + t.x * j) * h, y + (n.y + s.y * i + t.y * j) * h, z + (n.z + s.z * i + t.z * j) * h)
                .setUv(u, v).setColor(rCol * shade, gCol * shade, bCol * shade, 1F).setLight(light);
    }

    /** At least {@code look.stir.minLight}: in the End's dark a bit of ground in the air must still be seen. */
    @Override
    protected int getLightColor(float partial) {
        return lift(super.getLightColor(partial));
    }

    static int lift(int l) {
        return LightTexture.pack(Math.max(LightTexture.block(l), LookConfig.STIR_LIGHT.i()), LightTexture.sky(l));
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.TERRAIN_SHEET;
    }
}
