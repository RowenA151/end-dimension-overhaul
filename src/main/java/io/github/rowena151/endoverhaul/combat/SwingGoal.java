package io.github.rowena151.endoverhaul.combat;

import io.github.rowena151.endoverhaul.anim.Floored;
import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.config.MobCombatConfig;
import io.github.rowena151.endoverhaul.fray.Frays;
import io.github.rowena151.endoverhaul.fray.Strays;
import java.util.List;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;

/**
 * Melee you can read (2026-12-22), in place of vanilla's bite-on-touch: it closes in, waits for its turn
 * ({@link AttackTurns}), holds a wind-up, then commits: from there it no longer turns, steps in and strikes along that
 * line. Step aside, back off or raise a shield and it stumbles, open for a moment. While others attack, or between its
 * own blows, it prowls round its target at a distance, away from the nearest of its fellows, so a group surrounds you
 * and comes one after another. Another kind of creature in the way of the blow, or where it lands once its target is gone,
 * takes it instead ({@link Strays}).
 */
public class SwingGoal extends MeleeAttackGoal implements WindUp {
    private enum Phase { CLOSE, WINDUP, STRIKE, RECOVER }

    private static final ResourceLocation SCALE = ResourceLocation.fromNamespaceAndPath("endoverhaul", "swing");
    private final double speed;
    private final List<Swing> swings;
    private final long[] readyAt;
    private Phase phase = Phase.CLOSE;
    private int time, now;
    /** The strike clip of this attack has been sent off. */
    private boolean swung;
    /** The attack that led to the follow-up it makes now. */
    private int opener;
    @Nullable
    private LivingEntity aim;
    private float heading;
    /** Its eyes as it committed: its step may carry it right into whoever covers its target. */
    private Vec3 from = Vec3.ZERO;
    private int side = 1, sideFor;
    /** It sidesteps now: its sideways push must be taken off when it stops. */
    private boolean prowling;
    /** The blow it recovers from missed: nothing it does cuts that short. */
    private boolean stumbling;

    public SwingGoal(PathfinderMob mob, double speed, Swing... swings) {
        super(mob, speed, true);
        this.speed = speed;
        this.swings = List.of(swings);
        this.readyAt = new long[swings.length];
    }

    // ---- what a creature may change ----

    /** Is it able to strike now (not sprawled, frozen, dazed)? Turning false breaks off a wind-up. */
    protected boolean maySwing() {
        return true;
    }

    /** Would it go to {@code at} as it prowls? */
    protected boolean mayProwlTo(Vec3 at) {
        return true;
    }

    /** Plays a clip of its attack. */
    protected void clip(String name) {
        if (mob instanceof GeoEntity g) g.triggerAnim(Anims.ACTION, name);
    }

    /** Ticks after {@link #clip} before a player sees the clip move: a strike is sent off that much early. */
    protected int seenAfter() {
        return Anims.SEEN_AFTER;
    }

    /** Stops a clip of its attack (an attack broken off). */
    protected void stopClip(String name) {
        if (mob instanceof GeoEntity g) g.stopTriggeredAnim(Anims.ACTION, name);
    }

    // ---- goal ----

    @Override
    public boolean windingUp() {
        return phase == Phase.WINDUP || phase == Phase.STRIKE;
    }

    /** The clips its attacks play, for the test that each one is there. */
    public java.util.Set<String> clips() {
        java.util.Set<String> all = new java.util.TreeSet<>();
        for (Swing s : swings) java.util.stream.Stream.of(s.windupClip(), s.strikeClip(), s.missClip()).filter(java.util.Objects::nonNull).forEach(all::add);
        return all;
    }

    /** Is it striking: past turning, its blow about to land where it points? */
    public boolean committed() {
        return phase == Phase.STRIKE;
    }

    /** Is it stumbling or getting its breath after a blow? */
    public boolean recovering() {
        return phase == Phase.RECOVER;
    }

    @Override
    public boolean isInterruptable() {
        return !windingUp() && !(phase == Phase.RECOVER && stumbling && !mob.isInFluidType());
    }

    @Override
    public boolean canContinueToUse() {
        if (windingUp()) return maySwing() && fair(aim) && mob.getTarget() == aim;
        return super.canContinueToUse();
    }

    private boolean fair(@Nullable LivingEntity t) {
        return t != null && t.isAlive() && t.level() == mob.level() && mob.canAttack(t);
    }

    @Override
    public void start() {
        super.start();
        phase = Phase.CLOSE;
    }

    @Override
    public void stop() {
        if (windingUp() && aim != null) {
            Swing s = swings.get(now);
            if (phase == Phase.WINDUP && swung) stopClip(s.strikeClip());
            else if (phase == Phase.WINDUP && s.windupClip() != null) stopClip(s.windupClip());
            AttackTurns.release(mob, aim);
        }
        phase = Phase.CLOSE;
        aim = null;
        super.stop();
        endProwl(); // or it slides on sideways, over an edge if there is one
    }

    @Override
    public void tick() {
        LivingEntity t = mob.getTarget();
        if (t == null) return;
        switch (phase) {
            case CLOSE -> {
                if (!Floored.helpless(mob)) close(t);
            }
            case WINDUP -> windUp();
            case STRIKE -> strike();
            case RECOVER -> {
                hold();
                if (--time <= 0) {
                    phase = Phase.CLOSE;
                    stumbling = false;
                    mob.getNavigation().moveTo(t, speed);
                }
            }
        }
    }

    /** Vanilla's bite on touch: never. */
    @Override
    protected void checkAndPerformAttack(LivingEntity target) {}

    // ---- closing in ----

    private void close(LivingEntity t) {
        long time = mob.level().getGameTime();
        double gap = gap(mob, t);
        boolean seen = mob.getSensing().hasLineOfSight(t), may = maySwing(), soon = false;
        for (int i = 0; i < swings.size(); i++) {
            Swing s = swings.get(i);
            if (s.followUp()) continue;
            Blow b = s.blow().get();
            if (readyAt[i] - time <= 6) soon |= b.min() <= 0;
            if (readyAt[i] > time || gap < b.min() || gap > b.reach() || !may || !seen || rise(mob, t) > MobCombatConfig.rise()) continue;
            if (!AttackTurns.claim(mob, t, b.windup() + s.lead())) continue;
            begin(i, t);
            return;
        }
        // Its turn is far off (others are at it, or it has just struck): it prowls instead of pushing in.
        boolean open = AttackTurns.open(mob, t);
        double ring = open ? MobCombatConfig.breather() : MobCombatConfig.ringRadius();
        if (seen && (!open || !soon) && gap < ring + 1.5 && mob.onGround() && Math.abs(t.getY() - mob.getY()) < 2) {
            prowl(t, gap, ring);
            return;
        }
        if (prowling) { // straight in, at once
            endProwl();
            mob.getNavigation().moveTo(t, speed);
        }
        if (gap < 0.3 && seen && rise(mob, t) <= MobCombatConfig.rise()) { // close enough: it needn't shove
            mob.getNavigation().stop();
            mob.getLookControl().setLookAt(t, 30.0F, 30.0F);
            return;
        }
        super.tick();
    }

    /** Sidesteps round {@code t} about {@code ring} blocks off, facing it, on the side with fewest of its fellows. */
    private void prowl(LivingEntity t, double gap, double ring) {
        mob.getNavigation().stop();
        mob.getLookControl().setLookAt(t, 30.0F, 30.0F);
        mob.lookAt(t, 20.0F, 30.0F);
        if (--sideFor <= 0) {
            sideFor = 15 + mob.getRandom().nextInt(25);
            side = freeSide(t);
        }
        prowling = true;
        Vec3 in = t.position().subtract(mob.position()).multiply(1, 0, 1).normalize();
        Vec3 on = mob.position().add(new Vec3(in.z, 0, -in.x).scale(side * 0.8));
        if (!mayProwlTo(on) || !ground(mob, on)) { // an edge, or somewhere it shuns: the other way round
            side = -side;
            hold();
            return;
        }
        float pace = (float) MobCombatConfig.prowlSpeed(), ahead = gap > ring + 0.4 ? pace * 1.4F : gap < ring - 0.4 ? -pace * 1.6F : 0;
        mob.getMoveControl().strafe(ahead, pace * side);
    }

    private void endProwl() {
        if (!prowling) return;
        prowling = false;
        mob.setXxa(0);
        mob.setZza(0);
    }

    private int freeSide(LivingEntity t) {
        Entity near = null;
        double best = 9;
        for (PathfinderMob m : mob.level().getEntitiesOfClass(PathfinderMob.class, mob.getBoundingBox().inflate(3), e -> e != mob && e.getTarget() == t)) {
            double d = m.distanceToSqr(mob);
            if (d < best) {
                best = d;
                near = m;
            }
        }
        if (near == null) return mob.getRandom().nextBoolean() ? 1 : -1;
        Vec3 in = t.position().subtract(mob.position()), to = near.position().subtract(mob.position());
        return in.x * to.z - in.z * to.x > 0 ? 1 : -1; // a fellow on its right: go left (+ strafes left)
    }

    // ---- the attack ----

    private void begin(int i, LivingEntity t) {
        prowling = false;
        now = i;
        aim = t;
        Swing s = swings.get(i);
        phase = Phase.WINDUP;
        time = s.blow().get().windup();
        hold();
        swung = false;
        if (time <= seenAfter()) swing(s);
        else if (s.windupClip() != null) clip(s.windupClip());
        if (time > 0) sound(s.windupSound());
        if (time <= 0) commit();
    }

    private void windUp() {
        hold();
        mob.getLookControl().setLookAt(aim, 40.0F, 40.0F);
        heading = Mth.approachDegrees(mob.yBodyRot, yawTo(aim), 20.0F);
        face();
        Swing s = swings.get(now);
        mark(s, s.lead() + time);
        if (--time <= seenAfter()) swing(s);
        if (time <= 0) commit();
    }

    /** Sends the strike clip off, early by the time a client needs to show it: until then it holds the wind-up. */
    private void swing(Swing s) {
        if (swung) return;
        swung = true;
        clip(s.strikeClip());
    }

    /** From here it goes where it is pointed. */
    private void commit() {
        Swing s = swings.get(now);
        Blow b = s.blow().get();
        phase = Phase.STRIKE;
        time = s.lead();
        heading = yawTo(aim);
        from = mob.getEyePosition();
        face();
        sound(s.strikeSound());
        double step = Math.min(b.step(), gap(mob, aim) + 0.2);
        Vec3 dir = ahead();
        // ground friction takes a push of v about 2.2 v along; never off a ledge
        if (step > 0 && mob.onGround() && ground(mob, mob.position().add(dir.scale(step + mob.getBbWidth() / 2))))
            mob.setDeltaMovement(mob.getDeltaMovement().add(dir.scale(step * 0.45)));
        if (time <= 0) land();
    }

    private void strike() {
        hold();
        face();
        mark(swings.get(now), time);
        if (--time <= 0) land();
    }

    private void land() {
        Swing s = swings.get(now);
        Blow b = s.blow().get();
        LivingEntity t = aim;
        cameDown(s);
        boolean hit = maySwing() && fair(t) && meets(s, b, t) && mob.getSensing().hasLineOfSight(t);
        LivingEntity inTheWay = hit && !s.line() ? Strays.between(mob, from, t) : null;
        if (inTheWay != null) { // it hid behind another
            blow(mob, inTheWay, b.damage());
            hit = false;
        } else if (hit) {
            boolean shield = t.isDamageSourceBlocked(mob.damageSources().mobAttack(mob));
            blow(mob, t, b.damage());
            hit = !shield; // the shield takes it, and it staggers
            if (s.line()) strays(s, b, t);
        } else if (maySwing()) strays(s, b, t);
        long at = mob.level().getGameTime();
        if (hit && s.then() >= 0 && fair(t) && gap(mob, t) <= swings.get(s.then()).blow().get().reach() + 1.0) {
            Swing next = swings.get(s.then());
            if (AttackTurns.claim(mob, t, next.blow().get().windup() + next.lead())) { // unless another's blow falls just then
                opener = now;
                begin(s.then(), t);
                return;
            }
        }
        AttackTurns.release(mob, t);
        phase = Phase.RECOVER;
        time = hit ? b.recover() : b.miss();
        stumbling = !hit;
        int first = s.followUp() ? opener : now; // a follow-up leaves the cooldown to the blow that led to it
        readyAt[first] = at + time + Frays.pace(mob, t, swings.get(first).blow().get().cooldown()) + mob.getRandom().nextInt(6);
        if (!hit && s.missClip() != null) clip(s.missClip());
        missedOrHit(hit);
    }

    /** Is {@code t} where this blow falls? */
    private boolean meets(Swing s, Blow b, LivingEntity t) {
        return gap(mob, t) <= b.reach() && rise(mob, t) <= MobCombatConfig.rise() && (s.line() ? inStrip(t) : inArc(t));
    }

    /** The blow went past {@code t}, or down along a line: whoever else is there takes it, all of them on a line, else the nearest. */
    private void strays(Swing s, Blow b, LivingEntity t) {
        for (LivingEntity e : Strays.in(mob, t, mob.getBoundingBox().inflate(b.reach(), MobCombatConfig.rise(), b.reach()))) {
            if (!meets(s, b, e)) continue;
            blow(mob, e, b.damage());
            if (!s.line()) return;
        }
    }

    /** Called on the tick {@code s} comes down, whether or not it hits anyone: for what it does to the ground. */
    protected void cameDown(Swing s) {
        if (s.line() && mob.level() instanceof ServerLevel sl) Effort.lash(sl, mob.position(), ahead(), s.blow().get().reach() + mob.getBbWidth() / 2);
    }

    /** Called once each attack is over: did it land? */
    protected void missedOrHit(boolean hit) {}

    /** {@code mob}'s own melee hit, {@code scale} times as strong. */
    public static void blow(PathfinderMob mob, LivingEntity t, double scale) {
        AttributeInstance a = mob.getAttribute(Attributes.ATTACK_DAMAGE);
        if (a != null && scale != 1) a.addOrUpdateTransientModifier(new AttributeModifier(SCALE, scale - 1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        try {
            mob.doHurtTarget(t);
        } finally {
            if (a != null) a.removeModifier(SCALE);
        }
    }

    // ---- small things ----

    private void hold() {
        mob.getNavigation().stop();
        mob.setZza(0);
        mob.setXxa(0);
    }

    private void face() {
        mob.setYRot(heading);
        mob.setYBodyRot(heading);
        if (phase == Phase.STRIKE) {
            Vec3 at = mob.getEyePosition().add(ahead().scale(3));
            mob.getLookControl().setLookAt(at.x, aim == null ? at.y : aim.getEyeY(), at.z, 40.0F, 40.0F);
        }
    }

    private Vec3 ahead() {
        return Vec3.directionFromRotation(0, heading);
    }

    private float yawTo(Entity t) {
        return (float) (Mth.atan2(t.getZ() - mob.getZ(), t.getX() - mob.getX()) * Mth.RAD_TO_DEG) - 90.0F;
    }

    private boolean inArc(LivingEntity t) {
        Vec3 to = new Vec3(t.getX() - mob.getX(), 0, t.getZ() - mob.getZ());
        return to.lengthSqr() < 0.04 || to.normalize().dot(ahead()) >= Math.cos(Math.toRadians(MobCombatConfig.arc() / 2));
    }

    /** In the line of a blow that is brought down along one, or partly in it: it lands there and nowhere else. */
    private boolean inStrip(LivingEntity t) {
        Vec3 to = new Vec3(t.getX() - mob.getX(), 0, t.getZ() - mob.getZ()), dir = ahead();
        return to.dot(dir) > -0.2 && Math.abs(to.x * dir.z - to.z * dir.x) <= (stripWidth() + t.getBbWidth()) / 2;
    }

    private double stripWidth() {
        return Math.max(0.9, mob.getBbWidth());
    }

    /** Each tick of an attack until its blow lands, {@code left} ticks from now: what shows that it comes. */
    protected void mark(Swing s, int left) {
        if (!s.line() || !(mob.level() instanceof ServerLevel sl)) return;
        // sparks run into the arm it holds back, and its feet dig in as it is about to let go
        Vec3 arm = mob.position().add(0, mob.getBbHeight() * 0.62, 0).subtract(ahead().scale(0.6));
        if (left > s.lead()) Effort.gather(sl, mob.getRandom(), arm, 1.8, 4);
        else Effort.scuff(sl, mob, ahead(), 3);
    }

    private void sound(@Nullable Supplier<SoundEvent> s) {
        if (s != null) mob.playSound(s.get(), 1.0F, mob.getVoicePitch());
    }

    /** Is there ground within two blocks under {@code at}? */
    static boolean ground(Entity e, Vec3 at) {
        BlockPos p = BlockPos.containing(at.x, at.y + 0.2, at.z);
        for (int i = 0; i < 3; i++) {
            BlockPos q = p.below(i);
            if (!e.level().getBlockState(q).getCollisionShape(e.level(), q).isEmpty()) return true;
        }
        return false;
    }

    /** Blocks between the sides of two hitboxes (0: they touch or overlap, seen from above). */
    public static double gap(Entity a, Entity b) {
        AABB p = a.getBoundingBox(), q = b.getBoundingBox();
        double x = Math.max(0, Math.max(p.minX - q.maxX, q.minX - p.maxX)), z = Math.max(0, Math.max(p.minZ - q.maxZ, q.minZ - p.maxZ));
        return Math.sqrt(x * x + z * z);
    }

    /** Blocks between the top of one hitbox and the bottom of the other (0: level with each other). */
    static double rise(Entity a, Entity b) {
        AABB p = a.getBoundingBox(), q = b.getBoundingBox();
        return Math.max(0, Math.max(p.minY - q.maxY, q.minY - p.maxY));
    }
}
