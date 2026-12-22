package io.github.rowena151.endoverhaul.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;

/**
 * Tour stops for the Moth Cocoon (Rowen 2026-12-22), prefix {@code cocoon}: its stages dim and lit on a wall, close and at
 * play distance, a hungry moth beside a full one, a moth spinning, and an End Ship's treasure room with the wings hung in it.
 */
final class CocoonTour {
    private CocoonTour() {}

    private static final String END = "execute in minecraft:the_end run ", COCOON = " endoverhaul:moth_cocoon[facing=north,";
    private static final int X = 2600, Y = 150, Z = -3300;

    private static String at(double x, double y, double z, double yaw, double pitch) {
        return END + "tp @s " + x + " " + y + " " + z + " " + yaw + " " + pitch;
    }

    static void stops(VisualPassTour.Sink sink) {
        sink.add("cocoon-go", List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "effect clear @s", "clear @s", at(X + 6, Y + 3, Z - 7, 0, 5)), 200,
                () -> Minecraft.getInstance().options.hideGui = true);
        List<String> build = new ArrayList<>(List.of(
                END + "fill " + (X - 4) + " " + Y + " " + (Z - 8) + " " + (X + 20) + " " + Y + " " + (Z + 1) + " minecraft:end_stone",
                END + "fill " + (X - 4) + " " + (Y + 1) + " " + (Z + 1) + " " + (X + 20) + " " + (Y + 6) + " " + (Z + 1) + " minecraft:end_stone_bricks",
                END + "fill " + (X + 8) + " " + (Y + 1) + " " + (Z + 1) + " " + (X + 20) + " " + (Y + 6) + " " + (Z + 1) + " minecraft:purpur_block"));
        for (int s = 0; s < 4; s++) {
            build.add(END + "setblock " + (X + s * 2) + " " + (Y + 2) + " " + Z + COCOON + "stage=" + s + "]");
            build.add(END + "setblock " + (X + s * 2) + " " + (Y + 4) + " " + Z + COCOON + "lit=true,stage=" + s + "]");
        }
        build.add(END + "setblock " + (X + 10) + " " + (Y + 3) + " " + Z + COCOON + "stage=3]");
        sink.add("cocoon-build", build, 40, null);
        sink.add("cocoon-stages", List.of(at(X + 3.5, Y + 2.2, Z - 5, 0, 5)), 30, null);
        sink.add("cocoon-close", List.of(at(X + 5.5, Y + 1.6, Z - 1.6, 0, 8)), 30, null);
        sink.add("cocoon-open", List.of(at(X + 10.5, Y + 1.9, Z - 1.6, 0, 0)), 30, null);
        sink.add("cocoon-open-side", List.of(at(X + 12, Y + 2.4, Z - 0.9, 50, 15)), 30, null);
        sink.add("cocoon-moths", List.of(
                END + "summon endoverhaul:chorus_moth " + (X + 14) + " " + (Y + 2) + " " + (Z - 1) + " {NoAI:1b,PersistenceRequired:1b,Rotation:[150f,0f]}",
                END + "summon endoverhaul:chorus_moth " + (X + 16) + " " + (Y + 2) + " " + (Z - 1) + " {NoAI:1b,PersistenceRequired:1b,Meals:8,Rotation:[150f,0f]}",
                at(X + 15, Y + 1.2, Z - 4, 0, 10)), 40, null);
        sink.add("cocoon-spin", List.of(END + "kill @e[type=endoverhaul:chorus_moth,distance=..64]",
                END + "summon endoverhaul:chorus_moth " + (X + 15) + " " + (Y + 3) + " " + (Z - 1) + " {PersistenceRequired:1b,Meals:8}"), 70, null);
        sink.add("cocoon-spun", List.of(), 200, null);
        // a ship as vanilla's template has it, its marker's place dressed by hand with what the city code hangs there
        sink.add("cocoon-ship-build", List.of(END + "place template minecraft:end_city/ship " + X + " " + Y + " " + (Z + 40), at(X + 6.5, Y + 6, Z + 48, 180, 10)), 100, null);
        sink.add("cocoon-ship", List.of(END + "setblock " + (X + SHIP[0]) + " " + (Y + SHIP[1]) + " " + (Z + 40 + SHIP[2]) + " endoverhaul:moth_cocoon[facing=south,stage=3]",
                END + "fill " + X + " " + Y + " " + (Z + 40) + " " + (X + 12) + " " + (Y + 23) + " " + (Z + 68) + " minecraft:air replace minecraft:structure_block",
                at(X + SHIP[0] + 0.5, Y + SHIP[1] - 0.6, Z + 40 + SHIP[2] + 4, 180, 0)), 40, null);
        sink.add("cocoon-ship-near", List.of(at(X + SHIP[0] + 0.5, Y + SHIP[1] - 0.8, Z + 40 + SHIP[2] + 2.4, 180, -2)), 30, null);
    }

    /** The "Elytra" data marker's place in the ship template. */
    private static final int[] SHIP = {6, 5, 7};
}
