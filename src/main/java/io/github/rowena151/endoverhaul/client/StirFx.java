package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.config.LookConfig;
import io.github.rowena151.endoverhaul.fx.StirParticle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Breaks a {@link StirParticle} into bits of the ground that is really there ({@link GroundChip}) or motes of breath ({@link DrawnMote}). */
final class StirFx {
    private StirFx() {}

    /** How far over and under the burst its ground is looked for, blocks. */
    private static final int UP = 3, DOWN = 6;

    static void spawn(ClientLevel level, double x, double y, double z, StirParticle s, SpriteSet sprites) {
        RandomSource r = level.random;
        Vec3 at = new Vec3(x, y, z), d = new Vec3(s.dx(), s.dy(), s.dz());
        switch (s.kind()) {
            case SHAKE, PULL, BLOW, BURST -> {
                double in = s.inner(), out = s.radius();
                int n = count(Math.PI * (out * out - in * in) * s.power(), r);
                for (int i = 0; i < n; i++) {
                    double ang = r.nextDouble() * Math.PI * 2, far = Math.sqrt(Mth.lerp(r.nextDouble(), in * in, out * out));
                    double cx = Math.cos(ang), cz = Math.sin(ang);
                    GroundChip c = chip(level, x + cx * far, y, z + cz * far);
                    if (c == null) continue;
                    switch (s.kind()) {
                        case SHAKE -> c.hop(0, 0, 0.1 + 0.24 * s.power() * r.nextDouble());
                        case PULL -> c.fly(at.add(d));
                        case BLOW -> c.skim(new Vec3(cx, 0, cz), 0.25 + 0.45 * s.power() * r.nextDouble());
                        default -> c.thrown(cx, cz, s.power());
                    }
                    float dusty = s.kind() == StirParticle.Kind.BLOW ? 0.5F : s.kind() == StirParticle.Kind.BURST ? 0.35F : s.kind() == StirParticle.Kind.SHAKE ? 0.12F : 0.2F;
                    if (r.nextFloat() < dusty) add(c.dust(sprites));
                    add(c);
                }
            }
            case GUST, TEAR -> {
                double len = d.horizontalDistance();
                if (len < 0.01) return;
                Vec3 f = new Vec3(d.x / len, 0, d.z / len);
                int n = count(len * s.radius() * 2 * s.power(), r);
                for (int i = 0; i < n; i++) {
                    double along = r.nextDouble() * len, side = (s.inner() / 2 + r.nextDouble() * s.radius()) * (r.nextBoolean() ? 1 : -1);
                    GroundChip c = chip(level, x + f.x * along - f.z * side, y, z + f.z * along + f.x * side);
                    if (c == null) continue;
                    if (s.kind() == StirParticle.Kind.GUST) c.skim(f, 0.3 + 0.5 * s.power() * r.nextDouble());
                    else c.thrown(f.x, f.z, s.power());
                    if (r.nextFloat() < 0.5F) add(c.dust(sprites));
                    add(c);
                }
            }
            case SCOUR -> {
                int n = count(Math.PI * 2 * s.radius() * s.inner() * s.power(), r);
                for (int i = 0; i < n; i++) {
                    double ang = r.nextDouble() * Math.PI * 2, cx = Math.cos(ang), cz = Math.sin(ang), h = y + (r.nextDouble() - 0.5) * s.inner();
                    BlockPos hit = null;
                    double far = s.radius();
                    for (; far > 0 && hit == null; far -= 0.5) {
                        BlockPos p = BlockPos.containing(x + cx * far, h, z + cz * far);
                        if (!level.getBlockState(p).getCollisionShape(level, p).isEmpty()) hit = p;
                    }
                    if (hit == null) continue;
                    far += 1.0; // back out of the wall it met
                    GroundChip c = new GroundChip(level, x + cx * far, h, z + cz * far, hit, level.getBlockState(hit), y - 64);
                    // round the tower with the wind, and off it
                    c.skim(new Vec3(cx * 0.5 - cz, 0, cz * 0.5 + cx).normalize(), 0.15 + 0.3 * s.power() * r.nextDouble());
                    if (r.nextFloat() < 0.4F) add(c.dust(sprites));
                    add(c);
                }
            }
            case INHALE -> {
                int n = Math.max(1, (int) Math.round((3 + s.radius() * 1.4) * s.power() * share()));
                for (int i = 0; i < n; i++) {
                    Vec3 from = at.add(new Vec3(r.nextGaussian(), r.nextGaussian(), r.nextGaussian()).normalize().scale(s.radius() * Math.cbrt(r.nextDouble())));
                    add(new DrawnMote(level, from, at.add(d), sprites));
                }
            }
        }
    }

    private static void add(net.minecraft.client.particle.Particle p) {
        Minecraft.getInstance().particleEngine.add(p);
    }

    /** Fewer bits with fewer particles set, but never none: they are how an attack is read. */
    private static double share() {
        return switch (Minecraft.getInstance().options.particles().get()) {
            case ALL -> 1;
            case DECREASED -> 0.65;
            case MINIMAL -> 0.4;
        };
    }

    private static int count(double area, RandomSource r) {
        double n = area * LookConfig.STIR_DENSITY.get() * share();
        return Math.min(LookConfig.STIR_MOST.i(), (int) n + (r.nextDouble() < n % 1 ? 1 : 0));
    }

    /** A bit of the ground at this column, lying on it; null over a drop. */
    private static GroundChip chip(ClientLevel level, double x, double y, double z) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        boolean open = false;
        for (int i = UP; i >= -DOWN; i--) {
            p.set(Mth.floor(x), Mth.floor(y) + i, Mth.floor(z));
            BlockState s = level.getBlockState(p);
            var shape = s.getCollisionShape(level, p);
            if (shape.isEmpty()) open = true;
            else if (open) {
                double top = p.getY() + shape.max(net.minecraft.core.Direction.Axis.Y);
                return new GroundChip(level, x, top + 0.02, z, p.immutable(), s, top);
            }
        }
        return null;
    }
}
