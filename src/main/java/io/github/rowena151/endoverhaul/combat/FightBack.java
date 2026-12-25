package io.github.rowena151.endoverhaul.combat;

import io.github.rowena151.endoverhaul.config.FightBackConfig;
import io.github.rowena151.endoverhaul.family.Member;
import io.github.rowena151.endoverhaul.fray.Frays;
import io.github.rowena151.endoverhaul.fray.Strays;
import javax.annotation.Nullable;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Peaceful creatures that don't take a blow lying down (Rowen 2026-12-23): struck, a Vaulter butts, a school of Skylances
 * charges, a Reedlance bites and a Tideray stings. Each answers a blow once, with a warning of its own, and then makes off.
 * They hold no grudge: to {@link Frays} they are timid like the rest. This says whom any of them may answer.
 */
public final class FightBack {
    private FightBack() {}

    /** Whoever struck {@code m} with {@code source}, if it or its company may answer them; else null. {@code m} may be dead of it, or too young to answer itself. */
    @Nullable
    public static LivingEntity culprit(Mob m, DamageSource source) {
        return source.getEntity() instanceof LivingEntity by && angers(m, by) ? by : null;
    }

    /** May {@code m} strike at {@code by}? Never a young one of the {@code family/} creatures, one that somebody keeps, nor at its own side, a dragon or whom nothing can hurt. */
    public static boolean may(Mob m, LivingEntity by) {
        return !(m instanceof Member && m.isBaby()) && angers(m, by);
    }

    private static boolean angers(Mob m, LivingEntity by) {
        return FightBackConfig.enabled() && by != m && by.isAlive() && !by.isRemoved() && by.level() == m.level() && m.level().getDifficulty() != Difficulty.PEACEFUL
                && !(by instanceof Player p && (p.isCreative() || p.isSpectator())) && !Frays.apart(by) && !Frays.kin(m, by) && !m.isAlliedTo(by) && m.canAttack(by)
                && !m.isNoAi() && !Strays.kept(m);
    }

    /**
     * {@code by}'s breath or wave meets {@code e}: hurts it, without vanilla's own knock. Returns whether it is thrown as well:
     * not behind a shield, but also when it was hurt a moment ago, or the damage is set to none.
     */
    public static boolean sweeps(Mob by, LivingEntity e, double damage) {
        DamageSource s = by.damageSources().mobAttack(by);
        if (e.isInvulnerableTo(s)) return false;
        boolean shielded = e.isDamageSourceBlocked(s), just = e.invulnerableTime > 10;
        Vec3 motion = e.getDeltaMovement();
        boolean hurt = e.hurt(s, (float) damage);
        e.setDeltaMovement(motion);
        return e.isAlive() && !shielded && (hurt || just || damage <= 0);
    }
}
