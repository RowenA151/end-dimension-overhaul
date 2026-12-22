package io.github.rowena151.endoverhaul.alive;

import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.boneshoals.Knucklebone;
import io.github.rowena151.endoverhaul.brewer.EndBrewer;
import io.github.rowena151.endoverhaul.config.MobLifeConfig;
import io.github.rowena151.endoverhaul.entity.Vaulter;
import io.github.rowena151.endoverhaul.pond.TearCube;
import io.github.rowena151.endoverhaul.prey.ChorusMoth;
import io.github.rowena151.endoverhaul.registry.ModBoneShoals;
import io.github.rowena151.endoverhaul.registry.ModBrewer;
import io.github.rowena151.endoverhaul.registry.ModCaves;
import io.github.rowena151.endoverhaul.registry.ModCrawlers;
import io.github.rowena151.endoverhaul.registry.ModCustodian;
import io.github.rowena151.endoverhaul.registry.ModGrazers;
import io.github.rowena151.endoverhaul.registry.ModPeeled;
import io.github.rowena151.endoverhaul.registry.ModPrey;
import io.github.rowena151.endoverhaul.registry.ModShellless;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModVaulters;
import io.github.rowena151.endoverhaul.crawler.SeamCrawler;
import java.util.EnumSet;
import java.util.List;
import java.util.function.BiPredicate;
import javax.annotation.Nullable;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.phys.Vec3;

/**
 * What creatures of different kinds do when they meet (Rowen 2026-12-22: more between creatures, the most unique of it
 * between those that seldom meet). One row a pair; the rarer the meeting, the likelier something comes of it, so
 * somebody who comes on such a pair sees it. Nobody is hurt, and nothing is gained by it.
 */
public final class Encounters {
    private Encounters() {}

    /** One act: ticked every tick until it says it is over. {@code t} counts from the start. */
    private interface Act {
        boolean tick(Meet g, PathfinderMob me, LivingEntity o, int t);
    }

    /**
     * @param range blocks within which {@code who} notices {@code whom}
     * @param every about how many ticks near one before it begins: long for pairs that share a biome, short for a rare meeting
     */
    public record Row(String name, EntityType<?> who, EntityType<?> whom, int range, int every, BiPredicate<PathfinderMob, LivingEntity> when, Act act) {}

    @Nullable private static List<Row> rows;

    public static List<Row> rows() {
        if (rows == null) rows = List.of(
                // neighbours
                new Row("wake", ModPrey.SCUTTER.get(), ModGrazers.BREATH_GRAZER.get(), 14, 700, (a, b) -> true, Encounters::wake),
                new Row("orbs", ModPrey.CHORUS_MOTH.get(), ModGrazers.BREATH_GRAZER.get(), 14, 500, (a, b) -> !((ChorusMoth) a).resting(), Encounters::circle),
                new Row("brew", ModPrey.CHORUS_MOTH.get(), ModBrewer.END_BREWER.get(), 12, 200, (a, b) -> !((ChorusMoth) a).resting() && ((EndBrewer) b).state() == EndBrewer.BREWING, Encounters::circle),
                new Row("creep", ModCrawlers.CHORUS_CRAWLER.get(), ModPrey.CHORUS_MOTH.get(), 9, 300, (a, b) -> ((ChorusMoth) b).resting() && Math.abs(b.getY() - a.getY()) < 3, Encounters::creep),
                // in the Overworld, where somebody has brought one
                new Row("nose", EntityType.FOX, ModPrey.SCUTTER.get(), 12, 200, (a, b) -> !b.isBaby() && !a.isSleeping(), Encounters::nose),
                new Row("stalk", EntityType.CAT, ModPrey.CHORUS_MOTH.get(), 10, 120, (a, b) -> !((net.minecraft.world.entity.animal.Cat) a).isInSittingPose() && ((ChorusMoth) b).resting() && Math.abs(b.getY() - a.getY()) < 3, Encounters::creep),
                new Row("race", EntityType.DOLPHIN, io.github.rowena151.endoverhaul.registry.ModWaterKin.TIDERAY.get(), 14, 200, (a, b) -> a.isInWater() && b.isInWater(), Encounters::race),
                // seldom met
                new Row("vault", ModVaulters.VAULTER.get(), ModGrazers.BREATH_GRAZER.get(), 14, 160, (a, b) -> !a.isBaby() && !((Vaulter) a).isTame() && b.getY() - a.getY() < 3, Encounters::vault),
                new Row("pounce", ModVaulters.VAULTER.get(), ModTearPond.TEAR_CUBE.get(), 10, 80, (a, b) -> a.isBaby() && ((TearCube) b).getSize() == 1, Encounters::pounce),
                // hardly ever
                new Row("regard", ModPeeled.PEELED.get(), EntityType.ENDERMAN, 16, 60, (a, b) -> ((EnderMan) b).getTarget() == null, Encounters::regard),
                new Row("remember", ModCustodian.CUSTODIAN.get(), ModPeeled.PEELED.get(), 16, 40, (a, b) -> ((EnderMan) b).getTarget() == null, Encounters::regard),
                new Row("shell", ModShellless.SHELLLESS.get(), EntityType.SHULKER, 14, 60, (a, b) -> !a.isPassenger(), Encounters::shell),
                new Row("house", ModShellless.SHELLLESS.get(), ModBoneShoals.KNUCKLEBONE.get(), 14, 60, (a, b) -> !a.isPassenger() && !((Knucklebone) b).moving(), Encounters::shell),
                new Row("prod", ModCaves.SEAM_CRAWLER.get(), ModBoneShoals.KNUCKLEBONE.get(), 12, 120, (a, b) -> Math.abs(b.getY() - a.getY()) < 3 && !((Knucklebone) b).moving() && ((Knucklebone) b).getTarget() == null, Encounters::prod));
        return rows;
    }

    static void give(PathfinderMob mob) {
        for (Row r : rows()) if (r.who == mob.getType()) mob.goalSelector.addGoal(4, new Meet(mob, r));
    }

    /** The meeting {@code name} between {@code a} and {@code b} begins at the next chance {@code a} gets. For tests and films. */
    public static boolean ask(PathfinderMob a, String name, LivingEntity b) {
        for (var g : a.goalSelector.getAvailableGoals()) if (g.getGoal() instanceof Meet m && m.row.name.equals(name)) {
            m.asked = b;
            return true;
        }
        return false;
    }

    /** Whether {@code a} is at the meeting {@code name}. */
    public static boolean at(PathfinderMob a, String name) {
        return a.goalSelector.getAvailableGoals().stream().anyMatch(g -> g.isRunning() && g.getGoal() instanceof Meet m && m.row.name.equals(name));
    }

    static final class Meet extends Goal {
        private final PathfinderMob mob;
        private final Row row;
        @Nullable private LivingEntity other, asked;
        private int t, ready;
        /** An act's own count: when it got there, how often it has done its thing. */
        int there, times;

        Meet(PathfinderMob mob, Row row) {
            this.mob = mob;
            this.row = row;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        private boolean idle() {
            Mind m = Minds.of(mob);
            return m != null ? m.free() && !m.dozing() && m.friend == null && m.chase == null
                    : mob.isAlive() && mob.getTarget() == null && mob.hurtTime == 0 && !mob.isPassenger() && !mob.isVehicle() && !mob.isLeashed() && !Mind.tempted(mob);
        }

        private boolean fits(LivingEntity o) {
            return o.isAlive() && o.level() == mob.level() && !o.isInvisible() && row.when.test(mob, o);
        }

        @Override
        public boolean canUse() {
            if (asked != null) {
                other = asked;
                asked = null;
                return idle() && fits(other);
            }
            double often = MobLifeConfig.encounterRate();
            if (often <= 0 || mob.tickCount < ready || mob.getRandom().nextInt(Math.max(1, reducedTickDelay((int) (row.every / often)))) != 0 || !idle()) return false;
            other = null;
            double best = row.range * row.range;
            for (LivingEntity o : mob.level().getEntitiesOfClass(LivingEntity.class, mob.getBoundingBox().inflate(row.range), e -> e.getType() == row.whom)) {
                double d = o.distanceToSqr(mob);
                if (d < best && fits(o) && mob.hasLineOfSight(o)) {
                    other = o;
                    best = d;
                }
            }
            return other != null;
        }

        @Override
        public boolean canContinueToUse() {
            return other != null && other.isAlive() && idle() && t >= 0 && other.distanceToSqr(mob) < 32 * 32;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            t = there = times = 0;
        }

        @Override
        public void tick() {
            if (t >= 0 && other != null) t = row.act.tick(this, mob, other, t) ? t + 1 : -1;
        }

        @Override
        public void stop() {
            other = null;
            mob.getNavigation().stop();
            if (mob instanceof net.minecraft.world.entity.animal.Fox f) {
                f.setIsCrouching(false);
                f.setIsInterested(false);
            }
            ready = mob.tickCount + MobLifeConfig.encounterCooldown() / 2 + mob.getRandom().nextInt(MobLifeConfig.encounterCooldown() + 1);
        }
    }

    /** Walks to within {@code near} blocks (from edge to edge) of {@code o}, looking at it; true once there. */
    private static boolean reach(PathfinderMob me, Entity o, double near, double speed, int t) {
        me.getLookControl().setLookAt(o, 30, 40);
        double want = near + (me.getBbWidth() + o.getBbWidth()) / 2, dx = o.getX() - me.getX(), dz = o.getZ() - me.getZ();
        if (dx * dx + dz * dz <= want * want) {
            me.getNavigation().stop();
            return true;
        }
        if (t % 10 == 0) me.getNavigation().moveTo(o, speed);
        return false;
    }

    /** Small life keeps under a Grazer as it goes, picking over what it drops. */
    private static boolean wake(Meet g, PathfinderMob me, LivingEntity o, int t) {
        double dx = o.getX() - me.getX(), dz = o.getZ() - me.getZ();
        if (t % 15 == 0 && dx * dx + dz * dz > 4) {
            var floor = me.level().getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, o.blockPosition());
            if (Math.abs(floor.getY() - me.getY()) < 6) me.getNavigation().moveTo(floor.getX() + 0.5, floor.getY(), floor.getZ() + 0.5, 1.1);
        }
        return t < 500;
    }

    /** A moth goes round and round it. */
    private static boolean circle(Meet g, PathfinderMob me, LivingEntity o, int t) {
        double a = me.getId() * 1.7 + t * 0.08, r = o.getBbWidth() / 2 + 0.9 + 0.4 * Mth.sin(t * 0.05F);
        me.getMoveControl().setWantedPosition(o.getX() + Math.cos(a) * r, o.getY(0.8) + 0.4 * Mth.sin(t * 0.09F + me.getId()), o.getZ() + Math.sin(a) * r, 1.2);
        return t < 360;
    }

    /** A Crawler steals up on a moth at rest, a step at a time; the moth is always gone in time. */
    private static boolean creep(Meet g, PathfinderMob me, LivingEntity o, int t) {
        ChorusMoth moth = (ChorusMoth) o;
        if (!moth.resting()) {
            me.getLookControl().setLookAt(o, 30, 60);
            return ++g.there < 50; // stares after it
        }
        me.getLookControl().setLookAt(o, 30, 60);
        double want = 1.3 + me.getBbWidth() / 2, dx = o.getX() - me.getX(), dz = o.getZ() - me.getZ();
        if (dx * dx + dz * dz < want * want) {
            me.getNavigation().stop();
            moth.takeFright(me.position());
        } else if (t % 40 == 0) me.getNavigation().moveTo(o, 0.5);
        else if (t % 40 == 22) me.getNavigation().stop();
        return t < 400;
    }

    /** A Vaulter squares up to a Grazer and goes clean over it. */
    private static boolean vault(Meet g, PathfinderMob me, LivingEntity o, int t) {
        Vaulter v = (Vaulter) me;
        double gap = Math.sqrt(Mth.square(o.getX() - me.getX()) + Mth.square(o.getZ() - me.getZ())), want = 2.2 + o.getBbWidth() / 2;
        me.getLookControl().setLookAt(o, 30, 40);
        if (gap < want - 0.5) g.there = 0; // the Grazer has drifted up to it
        if (g.there == 0) {
            if (gap < want - 0.5) { // too close: it would go up its flank and come down on its back
                // well beyond where it needs to be: a walk of two blocks is over before so wide a creature takes a step
                Vec3 off = me.position().subtract(o.position()).multiply(1, 0, 1).normalize().scale(want + 4);
                if (t % 10 == 0) me.getNavigation().moveTo(o.getX() + off.x, me.getY(), o.getZ() + off.z, 1);
            } else if (gap > want + 2) {
                if (t % 10 == 0) me.getNavigation().moveTo(o, 1);
            } else if (me.onGround()) g.there = t;
            return t < 200;
        }
        me.getNavigation().stop();
        float yaw = (float) (Mth.atan2(o.getZ() - me.getZ(), o.getX() - me.getX()) * Mth.RAD_TO_DEG) - 90;
        me.setYRot(Mth.approachDegrees(me.getYRot(), yaw, 12));
        me.yBodyRot = me.getYRot();
        return t - g.there < 25 || !v.vaultOver(o) && t - g.there < 60;
    }

    /** A young Vaulter and a small Tear Cube: it crouches, springs, and the cube hops out from under it. */
    private static boolean pounce(Meet g, PathfinderMob me, LivingEntity o, int t) {
        if (!reach(me, o, 1.6, 1.2, t)) {
            g.there = 0;
            return t < 300;
        }
        if (g.there++ == 0 && Minds.of(me) instanceof Mind m) m.show("play"); // down on its front, tail up
        Vec3 to = o.position().subtract(me.position()).multiply(1, 0, 1).normalize();
        if (g.there == 22 && me.onGround()) me.setDeltaMovement(to.x * 0.32, 0.36, to.z * 0.32);
        if (g.there == 26 && o.onGround() && ground(o, to)) {
            o.setDeltaMovement(to.x * 0.35 - to.z * 0.12, 0.42, to.z * 0.35 + to.x * 0.12);
            o.hasImpulse = true;
        }
        if (g.there == 45) {
            g.there = 0;
            g.times++;
        }
        return g.times < 4 && t < 400;
    }

    /** Whether there is a floor for {@code o} to come down on, two blocks off along {@code to}, and on the way. */
    private static boolean ground(LivingEntity o, Vec3 to) {
        for (int i = 1; i <= 3; i++) {
            var p = net.minecraft.core.BlockPos.containing(o.getX() + to.x * i, o.getY() - 0.5, o.getZ() + to.z * i);
            if (!o.level().getBlockState(p).isFaceSturdy(o.level(), p, net.minecraft.core.Direction.UP)) return false;
        }
        return true;
    }

    /** One that has come apart stands before one that has not, and neither says anything. */
    private static boolean regard(Meet g, PathfinderMob me, LivingEntity o, int t) {
        if (g.there == 0 && !reach(me, o, 2.6, 0.7, t)) return t < 240;
        g.there++;
        me.getLookControl().setLookAt(o, 20, 40);
        // the Custodian still has its old salute for what was one of them
        if (g.there == 50 && me instanceof Manners.Mannered m) m.manners().show("greet", o.getEyePosition());
        return g.there < 160;
    }

    /** One without a shell comes to one that has one, and stays pressed up against it for a while. */
    private static boolean shell(Meet g, PathfinderMob me, LivingEntity o, int t) {
        if (g.there == 0 && !reach(me, o, 0.7, 0.7, t)) return t < 300;
        // the last of the way it feels along, past where a path would end
        if (g.there < 60) me.getMoveControl().setWantedPosition(o.getX(), o.getY(), o.getZ(), 0.45);
        if (g.there++ == 40) me.playAmbientSound();
        me.getLookControl().setLookAt(o, 10, 40);
        return g.there < 320;
    }

    /** A Fox steals up on a Scutter, which rolls up; it noses the ball, listens to it with its head on one side, and trots off. */
    private static boolean nose(Meet g, PathfinderMob me, LivingEntity o, int t) {
        var fox = (net.minecraft.world.entity.animal.Fox) me;
        var ball = (io.github.rowena151.endoverhaul.prey.Scutter) o;
        if (g.there == 0) {
            boolean near = o.distanceToSqr(me) < 16;
            fox.setIsCrouching(near);
            if (near && !ball.curled()) ball.curl(120);
            if (!reach(me, o, 0.6, near ? 0.6 : 1.0, t)) {
                if (near && me.getNavigation().isDone()) me.getMoveControl().setWantedPosition(o.getX(), o.getY(), o.getZ(), 0.6); // a path ends a block short
                return t < 300;
            }
        }
        int n = g.there++;
        me.getLookControl().setLookAt(o, 30, 40);
        if (n == 0) fox.setIsCrouching(false);
        if (n == 10) fox.setIsInterested(true);
        if (n == 70) fox.setIsInterested(false);
        if (n < 90) return true;
        if (n == 90) {
            Vec3 off = me.position().subtract(o.position()).multiply(1, 0, 1).normalize().scale(9).add(me.position());
            me.getNavigation().moveTo(off.x, off.y, off.z, 1.0);
        }
        return n < 170 && !me.getNavigation().isDone();
    }

    /** A Dolphin finds something that tows it: it runs ahead of a Tideray and back round behind it, chattering, and leaps when it has had enough. */
    private static boolean race(Meet g, PathfinderMob me, LivingEntity o, int t) {
        if (!me.isInWater() || !o.isInWater()) return false;
        if (t % 8 == 0) {
            Vec3 way = Vec3.directionFromRotation(0, o.getYRot()), side = new Vec3(-way.z, 0, way.x);
            double ahead = 3.5 * Mth.sin(t * 0.05F), out = 2.2 * Mth.cos(t * 0.05F);
            Vec3 at = o.position().add(way.scale(ahead)).add(side.scale(out));
            me.getNavigation().moveTo(at.x, at.y + 0.3, at.z, 1.5);
        }
        if (t % 90 == 30) me.playSound(net.minecraft.sounds.SoundEvents.DOLPHIN_PLAY, 1.0F, 1.0F);
        if (t < 300) return true;
        // under the open surface, one leap to finish on
        if (me.level().getFluidState(me.blockPosition().above(2)).isEmpty() && me.level().getBlockState(me.blockPosition().above(2)).isAir()) {
            Vec3 way = me.getLookAngle();
            me.setDeltaMovement(way.x * 0.4, 0.7, way.z * 0.4);
            me.playSound(net.minecraft.sounds.SoundEvents.DOLPHIN_JUMP, 1.0F, 1.0F);
        }
        return false;
    }

    /** It has seen that bone walk. It taps it, listens, taps it again; nothing stirs in there, and it gives up. */
    private static boolean prod(Meet g, PathfinderMob me, LivingEntity o, int t) {
        if (((Knucklebone) o).getTarget() != null) return false; // it is out, and angry
        if (g.there == 0 && !reach(me, o, 0.2, 0.8, t)) return t < 300;
        me.getLookControl().setLookAt(o, 30, 40);
        int n = g.there++;
        if (n < 105) me.getNavigation().stop();
        if (n == 12 || n == 58) ((SeamCrawler) me).triggerAnim(Anims.MOOD, "greet"); // up on its hind legs, and its forelegs drum on the bone
        if (n == 23 || n == 28 || n == 69 || n == 74) {
            o.playSound(ModSounds.KNUCKLEBONE_CLACK.get(), 0.35F, 0.8F);
            ((Knucklebone) o).hide(60);
        }
        if (n == 105) {
            Vec3 off = me.position().subtract(o.position()).multiply(1, 0, 1).normalize().scale(8).add(me.position());
            me.getNavigation().moveTo(off.x, off.y, off.z, 0.9);
        }
        return n < 105 || n < 180 && !me.getNavigation().isDone();
    }
}
