package io.github.rowena151.endoverhaul.fx;

import io.github.rowena151.endoverhaul.config.LookConfig;
import io.github.rowena151.endoverhaul.fx.StirParticle.Kind;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * What a creature's power does to the ground and air, in place of drawn attack marks (docs/THEME.md: "An attack's effects
 * belong to the creature"): ground that shivers where a blow will fall, grit dragged toward it, wind it drives ahead,
 * breath it draws in. Server side; each call is one burst, so call again every tick or two while the cause lasts, with
 * {@code power} rising as the blow nears.
 */
public final class Stir {
    private Stir() {}

    /** The ground within {@code radius} shivers: something is about to come down on it. */
    public static void shake(ServerLevel level, Vec3 at, double radius, double power) {
        send(level, Kind.SHAKE, at, 0, radius, power, Vec3.ZERO);
    }

    /** Bits of the ground within {@code radius} lift off toward {@code to}. */
    public static void pull(ServerLevel level, Vec3 at, double radius, double power, Vec3 to) {
        send(level, Kind.PULL, at, 0, radius, power, to.subtract(at));
    }

    /** Wind strikes the ground at {@code at} and drives its dust outward. */
    public static void blow(ServerLevel level, Vec3 at, double radius, double power) {
        send(level, Kind.BLOW, at, 0, radius, power, Vec3.ZERO);
    }

    /** The ground between {@code inner} and {@code radius} out breaks and is thrown up. */
    public static void burst(ServerLevel level, Vec3 at, double inner, double radius, double power) {
        send(level, Kind.BURST, at, inner, radius, power, Vec3.ZERO);
    }

    /** Wind along the ground from {@code from} to {@code to}, in two strips {@code strip} wide with {@code gap} between them. */
    public static void gust(ServerLevel level, Vec3 from, Vec3 to, double gap, double strip, double power) {
        send(level, Kind.GUST, from, gap, strip, power, to.subtract(from));
    }

    /** The same strips torn open. */
    public static void tear(ServerLevel level, Vec3 from, Vec3 to, double gap, double strip, double power) {
        send(level, Kind.TEAR, from, gap, strip, power, to.subtract(from));
    }

    /** Wind strips bits off whatever stands within {@code radius} of {@code at}, in a band {@code height} high centred on it. */
    public static void scour(ServerLevel level, Vec3 at, double radius, double height, double power) {
        send(level, Kind.SCOUR, at, height, radius, power, Vec3.ZERO);
    }

    /** Breath within {@code radius} of {@code at} is drawn to {@code mouth}. */
    public static void inhale(ServerLevel level, Vec3 at, double radius, double power, Vec3 mouth) {
        send(level, Kind.INHALE, at, 0, radius, power, mouth.subtract(at));
    }

    private static void send(ServerLevel level, Kind kind, Vec3 at, double inner, double radius, double power, Vec3 d) {
        if (power <= 0) return;
        var p = new StirParticle(kind, (float) inner, (float) radius, (float) power, (float) d.x, (float) d.y, (float) d.z);
        double range = LookConfig.STIR_RANGE.get();
        for (ServerPlayer who : level.players())
            if (who.distanceToSqr(at) <= range * range) level.sendParticles(who, p, true, at.x, at.y, at.z, 1, 0, 0, 0, 0);
    }
}
