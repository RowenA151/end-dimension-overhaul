package io.github.rowena151.endoverhaul.dungeon;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * One repeatable dungeon's run, as its Trial Core keeps it (change plan, Dec 21: "a key, a timer, waves, and a cooldown
 * per player", on the Trial Chamber model). Pure state over game ticks, no Minecraft types, so the rules unit test.
 *
 * <ul>
 * <li><b>Idle</b>: anyone not on their own cooldown here may start a run (a keyed one with a Threshold Key).</li>
 * <li><b>Active</b>: {@link #waves()} waves in turn, the whole run against one clock ({@link #endsAt()}). A wave is
 * cleared when all its creatures are gone; the next one comes after a short pause. Every player who fights in the
 * arena joins the run.</li>
 * <li><b>Cleared</b>: each fighter not already on cooldown here is owed one opening of the vault and goes on cooldown
 * here for {@code cooldownTicks}; the core rests a moment ({@code clearRestTicks}) and is idle again for the others.</li>
 * <li><b>Failed</b> (time ran out, or everyone left): nothing is owed, nobody goes on cooldown, and the core rests for
 * {@code failRestTicks}.</li>
 * </ul>
 */
public final class TrialRun {
    public enum Phase {
        IDLE, ACTIVE, RESTING
    }

    /** What a check of the clock or a cleared wave led to. */
    public enum Outcome {
        NOTHING, NEXT_WAVE, CLEARED, FAILED, READY
    }

    /** The rule numbers (config {@code dungeons.*}), all in ticks. */
    public record Rules(int runTicks, int cooldownTicks, int clearRestTicks, int failRestTicks) {
        public static final Rules DEFAULT = new Rules(6 * 60 * 20, 30 * 60 * 20, 10 * 20, 30 * 20);
    }

    private Phase phase = Phase.IDLE;
    private int wave;
    private int waves;
    private long endsAt;
    private long restsUntil;
    private boolean keyed;
    private final Set<UUID> fighters = new LinkedHashSet<>();
    private final Map<UUID, Long> cooldowns = new HashMap<>();

    public Phase phase() {
        return phase;
    }

    /** The wave being fought, 0-based (meaningful while active). */
    public int wave() {
        return wave;
    }

    public int waves() {
        return waves;
    }

    public long endsAt() {
        return endsAt;
    }

    public long restsUntil() {
        return restsUntil;
    }

    public boolean keyed() {
        return keyed;
    }

    public Set<UUID> fighters() {
        return fighters;
    }

    /** Every player's cooldown here: the game tick it runs out. */
    public Map<UUID, Long> cooldowns() {
        return cooldowns;
    }

    /** Ticks left on the run's clock at {@code now} (0 when not active). */
    public long timeLeft(long now) {
        return phase == Phase.ACTIVE ? Math.max(0, endsAt - now) : 0;
    }

    /** Ticks left on {@code player}'s cooldown here at {@code now} (0: none). */
    public long cooldownLeft(UUID player, long now) {
        Long until = cooldowns.get(player);
        return until == null ? 0 : Math.max(0, until - now);
    }

    public boolean onCooldown(UUID player, long now) {
        return cooldownLeft(player, now) > 0;
    }

    /** Whether {@code player} may start a run at {@code now}: the core is idle (or done resting) and they are off cooldown here. */
    public boolean canStart(UUID player, long now) {
        tick(now);
        return phase == Phase.IDLE && !onCooldown(player, now);
    }

    /** Starts a run of {@code waves} waves at {@code now}, {@code starter} its first fighter. False if it may not start. */
    public boolean start(UUID starter, long now, int waves, boolean keyed, Rules rules) {
        if (!canStart(starter, now) || waves <= 0) return false;
        phase = Phase.ACTIVE;
        wave = 0;
        this.waves = waves;
        this.keyed = keyed;
        endsAt = now + Math.max(1, rules.runTicks());
        fighters.clear();
        fighters.add(starter);
        return true;
    }

    /** {@code player} fights in this run (seen in the arena while it is active). */
    public void join(UUID player) {
        if (phase == Phase.ACTIVE) fighters.add(player);
    }

    /**
     * The current wave's creatures are all gone at {@code now}: the next wave ({@link Outcome#NEXT_WAVE}), or the run is
     * cleared ({@link Outcome#CLEARED}; {@code owed} gains every fighter who was off cooldown, who now go on it).
     */
    public Outcome waveCleared(long now, Rules rules, Set<UUID> owed) {
        if (phase != Phase.ACTIVE) return Outcome.NOTHING;
        if (now >= endsAt) return fail(now, rules);
        if (wave + 1 < waves) {
            wave++;
            return Outcome.NEXT_WAVE;
        }
        for (UUID f : fighters)
            if (!onCooldown(f, now)) {
                owed.add(f);
                cooldowns.put(f, now + Math.max(0, rules.cooldownTicks()));
            }
        phase = Phase.RESTING;
        restsUntil = now + Math.max(0, rules.clearRestTicks());
        return Outcome.CLEARED;
    }

    /** The run ends unwon at {@code now} (time ran out, or every fighter left). */
    public Outcome fail(long now, Rules rules) {
        if (phase != Phase.ACTIVE) return Outcome.NOTHING;
        phase = Phase.RESTING;
        restsUntil = now + Math.max(0, rules.failRestTicks());
        return Outcome.FAILED;
    }

    /**
     * The clock at {@code now}: an active run whose time is up fails ({@link Outcome#FAILED}, only once
     * {@code rules} is given), a resting core becomes idle ({@link Outcome#READY}), and spent cooldowns are dropped.
     */
    public Outcome tick(long now, Rules rules) {
        cooldowns.values().removeIf(until -> until <= now);
        if (phase == Phase.ACTIVE && rules != null && now >= endsAt) return fail(now, rules);
        if (phase == Phase.RESTING && now >= restsUntil) {
            phase = Phase.IDLE;
            fighters.clear();
            return Outcome.READY;
        }
        return Outcome.NOTHING;
    }

    private void tick(long now) {
        tick(now, null);
    }

    /** Puts back a saved run (the core's block entity loading). */
    public void restore(Phase phase, int wave, int waves, long endsAt, long restsUntil, boolean keyed, Set<UUID> fighters, Map<UUID, Long> cooldowns) {
        this.phase = phase;
        this.wave = wave;
        this.waves = waves;
        this.endsAt = endsAt;
        this.restsUntil = restsUntil;
        this.keyed = keyed;
        this.fighters.clear();
        this.fighters.addAll(fighters);
        this.cooldowns.clear();
        this.cooldowns.putAll(cooldowns);
    }
}
