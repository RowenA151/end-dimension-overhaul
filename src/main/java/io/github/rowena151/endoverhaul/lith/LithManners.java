package io.github.rowena151.endoverhaul.lith;

import io.github.rowena151.endoverhaul.alive.Minds;
import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.config.MobLifeConfig;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * What a Lith minds besides its lane (server only, never saved): about to leave, it waits for somebody who is on the way
 * to it; it gives under whoever steps up on it; two that pass bow to each other; and with nobody aboard it plays dead
 * under a dragon, a rock like any other. It is never anywhere but on its lane: waiting only holds the lane's clock.
 */
public final class LithManners {
    /** Ticks after a runner last ran toward it that it still counts on them; ticks the other takes to answer a greeting. */
    private static final int GRACE = 15, ANSWER = 45;
    private final Lith self;
    private int waited, seen = -1000, answerAt, greetReady, dreadReady, dead, stepReady;
    private boolean laden;
    @Nullable private Entity dread;

    LithManners(Lith self) {
        this.self = self;
        greetReady = 60 + self.getRandom().nextInt(200);
    }

    /** Playing dead. */
    public boolean playingDead() {
        return dread != null;
    }

    /** How long it has waited at this shore for somebody. */
    public int waited() {
        return waited;
    }

    /** Once a tick; whether it stays where it is this tick. */
    boolean holds(ServerLevel level, LithLanes.Lane lane, long now) {
        if (!MobLifeConfig.enabled()) return false;
        boolean aboard = step(level);
        boolean docked = Lith.state(lane, now).dock() != LithPath.Dock.NONE;
        if (dead(aboard, docked)) return true;
        greet(level);
        if (!docked) {
            waited = 0;
            return false;
        }
        // Held one tick back, it is still the tick before it leaves next time round.
        if (Lith.state(lane, now + 1).dock() != LithPath.Dock.NONE || waited >= MobLifeConfig.lithWaitTicks()) return false;
        if (!comingFor(level)) return false;
        if (waited++ == 0) say("greet", 0.85F); // it has seen them
        return true;
    }

    /** Whether a player is on the way to it: near, and moving toward it, or was a moment ago. */
    private boolean comingFor(ServerLevel level) {
        double r = MobLifeConfig.lithWaitRange();
        for (Player p : level.players()) {
            if (p.isSpectator() || p.isPassenger() || p.getAbilities().flying || p.distanceToSqr(self) > r * r || standing(p)) continue;
            Vec3 to = self.position().subtract(p.position()).multiply(1, 0, 1), v = p.getKnownMovement().multiply(1, 0, 1);
            if (v.length() > 0.08 && v.normalize().dot(to.normalize()) > 0.7) seen = self.tickCount;
        }
        return self.tickCount - seen <= GRACE;
    }

    private boolean standing(Entity e) {
        return e.getBoundingBox().intersects(self.getBoundingBox().inflate(0, 0.3, 0)) && e.getY() > self.getY() + self.getBbHeight() * 0.6;
    }

    /** Gives under a new weight. Returns whether anybody is aboard. */
    private boolean step(ServerLevel level) {
        if (self.tickCount % 2 != 0) return laden;
        boolean now = self.isVehicle();
        if (!now) for (Player p : level.players()) if (!p.isSpectator() && !p.getAbilities().flying && p.distanceToSqr(self) < 25 && standing(p)) now = true;
        if (now && !laden && self.tickCount > 40 && self.tickCount >= stepReady) {
            self.triggerAnim(Anims.ACTION, "settle");
            self.playSound(ModSounds.LITH_DOCK.get(), 0.35F, 1.3F);
        }
        if (laden && !now) stepReady = self.tickCount + 30;
        return laden = now;
    }

    /** Under a dragon, with nobody on its back to carry on for. Not at a shore: there a Mooring may hold its clock too. */
    private boolean dead(boolean aboard, boolean docked) {
        if (dread == null) {
            if (aboard || docked || self.tickCount < dreadReady || (self.tickCount + self.getId()) % 10 != 0) return false;
            dread = Minds.terrorOver(self);
            if (dread == null) return false;
            dead = 0;
            self.playSound(ModSounds.LITH_DOCK.get(), 0.5F, 0.7F);
        }
        if (++dead < MobLifeConfig.dreadTicks() && !aboard && !docked && self.hurtTime == 0 && Minds.over(self, dread, MobLifeConfig.dreadRange() + 8.0)) return true;
        dread = null;
        dreadReady = self.tickCount + MobLifeConfig.dreadCooldown();
        self.triggerAnim(Anims.ACTION, "settle"); // it shakes itself loose
        return false;
    }

    private void greet(ServerLevel level) {
        if (answerAt > 0 && self.tickCount >= answerAt) {
            answerAt = 0;
            say("greet", 0.75F);
        }
        int r = MobLifeConfig.lithGreetRange();
        if (r <= 0 || self.tickCount < greetReady || (self.tickCount + self.getId()) % 20 != 0 || self.growth() < 1) return;
        for (Lith o : level.getEntitiesOfClass(Lith.class, self.getBoundingBox().inflate(r), o -> o != self && o.isAlive() && !o.limping() && o.distanceToSqr(self) < r * r))
            if (greet(o)) return;
    }

    /** Bows to {@code o}, which bows back. Returns whether both were free to. Public for tests and films. */
    public boolean greet(Lith o) {
        LithManners m = o.manners();
        if (self.tickCount < greetReady || o.tickCount < m.greetReady || playingDead() || m.playingDead()) return false;
        say("greet", 1);
        m.answerAt = o.tickCount + ANSWER;
        rest();
        m.rest();
        return true;
    }

    private void rest() {
        greetReady = self.tickCount + MobLifeConfig.greetCooldown() / 2 + self.getRandom().nextInt(MobLifeConfig.greetCooldown() + 1);
    }

    /** Free to greet at once. For tests and films. */
    public void sociable() {
        greetReady = 0;
    }

    private void say(String clip, float pitch) {
        self.triggerAnim(Anims.ACTION, clip);
        self.playSound(ModSounds.LITH_DRIFT.get(), 1.2F, 0.7F * pitch);
    }
}
