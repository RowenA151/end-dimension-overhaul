package io.github.rowena151.endoverhaul.skylife;

import io.github.rowena151.endoverhaul.combat.Effort;
import io.github.rowena151.endoverhaul.config.SkyConfig;
import io.github.rowena151.endoverhaul.config.SkyMeetingsConfig;
import io.github.rowena151.endoverhaul.entity.Wyrm;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.skylayer.SkyLayout;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Small birds mob a hawk: the wild Wyrms by a brood rock fly at a Veilwing that comes near it, one after the other, close
 * past its back, until it has had enough and leaves. Nobody is hurt and nothing is dropped.
 */
public final class BroodWatch extends Goal {
    /** How near its back a pass comes, blocks beyond its side; ticks a pass lasts at most, and the way past it. */
    private static final double NEAR = 4, PAST = 14;
    private static final int PASS = 60;
    /** So many passes in a row that never got there, and it gives up. */
    private static final int VAIN = 4;

    private final Wyrm wyrm;
    @Nullable
    private SkyDragon dragon;
    private Vec3 away = Vec3.ZERO;
    private int pass, vain;
    private boolean past;

    public BroodWatch(Wyrm wyrm) {
        this.wyrm = wyrm;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    private boolean free() {
        return wyrm.free() && wyrm.isAlive() && !wyrm.isTended() && !wyrm.isHatchling() && !wyrm.isFalling() && !wyrm.isCurled() && !wyrm.isLeashed() && !wyrm.isPassenger() && wyrm.getTarget() == null;
    }

    @Override
    public boolean canUse() {
        int r = SkyMeetingsConfig.mobRange();
        if (r <= 0 || (wyrm.tickCount + wyrm.getId()) % 40 != 0 || !(wyrm.level() instanceof ServerLevel level) || !free() || !SkyHold.inSky(level, wyrm.position())) return false;
        SkyDragon near = null;
        for (SkyDragon d : level.getEntitiesOfClass(SkyDragon.class, wyrm.getBoundingBox().inflate(r), SkyDragon::canBeMobbed))
            if (near == null || wyrm.distanceToSqr(d) < wyrm.distanceToSqr(near)) near = d;
        if (near == null || !atBrood(level, near.position(), r) || near.mobbedBy() >= SkyMeetingsConfig.mobWyrms()) return false;
        dragon = near;
        return true;
    }

    /** Whether {@code at} is within {@code r} of a brood rock. */
    private static boolean atBrood(ServerLevel level, Vec3 at, int r) {
        int[] b = SkyLayout.broodNear(EndLattice.get(level.getServer()), SkyConfig.layout(), at.x, at.z);
        return b != null && at.distanceToSqr(b[0] + 0.5, b[1], b[2] + 0.5) < (double) r * r;
    }

    /** Whether {@code w} is at {@code d} now. Public for tests. */
    public static boolean at(Wyrm w, SkyDragon d) {
        return w.goalSelector.getAvailableGoals().stream().anyMatch(g -> g.isRunning() && g.getGoal() instanceof BroodWatch b && b.dragon == d);
    }

    /** Sets it on {@code d} at once. Public for tests and films. */
    public static boolean set(Wyrm w, SkyDragon d) {
        for (var g : w.goalSelector.getAvailableGoals())
            if (g.getGoal() instanceof BroodWatch b) {
                b.dragon = d;
                g.start();
                return true;
            }
        return false;
    }

    @Override
    public boolean canContinueToUse() {
        return dragon != null && vain < VAIN && free() && dragon.level() == wyrm.level() && dragon.canBeMobbed() && wyrm.distanceToSqr(dragon) < Mth.square(SkyMeetingsConfig.mobRange() * 1.5);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        wyrm.getNavigation().stop();
        pass = vain = 0;
        past = false;
        dragon.mobbed(wyrm, true);
        wyrm.scold();
    }

    @Override
    public void stop() {
        if (dragon != null) dragon.mobbed(wyrm, false);
        dragon = null;
    }

    @Override
    public void tick() {
        ServerLevel level = (ServerLevel) wyrm.level();
        AABB box = dragon.getBoundingBox();
        // over its back, where neither its jaws nor its claws come
        Vec3 back = new Vec3(dragon.getX(), box.maxY + 1.5, dragon.getZ()).add(dragon.getDeltaMovement().scale(Math.min(30, wyrm.distanceTo(dragon) / SkyMeetingsConfig.mobSpeed()))), to = back.subtract(wyrm.position());
        pass++;
        if (!past && (to.lengthSqr() < Mth.square(dragon.getBbWidth() * 0.5 + NEAR) || pass > PASS)) {
            if (pass > PASS) vain++;
            else {
                vain = 0;
                wyrm.scold();
                Effort.wash(level, wyrm.position(), wyrm.getBbWidth(), 6);
                dragon.harried(wyrm);
            }
            Vec3 on = wyrm.getDeltaMovement().multiply(1, 0, 1);
            double turn = (wyrm.getRandom().nextDouble() - 0.5) * 1.6;
            on = (on.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : on.normalize()).yRot((float) turn);
            away = wyrm.position().add(on.scale(PAST)).add(0, 4 + wyrm.getRandom().nextInt(4), 0);
            past = true;
            pass = 0;
        } else if (past && (away.distanceToSqr(wyrm.position()) < 9 || pass > PASS / 2 || wyrm.horizontalCollision)) {
            past = false;
            pass = 0;
        }
        Vec3 want = (past ? away.subtract(wyrm.position()) : to).normalize().scale(SkyMeetingsConfig.mobSpeed());
        if (!level.isPositionEntityTicking(BlockPos.containing(wyrm.position().add(want.scale(24))))) want = to.normalize().scale(SkyMeetingsConfig.mobSpeed() * 0.5);
        if (wyrm.horizontalCollision) want = want.add(0, 0.3, 0);
        wyrm.setDeltaMovement(wyrm.getDeltaMovement().lerp(want, 0.5));
        if (want.horizontalDistanceSqr() > 1e-4) {
            wyrm.setYRot(Mth.approachDegrees(wyrm.getYRot(), (float) (Mth.atan2(want.z, want.x) * Mth.RAD_TO_DEG) - 90F, 12));
            wyrm.yBodyRot = wyrm.getYRot();
        }
        wyrm.getLookControl().setLookAt(dragon, 30, 30);
    }
}
