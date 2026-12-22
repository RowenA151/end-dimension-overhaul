package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundSource;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Stands in every biome in turn and logs what its air sounds like ({@code TOUR SOUND}: each ambient sound still playing
 * and how loud, a bed is lower while the End's music plays), then with music surely on and surely off. Run with {@code ALSOFT_DRIVERS=null scripts/tour.sh ambience}.
 * The {@code ambience-check} stops break a row of blocks and play every sound event of the mod, and log what was heard and what stayed silent.
 */
final class AmbienceTour {
    private AmbienceTour() {}

    private static final String HERE = "execute at @s run fillbiome ~-8 ~-8 ~-8 ~8 ~8 ~8 endoverhaul:";
    private static final List<SoundInstance> HEARD = new ArrayList<>();

    static void stops(VisualPassTour.Sink sink) {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (PlaySoundEvent e) -> {
            if (e.getSound() != null && e.getSound().getSource() == SoundSource.AMBIENT) HEARD.add(e.getSound());
        });
        sink.add("ambience-go", List.of("gamemode creative @s", "gamerule doMobSpawning false", "execute in minecraft:the_end run tp @s 3000 120 3000",
                "execute at @s run fill ~-3 ~-1 ~-3 ~3 ~-1 ~3 minecraft:end_stone"), 100, () -> {});
        for (String b : List.of("end_wastes", "obsidian_wastes", "ribbons", "first_margin", "crystal_shelf", "chorus_grove", "void_kelp_forest", "duskcap_forest", "breath_fen",
                "inverted_shelf", "weeping_grotto", "crystal_hollow", "lantern_hollow", "heart_hollow", "deep_breach", "high_roost", "halo", "wyrm_cradle", "moult", "starward_shoals")) {
            sink.add("ambience-" + b, List.of(HERE + b), 100, () -> {});
            sink.add("ambience-heard-" + b, List.of(), 2, () -> report(b));
        }
        sink.add("ambience-music", List.of(HERE + "end_wastes"), 120, () -> Minecraft.getInstance().execute(() ->
                Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forMusic(ModSounds.MUSIC_DISC_LATTICE.get()))));
        sink.add("ambience-music-over", List.of(), 120, () -> {
            report("under music");
            Minecraft.getInstance().execute(() -> Minecraft.getInstance().getSoundManager().stop(null, SoundSource.MUSIC));
        });
        sink.add("ambience-after", List.of(), 20, () -> report("after music"));
        soundcheck(sink);
    }

    private static void soundcheck(VisualPassTour.Sink sink) {
        List<String> broken = new ArrayList<>();
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (PlaySoundEvent e) -> {
            if (e.getSound() != null && e.getSound().getSource() == SoundSource.BLOCKS) broken.add(e.getSound().getLocation().toString());
        });
        sink.add("ambience-check-go", List.of("gamemode creative @s", "gamerule doMobSpawning false", "execute in minecraft:the_end run tp @s 3000 120 3000",
                "execute at @s run fill ~-3 ~-1 ~-3 ~3 ~-1 ~3 minecraft:end_stone"), 100, () -> {});
        sink.add("ambience-check-sky", List.of(), 30, () -> EndOverhaul.LOGGER.info("TOUR SOUND open to the sky: {}", WeatherSounds.open()));
        sink.add("ambience-check-roof", List.of("execute at @s run fill ~-8 ~12 ~-8 ~8 ~12 ~8 minecraft:end_stone"), 60, () -> {});
        sink.add("ambience-check-roofed", List.of("execute at @s run fill ~-8 ~12 ~-8 ~8 ~12 ~8 minecraft:air"), 5,
                () -> EndOverhaul.LOGGER.info("TOUR SOUND open under a roof: {}", WeatherSounds.open()));
        List<String> blocks = List.of("minecraft:end_stone", "minecraft:end_stone_bricks", "endoverhaul:void_slate", "endoverhaul:shelf_crystal", "endoverhaul:chorus_loam",
                "endoverhaul:duskcap", "endoverhaul:breath_gel_block", "endoverhaul:void_altar", "endoverhaul:culture_cauldron");
        List<String> cmds = new ArrayList<>();
        for (String b : blocks) {
            cmds.add("execute at @s run setblock ~ ~1 ~2 " + b);
            cmds.add("execute at @s run setblock ~ ~1 ~2 minecraft:air destroy");
        }
        sink.add("ambience-check-break", cmds, 20, broken::clear);
        sink.add("ambience-check-broken", List.of(), 5, () -> EndOverhaul.LOGGER.info("TOUR SOUND broke {} blocks: {}", blocks.size(), broken));
        sink.add("ambience-check-all", List.of(), 40, () -> {
            Minecraft mc = Minecraft.getInstance();
            mc.execute(() -> {
                List<String> silent = new ArrayList<>();
                int n = 0;
                for (var e : BuiltInRegistries.SOUND_EVENT) {
                    if (!e.getLocation().getNamespace().equals(EndOverhaul.MODID)) continue;
                    SoundInstance i = SimpleSoundInstance.forUI(e, 1.0F, 0.2F);
                    mc.getSoundManager().play(i);
                    if (!mc.getSoundManager().isActive(i)) silent.add(e.getLocation().getPath());
                    n++;
                    if (n % 8 == 0) mc.getSoundManager().stop(); // only eight streamed sounds fit at once
                }
                EndOverhaul.LOGGER.info("TOUR SOUND played {} events, silent: {}", n, silent);
            });
        });
    }

    private static void report(String where) {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            StringBuilder s = new StringBuilder();
            HEARD.removeIf(i -> !mc.getSoundManager().isActive(i));
            for (SoundInstance i : HEARD) s.append(String.format(Locale.ROOT, " %s %.2f", i.getLocation(), i.getVolume()));
            EndOverhaul.LOGGER.info("TOUR SOUND {}:{}", where, s);
        });
    }
}
