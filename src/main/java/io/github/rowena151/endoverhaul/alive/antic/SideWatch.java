package io.github.rowena151.endoverhaul.alive.antic;

import io.github.rowena151.endoverhaul.config.MobLifeConfig;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;

/**
 * Watches the nearest player for a creature in a state in which {@link Antics} leaves it alone, because it has other things
 * on its mind or another body: an Overfull Brewer, one with its brew done, a giant Puffwisp. It knows the plainer cues only:
 * seen, near, bow, treat, left and flyby.
 */
public final class SideWatch extends Goal {
    private static final int LOOK = 4;

    private final Mob mob;
    /** What it does as it is now; empty: nothing, or {@link Antics} sees to it. */
    private final Supplier<List<Antic>> rows;
    /** Plays a clip for so many ticks. */
    private final BiConsumer<String, Integer> play;
    private final Map<String, Integer> ready = new HashMap<>();
    @Nullable private Antic now;
    @Nullable private String asked;
    private int askedUntil;
    @Nullable private Player who;
    private int t, quietUntil, lastSeen = -1_000_000, beside, bows, bowUntil;
    private boolean near, down;

    public SideWatch(Mob mob, Supplier<List<Antic>> rows, BiConsumer<String, Integer> play) {
        this.mob = mob;
        this.rows = rows;
        this.play = play;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    /** {@code clip} begins at the next chance, toward the nearest player. For tests and films. */
    public static boolean ask(Mob mob, String clip) {
        for (var g : mob.goalSelector.getAvailableGoals()) if (g.getGoal() instanceof SideWatch w && w.rows.get().stream().anyMatch(a -> a.clip().equals(clip))) {
            w.asked = clip;
            w.askedUntil = mob.tickCount + 40;
            return true;
        }
        return false;
    }

    /** Whether {@code mob} is at something of these. */
    static boolean at(Mob mob) {
        for (var g : mob.goalSelector.getAvailableGoals()) if (g.isRunning() && g.getGoal() instanceof SideWatch) return true;
        return false;
    }

    private boolean free() {
        return mob.isAlive() && mob.getTarget() == null && mob.hurtTime == 0 && !mob.isLeashed() && !mob.isPassenger() && !mob.isVehicle();
    }

    @Override
    public boolean canUse() {
        if (mob.tickCount > askedUntil) asked = null;
        if (asked == null && (MobLifeConfig.anticRate() <= 0 || mob.tickCount / 2 % (LOOK / 2) != mob.getId() % (LOOK / 2))) return false;
        List<Antic> can = rows.get();
        if (can.isEmpty()) return false;
        double sight = asked != null ? 48 : can.stream().mapToDouble(Antic::range).max().orElse(0) + 4;
        Player p = mob.level().getNearestPlayer(mob.getX(), mob.getY(), mob.getZ(), sight, q -> !q.isSpectator() && !q.isInvisible() && q.isAlive());
        if (p == null || p != who) {
            near = false;
            beside = bows = 0;
        }
        who = p;
        if (p == null) return false;
        if (asked != null) {
            String clip = asked;
            asked = null;
            now = can.stream().filter(a -> a.clip().equals(clip)).findFirst().orElse(null);
            return now != null && free();
        }
        EnumSet<Antic.Cue> cues = read(p);
        if (mob.tickCount < quietUntil || !free()) return false;
        double far = p.distanceTo(mob);
        List<Antic> out = new ArrayList<>();
        for (Antic a : can) if (cues.contains(a.cue()) && far <= a.range() && mob.tickCount >= ready.getOrDefault(a.clip(), 0) && a.when().test(mob, p)) out.add(a);
        if (out.isEmpty() || !mob.hasLineOfSight(p) || Antics.crowded(mob)) return false;
        now = out.get(mob.getRandom().nextInt(out.size()));
        return true;
    }

    private EnumSet<Antic.Cue> read(Player p) {
        EnumSet<Antic.Cue> out = EnumSet.of(Antic.Cue.TREAT); // the row's own test says whether it is one
        int tick = mob.tickCount;
        if (tick - lastSeen > MobLifeConfig.anticForgetTicks()) out.add(Antic.Cue.SEEN);
        else lastSeen = tick;
        double far = p.distanceTo(mob) - mob.getBbWidth() / 2;
        if (far < 3.2) {
            if (!near && !p.isShiftKeyDown()) out.add(Antic.Cue.NEAR);
            near = true;
            beside += LOOK;
        } else if (near && far > 7) {
            if (beside > 60) out.add(Antic.Cue.LEFT);
            near = false;
            beside = 0;
        }
        boolean crouch = p.isShiftKeyDown();
        if (crouch && !down) {
            bows = tick < bowUntil ? bows + 1 : 1;
            bowUntil = tick + 40;
        }
        down = crouch;
        if (bows >= 2 && !crouch) {
            out.add(Antic.Cue.BOW);
            bows = 0;
        }
        if (p.isFallFlying()) out.add(Antic.Cue.FLYBY);
        return out;
    }

    @Override
    public boolean canContinueToUse() {
        return now != null && who != null && who.isAlive() && who.level() == mob.level() && t < now.ticks() && free() && rows.get().contains(now);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        t = -1;
        lastSeen = mob.tickCount;
        mob.getNavigation().stop();
    }

    @Override
    public void tick() {
        if (now == null || who == null) return;
        if (++t == 0) play.accept(now.clip(), now.ticks());
        if (!now.moves()) face(mob, who, 8);
        if (now.act() != null) now.act().tick(mob, who, t);
    }

    @Override
    public void stop() {
        if (now != null) {
            double r = Math.max(0.01, MobLifeConfig.anticRate());
            ready.put(now.clip(), mob.tickCount + (int) (MobLifeConfig.anticCooldown() * (0.75 + mob.getRandom().nextDouble() / 2) / r));
            quietUntil = mob.tickCount + (int) (MobLifeConfig.anticGap() / r);
        }
        now = null;
    }

    /** Turns {@code mob}, body and all, toward {@code p}, at most {@code most} degrees. */
    static void face(Mob mob, Player p, float most) {
        float yaw = (float) (Mth.atan2(p.getZ() - mob.getZ(), p.getX() - mob.getX()) * Mth.RAD_TO_DEG) - 90;
        mob.setYRot(Mth.approachDegrees(mob.getYRot(), yaw, most));
        mob.yBodyRot = mob.getYRot();
        mob.setYHeadRot(mob.getYRot());
    }
}
