package io.github.rowena151.endoverhaul.combat;

import io.github.rowena151.endoverhaul.config.LookConfig;
import io.github.rowena151.endoverhaul.dragon.DragonAttacks;
import io.github.rowena151.endoverhaul.dragon.MarkParticle;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/** The ground marks of the common creatures' attacks: cyan where a blow will land, as in the dragon's fight. */
public final class Tell {
    private Tell() {}

    private static MarkParticle mote(float scale) {
        return new MarkParticle(DragonAttacks.CYAN, scale * LookConfig.MARK_SCALE.f());
    }

    /** A ring that closes from half as wide again to {@code radius} as {@code left} of {@code total} ticks run out. Call it every tick. */
    public static void ring(ServerLevel level, Vec3 at, double radius, int total, int left) {
        if (left % 2 != 0) return;
        circle(level, at, radius, 0.7F);
        if (left > 0) circle(level, at, radius * (1 + 0.5 * left / Math.max(1, total)), 0.5F);
    }

    private static void circle(ServerLevel level, Vec3 at, double r, float scale) {
        int n = Math.max(6, (int) (r * 8));
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n;
            level.sendParticles(mote(scale), at.x + Math.cos(a) * r, at.y + 0.1, at.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
        }
    }

    /** The two edges of a strip {@code length} long and {@code width} wide from {@code from} along {@code dir} (flat, unit). Call it every tick. */
    public static void strip(ServerLevel level, Vec3 from, Vec3 dir, double length, double width, int total, int left) {
        if (left % 2 != 0) return;
        double reach = length * (1 - 0.6 * left / Math.max(1, total)); // it runs out along the ground as the blow nears
        Vec3 side = new Vec3(-dir.z, 0, dir.x).scale(width / 2);
        for (double d = 0.4; d <= reach; d += 0.35) {
            Vec3 p = from.add(dir.scale(d)).add(0, 0.1, 0);
            level.sendParticles(mote(0.6F), p.x + side.x, p.y, p.z + side.z, 1, 0, 0, 0, 0);
            level.sendParticles(mote(0.6F), p.x - side.x, p.y, p.z - side.z, 1, 0, 0, 0, 0);
        }
    }
}
