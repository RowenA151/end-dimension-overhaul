package io.github.rowena151.endoverhaul.rasp;

import io.github.rowena151.endoverhaul.alive.Mind;
import io.github.rowena151.endoverhaul.alive.Minds;
import io.github.rowena151.endoverhaul.alive.antic.Antics;
import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.config.MobLifeConfig;
import io.github.rowena151.endoverhaul.config.RaspConfig;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.Vec3;

/**
 * What Rasps do with each other (docs/22): two on one face show off, push-up for push-up, until one bolts and the other is after it; one
 * lies down beside another and both doze; one nods, body and all, and another nods back; and each lays its head on one side when a dragon goes over. Server side, never saved. Of two, the
 * one that began it steers both.
 */
public final class RaspCompany {
    private enum Act { NONE, SHOW, CHASE, NAP, NOD }

    private static final int LOOK = 20, CHASE_MOST = 500;
    /** Blocks it runs from there before it turns back. */
    private static final double ROAM = 2.5;
    /** Ticks after a touch before the one that got away with it runs, and before the other may. */
    private static final int BREATH = 10, HEAD_START = 18;

    private final Rasp rasp;
    private Act act = Act.NONE;
    private int t, there, tries, tags, showAt, napAt, nodAt, lookAt;
    /** Where the chase began: it keeps round there. */
    private Vec3 ground = Vec3.ZERO;
    @Nullable private Rasp mate;
    private boolean leads, chases, asleep;

    RaspCompany(Rasp rasp) {
        this.rasp = rasp;
        showAt = rasp.getRandom().nextInt(200);
        napAt = 200 + rasp.getRandom().nextInt(600);
        nodAt = 100 + rasp.getRandom().nextInt(400);
    }

    public boolean busy() {
        return act != Act.NONE;
    }

    public boolean showing() {
        return act == Act.SHOW;
    }

    public boolean nodding() {
        return act == Act.NOD;
    }

    public boolean chasing() {
        return act == Act.CHASE;
    }

    public boolean asleep() {
        return asleep;
    }

    /** The one it is with, or null. */
    @Nullable
    public Rasp mate() {
        return mate;
    }

    private boolean calm() {
        return rasp.isAlive() && !rasp.isNoAi() && rasp.calm() && (rasp.mode() == Rasp.LYING || busy() && rasp.mode() == Rasp.RUNNING);
    }

    private boolean idle() {
        return act == Act.NONE && !rasp.held() && calm();
    }

    void tick(ServerLevel level) {
        if (act != Act.NONE) {
            t++;
            if (!calm() || mate != null && (!mate.isAlive() || mate.isRemoved() || !mate.company().calm() || mate.company().mate != rasp)) {
                end();
                return;
            }
            if (!leads) return;
            switch (act) {
                case SHOW -> show();
                case CHASE -> chase();
                case NAP -> nap();
                case NOD -> nod();
                default -> { }
            }
            return;
        }
        if ((rasp.tickCount + rasp.getId()) % LOOK != 0 || !MobLifeConfig.enabled() || !idle() || lookUp()) return;
        RandomSource r = rasp.getRandom();
        int show = RaspConfig.showInterval(), nap = RaspConfig.napInterval();
        if (show > 0 && rasp.tickCount >= showAt && r.nextInt(Math.max(1, show / LOOK)) == 0) {
            Rasp o = nearest(level);
            if (o != null) show(o);
        } else if (show > 0 && rasp.tickCount >= nodAt && r.nextInt(Math.max(1, show / LOOK)) == 0) {
            Rasp o = nearest(level);
            if (o != null) nod(o);
        } else if (nap > 0 && rasp.tickCount >= napAt && r.nextInt(Math.max(1, nap / LOOK)) == 0) nap(nearest(level));
    }

    /** Whatever it is at, it is over. For films. */
    public void stop() {
        end();
    }

    /** It breaks off, and so does the other. */
    void end() {
        Rasp other = mate;
        if (asleep) rasp.setPose(Pose.STANDING);
        act = Act.NONE;
        mate = null;
        asleep = leads = chases = false;
        t = there = tries = 0;
        if (other != null && other.company().mate == rasp) other.company().end();
    }

    /** The nearest on the same face with nothing on. */
    @Nullable
    private Rasp nearest(ServerLevel level) {
        Rasp best = null;
        for (Rasp o : level.getEntitiesOfClass(Rasp.class, rasp.getBoundingBox().inflate(RaspConfig.companyRange()), o -> o != rasp && o.face() == rasp.face() && o.company().idle()
                && Math.abs(along(o.belly()).dot(normal())) < 0.1))
            if (best == null || o.distanceToSqr(rasp) < best.distanceToSqr(rasp)) best = o;
        return best;
    }

    private Vec3 normal() {
        return Vec3.atLowerCornerOf(rasp.face().getNormal());
    }

    private Vec3 along(Vec3 to) {
        return to.subtract(rasp.belly());
    }

    private void join(Act a, @Nullable Rasp o) {
        act = a;
        t = there = tries = 0;
        leads = true;
        mate = o;
        if (o == null) return;
        RaspCompany c = o.company();
        c.act = a;
        c.t = c.there = c.tries = 0;
        c.leads = false;
        c.mate = rasp;
    }

    /** One straight run nearer to {@code to}, which is on its own face; true once it is within {@code near} each way, or can't get nearer. */
    private boolean reach(Rasp who, Vec3 to, double near) {
        if (who.mode() != Rasp.LYING) return false;
        Vec3 d = to.subtract(who.belly()), n = Vec3.atLowerCornerOf(who.face().getNormal());
        d = d.subtract(n.scale(d.dot(n)));
        double x = Math.abs(d.x), y = Math.abs(d.y), z = Math.abs(d.z), most = Math.max(x, Math.max(y, z));
        if (most < near || ++tries > 8) return true;
        Vec3 way = most == x ? new Vec3(Math.signum(d.x), 0, 0) : most == y ? new Vec3(0, Math.signum(d.y), 0) : new Vec3(0, 0, Math.signum(d.z));
        who.run(way, most);
        return false;
    }

    // ---------------------------------------------------------------- showing off, and tag
    /** It goes up to {@code o} and shows off. Returns whether both had time. Public for tests and films. */
    public boolean show(Rasp o) {
        if (o == rasp || !idle() || !o.company().idle() || o.face() != rasp.face()) return false;
        join(Act.SHOW, o);
        for (RaspCompany c : new RaspCompany[] {this, o.company()}) c.showAt = c.rasp.tickCount + RaspConfig.showCooldown();
        return true;
    }

    private void show() {
        if (there == 0) {
            // a little apart, nose to nose
            Vec3 d = along(mate.belly());
            if (d.length() > 2.4 && !reach(rasp, mate.belly().subtract(d.normalize().scale(1.7)), 0.5)) return;
            if (d.length() > 4 || rasp.face() != mate.face()) {
                end();
                return;
            }
        }
        switch (there++) {
            case 0 -> {
                rasp.turnTo(mate.belly());
                mate.turnTo(rasp.belly());
            }
            case 12, 104 -> flaunt(rasp);
            case 58, 116 -> flaunt(mate);
            case 164 -> {
                boolean beaten = rasp.getRandom().nextBoolean(); // whichever has had enough bolts, and the other is after it
                act = mate.company().act = Act.CHASE;
                chases = !beaten;
                mate.company().chases = beaten;
                tags = RaspConfig.tags();
                there = t = 0;
                ground = rasp.belly();
            }
            default -> { }
        }
    }

    /** It nods to {@code o}, up on its arms, and that one nods back: nothing comes of it. Returns whether both had time. Public for tests and films. */
    public boolean nod(Rasp o) {
        if (o == rasp || !idle() || !o.company().idle() || o.face() != rasp.face()) return false;
        join(Act.NOD, o);
        for (RaspCompany c : new RaspCompany[] {this, o.company()}) c.nodAt = c.rasp.tickCount + RaspConfig.showCooldown() / 2;
        return true;
    }

    private void nod() {
        if (there == 0) {
            Vec3 d = along(mate.belly());
            if (d.length() > 3 && !reach(rasp, mate.belly().subtract(d.normalize().scale(1.9)), 0.5)) return;
            if (d.length() > 5 || rasp.face() != mate.face()) {
                end();
                return;
            }
            rasp.turnTo(mate.belly());
            mate.turnTo(rasp.belly());
        }
        if (there++ == 14) {
            Antics.play(rasp, "nod_first", 104);
            Antics.play(mate, "nod_after", 104);
        }
        if (there > 122) end();
    }

    private static void flaunt(Rasp r) {
        r.triggerAnim(Anims.ACTION, "display");
    }

    private void chase() {
        Rasp hunter = chases ? rasp : mate, runner = chases ? mate : rasp;
        if (tags <= 0 || t > CHASE_MOST || hunter.distanceToSqr(runner) > 14 * 14) {
            flee(runner, hunter, 4);
            end();
            return;
        }
        there++; // since the last touch: a breath, a head start, and the other is after it
        double gap = hunter.belly().distanceTo(runner.belly());
        if (gap < 0.9 && there > HEAD_START) {
            tags--;
            there = 0;
            chases = !chases;
            mate.company().chases = !mate.company().chases;
            runner.halt();
            hunter.halt();
            runner.triggerAnim(Anims.ACTION, "startle");
            runner.playSound(ModSounds.RASP_STARTLE.get(), 0.4F, runner.getVoicePitch() * 1.2F);
            return;
        }
        if (runner.mode() == Rasp.LYING && (there == BREATH || there > HEAD_START && gap < 3.5 && rasp.getRandom().nextInt(8) == 0)) flee(runner, hunter, 2 + rasp.getRandom().nextInt(3));
        if (hunter.mode() == Rasp.LYING && there > HEAD_START) {
            Vec3 d = runner.belly().subtract(hunter.belly()), n = Vec3.atLowerCornerOf(hunter.face().getNormal());
            if (d.subtract(n.scale(d.dot(n))).length() < 0.6) hunter.run(hunter.alongAny(hunter.face()), 2); // round a corner from it
            else {
                tries = 0;
                reach(hunter, runner.belly(), 0.3);
            }
        }
    }

    /** Off with {@code who}: away from {@code from}, or back to where the chase began if it has gone far. */
    private void flee(Rasp who, Rasp from, int blocks) {
        Vec3 at = who.belly(), off = at.subtract(from.belly()), back = ground.subtract(at), way = who.alongAny(who.face());
        boolean far = back.length() > ROAM;
        for (int i = 0; i < 6 && (far ? way.dot(back) < 0.1 : way.dot(off) < -0.1); i++) way = who.alongAny(who.face());
        who.run(way, blocks);
    }

    // ---------------------------------------------------------------- dozing
    /** It lies down beside {@code o} (or alone) and both doze. Public for tests and films. */
    public boolean nap(@Nullable Rasp o) {
        if (!idle() || o != null && (o == rasp || !o.company().idle() || o.face() != rasp.face())) return false;
        join(Act.NAP, o);
        return true;
    }

    private void nap() {
        if (there == 0) {
            if (mate != null) {
                Vec3 side = normal().cross(mate.ahead()).normalize().scale(0.72);
                if (along(mate.belly()).dot(side) > 0) side = side.scale(-1); // the near side of it
                Vec3 bed = mate.belly().add(side);
                if (Rasp.holds(rasp.level(), bed, rasp.face()) && !reach(rasp, bed, 0.24)) return;
                rasp.turn(mate.ahead());
                mate.company().doze();
            }
            doze();
            there = 1;
        }
        if (t > RaspConfig.napTicks()) end();
    }

    private void doze() {
        asleep = true;
        rasp.setPose(Mind.DOZING);
        napAt = rasp.tickCount + RaspConfig.napTicks() + RaspConfig.napInterval() / 2;
    }

    // ---------------------------------------------------------------- what goes over
    private boolean lookUp() {
        if (rasp.tickCount < lookAt || Minds.terrorOver(rasp) == null) return false;
        lookAt = rasp.tickCount + 400;
        rasp.triggerAnim(Anims.ACTION, "look_up");
        return true;
    }
}
