package io.github.rowena151.endoverhaul.telegraph;

import io.github.rowena151.endoverhaul.registry.ModWeather;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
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
        bits = (int) (bits * Mth.clamp(radius * radius / 25, 0.5, 4.0)); // as thick over a wide reach as over a narrow one
        for (int i = 0; i < bits; i++) {
            double r = radius * Math.sqrt(random.nextDouble()), a = random.nextDouble() * Math.PI * 2;
            double x = at.x + Math.cos(a) * r, z = at.z + Math.sin(a) * r;
            BlockPos floor = floor(level, x, at.y, z, 2);
            if (floor == null) continue;
            level.addAlwaysVisibleParticle(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(floor)), true,
                    x, top(level, floor) + 0.06, z, 0, 0.12 + random.nextDouble() * 0.1, 0);
        }
    }

    /**
     * Server: the ground within {@code radius} of {@code at} bursts up in several spots, about {@code bits} pieces of it in all;
     * where there is none within {@code down} blocks, wind rushes past instead. Seen on the fewest particles too.
     */
    public static void burst(ServerLevel level, Vec3 at, double radius, int bits, int down) {
        int spots = Mth.clamp(bits / 4, 1, 8), each = Math.max(1, bits / spots);
        for (int i = 0; i < spots; i++) {
            double r = radius * Math.sqrt((i + level.random.nextDouble()) / spots), a = level.random.nextDouble() * Math.PI * 2;
            double x = at.x + Math.cos(a) * r, z = at.z + Math.sin(a) * r;
            BlockPos floor = floor(level, x, at.y, z, down);
            if (floor == null) send(level, ParticleTypes.CLOUD, new Vec3(x, at.y + level.random.nextDouble() * 2, z), 1, 0.3, 0.02);
            else send(level, new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(floor)), new Vec3(x, top(level, floor) + 0.1, z), each, radius * 0.2, 0.15);
        }
    }

    private static void send(ServerLevel level, ParticleOptions what, Vec3 at, int count, double spread, double speed) {
        for (ServerPlayer p : level.players()) level.sendParticles(p, what, true, at.x, at.y, at.z, count, spread, 0.05, spread, speed);
    }

    /** Client: {@code motes} of air fly to {@code mouth} from up to {@code reach} blocks off, out of a cone about {@code from}; it moves by {@code drift} a tick. */
    public static void air(Level level, Vec3 mouth, Vec3 from, double reach, double spread, Vec3 drift, int motes) {
        RandomSource random = level.random;
        Vec3 dir = from.normalize();
        for (int i = 0; i < motes; i++) {
            double far = reach * (0.35 + 0.65 * random.nextDouble());
            Vec3 off = dir.add((random.nextDouble() - 0.5) * spread, (random.nextDouble() - 0.5) * spread, (random.nextDouble() - 0.5) * spread).scale(far);
            Vec3 to = mouth.add(drift.scale(9 + off.length() * 1.2)); // where the mouth will be when the mote is there (client/DrawnAir's flight)
            level.addAlwaysVisibleParticle(ModWeather.DRAWN_AIR.get(), to.x + off.x, to.y + off.y, to.z + off.z, -off.x, -off.y, -off.z);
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
