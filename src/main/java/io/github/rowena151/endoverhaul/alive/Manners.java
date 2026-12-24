package io.github.rowena151.endoverhaul.alive;

import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.anim.SafeGeoEntity;
import io.github.rowena151.endoverhaul.config.MobLifeConfig;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * The small moments of those that keep no herd (the First, the Hollow, the Peeled, the Custodian, the Threshold Keeper and
 * its Shellwards, the Onlookers): with nothing else to do they start at a noise or at a stranger who walks up, look up at
 * a dragon that goes over, and greet one of their own they stand near. Its clips are on {@link Anims#manners}. Server only.
 */
public final class Manners {
    /** One with such moments. */
    public interface Mannered {
        Manners manners();

        /** Whether it has nothing better to do: not fighting, hunting, at work or held. */
        boolean calm();

        /** Whether it hangs in the air and never stands still: its moments then play as it goes. */
        default boolean floats() {
            return false;
        }

        /** Shut down at its post: all it does is stir. */
        default boolean dormant() {
            return false;
        }

        /** Whether it starts at a stranger who walks up. */
        default boolean wary() {
            return true;
        }

        /** Whether it knows {@code other} for one of its own. */
        default boolean kin(Mob other) {
            return other.getClass() == getClass();
        }

        /** What it makes of a noise when dormant; the others perk up. */
        String STIR = "stir";
    }

    /** How often it looks round, ticks. */
    private static final int LOOK = 10;
    /** Ticks it must have stood before a moment begins: one sent while it still walks on screen is dropped there. */
    private static final int STILL = 8;
    /** Ticks a moment takes to blend in and out again, on top of its clip. */
    private static final int BLEND = 10;
    /** A stranger who came counts as still there until this many times as far off. */
    private static final double GONE = 1.5;
    /** Ticks after which the other answers a greeting. */
    private static final int ANSWER = 14;
    /** Ticks a noise takes to cross a block. */
    private static final double SOUND = 0.4;
    /** Degrees a tick it turns to what it looks at. */
    private static final float TURN = 6;

    private final Mob self;
    private final Mannered who;
    /** The moments its model has clips for, and how long each takes, ticks. */
    private final Map<String, Integer> clips;
    private int busyUntil, perkAt, greetAt, dreadAt, stood;
    private double lastX, lastZ;
    private boolean near;
    /** A noise on its way to it, or a greeting it is about to give back, and when it gets there. */
    private int soonAt;
    @Nullable
    private String soon;
    @Nullable
    private Vec3 soonFrom, facing;
    @Nullable
    private String shown;

    public <T extends Mob & Mannered & SafeGeoEntity> Manners(T of, Map<String, Integer> clips) {
        self = of;
        who = of;
        this.clips = clips;
        greetAt = of.getRandom().nextInt(400);
    }

    /** The moment it showed last, or null. For tests. */
    @Nullable
    public String shown() {
        return shown;
    }

    /** Whether it keeps its place for a moment now. */
    public boolean holding() {
        return self.tickCount < busyUntil && who.calm();
    }

    /** It is at something of its own ({@code antic/}) for {@code ticks}: no mood of its begins meanwhile, and whoever is here has been noticed. */
    public void occupy(int ticks) {
        busyUntil = Math.max(busyUntil, self.tickCount + ticks);
        near = true;
    }

    private boolean free() {
        return self.isAlive() && !self.isNoAi() && self.tickCount >= busyUntil && soon == null && ready();
    }

    private boolean ready() {
        return (who.floats() || stood >= STILL && self.onGround()) && !self.isLeashed() && !self.isPassenger() && who.calm();
    }

    /** Once a tick, on the server. */
    public void tick(ServerLevel level) {
        double dx = self.getX() - lastX, dz = self.getZ() - lastZ; // xo is already today's where a mob asks before it moves
        lastX = self.getX();
        lastZ = self.getZ();
        stood = dx * dx + dz * dz > 1.0E-4 ? 0 : stood + 1;
        if (soon != null && self.tickCount >= soonAt) {
            String s = soon;
            soon = null;
            if (ready()) begin(s, soonFrom);
        }
        if (facing != null) {
            if (holding()) face(facing);
            else facing = null;
        }
        if ((self.tickCount + self.getId()) % LOOK != 0 || !MobLifeConfig.enabled() || !free()) return;
        Player p = level.getNearestPlayer(self.getX(), self.getY(), self.getZ(), Math.max(MobLifeConfig.mannersSeenRange(), GONE * MobLifeConfig.mannersNoticeRange()), q -> !q.isSpectator());
        if (p == null) {
            near = false;
            return;
        }
        if (notice(p) || who.dormant() || dread()) return;
        int every = MobLifeConfig.greetInterval();
        if (self.tickCount >= greetAt && every > 0 && self.getRandom().nextInt(Math.max(1, every / LOOK)) == 0) greet(level);
    }

    private void face(Vec3 at) {
        if (who.dormant()) return; // it sits as it was set: a turned head would bring the body round after it
        self.getLookControl().setLookAt(at.x, at.y, at.z, 20F, 30F);
        if (who.floats()) return; // it goes where it drifts
        float yaw = (float) (Mth.atan2(at.z - self.getZ(), at.x - self.getX()) * Mth.RAD_TO_DEG) - 90F;
        self.setYRot(Mth.approachDegrees(self.getYRot(), yaw, TURN));
        self.yBodyRot = self.getYRot();
    }

    private boolean begin(String clip, @Nullable Vec3 at) {
        Integer ticks = clips.get(clip);
        if (ticks == null) return false;
        shown = clip;
        facing = at;
        busyUntil = self.tickCount + ticks + BLEND;
        if (!who.floats()) self.getNavigation().stop();
        ((SafeGeoEntity) self).triggerAnim(Anims.MOOD, clip);
        return true;
    }

    /** It shows {@code clip} toward {@code at} if it is free to and has it. Returns whether it does. */
    public boolean show(String clip, @Nullable Vec3 at) {
        return free() && begin(clip, at);
    }

    /** A noise at {@code at}: it starts, once the sound has got to it, not at every one of many. Returns whether it will. */
    public boolean hear(Vec3 at) {
        if (!free() || self.tickCount < perkAt || MobLifeConfig.mannersStartCooldown() <= 0) return false;
        start(at, 2 + (int) (Math.sqrt(self.distanceToSqr(at)) * SOUND));
        return true;
    }

    private void start(Vec3 at, int in) {
        perkAt = self.tickCount + MobLifeConfig.mannersStartCooldown();
        soon = who.dormant() ? Mannered.STIR : "perk";
        soonFrom = at;
        soonAt = self.tickCount + in;
    }

    /** A stranger has walked up, not sneaking. It starts once, not over and over while they stay. */
    private boolean notice(Player p) {
        double r = MobLifeConfig.mannersNoticeRange(), far = p.distanceToSqr(self);
        boolean came = far < r * r && !p.isShiftKeyDown() && !p.isInvisible() && (near || self.hasLineOfSight(p));
        boolean starts = who.wary() && came && !near && self.tickCount >= perkAt && MobLifeConfig.mannersStartCooldown() > 0;
        near = came || near && far < GONE * GONE * r * r;
        if (starts) start(p.getEyePosition(), 1);
        return starts;
    }

    private boolean dread() {
        if (self.tickCount < dreadAt || !clips.containsKey("look_up") || Minds.terrorOver(self) == null) return false;
        dreadAt = self.tickCount + MobLifeConfig.dreadCooldown();
        return begin("look_up", null);
    }

    /** It greets the nearest of its own it can see, and is answered. Returns whether there was one. Public for tests and films. */
    public boolean greet(ServerLevel level) {
        if (!clips.containsKey("greet") || !free() || who.dormant()) return false;
        double r = MobLifeConfig.mannersGreetRange();
        List<Mob> all = r <= 0 ? List.of() : level.getEntitiesOfClass(Mob.class, self.getBoundingBox().inflate(r, r / 2, r),
                m -> m != self && m instanceof Mannered f && who.kin(m) && f.manners().free() && !f.dormant() && self.hasLineOfSight(m));
        if (all.isEmpty()) return false;
        Mob other = all.get(0);
        for (Mob m : all) if (m.distanceToSqr(self) < other.distanceToSqr(self)) other = m;
        Manners o = ((Mannered) other).manners();
        greetAt = self.tickCount + MobLifeConfig.greetCooldown();
        o.greetAt = other.tickCount + MobLifeConfig.greetCooldown();
        begin("greet", other.getEyePosition());
        self.playAmbientSound();
        if (o.clips.containsKey("greet")) {
            o.soon = "greet";
            o.soonFrom = self.getEyePosition();
            o.soonAt = other.tickCount + ANSWER;
            if (!((Mannered) other).floats()) other.getNavigation().stop();
        }
        return true;
    }

    /** Keeps {@code mob} where it stands through a moment. Its {@link Mannered#manners} may not be there yet when this is made. */
    public static final class Hold extends Goal {
        private final Mob mob;

        public <T extends Mob & Mannered> Hold(T mob) {
            this.mob = mob;
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            Manners m = ((Mannered) mob).manners();
            return m.holding() || m.soon != null && m.ready();
        }

        @Override
        public void start() {
            mob.getNavigation().stop();
        }
    }
}
