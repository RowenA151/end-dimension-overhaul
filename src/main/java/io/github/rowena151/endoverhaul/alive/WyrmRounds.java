package io.github.rowena151.endoverhaul.alive;

import io.github.rowena151.endoverhaul.config.MobLifeConfig;
import io.github.rowena151.endoverhaul.entity.Wyrm;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** What Wyrms do in the air for no reason but each other, or you (server only, never saved). */
public final class WyrmRounds {
    private WyrmRounds() {}

    /** Flies it toward {@code to}, no faster than {@code speed}, body along its way. */
    private static void fly(Wyrm w, Vec3 to, double speed) {
        Vec3 d = to.subtract(w.position());
        Vec3 v = d.length() > speed ? d.normalize().scale(speed) : d;
        w.setDeltaMovement(w.getDeltaMovement().lerp(v, 0.3));
        if (v.horizontalDistanceSqr() < 1.0E-4) return;
        w.setYRot(Mth.approachDegrees(w.getYRot(), (float) (Mth.atan2(v.z, v.x) * Mth.RAD_TO_DEG) - 90, 14));
        w.yBodyRot = w.getYRot();
    }

    /** One dance, shared by both in it: they circle each other, closing in, and wind up into the air round one line. */
    public static final class Dance {
        final Wyrm a, b;
        final Vec3 middle;
        /** The side the first one comes from, so neither has to push through the other to its place. */
        final double from;
        int t;

        Dance(Wyrm a, Wyrm b) {
            this.a = a;
            this.b = b;
            middle = a.position().add(b.position()).scale(0.5);
            from = Math.atan2(a.getZ() - middle.z, a.getX() - middle.x);
        }

        /** Where {@code w} should be now. */
        Vec3 place(Wyrm w) {
            double most = MobLifeConfig.wyrmDanceTicks(), u = Math.min(1, t / most);
            double r = Mth.lerp(Math.min(1, u * 2), 3.2, 1.5) + (u > 0.85 ? (u - 0.85) * 12 : 0);
            double turn = from + t * 0.075 + (w == a ? 0 : Math.PI);
            return middle.add(Math.cos(turn) * r, Math.max(0, u - 0.2) * RISE / 0.8, Math.sin(turn) * r);
        }
    }

    private static final double RISE = 6;

    /** Now and then two that meet spiral up round each other, and part with a shake. */
    public static final class DanceGoal extends Goal {
        private final Wyrm self;
        private int ready;

        public DanceGoal(Wyrm self) {
            this.self = self;
            ready = 200 + self.getRandom().nextInt(400);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (self.dance != null) return true;
            int every = MobLifeConfig.greetInterval();
            if (every <= 0 || !MobLifeConfig.enabled() || self.tickCount < ready || self.getRandom().nextInt(reducedTickDelay(every)) != 0 || !self.idle()) return false;
            for (Wyrm w : self.level().getEntitiesOfClass(Wyrm.class, self.getBoundingBox().inflate(14, 8, 14), w -> w != self)) if (self.hasLineOfSight(w) && begin(self, w)) return true;
            return false;
        }

        @Override
        public boolean canContinueToUse() {
            Dance d = self.dance;
            return d != null && d.t < MobLifeConfig.wyrmDanceTicks() && still(d.a, d) && still(d.b, d);
        }

        private static boolean still(Wyrm w, Dance d) {
            return w.isAlive() && w.dance == d && w.idle() && w.hurtTime == 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            self.getNavigation().stop();
        }

        @Override
        public void tick() {
            Dance d = self.dance;
            if (d == null) return;
            if (self == d.a) {
                // it begins once both are at their places
                boolean there = d.a.distanceToSqr(d.place(d.a)) < 4 && d.b.distanceToSqr(d.place(d.b)) < 4;
                if (d.t > 0 || there || ++waited > 160) d.t++;
                if (d.t % 90 == 1) (d.t % 180 == 1 ? d.a : d.b).playAmbientSound();
            }
            fly(self, d.place(self), d.t == 0 ? 0.18 : 0.32);
            Wyrm o = self == d.a ? d.b : d.a;
            self.getLookControl().setLookAt(o, 30, 30);
            if (d.t > 0 && self.tickCount % 3 == 0 && self.level() instanceof ServerLevel sl) // breath off its flanks, that shows the spiral it draws
                sl.sendParticles(ModWeather.ABYSS_BREATH.get(), self.getX(), self.getY(0.5), self.getZ(), 1, 0.1, 0.1, 0.1, 0);
        }

        private int waited;

        @Override
        public void stop() {
            Dance d = self.dance;
            self.dance = null;
            waited = 0;
            ready = self.tickCount + MobLifeConfig.greetCooldown() / 2 + self.getRandom().nextInt(MobLifeConfig.greetCooldown() + 1);
            if (d == null) return;
            if (d.t >= MobLifeConfig.wyrmDanceTicks()) self.play(self == d.a ? "shake" : "stretch");
            self.getNavigation().stop();
        }
    }

    /** Sets {@code a} and {@code b} dancing, if both are free to and there is room. For tests and films too. */
    public static boolean begin(Wyrm a, Wyrm b) {
        if (a.dance != null || b.dance != null || !a.idle() || !b.idle() || a.isHatchling() || b.isHatchling()) return false;
        Dance d = new Dance(a, b);
        if (!a.level().noBlockCollision(null, new AABB(d.middle, d.middle).inflate(4, 0.5, 4).expandTowards(0, RISE + 1, 0))) return false;
        a.dance = b.dance = d;
        return true;
    }

    /** A tended Wyrm that has not seen anybody for a while comes down to whoever comes home, and goes round them once or twice. */
    public static final class WelcomeGoal extends Goal {
        private final Wyrm self;
        @Nullable private Player who;
        private int t, there;
        /** Until when somebody near it is no news. */
        private int known;
        private double at;

        public WelcomeGoal(Wyrm self) {
            this.self = self;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            int again = MobLifeConfig.wyrmWelcomeAfter();
            if (again <= 0 || !MobLifeConfig.enabled() || !self.isTended() || (self.tickCount + self.getId()) % 10 > 1) return false;
            Player p = self.level().getNearestPlayer(self, MobLifeConfig.curiousRange() * 1.5);
            if (p == null || p.isSpectator() || p.isPassenger() || !self.hasLineOfSight(p)) return false;
            boolean news = self.tickCount >= known;
            if (!self.idle() || self.isHatchling()) return false;
            known = self.tickCount + again;
            who = p;
            return news;
        }

        @Override
        public boolean canContinueToUse() {
            return who != null && who.isAlive() && who.level() == self.level() && !who.isSpectator() && self.idle() && self.hurtTime == 0 && there < 130 && t < 400
                    && who.distanceToSqr(self) < 32 * 32;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            t = there = 0;
            self.getNavigation().stop();
            self.playAmbientSound();
            at = Math.atan2(self.getZ() - who.getZ(), self.getX() - who.getX());
        }

        @Override
        public void tick() {
            t++;
            LivingEntity p = who;
            if (p == null) return;
            double r = 2.4 + self.getBbWidth() / 2;
            if (there > 0 || self.position().subtract(p.position()).horizontalDistance() < r + 1.5) {
                there++;
                at += 0.085;
            }
            Vec3 to = p.position().add(Math.cos(at) * r, 1.3 + 0.35 * Mth.sin(t * 0.07F), Math.sin(at) * r);
            fly(self, to, there > 0 ? 0.3 : 0.26);
            self.getLookControl().setLookAt(p, 30, 30);
        }

        @Override
        public void stop() {
            if (there >= 130) self.play("tail_flick");
            who = null;
            known = self.tickCount + MobLifeConfig.wyrmWelcomeAfter();
        }

        /** As if nobody had been here for long. For tests and films. */
        public void forget() {
            known = 0;
        }
    }
}
