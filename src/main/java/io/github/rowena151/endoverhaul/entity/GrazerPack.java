package io.github.rowena151.endoverhaul.entity;

import io.github.rowena151.endoverhaul.combat.AttackTurns;
import io.github.rowena151.endoverhaul.config.GrazerPackConfig;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.telegraph.Telegraph;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Breath Grazers someone provoked, acting as one (Rowen 2026-12-22): they close up into a wall of open mouths, swell, mark
 * a lane on the ground and breathe in together, dragging whoever stands in it to them. More mouths pull harder. Whoever
 * reaches one is gulped and spat out. Stepping out of the lane, a block between, or a blow on one of them (it chokes)
 * breaks it, and a breath that caught no one leaves them winded. Server side; a player's own drag runs on their client
 * ({@link #drag}), which is the one that moves them.
 */
public final class GrazerPack {
    /** What a Grazer in a pack is doing (synced, for its pose): nothing, closing up, swelling, breathing in, winded, choking. */
    public static final int NONE = 0, GATHER = 1, SWELL = 2, INHALE = 3, WINDED = 4, CHOKE = 5;
    /** Its places: sideways and up from the middle of the wall, blocks. */
    private static final double[][] SLOTS = {{0, 0}, {2.3, 0.1}, {-2.3, 0.2}, {1.2, 1.9}, {-1.2, 2.0}, {0, 3.6}};
    /** How high over the target's feet the lowest mouths hang, and how far above or below them the lane still pulls. */
    private static final double HANG = 0.5, TALL = 4;
    /** Blocks farther than this from the one they are after, they let it go. */
    private static final double LOSE = 32;
    /** Ticks they try to reach their places before those that have not are left out. */
    private static final int PATIENCE = 80;

    final LivingEntity target;
    private final List<BreathGrazer> members = new ArrayList<>();
    private int phase = GATHER, ticks;
    private long ticked = Long.MIN_VALUE, angryUntil;
    /** The wall's middle at mouth height and the way it faces (level, unit). Fixed once the lane is marked. */
    @Nullable private Vec3 middle, facing;
    /** Who holds the pack's turn and shows its lane. */
    @Nullable private BreathGrazer lead;

    private GrazerPack(LivingEntity target) {
        this.target = target;
    }

    // ---- provoked ----

    /** {@code struck} was hit by {@code by}: the herd in earshot packs up against them, if it is large enough. */
    static void provoke(BreathGrazer struck, LivingEntity by) {
        if (!(struck.level() instanceof ServerLevel level) || GrazerPackConfig.max() <= 0 || !fair(by)) return;
        List<BreathGrazer> near = level.getEntitiesOfClass(BreathGrazer.class, struck.getBoundingBox().inflate(GrazerPackConfig.callRange()), g -> g.canPack(by));
        near.sort(java.util.Comparator.comparingDouble(g -> g.distanceToSqr(struck)));
        GrazerPack pack = null;
        for (BreathGrazer g : near) if (g.pack != null) pack = g.pack; // canPack: against the same one
        if (pack == null) {
            if (near.size() < GrazerPackConfig.min()) return;
            pack = new GrazerPack(by);
            pack.ticks = GrazerPackConfig.gatherTicks() / 2; // the first breath comes sooner
        }
        pack.angryUntil = level.getGameTime() + GrazerPackConfig.angerTicks();
        boolean called = false;
        for (BreathGrazer g : near) {
            if (g.pack != null || pack.members.size() >= GrazerPackConfig.max()) continue;
            pack.members.add(g);
            g.joinPack(pack);
            called = true;
        }
        if (called) sound(level, struck.position(), ModSounds.BREATH_GRAZER_CALL.get(), 2.5F, struck.getVoicePitch());
    }

    /** Whether {@code e} can be fought at all. */
    private static boolean fair(LivingEntity e) {
        return e.isAlive() && e.level().getDifficulty() != Difficulty.PEACEFUL && !(e instanceof Player p && (p.isCreative() || p.isSpectator()));
    }

    int phase() {
        return phase;
    }

    /** Whether the breath is on its way or drawing: its warning must not be broken by a flinch. */
    boolean attacking() {
        return phase == SWELL || phase == INHALE;
    }

    /** The members breathing now (the ones that choke or were left out do not). */
    private List<BreathGrazer> mouths() {
        return members.stream().filter(g -> g.packPose() == phase).toList();
    }

    // ---- each tick ----

    /** One tick of the pack, by whichever member comes first. */
    void tick(ServerLevel level) {
        long now = level.getGameTime();
        if (ticked == now) return;
        ticked = now;
        for (BreathGrazer g : List.copyOf(members)) if (g.isRemoved() || !g.isAlive() || g.level() != level || g.isLeashed()) drop(g);
        if (members.size() < GrazerPackConfig.min() || now > angryUntil && !attacking() || !fair(target) || target.level() != level
                || members.get(0).distanceToSqr(target) > LOSE * LOSE) {
            disband();
            return;
        }
        ticks++;
        switch (phase) {
            case GATHER -> gather(level);
            case SWELL -> swell(level);
            case INHALE -> inhale(level);
            default -> {
                if (ticks >= GrazerPackConfig.windedTicks()) to(GATHER);
            }
        }
    }

    private void to(int next) {
        phase = next;
        ticks = 0;
        for (BreathGrazer g : members) if (g.packPose() != CHOKE) g.packPose(next);
    }

    private void gather(ServerLevel level) {
        if (middle == null || ticks % 10 == 0) place(level);
        for (BreathGrazer g : members) if (g.packPose() != GATHER && g.packPose() != CHOKE) g.packPose(GATHER);
        if (middle == null || ticks < GrazerPackConfig.gatherTicks()) return;
        List<BreathGrazer> there = members.stream().filter(g -> g.packPose() == GATHER && g.position().distanceToSqr(slot(g)) < 1.2 * 1.2).toList();
        if (there.size() < GrazerPackConfig.min() || there.size() < members.size() && ticks < GrazerPackConfig.gatherTicks() + PATIENCE) return;
        BreathGrazer first = there.get(0);
        if (!AttackTurns.claim(first, target, GrazerPackConfig.swellTicks() + GrazerPackConfig.warnTicks() + GrazerPackConfig.inhaleTicks())) return;
        lead = first;
        phase = SWELL;
        ticks = 0;
        there.forEach(g -> g.packPose(SWELL));
        sound(level, middle, ModSounds.BREATH_GRAZER_SWELL.get(), 2.0F, 1);
    }

    private void swell(ServerLevel level) {
        if (broken(level)) return;
        int mark = GrazerPackConfig.swellTicks();
        if (ticks < mark) aim();
        else if (ticks == mark) {
            if (!open(level, facing)) { // the target went where the lane would cross a drop or a wall
                rest(level);
                return;
            }
            Vec3 on = new Vec3(middle.x, target.getY(), middle.z);
            // the chevrons run the way you will be dragged: to the mouths
            Telegraph.strip(level, lead, on.add(facing.scale(GrazerPackConfig.reach())), on, GrazerPackConfig.width(), Telegraph.CYAN, GrazerPackConfig.warnTicks());
        } else if (ticks >= mark + GrazerPackConfig.warnTicks()) {
            phase = INHALE;
            ticks = 0;
            for (BreathGrazer g : members) if (g.packPose() == SWELL) g.packPose(INHALE);
        }
    }

    private void inhale(ServerLevel level) {
        if (broken(level)) return;
        if (ticks % 20 == 1) sound(level, middle, ModSounds.BREATH_GRAZER_INHALE.get(), 2.5F, 0.95F + level.random.nextFloat() * 0.1F);
        List<BreathGrazer> mouths = mouths();
        double pull = Math.min(GrazerPackConfig.pullMax(), GrazerPackConfig.pull() * mouths.size()) * Math.min(1, ticks / 8.0);
        lead.showDraw(middle, facing.scale(pull));
        AABB lane = new AABB(middle, middle.add(facing.scale(GrazerPackConfig.reach()))).inflate(GrazerPackConfig.width(), TALL, GrazerPackConfig.width());
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, lane, e -> (e == target || e instanceof Player) && fair(e))) {
            if (!drags(e, middle, facing)) continue;
            if (!(e instanceof Player)) drag(e, middle, facing.scale(pull));
            for (BreathGrazer g : mouths) if (g.mouth().distanceToSqr(e.position().add(0, Mth.clamp(g.mouth().y - e.getY(), 0, e.getBbHeight()), 0)) < Mth.square(GrazerPackConfig.gulpReach())) {
                gulp(level, g, e);
                return;
            }
        }
        if (ticks >= GrazerPackConfig.inhaleTicks()) rest(level);
    }

    private void gulp(ServerLevel level, BreathGrazer by, LivingEntity e) {
        Vec3 out = facing;
        end();
        if (e.hurt(by.damageSources().mobAttack(by), (float) GrazerPackConfig.damage())) {
            double keep = 1 - e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
            Vec3 v = out.scale(GrazerPackConfig.spit() * keep);
            e.setDeltaMovement(v.x, 0.38 * keep, v.z);
            e.hurtMarked = true;
        }
        by.gulped();
        sound(level, by.position(), ModSounds.BREATH_GRAZER_GULP.get(), 1.5F, by.getVoicePitch());
        rest(level);
    }

    // ---- broken off ----

    /** {@code g} was struck: in mid-breath it chokes. */
    void struck(BreathGrazer g) {
        if (!attacking() || g.packPose() != phase || !(g.level() instanceof ServerLevel level)) return;
        g.choke();
        sound(level, g.position(), ModSounds.BREATH_GRAZER_CHOKE.get(), 1.5F, g.getVoicePitch());
        broken(level);
    }

    /** Too few are left breathing (or the one that leads is not): they stop, winded. */
    private boolean broken(ServerLevel level) {
        List<BreathGrazer> left = mouths();
        if (left.size() >= GrazerPackConfig.min() && left.contains(lead)) return false;
        if (left.size() >= GrazerPackConfig.min() && phase == INHALE) { // the others breathe on, with a new lead
            lead.hideDraw();
            AttackTurns.release(lead, target);
            lead = left.get(0);
            AttackTurns.claim(lead, target, Math.max(1, GrazerPackConfig.inhaleTicks() - ticks));
            return false;
        }
        rest(level);
        return true;
    }

    /** The breath is over, one way or another. */
    private void end() {
        if (lead == null) return;
        if (lead.level() instanceof ServerLevel level) Telegraph.cancel(level, lead);
        lead.hideDraw();
        AttackTurns.release(lead, target);
        lead = null;
    }

    private void rest(ServerLevel level) {
        end();
        middle = null;
        to(WINDED);
    }

    /** {@code g} leaves: it fled, was led away or died. */
    void drop(BreathGrazer g) {
        if (!members.remove(g)) return;
        g.leftPack();
        if (g != lead) return;
        end();
        if (attacking()) {
            middle = null;
            to(WINDED);
        }
    }

    private void disband() {
        end();
        members.forEach(BreathGrazer::leftPack);
        members.clear();
    }

    // ---- where they stand ----

    /** Finds a side of the target with open ground to line up on: the one they are on, else the nearest to it. */
    private void place(ServerLevel level) {
        Vec3 c = Vec3.ZERO;
        for (BreathGrazer g : members) c = c.add(g.position());
        c = c.scale(1.0 / members.size()).subtract(target.position());
        double at = middle != null ? Math.atan2(-facing.z, -facing.x) : Math.atan2(c.z, c.x);
        for (int i = 0; i < 12; i++) {
            double a = at + (i % 2 == 0 ? 1 : -1) * ((i + 1) / 2) * Math.PI / 6;
            Vec3 in = new Vec3(-Math.cos(a), 0, -Math.sin(a));
            middle = target.position().subtract(in.scale(GrazerPackConfig.distance())).add(0, HANG + 0.55, 0);
            facing = in;
            if (open(level, in)) return;
        }
        middle = null; // nowhere: they hang about until the target moves
        facing = null;
    }

    /** While they swell they still turn with the target, about their middle. */
    private void aim() {
        Vec3 to = target.position().subtract(middle).multiply(1, 0, 1);
        if (to.lengthSqr() > 0.01) facing = to.normalize();
    }

    /** Ground all the way (no one is dragged off an edge) and nothing between the mouths and the target. */
    private boolean open(ServerLevel level, Vec3 way) {
        double far = middle.distanceTo(new Vec3(target.getX(), middle.y, target.getZ()));
        for (double d = 0; d <= far; d++) {
            BlockPos p = BlockPos.containing(middle.x + way.x * d, target.getY() + 0.5, middle.z + way.z * d);
            boolean ground = false;
            for (int y = 0; y <= 3 && !ground; y++) ground = !level.getBlockState(p.below(y)).getCollisionShape(level, p.below(y)).isEmpty();
            if (!ground) return false;
        }
        return clear(level, middle, target);
    }

    private static boolean clear(net.minecraft.world.level.Level level, Vec3 from, LivingEntity e) {
        return level.clip(new ClipContext(from, e.position().add(0, e.getBbHeight() * 0.6, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, e)).getType() == HitResult.Type.MISS;
    }

    /** {@code g}'s place in the wall, where its feet go. */
    private Vec3 slot(BreathGrazer g) {
        double[] s = SLOTS[Math.max(0, members.indexOf(g)) % SLOTS.length];
        return middle.add(-facing.z * s[0], s[1] - 0.55, facing.x * s[0]);
    }

    /** Where {@code g} should fly now; null: hang where it is. */
    @Nullable
    Vec3 place(BreathGrazer g) {
        return middle == null || phase == WINDED || g.packPose() == CHOKE ? null : slot(g);
    }

    /** What {@code g} faces: once the lane is marked, straight down it, toed in a little; before that, the target. */
    Vec3 faces(BreathGrazer g) {
        return phase == INHALE || phase == SWELL && ticks >= GrazerPackConfig.swellTicks() ? middle.add(facing.scale(GrazerPackConfig.distance())) : target.position();
    }

    // ---- the drag, on both sides ----

    /** Whether the breath drawn to {@code to}, facing {@code way}, has hold of {@code e}: in the lane, with no block between. */
    static boolean drags(LivingEntity e, Vec3 to, Vec3 way) {
        Vec3 d = e.position().subtract(to);
        double along = d.x * way.x + d.z * way.z, aside = Math.abs(d.x * -way.z + d.z * way.x);
        return along > 0 && along <= GrazerPackConfig.reach() && aside <= GrazerPackConfig.width() / 2 && d.y > -TALL && d.y < TALL && clear(e.level(), to, e);
    }

    /** One tick of the pull on {@code e}: {@code pull} is the way the wall faces, as long as the pull is strong. */
    static void drag(LivingEntity e, Vec3 to, Vec3 pull) {
        double s = pull.length();
        if (s < 1.0E-5 || e.isPassenger() || !drags(e, to, pull.scale(1 / s))) return;
        // Down the lane, and only a little toward its middle: at a walk you can still step out sideways.
        Vec3 way = pull.scale(1 / s), d = e.position().subtract(to);
        double aside = d.x * -way.z + d.z * way.x, inward = -0.3 * Mth.clamp(aside / (GrazerPackConfig.width() / 2), -1, 1);
        Vec3 in = new Vec3(-way.x - way.z * inward, 0, -way.z + way.x * inward);
        s *= (e.onGround() ? 1 : GrazerPackConfig.pullInAir()) * (1 - e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
        e.setDeltaMovement(e.getDeltaMovement().add(in.normalize().scale(s)));
    }

    private static void sound(ServerLevel level, Vec3 at, SoundEvent s, float volume, float pitch) {
        level.playSound(null, at.x, at.y, at.z, s, SoundSource.NEUTRAL, volume, pitch);
    }
}
