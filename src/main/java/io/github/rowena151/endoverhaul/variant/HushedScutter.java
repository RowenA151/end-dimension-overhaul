package io.github.rowena151.endoverhaul.variant;

import io.github.rowena151.endoverhaul.config.VariantConfig;
import io.github.rowena151.endoverhaul.enhance.Charging;
import io.github.rowena151.endoverhaul.prey.Scutter;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModVariants;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * The Hushed Scutter (2026-12-23): the Scutter of the deep's sculk, without eyes, on feelers as long as itself. It hears a monster coming,
 * through walls too, and rolls up with a call that a Sculk Sensor beside it hears: on a lead or in a pen it is a living alarm, in any
 * dimension. One that stays about and hunts nobody it grows used to. Endermen and others that hunt nobody just then don't trouble it.
 */
public class HushedScutter extends Scutter {
    /** Ticks between two times it listens. */
    private static final int LOOK = 10;
    /** Until it warns again (server). */
    private int warned;

    /** Monsters it has heard about it: for how many ticks, and when last, by entity id (server). */
    private final Map<Integer, int[]> known = new HashMap<>();

    public HushedScutter(EntityType<? extends HushedScutter> type, Level level) {
        super(type, level);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.removeAllGoals(g -> g instanceof LookAtPlayerGoal);
    }

    /** The food in a hand counts for more than its owner. */
    @Override
    protected boolean shies(Player p) {
        return !p.isHolding(this::isFood) && !Charging.trusts(this, p);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel sl) || !isAlive() || isNoAi() || isPassenger()) return;
        if (warned > 0) warned--;
        if ((tickCount + getId()) % LOOK != 0 || !startled(sl)) return;
        curl(40);
        if (warned > 0) return;
        warned = VariantConfig.ALARM_AGAIN.i();
        playSound(ModSounds.HUSHED_SCUTTER_ALARM.get(), 1.0F, getVoicePitch());
        gameEvent(GameEvent.ENTITY_ACTION);
    }

    /**
     * Whether one near is after somebody, or has only just come: to one that stays about and hunts nobody it grows used, or it would lie
     * rolled up all its life in the shoals, where a Crawler is never far.
     */
    private boolean startled(ServerLevel sl) {
        int now = tickCount;
        known.values().removeIf(k -> now - k[1] > VariantConfig.ALARM_KNOWS.i());
        boolean fright = false;
        for (Mob m : dangers(sl)) {
            int[] k = known.computeIfAbsent(m.getId(), id -> new int[2]);
            k[0] += LOOK;
            k[1] = now;
            fright |= m.getTarget() != null || m instanceof HushedPeeled p && p.heard() != null || k[0] <= VariantConfig.ALARM_USED.i();
        }
        return fright;
    }

    /** Whether something near means somebody harm. Public for tests. */
    public boolean danger(ServerLevel sl) {
        return !dangers(sl).isEmpty();
    }

    private List<Mob> dangers(ServerLevel sl) {
        double r = VariantConfig.ALARM_RANGE.get();
        return r <= 0 ? List.of() : sl.getEntitiesOfClass(Mob.class, getBoundingBox().inflate(r), m -> m instanceof Enemy && m.isAlive() && !m.isNoAi() && !m.isSilent() && m.distanceToSqr(this) <= r * r
                && (m instanceof HushedPeeled || !(m instanceof NeutralMob) || m.getTarget() != null));
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        HushedScutter child = ModVariants.HUSHED_SCUTTER.get().create(level);
        if (child != null) child.setPersistenceRequired();
        return child;
    }

    @Override
    public void playSound(SoundEvent sound, float volume, float pitch) {
        super.playSound(Voice.of(this, sound), volume, pitch);
    }
}
