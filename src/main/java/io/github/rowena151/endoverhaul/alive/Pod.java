package io.github.rowena151.endoverhaul.alive;

import io.github.rowena151.endoverhaul.config.MobLifeConfig;
import io.github.rowena151.endoverhaul.entity.VoidDrifter;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * One Void Drifter's place in its pod (server only, never saved): it swims with the others near it, the way the one they
 * go by is going; when one leaps clear of the tears the rest follow it up one after another; hurt one and all of them
 * make off from there together. A Drifter with a rider leads any wild ones it passes. Now and then two draw up nose to nose
 * and greet, and some of those go off round each other after it; one that swims behind another may nip it in its strands;
 * small ones play, and go up out of the tears after it; and under a dragon each lies still and folds itself up.
 */
public final class Pod {
    private final VoidDrifter self;
    private List<VoidDrifter> near = List.of();
    private int breachIn, tries, boltTicks;
    /** Whom it has turned to, to greet or to play with; how long they have been together, and until when it tries (its own ticks). */
    @Nullable private VoidDrifter friend;
    private boolean plays, asked;
    private int met, until, companyReady;
    /** What the two are up to besides: round and round each other once they have greeted, or a nip from behind; ticks into it (0: not yet), and into the clip of the nip. */
    private enum Game { NONE, WHEEL, NIP }

    private Game game = Game.NONE;
    private int round, bite;
    private Vec3 middle = Vec3.ZERO;
    private double out, angle;
    private float aim;
    /** Ticks into lying low under a dragon (0: it isn't), and when it may again. */
    private int low, lowReady;
    @Nullable private Entity dread;

    public Pod(VoidDrifter self) {
        this.self = self;
        guard = new PodGuard(self);
        companyReady = 200 + self.getRandom().nextInt(400);
    }

    /** Others of its kind close enough to swim with, as of its last look round. */
    public List<VoidDrifter> near() {
        return near;
    }

    private void look() {
        int r = MobLifeConfig.podRange();
        near = !MobLifeConfig.enabled() || r <= 0 ? List.of()
                : self.level().getEntitiesOfClass(VoidDrifter.class, self.getBoundingBox().inflate(r, 6, r), d -> d != self && d.isAlive() && !d.isNoAi());
    }

    /** The one it goes by: a ridden one, else a grown one before a young one, a large one before a small one, the eldest first; null when that is itself. */
    @Nullable
    public VoidDrifter leader() {
        VoidDrifter best = self;
        for (VoidDrifter d : near) if (d.isAlive() && rank(d) > rank(best)) best = d;
        return best == self ? null : best;
    }

    private static long rank(VoidDrifter d) {
        return (d.isVehicle() ? 4L << 32 : 0) + (d.isBaby() ? 0 : 2L << 32) + (d.isLarge() ? 1L << 32 : 0) - d.getId();
    }

    /** Once a server tick while it floats with nobody steering. */
    public void tick() {
        if ((self.tickCount + self.getId()) % 20 == 0) look();
        if (boltTicks > 0) boltTicks--;
        guard.tick();
        if (guard.busy()) return;
        cower();
        company();
        if (still()) return;
        if (breachIn > 0 && --breachIn == 0 && !self.breach() && tries-- > 0) { // no room just now: it turns, and tries again
            self.turnToOpenTears();
            breachIn = 8;
        }
        int every = MobLifeConfig.breachInterval(), lith = MobLifeConfig.lithBreachInterval();
        if (lith > 0 && self.underLith()) every = every <= 0 ? lith : Math.min(every, lith); // they go up to it as it passes
        if (breachIn == 0 && friend == null && every > 0 && MobLifeConfig.enabled() && !self.isLeashed() && self.getRandom().nextInt(every) == 0 && self.breach()) follow();
    }

    /** It has leapt: the others go up after it, the nearest first. Public for tests and films. */
    public void follow() {
        look();
        for (VoidDrifter d : near)
            if (!d.isVehicle() && !d.isLeashed() && d.pod().breachIn == 0 && d.pod().friend == null && d.getRandom().nextInt(4) != 0) {
                d.pod().breachIn = 6 + (int) (d.distanceTo(self) * 2) + d.getRandom().nextInt(12);
                d.pod().tries = 12;
            }
    }

    /** It lies where it is: folded up under a dragon, or face to face with another. */
    public boolean still() {
        return guard.still() || low > 0 || friend != null && met > 0;
    }

    /** Lying low under a dragon. */
    public boolean cowering() {
        return low >= FOLD;
    }

    /** Face to face with another. */
    public boolean meeting() {
        return friend != null && met > 0;
    }

    /** Drawing up to another, or with it. */
    public boolean withFriend() {
        return friend != null;
    }

    private static final int GLIDE_OUT = 8, FOLD = 34;

    /** Swimming, not still sliding on from a leap or a flight: it stops by coasting, ten times as far as it goes in a tick. */
    private boolean slow() {
        return self.getDeltaMovement().horizontalDistanceSqr() < 0.12 * 0.12;
    }

    private boolean free() {
        return self.isAlive() && !self.isNoAi() && !self.isVehicle() && !self.isLeashed() && !self.isInLove() && !self.underLith() && self.hurtTime == 0 && !bolting()
                && breachIn == 0 && low == 0 && !self.leaping();
    }

    /** A dragon goes over: it stops, looks up, and folds itself small till it has gone. */
    private void cower() {
        if (low == 0) {
            if ((self.tickCount + self.getId()) % 10 != 0 || self.tickCount < lowReady || !MobLifeConfig.enabled() || self.isVehicle() || bolting()) return;
            dread = Minds.terrorOver(self);
            if (dread == null) return;
            drop();
        }
        low++;
        if (low == GLIDE_OUT) self.mood("look_up"); // once it has lost its way
        if (low == FOLD) self.mood("cower");
        if (low < MobLifeConfig.dreadTicks() && dread != null && Minds.over(self, dread, MobLifeConfig.dreadRange() + 8.0) && !self.isVehicle() && self.hurtTime == 0) return;
        rise();
    }

    /** No longer lying low. */
    private void rise() {
        if (low == 0) return;
        if (low >= FOLD) self.endMood("cower");
        low = 0;
        dread = null;
        lowReady = self.tickCount + MobLifeConfig.dreadCooldown();
    }

    /** Draws up to another and greets it, or, both of them small, plays with it. */
    private void company() {
        if (friend == null) {
            int every = Math.min(rate(MobLifeConfig.greetInterval()), small(self) ? rate(MobLifeConfig.playInterval()) : Integer.MAX_VALUE);
            if (near.isEmpty() || every == Integer.MAX_VALUE || self.tickCount < companyReady || self.getRandom().nextInt(every) != 0) return;
            for (VoidDrifter d : near)
                if (d.distanceToSqr(self) < 12 * 12 && d.tickCount >= d.pod().companyReady && (self.getRandom().nextInt(3) == 0 && nip(d) || (self.getRandom().nextInt(3) == 0 ? wheel(d) : meet(d)))) return;
            return;
        }
        Pod o = friend.pod();
        if (o.friend != self || !free() || !friend.isAlive() || self.tickCount > until && met == 0) {
            drop();
            return;
        }
        if (round > 0) {
            if (game == Game.WHEEL) round();
            else nipping();
            return;
        }
        double want = room(friend) + 0.4;
        if (met > 0 || !self.turningBack()) self.swimTo(toward(friend.position().subtract(self.position())), 20);
        if (met == 0 && (friend.distanceToSqr(self) > want * want || !slow() || self.turningBack())) return;
        if (friend.distanceToSqr(self) > (want + 3) * (want + 3)) { // carried off from each other: that was it
            drop();
            return;
        }
        met++;
        if (plays) {
            if (met == (asked ? 14 : 50) || met == (asked ? 86 : 122)) self.mood("play"); // by turns
            if (met < 160) return;
            part();
        } else {
            if (met == (asked ? 14 : 40)) {
                self.mood("greet");
                self.playAmbientSound();
            }
            if (met > MobLifeConfig.greetTicks() + 30 && !(game == Game.WHEEL && begin())) part();
        }
    }

    /** The end of it, for both at once: each turns away, and two that played leap, one after the other. */
    private void part() {
        VoidDrifter other = friend;
        other.pod().leave(self);
        leave(other);
    }

    private void leave(VoidDrifter other) {
        boolean played = plays;
        drop();
        self.swimTo(toward(self.position().subtract(other.position())), played ? 90 : 60);
        if (!played) return;
        breachIn = asked ? 60 : 72;
        tries = 12;
    }

    /** About to leap. */
    public boolean rising() {
        return breachIn > 0;
    }

    private static int rate(int every) {
        return every <= 0 ? Integer.MAX_VALUE : every;
    }

    private static boolean small(VoidDrifter d) {
        return d.isBaby() || !d.isLarge();
    }

    /** Sets the two drawing up to each other: to play if both are small, else to greet. Returns whether both were free to. */
    public boolean meet(VoidDrifter d) {
        if (friend != null || d.pod().friend != null || !free() || !d.pod().free()) return false;
        turnTo(d, true);
        d.pod().turnTo(self, false);
        return true;
    }

    private void turnTo(VoidDrifter d, boolean first) {
        friend = d;
        game = Game.NONE;
        round = bite = 0;
        asked = first;
        plays = small(self) && small(d) && MobLifeConfig.playInterval() > 0;
        met = 0;
        until = self.tickCount + MobLifeConfig.greetWait();
    }

    private void drop() {
        if (friend == null) return;
        friend = null;
        round = 0;
        companyReady = self.tickCount + MobLifeConfig.greetCooldown() / 2 + self.getRandom().nextInt(MobLifeConfig.greetCooldown() + 1);
    }

    /** Of the wheel: how long the two go round (scripts/models/mount_pastimes.py WHEEL_D), and how far out from the middle, in body widths. */
    private static final int WHEEL = 130;
    private static final double RING = 0.6;

    /** Sets the two drawing up to each other, to greet and then to go round after each other's strands. Returns whether both were free to. */
    public boolean wheel(VoidDrifter d) {
        if (!meet(d)) return false;
        game = d.pod().game = Game.WHEEL;
        plays = d.pod().plays = false;
        return true;
    }

    /** At a game with another. */
    public boolean playing() {
        return friend != null && round > 0;
    }

    /** They have greeted; if the tears are open all about them, round they go. */
    private boolean begin() {
        Vec3 mid = self.position().add(friend.position()).scale(0.5);
        if (!self.openTears(mid.x, mid.z, self.getBbWidth() * (RING + 0.6))) return false;
        turnRound(mid);
        friend.pod().turnRound(mid);
        return true;
    }

    private void turnRound(Vec3 mid) {
        Vec3 off = self.position().subtract(mid).multiply(1, 0, 1);
        middle = mid;
        out = off.length();
        angle = toward(off);
        round = 1;
        self.mood("wheel_play");
    }

    /** One tick of it: in to the ring, faster and faster, and off along it. */
    private void round() {
        round++;
        double go = Math.min(1, round / 24.0), ring = Mth.lerp(Mth.smoothstep(Math.min(1, round / 44.0)), out, RING * (self.getBbWidth() + friend.getBbWidth()) / 2);
        angle += go * (3.4 + 2.6 * Mth.smoothstep(Mth.clamp((round - 40) / 45.0, 0, 1)));
        aim = (float) angle + 90;
        self.setYRot(Mth.approachDegrees(self.getYRot(), aim, 9));
        drive(middle.add(Vec3.directionFromRotation(0, (float) angle).scale(ring)), 0.42);
        if (round > 40 && round % 9 == 0) spray(-0.5, 5);
        if (round < WHEEL) return;
        VoidDrifter other = friend;
        drop();
        other.pod().drop();
        self.swimTo(aim - 40, 60); // off outward, each its own way
        other.swimTo(other.getYRot() - 40, 60);
    }

    /** Moves it to {@code to} this tick, or as far of that as {@code most}. */
    private void drive(Vec3 to, double most) {
        Vec3 way = to.subtract(self.position()).multiply(1, 0, 1);
        double d = way.length();
        if (d > most) way = way.scale(most / d);
        self.setDeltaMovement(way.x, self.getDeltaMovement().y, way.z);
    }

    private void spray(double along, int n) {
        double w = self.getBbWidth(), y = self.tearsSurface();
        if (!(self.level() instanceof net.minecraft.server.level.ServerLevel sl) || Double.isNaN(y)) return;
        Vec3 at = self.position().add(Vec3.directionFromRotation(0, self.getYRot()).scale(along * w));
        sl.sendParticles(io.github.rowena151.endoverhaul.registry.ModWeather.VOID_SPARK.get(), at.x, y + 0.1, at.z, n, w * 0.15, 0.05, w * 0.15, 0.12);
    }

    /** The moments of nip_play and nip_flick, ticks: it has a strand, it is off with its mouth open, both are done. */
    private static final int HAS = 46, OFF = 60, DONE = 103;
    /** From middle to middle, in body widths, when the one has the other's strands in its mouth. */
    private static final double BEHIND = 2.55;

    /** Goes up behind {@code d}, who swims before it, for a nip at its strands. Returns whether both were free to, and lay so. */
    public boolean nip(VoidDrifter d) {
        Vec3 off = self.position().subtract(d.position()).multiply(1, 0, 1);
        double w = d.getBbWidth();
        if (friend != null || d.pod().friend != null || !free() || !d.pod().free() || Math.abs(self.getBbWidth() - w) > 0.3 * w || off.length() < 1.9 * w || off.length() > 3.2 * w + 1
                || off.normalize().dot(Vec3.directionFromRotation(0, d.getYRot())) > -0.75 || Math.abs(Mth.wrapDegrees(self.getYRot() - d.getYRot())) > 70 || self.turningBack() || d.turningBack()) return false;
        turnTo(d, true);
        d.pod().turnTo(self, false);
        game = d.pod().game = Game.NIP;
        plays = d.pod().plays = false;
        round = d.pod().round = met = d.pod().met = 1;
        aim = d.pod().aim = d.getYRot();
        return true;
    }

    private void nipping() {
        round++;
        if (bite > 0) bite++;
        Vec3 way = Vec3.directionFromRotation(0, aim);
        double w = self.getBbWidth();
        if (!asked) { // it swims on, slower and slower, and knows nothing
            double v = bite == 0 ? Math.max(0, 0.06 - round * 0.002) : bite >= OFF + 4 && bite < OFF + 18 ? 0.04 * w * 0.8 : 0;
            drive(self.position().add(way.scale(v)), 0.2);
            if (bite == HAS) self.playAmbientSound();
            if (bite == OFF - 4 || bite == OFF + 3) spray(-1.2, 16);
            return;
        }
        Vec3 place = friend.position().subtract(way.scale(BEHIND * w));
        if (bite == 0) {
            drive(place, 0.13);
            if (place.subtract(self.position()).horizontalDistance() < 0.12 && Math.abs(Mth.wrapDegrees(self.getYRot() - aim)) < 6) {
                bite = friend.pod().bite = 1;
                self.mood("nip_play");
                friend.mood("nip_flick");
            } else if (round > 160) part();
            return;
        }
        if (bite < OFF) drive(place, 0.05);
        else drive(self.position().subtract(way.scale(bite < OFF + 16 ? 0.03 * w * (OFF + 16 - bite) / 12.0 : 0)), 0.2);
        if (bite == HAS) self.playSound(io.github.rowena151.endoverhaul.registry.ModSounds.VOID_DRIFTER_EAT.get(), 0.6F, 1.3F);
        if (bite == OFF + 2) spray(0.8, 14);
        if (bite >= DONE) part();
    }

    /** How far apart the two lie so that neither's head is in the other: a head reaches a third of its body's width past the hit box. */
    private double room(VoidDrifter d) {
        return (self.getBbWidth() + d.getBbWidth()) * 0.9 + 0.8;
    }

    /** The heading that keeps it with its pod; NaN when it leads, is alone, or is in its place. */
    public float heading() {
        if (guard.busy()) return guard.heading();
        if (friend != null && round > 0) return aim;
        if (friend != null) return toward(friend.position().subtract(self.position()));
        VoidDrifter lead = leader();
        if (lead == null || self.isLeashed()) return Float.NaN;
        for (VoidDrifter d : near) { // room for each one's body
            double want = room(d);
            if (d.distanceToSqr(self) < want * want) return toward(self.position().subtract(d.position()));
        }
        double keep = 4 + room(lead);
        return lead.distanceToSqr(self) > keep * keep ? toward(lead.position().subtract(self.position())) : lead.getYRot();
    }

    static float toward(Vec3 to) {
        return (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90;
    }

    private final PodGuard guard;

    /** Who stands up for the pod: this one, when it does. */
    public PodGuard guard() {
        return guard;
    }

    /** {@code by} struck it: the nearest large one of the pod that dares stands up to them, while the rest make off. */
    public void struck(net.minecraft.world.entity.LivingEntity by) {
        look();
        VoidDrifter d = PodGuard.of(self, near, by);
        if (d == null) return;
        d.pod().drop();
        d.pod().rise();
        d.pod().boltTicks = 0;
        d.pod().breachIn = 0;
        d.pod().guard.stand(by);
    }

    /** One of the pod was hurt from {@code from}: all of them turn away and go. */
    public void bolt(Vec3 from) {
        look();
        flee(from);
        for (VoidDrifter d : near) if (!d.isVehicle() && !d.isLeashed()) d.pod().flee(from);
    }

    void flee(Vec3 from) {
        if (!MobLifeConfig.enabled() || guard.busy()) return;
        drop();
        boltTicks = MobLifeConfig.podBoltTicks();
        self.forgetShore();
        self.swimTo(toward(self.position().subtract(from)), boltTicks);
    }

    /** In a hurry: making off from something, or at it. */
    public boolean hurrying() {
        return bolting() || guard.busy();
    }

    /** Making off from something: it swims harder. */
    public boolean bolting() {
        return boltTicks > 0;
    }
}
