package io.github.rowena151.endoverhaul.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;

/**
 * Tour stops for checking the mod under a real Iris shader pack (prefix {@code pk}, run with {@code -PwithIris}): a
 * deck out in the Wastes past the spawn domain with every glowing mob of ours in a row (GeckoLib glowmasks, the eyes
 * layers, the Void Mote's emissive body), Hoard Crystals and End Rods, lingering clouds of our particles and vanilla's,
 * then the End sky straight up. Each is shot with night vision and without (the glow must carry the dark). The other
 * checks reuse the tour's own stops (storm, breath, sight, weather): see scripts/tour.sh and docs/14.
 */
final class IrisPackTour {
    private IrisPackTour() {}

    private static final String END = "execute in minecraft:the_end run ";
    /** The glowing mobs of ours, left to right (GeckoLib glowmasks unless noted). */
    private static final String[] MOBS = {"puffwisp", "seam_crawler", "tear_frog", "vaulter" /* eyes layer */, "shellward" /* glowmask + eyes */,
            "void_mote" /* emissive body */, "chorus_crawler", "tear_cube", "end_brewer", "scutter", "chorus_moth"};

    static void stops(io.github.rowena151.endoverhaul.lattice.Cluster c, int e, VisualPassTour.Sink sink) {
        // Out in the Wastes past the spawn domain's edge (south of the First-sight deck), under the open End sky.
        int x = c.centerX() * e + c.domainRadius() * e + 500, y = 150, z = c.centerZ() * e + 300;
        sink.add("pk-go", List.of("gamemode spectator @s", "clear @s", "effect clear @s", END + "tp @s " + (x + 0.5) + " " + (y + 12) + " " + (z + 30.5) + " 180 15"), 120,
                () -> gui(false));
        List<String> build = new ArrayList<>(List.of(
                END + "fill " + (x - 20) + " " + (y - 2) + " " + (z - 10) + " " + (x + 20) + " " + y + " " + (z + 10) + " minecraft:end_stone",
                END + "fill " + (x - 20) + " " + (y + 1) + " " + (z - 10) + " " + (x + 20) + " " + (y + 24) + " " + (z + 10) + " minecraft:air",
                // a re-run on a kept tour world starts clean
                "execute in minecraft:the_end positioned " + x + " " + y + " " + z + " run kill @e[type=!minecraft:player,distance=..24]"));
        // A back wall of Hoard Crystal and End Stone, End Rods on it, and chorus at the ends.
        for (int i = -12; i <= 12; i += 2) {
            build.add(END + "setblock " + (x + i) + " " + (y + 1) + " " + (z - 4) + " endoverhaul:hoard_crystal");
            build.add(END + "setblock " + (x + i + 1) + " " + (y + 1) + " " + (z - 4) + " minecraft:end_stone");
        }
        build.add(END + "fill " + (x - 12) + " " + (y + 2) + " " + (z - 4) + " " + (x + 12) + " " + (y + 2) + " " + (z - 4) + " minecraft:end_stone");
        for (int i = -12; i <= 12; i += 6) build.add(END + "setblock " + (x + i) + " " + (y + 3) + " " + (z - 4) + " minecraft:end_rod");
        build.add(END + "place feature minecraft:chorus_plant " + (x - 16) + " " + (y + 1) + " " + (z - 2));
        build.add(END + "place feature minecraft:chorus_plant " + (x + 16) + " " + (y + 1) + " " + (z - 2));
        for (int i = 0; i < MOBS.length; i++)
            build.add(END + "summon endoverhaul:" + MOBS[i] + " " + (x - 12.5 + i * 2.5) + " " + (y + 1) + " " + (z + 0.5)
                    + " {NoAI:1b,PersistenceRequired:1b,Silent:1b,Rotation:[0f,0f]}");
        // Lingering particle clouds: ours (Ember Fall and Mote Swarm motes) by the row's ends and vanilla's
        // dragon breath behind the wall.
        String cloud = " {Radius:2.5f,Duration:12000,WaitTime:0,RadiusPerTick:0f,Particle:{type:\"";
        build.add(END + "summon minecraft:area_effect_cloud " + (x - 16.5) + " " + (y + 1) + " " + (z + 4.5) + cloud + "endoverhaul:ember_mote\"}}");
        build.add(END + "summon minecraft:area_effect_cloud " + (x + 16.5) + " " + (y + 1) + " " + (z + 4.5) + cloud + "endoverhaul:swarm_mote\"}}");
        build.add(END + "summon minecraft:area_effect_cloud " + (x + 0.5) + " " + (y + 1) + " " + (z - 7.5) + cloud + "minecraft:dragon_breath\"}}");
        sink.add("pk-build", build, 100, null);
        String eye = END + "tp @s " + (x + 0.5) + " " + (y + 4) + " " + (z + 14.5) + " 180 12";
        sink.add("pk-mobs-nv", List.of("effect give @s minecraft:night_vision infinite 0 true", eye), 100, null);
        sink.add("pk-mobs-dark", List.of("effect clear @s", eye), 80, null);
        sink.add("pk-mobs-left", List.of(END + "tp @s " + (x - 7.5) + " " + (y + 2.5) + " " + (z + 6.5) + " 180 10"), 60, null);
        sink.add("pk-mobs-right", List.of(END + "tp @s " + (x + 6.5) + " " + (y + 2.5) + " " + (z + 6.5) + " 180 10"), 60, null);
        sink.add("pk-crystal", List.of(END + "tp @s " + (x + 0.5) + " " + (y + 2) + " " + (z - 0.5) + " 180 12"), 60, null);
        sink.add("pk-sky", List.of(END + "tp @s " + (x + 0.5) + " " + (y + 4) + " " + (z + 14.5) + " 180 -70"), 60, null);
        sink.add("pk-end", List.of("effect clear @s"), 2, () -> gui(true));
    }

    private static void gui(boolean shown) {
        Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = !shown);
    }
}
