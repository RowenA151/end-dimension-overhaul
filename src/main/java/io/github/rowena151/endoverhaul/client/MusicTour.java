package io.github.rowena151.endoverhaul.client;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBossEventPacket;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.world.BossEvent;

/**
 * Walks through the End's music (docs/16) with short delays set in run-tour's config; the log's "End music:" lines tell
 * what came, faded and joined in. Run with {@code ALSOFT_DRIVERS=null scripts/tour.sh music}.
 */
final class MusicTour {
    private MusicTour() {}

    private static final String HERE = "execute at @s run fillbiome ~-8 ~-8 ~-8 ~8 ~8 ~8 endoverhaul:";

    private static final ServerBossEvent BAR = new ServerBossEvent(Component.literal("Music"), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.PROGRESS);

    /** A boss bar that asks for the fight's music, on this client alone. */
    private static void bar(boolean on) {
        BAR.setPlayBossMusic(true);
        Minecraft.getInstance().gui.getBossOverlay().update(on ? ClientboundBossEventPacket.createAddPacket(BAR) : ClientboundBossEventPacket.createRemovePacket(BAR.getId()));
    }

    static void stops(VisualPassTour.Sink sink) {
        sink.add("music-go", List.of("gamemode creative @s", "gamerule doMobSpawning false", "execute in minecraft:the_end run tp @s 3000 120 3000",
                "execute at @s run fill ~-3 ~-1 ~-3 ~3 ~-1 ~3 minecraft:end_stone"), 100, () -> {});
        sink.add("music-wastes", List.of(HERE + "end_wastes"), 400, () -> {});
        sink.add("music-drifter", List.of("execute at @s run summon endoverhaul:void_drifter ~2 ~ ~ {NoAI:1b}"), 500, () -> {});
        sink.add("music-shelf", List.of("kill @e[type=endoverhaul:void_drifter]", HERE + "crystal_shelf"), 500, () -> {});
        sink.add("music-fen", List.of(HERE + "breath_fen"), 300, () -> {});
        sink.add("music-deep", List.of(HERE + "hushed_shoals"), 300, () -> {});
        sink.add("music-fight", List.of(), 100, () -> bar(true));
        sink.add("music-fight-plays", List.of(), 300, () -> bar(false));
        sink.add("music-after", List.of(HERE + "end_wastes"), 400, () -> {});
    }
}
