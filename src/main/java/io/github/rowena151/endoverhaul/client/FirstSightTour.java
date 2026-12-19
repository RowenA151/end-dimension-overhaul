package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.rift.RiftGates;
import io.github.rowena151.endoverhaul.rift.RiftRegistry;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/**
 * Tour stops for First-sight (docs/20), prefix {@code sight}: a deck in the End with a Rift Gate pair (its line runs
 * gate to gate), a gate whose pair stands in the Overworld and an End frame (lines straight up), chorus, purpur and an
 * End Crystal for the grade's colours; and a deck in the Overworld with a frame and a gate paired into the End (lines
 * straight up). Each is shot by eye, through a plain spyglass and through a First-sight one.
 */
final class FirstSightTour {
    private FirstSightTour() {}

    private static final String END = "execute in minecraft:the_end run ";
    private static final String OW = "execute in minecraft:overworld run ";
    private static final String GLASS = "item replace entity @s weapon.mainhand with minecraft:spyglass";
    private static final String SIGHT = GLASS + "[minecraft:enchantments={levels:{\"endoverhaul:first_sight\":1}}]";

    static void stops(MinecraftServer server, int ax, int az, io.github.rowena151.endoverhaul.lattice.Cluster c, int e, VisualPassTour.Sink sink) {
        // Out in the Wastes past the spawn domain's edge, under the open End sky (no storm deck overhead).
        int x = c.centerX() * e + c.domainRadius() * e + 500, y = 150, z = c.centerZ() * e;
        end(server, sink, x, y, z);
        overworld(server, sink, ax / 8 + 3000, 200, az / 8 + 3000);
        sink.add("sight-end", List.of("clear @s", "gamemode spectator @s"), 5, () -> useKey(false));
    }

    private static void end(MinecraftServer server, VisualPassTour.Sink sink, int x, int y, int z) {
        // Commands only reach loaded chunks: stand there first.
        sink.add("sight-end-go", List.of("gamemode creative @s", "clear @s", "effect clear @s", "time set noon",
                END + "tp @s " + (x + 0.5) + " " + (y + 20) + " " + (z + 60.5) + " 180 10"), 100, () -> gui(false));
        List<String> build = new ArrayList<>(List.of(
                END + "fill " + (x - 20) + " " + y + " " + (z - 14) + " " + (x + 20) + " " + (y - 2) + " " + (z + 14) + " minecraft:end_stone",
                END + "fill " + (x - 20) + " " + (y + 1) + " " + (z - 14) + " " + (x + 20) + " " + (y + 40) + " " + (z + 14) + " minecraft:air",
                // purpur and end rods behind the pair, chorus in front, an End Crystal set down by hand
                END + "fill " + (x - 4) + " " + (y + 1) + " " + (z - 6) + " " + (x + 4) + " " + (y + 3) + " " + (z - 6) + " minecraft:purpur_block",
                END + "setblock " + (x - 4) + " " + (y + 4) + " " + (z - 6) + " minecraft:end_rod",
                END + "setblock " + (x + 4) + " " + (y + 4) + " " + (z - 6) + " minecraft:end_rod",
                END + "summon minecraft:end_crystal " + (x + 12.5) + " " + (y + 1) + " " + (z + 2.5) + " {ShowBottom:0b}",
                // the viewer's perch, 120 blocks south over the void
                END + "fill " + (x - 1) + " " + (y + 2) + " " + (z + 119) + " " + (x + 1) + " " + (y + 2) + " " + (z + 121) + " minecraft:end_stone"));
        for (int i = -16; i <= 16; i += 4) build.add(END + "place feature minecraft:chorus_plant " + (x + i) + " " + (y + 1) + " " + (z + 6));
        frame(build, END, x - 14, y + 1, z - 2);
        String at = END + "tp @s " + (x + 0.5) + " " + (y + 3) + " " + (z + 120.5) + " ";
        sink.add("sight-end-build", build, 120, null);
        sink.add("sight-end-gates", List.of(), 40, () -> server.execute(() -> {
            ServerLevel end = server.getLevel(Level.END);
            pair(end, new BlockPos(x - 8, y + 2, z), end, new BlockPos(x + 8, y + 2, z), "sight-end-pair");
            ServerLevel ow = server.getLevel(Level.OVERWORLD);
            pair(end, new BlockPos(x + 1, y + 2, z + 8), ow, new BlockPos(3000, 90, 3000), "sight-end-up");
        }));
        sink.add("sight-end-eye", List.of(at + "180 1.5"), 80, () -> {
            gui(false);
            useKey(false);
        });
        sink.add("sight-end-near", List.of(END + "tp @s " + (x + 0.5) + " " + (y + 9) + " " + (z + 30.5) + " 180 12"), 60, null);
        sink.add("sight-end-near-sight", List.of(SIGHT), 60, () -> useKey(true));
        sink.add("sight-end-scope-plain", List.of(GLASS, at + "180 1.5"), 60, () -> useKey(true));
        sink.add("sight-end-scope-sight", List.of(SIGHT, at + "180 1.5"), 60, () -> useKey(true));
        sink.add("sight-end-scope-sight-up", List.of(at + "180 -1.5"), 40, () -> useKey(true));
        sink.add("sight-end-scope-done", List.of("clear @s"), 10, () -> useKey(false));
    }

    private static void overworld(MinecraftServer server, VisualPassTour.Sink sink, int x, int y, int z) {
        sink.add("sight-ow-go", List.of("clear @s", "time set noon", "weather clear",
                OW + "tp @s " + (x + 0.5) + " " + (y + 20) + " " + (z + 50.5) + " 180 10"), 120, null);
        List<String> build = new ArrayList<>(List.of(
                OW + "fill " + (x - 18) + " " + (y - 2) + " " + (z - 14) + " " + (x + 18) + " " + (y - 1) + " " + (z + 14) + " minecraft:dirt",
                OW + "fill " + (x - 18) + " " + y + " " + (z - 14) + " " + (x + 18) + " " + y + " " + (z + 14) + " minecraft:grass_block",
                OW + "fill " + (x - 18) + " " + (y + 1) + " " + (z - 14) + " " + (x + 18) + " " + (y + 40) + " " + (z + 14) + " minecraft:air",
                OW + "fill " + (x + 8) + " " + y + " " + (z - 4) + " " + (x + 14) + " " + y + " " + (z + 4) + " minecraft:sand",
                OW + "place feature minecraft:oak " + (x - 12) + " " + (y + 1) + " " + (z - 6),
                OW + "place feature minecraft:birch " + (x + 13) + " " + (y + 1) + " " + (z - 8),
                OW + "fill " + (x - 1) + " " + (y + 2) + " " + (z + 99) + " " + (x + 1) + " " + (y + 2) + " " + (z + 101) + " minecraft:stone"));
        frame(build, OW, x - 6, y + 1, z - 1);
        String at = OW + "tp @s " + (x + 0.5) + " " + (y + 3) + " " + (z + 100.5) + " ";
        sink.add("sight-ow-build", build, 160, null);
        sink.add("sight-ow-gates", List.of(), 40, () -> server.execute(() -> {
            ServerLevel ow = server.getLevel(Level.OVERWORLD);
            ServerLevel end = server.getLevel(Level.END);
            pair(ow, new BlockPos(x + 6, y + 2, z), end, new BlockPos(x * 8, 90, z * 8), "sight-ow-up");
        }));
        sink.add("sight-ow-eye", List.of(at + "180 0.5"), 80, () -> useKey(false));
        sink.add("sight-ow-scope-plain", List.of(GLASS, at + "180 0.5"), 60, () -> useKey(true));
        sink.add("sight-ow-scope-sight", List.of(SIGHT, at + "180 0.5"), 60, () -> useKey(true));
        sink.add("sight-ow-scope-sight-up", List.of(at + "180 -2.5"), 40, () -> useKey(true));
        sink.add("sight-ow-scope-done", List.of("clear @s"), 10, () -> useKey(false));
    }

    /** A vanilla End frame (3x3 opening, unlit) with its north-west opening corner at (x, y, z). */
    private static void frame(List<String> out, String in, int x, int y, int z) {
        for (int i = 0; i < 3; i++) {
            out.add(in + "setblock " + (x - 1) + " " + y + " " + (z + i) + " minecraft:end_portal_frame[facing=east]");
            out.add(in + "setblock " + (x + 3) + " " + y + " " + (z + i) + " minecraft:end_portal_frame[facing=west]");
            out.add(in + "setblock " + (x + i) + " " + y + " " + (z - 1) + " minecraft:end_portal_frame[facing=south]");
            out.add(in + "setblock " + (x + i) + " " + y + " " + (z + 3) + " minecraft:end_portal_frame[facing=north]");
        }
    }

    /** A Rift Gate pair: side 0 at {@code a} in {@code la}, side 1 at {@code b} in {@code lb}, in the registry and the world. */
    private static void pair(ServerLevel la, BlockPos a, ServerLevel lb, BlockPos b, String name) {
        UUID id = UUID.nameUUIDFromBytes(("endoverhaul:tour:" + name).getBytes(java.nio.charset.StandardCharsets.UTF_8));
        RiftRegistry.edit(la.getServer(), n -> {
            if (n.pair(id).isEmpty()) n.place(n.create(id, RiftRegistry.place(la, a)), RiftRegistry.place(lb, b));
            return null;
        });
        RiftGates.setHalf(la, a, id, 0, 0, false);
        RiftGates.setHalf(lb, b, id, 1, 0, false);
    }

    private static void gui(boolean shown) {
        Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = !shown);
    }

    private static void useKey(boolean down) {
        Minecraft.getInstance().execute(() -> KeyMapping.set(Minecraft.getInstance().options.keyUse.getKey(), down));
    }
}
