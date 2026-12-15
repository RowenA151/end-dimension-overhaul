package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.domain.DomainSync;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * A cleared domain goes quiet (docs/16): the Chorus Grove's far wingbeats and chain creaks play only while the player
 * stands in a living domain. The low wind stays, so a dead grove still sounds like a place, just an emptier one.
 */
public final class GroveAmbience {
    private GroveAmbience() {}

    static void register() {
        NeoForge.EVENT_BUS.addListener((PlaySoundEvent e) -> {
            var sound = e.getSound();
            if (sound == null || !quiet(sound.getLocation())) return;
            e.setSound(null);
        });
    }

    /** True for a grove addition that should not play here and now. */
    static boolean quiet(net.minecraft.resources.ResourceLocation id) {
        if (!id.equals(ModSounds.AMBIENT_DOMAIN_ADDITIONS.getId())) return false;
        var level = Minecraft.getInstance().level;
        return level != null && level.dimension() == Level.END && !DomainSync.clientInDomain;
    }
}
