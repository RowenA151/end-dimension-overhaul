package io.github.rowena151.endoverhaul.aberrant;

import io.github.rowena151.endoverhaul.entity.TheFirst;
import io.github.rowena151.endoverhaul.registry.ModAberrant;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.level.Level;

/**
 * An Aberrant Enderman (bestiary sphere 2): what a First becomes when a domain closes over it. It is an Enderman in every
 * way but its skin, so that other players can tell the story; the First, who attack nothing else, mourn it and hunt it.
 */
public class Aberrant extends EnderMan {
    public Aberrant(EntityType<? extends Aberrant> type, Level level) {
        super(type, level);
    }

    /** The First {@code f} becomes an Aberrant where it stands; null if another mod refused the change. */
    @Nullable
    public static Aberrant convert(ServerLevel level, TheFirst f) {
        if (!f.isAlive() || !net.neoforged.neoforge.event.EventHooks.canLivingConvert(f, ModAberrant.ABERRANT.get(), t -> {})) return null;
        Aberrant a = f.convertTo(ModAberrant.ABERRANT.get(), false);
        if (a == null) return null;
        a.setPersistenceRequired(); // the story stays where it happened
        // Its well loses a member; the village is less.
        var heart = f.heart();
        if (heart != null) heart.lost(f.getUUID());
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, a.getX(), a.getY() + 1.5, a.getZ(), 40, 0.3, 1.0, 0.3, 0.05);
        level.playSound(null, a.blockPosition(), io.github.rowena151.endoverhaul.registry.ModSounds.ABERRANT_SCREAM.get(), SoundSource.HOSTILE, 1.0F, 1.0F);
        net.neoforged.neoforge.event.EventHooks.onLivingConvert(f, a);
        return a;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        return isCreepy() ? io.github.rowena151.endoverhaul.registry.ModSounds.ABERRANT_SCREAM.get() : io.github.rowena151.endoverhaul.registry.ModSounds.ABERRANT_AMBIENT.get();
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source) {
        return io.github.rowena151.endoverhaul.registry.ModSounds.ABERRANT_HURT.get();
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return io.github.rowena151.endoverhaul.registry.ModSounds.ABERRANT_DEATH.get();
    }
}
