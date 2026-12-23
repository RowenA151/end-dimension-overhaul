package io.github.rowena151.endoverhaul.skylife;

import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.combat.AttackTurns;
import io.github.rowena151.endoverhaul.combat.Effort;
import io.github.rowena151.endoverhaul.combat.FightBack;
import io.github.rowena151.endoverhaul.config.FightBackConfig;
import io.github.rowena151.endoverhaul.fray.Strays;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A school of Skylances after somebody struck one of them (2026-12-23). They wheel round the culprit, and one after the
 * other leaves the ring, hangs still with its sail up and its bill on them, and comes: straight, so a step aside is enough,
 * and whoever stood before a wall has it stuck there by the bill. Each comes once; then they scatter. A blow on one that
 * hangs there puts it off. Server only, moved by {@link School#tick}; each fish does its own part in {@link #drive}.
 */
final class Lances {
    /** What a fish is at (synced, for its pose): swimming, poised, on its way, stuck by its bill. */
    static final byte NONE = 0, POISED = 1, THRUSTS = 2, STUCK = 3;
    /** Blocks from its middle to the tip of its bill, and ticks it flies on after it hit. */
    private static final double BILL = 0.95;
    private static final int THROUGH = 5;

    private final School school;
    final LivingEntity foe;
    private final long until;
    /** Those that have had their go. */
    private final Set<Skyfish> spent = new HashSet<>();

    Lances(School school, LivingEntity foe, long now) {
        this.school = school;
        this.foe = foe;
        until = now + FightBackConfig.skylanceAngerTicks();
    }

    /** Would the school of {@code struck} turn on {@code by}? */
    static boolean dare(School school, Skyfish struck, LivingEntity by) {
        return struck.species() == Skyfish.Species.SKYLANCE && !by.getType().is(Skyfish.FLEE) && struck.distanceTo(by) <= FightBackConfig.skylanceRange() && home(school, by)
                && school.members().stream().filter(f -> f.isAlive() && FightBack.may(f, by)).count() >= FightBackConfig.skylanceFewest();
    }

    /** They don't follow anyone out of their own sky. */
    private static boolean home(School school, LivingEntity by) {
        return school.home().out(by.position()) <= 1.5;
    }

    /** {@code f} was struck again, by {@code by}: poised, it loses its aim. They go on if it was the same one. */
    boolean struck(Skyfish f, LivingEntity by) {
        if (f.lance() == POISED) done(f);
        return by == foe;
    }

    /** One tick; false once it is over. */
    boolean tick(long now) {
        List<Skyfish> all = school.members();
        if (now > until || !FightBackConfig.enabled() || !foe.isAlive() || foe.isRemoved() || !home(school, foe)) return false;
        boolean left = false, busy = false;
        Skyfish next = null;
        double best = FightBackConfig.skylanceReach() * FightBackConfig.skylanceReach();
        for (Skyfish f : all) {
            if (!f.isAlive()) continue;
            if (f.lance() != NONE) busy = true;
            else if (!spent.contains(f) && FightBack.may(f, foe)) {
                left = true;
                double d = f.distanceToSqr(foe);
                if (d < best && d > 4 * 4 && !io.github.rowena151.endoverhaul.anim.Floored.carried(f) && f.hasLineOfSight(foe)) {
                    best = d;
                    next = f;
                }
            }
        }
        if (next != null && AttackTurns.claim(next, foe, FightBackConfig.skylancePoise() + (int) Math.ceil(Math.sqrt(best) / FightBackConfig.skylanceSpeed()))) {
            next.setLance(POISED);
            next.aim = foe.getBoundingBox().getCenter();
            next.playSound(ModSounds.SKYLANCE_POISE.get(), 1.2F, next.getVoicePitch());
        }
        return left || busy;
    }

    /** Over, whatever they were at. */
    void end() {
        for (Skyfish f : school.members()) if (f.lance() != NONE) done(f);
    }

    private void done(Skyfish f) {
        spent.add(f);
        f.setLance(NONE);
        AttackTurns.release(f, foe);
    }

    /** One tick of {@code f}: sets its speed and its heading. */
    void drive(ServerLevel level, Skyfish f) {
        Vec3 mid = f.getBoundingBox().getCenter();
        int t = f.lanceTicks();
        switch (f.lance()) {
            case POISED -> {
                if (!FightBack.may(f, foe) || f.distanceTo(foe) > FightBackConfig.skylanceReach() + 4) {
                    done(f);
                    return;
                }
                if (t < FightBackConfig.skylancePoise() - FightBackConfig.skylanceLock()) f.aim = foe.getBoundingBox().getCenter();
                Vec3 way = f.aim.subtract(mid).normalize();
                f.point(way, 25);
                f.setDeltaMovement(f.getDeltaMovement().scale(0.6).subtract(way.scale(0.012))); // drawing back
                Effort.gather(level, f.getRandom(), mid.add(way.scale(BILL)), 1.2, t % 2);
                if (t < FightBackConfig.skylancePoise()) return;
                f.aim = way; // from here on it is the way it goes
                f.setLance(THRUSTS);
                f.playSound(ModSounds.SKYLANCE_THRUST.get(), 1.2F, f.getVoicePitch());
                f.setDeltaMovement(way.scale(FightBackConfig.skylanceSpeed()));
            }
            case THRUSTS -> thrust(level, f, mid, t);
            case STUCK -> {
                f.setDeltaMovement(Vec3.ZERO);
                if (t >= FightBackConfig.skylanceStuckTicks()) {
                    f.setDeltaMovement(f.aim.scale(-0.35));
                    done(f);
                }
            }
            default -> wheel(level, f);
        }
    }

    private void thrust(ServerLevel level, Skyfish f, Vec3 mid, int t) {
        double speed = FightBackConfig.skylanceSpeed();
        if (t > 1 && (f.horizontalCollision || f.verticalCollision)) {
            BlockPos at = BlockPos.containing(mid.add(f.aim.scale(BILL)));
            BlockState in = level.getBlockState(at);
            if (in.getCollisionShape(level, at).isEmpty()) { // a glancing blow
                done(f);
                return;
            }
            Vec3 p = mid.add(f.aim.scale(0.6));
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, in), p.x, p.y, p.z, 14, 0.12, 0.12, 0.12, 0.1);
            f.playSound(ModSounds.SKYLANCE_STICK.get(), 1.2F, f.getVoicePitch());
            f.setDeltaMovement(Vec3.ZERO);
            f.setLance(STUCK);
            return;
        }
        Vec3 step = f.aim.scale(speed);
        f.setDeltaMovement(step);
        f.point(f.aim, 90);
        if (!spent.contains(f)) {
            LivingEntity met = FightBack.may(f, foe) && f.getBoundingBox().inflate(0.15).expandTowards(step).intersects(foe.getBoundingBox()) && f.hasLineOfSight(foe) ? foe
                    : Strays.touched(f, foe, f.getBoundingBox().inflate(0.15), step, false);
            if (met != null) {
                spent.add(f);
                f.lanceAt(Math.max(t, (int) (FightBackConfig.skylanceReach() / speed) - THROUGH));
                if (!met.hurt(f.damageSources().mobAttack(f), (float) FightBackConfig.skylanceDamage()) && met.isBlocking()) { // off a shield
                    f.triggerAnim(Anims.ACTION, "hurt");
                    f.setDeltaMovement(f.aim.scale(-0.4).add(0, 0.2, 0));
                    done(f);
                }
            }
        }
        if (f.lance() == THRUSTS && f.lanceTicks() > FightBackConfig.skylanceReach() / speed) done(f);
    }

    /** Round them in a ring, a little above; those that have had their go farther out. */
    private void wheel(ServerLevel level, Skyfish f) {
        double a = level.getGameTime() * 0.045 + f.getId() * 2.399963, out = FightBackConfig.skylanceCircle() * (spent.contains(f) ? 1.6 : 1);
        Vec3 at = foe.position().add(Math.cos(a) * out, 2.5 + Math.sin(a * 2 + f.getId()) * 1.2, Math.sin(a) * out), to = at.subtract(f.position());
        Vec3 want = to.scale(0.14);
        if (want.length() > 0.6) want = want.normalize().scale(0.6);
        if (f.horizontalCollision) want = want.add(0, 0.2, 0);
        f.setDeltaMovement(f.getDeltaMovement().lerp(want, 0.2));
        f.face(f.getDeltaMovement());
    }
}
