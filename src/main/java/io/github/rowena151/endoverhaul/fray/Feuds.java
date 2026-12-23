package io.github.rowena151.endoverhaul.fray;

import io.github.rowena151.endoverhaul.aberrant.Aberrant;
import io.github.rowena151.endoverhaul.combat.Effort;
import io.github.rowena151.endoverhaul.config.FrayConfig;
import io.github.rowena151.endoverhaul.mixin.EnderManTeleportInvoker;
import io.github.rowena151.endoverhaul.pinstone.Dodge;
import io.github.rowena151.endoverhaul.pond.TearCube;
import io.github.rowena151.endoverhaul.registry.ModBoneShoals;
import io.github.rowena151.endoverhaul.registry.ModCaves;
import io.github.rowena151.endoverhaul.registry.ModPeeled;
import io.github.rowena151.endoverhaul.registry.ModShellless;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/**
 * Quarrels of creatures that share a place and can't stand each other (Rowen 2026-12-23: "fighting is fleshed out"), with
 * nobody setting them on: they stop and face each other, one goes for the other, and at {@code yieldHealth} the loser gives
 * way and runs. Nobody dies of it, so no place is emptied by it; a player who hits either makes it an ordinary fight.
 */
public final class Feuds {
    private Feuds() {}

    /** @param who begins it  @param range blocks within which it minds {@code whom} */
    public record Row(EntityType<? extends Mob> who, EntityType<? extends Mob> whom, int range) {}

    @Nullable private static List<Row> rows;

    public static List<Row> rows() {
        if (rows == null) rows = List.of(
                // it is made of water, and water burns them
                new Row(EntityType.ENDERMAN, ModTearPond.TEAR_CUBE.get(), 8),
                new Row(ModPeeled.PEELED.get(), ModTearPond.TEAR_CUBE.get(), 8),
                // a head is nearly a shell
                new Row(ModShellless.SHELLLESS.get(), EntityType.ENDERMAN, 10),
                // too near its dark, too near its house
                new Row(ModCaves.SEAM_CRAWLER.get(), EntityType.ENDERMAN, 8),
                new Row(ModBoneShoals.KNUCKLEBONE.get(), EntityType.ENDERMAN, 4));
        return rows;
    }

    static void onJoin(EntityJoinLevelEvent e) {
        if (e.getLevel().isClientSide || !(e.getEntity() instanceof PathfinderMob m)) return;
        for (Row r : rows()) if (r.who == m.getType()) m.goalSelector.addGoal(4, new Square(m, r));
    }

    /** {@code a} goes for {@code b} in a quarrel, at once. False if it won't. */
    public static boolean begin(Mob a, Mob b) {
        if (!Frays.takesUp(a, b)) return false;
        Grudge his = Frays.of(a), hers = Frays.of(b);
        his.feud = b;
        hers.feud = a;
        his.mend = hers.mend = 0;
        his.feudAt = hers.feudAt = a.level().getGameTime() + FrayConfig.feudRest();
        Frays.begin(a, b);
        Frays.busy(b); // it may never be struck, and must not hold on to this
        if (his.foe == b) return true;
        his.feud = hers.feud = null;
        return false;
    }

    /** Is {@code m} in a quarrel now? */
    public static boolean feuding(Mob m) {
        Grudge g = Frays.peek(m);
        return g != null && g.feud != null;
    }

    /** Does {@code m} stand before one it is about to go for? */
    public static boolean squaring(Mob m) {
        return m.goalSelector.getAvailableGoals().stream().anyMatch(g -> g.isRunning() && g.getGoal() instanceof Square);
    }

    /** A player broke in: from here it is a fight like any other, for both. */
    static void off(Mob m) {
        Grudge g = Frays.of(m);
        for (Mob o : new Mob[] {g.feud, g.shunned}) if (Frays.peek(o) instanceof Grudge his) {
            if (his.feud == m) his.feud = null;
            if (his.fled == m) his.fled = null;
        }
        g.feud = g.fled = null;
        g.mend = 0; // no getting well again while you fight it
    }

    /** Do these two quarrel, or has one only just given way? Whoever else is about stays out of it. */
    public static boolean between(Mob a, Entity b) {
        return b instanceof Mob o && (Frays.peek(a) instanceof Grudge g && g.feud == o || settled(a, o));
    }

    /** Is it in a quarrel, or running from one? */
    static boolean quarrelsome(Mob m) {
        return Frays.peek(m) instanceof Grudge g && (g.feud != null || g.fled != null);
    }

    /** Is there ground to land on where a knock from ({@code x}, {@code z}) would carry it? */
    static boolean groundBehind(Mob m, double x, double z) {
        Vec3 way = new Vec3(-x, 0, -z).normalize();
        for (int i = 1; i <= 3; i++) {
            BlockPos p = BlockPos.containing(m.getX() + way.x * i, m.getY(), m.getZ() + way.z * i);
            boolean ground = false;
            for (int down = 0; down <= 4 && !ground; down++) ground = m.level().getBlockState(p.below(down)).blocksMotion();
            if (!ground) return false;
        }
        return true;
    }

    /** Has one of the two only just given way to the other? */
    static boolean settled(Mob a, Mob b) {
        Grudge his = Frays.peek(a), hers = Frays.peek(b);
        return his != null && his.fled == b || hers != null && hers.fled == a;
    }

    /** Neither kills the other. */
    static void onHurt(LivingDamageEvent.Pre e) {
        if (!(e.getEntity() instanceof Mob v) || !(e.getSource().getEntity() instanceof Mob a) || Frays.peek(v) == null || Frays.of(v).feud != a && !settled(v, a)) return;
        e.setNewDamage(FrayRules.spared(e.getNewDamage(), v.getHealth()));
        Frays.of(v).mend += e.getNewDamage();
    }

    /** {@code a}'s blow has landed on {@code v}: does it give way? */
    static void struck(Mob v, Mob a) {
        Grudge g = Frays.peek(v);
        if (g == null || g.feud != a || !FrayRules.yields(v.getHealth(), v.getMaxHealth(), FrayConfig.feudYield())) return;
        Grudge his = Frays.of(a);
        Frays.end(a, his);
        Frays.end(v, g);
        long now = v.level().getGameTime();
        // done with each other for as long as neither quarrels: also one that never got to strike back
        g.shunned = a;
        his.shunned = v;
        g.shunUntil = his.shunUntil = now + FrayConfig.feudRest();
        g.fled = a;
        g.fleeUntil = now + 100;
        a.playAmbientSound();
        if (a.level() instanceof ServerLevel level) Effort.thump(level, a, 16);
        if (v instanceof EnderMan m) blinkOff(m, a);
        Frays.busy(v);
        Frays.busy(a);
    }

    /** What is left to do after a quarrel: run, and get over it. False once it has. */
    static boolean after(Mob m, Grudge g, long now) {
        if (g.feud != null && (g.foe == null && (Frays.peek(g.feud) == null || Frays.of(g.feud).foe != m) || !g.feud.isAlive() || g.feud.isRemoved())) g.feud = null; // it came to nothing
        if (g.feud != null) return true;
        if (g.fled != null && now < g.fleeUntil && m.getTarget() == null) {
            if (m instanceof TearCube c && c.onGround() && now % 12 == 0 && c.distanceToSqr(g.fled) < 12 * 12) hopOff(c, g.fled);
            if (m instanceof PathfinderMob p && (now % 10 == 0 || p.getNavigation().isDone()) && p.distanceToSqr(g.fled) < 20 * 20
                    && DefaultRandomPos.getPosAway(p, 14, 6, g.fled.position()) instanceof Vec3 to) p.getNavigation().moveTo(to.x, to.y, to.z, 1.35);
        } else g.fled = null;
        int every = FrayConfig.feudMend();
        if (every <= 0 || m.getHealth() >= m.getMaxHealth()) g.mend = 0;
        if (g.mend > 0 && now % every == 0) {
            m.heal(1);
            g.mend--;
        }
        return g.fled != null || g.mend > 0;
    }

    /** A cube finds no paths: it hops straight off, where there is ground to come down on. */
    private static void hopOff(TearCube c, Mob from) {
        Vec3 off = c.position().subtract(from.position()).multiply(1, 0, 1).normalize();
        for (int i = 1; i <= 4; i++) {
            BlockPos p = BlockPos.containing(c.getX() + off.x * i, c.getY() - 0.5, c.getZ() + off.z * i);
            if (!c.level().getBlockState(p).blocksMotion()) return;
        }
        c.setDeltaMovement(off.x * 0.4, 0.42, off.z * 0.4);
        c.hasImpulse = true;
    }

    /** An Enderman gives way in its own manner. */
    private static void blinkOff(EnderMan m, Mob from) {
        if (m instanceof Aberrant || !Dodge.can(m, null)) return;
        for (int i = 0; i < 8; i++)
            if (DefaultRandomPos.getPosAway(m, 14, 5, from.position()) instanceof Vec3 to && ((EnderManTeleportInvoker) m).endoverhaul$teleport(to.x, to.y, to.z)) return;
    }

    /** Stops before one it can't stand, faces it for a while, then goes for it. */
    static final class Square extends Goal {
        private final PathfinderMob mob;
        private final Row row;
        @Nullable private Mob other, asked;
        private int t;

        Square(PathfinderMob mob, Row row) {
            this.mob = mob;
            this.row = row;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private static boolean calm(Mob m) {
            Grudge g = Frays.peek(m);
            return m.isAlive() && m.getTarget() == null && m.hurtTime == 0 && !m.isNoAi() && !m.isBaby() && !m.isPassenger() && !m.isVehicle() && m.getPose() != Pose.SITTING
                    && !m.isPersistenceRequired() && !Strays.kept(m) && !Frays.dazzled(m) && m.getHealth() > m.getMaxHealth() * 0.75
                    && (g == null || g.foe == null && g.feud == null && m.level().getGameTime() >= g.feudAt);
        }

        @Override
        public boolean canUse() {
            if (asked != null) {
                other = asked;
                asked = null;
                return true;
            }
            int every = FrayConfig.feudEvery();
            if (every <= 0 || mob.getServer() instanceof GameTestServer || // the tests set them on each other themselves
                     mob.getRandom().nextInt(reducedTickDelay(every)) != 0 || mob.level().getDifficulty() == Difficulty.PEACEFUL || !calm(mob)
                    || !mob.level().hasNearbyAlivePlayer(mob.getX(), mob.getY(), mob.getZ(), FrayConfig.feudWatched())) return false;
            other = mob.level().getEntitiesOfClass(Mob.class, mob.getBoundingBox().inflate(row.range, 3, row.range), o -> o.getType() == row.whom && calm(o)
                    && Frays.fights(o) && Frays.takesUp(mob, o) && mob.hasLineOfSight(o)).stream().min(java.util.Comparator.comparingDouble(mob::distanceToSqr)).orElse(null);
            return other != null;
        }

        @Override
        public boolean canContinueToUse() {
            return other != null && other.isAlive() && mob.getTarget() == null && other.getTarget() == null && mob.hurtTime == 0 && other.hurtTime == 0 && other.distanceToSqr(mob) < 16 * 16;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            t = 0;
            mob.getNavigation().stop();
        }

        @Override
        public void tick() {
            if (other == null) return; // begun already; the goal is asked whether to go on only every other tick
            int stare = FrayConfig.feudStare();
            face(mob, other);
            if (t >= 12) face(other, mob); // it takes a moment to notice
            if (t == 4) mob.playAmbientSound();
            if (t == 20) other.playAmbientSound();
            if (t >= stare - 12 && mob.onGround() && mob.level() instanceof ServerLevel level)
                Effort.scuff(level, mob, other.position().subtract(mob.position()).multiply(1, 0, 1).normalize(), 3); // its feet dig in
            if (t++ < stare) return;
            Feuds.begin(mob, other);
            other = null;
        }

        private static void face(Mob m, Entity at) {
            m.getNavigation().stop();
            m.getLookControl().setLookAt(at, 20, 40);
            float yaw = (float) (net.minecraft.util.Mth.atan2(at.getZ() - m.getZ(), at.getX() - m.getX()) * net.minecraft.util.Mth.RAD_TO_DEG) - 90;
            m.setYRot(net.minecraft.util.Mth.approachDegrees(m.getYRot(), yaw, 12));
        }

        @Override
        public void stop() {
            other = null;
        }
    }

    /** {@code who} squares up to {@code with} at the next chance it gets. For tests and films. */
    public static boolean square(PathfinderMob who, Mob with) {
        for (var g : who.goalSelector.getAvailableGoals()) if (g.getGoal() instanceof Square s && s.row.whom == with.getType()) {
            s.asked = with;
            return true;
        }
        return false;
    }
}
