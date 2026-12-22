package io.github.rowena151.endoverhaul.skylife;

import io.github.rowena151.endoverhaul.config.MigrationConfig;
import io.github.rowena151.endoverhaul.config.SkyFlyersConfig;
import io.github.rowena151.endoverhaul.migration.MigrationRoute;
import io.github.rowena151.endoverhaul.migration.Migrations;
import io.github.rowena151.endoverhaul.puffwisp.Puffwisp;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * What the sky's creatures do to a player's flight. Glide among {@code skyfish.draftFish} skyfish and they carry you:
 * Skyrays push you on the way you look, Moonfish buoy you up. Along their migration routes a current carries you with no fish by. Come down on a giant Puffwisp and it throws you back up.
 * Run on the player's own client, which is what moves a player; the server spares them the fall (Puffwisp#bounceAll).
 */
public final class Slipstream {
    private Slipstream() {}

    public static void onPlayerTick(PlayerTickEvent.Post e) {
        Player p = e.getEntity();
        if (!p.level().isClientSide || !p.isLocalPlayer() || p.isSpectator() || p.isPassenger()) return;
        if (SkyFlyersConfig.bounce() > 0 && p.getDeltaMovement().y <= 0.05)
            for (Puffwisp w : p.level().getEntitiesOfClass(Puffwisp.class, p.getBoundingBox().inflate(0.5), w -> w.bounces(p))) {
                p.setDeltaMovement(Puffwisp.thrown(p));
                p.resetFallDistance();
                return;
            }
        if (!p.isFallFlying()) return;
        current(p);
        if (SkyFlyersConfig.draftFish() <= 0) return;
        int rays = 0, moons = 0, r = SkyFlyersConfig.draftRange();
        for (Skyfish f : p.level().getEntitiesOfClass(Skyfish.class, p.getBoundingBox().inflate(r), f -> f.isAlive() && f.distanceToSqr(p) <= (double) r * r)) {
            if (f.species() == Skyfish.Species.SKYRAY) rays++;
            else moons++;
        }
        p.setDeltaMovement(carried(p.getDeltaMovement(), p.getLookAngle(), rays, moons));
    }

    /** The migration routes' currents (docs/22): glide along one and it bears you on, with no fish near and no rocket. */
    private static void current(Player p) {
        if (!MigrationConfig.on() || p.level().dimension() != net.minecraft.world.level.Level.END) return;
        double best = Double.MAX_VALUE;
        Migrations.Shown on = null;
        MigrationRoute.Near at = null;
        for (Migrations.Shown s : Migrations.client.routes()) {
            int r = MigrationConfig.lane(s.kind()).radius();
            if (r <= 0) continue;
            MigrationRoute.Near n = s.route().near(p.getX(), p.getY() + p.getBbHeight() / 2, p.getZ());
            // Where two cross, the one they look along.
            double off = n.distance() / r, along = p.getLookAngle().dot(Migrations.vec(s.route().heading(n.along())));
            if (off >= 1 || along <= 0 || off - along >= best) continue;
            best = off - along;
            on = s;
            at = n;
        }
        if (on == null) return;
        Vec3 to = Migrations.vec(on.route().point(at.along())).subtract(p.getX(), p.getY() + p.getBbHeight() / 2, p.getZ());
        p.setDeltaMovement(borne(p.getDeltaMovement(), p.getLookAngle(), Migrations.vec(on.route().heading(at.along())), to, MigrationConfig.lane(on.kind())));
        if (p.getDeltaMovement().y > -0.5) p.resetFallDistance();
    }

    /**
     * A glider's velocity after a tick in a current running {@code way}, its middle {@code to} from them: on along it, held at
     * its height and drawn gently in. Looking across, back, or steeply up or down, they are let go.
     */
    public static Vec3 borne(Vec3 v, Vec3 look, Vec3 way, Vec3 to, MigrationConfig.Lane lane) {
        double flat = Math.max(1e-4, look.horizontalDistance() * way.horizontalDistance());
        if ((look.x * way.x + look.z * way.z) / flat < Math.cos(Math.toRadians(MigrationConfig.letGoTurn())) || Math.abs(Math.toDegrees(Math.asin(Mth.clamp(look.y, -1, 1)))) > MigrationConfig.letGoPitch()) return v;
        if (v.dot(way) < lane.pushMax()) v = v.add(way.scale(lane.push()));
        double rise = way.y * Math.max(0, v.dot(way)) + Mth.clamp(to.y * 0.05, -0.2, 0.2) - v.y;
        double pull = MigrationConfig.pull();
        return v.add(to.x * pull, Mth.clamp(rise, -MigrationConfig.lift() / 2, MigrationConfig.lift()), to.z * pull);
    }

    /** A glider's velocity after a tick among {@code rays} Skyrays and {@code moons} Moonfish. */
    public static Vec3 carried(Vec3 v, Vec3 look, int rays, int moons) {
        int need = SkyFlyersConfig.draftFish();
        if (need <= 0) return v;
        if (rays >= need && v.length() < SkyFlyersConfig.skyrayPushMax()) v = v.add(look.scale(SkyFlyersConfig.skyrayPush()));
        if (moons >= need && v.y < SkyFlyersConfig.moonfishLiftMax()) v = v.add(0, SkyFlyersConfig.moonfishLift(), 0);
        return v;
    }
}
