package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;

/**
 * Dev-only look at the optional endoverhaul3d resource pack (packs/endoverhaul3d, in the mod's jar), turned on in the tour client's
 * options.txt: {@code pack3d-inv-N} every mod item in a full player inventory, flat items first; {@code pack3d-hand-*}
 * a few items held in first person.
 */
final class Pack3dTour {
    private Pack3dTour() {}

    private static final String END = "execute in minecraft:the_end run ";
    private static final List<String> HELD = List.of("amethyst_spyglass", "draconic_compass", "tuning_fork", "first_liquid",
            "void_tears_bucket", "grazer_stew", "dragonwing_elytra", "chorus_fruit_on_a_stick", "shelf_crystal_cluster",
            "domain_coral", "trial_key", "the_first_spawn_egg", "upfall_shard", "gravity_crystal", "swingline", "end_guide", "architectural_fragment",
            "breathbloom_on_a_stick", "chorus_ladder", "pulse_pod",
            "bone_plume", "dragon_marrow", "second_skin", "slough_tatters", "rift_tether", "tether_lead", "grazer_flank", "drifter_fillet",
            "anchored_upgrade_smithing_template", "chain_crossbow", "chained_arrow", "slingshot", "pith_slingshot", "shell_shield", "potion_clump", "wyrm_egg");
    /** Vanilla items held the same way, to compare sizes against. */
    private static final List<String> VANILLA = List.of("minecraft:potion", "minecraft:water_bucket", "minecraft:spyglass",
            "minecraft:mushroom_stew", "minecraft:trial_key");

    static void stops(int ax, int az, VisualPassTour.Sink sink) {
        List<String> ids = new ArrayList<>();
        List<String> blocks = new ArrayList<>();
        for (Item item : BuiltInRegistries.ITEM) {
            var key = BuiltInRegistries.ITEM.getKey(item);
            if (!key.getNamespace().equals(EndOverhaul.MODID)) continue;
            (item instanceof BlockItem ? blocks : ids).add(key.toString());
        }
        ids.sort(null);
        blocks.sort(null);
        ids.addAll(blocks);
        int x = ax + 300, y = 170, z = az + 300;
        sink.add("pack3d-arrive", List.of("gamemode survival @s", "effect give @s minecraft:resistance infinite 4 true",
                "effect give @s minecraft:slow_falling infinite 0 true", "effect give @s minecraft:night_vision infinite 0 true",
                END + "fill " + (x - 3) + " " + y + " " + (z - 3) + " " + (x + 3) + " " + y + " " + (z + 3) + " minecraft:end_stone",
                END + "tp @s " + (x + 0.5) + " " + (y + 1) + " " + (z + 0.5) + " 0 25"), 80, () -> screen(false));
        for (int page = 0; page * 36 < ids.size(); page++) {
            List<String> cmds = new ArrayList<>(List.of("clear @s"));
            for (int i = 0; i < 36 && page * 36 + i < ids.size(); i++)
                cmds.add("item replace entity @s " + (i < 9 ? "hotbar." + i : "inventory." + (i - 9)) + " with " + ids.get(page * 36 + i));
            sink.add("pack3d-fill-" + page, cmds, 5, () -> screen(false));
            sink.add("pack3d-inv-" + page, List.of(), 25, () -> screen(true));
        }
        for (String h : HELD)
            sink.add("pack3d-hand-" + h, List.of("clear @s", "item replace entity @s weapon.mainhand with endoverhaul:" + h,
                    "item replace entity @s weapon.offhand with endoverhaul:" + h), 25, () -> screen(false));
        for (String v : VANILLA)
            sink.add("pack3d-vanilla-" + v.substring(10), List.of("clear @s", "item replace entity @s weapon.mainhand with " + v,
                    "item replace entity @s weapon.offhand with " + v), 25, () -> screen(false));
        // The tour world is kept between prefixes: leave the player as the other tours expect (spectator, no effects, chat on).
        sink.add("pack3d-done", List.of("clear @s", "effect clear @s", "gamemode spectator @s"), 5, () -> {
            screen(false);
            Minecraft mc = Minecraft.getInstance();
            mc.execute(() -> mc.options.chatVisibility().set(net.minecraft.world.entity.player.ChatVisiblity.FULL));
        });
    }

    private static void screen(boolean open) {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            mc.options.hideGui = false;
            mc.gui.getChat().clearMessages(false);
            mc.options.chatVisibility().set(net.minecraft.world.entity.player.ChatVisiblity.HIDDEN);
            if (open && mc.player != null) mc.setScreen(new InventoryScreen(mc.player));
            else if (!open && mc.screen != null) mc.setScreen(null);
        });
    }
}
