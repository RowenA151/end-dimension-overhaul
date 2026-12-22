package io.github.rowena151.endoverhaul.client;

import java.util.ArrayList;
import java.util.List;

/**
 * Tour stops for the polish pass (Dec 21), taken in the End's own light (no night vision): the dragon's model in flight
 * and perched over a dark deck, the Void Drifter in a pool of void tears, and the sky from open ground. Prefix
 * {@code polish}. Everything is built far out over the void, well clear of the spawn cluster.
 */
final class PolishTour {
    private PolishTour() {}

    private static final String END = "execute in minecraft:the_end run ";
    private static final int X = 2600, Y = 150, Z = -2600;

    static void stops(VisualPassTour.Sink sink) {
        sink.add("polish-go", List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "time set noon", "weather clear",
                "effect clear @s", END + "tp @s " + X + " " + (Y + 8) + " " + (Z - 20) + " 0 10"), 240, null);
        sink.add("polish-build", List.of(END + "fill " + (X - 10) + " " + Y + " " + (Z - 10) + " " + (X + 10) + " " + Y + " " + (Z + 10) + " minecraft:end_stone",
                END + "fill " + (X - 10) + " " + (Y + 1) + " " + (Z - 10) + " " + (X + 10) + " " + (Y + 40) + " " + (Z + 10) + " minecraft:air",
                END + "fill " + (X - 4) + " " + Y + " " + (Z - 4) + " " + (X + 4) + " " + Y + " " + (Z + 4) + " endoverhaul:void_tears",
                END + "kill @e[type=!minecraft:player,distance=..80]"), 40, null);
        // The Void Drifter in its pool, large and small, seen from the rim and from above.
        List<String> drift = new ArrayList<>(List.of(END + "kill @e[tag=pol]"));
        drift.add(END + "summon endoverhaul:void_drifter " + (X + 0.5) + " " + (Y - 0.35) + " " + (Z + 0.5)
                + " {PersistenceRequired:1b,NoAI:1b,Silent:1b,Invulnerable:1b,Rotation:[215f,0f],Large:1b,Tags:[\"pol\"]}");
        drift.add(END + "summon endoverhaul:void_drifter " + (X + 3.0) + " " + (Y - 0.2) + " " + (Z - 2.5)
                + " {PersistenceRequired:1b,NoAI:1b,Silent:1b,Invulnerable:1b,Rotation:[120f,0f],Tags:[\"pol\"]}");
        drift.add(END + "tp @s " + (X - 6.5) + " " + (Y + 4) + " " + (Z + 7.5) + " facing " + (X + 0.5) + " " + Y + " " + (Z + 0.5));
        sink.add("polish-drifter", drift, 80, null);
        sink.add("polish-drifter-above", List.of(END + "tp @s " + (X + 0.5) + " " + (Y + 11) + " " + (Z + 6.5) + " facing " + (X + 0.5) + " " + Y + " " + (Z + 0.5)), 40, null);
        // The dragon's model in the End's light: hovering, then perched, from fight distance and nearer.
        String dragon = END + "summon endoverhaul:cluster_dragon " + (X + 0.5) + " %.2f " + (Z + 0.5) + " {NoAI:1b,PersistenceRequired:1b,Tags:[\"pol\"],CustomName:'\"anim:%s\"'}";
        sink.add("polish-dragon-hover", List.of(END + "kill @e[tag=pol]", String.format(java.util.Locale.ROOT, dragon, Y + 8 + io.github.rowena151.endoverhaul.dragon.ClusterDragon.DROP, "hover"),
                END + "tp @s " + (X - 22.5) + " " + (Y + 10) + " " + (Z - 18.5) + " facing " + (X + 0.5) + " " + (Y + 12) + " " + (Z + 0.5)), 60, null);
        sink.add("polish-dragon-far", List.of(END + "tp @s " + (X - 42.5) + " " + (Y + 6) + " " + (Z - 30.5) + " facing " + (X + 0.5) + " " + (Y + 12) + " " + (Z + 0.5)), 30, null);
        sink.add("polish-dragon-perch", List.of(END + "kill @e[tag=pol]", String.format(java.util.Locale.ROOT, dragon, Y + 1 + io.github.rowena151.endoverhaul.dragon.ClusterDragon.DROP, "perch_idle"),
                END + "tp @s " + (X + 14.5) + " " + (Y + 5) + " " + (Z - 9.5) + " facing " + (X + 0.5) + " " + (Y + 4) + " " + (Z + 0.5)), 60, null);
        // The sky from the deck: toward the horizon and up.
        sink.add("polish-sky", List.of(END + "kill @e[tag=pol]", END + "tp @s " + X + " " + (Y + 2) + " " + Z + " 30 -12"), 40, null);
        sink.add("polish-sky-up", List.of(END + "tp @s " + X + " " + (Y + 2) + " " + Z + " 120 -55"), 30, null);
        // Straight at where a sky box would show its seams: a face's middle, an upright edge, a corner, a top edge, the zenith; and level, at the horizon.
        String[][] looks = {{"face", "0 -20"}, {"edge", "45 -15"}, {"corner", "45 -35"}, {"top-edge", "0 -45"}, {"zenith", "0 -90"}, {"horizon", "20 0"}};
        for (String[] l : looks)
            sink.add("polish-sky-" + l[0], List.of(END + "tp @s " + X + " 330 " + Z + " " + l[1]), 30, null);
        sink.add("polish-done", List.of(END + "kill @e[tag=pol]"), 5, null);
    }
}
