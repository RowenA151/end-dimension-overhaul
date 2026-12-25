package io.github.rowena151.endoverhaul.alive;

import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.anim.SafeGeoEntity;
import io.github.rowena151.endoverhaul.config.MobLifeConfig;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;

/**
 * What those the dragons keep (Yoked, Wick, Stilled) do about each other and about you when they have nothing else to do:
 * they start at a stranger who walks up; in irons they duck when a dragon goes over, and free they look up at it; two that
 * stand near each other, of whatever kind, greet; and one with a friend is glad when they come home. Its clips are on
 * {@link Anims#folkMoods}. Server only.
 */
public final class FolkCompany {
    /** One of the dragons' people. */
    public interface Folk {
        FolkCompany company();

        /** Whether its irons are off. */
        boolean isUnbound();

        /** Whether it has nothing better to do: not fighting, at work, hiding or being freed. */
        boolean calm();

        /** Told to wait where it is, the name its clips have for that ("kneel", "rest"); null: it stands. */
        @Nullable
        default String waiting() {
            return null;
        }

        /** Whoever it follows, if they are in this world with it. */
        @Nullable
        default Player companion() {
            return null;
        }

        /** Whether {@code p} is whoever it follows. */
        default boolean knows(Player p) {
            return false;
        }

        SoundEvent cringeSound();
    }

    /** The moods there are clips for, with and without {@code free_} before them where both are listed. */
    public static final String[] MOODS = {"perk", "cringe", "greet", "free_perk", "free_look_up", "free_greet"};

    /** How often it looks round, ticks. */
    private static final int LOOK = 10;
    /** Ticks a mood takes at most, so that no other begins in it; and how long it keeps its place for one. */
    private static final int BUSY = 100, HOLD = 90;
    /** Ticks it must have stood before a mood begins: one sent while it still walks on screen is dropped there. */
    private static final int STILL = 8;
    /** A stranger who came counts as still there until this many times as far off. */
    private static final double GONE = 1.5;
    /** Ticks after which the other answers a greeting. */
    private static final int ANSWER = 14;

    private final Mob self;
    private final Folk folk;
    private int busyUntil, holdUntil, perkAt, greetAt, dreadAt;
    private int stood;
    private boolean near;
    /** A greeting it is about to give back, and when. */
    private int answerAt;
    /** Whom it looks at meanwhile, and whether it turns to them, body and all. */
    @Nullable
    private LivingEntity facing;
    private boolean turns;
    /** Game time at which its friend was last about (below 0: never yet), and whether they have been long away since it last showed it. */
    private long seen = -1;
    private boolean missed;
    @Nullable
    private String shown;

    public <T extends Mob & Folk & SafeGeoEntity> FolkCompany(T of) {
        self = of;
        folk = of;
        greetAt = of.getRandom().nextInt(400);
    }

    /** The mood it showed last, or null. For tests. */
    @Nullable
    public String shown() {
        return shown;
    }

    /** Whether it keeps its place for a mood now (its stand-still goal asks). */
    public boolean holding() {
        if (self.tickCount >= holdUntil || !folk.calm()) return false;
        Player p = folk.companion();
        if (p == null) return true;
        double r = MobLifeConfig.folkHomeRange();
        // its friend goes on: so does it
        return p.distanceToSqr(self) < r * r && (shown != null && shown.endsWith("glad") || p.getKnownMovement().horizontalDistanceSqr() < 0.01);
    }

    /** It is at something of its own ({@code antic/}) for {@code ticks}: no mood of its begins meanwhile, and whoever is here has been noticed. */
    public void occupy(int ticks) {
        busyUntil = Math.max(busyUntil, self.tickCount + ticks);
        near = true;
    }

    private boolean free() {
        return self.isAlive() && !self.isNoAi() && stood >= STILL && self.tickCount >= busyUntil && !self.isLeashed() && !self.isPassenger() && self.onGround() && folk.calm();
    }

    /** Once a tick, on the server. */
    public void tick(ServerLevel level) {
        double dx = self.getX() - self.xo, dz = self.getZ() - self.zo;
        stood = dx * dx + dz * dz > 1.0E-4 ? 0 : stood + 1;
        if (answerAt > 0 && self.tickCount >= answerAt) {
            answerAt = 0;
            if (folk.calm()) greeting();
        }
        if (facing != null) {
            if (!holding() || !facing.isAlive()) facing = null;
            else face(facing);
        }
        if ((self.tickCount + self.getId()) % LOOK != 0 || !MobLifeConfig.enabled()) return;
        boolean home = home(level);
        if (self.tickCount >= dreadAt && io.github.rowena151.endoverhaul.alive.antic.Pastimes.at(self) != null && Minds.terrorOver(self) != null) {
            io.github.rowena151.endoverhaul.alive.antic.Pastimes.leave(self); // a dragon comes before its own business
            busyUntil = 0;
        }
        if (!free()) return;
        if (home && glad()) return;
        if (folk.waiting() != null) return;
        Player p = level.getNearestPlayer(self.getX(), self.getY(), self.getZ(), Math.max(MobLifeConfig.folkSeenRange(), GONE * MobLifeConfig.folkNoticeRange()), q -> !q.isSpectator());
        if (p == null) {
            near = false;
            return;
        }
        if (dread() || notice(p)) return;
        int every = MobLifeConfig.greetInterval();
        if (self.tickCount >= greetAt && every > 0 && self.getRandom().nextInt(Math.max(1, every / LOOK)) == 0) greet(level);
    }

    private void face(LivingEntity other) {
        self.getLookControl().setLookAt(other, 20F, 30F);
        if (!turns) return;
        float yaw = (float) (Mth.atan2(other.getZ() - self.getZ(), other.getX() - self.getX()) * Mth.RAD_TO_DEG) - 90F;
        self.setYRot(Mth.approachDegrees(self.getYRot(), yaw, 8F));
        self.yBodyRot = self.getYRot();
    }

    private void face(LivingEntity other, boolean turn) {
        facing = other;
        turns = turn;
    }

    private void show(String mood) {
        shown = mood;
        busyUntil = self.tickCount + BUSY;
        holdUntil = self.tickCount + HOLD;
        self.getNavigation().stop();
        ((SafeGeoEntity) self).triggerAnim(Anims.MOOD, mood);
    }

    /** A stranger has walked up, not sneaking. It starts once, not over and over while they stay. */
    private boolean notice(Player p) {
        double r = MobLifeConfig.folkNoticeRange(), far = p.distanceToSqr(self);
        boolean came = far < r * r && !p.isShiftKeyDown() && !folk.knows(p) && (near || self.hasLineOfSight(p));
        boolean starts = came && !near && self.tickCount >= perkAt;
        near = came || near && far < GONE * GONE * r * r;
        if (!starts) return false;
        perkAt = self.tickCount + MobLifeConfig.folkStartCooldown();
        show(folk.isUnbound() ? "free_perk" : "perk");
        face(p, folk.isUnbound());
        return true;
    }

    /** A dragon over it: in irons it ducks; free, it looks. */
    private boolean dread() {
        if (self.tickCount < dreadAt || Minds.terrorOver(self) == null) return false;
        dreadAt = self.tickCount + MobLifeConfig.dreadCooldown();
        show(folk.isUnbound() ? "free_look_up" : "cringe");
        facing = null;
        if (!folk.isUnbound()) self.playSound(folk.cringeSound(), 0.8F, self.getVoicePitch());
        return true;
    }

    private void greeting() {
        show(folk.isUnbound() ? "free_greet" : "greet");
        greetAt = self.tickCount + MobLifeConfig.greetCooldown();
    }

    /** It shows {@code mood} (perk, look_up or greet) to {@code to}, if it is free to. Returns whether it does. */
    boolean show(String mood, LivingEntity to) {
        if (!free() || folk.waiting() != null || !folk.isUnbound() && mood.equals("look_up")) return false;
        show(folk.isUnbound() ? "free_" + mood : mood);
        face(to, true);
        return true;
    }

    /** A moment of its own that {@link #MOODS} doesn't list, {@code at} whom or null, if it is free to. Its model's controller must know the clip. Returns whether it does. */
    public boolean act(String clip, @Nullable LivingEntity at) {
        if (!free() || folk.waiting() != null) return false;
        show(clip);
        facing = null;
        if (at != null) face(at, true);
        return true;
    }

    /** It greets the nearest of the dragons' people it can see, and is answered. Returns whether there was one. Public for tests and films. */
    public boolean greet(ServerLevel level) {
        if (!free() || folk.waiting() != null) return false;
        double r = MobLifeConfig.folkGreetRange();
        List<Mob> all = r <= 0 ? List.of() : level.getEntitiesOfClass(Mob.class, self.getBoundingBox().inflate(r, 2, r),
                m -> m != self && m instanceof Folk f && f.company().free() && f.waiting() == null && self.hasLineOfSight(m));
        if (all.isEmpty()) return false;
        Mob other = all.get(0);
        for (Mob m : all) if (m.distanceToSqr(self) < other.distanceToSqr(self)) other = m;
        greeting(); // the clip brings its sound (client/ClipSounds)
        face(other, true);
        FolkCompany c = ((Folk) other).company();
        c.face(self, true);
        c.answerAt = other.tickCount + ANSWER;
        c.busyUntil = other.tickCount + BUSY;
        c.holdUntil = other.tickCount + HOLD + ANSWER;
        other.getNavigation().stop();
        return true;
    }

    /** Keeps count of how long its friend has been gone. Returns whether they are back beside it, after long enough to be missed. */
    private boolean home(ServerLevel level) {
        long now = level.getGameTime();
        Player p = folk.companion();
        double away = MobLifeConfig.folkAwayRange();
        if (p == null || p.level() != level || p.distanceToSqr(self) > away * away) return false;
        if (seen >= 0 && MobLifeConfig.folkMissTicks() > 0 && now - seen > MobLifeConfig.folkMissTicks()) missed = true;
        seen = now;
        double r = MobLifeConfig.folkHomeRange();
        return missed && p.distanceToSqr(self) < r * r;
    }

    private boolean glad() {
        missed = false;
        show(folk.waiting() == null ? "glad" : folk.waiting() + "_glad");
        face(folk.companion(), folk.waiting() == null);
        return true;
    }

    /** As if its friend had been away long enough to be missed. For tests and films. */
    public void miss() {
        missed = true;
    }

    public void save(CompoundTag tag) {
        tag.putLong("FriendSeen", seen);
    }

    public void load(CompoundTag tag) {
        seen = tag.contains("FriendSeen") ? tag.getLong("FriendSeen") : -1;
    }
}
