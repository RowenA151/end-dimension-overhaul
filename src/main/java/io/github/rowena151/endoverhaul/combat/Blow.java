package io.github.rowena151.endoverhaul.combat;

/**
 * The numbers of one melee attack (config section {@code mobCombat}).
 *
 * @param min      it starts with at least this many blocks between it and its target...
 * @param reach    ...and at most this many, hitbox to hitbox; the blow lands within the same reach
 * @param windup   ticks it holds its warning pose, turning with its target
 * @param recover  ticks it stands after a blow that landed
 * @param miss     ticks it stands open after one that was dodged or met a shield
 * @param cooldown ticks from the end of that until it may start this attack again
 * @param damage   times its attack damage
 * @param step     most blocks it steps in as it strikes
 */
public record Blow(double min, double reach, int windup, int recover, int miss, int cooldown, double damage, double step) {}
