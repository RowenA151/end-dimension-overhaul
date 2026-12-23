package io.github.rowena151.endoverhaul.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;

/**
 * Dev-only stops for the blocks that make the End a home (docs/08), on a deck of End Stone in the End's sky: Void Anchors
 * from empty to full, a small roofed corner with Ward Lanterns standing, hung and put out, and Living Loam that has spread
 * from one block with crops and a tree on it. Run with {@code scripts/tour.sh livable}.
 */
final class LivableTour {
    private LivableTour() {}

    private static final String END = "execute in minecraft:the_end run ";

    private static String at(int x, int y, int z) {
        return x + " " + y + " " + z;
    }

    static void stops(MinecraftServer server, int ax, int az, VisualPassTour.Sink sink) {
        int x = ax + 330, y = 130, z = az - 330;
        List<String> b = new ArrayList<>(List.of("gamerule sendCommandFeedback false", "gamerule doMobSpawning false", "gamerule randomTickSpeed 3", "gamemode spectator @s",
                END + "tp @s " + (x + 0.5) + " " + (y + 5) + " " + (z - 9.5) + " 0 25"));
        sink.add("livable-go", b, 60, () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = true));
        List<String> c = new ArrayList<>(List.of(END + "fill " + at(x - 14, y - 2, z - 10) + " " + at(x + 24, y - 1, z + 12) + " minecraft:end_stone"));
        for (int i = 0; i < 5; i++) c.add(END + "setblock " + at(x - 4 + i * 2, y, z) + " endoverhaul:void_anchor[charges=" + i + "]");
        // The lanterns' corner: Void Slate walls under a slab roof, open to the front.
        c.add(END + "fill " + at(x - 12, y, z + 4) + " " + at(x - 4, y + 3, z + 8) + " endoverhaul:void_slate_bricks outline");
        c.add(END + "fill " + at(x - 11, y, z + 4) + " " + at(x - 5, y + 2, z + 7) + " minecraft:air");
        c.add(END + "setblock " + at(x - 10, y + 2, z + 6) + " endoverhaul:ward_lantern[hanging=true]");
        c.add(END + "setblock " + at(x - 8, y, z + 6) + " endoverhaul:ward_lantern");
        c.add(END + "setblock " + at(x - 6, y + 2, z + 6) + " endoverhaul:ward_lantern[hanging=true,powered=true]");
        // The garden: one block, left to spread, then planted.
        c.add(END + "setblock " + at(x + 14, y - 1, z + 2) + " endoverhaul:living_loam[spread=6]");
        c.add("gamemode creative @s"); // a spectator's chunks don't tick
        c.add(END + "tp @s " + at(x + 8, y, z - 4));
        c.add("gamerule randomTickSpeed 1500");
        sink.add("livable-build", c, 120, null);
        List<String> d = new ArrayList<>(List.of("gamerule randomTickSpeed 3", "gamemode spectator @s"));
        sink.add("livable-spread", d, 20, null);
        sink.add("livable-loam", List.of(END + "tp @s " + (x + 14.5) + " " + (y + 2.5) + " " + (z - 5.5) + " 0 28"), 60, null);
        List<String> g = new ArrayList<>();
        for (int i = -1; i <= 1; i++)
            for (int j = 0; j < 3; j++) g.add(END + "setblock " + at(x + 14 + i, y, z + 1 + j) + " minecraft:" + (i == 0 ? "carrots" : "wheat") + "[age=7]");
        g.add(END + "place feature minecraft:oak " + at(x + 16, y, z + 5));
        sink.add("livable-garden", g, 60, null);
        sink.add("livable-anchors", List.of(END + "tp @s " + (x + 0.5) + " " + (y + 0.6) + " " + (z - 5.5) + " 0 14"), 60, null);
        sink.add("livable-lanterns", List.of(END + "tp @s " + (x - 7.5) + " " + (y + 0.2) + " " + (z + 1.5) + " 0 2"), 60, null);
        // As a player holds and hovers them.
        sink.add("livable-hotbar", List.of("clear @s", "gamemode creative @s", "give @s endoverhaul:void_anchor", "give @s endoverhaul:ward_lantern", "give @s endoverhaul:living_loam",
                END + "tp @s " + (x + 0.5) + " " + y + " " + (z - 3.5) + " 0 20"), 60, () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = false));
        // A real survival player steps off the deck's edge beside the full anchor: caught, with one pearl fewer.
        sink.add("livable-fall", List.of("gamemode survival @s", END + "tp @s " + (x + 4.5) + " " + (y + 1) + " " + (z - 11.5) + " 0 20"), 60, null);
        sink.add("livable-end", List.of("gamemode spectator @s"), 2, null);
    }
}
