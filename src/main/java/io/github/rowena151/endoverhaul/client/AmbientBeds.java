package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.config.AmbienceConfig;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.domain.DomainSync;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * How loud a biome's bed is, beyond the biome handler's own fade: the Hush shuts it off, the music
 * pushes it down so the two never fight ({@code sound.bedUnderMusic}), and the beds that belong to dragons follow the
 * life round the player.
 */
public final class AmbientBeds {
    private AmbientBeds() {}

    /** Music now playing, heard as it starts: the music manager keeps its own to itself, and several may overlap. */
    private static final List<SoundInstance> MUSIC = new ArrayList<>();
    private static float share = 1.0F;

    static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (PlaySoundEvent e) -> {
            SoundInstance s = e.getSound();
            if (s != null && s.getSource() == SoundSource.MUSIC) MUSIC.add(s);
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick());
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        // With the music slider at 0 the engine drops a piece's channel but goes on calling it active, for good.
        if (mc.options.getSoundSourceVolume(SoundSource.MUSIC) <= 0) MUSIC.clear();
        MUSIC.removeIf(s -> !mc.getSoundManager().isActive(s));
        boolean heard = !MUSIC.isEmpty();
        share = ease(share, heard ? AmbienceConfig.bedUnderMusic() : 1.0F, AmbienceConfig.bedEaseSeconds());
    }

    /** One tick's step from {@code now} toward {@code want}, taking {@code seconds} to go all the way from 0 to 1. */
    static float ease(float now, float want, float seconds) {
        return Mth.approach(now, want, 1.0F / (20.0F * seconds));
    }

    /** What to scale the biome bed {@code id}'s volume by, here and now. Beds of the End only: other dimensions' stay as they are. */
    public static float volume(ResourceLocation id) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.level.dimension() != Level.END) return 1.0F;
        float v = WeatherClient.bedVolume() * share;
        if (id.equals(ModSounds.AMBIENT_DOMAIN_LOOP.getId()) || id.equals(ModSounds.AMBIENT_DUSKCAP_LOOP.getId())) {
            // It swells and fades with the life round the player (V1-A), never quite to nothing.
            float floor = (float) EndOverhaulConfig.lifeLoopFloor();
            v *= floor + (1 - floor) * (float) DomainSync.clientLife(mc.level.dimension(), mc.player.getX(), mc.player.getZ());
        }
        if (id.equals(ModSounds.AMBIENT_RIBBONS_LOOP.getId())) v *= OpenAir.bedSwell(); // the wind there rises and falls with its gusts
        return v;
    }
}
