package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.YoungDragonConfig;
import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.status.ChunkStatus;

/**
 * Dev-only stops for young dragons and dragon ages (docs/20): an old wild dragon on its nest with two young (one
 * perched on the rim, one gliding), close-ups of the young, and wild and Eyrie dragons side by side at each age (young
 * adult, plain, old). Props are NoAI and hold the age they are given. Run with {@code scripts/tour.sh young}.
 */
final class YoungDragonTour {
    private YoungDragonTour() {}

    private static final String END = "execute in minecraft:the_end run ";
    private static final double EYE = 1.62;
    private static final String KILL = END + "kill @e[tag=youngtour]";

    static void stops(MinecraftServer server, VisualPassTour.Sink sink) {
        ServerLevel end = server.getLevel(Level.END);
        int x = -2200, z = 1500, y = 70;
        for (int i = -5; i <= 5; i++)
            for (int j = -5; j <= 5; j++) end.getChunk((x >> 4) + i, (z >> 4) + j, ChunkStatus.FULL, true);
        int old = YoungDragonConfig.ageSteps();
        double wild = EndOverhaulConfig.wildDragonScale(), drop = ClusterDragon.DROP;
        List<String> setup = new ArrayList<>(List.of("gamerule sendCommandFeedback false", "gamerule doMobSpawning false", "gamemode spectator @s", "time set 6000",
                "effect give @s minecraft:night_vision infinite 0 true", KILL,
                END + "fill " + (x - 40) + " " + (y - 2) + " " + (z - 30) + " " + (x + 40) + " " + (y - 1) + " " + (z + 30) + " minecraft:end_stone"));
        for (int dy = 0; dy < 42; dy += 6) // in slices: one fill holds 32768 blocks
            setup.add(END + "fill " + (x - 40) + " " + (y + dy) + " " + (z - 30) + " " + (x + 40) + " " + (y + dy + 5) + " " + (z + 30) + " minecraft:air");
        // a low broken ring of a nest, as WildNest lays it
        for (int k = 0; k < 16; k++) {
            if (k % 5 == 3) continue;
            double a = k * Math.PI / 8;
            int bx = x + (int) Math.round(Math.cos(a) * 5), bz = z + (int) Math.round(Math.sin(a) * 5);
            setup.add(END + "setblock " + bx + " " + y + " " + bz + (k % 3 == 0 ? " minecraft:obsidian" : " minecraft:end_stone"));
        }
        setup.add(tp(x + 0.5, y + 7, z + 26.5, x + 0.5, y + 4, z + 0.5));
        // there first: a fill needs its chunks loaded
        sink.add("young-there", List.of("gamemode spectator @s", tp(x + 0.5, y + 7, z + 26.5, x + 0.5, y + 4, z + 0.5)), 100, null);
        sink.add("young-go", setup, 160, () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = true));

        // the old parent on its nest and two young: one perched on the ring, one gliding over it
        List<String> nest = new ArrayList<>(List.of(KILL));
        nest.add(wildDragon(x + 0.5, y + 1 + drop * wild * 1.08, z + 0.5, old, "perch_idle", 170));
        nest.add(young(x + 6.5, y + 1, z + 3.5, "perch_idle", 200));
        nest.add(young(x - 7.5, y + 9, z + 6.5, "glide", 120));
        nest.add(tp(x + 2.5, y + 7, z + 24.5, x + 0.5, y + 4, z + 0.5));
        sink.add("young-nest", nest, 80, null);
        sink.add("young-nest-high", List.of(tp(x - 16.5, y + 18, z + 18.5, x + 0.5, y + 3, z + 0.5)), 40, null);
        // close on the young: the perched one from the side, and the glider from below
        sink.add("young-close-perch", List.of(tp(x + 6.5, y + 3, z + 11.5, x + 6.5, y + 2, z + 3.5)), 40, null);
        sink.add("young-close-glide", List.of(tp(x - 7.5, y + 4, z + 14.5, x - 7.5, y + 9, z + 6.5)), 40, null);
        sink.add("young-close-front", List.of(tp(x + 13.5, y + 3, z + 3.5, x + 6.5, y + 2, z + 3.5)), 40, null);

        // wild dragons at each age: young adult, plain, old (and a young dragon in front for scale)
        List<String> ages = new ArrayList<>(List.of(KILL));
        int[] steps = {0, Math.max(1, old / 2), old};
        for (int i = 0; i < 3; i++) {
            double s = wild * YoungDragonConfig.params(steps[i]).scale();
            ages.add(wildDragon(x - 22.5 + i * 22, y + 1 + drop * s, z + 0.5, steps[i], "perch_idle", 180));
        }
        ages.add(young(x + 0.5, y + 1, z + 12.5, "perch_idle", 180));
        ages.add(tp(x + 0.5, y + 9, z + 40.5, x + 0.5, y + 3, z + 0.5));
        sink.add("young-ages-wild", ages, 80, null);
        sink.add("young-ages-wild-close", List.of(tp(x - 11.5, y + 5, z + 15.5, x - 11.5, y + 3, z + 0.5)), 40, null);
        // the Eyrie dragon young and old
        List<String> eyrie = new ArrayList<>(List.of(KILL));
        eyrie.add(eyrieDragon(x - 16.5, y + 1 + drop * YoungDragonConfig.params(0).scale(), z + 0.5, 0, 180));
        eyrie.add(eyrieDragon(x + 16.5, y + 1 + drop * YoungDragonConfig.params(old).scale(), z + 0.5, old, 180));
        eyrie.add(tp(x + 0.5, y + 10, z + 38.5, x + 0.5, y + 4, z + 0.5));
        sink.add("young-ages-eyrie", eyrie, 80, null);
        // the four kinds side by side, at the size each has in the world, then in the air
        for (boolean fly : new boolean[] {false, true}) {
            String clip = fly ? "fly" : "perch_idle", name = fly ? "young-kinds-fly" : "young-kinds";
            double up = fly ? 9 : 1;
            List<String> kinds = new ArrayList<>(List.of(KILL));
            kinds.add(eyrieDragon(x - 19.5, y + up + drop, z - 3.5, steps[1], 215).replace("anim:perch_idle", "anim:" + clip));
            kinds.add(wildDragon(x + 0.5, y + up + drop * wild, z + 0.5, steps[1], clip, 215));
            kinds.add(young(x + 9.5, y + up, z + 9.5, clip, 215));
            kinds.add(young(x + 20.5, y + up, z - 1.5, clip, 215).replace("young_dragon", "sky_dragon"));
            kinds.add(tp(x + 0.5, y + (fly ? 9 : 5), z + 23.5, x + 0.5, y + (fly ? 11 : 4), z + 0.5));
            sink.add(name, kinds, 80, null);
        }
        // the Sovereign alone in the air, for the guide book's picture (scripts/guide-pictures.py)
        sink.add("young-sovereign", List.of(KILL, eyrieDragon(x + 0.5, y + 14 + drop, z + 0.5, steps[1], 140).replace("anim:perch_idle", "anim:hover"),
                tp(x + 13.5, y + 12, z - 12.5, x + 0.5, y + 13, z - 0.5)), 75, null);
        sink.add("young-done", List.of(KILL, "effect clear @s"), 5, () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = false));
    }

    private static String young(double x, double y, double z, String clip, float yaw) {
        return END + "summon endoverhaul:young_dragon " + x + " " + y + " " + z + " {NoAI:1b,PersistenceRequired:1b,Tags:[\"youngtour\"],Rotation:[" + yaw
                + "f,0f],CustomName:'\"anim:" + clip + "\"'}";
    }

    private static String wildDragon(double x, double y, double z, int step, String clip, float yaw) {
        return END + "summon endoverhaul:cluster_dragon " + x + " " + y + " " + z + " {NoAI:1b,PersistenceRequired:1b,Cell:123456789L,Wild:1,AgeStep:" + step
                + ",Tags:[\"youngtour\"],Rotation:[" + yaw + "f,0f],CustomName:'\"anim:" + clip + "\"'}";
    }

    private static String eyrieDragon(double x, double y, double z, int step, float yaw) {
        return END + "summon endoverhaul:cluster_dragon " + x + " " + y + " " + z + " {NoAI:1b,PersistenceRequired:1b,Cell:987654321L,AgeStep:" + step
                + ",Tags:[\"youngtour\"],Rotation:[" + yaw + "f,0f],CustomName:'\"anim:perch_idle\"'}";
    }

    private static String tp(double x, double y, double z, double fx, double fy, double fz) {
        return END + "tp @s " + x + " " + (y - EYE) + " " + z + " facing " + fx + " " + fy + " " + fz;
    }
}
