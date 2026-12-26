package io.github.rowena151.endoverhaul.variant;

import io.github.rowena151.endoverhaul.config.VariantConfig;
import io.github.rowena151.endoverhaul.dungeon.TrialCoreBlockEntity;
import io.github.rowena151.endoverhaul.peeled.Peeled;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.GameEventTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.VanillaGameEvent;

/**
 * The Hushed Peeled (2026-12-23): a Peeled that went down to the sculk, and the sculk has closed over its face. It sees nobody, so staring at
 * it does nothing; it hears what a Sculk Sensor would. The first noise turns its head and brings it to the spot. Make another before it has
 * forgotten, or one right beside it, and it is on you; keep quiet long enough and it loses you again. It can still be led to a well.
 */
public class HushedPeeled extends Peeled {
    /** The noise it is thinking of, when it came, and when its prey was last heard (game time, server). */
    @Nullable private Vec3 heard;
    private long heardAt, lastSound;
    private boolean walked, there;

    public HushedPeeled(EntityType<? extends HushedPeeled> type, Level level) {
        super(type, level);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.removeAllGoals(g -> g instanceof LookAtPlayerGoal);
        goalSelector.addGoal(4, new ListenGoal());
    }

    /** The place of the noise it is after; null if it is at peace. */
    @Nullable
    public Vec3 heard() {
        return heard;
    }

    @Override
    public boolean calm() {
        return heard == null && super.calm();
    }

    /** Nor does it notice who walks up but by ear. */
    @Override
    public boolean wary() {
        return false;
    }

    public static void onGameEvent(VanillaGameEvent e) {
        double r = VariantConfig.HEARS.get();
        if (r <= 0 || !(e.getLevel() instanceof ServerLevel level) || !e.getVanillaEvent().is(GameEventTags.VIBRATIONS)) return;
        if (e.getVanillaEvent().is(GameEvent.PROJECTILE_SHOOT) || e.getContext().affectedState() != null && e.getContext().affectedState().is(BlockTags.DAMPENS_VIBRATIONS)) return;
        Player who = e.getCause() instanceof Player p ? p : e.getCause() instanceof Projectile shot && shot.getOwner() instanceof Player p ? p : null;
        if (who == null || !who.canBeSeenAsEnemy()) return;
        if (who == e.getCause() && who.isSteppingCarefully() && e.getVanillaEvent().is(GameEventTags.IGNORE_VIBRATIONS_SNEAKING)) return;
        Vec3 at = e.getEventPosition();
        List<HushedPeeled> near = level.getEntitiesOfClass(HushedPeeled.class, AABB.ofSize(at, 2 * r, 2 * r, 2 * r), p -> p.isAlive() && p.distanceToSqr(at) <= r * r);
        if (near.isEmpty() || TrialCoreBlockEntity.foughtRound(level, at)) return; // a trial's noise brings no others in from the shoals
        for (HushedPeeled p : near) {
            if (who == e.getCause()) p.hear(level, who, at);
            else p.lure(level, at);
        }
    }

    /** Something thrown came down at {@code at}: it goes to look there, whatever it heard before, and learns nothing of who threw it. */
    private void lure(ServerLevel level, Vec3 at) {
        if (getTarget() == null && !isLeashed()) listen(level, at);
    }

    /** {@code who} made a noise at {@code at}. */
    void hear(ServerLevel level, Player who, Vec3 at) {
        long now = level.getGameTime();
        if (getTarget() != null) {
            if (getTarget() == who) lastSound = now;
            return;
        }
        if (isLeashed()) return;
        double close = VariantConfig.HEARS_CLOSE.get();
        boolean again = heard != null && now - heardAt > VariantConfig.GRACE.i();
        if (again || distanceToSqr(at) <= close * close) {
            heard = null;
            lastSound = now;
            setTarget(who);
            return;
        }
        if (heard == null) listen(level, at);
    }

    /** Test hook: something thrown came down at {@code at}. */
    public void noise(Vec3 at) {
        if (level() instanceof ServerLevel sl) lure(sl, at);
    }

    private void listen(ServerLevel level, Vec3 at) {
        manners().show("perk", at);
        heard = at;
        heardAt = level.getGameTime();
        walked = there = false;
        getNavigation().stop();
        playAmbientSound();
    }

    /** It has no eyes to meet: in the place of the stare, it loses prey that makes no sound. */
    @Override
    protected void stareBack(ServerLevel sl) {
        long now = sl.getGameTime();
        if (isLeashed() || heard != null && now - heardAt > VariantConfig.FORGETS.i()) heard = null;
        var target = letGo(sl);
        if (target == null) return;
        heard = null;
        if (hurtTime > 0) lastSound = now; // it feels a blow
        if (now - lastSound <= VariantConfig.LOSES.i() || distanceToSqr(target) < 2.5 * 2.5) return;
        for (WrappedGoal g : targetSelector.getAvailableGoals()) g.stop(); // or the one that remembers a blow would find it again
        setLastHurtByMob(null);
        setTarget(null);
        getNavigation().stop();
    }

    @Override
    public void setTarget(@Nullable net.minecraft.world.entity.LivingEntity target) {
        if (target != null && getTarget() == null) lastSound = level().getGameTime();
        super.setTarget(target);
    }

    @Override
    public void playStareSound() {} // nobody meets its eyes

    @Override
    public void playSound(SoundEvent sound, float volume, float pitch) {
        super.playSound(Voice.of(this, sound), volume, pitch);
    }

    /** It turns its head to a noise, then goes there and stands listening. */
    private final class ListenGoal extends Goal {
        ListenGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return heard != null && getTarget() == null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }

        @Override
        public void tick() {
            if (heard == null) return;
            getLookControl().setLookAt(heard.x, there ? getEyeY() : heard.y + 1, heard.z, 20, 40);
            long since = level().getGameTime() - heardAt; // begins again with each new place
            if (since < VariantConfig.GRACE.i() / 2 || there) return; // its head first
            if (distanceToSqr(heard) < 2.25 || since > 200) {
                there = true;
                getNavigation().stop();
            } else if (getNavigation().isDone() && (walked || !getNavigation().moveTo(heard.x, heard.y, heard.z, VariantConfig.COMES.get()))) there = true; // as near as it can get
            else walked = true;
        }
    }
}
