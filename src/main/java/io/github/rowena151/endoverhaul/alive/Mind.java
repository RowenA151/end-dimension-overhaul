package io.github.rowena151.endoverhaul.alive;

import io.github.rowena151.endoverhaul.config.MobLifeConfig;
import io.github.rowena151.endoverhaul.family.Family;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * What one creature is minding now: a sound, an alarm, a dragon overhead, a friend (server only, never saved). Filled by
 * {@link Minds} and {@link SenseGoal}, acted on by {@link Moods} and {@link Company}. Its mood goes to clients as the
 * entity's pose, which the mod's models use for nothing else: {@link #DOZING} and {@link #ALERT} (see LifeLayer).
 */
public final class Mind {
    public static final Pose DOZING = Pose.SITTING, ALERT = Pose.SNIFFING;
    private static final int LONG_AGO = -1_000_000;

    final PathfinderMob mob;
    final Nature nature;

    /** What it turns to, from when until when (its own ticks). */
    @Nullable Vec3 sound;
    int soundFrom, soundUntil = LONG_AGO;
    /** What it runs from, and when it starts: later the farther it stood from the first to bolt, so a herd goes in a wave. */
    @Nullable Vec3 danger;
    int boltAt, lastAlarm = LONG_AGO;
    /** The dragon passing over; null for none. */
    @Nullable Entity dread;
    int dreadReady = LONG_AGO;
    /** What burst out beside it, and until when it minds. */
    @Nullable Entity burst;
    int burstUntil;
    /** Who it is greeting, and until when it waits for them. */
    @Nullable PathfinderMob friend;
    int greetUntil, greetReady;
    /** The chase it is in. */
    @Nullable Company.Chase chase;
    int curiousReady, answerAt = LONG_AGO, alertUntil = LONG_AGO;
    /** Ticks since anything disturbed it. */
    int peace;
    /** Game time until which a hunter has had enough. */
    long satedUntil;
    /** Others of its herd near it, as of its last look round. */
    List<PathfinderMob> herd = List.of();

    Mind(PathfinderMob mob, Nature nature) {
        this.mob = mob;
        this.nature = nature;
        greetReady = mob.getRandom().nextInt(Math.max(1, MobLifeConfig.greetCooldown() / 4));
    }

    public Nature nature() {
        return nature;
    }

    int now() {
        return mob.tickCount;
    }

    public boolean dozing() {
        return mob.getPose() == DOZING;
    }

    /** Free for company: nothing to flee, fight, court or carry, and its own business done. */
    public boolean free() {
        return free0() && !tempted(mob);
    }

    /** The same, whatever a player holds out to it. */
    private boolean free0() {
        return mob.isAlive() && burst == null && danger == null && dread == null && mob.getTarget() == null && !mob.isLeashed() && !mob.isPassenger() && !mob.isVehicle()
                && !mob.isInFluidType() && !(mob instanceof net.minecraft.world.entity.animal.Animal a && a.isInLove()) && mob.hurtTime == 0
                && !(Family.of(mob) instanceof Family f && f.busy())
                && nature.free().test(mob);
    }

    /** {@link #free}, awake, and with nobody: neither greeting, playing, listening nor lying down. */
    public boolean idle() {
        return friend == null && chase == null && sound == null && !bedward && !dozing() && free0();
    }

    /** Whether a player near enough to tempt it holds something it eats: food comes before company. */
    public static boolean tempted(PathfinderMob mob) {
        return mob instanceof net.minecraft.world.entity.animal.Animal a && mob.level().getNearestPlayer(mob.getX(), mob.getY(), mob.getZ(), 10,
                e -> e instanceof net.minecraft.world.entity.player.Player p && !p.isSpectator() && p.isHolding(s -> a.isFood(s) || a instanceof io.github.rowena151.endoverhaul.prey.Scutter && io.github.rowena151.endoverhaul.prey.Scutter.nibbles(s))) != null;
    }

    /** What it is about, for the film log. */
    public String about() {
        return "free " + free() + ", friend " + (friend != null) + ", chase " + (chase != null) + ", asleep " + dozing() + ", hears " + (sound != null)
                + ", dread " + (dread != null) + ", danger " + (danger != null) + ", target " + (mob.getTarget() != null) + ", grounded " + mob.onGround() + ", pose " + mob.getPose();
    }

    /** How far its head reaches past its hit box. */
    double ahead() {
        return nature.ahead() * mob.getScale() * mob.getAgeScale();
    }

    /** Plays the mood clip {@code clip}, where its model has one ({@code Anims.moods}). */
    void show(String clip) {
        if (mob instanceof software.bernie.geckolib.animatable.GeoEntity g) g.triggerAnim(io.github.rowena151.endoverhaul.anim.Anims.MOOD, clip);
    }

    void unshow(String clip) {
        if (mob instanceof software.bernie.geckolib.animatable.GeoEntity g) g.stopTriggeredAnim(io.github.rowena151.endoverhaul.anim.Anims.MOOD, clip);
    }

    /** Head up for {@code ticks}. */
    void perk(int ticks) {
        if (alertUntil < now()) show("perk");
        alert(ticks);
    }

    /** The same without the clip, for one that is off at a run, or busy with another. */
    void alert(int ticks) {
        alertUntil = Math.max(alertUntil, now() + ticks);
        if (mob.getPose() != ALERT) mob.setPose(ALERT);
    }

    /** Hears something at {@code at}: it will turn to it in a moment, a little later the farther off it is. Returns whether it minds. */
    public boolean hear(Vec3 at) {
        if (soundUntil + MobLifeConfig.noticeCooldown() > now() || danger != null) return false;
        sound = at;
        soundFrom = now() + (int) (Math.sqrt(mob.distanceToSqr(at)) * 0.5) + mob.getRandom().nextInt(6);
        soundUntil = soundFrom + MobLifeConfig.noticeTicks() * 2 / 3 + mob.getRandom().nextInt(MobLifeConfig.noticeTicks() * 2 / 3 + 1);
        peace = 0;
        return true;
    }

    /** Something great has burst out right beside it. */
    void startle(Entity by) {
        burst = by;
        burstUntil = now() + MobLifeConfig.duckTicks() + 60;
        friend = null;
        peace = 0;
    }

    /** Told to run from {@code from} in {@code delay} ticks. Returns whether it will. */
    public boolean alarm(Vec3 from, int delay) {
        if (danger != null || lastAlarm + MobLifeConfig.alarmCooldown() > now()) return false;
        danger = from;
        boltAt = now() + delay;
        lastAlarm = now();
        peace = 0;
        return true;
    }

    /** Alarms the whole herd round this one, in a wave outward from it. */
    public void spread(Vec3 from) {
        for (PathfinderMob m : herdNow()) {
            Mind o = Minds.of(m);
            if (o != null) o.alarm(from, 3 + (int) (m.distanceTo(mob) * 1.5) + m.getRandom().nextInt(4));
        }
    }

    /** As if it had been left in peace long enough to sleep, and wanted to. For tests and films. */
    public void settle() {
        peace = Math.max(peace, MobLifeConfig.dozeAfter());
        sleepy = true;
    }

    /** The same, but where it is: it has picked its place, and goes to no fire or sleeper of its own kind. */
    void settleHere() {
        settle();
        here = true;
    }

    /** Whether a noise or somebody near would wake it now. */
    public boolean disturbed() {
        return sound != null && now() >= soundFrom || intruder() != null;
    }

    /** Where that is; null if nothing is. */
    @Nullable
    public Vec3 disturbance() {
        if (sound != null) return sound;
        Player p = intruder();
        return p == null ? null : p.position();
    }

    /** Whether {@link #settle} asked it to sleep; asking uses that up. */
    public boolean nodsOff() {
        boolean s = sleepy;
        sleepy = false;
        return s;
    }

    boolean sleepy;
    /** It wants to sleep right where it is ({@link #settleHere}). */
    boolean here;
    /** Asleep, or on its way to lie down. */
    boolean bedward;

    /** Sets it and {@code other} walking up to greet each other. Returns whether both were free to. */
    public boolean meet(PathfinderMob other) {
        Mind o = Minds.of(other);
        if (o == null || !Company.open(this) || !Company.open(o)) return false;
        friend = other;
        greetUntil = now() + MobLifeConfig.greetWait();
        o.friend = mob;
        o.greetUntil = o.now() + MobLifeConfig.greetWait();
        return true;
    }

    /** Starts a chase with {@code other}. Returns whether both were free to. */
    public boolean romp(PathfinderMob other) {
        Mind o = Minds.of(other);
        if (o == null || !Company.open(this) || !Company.open(o)) return false;
        chase = o.chase = new Company.Chase(mob, other);
        return true;
    }

    /** The others of its kind near it, herd or not. */
    List<PathfinderMob> kin() {
        int r = MobLifeConfig.herdRange();
        return r <= 0 ? List.of() : mob.level().getEntitiesOfClass(PathfinderMob.class, mob.getBoundingBox().inflate(r, r / 2.0, r),
                m -> m != mob && m.getType() == mob.getType() && m.isAlive());
    }

    /** Looks round for its herd now. */
    List<PathfinderMob> herdNow() {
        int r = MobLifeConfig.herdRange();
        if (!nature.has(Nature.Trait.HERD) || r <= 0 || kept(mob)) return herd = List.of();
        return herd = mob.level().getEntitiesOfClass(PathfinderMob.class, mob.getBoundingBox().inflate(r, r / 2.0, r),
                m -> m != mob && m.getType() == mob.getType() && m.isAlive() && !m.isNoAi() && !kept(m));
    }

    /** Tamed: it keeps with whoever tamed it, not with a herd. */
    private static boolean kept(PathfinderMob m) {
        return m instanceof net.minecraft.world.entity.TamableAnimal t && t.isTame();
    }

    /** The one its herd goes by: the grown one with the lowest id, itself included; null if it is alone. */
    @Nullable
    PathfinderMob leader() {
        PathfinderMob best = mob.isBaby() ? null : mob;
        boolean any = false;
        for (PathfinderMob m : herd) {
            if (!m.isAlive()) continue;
            any = true;
            if (!m.isBaby() && (best == null || m.getId() < best.getId())) best = m;
        }
        return any ? best : null;
    }

    /** A player near enough, and loud enough, to wake a sleeper: sneaking, only right beside it. */
    @Nullable
    Player intruder() {
        int r = MobLifeConfig.wakeRange();
        if (r <= 0) return null;
        return mob.level().getNearestPlayer(mob.getX(), mob.getY(), mob.getZ(), r,
                e -> !e.isSpectator() && (!e.isDiscrete() || e.distanceToSqr(mob) <= 1.5 * 1.5));
    }

    /** The owner of a tame one is no stranger to it. */
    boolean knows(Player p) {
        UUID owner = mob instanceof net.minecraft.world.entity.TamableAnimal t ? t.getOwnerUUID() : null;
        return p.getUUID().equals(owner);
    }
}
