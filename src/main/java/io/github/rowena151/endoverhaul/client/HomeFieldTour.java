package io.github.rowena151.endoverhaul.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Dev-only stops for Drift fields at home (gameplay audit C): in the Overworld, a placed Drift Crystal fed XP with a
 * Hoard Crystal beside it as its battery, a bridge of Suspended End Stone hanging in its field and Shelf Crystal Buds
 * growing round it. Run with {@code scripts/tour.sh home}.
 */
final class HomeFieldTour {
    private HomeFieldTour() {}

    private static final String OW = "execute in minecraft:overworld run ";

    static void stops(MinecraftServer server, VisualPassTour.Sink sink) {
        ServerLevel ow = server.getLevel(Level.OVERWORLD);
        int x = 4200, z = 4200; // far from anything the smoke test generated
        for (int i = -2; i <= 2; i++)
            for (int j = -2; j <= 2; j++) ow.getChunk((x >> 4) + i, (z >> 4) + j, ChunkStatus.FULL, true);
        int y = Math.max(ow.getSeaLevel() + 1, ow.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z)) + 1;
        List<String> build = new ArrayList<>(List.of("gamerule sendCommandFeedback false", "gamerule doMobSpawning false", "gamemode spectator @s",
                "time set 1000", "weather clear",
                OW + "tp @s " + (x + 0.5) + " " + (y + 6) + " " + (z - 10.5) + " 0 20",
                OW + "fill " + (x - 9) + " " + (y - 1) + " " + (z - 9) + " " + (x + 9) + " " + (y - 1) + " " + (z + 9) + " minecraft:polished_andesite",
                OW + "fill " + (x - 14) + " " + y + " " + (z - 14) + " " + (x + 14) + " " + (y + 16) + " " + (z + 14) + " minecraft:air",
                OW + "setblock " + x + " " + y + " " + z + " minecraft:end_stone",
                OW + "setblock " + x + " " + (y + 1) + " " + z + " endoverhaul:drift_crystal[facing=up]",
                OW + "setblock " + (x + 1) + " " + (y + 1) + " " + z + " endoverhaul:hoard_crystal",
                OW + "setblock " + (x - 1) + " " + y + " " + z + " endoverhaul:lift_pad",
                OW + "setblock " + (x - 2) + " " + (y - 1) + " " + z + " endoverhaul:hoard_crystal"));
        // Buds on End Stone round the crystal, one of each stage.
        String[] buds = {"small_shelf_crystal_bud", "medium_shelf_crystal_bud", "large_shelf_crystal_bud", "shelf_crystal_cluster"};
        for (int i = 0; i < buds.length; i++) {
            int bx = x - 3 + i * 2, bz = z - 3;
            build.add(OW + "setblock " + bx + " " + y + " " + bz + " minecraft:end_stone");
            build.add(OW + "setblock " + bx + " " + (y + 1) + " " + bz + " endoverhaul:" + buds[i] + "[facing=up]");
        }
        sink.add("home-build", build, 60, null);
        // Feed the crystal (as a crouch-use would), then hang a bridge and stepping stones in its field.
        sink.add("home-feed", List.of(), 20, () -> server.execute(() -> {
            if (ow.getBlockEntity(new BlockPos(x, y + 1, z)) instanceof io.github.rowena151.endoverhaul.shelf.DriftCrystalBlockEntity be) be.setStoredXp(500);
        }));
        List<String> stone = new ArrayList<>();
        for (int i = -4; i <= 4; i++) stone.add(OW + "setblock " + (x + i) + " " + (y + 4) + " " + (z + 2) + " endoverhaul:suspended_end_stone");
        stone.add(OW + "setblock " + (x - 2) + " " + (y + 2) + " " + (z + 4) + " endoverhaul:suspended_end_stone");
        stone.add(OW + "setblock " + (x + 2) + " " + (y + 3) + " " + (z + 4) + " endoverhaul:suspended_end_stone");
        stone.add(OW + "setblock " + x + " " + (y + 5) + " " + (z + 4) + " endoverhaul:suspended_end_stone");
        sink.add("home-hang", stone, 80, () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = true));
        sink.add("home-field", List.of(OW + "tp @s " + (x + 0.5) + " " + (y + 4.5) + " " + (z - 9.5) + " 0 18"), 80, null);
        sink.add("home-side", List.of(OW + "tp @s " + (x + 8.5) + " " + (y + 3.5) + " " + (z - 5.5) + " 50 14"), 60, null);
    }
}
