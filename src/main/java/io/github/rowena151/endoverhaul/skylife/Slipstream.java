package io.github.rowena151.endoverhaul.skylife;

import io.github.rowena151.endoverhaul.config.SkyFlyersConfig;
import io.github.rowena151.endoverhaul.puffwisp.Puffwisp;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * What the sky's creatures do to a player's flight. Glide among {@code skyfish.draftFish} skyfish and they carry you:
 * Skyrays push you on the way you look, Moonfish buoy you up. Come down on a giant Puffwisp and it throws you back up.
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
        if (!p.isFallFlying() || SkyFlyersConfig.draftFish() <= 0) return;
        int rays = 0, moons = 0, r = SkyFlyersConfig.draftRange();
        for (Skyfish f : p.level().getEntitiesOfClass(Skyfish.class, p.getBoundingBox().inflate(r), f -> f.isAlive() && f.distanceToSqr(p) <= (double) r * r)) {
            if (f.species() == Skyfish.Species.SKYRAY) rays++;
            else moons++;
        }
        p.setDeltaMovement(carried(p.getDeltaMovement(), p.getLookAngle(), rays, moons));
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
