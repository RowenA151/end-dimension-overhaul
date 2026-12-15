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
 * the fight's own track while a dragon's bar is up; nothing in a cleared domain or by a First village. Everywhere else
 * in the End vanilla's End music stays. The Lattice silences all of it (LatticeClient runs after this).
 */
public final class EndMusic {
    private EndMusic() {}

    private static Music domain, wastes;
    private static int domainMin = -1, domainMax, wastesMin = -1, wastesMax;
    private static Music fight;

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
        e.setMusic(pick(mc));
    }

    private static Music pick(Minecraft mc) {
        if (DomainSync.clientInDomain) return domainMusic();
        var biome = mc.level.getBiome(mc.player.blockPosition());
        if (biome.is(EndOverhaul.id("chorus_grove")) || biome.is(EndOverhaul.id("first_margin"))) return null; // cleared domain, First village
        if (biome.is(EndOverhaul.id("end_wastes"))) return wastesMusic();
        return Musics.END;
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
