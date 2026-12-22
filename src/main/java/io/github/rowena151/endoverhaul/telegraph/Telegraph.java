package io.github.rowena151.endoverhaul.telegraph;

import io.github.rowena151.endoverhaul.config.LookConfig;
import io.github.rowena151.endoverhaul.telegraph.TelegraphParticle.Shape;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Attack warnings anyone can read in the End's dark: solid full-bright shapes that lie on the land, fill up until the hit
 * lands, then flash. Call once, when the wind-up starts (never every tick). Server side; the client draws the rest.
 * <ul>
 * <li>{@link #disc}: a hit lands everywhere inside. {@link #ring}: only an edge, for a safe circle or a reach. {@link #band}: a belt of light in mid-air, round a tower.
 * <li>{@link #strip}: a lane on the ground, chevrons running its way. {@link #swing}: the same, turning with its attacker. {@link #beam}: a line in the air that can follow its target.
 * <li>{@link #cancel}: the attack was broken off, or the attacker died (one that only goes out of sight keeps its warnings).
 * </ul>
 * One colour rule: {@link #CYAN} is breath or where a hit lands, {@link #PALE} hurts no one, {@link #GOLD} is only a chain.
 */
public final class Telegraph {
    private Telegraph() {}

    public static final int CYAN = 0x3FE6D2, PALE = 0xC8FFF6, GOLD = 0xF2D98A, VIOLET = 0xB77BFF;

    /** Everywhere within {@code radius} of {@code centre} is hit in {@code warn} ticks. */
    public static void disc(ServerLevel level, @Nullable Entity owner, Vec3 centre, double radius, int color, int warn) {
        send(level, centre, new TelegraphParticle(Shape.DISC, id(owner), -1, 0, 0, 0, (float) radius, color, warn, LookConfig.TELE_FLASH.i()));
    }

    /** Only the edge of a circle, for {@code ticks}. */
    public static void ring(ServerLevel level, @Nullable Entity owner, Vec3 centre, double radius, int color, int ticks) {
        send(level, centre, new TelegraphParticle(Shape.RING, id(owner), -1, 0, 0, 0, (float) radius, color, ticks, 0));
    }

    /** A shock running out along the ground from {@code from} to {@code to} blocks round {@code centre} in {@code ticks}: it hits as it passes. */
    public static void wave(ServerLevel level, @Nullable Entity owner, Vec3 centre, double from, double to, int color, int ticks) {
        send(level, centre, new TelegraphParticle(Shape.WAVE, id(owner), -1, (float) from, 0, 0, (float) to, color, ticks, 0));
    }

    /** A band of light {@code height} high round {@code bottom}, hanging in the air: what is level with it, within {@code radius}, is hit in {@code warn} ticks. */
    public static void band(ServerLevel level, @Nullable Entity owner, Vec3 bottom, double radius, double height, int color, int warn) {
        send(level, bottom, new TelegraphParticle(Shape.BAND, id(owner), -1, 0, (float) height, 0, (float) radius, color, warn, LookConfig.TELE_FLASH.i()));
    }

    /** A lane {@code width} wide on the ground from {@code from} to {@code to}, hit in {@code warn} ticks, moving that way. */
    public static void strip(ServerLevel level, @Nullable Entity owner, Vec3 from, Vec3 to, double width, int color, int warn) {
        Vec3 d = to.subtract(from);
        send(level, from, new TelegraphParticle(Shape.STRIP, id(owner), -1, (float) d.x, (float) d.y, (float) d.z, (float) width, color, warn, LookConfig.TELE_FLASH.i()));
    }

    /** A lane {@code length} long out of {@code owner}'s middle the way it faces, turning and moving with it until the hit in {@code warn} ticks. */
    public static void swing(ServerLevel level, Entity owner, double length, double width, int color, int warn) {
        send(level, owner.position(), new TelegraphParticle(Shape.SWING, id(owner), -1, (float) length, 0, 0, (float) width, color, warn, LookConfig.TELE_FLASH.i()));
    }

    /** A line of light from {@code from} (it moves with {@code owner}) to the middle of {@code target}, growing toward it over {@code warn} ticks. */
    public static void beam(ServerLevel level, @Nullable Entity owner, Vec3 from, Entity target, double width, int color, int warn) {
        // where on its owner it starts, as if the owner faced south: the client turns it with the owner it draws
        Vec3 d = owner == null ? Vec3.ZERO : from.subtract(owner.position()).yRot(owner.getYRot() * Mth.DEG_TO_RAD);
        send(level, from, new TelegraphParticle(Shape.BEAM, id(owner), target.getId(), (float) d.x, (float) d.y, (float) d.z, (float) width, color, warn, LookConfig.TELE_FLASH.i()));
    }

    /** Takes down every warning {@code owner} has up (a stagger, a target lost). */
    public static void cancel(ServerLevel level, Entity owner) {
        // to everyone: a warning may have been near a player its owner is not
        var p = new TelegraphParticle(Shape.CANCEL, owner.getId(), -1, 0, 0, 0, 0, 0, 0, 0);
        for (ServerPlayer q : level.players()) level.sendParticles(q, p, true, q.getX(), q.getY(), q.getZ(), 1, 0, 0, 0, 0);
    }

    private static int id(@Nullable Entity e) {
        return e == null ? -1 : e.getId();
    }

    private static void send(ServerLevel level, Vec3 at, TelegraphParticle p) {
        double r = LookConfig.TELE_RANGE.get();
        for (ServerPlayer q : level.players())
            if (q.distanceToSqr(at) <= r * r) level.sendParticles(q, p, true, at.x, at.y, at.z, 1, 0, 0, 0, 0);
    }
}
