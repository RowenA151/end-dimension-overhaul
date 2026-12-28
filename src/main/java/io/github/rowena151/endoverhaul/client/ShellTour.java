package io.github.rowena151.endoverhaul.client;

import java.util.List;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;

/**
 * Dev-only stops for what is made of Shulker Shells: a Shell Lift shut, opening step by step and open, a survival player
 * lifted by one, and a Shulker Bullet shot well wide of a husk and of an Enderman. Run with {@code scripts/tour.sh shells}.
 */
final class ShellTour {
    private ShellTour() {}

    private static final String OW = "execute in minecraft:overworld run ";
    private static final int X = 6200, Y = 160, Z = 6200;

    private static void key(boolean use, CameraType view) {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            mc.options.keyUse.setDown(use);
            mc.options.setCameraType(view);
        });
    }

    static void stops(MinecraftServer server, VisualPassTour.Sink sink) {
        sink.add("shells-arrive", List.of("gamerule sendCommandFeedback false", "gamerule doMobSpawning false", "gamerule doDaylightCycle false", "time set 6000", "weather clear", "gamemode creative @s", "clear @s",
                OW + "tp @s " + X + " " + (Y + 1) + " " + Z + " -90 0"), 120, () -> key(false, CameraType.FIRST_PERSON));
        String lift = X + 4 + " " + (Y + 1) + " " + Z;
        sink.add("shells-shut", List.of(OW + "fill " + (X - 4) + " " + Y + " " + (Z - 9) + " " + (X + 24) + " " + Y + " " + (Z + 9) + " minecraft:end_stone",
                OW + "setblock " + lift + " endoverhaul:shell_lift[axis=x]", OW + "setblock " + (X + 4) + " " + Y + " " + (Z + 3) + " endoverhaul:shell_lift[axis=x]",
                OW + "setblock " + (X + 4) + " " + (Y + 1) + " " + (Z - 3) + " endoverhaul:shell_lift[axis=z]",
                "item replace entity @s hotbar.0 with endoverhaul:shell_lift", "item replace entity @s hotbar.1 with endoverhaul:shulker_bullet 6", "item replace entity @s hotbar.2 with minecraft:shulker_shell",
                OW + "tp @s " + (X + 1) + " " + (Y + 1) + " " + (Z + 0.5) + " -90 25"), 40, null);
        String[] power = {OW + "setblock " + (X + 5) + " " + (Y + 1) + " " + Z + " minecraft:redstone_block", OW + "setblock " + (X + 4) + " " + (Y - 1) + " " + (Z + 3) + " minecraft:redstone_block",
                OW + "setblock " + (X + 5) + " " + (Y + 1) + " " + (Z - 3) + " minecraft:redstone_block"};
        sink.add("shells-opening", List.of(power), 3, null);
        sink.add("shells-open", List.of(), 30, null);
        sink.add("shells-open-night", List.of("time set 18000"), 30, null);
        sink.add("shells-ride", List.of("time set 6000", "gamemode survival @s", OW + "tp @s " + (X + 4.5) + " " + (Y + 2) + " " + (Z + 0.5) + " 90 20"), 30, () -> key(false, CameraType.THIRD_PERSON_BACK));
        sink.add("shells-ride-up", List.of(), 45, () -> io.github.rowena151.endoverhaul.EndOverhaul.LOGGER.info("TOUR SHELLS ridden up to {} blocks over the lift", String.format("%.1f", Minecraft.getInstance().player.getY() - Y - 2)));
        sink.add("shells-ride-top", List.of(), 5, () -> io.github.rowena151.endoverhaul.EndOverhaul.LOGGER.info("TOUR SHELLS ridden up to {} blocks over the lift", String.format("%.1f", Minecraft.getInstance().player.getY() - Y - 2)));
        shot(sink, "husk", "summon husk " + (X + 14) + " " + (Y + 1) + " " + (Z + 5) + " {NoAI:1b,PersistenceRequired:1b}");
        shot(sink, "enderman", "summon enderman " + (X + 14) + " " + (Y + 1) + " " + (Z + 5) + " {PersistenceRequired:1b}");
        sink.add("shells-end", List.of("clear @s", "kill @e[type=!player,distance=..60]"), 10, () -> key(false, CameraType.FIRST_PERSON));
    }

    /** Straight ahead, with its target twenty degrees to the right. */
    private static void shot(VisualPassTour.Sink sink, String name, String target) {
        sink.add("shells-" + name + "-set", List.of("effect clear @s", "effect give @s minecraft:resistance infinite 4 true", "kill @e[type=!player,distance=..60]", OW + "setblock " + (X + 5) + " " + (Y + 1) + " " + Z + " minecraft:air",
                OW + "tp @s " + (X + 0.5) + " " + (Y + 1) + " " + (Z + 1.5) + " -90 -4", "item replace entity @s weapon.offhand with endoverhaul:shulker_bullet 6",
                "item replace entity @s weapon.mainhand with endoverhaul:slingshot", OW + target), 14, () -> key(true, CameraType.FIRST_PERSON));
        sink.add("shells-" + name + "-drawn", List.of(), 8, null);
        sink.add("shells-" + name + "-fly", List.of(), 5, () -> key(false, CameraType.FIRST_PERSON));
        sink.add("shells-" + name + "-near", List.of(), 5, null);
        sink.add("shells-" + name + "-hit", List.of(), 12, null);
        sink.add("shells-" + name + "-up", List.of(), 40, null);
    }
}
