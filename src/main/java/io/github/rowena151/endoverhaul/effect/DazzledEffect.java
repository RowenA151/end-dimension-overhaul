package io.github.rowena151.endoverhaul.effect;

import io.github.rowena151.endoverhaul.config.SlingConfig;
import io.github.rowena151.endoverhaul.mixin.EffectParticlesAccessor;
import io.github.rowena151.endoverhaul.registry.ModSling;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;

/**
 * Dazzled: a mob that looked into a bursting Void Mote. It drops whoever it was after, an Enderman its anger too, and
 * gropes about; until it wears off it can't pick out a player again. Nothing happens to a player who has it.
 */
public class DazzledEffect extends MobEffect {
    private static final int COLOR = 0xB8FFF4;

    public DazzledEffect() {
        super(MobEffectCategory.HARMFUL, COLOR);
    }

    /** On a client, which isn't told a mob's effects: whether the sparkles round it are this effect's. */
    public static boolean shows(LivingEntity e) {
        var particles = e.getEntityData().get(EffectParticlesAccessor.endoverhaul$effectParticles());
        for (var p : particles)
            if (p instanceof ColorParticleOption c && Math.round(c.getRed() * 255) == (COLOR >> 16 & 255) && Math.round(c.getGreen() * 255) == (COLOR >> 8 & 255)
                    && Math.round(c.getBlue() * 255) == (COLOR & 255)) return true;
        return false;
    }

    /** The burst itself: every monster and every angry animal near enough that sees it. Returns how many it dazzled. */
    public static int flash(ServerLevel level, Vec3 at, @Nullable Entity by) {
        level.playSound(null, at.x, at.y, at.z, ModSounds.VOID_MOTE_BURST.get(), SoundSource.NEUTRAL, 1.0F, 0.95F + level.random.nextFloat() * 0.1F);
        level.sendParticles(ParticleTypes.FLASH, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 40, 0.15, 0.15, 0.15, 0.22);
        level.sendParticles(ModWeather.VOID_SPARK.get(), at.x, at.y, at.z, 24, 0.3, 0.3, 0.3, 0.15);
        double r = SlingConfig.dazzleRange();
        int n = 0;
        for (Mob m : level.getEntitiesOfClass(Mob.class, AABB.ofSize(at, r * 2, r * 2, r * 2), Mob::isAlive)) {
            if (!(m instanceof Enemy || m.getTarget() != null) || Grounding.boss(m) || m.getType().is(ModSling.UNDAZZLED)) continue;
            if (m.getEyePosition().distanceToSqr(at) > r * r) continue;
            if (level.clip(new ClipContext(at, m.getEyePosition(), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, m)).getType() != HitResult.Type.MISS) continue;
            if (m.addEffect(new MobEffectInstance(ModSling.DAZZLED, SlingConfig.dazzleTicks()), by)) {
                lose(m);
                io.github.rowena151.endoverhaul.fray.Frays.dazzle(m, SlingConfig.dazzleTicks(), by instanceof Player p ? p : null); // it strikes at whatever is nearest
                n++;
            }
        }
        return n;
    }

    /** Forgets whoever it was after. */
    private static void lose(Mob m) {
        if (m instanceof NeutralMob angry) angry.stopBeingAngry();
        m.setTarget(null);
        if (m.getBrain().hasMemoryValue(MemoryModuleType.ATTACK_TARGET)) m.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
        m.getNavigation().stop();
    }

    public static void onTarget(LivingChangeTargetEvent e) {
        if (e.getNewAboutToBeSetTarget() instanceof Player && e.getEntity().hasEffect(ModSling.DAZZLED)) e.setCanceled(true);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % 12 == 0;
    }

    /** Gropes about: turns its head this way and that, takes a few steps, with sparks still before its eyes. */
    @Override
    public boolean applyEffectTick(LivingEntity e, int amplifier) {
        if (!(e instanceof Mob m) || !(m.level() instanceof ServerLevel level)) return true;
        if (m.getTarget() instanceof Player) lose(m); // it had one from before
        double turn = m.getRandom().nextDouble() * Math.PI * 2, x = m.getX() + Math.cos(turn) * 3, z = m.getZ() + Math.sin(turn) * 3;
        m.getLookControl().setLookAt(x, m.getEyeY() + m.getRandom().nextGaussian(), z, 60, 60);
        if (m.getTarget() == null && m.onGround()) m.getNavigation().moveTo(x, m.getY(), z, 0.7);
        Vec3 eye = m.getEyePosition().add(m.getLookAngle().scale(m.getBbWidth() * 0.6));
        level.sendParticles(ModWeather.VOID_SPARK.get(), eye.x, eye.y + 0.1, eye.z, 3, 0.2, 0.15, 0.2, 0.02);
        return true;
    }
}
