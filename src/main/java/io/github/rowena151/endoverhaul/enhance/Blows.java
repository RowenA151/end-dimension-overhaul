package io.github.rowena151.endoverhaul.enhance;

import io.github.rowena151.endoverhaul.config.EnhanceConfig;
import io.github.rowena151.endoverhaul.registry.ModEnhance;
import io.github.rowena151.endoverhaul.registry.ModGear;
import io.github.rowena151.endoverhaul.registry.ModOvercharge;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;

/** What an enhanced blow, shot or shield does to a creature. The great ones ({@code #endoverhaul:shrugs_off_chains}, bosses) aren't moved by any of it. */
final class Blows {
    private Blows() {}

    /** Game time each creature may be thrown again. Server thread only. */
    private static final Map<LivingEntity, Long> THROWN = new WeakHashMap<>();
    /** To do once this tick's blows have had their say: a hit's own knock comes after it, and would undo a throw. */
    private static final List<Runnable> LATER = new ArrayList<>();

    static void later(Runnable r) {
        LATER.add(r);
    }

    static void forget() {
        LATER.clear();
    }

    static void endOfTick() {
        if (LATER.isEmpty()) return;
        List<Runnable> now = List.copyOf(LATER);
        LATER.clear();
        now.forEach(Runnable::run);
    }

    static boolean moves(LivingEntity e) {
        return e.isAlive() && !e.getType().is(ModGear.SHRUGS_OFF_CHAINS) && !e.getType().is(Tags.EntityTypes.BOSSES) && !e.isSpectator()
                && !(e instanceof net.minecraft.world.entity.decoration.ArmorStand);
    }

    static void pin(LivingEntity e, int level) {
        e.addEffect(new MobEffectInstance(ModOvercharge.PINNED, EnhanceConfig.PIN.ticks(level), 0, false, true, true));
    }

    /** Off its feet, and it hangs there for a moment. */
    static void hang(ServerLevel sl, LivingEntity e, int level) {
        if (!moves(e)) return;
        later(() -> {
            if (!e.isAlive()) return;
            e.addEffect(new MobEffectInstance(ModEnhance.ADRIFT, EnhanceConfig.HANG.ticks(level), 0, false, false, true));
            Vec3 v = e.getDeltaMovement();
            double lift = EnhanceConfig.HANG_LIFT.get() * (1 - resists(e));
            push(e, new Vec3(v.x * 0.6, Math.max(v.y, lift), v.z * 0.6));
            sl.sendParticles(ModWeather.VOID_SPARK.get(), e.getX(), e.getY() + 0.1, e.getZ(), 10, e.getBbWidth() * 0.4, 0.1, e.getBbWidth() * 0.4, 0.02);
            sl.playSound(null, e.getX(), e.getY(), e.getZ(), ModSounds.ENHANCE_HANG.get(), e.getSoundSource(), 0.8F, 0.8F);
        });
    }

    /** {@code blocks} up, times what {@code level} gives; the ground it stood on goes with it a little. */
    static void throwUp(ServerLevel sl, LivingEntity e, double blocks, int level) {
        if (!moves(e)) return;
        long now = sl.getGameTime();
        Long rest = THROWN.get(e);
        if (rest != null && now < rest) return;
        THROWN.remove(e);
        THROWN.put(e, now + EnhanceConfig.THROW_REST.i());
        double high = blocks * EnhanceConfig.THROW_MORE.at(level) * (1 - resists(e));
        if (high < 0.1) return;
        double up = EnhanceMath.speedFor(high, Math.max(0.01, e.getAttributeValue(Attributes.GRAVITY)));
        later(() -> {
            if (!e.isAlive()) return;
            e.stopRiding();
            var ground = sl.getBlockState(e.getOnPos());
            if (!ground.isAir()) sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), e.getX(), e.getY() + 0.05, e.getZ(), 24, e.getBbWidth() * 0.5, 0.05, e.getBbWidth() * 0.5, 0.15);
            sl.sendParticles(ModWeather.VOID_SPARK.get(), e.getX(), e.getY() + 0.2, e.getZ(), 14, e.getBbWidth() * 0.4, 0.2, e.getBbWidth() * 0.4, 0.08);
            Vec3 v = e.getDeltaMovement();
            push(e, new Vec3(v.x * 0.4, up, v.z * 0.4));
            e.setOnGround(false);
            sl.playSound(null, e.getX(), e.getY(), e.getZ(), ModSounds.ENHANCE_UPFALL.get(), e.getSoundSource(), 1.0F, high > 8 ? 0.8F : 1.0F);
        });
    }

    private static double resists(LivingEntity e) {
        return Math.min(1, e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
    }

    private static void push(LivingEntity e, Vec3 v) {
        e.setDeltaMovement(v);
        e.hasImpulse = true;
        e.hurtMarked = true; // a player's own client moves them
    }
}
