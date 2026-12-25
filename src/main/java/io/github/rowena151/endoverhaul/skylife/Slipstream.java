package io.github.rowena151.endoverhaul.skylife;

import io.github.rowena151.endoverhaul.config.MigrationConfig;
import io.github.rowena151.endoverhaul.config.SkyFlyersConfig;
import io.github.rowena151.endoverhaul.migration.MigrationMap;
import io.github.rowena151.endoverhaul.migration.MigrationRoute;
import io.github.rowena151.endoverhaul.migration.Migrations;
import io.github.rowena151.endoverhaul.puffwisp.Puffwisp;
import io.github.rowena151.endoverhaul.registry.ModPotions;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * What the sky's creatures do to a player's flight. Glide among {@code skyfish.draftFish} skyfish and they carry you:
 * Skyrays push you on the way you look, Moonfish buoy you up, Skylances drive you on while you look up, and Gloamfish ease your
 * fall, gliding or not. Along their migration routes a current carries you with no fish by;
 * the Gloamfish's undertows, in the deep void, take hold of whoever falls into them. Come down on a giant Puffwisp, or glide into it, and it throws you back up.
 * Run on the player's own client, which is what moves a player; the server spares them the fall (Puffwisp#bounceAll).
 */
public final class Slipstream {
    private Slipstream() {}

    public static void onPlayerTick(PlayerTickEvent.Post e) {
        Player p = e.getEntity();
        if (p.isSpectator() || p.isPassenger()) return;
        if (p instanceof ServerPlayer sp) {
            if (p.isFallFlying() && p.tickCount % 5 == 0) {
                give(p, Skyfish.Species.SKYRAY, ModPotions.SLIPSTREAM);
                give(p, Skyfish.Species.MOONFISH, ModPotions.BUOYANCY);
            }
            // The server's part: no fall to pay for, and no "flying is not enabled" for one who is held up.
            if (Migrations.deep(p.getY()) && falling(p) && (undertow(p, Vec3.ZERO) != null || eased(p))) {
                p.resetFallDistance();
                if (sp.connection != null) ((io.github.rowena151.endoverhaul.mixin.ServerGamePacketListenerAccessor) sp.connection).endoverhaul$setAboveGroundTickCount(0);
            }
            return;
        }
        if (!p.level().isClientSide || !p.isLocalPlayer()) return;
        if (p.getDeltaMovement().y < 2)
            for (Puffwisp w : p.level().getEntitiesOfClass(Puffwisp.class, p.getBoundingBox().inflate(0.5), w -> w.bounces(p))) {
                p.setDeltaMovement(Puffwisp.thrown(p));
                p.resetFallDistance();
                return;
            }
        if (!Migrations.deep(p.getY()) || !falling(p)) held = false;
        else {
            Vec3 v = caught(held, p.getDeltaMovement()) ? undertow(p, p.getDeltaMovement()) : null;
            held = v != null;
            if (v == null && eased(p)) v = ease(p.getDeltaMovement());
            if (v != null) p.setDeltaMovement(v);
            return;
        }
        if (!p.isFallFlying()) return;
        current(p);
        if (SkyFlyersConfig.draftFish() <= 0) return;
        p.setDeltaMovement(carried(p.getDeltaMovement(), p.getLookAngle(), carriers(p, Skyfish.Species.SKYRAY, ModPotions.SLIPSTREAM), carriers(p, Skyfish.Species.MOONFISH, ModPotions.BUOYANCY), by(p, Skyfish.Species.SKYLANCE)));
    }

    /** Gives {@code p} what a school of {@code kind} gives a glider among them; it lasts a few seconds past the school. Public for tests. */
    public static void give(Player p, Skyfish.Species kind, net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect) {
        int ticks = SkyFlyersConfig.carryTicks(), need = SkyFlyersConfig.draftFish();
        var has = p.getEffect(effect);
        // Topped up once a second, not with every look.
        if (ticks <= 0 || need <= 0 || has != null && has.getDuration() > ticks - 20 || by(p, kind) < need) return;
        // No swirls: the fish show it (client/CarryView).
        p.addEffect(new net.minecraft.world.effect.MobEffectInstance(effect, ticks, 0, false, false, true));
    }

    /** The fish of a kind that carry {@code p}: those by them, or as many as it takes while the kind's effect lasts. */
    private static int carriers(Player p, Skyfish.Species kind, net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect) {
        return p.hasEffect(effect) ? SkyFlyersConfig.draftFish() : by(p, kind);
    }

    /** How many fish of a kind are close enough to {@code p} to carry them. One on a lead carries nobody: a school has a place, it isn't taken along. */
    public static int by(Player p, Skyfish.Species kind) {
        double r = SkyFlyersConfig.draftRange();
        return p.level().getEntitiesOfClass(Skyfish.class, p.getBoundingBox().inflate(r), f -> f.species() == kind && f.isAlive() && !f.isBaby() && f.getLeashHolder() == null && f.distanceToSqr(p) <= r * r).size();
    }

    // ---- the deep void ----

    /** On the client: whether an undertow has hold of its own player. */
    private static boolean held;

    /** Whether an undertow has hold of a falling body: it takes a real fall, not a jump or a step down on a shoal it passes over, and keeps hold until they land. */
    public static boolean caught(boolean held, Vec3 v) {
        return held || v.y < -MigrationConfig.catchFall();
    }

    /** Whether {@code p} is in the air with nothing to hold them: not gliding, flying, swimming or climbing. */
    static boolean falling(Player p) {
        return !p.onGround() && !p.isFallFlying() && !p.getAbilities().flying && !p.isInLiquid() && !p.onClimbable() && !p.isPassenger();
    }

    /** Whether enough Gloamfish are round {@code p} to ease their fall. */
    private static boolean eased(Player p) {
        int need = SkyFlyersConfig.draftFish();
        return need > 0 && by(p, Skyfish.Species.GLOAMFISH) >= need;
    }

    /** {@code p}'s velocity {@code v} after a tick in the undertow they are in or falling from; null if there is none. */
    @javax.annotation.Nullable
    private static Vec3 undertow(Player p, Vec3 v) {
        MigrationConfig.Lane lane = MigrationConfig.lane(MigrationMap.Kind.UNDERTOW);
        double y = p.getY() + p.getBbHeight() / 2;
        for (MigrationRoute r : Migrations.undertows(p)) {
            // In it, or right under it: the nearest point sideways, whatever the height.
            MigrationRoute.Near n = r.near(p.getX(), y, p.getZ());
            Vec3 to = Migrations.vec(r.point(n.along())).subtract(p.getX(), y, p.getZ());
            if (n.distance() < lane.radius() && !p.isShiftKeyDown()) return swept(v, Migrations.vec(r.heading(n.along())), to, lane);
            if (to.horizontalDistance() < lane.radius() && to.y > -lane.radius() && to.y < MigrationConfig.wakeDepth()) return ease(v);
        }
        return null;
    }

    /** A falling body's velocity after a tick in an undertow running {@code way}, its middle {@code to} from them: caught, and borne along. */
    public static Vec3 swept(Vec3 v, Vec3 way, Vec3 to, MigrationConfig.Lane lane) {
        double k = v.y < -MigrationConfig.catchFall() ? Math.max(MigrationConfig.catchPush(), lane.push()) : lane.push();
        // the last term makes good what gravity takes each tick, so they ride its middle, not its underside
        Vec3 want = way.scale(lane.pushMax()).add(to.scale(MigrationConfig.undertowPull())).add(0, k <= 0 ? 0 : 0.08 * (1 - k) / k, 0);
        return v.lerp(want, k);
    }

    /** A fall slowed to a gentle one. */
    public static Vec3 ease(Vec3 v) {
        double most = -MigrationConfig.easedFall();
        return v.y >= most ? v : new Vec3(v.x, Mth.lerp(0.3, v.y, most), v.z);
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

    /** A glider's velocity after a tick among {@code rays} Skyrays, {@code moons} Moonfish and {@code lances} Skylances. */
    public static Vec3 carried(Vec3 v, Vec3 look, int rays, int moons, int lances) {
        int need = SkyFlyersConfig.draftFish();
        if (need <= 0) return v;
        if (rays >= need && v.length() < SkyFlyersConfig.skyrayPushMax()) v = v.add(look.scale(SkyFlyersConfig.skyrayPush()));
        if (moons >= need && v.y < SkyFlyersConfig.moonfishLiftMax()) v = v.add(0, SkyFlyersConfig.moonfishLift(), 0);
        if (lances >= need && look.y > 0.1 && v.length() < SkyFlyersConfig.skylancePushMax()) v = v.add(look.scale(SkyFlyersConfig.skylancePush()));
        return v;
    }
}
