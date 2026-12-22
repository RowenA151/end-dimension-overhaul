package io.github.rowena151.endoverhaul.combat;

import io.github.rowena151.endoverhaul.config.MobCombatConfig;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;

/**
 * The {@link Turns} of each level (server thread only). Every attack of the mod's common creatures claims one before it
 * winds up; a boss's own attacks never do, so its helpers can't hold it back.
 */
public final class AttackTurns {
    private AttackTurns() {}

    private static final Map<Level, Turns> LEVELS = new WeakHashMap<>();

    private static Turns of(Mob m) {
        return LEVELS.computeIfAbsent(m.level(), l -> new Turns());
    }

    /** Takes {@code m}'s turn on {@code target} for up to {@code hold} ticks; false if it must wait. */
    public static boolean claim(Mob m, LivingEntity target, int hold) {
        return of(m).claim(target.getUUID(), m.getId(), m.level().getGameTime(), hold, MobCombatConfig.attackers(m.level().getDifficulty()), MobCombatConfig.gap());
    }

    /** Could {@code m} have a turn on {@code target} soon, or are all places taken? */
    public static boolean open(Mob m, LivingEntity target) {
        return of(m).open(target.getUUID(), m.getId(), m.level().getGameTime(), MobCombatConfig.attackers(m.level().getDifficulty()));
    }

    /** How many are attacking {@code target} now (winding up or striking). */
    public static int attacking(Mob m, LivingEntity target) {
        return of(m).holding(target.getUUID(), Integer.MIN_VALUE, m.level().getGameTime());
    }

    /** {@code m} is done: the next may start. */
    public static void release(Mob m, LivingEntity target) {
        of(m).release(target.getUUID(), m.getId(), m.level().getGameTime());
    }
}
