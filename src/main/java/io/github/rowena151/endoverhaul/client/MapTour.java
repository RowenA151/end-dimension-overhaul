package io.github.rowena151.endoverhaul.client;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

/**
 * Dev-only look at the portal icons in the map mods ({@code scripts/tour.sh maps}): one portal of each kind stood round a
 * platform over the first satellite's island, then whichever atlases are loaded, opened by their own keys. For Map
 * Atlases run with {@code TOUR_GRADLE_ARGS=-PwithMapAtlases}. Antique Atlas needs Sinytra Connector, so its jars go in
 * {@code run-tour/mods}.
 */
final class MapTour {
    private MapTour() {}

    private static final String END = "execute in minecraft:the_end run ";

    static void stops(int ax, int az, VisualPassTour.Sink sink) {
        sink.add("maps-go", List.of("gamerule sendCommandFeedback false", "gamerule doMobSpawning false", "gamemode creative @s", "clear @s",
                "effect give @s minecraft:night_vision infinite 0 true", "give @s map_atlases:atlas",
                END + "tp @s " + (ax - 5.5) + " 90 " + (az - 7.5) + " -35 30"), 200, () -> Minecraft.getInstance().execute(() -> {
                    Minecraft.getInstance().options.hideGui = false;
                    Minecraft.getInstance().gui.getChat().clearMessages(true);
                }));
        shots("arrival", sink);
        int x = ax, y = 190, z = az + 40;
        List<String> deck = new ArrayList<>();
        deck.add(END + "fill " + (x - 2) + " " + y + " " + (z - 2) + " " + (x + 2) + " " + y + " " + (z + 2) + " minecraft:glass");
        String gate = "endoverhaul:rift_gate[chained=false]";
        String[] kinds = {gate, "endoverhaul:rift_gate[chained=true]", gate + "{pair:[I;1,2,3,4],side:0,lattice:\"tour\"}", "endoverhaul:threshold_portal",
                "minecraft:end_portal", "endoverhaul:dead_portal", "endoverhaul:stray_door", "endoverhaul:well_heart"};
        for (int i = 0; i < kinds.length; i++) {
            double a = 2 * Math.PI * i / kinds.length;
            deck.add(END + "setblock " + (x + Math.round(22 * Math.sin(a))) + " " + (y + 1) + " " + (z - Math.round(22 * Math.cos(a))) + " " + kinds[i]);
        }
        deck.add(END + "tp @s " + (x + 0.5) + " " + (y + 1) + " " + (z + 0.5) + " 180 10");
        sink.add("maps-deck-go", List.of(END + "tp @s " + (x + 0.5) + " " + (y + 1) + " " + (z + 0.5)), 60, null);
        sink.add("maps-deck", deck, 160, null);
        shots("deck", sink);
        // The marks keep up: the chains fall off one gate, and the doorway and the well are gone.
        List<String> after = new ArrayList<>();
        for (int i : new int[] {1, 5, 6}) {
            double a = 2 * Math.PI * i / kinds.length;
            after.add(END + "setblock " + (x + Math.round(22 * Math.sin(a))) + " " + (y + 1) + " " + (z - Math.round(22 * Math.cos(a))) + " "
                    + (i == 1 ? gate : "minecraft:air"));
        }
        sink.add("maps-changed", after, 60, null);
        shots("changed", sink);
    }

    private static void shots(String at, VisualPassTour.Sink sink) {
        for (String key : List.of("key.map_atlases.open_minimap", "key.antique_atlas.open")) {
            KeyMapping open = Arrays.stream(Minecraft.getInstance().options.keyMappings).filter(k -> k.getName().equals(key)).findFirst().orElse(null);
            if (open == null) continue;
            sink.add("maps-" + at + "-" + key.split("\\.")[1], List.of(), 80,
                    () -> Minecraft.getInstance().execute(() -> press(open)));
            sink.add("maps-" + at + "-close", List.of(), 20, () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().setScreen(null)));
        }
    }

    /** A real key press, as Map Atlases listens to the keyboard itself. */
    private static void press(KeyMapping key) {
        Minecraft mc = Minecraft.getInstance();
        for (int action : new int[] {GLFW.GLFW_PRESS, GLFW.GLFW_RELEASE}) mc.keyboardHandler.keyPress(mc.getWindow().getWindow(), key.getKey().getValue(), 0, action, 0);
    }
}
