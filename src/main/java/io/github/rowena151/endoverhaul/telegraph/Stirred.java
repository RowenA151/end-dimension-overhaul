package io.github.rowena151.endoverhaul.telegraph;

import io.github.rowena151.endoverhaul.registry.ModWeather;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * What a creature's power does to the world about it as it gathers: loose bits of the real ground jump, air streams in.
 * Strewn over the whole reach and never along its edge: it is the ground giving way, not a mark drawn on it.
 */
public final class Stirred {
    private Stirred() {}

    /** Client: {@code bits} pieces of the ground jump, anywhere within {@code radius} of {@code at}. */
    public static void ground(Level level, Vec3 at, double radius, int bits) {
        RandomSource random = level.random;
        for (int i = 0; i < bits; i++) {
            double r = radius * Math.sqrt(random.nextDouble()), a = random.nextDouble() * Math.PI * 2;
            double x = at.x + Math.cos(a) * r, z = at.z + Math.sin(a) * r;
            BlockPos floor = floor(level, x, at.y, z, 2);
            if (floor == null) continue;
            level.addAlwaysVisibleParticle(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(floor)), true,
                    x, top(level, floor) + 0.06, z, 0, 0.12 + random.nextDouble() * 0.1, 0);
        }
    }

    /** Server: the ground within {@code radius} of {@code at} bursts up, {@code bits} pieces of it. Nothing over open air. */
    public static void burst(ServerLevel level, Vec3 at, double radius, int bits, int down) {
        BlockPos floor = floor(level, at.x, at.y, at.z, down);
        if (floor != null) level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(floor)),
                at.x, top(level, floor) + 0.1, at.z, bits, radius * 0.45, 0.05, radius * 0.45, 0.15);
    }

    /** Client: {@code motes} of air fly to {@code mouth} from up to {@code reach} blocks off, out of a cone about {@code from}. */
    public static void air(Level level, Vec3 mouth, Vec3 from, double reach, double spread, int motes) {
        RandomSource random = level.random;
        Vec3 dir = from.normalize();
        for (int i = 0; i < motes; i++) {
            double far = reach * (0.35 + 0.65 * random.nextDouble());
            Vec3 off = dir.add((random.nextDouble() - 0.5) * spread, (random.nextDouble() - 0.5) * spread, (random.nextDouble() - 0.5) * spread).scale(far);
            level.addAlwaysVisibleParticle(ModWeather.DRAWN_AIR.get(), mouth.x + off.x, mouth.y + off.y, mouth.z + off.z, -off.x, -off.y, -off.z);
        }
    }

    /** The highest block with something to stand on at or up to {@code down} blocks under {@code y}, or null. */
    @javax.annotation.Nullable
    private static BlockPos floor(Level level, double x, double y, double z, int down) {
        BlockPos.MutableBlockPos p = BlockPos.containing(x, y + 0.5, z).mutable();
        for (int i = 0; i <= down + 1; i++, p.move(0, -1, 0)) {
            if (!level.isLoaded(p)) return null;
            BlockState s = level.getBlockState(p);
            if (s.getRenderShape() != RenderShape.INVISIBLE && !s.getCollisionShape(level, p).isEmpty()) return p.immutable();
        }
        return null;
    }

    private static double top(Level level, BlockPos floor) {
        return floor.getY() + level.getBlockState(floor).getCollisionShape(level, floor).max(net.minecraft.core.Direction.Axis.Y);
    }
}
