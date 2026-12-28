package io.github.rowena151.endoverhaul.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;

/**
 * Dev-only stops for the slingshots, shot by the client's own use key in survival on a flat range in the Overworld: how each
 * looks in a slot, in the hand at every stage of the draw, and from outside, and what each shot does when it lands.
 * Run with {@code scripts/tour.sh sling}.
 */
final class SlingTour {
    private SlingTour() {}

    private static final int X = 5200, Y = 160, Z = 5200;
    private static final String OW = "execute in minecraft:overworld run ";

    private static void use(boolean down) {
        Minecraft.getInstance().execute(() -> net.minecraft.client.KeyMapping.set(Minecraft.getInstance().options.keyUse.getKey(), down));
    }

    private static void view(CameraType type) {
        Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.setCameraType(type));
    }

    /** Looks at the player from their right hand's side, through the eyes of the stand put there by {@code sling-floor}. */
    private static void aside(boolean on) {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.hideGui = on; // or the player's own hand is drawn before the stand's eyes
            Entity stand = null;
            if (on) for (Entity e : mc.level.entitiesForRendering()) if (e instanceof ArmorStand) stand = e;
            mc.setCameraEntity(stand == null ? mc.player : stand);
        });
    }

    static void stops(MinecraftServer server, VisualPassTour.Sink sink) {
        sink.add("sling-build", List.of("gamerule sendCommandFeedback false", "gamerule doMobSpawning false", "gamerule doDaylightCycle false", "time set 6000", "weather clear",
                "difficulty normal", "gamemode creative @s", "clear @s", OW + "tp @s " + X + " " + (Y + 1) + " " + Z + " -90 0"), 100, () -> view(CameraType.FIRST_PERSON));
        sink.add("sling-floor", List.of(OW + "fill " + (X - 4) + " " + Y + " " + (Z - 9) + " " + (X + 24) + " " + Y + " " + (Z + 9) + " minecraft:end_stone",
                OW + "fill " + (X + 20) + " " + (Y + 1) + " " + (Z - 9) + " " + (X + 20) + " " + (Y + 6) + " " + (Z + 9) + " minecraft:end_stone_bricks",
                OW + "tp @s " + X + " " + (Y + 1) + " " + Z + " -90 0", "gamemode survival @s", "effect give @s minecraft:resistance infinite 4 true",
                OW + "summon armor_stand " + (X + 0.4) + " " + (Y + 1) + " " + (Z + 2) + " {NoGravity:1b,Invisible:1b,Rotation:[180f,0f]}",
                "item replace entity @s hotbar.4 with minecraft:flint 32"), 40, null);
        hand(sink, "slingshot", "minecraft:splash_potion[potion_contents={potion:\"minecraft:healing\"}]");
        hand(sink, "pith_slingshot", "endoverhaul:potion_clump[potion_contents={potion:\"minecraft:swiftness\"}]");
        // What they do. A clean range each time; the shot is seen a moment after it lands.
        shot(sink, "flint", "slingshot", "minecraft:air", null, List.of("summon phantom ~9 ~4 ~ {NoAI:0b,Silent:1b}"), -20, 8);
        shot(sink, "potion", "slingshot", "minecraft:splash_potion[potion_contents={potion:\"endoverhaul:floating\"}]", null, List.of("summon husk ~8 ~ ~ {NoAI:1b}", "summon husk ~9 ~ ~2 {NoAI:1b}"), -3, 14);
        shot(sink, "mote", "slingshot", "endoverhaul:bottled_void_mote", null, List.of("summon enderman ~8 ~ ~1.5", "summon husk ~8 ~ ~-1.5"), 2, 11);
        shot(sink, "mite", "pith_slingshot", "minecraft:air", "minecraft:endermite", List.of("summon husk ~8 ~ ~ {NoAI:1b,Rotation:[180f,0f]}"), 0, 16);
        shot(sink, "scutter", "pith_slingshot", "minecraft:air", "endoverhaul:scutter", List.of("summon husk ~7 ~ ~"), 0, 8);
        shot(sink, "tearcube", "pith_slingshot", "minecraft:air", "endoverhaul:tear_cube", List.of("summon blaze ~8 ~ ~ {NoAI:1b}"), 0, 7);
        sink.add("sling-end", List.of("clear @s", "kill @e[type=!player,distance=..60]"), 10, () -> view(CameraType.FIRST_PERSON));
    }

    /** In the hand: at rest, each stage of the draw, and from the front, the back and the side fully drawn: from the side the pouch must be between the fork and the eye. */
    private static void hand(VisualPassTour.Sink sink, String item, String ammo) {
        sink.add("sling-" + item + "-rest", List.of("item replace entity @s weapon.mainhand with endoverhaul:" + item, "item replace entity @s weapon.offhand with minecraft:air"), 40, () -> view(CameraType.FIRST_PERSON));
        sink.add("sling-" + item + "-draw1", List.of(), 4, () -> use(true));
        sink.add("sling-" + item + "-draw2", List.of(), 4, null);
        sink.add("sling-" + item + "-draw3", List.of(), 12, null);
        sink.add("sling-" + item + "-front", List.of(), 10, () -> view(CameraType.THIRD_PERSON_FRONT));
        sink.add("sling-" + item + "-back", List.of(), 10, () -> view(CameraType.THIRD_PERSON_BACK));
        sink.add("sling-" + item + "-side", List.of(), 10, () -> aside(true));
        sink.add("sling-" + item + "-loosed", List.of("item replace entity @s weapon.offhand with " + ammo), 20, () -> {
            aside(false);
            view(CameraType.FIRST_PERSON);
            use(false);
        });
        sink.add("sling-" + item + "-ammo", List.of(), 20, () -> use(true));
        sink.add("sling-" + item + "-away", List.of(), 4, () -> use(false));
    }

    private static void shot(VisualPassTour.Sink sink, String name, String item, String offhand, String loaded, List<String> set, int pitch, int land) {
        List<String> cmds = new ArrayList<>(List.of("kill @e[type=!player,distance=..60]", OW + "tp @s " + X + " " + (Y + 1) + " " + Z + " -90 " + pitch,
                "item replace entity @s weapon.offhand with " + offhand,
                "item replace entity @s weapon.mainhand with endoverhaul:" + item + (loaded == null ? "" : "[endoverhaul:slung_mob={id:\"" + loaded + "\"}]")));
        set.forEach(c -> cmds.add("execute rotated -90 0 positioned " + X + " " + (Y + 1) + " " + Z + " run " + c));
        sink.add("sling-" + name + "-set", cmds, 12, () -> use(true));
        sink.add("sling-" + name + "-drawn", List.of(), 8, null);
        sink.add("sling-" + name + "-fly", List.of(), 3, () -> use(false));
        sink.add("sling-" + name + "-land", List.of(), land, null);
        sink.add("sling-" + name + "-after", List.of(), 25, null);
    }
}
