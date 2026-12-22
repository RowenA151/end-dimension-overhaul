package io.github.rowena151.endoverhaul.sound;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.pond.TearFrog;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;

/** A Tear Frog runs on the vanilla frog's brain, which plays the vanilla frog's leap, tongue and gulp: swapped for its own. */
@EventBusSubscriber(modid = EndOverhaul.MODID)
public final class TearFrogVoice {
    private TearFrogVoice() {}

    @SubscribeEvent
    static void onSound(PlayLevelSoundEvent.AtEntity e) {
        if (!(e.getEntity() instanceof TearFrog) || e.getSound() == null) return;
        SoundEvent own = own(e.getSound().value());
        if (own != null) e.setSound(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(own));
    }

    private static SoundEvent own(SoundEvent s) {
        if (s == SoundEvents.FROG_LONG_JUMP) return ModSounds.TEAR_FROG_JUMP.get();
        if (s == SoundEvents.FROG_TONGUE) return ModSounds.TEAR_FROG_TONGUE.get();
        if (s == SoundEvents.FROG_EAT) return ModSounds.TEAR_FROG_EAT.get();
        return s == SoundEvents.FROG_STEP ? ModSounds.TEAR_FROG_STEP.get() : null;
    }
}
