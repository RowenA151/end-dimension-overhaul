package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.onlooker.Onlooker;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.entity.EntityTypeTest;

/**
 * Dev-only stops for the Onlooker (docs/19): on End ground away from the spawn island, a row through its idles, one
 * eye in each mood (named {@code anim:<clip>}), its one-shots, close-ups, and a live eye turning to a player and
 * then to a zombie near them (the warning). Run with {@code scripts/tour.sh onlooker}.
 */
final class OnlookerTour {
    private OnlookerTour() {}

    private static final String END = "execute in minecraft:the_end run ";

    static void stops(MinecraftServer server, VisualPassTour.Sink sink) {
        ServerLevel end = server.getLevel(Level.END);
        int x = 1400, z = 300;
        for (int i = -3; i <= 3; i++)
            for (int j = -3; j <= 3; j++) end.getChunk((x >> 4) + i, (z >> 4) + j, ChunkStatus.FULL, true);
        int ground = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING, x, z);
        int y = ground > end.getMinBuildHeight() + 4 ? ground + 1 : 90;
        String sum = END + "summon endoverhaul:onlooker ";
        String kill = "kill @e[type=endoverhaul:onlooker]";
        List<String> setup = new ArrayList<>(List.of("gamerule sendCommandFeedback false", "gamerule doMobSpawning false", "gamemode spectator @s", kill,
                END + "fill " + (x - 10) + " " + (y - 1) + " " + (z - 8) + " " + (x + 10) + " " + (y - 1) + " " + (z + 10) + " minecraft:end_stone",
                END + "fill " + (x - 10) + " " + y + " " + (z - 8) + " " + (x + 10) + " " + (y + 12) + " " + (z + 10) + " minecraft:air"));
        String view = tp(x + 0.5, y + 3.2, z - 9.5, 0, 4);
        setup.add(view);
        sink.add("onlooker-go", setup, 160, () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = true));
        // Three eyes facing the camera, held through each idle.
        List<String> row = new ArrayList<>(List.of(kill));
        for (int i = 0; i < 3; i++)
            row.add(sum + (x - 3.5 + i * 4) + " " + (y + 2.2 + (i == 1 ? 0.6 : 0)) + " " + (z + 0.5) + " {NoAI:1b,PersistenceRequired:1b,Rotation:[" + (160 + 20 * i) + "f,0f]}");
        row.add(view);
        sink.add("onlooker-idle-0", row, 80, () -> Anims.forcedIdle = 0);
        String[] idles = {"scan", "dilate", "roll", "sink"};
        int[] at = {90, 80, 100, 90};
        for (int i = 0; i < idles.length; i++) {
            int k = i + 1;
            sink.add("onlooker-idle-" + idles[i], List.of(), at[i], () -> Anims.forcedIdle = k);
        }
        sink.add("onlooker-hurt", List.of(), 3, () -> { Anims.forcedIdle = 0; trigger(end, "hurt"); });
        sink.add("onlooker-hurt-2", List.of(), 5, null);
        sink.add("onlooker-blink", List.of(), 4, () -> trigger(end, "blink"));
        sink.add("onlooker-blink-2", List.of(), 6, null);
        // Close up, face on and from the side.
        sink.add("onlooker-close", List.of(kill, sum + (x + 0.5) + " " + (y + 1.6) + " " + (z + 0.5) + " {NoAI:1b,PersistenceRequired:1b,Rotation:[180f,0f]}",
                tp(x + 0.5, y + 2.4, z - 3.6, 0, 6)), 60, () -> Anims.forcedIdle = 0);
        sink.add("onlooker-close-side", List.of(tp(x + 4.4, y + 2.6, z + 1.2, 100, 8)), 40, null);
        sink.add("onlooker-close-back", List.of(tp(x + 0.8, y + 3.0, z + 4.8, 175, 12)), 40, null);
        // One eye in each mood, by name.
        String[] moods = {"watch", "warn", "aim", "beam", "draw", "pay", "drift", "death"};
        for (String m : moods)
            sink.add("onlooker-mood-" + m, List.of(kill, sum + (x + 0.5) + " " + (y + 1.6) + " " + (z + 0.5)
                    + " {NoAI:1b,PersistenceRequired:1b,Rotation:[180f,0f],CustomName:'\"anim:" + m + "\"'}", tp(x + 0.5, y + 2.4, z - 4.6, 0, 6)),
                    m.equals("death") ? 40 : 50, () -> Anims.forcedIdle = -1);
        // Live: a creative player near, then a zombie near them (the eye turns to the threat).
        sink.add("onlooker-live", List.of(kill, "gamemode creative @s", sum + (x + 0.5) + " " + (y + 2.6) + " " + (z + 4.5) + " {NoAI:1b,PersistenceRequired:1b,Rotation:[0f,0f]}",
                tp(x - 4.5, y, z - 4.5, -35, -8)), 80, null);
        sink.add("onlooker-live-warn", List.of(END + "summon minecraft:zombie " + (x + 5.5) + " " + y + " " + (z - 2.5) + " {NoAI:1b,PersistenceRequired:1b,Rotation:[90f,0f]}"), 60, null);
        // A group of three, as they come in the deep Wastes, seen from further off.
        List<String> group = new ArrayList<>(List.of(kill, "kill @e[type=minecraft:zombie]", "gamemode spectator @s"));
        group.add(sum + (x - 4.5) + " " + (y + 5) + " " + (z + 4.5) + " {NoAI:1b,PersistenceRequired:1b,Rotation:[200f,0f]}");
        group.add(sum + (x + 2.5) + " " + (y + 7) + " " + (z + 7.5) + " {NoAI:1b,PersistenceRequired:1b,Rotation:[170f,0f]}");
        group.add(sum + (x + 6.5) + " " + (y + 3.5) + " " + (z + 2.5) + " {NoAI:1b,PersistenceRequired:1b,Rotation:[140f,0f]}");
        group.add(tp(x + 0.5, y + 4, z - 14.5, 0, -2));
        sink.add("onlooker-group", group, 80, null);
        bed(server, end, sink, x + 60, y, z);
        sink.add("onlooker-done", List.of(kill), 5, () -> Anims.forcedIdle = -1);
    }

    /** A crystal bed by a well of its own on laid ground: over it, down at the sculk, filling a stone, and firing on a player. */
    private static void bed(MinecraftServer server, ServerLevel end, VisualPassTour.Sink sink, int x, int y, int z) {
        BlockPos well = new BlockPos(x, y - 1, z);
        List<String> ground = new ArrayList<>(List.of("kill @e[type=endoverhaul:onlooker]", "gamemode creative @s"));
        for (int dy = 0; dy < 24; dy += 8)
            ground.add(END + "fill " + (x - 30) + " " + (y + dy) + " " + (z - 30) + " " + (x + 30) + " " + (y + dy + 7) + " " + (z + 30) + " minecraft:air");
        ground.add(END + "fill " + (x - 30) + " " + (y - 1) + " " + (z - 30) + " " + (x + 30) + " " + (y - 1) + " " + (z + 30) + " minecraft:end_stone");
        ground.add(END + "fill " + (x - 9) + " " + (y - 1) + " " + (z + 4) + " " + (x - 3) + " " + (y - 1) + " " + (z + 9) + " minecraft:sculk");
        ground.add(END + "setblock " + x + " " + (y - 1) + " " + z + " endoverhaul:well_heart");
        ground.add(tp(x + 0.5, y, z - 5.5, 0, 0));
        sink.add("onlooker-bed-go", ground, 60, () -> Anims.forcedIdle = -1);
        BlockPos[] centre = {null};
        sink.add("onlooker-bed-watch", List.of(), 100, () -> server.execute(() -> {
            var old = io.github.rowena151.endoverhaul.onlooker.CrystalBeds.get(end).bed(well); // a kept tour world still has the last run's
            old.centre = null;
            old.stones.clear();
            old.eyes.clear();
            io.github.rowena151.endoverhaul.onlooker.CrystalBeds.found(end, well);
            centre[0] = io.github.rowena151.endoverhaul.onlooker.CrystalBeds.get(end).bed(well).centre;
            look(server, centre[0], 10, 4, "creative");
        }));
        for (int i = 0; i < 3; i++) {
            int k = i;
            sink.add("onlooker-bed-feed-" + i, List.of(), k == 0 ? 160 : 60, () -> server.execute(() -> {
                if (k == 0) io.github.rowena151.endoverhaul.onlooker.CrystalBeds.feed(end, io.github.rowena151.endoverhaul.onlooker.CrystalBeds.get(end).bed(well));
                look(server, new BlockPos(x - 6, y, z + 6), 9, 3, "creative");
            }));
        }
        sink.add("onlooker-bed-full", List.of(), 260, () -> server.execute(() -> look(server, centre[0], 9, 3, "creative")));
        sink.add("onlooker-bed-fill", List.of(), 100, null);
        sink.add("onlooker-bed-fill-2", List.of(), 100, null);
        for (int i = 0; i < 12; i++) {
            int k = i;
            sink.add("onlooker-bed-beam-" + i, List.of(), 12, () -> server.execute(() -> {
                var p = server.getPlayerList().getPlayers().get(0);
                p.setHealth(p.getMaxHealth());
                if (k != 0) return;
                look(server, centre[0], 13, 0, "survival");
                p.setExperienceLevels(12);
                var bed = io.github.rowena151.endoverhaul.onlooker.CrystalBeds.get(end).bed(well);
                bed.live(end).forEach(o -> o.provoke(p));
            }));
        }
        sink.add("onlooker-bed-kept", List.of("gamemode creative @s"), 60, () -> server.execute(() -> look(server, centre[0], 5, 3, "creative")));
    }

    /** Puts the player {@code off} blocks from {@code at} and {@code up} over it, flying unless in survival, looking at the air over it. */
    private static void look(MinecraftServer server, BlockPos at, double off, double up, String mode) {
        var p = server.getPlayerList().getPlayers().get(0);
        p.setGameMode(net.minecraft.world.level.GameType.byName(mode));
        p.getAbilities().flying = !mode.equals("survival");
        p.onUpdateAbilities();
        p.teleportTo(at.getX() + 0.5, at.getY() + up, at.getZ() + 0.5 - off);
        p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, at.getCenter().add(0, up > 2 ? 2 : 5, 0));
    }

    private static void trigger(ServerLevel end, String anim) {
        for (Onlooker o : end.getEntities(EntityTypeTest.forClass(Onlooker.class), Onlooker::isNoAi)) o.triggerAnim(Anims.ACTION, anim);
    }

    private static String tp(double x, double y, double z, float yaw, float pitch) {
        return END + "tp @s " + x + " " + y + " " + z + " " + yaw + " " + pitch;
    }
}
