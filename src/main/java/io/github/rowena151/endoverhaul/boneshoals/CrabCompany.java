package io.github.rowena151.endoverhaul.boneshoals;

import io.github.rowena151.endoverhaul.alive.Encounters;
import io.github.rowena151.endoverhaul.alive.Minds;
import io.github.rowena151.endoverhaul.alive.antic.Antics;
import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.config.KnuckleboneConfig;
import io.github.rowena151.endoverhaul.config.MobLifeConfig;
import io.github.rowena151.endoverhaul.fray.Feuds;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * What a Knucklebone does when nobody frightens it (docs/21): two of them size each other up, and now and then each hurries out of its house
 * and into the other's; it comes, a scuttle at a time, to look at somebody who keeps still and low; it knocks on its house as the breath goes
 * by in the marrow; it looks up at what flies over, shuts itself in, and later puts one eye out to see. Server side, never saved. Of two that
 * meet, the one that began it steers both. Clips: scripts/models/crab_company_antics.py; the ticks here are theirs.
 */
public final class CrabCompany {
    /** Blocks between two that trade houses, and the ticks of the clip, which is drawn for them; the second of them is in a little later. */
    public static final double GAP = 2.4;
    public static final int TRADE_TICKS = 114, DRAWN_IN_AT = 99;
    /** What it plays, all on {@code Anims.MOOD}: what it does as it leaps or trades is an action. */
    public static final String[] CLIPS = {"visit_duck", "visit_face", "visit_greet", "meet_tall", "meet_low", "breath_knock", "dread_up", "shut_spy"}, GOING = {"visit_peek", "visit_lean"};
    private static final int LOOK = 10, WALK_MOST = 200, LINE_UP_MOST = 40;
    /** A clip on MOOD is seen so many ticks after it is asked for. */
    private static final int BLEND = 5;
    private static final int MEET_TICKS = 88 + BLEND, PEEK_TICKS = 24 + BLEND, DUCK_TICKS = 34 + BLEND, FACE_TICKS = 70 + BLEND, GREET_TICKS = 46 + BLEND, SPY_TICKS = 80 + BLEND, VISIT_MOST = 900;
    /** Ticks of looking up before it shuts itself in, and how much later the next one near it sees it too. */
    private static final int HIDE_AT = 40, BEAT = 9;
    /** So its two knocks fall as the clip has them. */
    private static final float KNOCK_PITCH = 0.9F;
    private static final int[] KNOCKS = {13, 32};

    private enum Act { NONE, GREET, LINE_UP, TRADE, VISIT, STARTLE, DREAD }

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
    private Vec3 lastAt = Vec3.ZERO;
    private float lastYaw;
    private int still, meetAt, visitAt, lookAt, drumAt, drumIn, knock = -1;
    /** Of a visit: ticks left of a scuttle, of standing and looking, of ducking; how often it has ducked, and which side it leaned to. */
    private int go, stand, duck, ducks, peeks;
    /** Ticks until it has seen what flies over, until it puts an eye out again, and left of that. */
    private int dreadIn, spyIn, spy;

    CrabCompany(Knucklebone crab) {
        this.crab = crab;
        meetAt = crab.getRandom().nextInt(200);
    }

    /** For the message of a failed test. */
    public String about() {
        return act + " for " + t + ", there " + there + ", at " + crab.position() + (crab.onGround() ? "" : " in the air");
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

    /** Flat on the ground under its house, for they stirred. */
    public boolean ducking() {
        return act == Act.VISIT && duck > 0;
    }

    /** At their feet, looking up. */
    public boolean beside() {
        return act == Act.VISIT && there > 0;
    }

    /** In the air with fright: it shuts itself in as it lands. */
    public boolean startled() {
        return act == Act.STARTLE;
    }

    /** Looking up at what flies over. */
    public boolean dreading() {
        return act == Act.DREAD;
    }

    /** Shut, with one eye out. */
    public boolean spying() {
        return spy > 0;
    }

    private boolean calm() {
        return crab.isAlive() && !crab.isNoAi() && crab.free() && crab.getTarget() == null && crab.hurtTime == 0 && !crab.isLeashed() && !crab.isPassenger() && !crab.tempted()
                && !Feuds.squaring(crab); // its stare comes before a neighbour
    }

    private boolean idle() {
        return act == Act.NONE && calm() && Antics.at(crab) == null && !Encounters.busy(crab);
    }

    void tick(ServerLevel level) {
        if (drumIn > 0 && --drumIn == 0) knock();
        if (knock >= 0) knocking(level);
        spy();
        if (dreadIn > 0 && --dreadIn == 0) dread();
        if ((act == Act.GREET || act == Act.LINE_UP || act == Act.VISIT) && (crab.tickCount + crab.getId()) % LOOK == 0 && MobLifeConfig.enabled() && calm() && lookUp(level)) return;
        if (act != Act.NONE) {
            t++;
            if (act == Act.VISIT && calm() && seen != null && seen.isAlive() && !seen.isDiscrete() && seen.distanceToSqr(crab) < 6 * 6) startle();
            if (!holds()) {
                end();
                return;
            }
            switch (act) {
                case GREET, LINE_UP -> meeting(level);
                case TRADE -> trade();
                case VISIT -> visit();
                case STARTLE -> startled(level);
                case DREAD -> hang();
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
            case GREET, LINE_UP -> calm() && mate != null && mate.company().mate == crab && mate.company().calm() && t < WALK_MOST + MEET_TICKS + 2 * LINE_UP_MOST;
            case TRADE -> crab.isAlive() && mate != null && mate.isAlive() && !mate.isRemoved() && mate.company().mate == crab && t < TRADE_TICKS + 20;
            case VISIT -> calm() && seen != null && seen.isAlive() && !seen.isSpectator() && seen.isDiscrete() && seen.level() == crab.level() && seen.distanceToSqr(crab) < 12 * 12;
            case STARTLE -> crab.isAlive() && t < 24;
            case DREAD -> calm() && t < HIDE_AT + 4;
            default -> true;
        };
    }

    private void end() {
        boolean cut = act == Act.TRADE;
        Knucklebone other = mate;
        act = Act.NONE;
        mate = null;
        seen = null;
        t = there = go = stand = duck = 0;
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
            crab.getNavigation().stop();
            mate.getNavigation().stop();
            face(crab, mate);
            face(mate, crab);
            if (++go < LINE_UP_MOST / 2 && !shuffle(gap)) return; // their feelers are to touch
            there = 1;
            Antics.play(crab, "meet_tall", MEET_TICKS);
            Antics.play(mate, "meet_low", MEET_TICKS);
            return;
        }
        there++;
        face(crab, mate);
        face(mate, crab);
        if (there == 5 + 23) snap(crab, 0.75F);
        if (there == 5 + 42 || there == 5 + 47) snap(mate, 0.85F);
        if (there == 5 + 50 || there == 5 + 66) crab.playSound(ModSounds.KNUCKLEBONE_STEP.get(), 0.35F, 1.4F);
        if (there < MEET_TICKS + 3) return;
        if (!wouldTrade(level)) {
            end();
            return;
        }
        act = theirs.act = Act.LINE_UP;
        there = 0;
    }

    /** Its claw shut on nothing. */
    private static void snap(Knucklebone k, float pitch) {
        k.playSound(ModSounds.KNUCKLEBONE_PINCH.get(), 0.5F, k.getVoicePitch() * pitch);
    }

    /** Turned on the spot. */
    private static void face(Knucklebone k, LivingEntity to) {
        float yaw = (float) (Mth.atan2(to.getZ() - k.getZ(), to.getX() - k.getX()) * Mth.RAD_TO_DEG) - 90;
        k.setYRot(Mth.approachDegrees(k.getYRot(), yaw, 14));
        k.yBodyRot = k.yHeadRot = k.getYRot();
    }

    /** A house is worth a try if it is of another kind than its own; one that somebody named keeps its own. */
    private boolean wouldTrade(ServerLevel level) {
        return crab.getType() == mate.getType() && !crab.isBaby() && !mate.isBaby() && crab.house() != mate.house() && !crab.hasCustomName() && !mate.hasCustomName() && (sure || crab.getRandom().nextDouble() < KnuckleboneConfig.tradeChance()) && clear(level);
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
        if (shuffle(gap)) {
            if (!clear(level)) {
                end();
                return;
            }
            startTrade();
            theirs.startTrade();
        } else if (there > LINE_UP_MOST) end();
    }

    /** A little nearer to the distance the clips are drawn for; whether they stand at it. */
    private boolean shuffle(double gap) {
        double off = gap - GAP;
        if (Math.abs(off) < 0.02) return true;
        Vec3 way = mate.position().subtract(crab.position()).multiply(1, 0, 1).normalize().scale(Mth.clamp(off / 2, -0.05, 0.05));
        crab.move(MoverType.SELF, way);
        mate.move(MoverType.SELF, way.scale(-1));
        return false;
    }

    private void startTrade() {
        act = Act.TRADE;
        t = 0;
        crab.tradeBegins(leads ? "trade_first" : "trade_second");
    }

    private void trade() {
        if (mate != null) face(crab, mate);
        int late = leads ? 0 : 5;
        if (t == DRAWN_IN_AT + late) crab.drawnIn();
        // out in the open on bare legs, and quick about it; then the weight of the other's house
        if (t == 20 + late || t > 28 + late && t < 62 + late && t % 3 == 0) crab.playSound(ModSounds.KNUCKLEBONE_STEP.get(), 0.45F, 1.15F + crab.getRandom().nextFloat() * 0.3F);
        if (t == 69 + late || t == 95 + late) crab.playSound(ModSounds.KNUCKLEBONE_CLACK.get(), 0.25F, 1.6F);
        if (t == 74 + late && mate != null) dust(mate.position(), 7);
        if (t == 7 || t == 97 + late && mate != null) dust(t == 7 ? crab.position() : mate.position(), 9);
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

    /** It goes to have a look at {@code p}: a scuttle, a stop with its eyes up, and so on to their feet. Public for tests and films. */
    public boolean visit(Player p) {
        if (!idle()) return false;
        act = Act.VISIT;
        t = there = go = duck = ducks = still = 0;
        seen = p;
        lastAt = p.position();
        lastYaw = p.getYHeadRot();
        visitAt = crab.tickCount + KnuckleboneConfig.curiousCooldown();
        crab.getNavigation().stop();
        peek();
        return true;
    }

    /** It stands and looks, eyes drawn out, leaning to one side and next time to the other. */
    private void peek() {
        stand = Math.max(PEEK_TICKS - 4, KnuckleboneConfig.visitPause());
        Antics.play(crab, ++peeks % 2 == 0 ? "visit_lean" : "visit_peek", PEEK_TICKS);
    }

    /** Whether they moved, struck out or turned their head quickly in the last tick. */
    private boolean stirred() {
        Vec3 at = seen.position();
        float yaw = seen.getYHeadRot();
        boolean out = at.distanceToSqr(lastAt) > 0.02 * 0.02 || seen.swinging || Math.abs(Mth.wrapDegrees(yaw - lastYaw)) > 9;
        lastAt = at;
        lastYaw = yaw;
        return out;
    }

    private void visit() {
        crab.getLookControl().setLookAt(seen, 30, 40);
        boolean stirred = stirred();
        if (duck > 0) {
            if (--duck == 0) {
                if (ducks >= KnuckleboneConfig.visitDucks()) leave(); // that is no place for it
                else if (there == 0) peek();
            }
            return;
        }
        if (stirred && flat(seen) < 5) {
            duck = DUCK_TICKS;
            ducks++;
            go = there = 0;
            crab.getNavigation().stop();
            Antics.play(crab, "visit_duck", DUCK_TICKS);
            crab.playSound(ModSounds.KNUCKLEBONE_STEP.get(), 0.6F, 0.8F);
            return;
        }
        if (there == 0) {
            if (flat(seen) > KnuckleboneConfig.visitNear() && !(go == 1 && crab.getNavigation().isDone() && flat(seen) < KnuckleboneConfig.visitNear() + 0.6)) { // as near as the ground lets it
                if (t > VISIT_MOST) end();
                else if (go > 0) {
                    if (--go == 0) {
                        crab.getNavigation().stop();
                        peek();
                    }
                } else if (stand > 0) {
                    stand--;
                    face(crab, seen);
                } else {
                    go = KnuckleboneConfig.visitScuttle() + crab.getRandom().nextInt(4) + (int) Math.max(0, 4 * (flat(seen) - 4)); // longer ones while it is far off
                    if (!crab.getNavigation().moveTo(crab.getNavigation().createPath(seen, 0), 0.95)) end(); // right up to them: moveTo itself stops a block short
                }
                return;
            }
            crab.getNavigation().stop();
            go = stand = 0;
        }
        there++;
        face(crab, seen);
        int up = 7, claw = up + FACE_TICKS, off = claw + GREET_TICKS + 14;
        if (there == up) Antics.play(crab, "visit_face", FACE_TICKS);
        if (there == claw) Antics.play(crab, "visit_greet", GREET_TICKS);
        if (there == claw + 27 || there == claw + 33) snap(crab, 0.9F);
        if (there >= off) leave();
    }

    /** It has seen enough, and strolls off. */
    private void leave() {
        Vec3 off = seen == null ? null : LandRandomPos.getPosAway(crab, 7, 3, seen.position());
        end();
        if (off != null) crab.getNavigation().moveTo(off.x, off.y, off.z, 0.7);
    }

    /** They stood up: it leaps back from them with everything out. */
    private void startle() {
        Vec3 away = crab.position().subtract(seen.position()).multiply(1, 0, 1).normalize();
        BlockPos under = BlockPos.containing(crab.position().add(away.scale(1.2)).add(0, -0.5, 0));
        if (!crab.level().getBlockState(under).isFaceSturdy(crab.level(), under, Direction.UP)) away = Vec3.ZERO; // not over the edge
        face(crab, seen);
        act = Act.STARTLE;
        t = 0;
        crab.getNavigation().stop();
        crab.setDeltaMovement(away.x * 0.24, 0.36, away.z * 0.24);
        crab.hasImpulse = true;
        crab.triggerAnim(Anims.ACTION, "visit_start");
        crab.playSound(ModSounds.KNUCKLEBONE_STARTLE.get(), 0.5F, 1.35F);
    }

    private void startled(ServerLevel level) {
        if (t < 6 || !crab.onGround() && t < 20) return;
        end();
        crab.stopTriggeredAnim(Anims.ACTION, "visit_start");
        crab.hide(KnuckleboneConfig.shutTicks());
        dust(crab.position(), 10);
    }

    /** Bits of the ground from under a house that comes down at {@code at}. */
    private void dust(Vec3 at, int n) {
        BlockState under = crab.level().getBlockState(BlockPos.containing(at.x, at.y - 0.2, at.z));
        if (crab.level() instanceof ServerLevel level && !under.isAir()) level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, under), at.x, at.y + 0.05, at.z, n, 0.4, 0.03, 0.4, 0.05);
    }

    // ---------------------------------------------------------------- what goes by
    /** Something huge overhead: it follows it with its eyes, the others near see it by that, and then they would rather not be seen. */
    private boolean lookUp(ServerLevel level) {
        if (crab.tickCount < lookAt || dreadIn > 0 || Minds.terrorOver(crab) == null) return false;
        if (act != Act.NONE) end();
        double r = KnuckleboneConfig.meetRange();
        int n = 0;
        for (Knucklebone k : level.getEntitiesOfClass(Knucklebone.class, crab.getBoundingBox().inflate(r, 3, r), k -> k != crab && k.company().idle() && k.company().dreadIn == 0 && k.tickCount >= k.company().lookAt))
            k.company().dreadIn = BEAT * ++n;
        dread();
        return true;
    }

    private void dread() {
        if (!idle()) return;
        lookAt = crab.tickCount + 400;
        act = Act.DREAD;
        t = 0;
        crab.getNavigation().stop();
        Antics.play(crab, "dread_up", 54 + BLEND);
        crab.playSound(ModSounds.KNUCKLEBONE_STEP.get(), 0.5F, 1.4F);
    }

    private void hang() {
        if (t < HIDE_AT) return;
        end();
        spyIn = KnuckleboneConfig.shutTicks() + crab.getRandom().nextInt(30);
        crab.hide(spyIn + SPY_TICKS + 20);
        dust(crab.position(), 6);
    }

    /** Shut in since something flew over: after a while one eye comes out for it, and only if it is gone does the rest. */
    private void spy() {
        if (spyIn == 0 && spy == 0) return;
        if (!crab.shut()) {
            spyIn = spy = 0;
            return;
        }
        if (spyIn > 0) {
            if (--spyIn > 0) return;
            if (crab.tricks().at() != null) spyIn = 20;
            else {
                spy = SPY_TICKS;
                Antics.play(crab, "shut_spy", SPY_TICKS);
                crab.playSound(ModSounds.KNUCKLEBONE_STEP.get(), 0.4F, 0.6F);
            }
            return;
        }
        if (spy == 6) crab.playSound(ModSounds.KNUCKLEBONE_CLACK.get(), 0.3F, 1.5F);
        if (--spy > 0) return;
        if (Minds.terrorOver(crab) == null) crab.lookOut();
        else {
            spyIn = KnuckleboneConfig.shutTicks();
            crab.hide(spyIn + SPY_TICKS + 20);
        }
    }

    /** The breath goes by in the marrow near it: it answers in {@code in} ticks, once a breath. */
    public void breathPasses(int in) {
        if (crab.tickCount < drumAt || drumIn > 0) return;
        drumAt = crab.tickCount + 200;
        drumIn = Math.max(1, in);
    }

    private void knock() {
        if (crab.shut()) crab.playSound(ModSounds.KNUCKLEBONE_CLACK.get(), 0.4F, crab.getVoicePitch() * 0.8F); // from inside
        else if (idle()) {
            crab.getNavigation().stop();
            Antics.play(crab, "breath_knock", 52 + BLEND);
            knock = 0;
        }
    }

    /** Twice, and twice again; bits fly from the brow of its house. */
    private void knocking(ServerLevel level) {
        knock++;
        if (knock > 52 + BLEND || !idle()) {
            knock = -1;
            return;
        }
        crab.getNavigation().stop();
        for (int k : KNOCKS) {
            if (knock == k) crab.playSound(ModSounds.KNUCKLEBONE_CLACK.get(), 0.7F, KNOCK_PITCH);
            if (knock != k + 7 && knock != k + 13) continue;
            Vec3 brow = crab.position().add(Vec3.directionFromRotation(0, crab.yBodyRot).scale(0.2));
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, crab.dust()), brow.x, brow.y + 0.65, brow.z, 3, 0.15, 0.05, 0.15, 0.04);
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
            return crab.company().busy() || crab.company().knock >= 0;
        }
    }
}
