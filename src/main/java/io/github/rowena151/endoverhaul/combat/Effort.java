package io.github.rowena151.endoverhaul.combat;

import io.github.rowena151.endoverhaul.registry.ModWeather;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * What the common creatures' attacks do to the world round them, which is how you see them coming (Rowen 2026-12-22):
 * ground scuffed up by braced feet, sparks and air pulled into them, dust off what they strike. Never a shape drawn on
 * the ground.
 */
public final class Effort {
    private Effort() {}

    /** Feet digging in: bits of the ground thrown back, away from {@code dir} (flat, unit), the way it is about to go. */
    public static void scuff(ServerLevel level, Entity e, Vec3 dir, int bits) {
        BlockParticleOption dust = ground(level, e.position());
        if (dust == null) return;
        RandomSource r = e.getRandom();
        double w = e.getBbWidth() / 2;
        for (int i = 0; i < bits; i++) {
            double aside = (r.nextDouble() - 0.5) * 2 * w;
            level.sendParticles(dust, e.getX() - dir.x * w - dir.z * aside, e.getY() + 0.1, e.getZ() - dir.z * w + dir.x * aside, 0,
                    -dir.x + (r.nextDouble() - 0.5) * 0.6, 0.7 + r.nextDouble() * 0.6, -dir.z + (r.nextDouble() - 0.5) * 0.6, 0.18);
        }
    }

    /** Dust all round it: it pushed off, or came down, hard. */
    public static void thump(ServerLevel level, Entity e, int bits) {
        BlockParticleOption dust = ground(level, e.position());
        double w = e.getBbWidth() / 2;
        if (dust != null) level.sendParticles(dust, e.getX(), e.getY() + 0.1, e.getZ(), bits, w, 0.05, w, 0.12);
    }

    /** Sparks of the void pulled out of the air from {@code r} blocks round {@code to} into it. */
    public static void gather(ServerLevel level, RandomSource random, Vec3 to, double r, int n) {
        for (int i = 0; i < n; i++) {
            Vec3 off = around(random).scale(r * (0.6 + 0.4 * random.nextDouble()));
            spark(level, to.add(off), to);
        }
    }

    /** A spark that flies from {@code from} to about {@code to}. */
    public static void spark(ServerLevel level, Vec3 from, Vec3 to) {
        Vec3 v = to.subtract(from);
        level.sendParticles(ModWeather.DRAWN_SPARK.get(), from.x, from.y, from.z, 0, v.x, v.y, v.z, 1);
    }

    /** Bits of the ground within {@code r} blocks of {@code feet} torn loose and dragged to {@code to}. */
    public static void rake(ServerLevel level, RandomSource random, Vec3 feet, Vec3 to, double r, int n) {
        for (int i = 0; i < n; i++) {
            Vec3 from = feet.add((random.nextDouble() - 0.5) * 2 * r, 0.03, (random.nextDouble() - 0.5) * 2 * r), d = to.subtract(from);
            level.sendParticles(ModWeather.DRAWN_GRIT.get(), from.x, from.y, from.z, 0, d.x, d.y, d.z, 1);
        }
    }

    /** Air drawn into a mouth at {@code to} from up to {@code r} blocks out along {@code dir}. */
    public static void inhale(ServerLevel level, RandomSource random, Vec3 to, Vec3 dir, double r, int n) {
        for (int i = 0; i < n; i++) {
            Vec3 d = dir.add(around(random).scale(0.6)).normalize().scale(-r * (0.5 + 0.5 * random.nextDouble()));
            level.sendParticles(ModWeather.DRAWN_AIR.get(), to.x - d.x, to.y - d.y, to.z - d.z, 0, d.x, d.y, d.z, 1);
        }
    }

    /** A blow that ran {@code length} blocks out from {@code from} along {@code dir}: dust jumps off the ground under it. */
    public static void lash(ServerLevel level, Vec3 from, Vec3 dir, double length) {
        for (double d = 0.8; d <= length; d += 0.5) {
            Vec3 p = from.add(dir.scale(d));
            BlockParticleOption dust = ground(level, p);
            if (dust != null) level.sendParticles(dust, p.x, p.y + 0.1, p.z, 3, 0.15, 0.05, 0.15, 0.08);
        }
    }

    /** Something big passing low over {@code at}: its wind tears dust off the ground, up to four blocks below. */
    public static void wash(ServerLevel level, Vec3 at, double width, int bits) {
        BlockPos.MutableBlockPos p = BlockPos.containing(at).mutable();
        for (int i = 0; i < 5; i++, p.move(0, -1, 0)) {
            BlockParticleOption dust = dust(level, p);
            if (dust == null) continue;
            level.sendParticles(dust, at.x, p.getY() + 1.1, at.z, bits, width / 2, 0.05, width / 2, 0.15);
            return;
        }
    }

    private static BlockParticleOption ground(ServerLevel level, Vec3 feet) {
        return dust(level, BlockPos.containing(feet.x, feet.y - 0.2, feet.z));
    }

    private static BlockParticleOption dust(ServerLevel level, BlockPos at) {
        BlockState s = level.getBlockState(at);
        return s.isAir() || s.getRenderShape() == RenderShape.INVISIBLE || s.getCollisionShape(level, at).isEmpty() ? null : new BlockParticleOption(ParticleTypes.BLOCK, s);
    }

    private static Vec3 around(RandomSource r) {
        Vec3 v = new Vec3(r.nextGaussian(), r.nextGaussian(), r.nextGaussian());
        return v.lengthSqr() < 1.0E-4 ? new Vec3(0, 1, 0) : v.normalize();
    }
}
