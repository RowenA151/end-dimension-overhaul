package io.github.rowena151.endoverhaul.boneshoals;

import io.github.rowena151.endoverhaul.alive.Minds;
import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.config.KnuckleboneConfig;
import io.github.rowena151.endoverhaul.config.MobLifeConfig;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * What a Knucklebone does when nobody frightens it (docs/21): two of them greet, and now and then each walks out of its house and into the
 * other's; it comes to look at somebody who keeps still and low; it knocks on its house as the breath goes by in the marrow; it looks up at
 * what flies over, and draws in. Server side, never saved. Of two that meet, the one that began it steers both.
 */
public final class CrabCompany {
    /** Blocks between two that trade houses, and the ticks of the clip: scripts/models/knucklebone_anims.py is drawn for them. */
    public static final double GAP = 2.4;
    public static final int TRADE_TICKS = 92, DRAWN_IN_AT = 83;
    private static final int LOOK = 10, GREET_TICKS = 38, WALK_MOST = 200, LINE_UP_MOST = 40;

    private enum Act { NONE, GREET, LINE_UP, TRADE, VISIT }

    private final Knucklebone crab;
    private Act act = Act.NONE;
    /** Ticks since the act began, and since it got to where the act is (0: still on the way). */
    private int t, there;
    /** The other of the two, and whether this one steers. */
    @Nullable private Knucklebone mate;
    private boolean leads, sure;
    /** Somebody it has come to look at, and where they were when last looked at. */
    @Nullable private Player seen;
    private Vec3 seenAt = Vec3.ZERO;
    private int still, meetAt, visitAt, lookAt, drumAt, hideIn, drumIn;

    CrabCompany(Knucklebone crab) {
        this.crab = crab;
        meetAt = crab.getRandom().nextInt(200);
    }

    /** At something of its own: strolling and looking about wait. */
    public boolean busy() {
        return act != Act.NONE;
    }

    public boolean trading() {
        return act == Act.TRADE;
    }

    public boolean visiting() {
        return act == Act.VISIT;
    }

    private boolean calm() {
        return crab.isAlive() && !crab.isNoAi() && crab.free() && crab.getTarget() == null && crab.hurtTime == 0 && !crab.isLeashed() && !crab.isPassenger() && !crab.tempted();
    }

    private boolean idle() {
        return act == Act.NONE && hideIn == 0 && calm();
    }

    void tick(ServerLevel level) {
        if (hideIn > 0 && --hideIn == 0) crab.hide(KnuckleboneConfig.shutTicks());
        if (drumIn > 0 && --drumIn == 0) knock();
        if (act != Act.NONE) {
            t++;
            if (!holds()) {
                end();
                return;
            }
            switch (act) {
                case GREET, LINE_UP -> meeting(level);
                case TRADE -> trade();
                case VISIT -> visit();
                default -> { }
            }
            return;
        }
        if ((crab.tickCount + crab.getId()) % LOOK != 0 || !MobLifeConfig.enabled() || !idle()) return;
        if (lookUp(level) || notice(level)) return;
        int every = KnuckleboneConfig.meetInterval();
        if (every > 0 && crab.tickCount >= meetAt && crab.getRandom().nextInt(Math.max(1, every / LOOK)) == 0) {
            Knucklebone other = nearest(level);
            if (other != null) meet(other);
        }
    }

    /** Whether what it is at can go on. */
    private boolean holds() {
        return switch (act) {
            case GREET, LINE_UP -> calm() && mate != null && mate.company().mate == crab && mate.company().calm() && t < WALK_MOST + 2 * GREET_TICKS + LINE_UP_MOST;
            case TRADE -> crab.isAlive() && mate != null && mate.isAlive() && !mate.isRemoved() && mate.company().mate == crab;
            case VISIT -> calm() && seen != null && still(seen) && seen.distanceToSqr(crab) < 12 * 12;
            default -> true;
        };
    }

    private void end() {
        boolean cut = act == Act.TRADE;
        Knucklebone other = mate;
        act = Act.NONE;
        mate = null;
        seen = null;
        t = there = 0;
        sure = false;
        crab.getNavigation().stop();
        if (cut) crab.tradeOver();
        if (other != null && other.company().mate == crab) other.company().end();
    }

    // ---------------------------------------------------------------- two of them
    @Nullable
    private Knucklebone nearest(ServerLevel level) {
        Knucklebone best = null;
        double r = KnuckleboneConfig.meetRange();
        for (Knucklebone k : level.getEntitiesOfClass(Knucklebone.class, crab.getBoundingBox().inflate(r, 2, r), k -> k != crab && k.company().idle() && k.tickCount >= k.company().meetAt))
            if (best == null || k.distanceToSqr(crab) < best.distanceToSqr(crab)) best = k;
        return best;
    }

    /** It goes up to {@code other}, who comes to meet it. Returns whether both had time. Public for tests and films. */
    public boolean meet(Knucklebone other) {
        if (other == crab || !idle() || !other.company().idle()) return false;
        begin(Act.GREET);
        other.company().begin(Act.GREET);
        mate = other;
        other.company().mate = crab;
        leads = true;
        other.company().leads = false;
        return true;
    }

    /** As {@link #meet}, and they trade houses if they can, whatever the chance of it. For tests and films. */
    public boolean meetToTrade(Knucklebone other) {
        return sure = meet(other);
    }

    private void begin(Act a) {
        act = a;
        t = there = 0;
        meetAt = crab.tickCount + KnuckleboneConfig.meetCooldown() / 2 + crab.getRandom().nextInt(KnuckleboneConfig.meetCooldown() + 1);
    }

    private double flat(LivingEntity o) {
        return Math.sqrt(Mth.square(o.getX() - crab.getX()) + Mth.square(o.getZ() - crab.getZ()));
    }

    private void meeting(ServerLevel level) {
        crab.getLookControl().setLookAt(mate, 30, 40);
        if (!leads) return;
        CrabCompany theirs = mate.company();
        double gap = flat(mate);
        if (act == Act.LINE_UP) {
            lineUp(level, theirs, gap);
            return;
        }
        if (there == 0) {
            if (gap > GAP + 0.3) {
                if (t > WALK_MOST) end();
                else if (t % LOOK == 1) {
                    crab.getNavigation().moveTo(mate, 0.9);
                    mate.getNavigation().moveTo(crab, 0.9);
                }
                return;
            }
            there = 1;
            crab.getNavigation().stop();
            mate.getNavigation().stop();
            return;
        }
        there++;
        face(crab, mate);
        face(mate, crab);
        if (there == 8) greet(crab);
        if (there == 20) greet(mate);
        if (there < 20 + GREET_TICKS + 6) return;
        if (!wouldTrade(level)) {
            end();
            return;
        }
        act = theirs.act = Act.LINE_UP;
        there = 0;
    }

    static void greet(Knucklebone k) {
        k.triggerAnim(Anims.ACTION, "greet");
        k.playSound(ModSounds.KNUCKLEBONE_AMBIENT.get(), 1.0F, k.getVoicePitch() * 1.1F);
    }

    /** Turned on the spot. */
    private static void face(Knucklebone k, LivingEntity to) {
        float yaw = (float) (Mth.atan2(to.getZ() - k.getZ(), to.getX() - k.getX()) * Mth.RAD_TO_DEG) - 90;
        k.setYRot(Mth.approachDegrees(k.getYRot(), yaw, 14));
        k.yBodyRot = k.yHeadRot = k.getYRot();
    }

    /** A house is worth a try if it is of another kind than its own; one that somebody named keeps its own. */
    private boolean wouldTrade(ServerLevel level) {
        return crab.house() != mate.house() && !crab.hasCustomName() && !mate.hasCustomName() && (sure || crab.getRandom().nextDouble() < KnuckleboneConfig.tradeChance()) && clear(level);
    }

    /** Whether there is level ground between and beside them to walk round each other on. */
    private boolean clear(ServerLevel level) {
        if (!crab.onGround() || !mate.onGround() || Math.abs(crab.getY() - mate.getY()) > 0.05) return false;
        Vec3 a = crab.position(), way = mate.position().subtract(a).multiply(1, 0, 1).normalize(), side = new Vec3(-way.z, 0, way.x);
        for (double f = 0; f <= 1.001; f += 0.25)
            for (int s = -1; s <= 1; s++) {
                Vec3 p = a.lerp(mate.position(), f).add(side.scale(0.8 * s));
                if (!level.noBlockCollision(crab, new AABB(p.x - 0.2, p.y + 0.05, p.z - 0.2, p.x + 0.2, p.y + 0.7, p.z + 0.2))) return false;
                BlockPos under = BlockPos.containing(p.x, p.y - 0.1, p.z);
                if (!level.getBlockState(under).isFaceSturdy(level, under, Direction.UP)) return false;
            }
        return true;
    }

    /** The clip fits one distance only: both shuffle until they stand at it. */
    private void lineUp(ServerLevel level, CrabCompany theirs, double gap) {
        there++;
        face(crab, mate);
        face(mate, crab);
        double off = gap - GAP;
        if (Math.abs(off) < 0.02) {
            if (!clear(level)) {
                end();
                return;
            }
            startTrade();
            theirs.startTrade();
        } else if (there > LINE_UP_MOST) end();
        else {
            Vec3 way = mate.position().subtract(crab.position()).multiply(1, 0, 1).normalize().scale(Mth.clamp(off / 2, -0.05, 0.05));
            crab.move(MoverType.SELF, way);
            mate.move(MoverType.SELF, way.scale(-1));
        }
    }

    private void startTrade() {
        act = Act.TRADE;
        t = 0;
        crab.tradeBegins();
    }

    private void trade() {
        if (mate != null) face(crab, mate);
        if (t == DRAWN_IN_AT) crab.drawnIn();
        if (t < TRADE_TICKS || !leads) return;
        end();
    }

    // ---------------------------------------------------------------- somebody who keeps still
    private boolean still(Player p) {
        return p.isAlive() && !p.isSpectator() && p.isDiscrete() && p.position().distanceToSqr(seenAt) < 0.25 && p.level() == crab.level();
    }

    /** Somebody low who has not stirred for a while: it comes to see. */
    private boolean notice(ServerLevel level) {
        int r = KnuckleboneConfig.curiousRange();
        Player p = r <= 0 || crab.tickCount < visitAt ? null : level.getNearestPlayer(crab.getX(), crab.getY(), crab.getZ(), r, e -> e instanceof Player q && !q.isSpectator() && q.isDiscrete());
        if (p == null) {
            seen = null;
            still = 0;
            return false;
        }
        if (p != seen || !still(p)) {
            seen = p;
            seenAt = p.position();
            still = 0;
        } else still += LOOK;
        return still >= KnuckleboneConfig.curiousTicks() && visit(p);
    }

    /** It goes to have a look at {@code p}. Public for tests and films. */
    public boolean visit(Player p) {
        if (!idle()) return false;
        act = Act.VISIT;
        t = there = 0;
        seen = p;
        seenAt = p.position();
        still = 0;
        visitAt = crab.tickCount + KnuckleboneConfig.curiousCooldown();
        return true;
    }

    private void visit() {
        crab.getLookControl().setLookAt(seen, 30, 40);
        if (there == 0) {
            if (flat(seen) > 1.8) {
                if (t > WALK_MOST) end();
                else if (t % LOOK == 1) crab.getNavigation().moveTo(seen, 0.6);
                return;
            }
            crab.getNavigation().stop();
        }
        there++;
        face(crab, seen);
        if (there == 25 || there == 110) greet(crab);
        if (there > 180) end();
    }

    // ---------------------------------------------------------------- what goes by
    /** Something huge overhead: it follows it with its eyes, and then would rather not be seen. */
    private boolean lookUp(ServerLevel level) {
        int high = KnuckleboneConfig.lookHeight();
        if (high <= 0 || crab.tickCount < lookAt) return false;
        AABB b = crab.getBoundingBox();
        AABB over = new AABB(b.minX - 14, b.maxY + 3, b.minZ - 14, b.maxX + 14, b.maxY + high, b.maxZ + 14);
        List<LivingEntity> up = level.getEntitiesOfClass(LivingEntity.class, over, e -> e.isAlive() && e.getType().is(Minds.OVERHEAD_TERROR));
        if (up.isEmpty()) return false;
        lookAt = crab.tickCount + 400;
        crab.getNavigation().stop();
        crab.triggerAnim(Anims.ACTION, "look_up");
        hideIn = 36;
        return true;
    }

    /** The breath goes by in the marrow near it: it answers in {@code in} ticks, once a breath. */
    public void breathPasses(int in) {
        if (crab.tickCount < drumAt || drumIn > 0) return;
        drumAt = crab.tickCount + 200;
        drumIn = Math.max(1, in);
    }

    private void knock() {
        if (crab.shut()) crab.playSound(ModSounds.KNUCKLEBONE_CLACK.get(), 0.4F, crab.getVoicePitch() * 0.8F); // from inside
        else if (idle() || act == Act.VISIT) {
            crab.getNavigation().stop();
            crab.triggerAnim(Anims.ACTION, "drum");
            crab.playSound(ModSounds.KNUCKLEBONE_CLACK.get(), 0.7F, crab.getVoicePitch() * 0.9F);
        }
    }

    /** Keeps strolling and looking about off while it is at something. */
    static final class Keep extends Goal {
        private final Knucklebone crab;

        Keep(Knucklebone crab) {
            this.crab = crab;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return crab.company().busy();
        }
    }
}
