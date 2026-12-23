package io.github.rowena151.endoverhaul.endfolk;

import io.github.rowena151.endoverhaul.combat.AttackTurns;
import io.github.rowena151.endoverhaul.combat.WindUp;
import io.github.rowena151.endoverhaul.config.EndFolkConfig;
import io.github.rowena151.endoverhaul.endfolk.Gestures.Gesture;
import io.github.rowena151.endoverhaul.pathing.DeadEnds;
import io.github.rowena151.endoverhaul.registry.ModEndFolk;
import io.github.rowena151.endoverhaul.fx.Stir;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;

/**
 * A foe it can't walk to (up on a pillar, across a gap, under a low roof) has a block thrown at them: it bends, tears one
 * out of the ground, heaves it over its head and throws. One it already carries it throws once in a fight as it is. Step
 * aside, raise a shield, or shoot at it: a dodge of its own breaks the throw off. The block lies where it lands.
 */
public final class HurlGoal extends Goal implements WindUp {
    private static final int THROW_TICKS = 13, RELEASE = 1, LOOK_EVERY = 20;
    private static final String RUBBLE = "endoverhaul.holds_rubble";
    private final EnderMan man;
    private int cooldown = 30, stuck, ticks, windup;
    private boolean lifting, thrown, rubble;
    /** The foe it has thrown what it carried at. */
    @Nullable private LivingEntity spent, prey;
    @Nullable private BlockPos hole;
    private Vec3 stood = Vec3.ZERO;

    public HurlGoal(EnderMan man) {
        this.man = man;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean windingUp() {
        return prey != null && ticks < windup + THROW_TICKS;
    }

    /** Test and film hook: it may throw at once. */
    public void ready() {
        cooldown = 0;
        stuck = 2;
        spent = null;
    }

    @Override
    public boolean canUse() {
        if (cooldown > 0) cooldown -= 2; // asked every other tick
        LivingEntity t = man.getTarget();
        if (t == null) {
            stuck = 0;
            spent = null;
            return false;
        }
        if (EndFolkConfig.hurlWindup() <= 0 || !EndermanArts.ours(man) || man.level().getDifficulty() == Difficulty.PEACEFUL) return false;
        boolean carries = man.getCarriedBlock() != null;
        // it costs a search, so only while a throw could come of it
        if (cooldown <= 40 && (man.tickCount + man.getId()) % LOOK_EVERY < 2 && man.distanceTo(t) < EndFolkConfig.hurlMax() + 6) stuck = reachable(t) ? 0 : Math.min(2, stuck + 1);
        if (cooldown > 0 || !man.onGround() || man.isInWater() || man.isPassenger() || !hits(t)) return false;
        if (stuck < 2 && !(carries && spent != t)) return false;
        if (!canThrowFrom(man.position(), t)) {
            // at the foot of what its foe stands on, say: it blinks to where it has a throw
            cooldown = stuck >= 2 && blinkBack(t) ? 6 : 40;
            return false;
        }
        hole = carries ? null : ground(t);
        if (!carries && hole == null) { // nothing here it could tear out
            cooldown = blinkBack(t) ? 6 : 40;
            return false;
        }
        return AttackTurns.claim(man, t, total(carries) + 10);
    }

    private static int total(boolean carries) {
        return carries ? Math.max(12, EndFolkConfig.hurlWindup() * 3 / 5) : EndFolkConfig.hurlWindup();
    }

    private static boolean hits(LivingEntity t) {
        return t.isAlive() && (!(t instanceof Player p) || !p.isSpectator() && !p.getAbilities().instabuild);
    }

    private boolean reachable(LivingEntity t) {
        if (man.isWithinMeleeAttackRange(t)) return true;
        // what it was told as it went for them a moment ago will do: a search costs a thousand blocks
        Path path = DeadEnds.lately(man, t, LOOK_EVERY);
        if (path == null) path = man.getNavigation().createPath(t, 0);
        return path != null && (path.canReach() || path.getEndNode() != null && path.getEndNode().asVec3().distanceToSqr(t.position()) < 6.25);
    }

    /** A block near its feet it can get its hands under: on the side of its foe if there is one. */
    @Nullable
    private BlockPos ground(LivingEntity t) {
        BlockPos feet = BlockPos.containing(man.getX(), man.getY() - 0.1, man.getZ()), best = null;
        double nearest = Double.MAX_VALUE;
        for (BlockPos p : BlockPos.betweenClosed(feet.offset(-1, 0, -1), feet.offset(1, 0, 1))) {
            BlockState s = man.level().getBlockState(p);
            if (p.equals(feet) || !s.is(EndermanArts.TEARS) || s.hasBlockEntity() || !s.isCollisionShapeFullBlock(man.level(), p) || !man.level().getBlockState(p.above()).isAir()) continue;
            double d = p.distToCenterSqr(t.getX(), p.getY(), t.getZ());
            if (d < nearest) {
                nearest = d;
                best = p.immutable();
            }
        }
        return best;
    }

    /** Where the block is as it leaves its hands: over its head, or before its face under a low roof. */
    private Vec3 start(Vec3 at) {
        Vec3 eye = at.add(0, man.getEyeHeight(), 0), up = at.add(0, 3.5 * man.getScale(), 0);
        return (sees(eye, up) ? up : eye).subtract(0, ModEndFolk.HURLED_BLOCK.get().getHeight() / 2, 0);
    }

    private static Vec3 flight(Vec3 from, LivingEntity t) {
        return aim(from, t.getBoundingBox().getCenter().subtract(0, ModEndFolk.HURLED_BLOCK.get().getHeight() / 2, 0), EndFolkConfig.hurlSpeed(), HurledBlock.GRAVITY);
    }

    private boolean sees(Vec3 from, Vec3 to) {
        return man.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, man)).getType() == HitResult.Type.MISS;
    }

    /** Whether a block thrown by it, standing at {@code at}, gets to {@code t} as it stands now: the flight is flown ahead. */
    private boolean canThrowFrom(Vec3 at, LivingEntity t) {
        double d = at.distanceTo(t.position());
        if (d < EndFolkConfig.hurlMin() || d > EndFolkConfig.hurlMax()) return false;
        Vec3 p = start(at), v = flight(p, t);
        AABB goal = t.getBoundingBox().inflate(0.3);
        for (int i = 0; i < 60; i++) {
            Vec3 to = p.add(v);
            Vec3 there = goal.contains(p) ? p : goal.clip(p, to).orElse(null);
            if (!sees(p, there == null ? to : there)) return false;
            if (there != null) return true;
            p = to;
            v = v.scale(0.99).add(0, -HurledBlock.GRAVITY, 0);
        }
        return false;
    }

    /** A blink to somewhere near it from which it can throw. */
    private boolean blinkBack(LivingEntity t) {
        double most = Math.min(12, EndFolkConfig.hurlMax() - 1), least = Math.min(6, most);
        for (int i = 0; i < 16; i++) {
            double way = man.getRandom().nextDouble() * Math.PI * 2, far = least + man.getRandom().nextDouble() * (most - least);
            BlockPos p = BlockPos.containing(t.getX() + Math.cos(way) * far, man.getY() + 3, t.getZ() + Math.sin(way) * far);
            if (!man.level().isLoaded(p)) continue;
            for (int down = 0; down < 6 && man.level().getBlockState(p.below()).isAir(); down++) p = p.below();
            Vec3 at = Vec3.atBottomCenterOf(p);
            if (!man.level().getBlockState(p.below()).is(EndermanArts.TEARS) || !man.level().noCollision(man, man.getDimensions(man.getPose()).makeBoundingBox(at)) || !canThrowFrom(at, t)) continue;
            var e = EventHooks.onEnderTeleport(man, at.x, at.y, at.z);
            if (e.isCanceled()) return false; // held where it is
            Vec3 from = man.position();
            if (!man.randomTeleport(e.getTargetX(), e.getTargetY(), e.getTargetZ(), true)) continue;
            man.getNavigation().stop();
            man.level().playSound(null, from.x, from.y, from.z, SoundEvents.ENDERMAN_TELEPORT, man.getSoundSource(), 1.0F, 1.0F);
            man.playSound(SoundEvents.ENDERMAN_TELEPORT, 1.0F, 1.0F);
            return true;
        }
        return false;
    }

    @Override
    public boolean canContinueToUse() {
        return prey != null && prey.isAlive() && ticks < windup + THROW_TICKS && man.position().distanceToSqr(stood) < 4 && (thrown || man.getTarget() == prey);
    }

    @Override
    public boolean isInterruptable() {
        return false;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        prey = man.getTarget();
        lifting = man.getCarriedBlock() != null;
        ticks = 0;
        thrown = rubble = false;
        windup = total(lifting);
        stood = man.position();
        man.getNavigation().stop();
        man.setDeltaMovement(0, man.getDeltaMovement().y, 0); // it came running, and would slide into the hole it tears
        Gestures.play(man, lifting ? Gesture.LIFT : Gesture.TEAR, windup);
        man.playSound(SoundEvents.ENDERMAN_STARE, 0.6F, 1.5F);
    }

    @Override
    public void tick() {
        if (prey == null || !(man.level() instanceof ServerLevel level)) return;
        man.getNavigation().stop();
        if (hole != null && ticks < windup * EndermanPose.OUT) man.getLookControl().setLookAt(Vec3.atCenterOf(hole));
        else man.getLookControl().setLookAt(prey, 40, 40);
        ticks++;
        int out = Math.round(windup * EndermanPose.OUT);
        if (hole != null) {
            BlockState s = level.getBlockState(hole);
            if (!s.is(EndermanArts.TEARS)) { // somebody was quicker
                stood = new Vec3(0, -10000, 0);
                return;
            }
            if (ticks > windup * EndermanPose.DOWN * 0.7F && ticks < out && ticks % 3 == 0) {
                dust(level, hole, s, 5);
                level.playSound(null, hole, s.getSoundType(level, hole, man).getHitSound(), SoundSource.HOSTILE, 0.8F, 0.6F);
            }
            if (ticks >= out) tear(level, s);
        }
        if (ticks == windup) Gestures.play(man, Gesture.THROW, THROW_TICKS);
        if (ticks == windup + RELEASE && !thrown) hurl(level);
    }

    private void tear(ServerLevel level, BlockState s) {
        rubble = !EventHooks.canEntityGrief(level, man);
        if (!rubble) level.removeBlock(hole, false);
        man.setCarriedBlock(s);
        if (rubble) man.getPersistentData().putBoolean(RUBBLE, true);
        dust(level, hole, s, 26);
        Stir.burst(level, Vec3.atBottomCenterOf(hole.above()), 0.2, 1.4, 0.5);
        level.playSound(null, hole, s.getSoundType(level, hole, man).getBreakSound(), SoundSource.HOSTILE, 1.4F, 0.6F);
        hole = null;
    }

    private static void drop(EnderMan man) {
        man.setCarriedBlock(null);
        man.getPersistentData().remove(RUBBLE);
    }

    /** Killed, or loaded back, with rubble over its head: that was never a block anyone could have. */
    static void dropRubble(EnderMan man) {
        if (man.getPersistentData().getBoolean(RUBBLE)) drop(man);
    }

    private static void dust(ServerLevel level, BlockPos p, BlockState s, int n) {
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, s), p.getX() + 0.5, p.getY() + 1.05, p.getZ() + 0.5, n, 0.35, 0.1, 0.35, 0.15);
    }

    private void hurl(ServerLevel level) {
        BlockState s = man.getCarriedBlock();
        if (s == null) return;
        thrown = true;
        HurledBlock b = new HurledBlock(level, man, s, rubble);
        b.setPos(start(man.position()));
        b.setDeltaMovement(flight(b.position(), prey));
        drop(man);
        spent = prey;
        level.addFreshEntity(b);
        man.playSound(SoundEvents.ENDERMAN_SCREAM, 0.8F, 1.2F);
        man.playSound(io.github.rowena151.endoverhaul.registry.ModSounds.ENDERMAN_HURL.get(), 1.2F, 1.0F);
    }

    /** The throw that comes down on {@code to}, {@code speed} blocks a tick over the ground. Pure. */
    public static Vec3 aim(Vec3 from, Vec3 to, double speed, double gravity) {
        Vec3 way = to.subtract(from);
        double flat = way.horizontalDistance(), ticks = Math.max(3, Math.max(flat, Math.abs(way.y) * 0.8) / speed);
        // it loses a hundredth of its speed a tick, as anything thrown does
        double drag = 0.99, run = (1 - Math.pow(drag, ticks)) / (1 - drag);
        double fall = gravity * (ticks - run) / (1 - drag);
        return new Vec3(way.x / run, (way.y + fall) / run, way.z / run);
    }

    @Override
    public void stop() {
        if (prey != null) AttackTurns.release(man, prey);
        if (ticks < windup + THROW_TICKS) Gestures.play(man, Gesture.NONE, 0);
        if (rubble && !thrown) dropRubble(man); // it tore nothing out: what it lifted only looked like a block
        cooldown = thrown ? EndFolkConfig.hurlCooldown() : EndFolkConfig.hurlCooldown() / 3;
        stuck = 0;
        prey = null;
        hole = null;
    }
}
