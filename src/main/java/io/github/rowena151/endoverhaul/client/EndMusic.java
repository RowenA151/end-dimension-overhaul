package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.domain.DomainSync;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.Music;
import net.minecraft.sounds.Musics;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.SelectMusicEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * The End's music by zone (docs/16): the domain theme, rare, in a living domain; very rare sparse piano in the Wastes;
 * high strings up in the sky biomes; the fight's own track while a dragon's bar is up; nothing in a cleared domain or by a First well. Everywhere else
 * in the End vanilla's End music stays. The Lattice silences all of it (LatticeClient runs after this).
 */
public final class EndMusic {
    private EndMusic() {}

    private static Music domain, wastes;
    private static int domainMin = -1, domainMax, wastesMin = -1, wastesMax;
    private static Music fight, sky;

    static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, EndMusic::onSelect);
    }

    private static void onSelect(SelectMusicEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.level.dimension() != Level.END || !EndOverhaulConfig.endMusic()) return;
        Music original = e.getOriginalMusic();
        if (original == Musics.END_BOSS) {
            if (fight == null) fight = new Music(ModSounds.MUSIC_FIGHT, 0, 0, true);
            e.setMusic(fight);
            return;
        }
        if (original != Musics.END) return; // a menu or screen's own music
        Music pick = pick(mc);
        // Leaving a zone lets one of our rare tracks play out rather than cutting it for vanilla's (which replaces).
        if (pick == Musics.END && ours(e.getPlayingMusic())) pick = END_GENTLE;
        e.setMusic(pick);
    }

    /** Vanilla's End music that never cuts a playing track. */
    private static final Music END_GENTLE = new Music(net.minecraft.sounds.SoundEvents.MUSIC_END, 6000, 24000, false);
    private static Music silence;

    private static boolean ours(@javax.annotation.Nullable net.minecraft.client.resources.sounds.SoundInstance playing) {
        if (playing == null) return false;
        var id = playing.getLocation();
        return id.equals(ModSounds.MUSIC_DOMAIN.getId()) || id.equals(ModSounds.MUSIC_WASTES.getId()) || id.equals(ModSounds.MUSIC_SKY.getId());
    }

    /**
     * Silence that still counts: an event with no sounds. Null music would zero vanilla's delay, so music would start
     * the moment the player stepped out; this one stops what plays and lets the usual End delay run on.
     */
    private static Music silence() {
        if (silence == null) silence = new Music(ModSounds.MUSIC_SILENCE, 6000, 24000, true);
        return silence;
    }

    private static Music pick(Minecraft mc) {
        // The sky is its own place, whatever lives below it.
        if (io.github.rowena151.endoverhaul.skylife.SkyHold.inSky(mc.level, mc.player.position())) return skyMusic();
        // The domain's music follows the life round the player (V1-A), as its haze and ambience do.
        if (DomainSync.clientLife(mc.level.dimension(), mc.player.getX(), mc.player.getZ()) >= EndOverhaulConfig.lifeMusicMin()) return domainMusic();
        var biome = mc.level.getBiome(mc.player.blockPosition());
        if (biome.is(EndOverhaul.id("chorus_grove")) || biome.is(EndOverhaul.id("first_margin")) || biome.is(EndOverhaul.id("breath_fen")))
            return silence(); // cleared domain, First well, a dead Breath Fen (docs/20: no sound)
        if (biome.is(EndOverhaul.id("end_wastes")) || biome.is(EndOverhaul.id("obsidian_wastes")) || biome.is(EndOverhaul.id("duskcap_forest"))
                || biome.is(EndOverhaul.id("inverted_shelf")))
            return wastesMusic(); // the Wastes, their V1-I patches and the Inverted Shelf
        return Musics.END;
    }

    private static Music skyMusic() {
        int min = io.github.rowena151.endoverhaul.config.SkyLifeConfig.musicMinDelay(), max = io.github.rowena151.endoverhaul.config.SkyLifeConfig.musicMaxDelay();
        if (sky == null || min != sky.getMinDelay() || max != sky.getMaxDelay()) sky = new Music(ModSounds.MUSIC_SKY, min, max, false);
        return sky;
    }

    private static Music domainMusic() {
        int min = EndOverhaulConfig.domainMusicMinDelay(), max = EndOverhaulConfig.domainMusicMaxDelay();
        if (domain == null || min != domainMin || max != domainMax) {
            domain = new Music(ModSounds.MUSIC_DOMAIN, min, max, false);
            domainMin = min;
            domainMax = max;
        }
        return domain;
    }

    private static Music wastesMusic() {
        int min = EndOverhaulConfig.wastesMusicMinDelay(), max = EndOverhaulConfig.wastesMusicMaxDelay();
        if (wastes == null || min != wastesMin || max != wastesMax) {
            wastes = new Music(ModSounds.MUSIC_WASTES, min, max, false);
            wastesMin = min;
            wastesMax = max;
        }
        return wastes;
    }
}
