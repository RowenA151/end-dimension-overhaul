package io.github.rowena151.endoverhaul.boneshoals;

import io.github.rowena151.endoverhaul.alive.Encounters;
import io.github.rowena151.endoverhaul.alive.antic.Antics;
import io.github.rowena151.endoverhaul.config.MobLifeConfig;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * What a bone does about a player that a bone should not: one eye comes out for somebody who stands by it for long, it walks off under a
 * stare, and it knocks back at a bow. {@code Antics} leaves a Knucklebone alone while it is shut, so it watches for these itself.
 * Clips: scripts/models/water_antics.py.
 */
public final class BoneTricks {
    public static final List<String> CLIPS = List.of("shut_peek", "shut_sidle", "shut_knock");
    private static final int[] TICKS = {64, 46, 44};
    private static final int LOOK = 4;

    private final Knucklebone crab;
    private final int[] ready = new int[3];
    @Nullable private Player who;
    private Vec3 stoodAt = Vec3.ZERO;
    private int now = -1, asked = -1, t, quietUntil, still, stared, bows, bowUntil;
    private boolean down;

    BoneTricks(Knucklebone crab) {
        this.crab = crab;
    }

    /** {@code clip} begins as soon as it is shut in, toward the nearest player. For tests and films. */
    public boolean ask(String clip) {
        asked = CLIPS.indexOf(clip);
        if (asked >= 0) crab.hide(100);
        return asked >= 0;
    }

    /** The clip it is at, or null. */
    @Nullable
    public String at() {
        return now < 0 ? null : CLIPS.get(now);
    }

    void tick() {
        if (!crab.shut() || crab.company().spying() || crab.getTarget() != null || crab.hurtTime > 0 || crab.isPassenger() || crab.isLeashed() || Encounters.busy(crab)) {
            now = -1; // whatever it was at, the clip stops by itself on what is no bone any more
            still = stared = 0;
            return;
        }
        if (now >= 0) {
            act();
            return;
        }
        if (crab.shutFor() < 16 || crab.tickCount % LOOK != 0 || !MobLifeConfig.enabled()) return;
        Player p = crab.level().getNearestPlayer(crab.getX(), crab.getY(), crab.getZ(), asked >= 0 ? 48 : 7, e -> e instanceof Player q && !q.isSpectator() && !q.isInvisible() && q.isAlive());
        if (p != who) still = stared = bows = 0;
        who = p;
        if (p == null) return;
        int next = asked >= 0 ? asked : read(p);
        asked = -1;
        if (next < 0) return;
        now = next;
        t = -1;
        crab.hide(TICKS[now] + 16); // it stays in till that is over
        Antics.play(crab, CLIPS.get(now), TICKS[now]);
    }

    /** Which of them {@code p} has earned, or -1. */
    private int read(Player p) {
        double far = p.distanceTo(crab);
        still = far < 3.8 && p.position().distanceToSqr(stoodAt) < 0.01 ? still + LOOK : 0;
        stoodAt = p.position();
        Vec3 to = crab.getBoundingBox().getCenter().subtract(p.getEyePosition());
        stared = to.normalize().dot(p.getViewVector(1)) > Math.cos(Math.atan2(0.6, to.length())) ? stared + LOOK : 0;
        boolean crouch = p.isShiftKeyDown();
        if (crouch && !down) {
            bows = crab.tickCount < bowUntil ? bows + 1 : 1;
            bowUntil = crab.tickCount + 40;
        }
        down = crouch;
        double rate = MobLifeConfig.anticRate();
        if (rate <= 0 || crab.tickCount < quietUntil) return -1;
        if (bows >= 2 && !crouch && ready(2)) return 2;
        if (still >= 100 && ready(0)) return 0;
        return stared >= 60 && far > 2 && ready(1) ? 1 : -1;
    }

    private boolean ready(int i) {
        return crab.tickCount >= ready[i];
    }

    private void act() {
        t++;
        if (who == null || t >= TICKS[now]) {
            double rate = Math.max(0.01, MobLifeConfig.anticRate());
            ready[now] = crab.tickCount + (int) (MobLifeConfig.anticCooldown() * (0.75 + crab.getRandom().nextDouble() / 2) / rate);
            quietUntil = crab.tickCount + (int) (MobLifeConfig.anticGap() / rate);
            still = stared = bows = 0;
            now = -1;
            return;
        }
        switch (now) {
            case 0 -> {
                if (t < 18) turn(6);
                if (t == 3) crab.playSound(ModSounds.KNUCKLEBONE_STEP.get(), 0.5F, 0.6F);
                if (t == 54) crab.playSound(ModSounds.KNUCKLEBONE_CLACK.get(), 0.5F, 0.8F);
            }
            case 1 -> {
                if (t >= 8 && t < 31) sidle();
                if (t == 34) crab.playSound(ModSounds.KNUCKLEBONE_CLACK.get(), 0.5F, 0.7F);
            }
            default -> {
                if (t == 15 || t == 32) {
                    crab.playSound(ModSounds.KNUCKLEBONE_CLACK.get(), 0.6F, 0.7F);
                    dust();
                }
            }
        }
    }

    private void turn(float most) {
        float yaw = (float) (Mth.atan2(who.getZ() - crab.getZ(), who.getX() - crab.getX()) * Mth.RAD_TO_DEG) - 90;
        crab.setYRot(Mth.approachDegrees(crab.getYRot(), yaw, most));
        crab.yBodyRot = crab.yHeadRot = crab.getYRot();
    }

    /** It shuffles aside, to whichever side is clear and no nearer them. */
    private void sidle() {
        Vec3 to = who.position().subtract(crab.position()).multiply(1, 0, 1).normalize();
        Vec3 left = Vec3.directionFromRotation(0, crab.getYRot() - 90), way = left.dot(to) > 0.2 ? left.reverse() : left;
        for (int i = 1; i <= 2; i++) {
            BlockPos p = BlockPos.containing(crab.getX() + way.x * 0.7 * i, crab.getY() - 0.5, crab.getZ() + way.z * 0.7 * i);
            if (!crab.level().getBlockState(p).isFaceSturdy(crab.level(), p, Direction.UP)) return;
        }
        if (!crab.level().noCollision(crab, crab.getBoundingBox().move(way.scale(0.3)))) return;
        crab.move(MoverType.SELF, way.scale(0.045));
        if (t % 5 == 0) crab.playSound(ModSounds.KNUCKLEBONE_STEP.get(), 0.35F, 1.3F);
    }

    private void dust() {
        BlockState under = crab.level().getBlockState(BlockPos.containing(crab.getX(), crab.getY() - 0.2, crab.getZ()));
        if (crab.level() instanceof ServerLevel level && !under.isAir())
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, under), crab.getX(), crab.getY() + 0.05, crab.getZ(), 8, 0.4, 0.03, 0.4, 0.05);
    }
}
