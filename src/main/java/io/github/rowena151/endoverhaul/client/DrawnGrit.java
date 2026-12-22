package io.github.rowena151.endoverhaul.client;

import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A bit of the ground a Breath Grazer sucks in: a scrap of the real block's texture that shivers loose, lifts and tumbles
 * faster and faster to the mouth. Spawned, like {@link DrawnAir}, with how far off the mouth is as its "speed".
 */
final class DrawnGrit extends TextureSheetParticle {
    private final double fromX, fromY, fromZ;
    private final float u, v, spin, size;

    private DrawnGrit(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, BlockState ground, BlockPos at) {
        super(level, x, y, z);
        fromX = x;
        fromY = y;
        fromZ = z;
        xd = dx;
        yd = dy;
        zd = dz;
        hasPhysics = false;
        lifetime = 12 + (int) (Math.sqrt(dx * dx + dy * dy + dz * dz) * 1.4) + random.nextInt(5);
        size = 0.035F + random.nextFloat() * 0.06F;
        quadSize = size;
        spin = (random.nextFloat() - 0.5F) * 0.7F;
        roll = oRoll = random.nextFloat() * Mth.TWO_PI;
        u = random.nextFloat() * 3;
        v = random.nextFloat() * 3;
        setSprite(Minecraft.getInstance().getBlockRenderer().getBlockModelShaper().getParticleIcon(ground));
        int c = Minecraft.getInstance().getBlockColors().getColor(ground, level, at, 0);
        float shade = 0.8F + random.nextFloat() * 0.2F;
        setColor((c >> 16 & 255) / 255F * shade, (c >> 8 & 255) / 255F * shade, (c & 255) / 255F * shade);
    }

    @Nullable
    static Particle at(ClientLevel level, double x, double y, double z, double dx, double dy, double dz) {
        BlockPos at = BlockPos.containing(x, y - 0.1, z);
        BlockState ground = level.getBlockState(at);
        return ground.isAir() || ground.getRenderShape() == RenderShape.INVISIBLE ? null : new DrawnGrit(level, x, y, z, dx, dy, dz, ground, at);
    }

    @Override
    public void tick() {
        xo = x;
        yo = y;
        zo = z;
        oRoll = roll;
        if (age++ >= lifetime) {
            remove();
            return;
        }
        double f = (double) age / lifetime, on = f * f * f, up = f * f; // off the ground first, then away
        roll += spin * (float) (0.3 + f);
        setPos(fromX + xd * on, fromY + yd * up + 0.25 * Math.sin(Math.PI * f), fromZ + zd * on);
    }

    @Override
    public float getQuadSize(float partial) {
        return size * Math.min(1F, (lifetime - age - partial + 2) / 4F);
    }

    // a quarter of the block's sprite, as vanilla's own block bits
    @Override
    protected float getU0() {
        return sprite.getU((u + 1) / 4);
    }

    @Override
    protected float getU1() {
        return sprite.getU(u / 4);
    }

    @Override
    protected float getV0() {
        return sprite.getV(v / 4);
    }

    @Override
    protected float getV1() {
        return sprite.getV((v + 1) / 4);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.TERRAIN_SHEET;
    }
}
