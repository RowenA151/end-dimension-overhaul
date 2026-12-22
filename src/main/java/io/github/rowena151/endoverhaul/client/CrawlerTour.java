package io.github.rowena151.endoverhaul.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The Crawlers' screenshot stops (2026-12-22 redesign; {@code scripts/tour.sh crawl}): the four side by side, each one's
 * telling clips posed in a row, and their nests set in a cave wall. All on a platform high over the Overworld at night.
 */
final class CrawlerTour {
    private CrawlerTour() {}

    private static final String OW = "execute in minecraft:overworld run ";

    static void stops(int x, int y, int z, VisualPassTour.Sink sink) {
        String view = tp(x + 0.5, y + 2.4, z - 4.2, 0, 24);
        List<String> build = new ArrayList<>(List.of("gamerule sendCommandFeedback false", "gamerule doMobSpawning false", "gamemode spectator @s", "time set noon", "weather clear", view));
        sink.add("crawl-go", build, 100, null);
        List<String> kinds = new ArrayList<>(List.of(
                OW + String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:end_stone", x - 14, y, z - 8, x + 14, y, z + 8),
                OW + String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:end_stone", x - 14, y + 1, z + 7, x + 14, y + 6, z + 8)));
        String[] all = {"seam_crawler", "chime_crawler", "chainbound_crawler", "chorus_crawler"};
        for (int i = 0; i < 4; i++) kinds.add(mob(all[i], x - 3.2 + i * 2.2, y + 1, z, 205 - i * 18, "idle"));
        kinds.add(view);
        sink.add("crawl-kinds", kinds, 60, null);
        sink.add("crawl-kinds-back", List.of(tp(x + 0.5, y + 2.8, z + 4.4, 180, 28)), 30, null);
        sink.add("crawl-kinds-night", List.of("time set midnight", view), 40, null);
        sink.add("crawl-kinds-low", List.of(tp(x + 1.6, y - 0.6, z - 2.6, 0, 12)), 30, null);
        sink.add("crawl-kinds-low2", List.of(tp(x - 2.2, y - 0.6, z - 2.6, 0, 12)), 30, null);
        row(sink, x, y, z, "seam_crawler", 2.6, "walk", "pounce_windup", "leap", "sprawl");
        row(sink, x, y, z, "chime_crawler", 2.6, "walk", "hum", "burst", "idle_groom");
        row(sink, x, y, z, "chainbound_crawler", 2.8, "walk", "deflect", "lash_windup", "lash");
        row(sink, x, y, z, "chorus_crawler", 1.5, "scurry", "idle_scan", "idle_settle", "weave", "swell");
        List<String> nests = new ArrayList<>(List.of("kill @e[type=!player]", "time set noon"));
        String[] at = {"crawler_sac", "chime_nest", "chime_nest[egg=true]", "chorus_nest[full=true,crawlers=2,fill=5]"};
        nests.add(OW + String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:air", x - 5, y + 2, z + 6, x + 7, y + 4, z + 7));
        nests.add(OW + String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:end_stone", x - 5, y + 2, z + 7, x + 7, y + 4, z + 7));
        for (int i = 0; i < 4; i++) nests.add(OW + String.format(Locale.ROOT, "setblock %d %d %d endoverhaul:%s", x - 4 + i * 2, y + 2, z + 7, at[i]));
        for (int i = 0; i < 2; i++) {
            nests.add(OW + String.format(Locale.ROOT, "setblock %d %d %d minecraft:end_stone", x + 4 + i * 2, y + 4, z + 6));
            nests.add(OW + String.format(Locale.ROOT, "setblock %d %d %d minecraft:chain", x + 4 + i * 2, y + 3, z + 6));
            nests.add(OW + String.format(Locale.ROOT, "setblock %d %d %d endoverhaul:bound_cocoon[stirring=%s]", x + 4 + i * 2, y + 2, z + 6, i == 1));
        }
        nests.add(tp(x + 1.5, y + 1.6, z + 1.2, 0, 6));
        sink.add("crawl-nests", nests, 30, null);
        sink.add("crawl-nests-night", List.of("time set midnight"), 30, null);
        sink.add("crawl-nests-near", List.of("time set noon", tp(x - 1.5, y + 1.8, z + 4.2, 0, 10)), 30, null);
        sink.add("crawl-cocoon-near", List.of(tp(x + 5.5, y + 1.2, z + 3.4, 0, 2)), 30, null);
    }

    /** One kind, a copy per clip, each playing its own ("anim:" names, Anims.tourPose); shot three times as they move. */
    private static void row(VisualPassTour.Sink sink, int x, int y, int z, String type, double gap, String... clips) {
        List<String> cmds = new ArrayList<>(List.of("kill @e[type=!player]", "time set noon"));
        for (int i = 0; i < clips.length; i++) cmds.add(mob(type, x + 0.5 + (i - (clips.length - 1) / 2.0) * gap, y + 1, z, 215 - i * 12, clips[i]));
        cmds.add("kill @e[type=item]");
        cmds.add(tp(x + 0.5, y + 0.2 + gap * 0.5, z - gap * 1.35, 0, 22));
        sink.add("crawl-" + type, cmds, 90, null);
        sink.add("crawl-" + type + "-2", List.of(), 7, null);
        sink.add("crawl-" + type + "-3", List.of(), 9, null);
    }

    private static String mob(String type, double x, double y, double z, int yaw, String clip) {
        return OW + String.format(Locale.ROOT, "summon endoverhaul:%s %.2f %.2f %.2f {PersistenceRequired:1b,NoAI:1b,Silent:1b,CustomName:'\"anim:%s\"',Rotation:[%df,0f]}", type, x, y, z, clip, yaw);
    }

    private static String tp(double x, double y, double z, double yaw, double pitch) {
        return OW + String.format(Locale.ROOT, "tp @p %.2f %.2f %.2f %.1f %.1f", x, y, z, yaw, pitch);
    }
}
