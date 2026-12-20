package io.github.rowena151.endoverhaul.effect;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.item.UnstableChorusFruitItem;
import io.github.rowena151.endoverhaul.registry.ModChorus;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;

/**
 * Unstable (from Unstable Chorus Fruit): the next hit you take blinks you a few blocks away instead of knocking you
 * back, and uses the effect up. A hit is damage with an attacker or a projectile behind it.
 */
public class UnstableEffect extends MobEffect {
    private static final String BLINKED = "endoverhaul_unstable_blink";

    public UnstableEffect() {
        super(MobEffectCategory.NEUTRAL, 0xE0309A);
    }

    /** After the damage of a hit: blink away, spend the effect, and mark this tick so its knockback is dropped. */
    public static void onDamage(LivingDamageEvent.Post e) {
        LivingEntity v = e.getEntity();
        if (!(v.level() instanceof ServerLevel level) || !v.hasEffect(ModChorus.UNSTABLE)) return;
        if (e.getSource().getEntity() == null && e.getSource().getDirectEntity() == null) return;
        double x = v.getX(), y = v.getY() + v.getBbHeight() / 2, z = v.getZ();
        v.removeEffect(ModChorus.UNSTABLE);
        v.getPersistentData().putLong(BLINKED, level.getGameTime());
        if (UnstableChorusFruitItem.teleport(level, v, EndOverhaulConfig.unstableBlinkReach(), 0.5))
            level.sendParticles(ParticleTypes.PORTAL, x, y, z, 24, 0.3, 0.5, 0.3, 0.6);
    }

    /** The hit that blinked you this tick pushes nothing. */
    public static void onKnockBack(LivingKnockBackEvent e) {
        LivingEntity v = e.getEntity();
        if (v.level() instanceof ServerLevel level && v.getPersistentData().contains(BLINKED)) {
            if (v.getPersistentData().getLong(BLINKED) == level.getGameTime()) e.setCanceled(true);
            else v.getPersistentData().remove(BLINKED);
        }
    }
}
