package io.github.rowena151.endoverhaul.alive;

import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.config.MobLifeConfig;
import io.github.rowena151.endoverhaul.mixin.SlimeMoveControlAccessor;
import io.github.rowena151.endoverhaul.pond.TearCube;
import io.github.rowena151.endoverhaul.pond.TearCubeSeekGoal;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * What a Tear Cube does when it hunts nobody (server only, never saved). It turns to a noise and hops over to see what
 * made it; left in peace it runs out into a puddle and sleeps, and then sees nobody until somebody comes near without
 * sneaking; under a dragon it lies flat till that has gone. Cubes that can be one join ({@link TearCubeSeekGoal}); those
 * that can't, being too big together or freshly parted, keep company instead: they lean on each other, small ones
 * leap by turns, and one half the size of another or less climbs on its back and rides about on it.
 */
public final class CubeCompany extends Goal {
    private enum Doing { LISTEN, SLEEP, HIDE, MEET, RIDE }

    private static final int LOOK_EVERY = 10, FLATTEN = 26, CLIMB_TICKS = 30;

    private final TearCube cube;
    @Nullable private Doing now;
    /** Ticks into it, and how long it lasts at most. */
    private int t, most;
    @Nullable private Vec3 sound;
    private int soundFrom, soundReady;
    @Nullable private Entity dread;
    private int dreadReady;
    private int peace;
    private boolean sleepy;
    /** Whom it keeps company with, whether it was the one to ask, how long they have been together, and what they do. */
    @Nullable private TearCube friend;
    private boolean asked;
    private int met, companyReady;
    private Way way = Way.GREET;
    /** When it sprang to climb up; 0: it hasn't. */
    private int sprang;

    /** What two of them do together. */
    public enum Way { GREET, PLAY, CLIMB, PRESS }

    public CubeCompany(TearCube cube) {
        this.cube = cube;
        companyReady = 100 + cube.getRandom().nextInt(300);
        setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP, Flag.LOOK));
    }

    // ---- asked from outside ----

    public boolean asleep() {
        return now == Doing.SLEEP;
    }

    public boolean hiding() {
        return now == Doing.HIDE;
    }

    /** Face to face with another. */
    public boolean meeting() {
        return now == Doing.MEET && met > 0;
    }

    /** At any of it: it neither joins another nor goes off to drink. */
    public boolean busy() {
        return now != null || friend != null;
    }

    /** Hears something at {@code at}, and will turn to it in a moment. Returns whether it minds. */
    public boolean hear(Vec3 at) {
        if (cube.tickCount < soundReady || !free()) return false;
        sound = at;
        soundFrom = cube.tickCount + (int) (Math.sqrt(cube.distanceToSqr(at)) * 0.5) + cube.getRandom().nextInt(6);
        soundReady = cube.tickCount + MobLifeConfig.noticeCooldown();
        peace = 0;
        return true;
    }

    /** As if it had been left in peace long enough to sleep, and wanted to. For tests and films. */
    public void settle() {
        peace = Math.max(peace, MobLifeConfig.dozeAfter());
        sleepy = true;
    }

    /** Sets it off to keep company with {@code other} in {@code way}. Returns whether both were free to. */
    public boolean meet(TearCube other, Way way) {
        CubeCompany o = other.company();
        if (other == cube || o == null || busy() || o.busy() || !free() || !o.free() || way == Way.CLIMB && !climbs(other)) return false;
        turnTo(other, true, way);
        o.turnTo(cube, false, way);
        return true;
    }

    private void turnTo(TearCube other, boolean first, Way how) {
        friend = other;
        asked = first;
        way = how;
        met = 0;
    }

    /** Whether it is small enough beside {@code other} to ride on it. */
    private boolean climbs(TearCube other) {
        return MobLifeConfig.cubeRideTicks() > 0 && cube.getSize() * 2 <= other.getSize() && !other.isVehicle();
    }

    // ---- taking stock ----

    /** Free for any of it: hunting nobody, unhurt, on its own feet, and no dungeon's cube. */
    private boolean free() {
        return MobLifeConfig.enabled() && cube.isAlive() && !cube.isNoAi() && cube.getTarget() == null && cube.hurtTime == 0 && !cube.isSlamming() && !cube.isLeashed()
                && !cube.isPassenger() && !cube.isVehicle() && !cube.ofDungeon();
    }

    /** Once a server tick, whatever it is doing. */
    public void sense() {
        if ((cube.tickCount + cube.getId()) % LOOK_EVERY != 0) return;
        peace = cube.getTarget() != null || cube.hurtTime > 0 || intruder() != null || cube.isLeashed() ? 0 : peace + LOOK_EVERY;
        if (dread == null && now != Doing.HIDE && cube.tickCount >= dreadReady && free()) dread = Minds.terrorOver(cube);
    }

    /** A player near enough, and loud enough, to wake it: sneaking, only right beside it. */
    @Nullable
    private Player intruder() {
        int r = MobLifeConfig.wakeRange();
        if (r <= 0) return null;
        for (Player p : cube.level().players())
            if (!p.isSpectator() && p.distanceToSqr(cube) < Mth.square((p.isDiscrete() ? Math.min(r, 1.5) : r) + cube.getBbWidth() / 2)) return p;
        return null;
    }

    private boolean chance(int every) {
        return every > 0 && cube.getRandom().nextInt(reducedTickDelay(every)) == 0;
    }

    private Doing next() {
        if (cube.getVehicle() instanceof TearCube) return Doing.RIDE; // saved and loaded on its back, or just up
        if (!free()) return null;
        if (!cube.onGround()) return null;
        if (dread != null) {
            if (Minds.over(cube, dread, MobLifeConfig.dreadRange())) return Doing.HIDE;
            dread = null;
        }
        if (sound != null && cube.tickCount >= soundFrom) return Doing.LISTEN;
        if (friend != null) return Doing.MEET;
        if (cube.tickCount >= companyReady && chance(MobLifeConfig.greetInterval() / 2) && company()) return Doing.MEET;
        int after = MobLifeConfig.dozeAfter();
        if (after > 0 && peace >= after && (sleepy || chance(MobLifeConfig.dozeInterval()))) return Doing.SLEEP;
        return null;
    }

    /** Finds one near it to keep company with. */
    private boolean company() {
        int r = MobLifeConfig.cubeCompanyRange();
        for (TearCube c : cube.level().getEntitiesOfClass(TearCube.class, cube.getBoundingBox().inflate(r, 3, r), c -> c != cube && !cube.canJoin(c))) {
            CubeCompany o = c.company();
            if (o == null || c.tickCount < o.companyReady || !cube.hasLineOfSight(c) || !TearCubeSeekGoal.footing(cube.level(), cube.position(), c.position())) continue;
            boolean small = cube.getSize() <= 2 && c.getSize() <= 2, even = cube.getSize() == c.getSize() && cube.getRandom().nextInt(5) < 2;
            if (climbs(c) ? meet(c, Way.CLIMB) : o.climbs(cube) ? o.meet(cube, Way.CLIMB) : meet(c, even ? Way.PRESS : small ? Way.PLAY : Way.GREET)) return true;
        }
        return false;
    }

    // ---- the goal ----

    @Override
    public boolean canUse() {
        now = next();
        return now != null;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        t = 0;
        switch (now) {
            case LISTEN -> {
                most = MobLifeConfig.noticeTicks() * 2 + 60;
                alert();
            }
            case SLEEP -> {
                sleepy = false;
                most = MobLifeConfig.dozeTicks() / 3 + cube.getRandom().nextInt(MobLifeConfig.dozeTicks() * 2 / 3 + 1);
                cube.setPose(Mind.DOZING);
                cube.playSound(ModSounds.TEAR_CUBE_SQUISH.get(), 0.4F, 0.6F);
            }
            case HIDE -> {
                most = MobLifeConfig.dreadTicks();
                cube.setPose(Mind.ALERT);
                show("look_up");
            }
            case MEET -> {
                most = MobLifeConfig.greetWait();
                sprang = 0;
            }
            case RIDE -> most = MobLifeConfig.cubeRideTicks() / 2 + cube.getRandom().nextInt(MobLifeConfig.cubeRideTicks() / 2 + 1);
        }
    }

    @Override
    public boolean canContinueToUse() {
        if (now == null) return false;
        if (now == Doing.RIDE) return cube.getVehicle() instanceof TearCube v && v.isAlive() && v.getTarget() == null && cube.getTarget() == null && cube.hurtTime == 0 && (t < most || !clear(v));
        if (!free()) return false;
        return switch (now) {
            case LISTEN -> t < most && dread == null;
            case SLEEP -> t < most && peace > 0 && dread == null;
            case HIDE -> t < most && dread != null && Minds.over(cube, dread, MobLifeConfig.dreadRange() + 8.0);
            case MEET -> friend != null && friend.isAlive() && friend.company().friend == cube && friend.company().free() && (met > 0 || t < most) && dread == null;
            case RIDE -> false;
        };
    }

    @Override
    public void tick() {
        t++;
        switch (now) {
            case LISTEN -> listen();
            case HIDE -> {
                if (t == FLATTEN) {
                    cube.setPose(Mind.DOZING);
                    cube.playSound(ModSounds.TEAR_CUBE_SQUISH.get(), 0.4F, 0.6F);
                }
            }
            case MEET -> meet();
            case RIDE -> {
                if (t % 140 == 60) show(t % 280 == 60 ? "perk" : "greet"); // it looks about from up there
            }
            default -> {}
        }
    }

    @Override
    public void stop() {
        Doing was = now;
        now = null;
        boolean flat = cube.getPose() == Mind.DOZING;
        if (cube.getPose() == Mind.DOZING || cube.getPose() == Mind.ALERT) cube.setPose(Pose.STANDING);
        if (was == null) return;
        switch (was) {
            case LISTEN -> sound = null;
            case SLEEP -> {
                if (t < most && cube.isAlive()) { // woken: up at once, and it turns to whoever it was
                    show("perk");
                    Player p = intruder();
                    if (p != null && sound == null) {
                        sound = p.position();
                        soundFrom = cube.tickCount;
                    }
                } else show("wake");
                peace = 0;
            }
            case HIDE -> {
                dread = null;
                dreadReady = cube.tickCount + MobLifeConfig.dreadCooldown();
                peace = 0;
                if (flat && cube.isAlive()) show("wake");
            }
            case MEET -> part();
            case RIDE -> {
                if (cube.getVehicle() instanceof TearCube v) hopOff(v);
                rest();
            }
        }
    }

    // ---- listening ----

    private void alert() {
        cube.setPose(Mind.ALERT);
        show("perk");
    }

    /** Stares at where the noise came from, then hops over to see, where there is ground all the way. */
    private void listen() {
        if (sound == null) {
            now = null;
            return;
        }
        int stare = MobLifeConfig.noticeTicks();
        if (t < stare) face(sound, 20);
        else {
            if (t == stare) {
                cube.setPose(Pose.STANDING);
                if (!TearCubeSeekGoal.footing(cube.level(), cube.position(), sound)) t = most;
            }
            Vec3 to = sound.subtract(cube.position());
            if (to.horizontalDistance() < 1.5 + cube.getBbWidth() / 2) t = most;
            else hop(sound);
        }
    }

    // ---- company ----

    private double gap(TearCube o) {
        return o.position().subtract(cube.position()).horizontalDistance() - (cube.getBbWidth() + o.getBbWidth()) / 2;
    }

    private void meet() {
        TearCube o = friend;
        if (o == null) return;
        if (met == 0) { // the one that asked comes over; the other turns to it and waits
            if (gap(o) > 1.0) { // about a hop: any closer and it can land against the other and shove it off until greetWait runs out
                if (asked) hop(o.position());
                else face(o.position(), 15);
                return;
            }
            if (!cube.onGround() || !o.onGround()) return;
        }
        face(o.position(), 15);
        met++;
        switch (way) {
            case GREET -> {
                if (met == (asked ? 10 : 36)) say("greet");
                if (met > 72) part();
            }
            case PLAY -> { // by turns, and the last time both at once
                if (met == (asked ? 10 : 54) || met == (asked ? 98 : 142) || met == 190) say("play");
                if (met > 236) part();
            }
            case CLIMB -> climb(o);
            case PRESS -> press(o);
        }
    }

    /** Face against face, and they stick; it takes a pull from both to get them apart. */
    private void press(TearCube o) {
        Vec3 way = o.position().subtract(cube.position()).multiply(1, 0, 1);
        way = way.lengthSqr() < 1.0E-4 ? Vec3.ZERO : way.normalize();
        if (met < 16) { // they creep up to each other
            if (gap(o) > 0.12) cube.setDeltaMovement(way.x * 0.05, cube.getDeltaMovement().y, way.z * 0.05);
            return;
        }
        if (met == 16) {
            io.github.rowena151.endoverhaul.alive.antic.Antics.play(cube, "press_play", 80);
            cube.playSound(ModSounds.TEAR_CUBE_SQUISH.get(), 0.5F, 0.9F);
        }
        if (met == 66 && TearCubeSeekGoal.footing(cube.level(), cube.position(), cube.position().subtract(way.scale(1.5)))) {
            cube.setDeltaMovement(way.x * -0.16, cube.getDeltaMovement().y, way.z * -0.16);
            cube.playSound(ModSounds.TEAR_CUBE_SQUISH.get(), 0.7F, 1.5F);
        }
        if (met > 100) part();
    }

    private void climb(TearCube o) {
        if (!asked) {
            if (met == 60 + CLIMB_TICKS) part(); // it never came up
            return;
        }
        if (met == 8) say("greet");
        if (sprang == 0) {
            if (met < 36 || !cube.onGround()) return;
            Vec3 to = o.position().subtract(cube.position());
            double up = Math.sqrt(2 * cube.getGravity() * (o.getBbHeight() + 0.7)) + 0.05, air = up / cube.getGravity() * 1.4;
            cube.setDeltaMovement(to.x / air * 1.3, up, to.z / air * 1.3);
            cube.hasImpulse = true;
            cube.playSound(ModSounds.TEAR_CUBE_JUMP.get(), 0.5F, 1.4F);
            sprang = met;
        } else if (cube.getDeltaMovement().y < 0 && cube.getY() < o.getY() + o.getBbHeight() + 0.35 && cube.getY() > o.getY() + o.getBbHeight() * 0.5 && gap(o) < 0.1) {
            part();
            if (cube.startRiding(o)) cube.playSound(ModSounds.TEAR_CUBE_SQUISH.get(), 0.5F, 1.3F);
        } else if (met > sprang + CLIMB_TICKS) part();
    }

    /** The end of it, for both. */
    private void part() {
        TearCube o = friend;
        friend = null;
        if (o == null) return;
        rest();
        CubeCompany other = o.company();
        if (other != null && other.friend == cube) other.part();
    }

    private void rest() {
        companyReady = cube.tickCount + MobLifeConfig.greetCooldown() / 2 + cube.getRandom().nextInt(MobLifeConfig.greetCooldown() + 1);
    }

    /** Whether there is ground beside {@code v} to hop down to, the way it would go. */
    private boolean clear(TearCube v) {
        return v.onGround() && TearCubeSeekGoal.footing(cube.level(), v.position(), v.position().add(off(v, 1)));
    }

    /** Beside it: on its right (1) or its left (-1). */
    private static Vec3 off(TearCube v, int side) {
        return Vec3.directionFromRotation(0, v.getYRot() + 90 * side).scale(v.getBbWidth() / 2 + 1.5);
    }

    private void hopOff(TearCube v) {
        Vec3 to = Vec3.ZERO; // no ground on either side: only up, and down onto it again
        for (int side = -1; side <= 1; side += 2) if (TearCubeSeekGoal.footing(cube.level(), v.position(), v.position().add(off(v, side)))) to = off(v, side);
        cube.stopRiding();
        cube.setDeltaMovement(to.x * 0.09, 0.32, to.z * 0.09);
        cube.hasImpulse = true;
        cube.playSound(ModSounds.TEAR_CUBE_JUMP.get(), 0.5F, 1.4F);
    }

    // ---- body ----

    private void face(Vec3 at, float turn) {
        if (!(cube.getMoveControl() instanceof SlimeMoveControlAccessor c)) return;
        float yaw = (float) (Mth.atan2(at.z - cube.getZ(), at.x - cube.getX()) * Mth.RAD_TO_DEG) - 90;
        c.endoverhaul$setDirection(Mth.approachDegrees(cube.getYRot(), yaw, turn), true);
    }

    private void hop(Vec3 at) {
        face(at, 40);
        cube.getMoveControl().setWantedPosition(at.x, at.y, at.z, 1);
    }

    private void say(String clip) {
        show(clip);
        cube.playSound(ModSounds.TEAR_CUBE_SQUISH.get(), 0.5F, 1.2F);
    }

    private void show(String clip) {
        cube.triggerAnim(Anims.MOOD, clip);
    }

    /** What it is about, for tests and the film log. */
    public String about() {
        return now + " " + t + "/" + most + ", with " + (friend != null) + " " + way + " " + met + ", peace " + peace + ", free " + free() + ", grounded " + cube.onGround()
                + ", dread " + (dread != null) + ", sound " + (sound != null) + ", riding " + cube.isPassenger();
    }
}
