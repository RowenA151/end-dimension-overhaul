package io.github.rowena151.endoverhaul.under;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.alive.antic.Antics;
import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.combat.WindUp;
import io.github.rowena151.endoverhaul.config.CrawlerCombatConfig;
import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.crawler.SeamCrawler;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.sound.Tuned;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * One Chime Crawler's part in its pack ({@code crawlerCombat.chime}, Rowen 2026-12-25). A player comes on them: all stop
 * dead, then turn to them one after another with their crystals up. In the fight {@code biters} have their turn: they dash
 * in, bite and spring back out, and those who have waited longest go next; the rest go round at their own beat, in darts and
 * stops, sidling. One that hums up its burst is given room, the others braced low. Break its note with a blow and it
 * staggers while they flinch and scatter, up a wall where there is one, and come back. Where walls leave no room for a
 * ring, or there are no more of them than may bite, each just attacks. Server side.
 */
final class ChimePack {
    private static final ResourceLocation DASH = EndOverhaul.id("chime_dash");
    /** Ticks after which a turn that came to nothing goes to another. */
    private static final int TURN = 70;
    /** Ticks its bite is seen before it springs back. */
    private static final int BITE_SEEN = 2;

    private final ChimeCrawler me;
    /** It may go in; since when, and when its last turn was over. */
    private boolean turn;
    private long turnSince = -1000, lastTurn;
    /** Ticks till it springs back out (-1: not about to). */
    private int springIn = -1;
    /** It is on its way in for its bite. */
    private boolean dashing;
    /** Room for a ring round its target, looked at now and then. */
    private boolean room;
    private int roomUntil;
    /** Ticks left of its stagger, and of its flight. */
    private int stagger, scatter;
    /** Whom it is noticing, for how long already, which one in line it is, and how many there are. */
    @Nullable private LivingEntity noticed;
    private int noticing, place, many;
    /** The tick at which a player last was in its sight. */
    private int sawPlayer = -1_000_000;

    ChimePack(ChimeCrawler me) {
        this.me = me;
    }

    void addGoals() {
        me.goalSelector.addGoal(2, flight);
        me.goalSelector.addGoal(2, new Notice());
        me.goalSelector.addGoal(4, new Ring());
        me.goalSelector.addGoal(4, new HangBack());
    }

    // ---- what it is at, for others ----

    /** Out of the fight for now: it bites nobody and rings nothing. */
    boolean out() {
        return stagger > 0 || scatter > 0 || noticed != null;
    }

    boolean staggering() {
        return stagger > 0;
    }

    boolean scattering() {
        return scatter > 0;
    }

    boolean noticing() {
        return noticed != null;
    }

    boolean hasTurn() {
        return turn;
    }

    /** It moves by the beat of its pack now, not in a lone crawler's bursts. */
    boolean led() {
        return scatter > 0 || springIn >= 0 || me.getTarget() != null && room && me.distanceTo(me.getTarget()) < CrawlerCombatConfig.circleRadius() + 0.6 && (turn || gathered());
    }

    /** The others of its kind that hunt what it hunts, within reach of the ring. */
    private List<ChimeCrawler> hunters(LivingEntity t) {
        double near = near();
        return me.pack(near * 2).stream().filter(c -> c.getTarget() == t && !c.hushed() && !c.isHatchling() && !c.hunt.out() && c.distanceToSqr(t) <= near * near).toList();
    }

    private static double near() {
        return CrawlerCombatConfig.circleRadius() + 3;
    }

    /**
     * Are enough others before it: at their turn (one that rears for its bite is as good as done), or waiting longer for one
     * than it (as long: nearer)? Without room for a ring the nearest have it.
     */
    boolean waits() {
        LivingEntity t = me.getTarget();
        int biters = CrawlerCombatConfig.biters();
        if (biters <= 0 || !SeamCrawler.fair(t) || me.isHatchling()) return false;
        boolean ring = room();
        if (ring && turn) return false;
        double mine = me.distanceToSqr(t);
        if (mine > near() * near()) return false;
        int ahead = 0;
        for (ChimeCrawler c : hunters(t)) {
            ChimePack o = c.hunt;
            double d = c.distanceToSqr(t);
            boolean nearer = d < mine || d == mine && c.getId() < me.getId();
            if (!ring ? nearer : o.turn ? c.isHumming() || !WindUp.of(c) : o.lastTurn < lastTurn || o.lastTurn == lastTurn && nearer) ahead++;
        }
        return ahead >= biters;
    }

    /** It is by its prey with enough others to make a ring: without its turn it goes round. */
    private boolean gathered() {
        LivingEntity t = me.getTarget();
        return CrawlerCombatConfig.biters() > 0 && t != null && me.distanceToSqr(t) <= near() * near() && hunters(t).size() >= CrawlerCombatConfig.biters();
    }

    /** One of its pack that rings for a burst at the same target near it, or null. */
    @Nullable
    private ChimeCrawler ringer() {
        LivingEntity t = me.getTarget();
        if (t == null) return null;
        for (ChimeCrawler c : me.pack(near())) if (c.isHumming() && c.getTarget() == t) return c;
        return null;
    }

    /** Is there ground to stand on in at least {@code ringRoom} of the way round its target? */
    boolean room() {
        LivingEntity t = me.getTarget();
        if (t == null) return false;
        if (me.tickCount < roomUntil) return room;
        roomUntil = me.tickCount + 10;
        double r = CrawlerCombatConfig.circleRadius();
        int free = 0;
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI / 6;
            Vec3 at = t.position().add(Math.cos(a) * r, 0, Math.sin(a) * r);
            if (stands(at, 1.2) && stands(at.lerp(t.position(), 0.4), 1.2)) free++;
        }
        return room = free >= 12 * CrawlerCombatConfig.ringRoom();
    }

    /** Could it stand at {@code at} without burning, a block higher or lower, or up to {@code drop} blocks lower? */
    private boolean stands(Vec3 at, double drop) {
        double w = me.getBbWidth() / 2 - 0.05;
        for (int up = 0; up <= 1; up++) {
            AABB box = new AABB(at.x - w, at.y + up + 0.05, at.z - w, at.x + w, at.y + up + me.getBbHeight(), at.z + w);
            if (!me.level().noBlockCollision(me, box)) continue;
            if (me.level().noBlockCollision(me, new AABB(at.x - 0.3, at.y + up - drop, at.z - 0.3, at.x + 0.3, at.y + up + 0.05, at.z + 0.3))) return false;
            boolean step = me.level().noBlockCollision(me, new AABB(box.minX, box.minY - 0.3, box.minZ, box.maxX, box.minY, box.maxZ)); // a floor lower down
            if (burns(box, step ? drop + 0.3 : 0.9)) return false;
            return !me.isBright(BlockPos.containing(at.x, at.y + up + 0.1, at.z)) || me.isBright(me.blockPosition());
        }
        return false;
    }

    /** Is there magma, fire, lava or the like where {@code body} would be, or up to {@code under} below its feet? */
    private boolean burns(AABB body, double under) {
        return me.level().getBlockStates(new AABB(body.minX, body.minY - under, body.minZ, body.maxX, body.minY + 0.5, body.maxZ)).anyMatch(WalkNodeEvaluator::isBurningBlock);
    }

    // ---- each tick ----

    void tick() {
        if (stagger > 0) stagger--;
        if (scatter > 0) scatter--;
        LivingEntity t = me.getTarget();
        if (t != null || me.isInWater()) noticed = null; // its goal may not have run (one that floats)
        if (t instanceof Player) sawPlayer = me.tickCount;
        if (springIn >= 0 && --springIn < 0) spring();
        if ((me.tickCount + me.getId()) % 4 == 0 && t == null) look();
        if (SeamCrawler.fair(t) && me.distanceToSqr(t) <= near() * near()) room();
        long now = me.level().getGameTime();
        if (turn && (!SeamCrawler.fair(t) || out() || me.hushed() || now - turnSince > TURN && !WindUp.of(me))) turnOver();
        if (!turn && SeamCrawler.fair(t) && !out() && !me.hushed() && springIn < 0 && me.distanceToSqr(t) <= near() * near() && !waits() && !justBegun(t, now)) {
            turn = true;
            turnSince = now;
        }
        boolean dash = turn && room && t != null && me.distanceTo(t) < CrawlerCombatConfig.circleRadius() + 0.6 && hunters(t).size() >= CrawlerCombatConfig.biters() && !WindUp.of(me);
        dashing = dash;
        var speed = me.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null || dash == speed.hasModifier(DASH)) return;
        if (dash) speed.addTransientModifier(new AttributeModifier(DASH, CrawlerCombatConfig.dashSpeed() - 1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        else speed.removeModifier(DASH);
    }

    /**
     * Where to run while it dashes in over open ground, or null: its prey, in a curve the way the pack goes round. Not by the
     * game's paths: they lead one as wide as this along the corners of blocks, half a block to the south-east of where it means
     * to go, and so the whole pack ended up on that side of its prey. One caught in the light is on its way out of it.
     */
    @Nullable
    private Vec3 dashTo() {
        LivingEntity t = me.getTarget();
        if (!dashing || t == null || me.isBright(me.blockPosition()) || Math.abs(t.getY() - me.getY()) > 0.6) return null;
        Vec3 in = t.position().subtract(me.position()).multiply(1, 0, 1);
        double far = in.length();
        for (double d = 0.7; d < far; d += 0.7) if (!stands(me.position().add(in.scale(d / far)), 1.2)) return null;
        if (far < 2) return t.position();
        Vec3 curve = in.add(new Vec3(in.z, 0, -in.x).scale(0.6 * round(t)));
        return stands(me.position().add(curve.normalize().scale(0.9)), 1.2) ? me.position().add(curve) : t.position();
    }

    /** The way the whole pack goes round {@code t} now, 1 or -1; it turns about every few seconds. */
    private int round(LivingEntity t) {
        return (me.level().getGameTime() / 160 + t.getId() & 1) == 0 ? 1 : -1;
    }

    /** In a pack with others to wait: did the last turn begin only just now? However many they are, they come no faster than that. */
    private boolean justBegun(LivingEntity t, long now) {
        if (!room) return false;
        List<ChimeCrawler> others = hunters(t);
        return others.size() >= CrawlerCombatConfig.biters() && others.stream().anyMatch(c -> now - c.hunt.turnSince < CrawlerCombatConfig.turnGap());
    }

    /** Its turn is over: the one that has waited longest goes next. */
    private void turnOver() {
        turn = false;
        lastTurn = me.level().getGameTime();
    }

    /** Its bite is done: with others to take its place, back out into the ring. */
    void bitten(boolean hit) {
        LivingEntity t = me.getTarget();
        boolean others = t != null && room() && hunters(t).size() >= CrawlerCombatConfig.biters();
        turnOver();
        if (hit && others) springIn = BITE_SEEN;
    }

    /** It has burst: another's turn. */
    void burst() {
        turnOver();
    }

    /** Back out of its bite, if there is ground to come down on. */
    private void spring() {
        LivingEntity t = me.getTarget();
        if (t == null || !me.onGround() || out() || me.hushed()) return;
        Vec3 off = me.position().subtract(t.position()).multiply(1, 0, 1);
        double r = CrawlerCombatConfig.circleRadius() - off.length();
        if (r < 0.8) return;
        off = off.normalize();
        for (double d = 0.8; d <= r + 0.3; d += 0.7) if (!stands(me.position().add(off.scale(d)), 1.2)) return;
        // 8 ticks in the air: v of the push takes it about 4.2 v
        double v = Math.min(0.75, r / 4.2);
        me.getNavigation().stop();
        me.setDeltaMovement(off.x * v, 0.3, off.z * v);
        me.hasImpulse = true;
        me.act("spring_back");
        me.playSound(ModSounds.CHIME_CRAWLER_STEP.get(), 0.8F, 0.8F);
    }

    // ---- the ring ----

    /** Round its target while others have their turn; braced, and out of the way, while one of them rings. */
    private final class Ring extends Goal {
        private int beat, stop, way = 1, turned;
        private boolean braced;
        private Vec3 from = Vec3.ZERO;

        Ring() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!SeamCrawler.fair(me.getTarget()) || me.hushed() || me.isHatchling() || me.isHumming() || out()) return false;
            return (!turn && gathered() || ringer() != null) && room();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            me.getNavigation().stop();
            way = me.getRandom().nextBoolean() ? 1 : -1;
            beat = 0;
            stop = 2 + me.getRandom().nextInt(6);
        }

        @Override
        public void stop() {
            brace(false);
            me.getNavigation().stop();
            me.step(null, 0);
        }

        private void brace(boolean on) {
            if (on == braced) return;
            braced = on;
            if (on) me.act("brace");
            else me.unact("brace");
        }

        @Override
        public void tick() {
            LivingEntity t = me.getTarget();
            if (t == null) return;
            me.getLookControl().setLookAt(t, 60, 40);
            Vec3 off = me.position().subtract(t.position()).multiply(1, 0, 1);
            double far = off.length(), r = CrawlerCombatConfig.circleRadius();
            if (far < 1.0E-3) off = new Vec3(1, 0, 0);
            off = off.normalize();
            if (!me.onGround()) return; // still coming down from its spring
            if (burns(me.getBoundingBox().deflate(0.05), 0.9)) { // it slid onto what burns: off it, the shortest way
                Vec3 away = off;
                search:
                for (double d = 0.8; d < 3.5; d += 0.8) for (int i = 0; i < 8; i++) {
                    Vec3 to = new Vec3(1, 0, 0).yRot(i * Mth.PI / 4);
                    if (!stands(me.position().add(to.scale(d)), 1.2)) continue;
                    away = to;
                    break search;
                }
                me.step(away, CrawlerCombatConfig.dartSpeed());
                return;
            }
            ChimeCrawler ringer = ringer();
            if (ringer != null) {
                Vec3 from = me.position().subtract(ringer.position()).multiply(1, 0, 1);
                double berth = CrawlerCombatConfig.burstBerth(), away = from.length();
                if (away < berth || far < r - 1.2 && away < berth + 1.5) { // out from under it, and clear of its prey
                    Vec3 to = from.normalize().scale(away < berth ? 1 : 0.3).add(off.scale(far < r ? 0.8 : 0));
                    if (go(to.normalize(), CrawlerCombatConfig.dartSpeed())) return;
                }
                Vec3 aside = apart(1.6);
                if (!braced && aside.lengthSqr() > 0.01 && go(aside.normalize(), CrawlerCombatConfig.dartSpeed())) return;
                me.step(null, 0);
                brace(true);
                return;
            }
            brace(false);
            if (far > r + 2.5) { // it got away from them
                if (me.getNavigation().isDone()) me.getNavigation().moveTo(t.getX() + off.x * r, t.getY(), t.getZ() + off.z * r, 1.15);
                return;
            }
            me.getNavigation().stop();
            if (beat <= 0 && stop > 0) {
                stop--;
                Vec3 aside = apart(1.6);
                if (far < r - 1) go(off.add(aside).normalize(), CrawlerCombatConfig.dartSpeed()); // it doesn't rest within reach
                else if (aside.lengthSqr() > 0.01) go(aside.normalize(), CrawlerCombatConfig.dartSpeed());
                else me.step(null, 0);
                if (stop == 0) {
                    beat = CrawlerCombatConfig.dartTicks() + me.getRandom().nextInt(5) - 2;
                    from = me.position();
                    choose(t, off);
                }
                return;
            }
            Vec3 along = new Vec3(-off.z * way, 0, off.x * way);
            Vec3 to = along.add(off.scale(Mth.clamp((r - far) * 0.8, -0.8, 1.2))).add(apart(1.9)).normalize();
            if (!go(to, CrawlerCombatConfig.dartSpeed()) && turned-- <= 0) { // a wall, a drop, the light: the other way round
                way = -way;
                turned = 6;
            }
            if (--beat <= 0) {
                if (me.position().distanceToSqr(from) < 0.3) way = -way;
                stop = CrawlerCombatConfig.dartRest() + me.getRandom().nextInt(6) - 2;
                me.step(null, 0);
            }
        }

        /** Away from any of its fellows nearer than {@code berth}; nothing if there is none. */
        private Vec3 apart(double berth) {
            Vec3 push = Vec3.ZERO;
            for (ChimeCrawler c : me.pack(berth)) {
                Vec3 d = me.position().subtract(c.position()).multiply(1, 0, 1);
                if (d.lengthSqr() < 1.0E-3) d = new Vec3(me.getId() < c.getId() ? 1 : -1, 0, 0);
                push = push.add(d.normalize());
            }
            return push;
        }

        /**
         * The way with more room to the next of its fellows. Once they stand well round their prey, the way all of them go
         * now, which changes every few seconds; now and then one doubles back.
         */
        private void choose(LivingEntity t, Vec3 off) {
            double mine = Math.atan2(off.z, off.x), left = 9, right = 9;
            for (ChimeCrawler c : hunters(t)) {
                double a = Mth.positiveModulo(Math.atan2(c.getZ() - t.getZ(), c.getX() - t.getX()) - mine, Math.PI * 2);
                left = Math.min(left, a);
                right = Math.min(right, Math.PI * 2 - a);
            }
            if (Math.min(left, right) < 1 || Math.abs(left - right) > 1.2) way = left > right ? 1 : -1;
            else {
                way = round(t);
                if (me.getRandom().nextInt(6) == 0) way = -way;
            }
        }

        private boolean go(Vec3 to, double speed) {
            brace(false);
            if (!stands(me.position().add(to.scale(0.9)), 1.2)) {
                me.step(null, 0);
                return false;
            }
            me.step(to, speed);
            return true;
        }
    }

    /** No room for a ring: those not nearest keep off, as far as the walls let them. */
    private final class HangBack extends Goal {
        private int look;

        HangBack() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (--look > 0) return false;
            look = reducedTickDelay(10);
            return !out() && waits() && !room();
        }

        @Override
        public boolean canContinueToUse() {
            if (--look > 0) return me.getTarget() != null && !out();
            return canUse();
        }

        @Override
        public void tick() {
            LivingEntity t = me.getTarget();
            if (t == null) return;
            me.getLookControl().setLookAt(t, 30, 30);
            if (!me.getNavigation().isDone()) return;
            double r = CrawlerCombatConfig.circleRadius() + 0.8, a = Math.atan2(me.getZ() - t.getZ(), me.getX() - t.getX()) + ((me.getId() & 1) == 0 ? 0.7 : -0.7);
            me.getNavigation().moveTo(t.getX() + Math.cos(a) * r, t.getY(), t.getZ() + Math.sin(a) * r, 1);
        }

        @Override
        public void stop() {
            me.getNavigation().stop();
        }
    }

    // ---- the broken note ----

    /** A blow broke its note: it staggers, and the pack scatters. */
    void broken(@Nullable LivingEntity by) {
        int ticks = CrawlerCombatConfig.scatterTicks();
        stagger = CrawlerCombatConfig.noteStagger();
        turnOver();
        me.act("note_broken");
        me.getNavigation().stop();
        if (ticks <= 0) return;
        for (ChimeCrawler c : me.pack(UnderConfig.chimeRange())) if (!c.isTuned() && !c.hushed() && !c.isHatchling() && c.getTarget() != null) c.hunt.scatter(ticks + c.getRandom().nextInt(16));
        scatter = Math.max(stagger, ticks);
        me.setBurstCooldown(Math.max(me.burstCooldown(), scatter + CrawlerCombatConfig.burstStagger()));
    }

    private void scatter(int ticks) {
        scatter = ticks;
        springIn = -1;
        turnOver();
        me.act("pack_flinch");
        me.setBurstCooldown(Math.max(me.burstCooldown(), ticks + CrawlerCombatConfig.burstStagger()));
    }

    /** Away from its prey, and up a wall if one is near; it clings there till it dares come down. */
    private final class Scatter extends Goal {
        private int since;
        @Nullable private Vec3 wall;
        private Direction face = Direction.NORTH;
        private double top;
        private boolean clings;

        Scatter() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return scatter > 0 && !me.hushed();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            since = 0;
            wall = null;
            me.getNavigation().stop();
            me.step(null, 0);
        }

        @Override
        public void stop() {
            clings = false;
            me.cling(false);
            me.getNavigation().stop();
        }

        @Override
        public void tick() {
            LivingEntity t = me.getTarget();
            if (stagger > 0) return;
            int flinch = 9;
            if (++since < flinch) {
                if (t != null) me.getLookControl().setLookAt(t, 60, 40);
                if (since == 2 && t != null && me.onGround()) {
                    Vec3 off = me.position().subtract(t.position()).multiply(1, 0, 1).normalize();
                    if (stands(me.position().add(off.scale(0.9)), 1.2)) me.setDeltaMovement(off.x * 0.3, 0.16, off.z * 0.3);
                }
                return;
            }
            if (since == flinch) {
                findWall(t);
                run(t);
            }
            if (clings) {
                me.setDeltaMovement(Vec3.ZERO);
                if (t != null) me.getLookControl().setLookAt(t, 30, 60);
                return;
            }
            if (wall == null) {
                if (!me.getNavigation().isDone()) return;
                if (t != null && me.distanceTo(t) < 6 && since % 10 == 0) run(t);
                if (t != null) me.getLookControl().setLookAt(t, 40, 40);
                return;
            }
            double gap = Math.abs(face.getAxis() == Direction.Axis.X ? wall.x - me.getX() : wall.z - me.getZ());
            if (gap > me.getBbWidth() / 2 + 0.7 && !me.isClimbing()) {
                if (me.getNavigation().isDone() && since % 5 == 0) run(t);
                return;
            }
            me.getNavigation().stop(); // into the wall, and so up it
            if (me.getY() >= top) {
                clings = true;
                me.cling(true);
                return;
            }
            me.getMoveControl().setWantedPosition(me.getX() - face.getStepX(), me.getY(), me.getZ() - face.getStepZ(), 1);
        }

        private void run(@Nullable LivingEntity t) {
            if (wall != null && me.getNavigation().moveTo(wall.x + face.getStepX() * 0.9, wall.y, wall.z + face.getStepZ() * 0.9, 1.35)) return;
            wall = null;
            Vec3 to = t == null ? DefaultRandomPos.getPos(me, 8, 3) : DefaultRandomPos.getPosAway(me, 9, 3, t.position());
            if (to != null && !me.isBright(BlockPos.containing(to))) me.getNavigation().moveTo(to.x, to.y, to.z, 1.35);
        }

        /** The nearest wall to climb, not past its prey, and none that another of them makes for. */
        private void findWall(@Nullable LivingEntity t) {
            double range = CrawlerCombatConfig.scatterWall(), best = range;
            Vec3 eye = me.position().add(0, 0.6, 0);
            for (int i = 0; i < 24; i++) {
                double a = i * Math.PI / 12;
                Vec3 way = new Vec3(Math.cos(a), 0, Math.sin(a));
                BlockHitResult hit = me.level().clip(new ClipContext(eye, eye.add(way.scale(range)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, me));
                if (hit.getType() != HitResult.Type.BLOCK || !hit.getDirection().getAxis().isHorizontal()) continue;
                double far = hit.getLocation().distanceTo(eye);
                Vec3 at = new Vec3(hit.getLocation().x, me.getY(), hit.getLocation().z);
                if (t != null && at.distanceTo(t.position()) < 3.5) continue;
                if (t != null && t.position().subtract(me.position()).multiply(1, 0, 1).normalize().dot(way) > 0.4) far += 4;
                for (ChimeCrawler c : me.pack(range * 2)) if (c.hunt.aim() != null && c.hunt.aim().distanceTo(at) < 2.2) far += 5;
                int high = high(hit.getBlockPos(), hit.getDirection());
                if (high < 2 || far >= best) continue;
                best = far;
                wall = at;
                face = hit.getDirection();
                top = Math.floor(me.getY() + 0.1) + Math.min(high - 0.9, 1.6 + me.getRandom().nextDouble() * 1.6);
            }
        }

        /** Blocks of sheer wall from {@code foot} up, with air before them for all of its body, four at the most. */
        private int high(BlockPos foot, Direction out) {
            for (int i = 0; i < 4; i++) {
                BlockPos p = foot.above(i);
                if (!me.level().getBlockState(p).isFaceSturdy(me.level(), p, out)) return i;
                BlockPos q = p.relative(out);
                for (int side = -1; side <= 1; side++)
                    if (!me.level().getBlockState(q.relative(out.getClockWise(), side)).getCollisionShape(me.level(), q.relative(out.getClockWise(), side)).isEmpty()) return i;
            }
            return 4;
        }
    }

    private final Scatter flight = new Scatter();

    /** The wall it makes for, or null. */
    @Nullable
    private Vec3 aim() {
        return scatter > 0 ? flight.wall : null;
    }

    // ---- noticing ----

    /** Some others of its kind about it, and free to hunt: it is one of a pack. */
    boolean packed() {
        return CrawlerCombatConfig.noticeRange() > 0 && !company().isEmpty();
    }

    private boolean free() {
        return me.isAlive() && !me.isTuned() && !me.hushed() && !me.isHatchling() && me.getTarget() == null && noticed == null && me.onGround() && !me.isInWater() && !me.isPassenger()
                && !me.getTags().contains(io.github.rowena151.endoverhaul.dungeon.TrialCoreBlockEntity.MOB_TAG) && me.getPose() != io.github.rowena151.endoverhaul.alive.Mind.DOZING;
    }

    private List<ChimeCrawler> company() {
        return me.pack(UnderConfig.chimeRange()).stream().filter(c -> c.hunt.free()).toList();
    }

    /** Is a player in sight that is new to it? Then the pack notices. */
    private void look() {
        double range = CrawlerCombatConfig.noticeRange();
        if (range <= 0 || !free()) return;
        Player p = me.level().getNearestPlayer(me.getX(), me.getY(), me.getZ(), range,
                e -> e instanceof Player q && q.closerThan(me, range) && SeamCrawler.fair(q) && !q.isInvisible() && me.hasLineOfSight(q));
        if (p == null) return;
        boolean fresh = me.tickCount - sawPlayer > CrawlerCombatConfig.noticeAgain();
        sawPlayer = me.tickCount;
        if (fresh && !join(p)) notice(p);
    }

    /** Others are at it already: it comes last in their line. */
    private boolean join(Player p) {
        List<ChimeCrawler> at = me.pack(UnderConfig.chimeRange()).stream().filter(c -> c.hunt.noticed == p).toList();
        if (at.isEmpty()) return false;
        ChimePack one = at.get(0).hunt;
        noticed = p;
        noticing = one.noticing;
        place = one.many;
        many = one.many + 1;
        for (ChimeCrawler c : at) c.hunt.many = many;
        return true;
    }

    /** All stop dead, and turn to {@code who} one after another, the nearest first. False for one alone. */
    boolean notice(LivingEntity who) {
        if (!free()) return false;
        List<ChimeCrawler> all = new ArrayList<>(company());
        if (all.isEmpty()) return false;
        all.add(me);
        all.sort(Comparator.comparingDouble(c -> c.distanceToSqr(who)));
        for (int i = 0; i < all.size(); i++) {
            ChimePack c = all.get(i).hunt;
            c.noticed = who;
            c.noticing = 0;
            c.place = i;
            c.many = all.size();
            c.sawPlayer = c.me.tickCount;
        }
        return true;
    }

    private final class Notice extends Goal {
        /** Ticks it takes to turn, ticks its crystals stand before the next thing happens, and how near is too near to show off. */
        private static final int TURNS = 9, STAND = 32;
        private static final double CLOSE = 3;
        private int lifted;

        Notice() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return noticed != null;
        }

        private int due() {
            return CrawlerCombatConfig.noticeFreeze() + place * CrawlerCombatConfig.noticeGap();
        }

        @Override
        public boolean canContinueToUse() {
            return noticed != null && noticed.isAlive() && me.getTarget() == null && !me.hushed() && me.distanceTo(noticed) > CLOSE
                    && noticing < CrawlerCombatConfig.noticeFreeze() + (many - 1) * CrawlerCombatConfig.noticeGap() + TURNS + STAND;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            lifted = -1;
            me.getNavigation().stop();
            me.step(null, 0);
            Antics.play(me, "pack_freeze", due());
        }

        @Override
        public void stop() {
            if (lifted < 0) me.unmood("pack_freeze");
            else if (me.getTarget() != null) me.unmood("crystals_lift");
            noticed = null;
        }

        @Override
        public void tick() {
            if (noticed == null) return;
            int t = noticing++ - due();
            if (t < 0) return;
            if (t == 0) {
                me.unmood("pack_freeze");
                me.playSound(ModSounds.CHIME_CRAWLER_STEP.get(), 0.7F, 1.1F);
            }
            me.getLookControl().setLookAt(noticed, 40, 40);
            float yaw = (float) (Mth.atan2(noticed.getZ() - me.getZ(), noticed.getX() - me.getX()) * Mth.RAD_TO_DEG) - 90;
            float left = Math.abs(Mth.wrapDegrees(yaw - me.getYRot()));
            me.setYRot(Mth.approachDegrees(me.getYRot(), yaw, 22));
            me.yBodyRot = me.getYRot();
            if (lifted < 0 && (left < 8 || t >= TURNS)) {
                lifted = t;
                Antics.play(me, "crystals_lift", 50);
            }
            if (lifted >= 0 && t == lifted + 8) {
                me.playSound(ModSounds.CHIME_CRAWLER_CHIME.get(), 0.8F, Tuned.step(Math.min(place - 2, 5)));
                me.shed(8);
            }
        }
    }

    // ---- going sideways ----

    /** Goes where it is sent with its face to whoever it hunts, instead of where it goes. */
    static final class Sidle extends MoveControl {
        private final ChimeCrawler crawler;
        @Nullable private Vec3 way;
        private double speed;

        Sidle(ChimeCrawler crawler) {
            super(crawler);
            this.crawler = crawler;
        }

        /** Along {@code way} (null: no more of that) at {@code speed} blocks a second. */
        void go(@Nullable Vec3 way, double speed) {
            if (way == null && this.way != null) {
                crawler.setXxa(0);
                crawler.setZza(0);
            }
            this.way = way;
            this.speed = speed;
        }

        @Override
        public void tick() {
            LivingEntity t = crawler.getTarget();
            if (way == null || t == null) {
                Vec3 to = operation == Operation.MOVE_TO ? crawler.hunt.dashTo() : null;
                if (to != null) setWantedPosition(to.x, to.y, to.z, speedModifier);
                super.tick();
                return;
            }
            float yaw = (float) (Mth.atan2(t.getZ() - crawler.getZ(), t.getX() - crawler.getX()) * Mth.RAD_TO_DEG) - 90;
            crawler.setYRot(Mth.approachDegrees(crawler.getYRot(), yaw, 25));
            crawler.yBodyRot = crawler.getYRot();
            operation = Operation.WAIT;
            // on plain ground a push of v a tick keeps it going at v / (1 - 0.6 * 0.91)
            crawler.setSpeed((float) (speed / 20 * 0.454));
            float a = crawler.getYRot() * Mth.DEG_TO_RAD;
            crawler.setZza((float) (-Mth.sin(a) * way.x + Mth.cos(a) * way.z));
            crawler.setXxa((float) (Mth.cos(a) * way.x + Mth.sin(a) * way.z));
        }
    }

    // ---- for its clips ----

    static final String[] ACTIONS = {"hum", "burst", "spring_back", "note_broken", "pack_flinch"};

    static software.bernie.geckolib.animation.RawAnimation braced(String model) {
        return software.bernie.geckolib.animation.RawAnimation.begin().thenPlay(Anims.name(model, "brace_in")).thenLoop(Anims.name(model, "brace"));
    }
}
