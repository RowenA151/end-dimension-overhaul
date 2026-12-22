package io.github.rowena151.endoverhaul.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.TerrainParticle;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;

/** A chip of the floor that shakes, rises and flies into the creature that draws it ({@link CreatureAir}). */
final class DrawnStone extends TerrainParticle {
    private final Entity to;
    private final double fromX, fromY, fromZ, height, up;

    DrawnStone(ClientLevel level, double x, double y, double z, Entity to, BlockState block, BlockPos pos) {
        super(level, x, y, z, 0, 0, 0, block, pos);
        this.to = to;
        fromX = x;
        fromY = y;
        fromZ = z;
        height = to.getBbHeight() * (0.2 + 0.7 * random.nextDouble());
        up = 0.6 + 1.2 * random.nextDouble();
        hasPhysics = false;
        gravity = 0;
        quadSize = 0.09F + random.nextFloat() * 0.14F;
        lifetime = 26 + random.nextInt(16);
    }

    @Override
    public void tick() {
        xo = x;
        yo = y;
        zo = z;
        if (age++ >= lifetime || !to.isAlive()) {
            remove();
            return;
        }
        float t = age / (float) lifetime;
        double shake = t < 0.25F ? (random.nextDouble() - 0.5) * 0.08 : 0;
        double rise = Mth.smoothstep(Mth.clamp((t - 0.2) / 0.5, 0, 1)) * up, in = Mth.clamp((t - 0.45) / 0.55, 0, 1);
        in *= in * in;
        setPos(Mth.lerp(in, fromX, to.getX()) + shake, Mth.lerp(in, fromY + rise, to.getY() + height), Mth.lerp(in, fromZ, to.getZ()) + shake);
    }
}
