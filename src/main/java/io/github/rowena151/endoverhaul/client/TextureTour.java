package io.github.rowena151.endoverhaul.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;

/**
 * Tour stops for block and item textures, prefix {@code textures}, in the End's own light: 3x3 walls of the ground and made
 * blocks standing on an End Stone deck with vanilla blocks among them, a row of crystals and small blocks, and the redrawn
 * icons in the inventory. Add a block or item here when its texture changes.
 */
final class TextureTour {
    private TextureTour() {}

    private static final String END = "execute in minecraft:the_end run ";
    private static final int X = 2600, Y = 150, Z = -3100;
    private static final List<List<String>> WALLS = List.of(
            List.of("minecraft:end_stone", "endoverhaul:weeping_stone", "endoverhaul:suspended_end_stone", "endoverhaul:worn_end_stone",
                    "endoverhaul:scorched_end_stone", "endoverhaul:scorched_end_stone_bricks", "minecraft:end_stone_bricks"),
            List.of("minecraft:moss_block", "endoverhaul:abyss_moss", "endoverhaul:abyss_moss[quiet=true]", "endoverhaul:tendril_mat",
                    "endoverhaul:domain_coral_block", "minecraft:tube_coral_block", "endoverhaul:chorus_litter_block"),
            List.of("endoverhaul:stable_chorus_litter_block", "endoverhaul:unstable_chorus_litter_block", "endoverhaul:lift_pad", "endoverhaul:chain_anchor",
                    "endoverhaul:ender_relay", "endoverhaul:fixed_star", "minecraft:crying_obsidian"),
            List.of("endoverhaul:ashen_moss", "endoverhaul:heartvein", "endoverhaul:heartvein[spent=true]", "endoverhaul:well_heart",
                    "endoverhaul:stripped_chorus_pith", "minecraft:stripped_birch_log", "endoverhaul:chorus_pith"),
            List.of("minecraft:red_mushroom_block", "endoverhaul:duskcap", "endoverhaul:duskcap[lit=true]", "endoverhaul:dimensional_tear", "endoverhaul:moth_roost",
                    "endoverhaul:moth_roost[moths=2]", "minecraft:bee_nest"));
    private static final List<String> SMALL = List.of("minecraft:amethyst_cluster", "endoverhaul:small_shelf_crystal_bud", "endoverhaul:medium_shelf_crystal_bud",
            "endoverhaul:large_shelf_crystal_bud", "endoverhaul:shelf_crystal_cluster", "endoverhaul:upfall_cluster", "endoverhaul:upfall_cluster[ripe=true]",
            "endoverhaul:spore_puff", "endoverhaul:spore_puff[charged=false]", "endoverhaul:fen_ash", "endoverhaul:lift_pad[powered=true]", "endoverhaul:chorus_trapdoor", "endoverhaul:grove_sprout");
    private static final List<String> ITEMS = List.of("void_drifter_bucket", "upfall_shard", "architectural_fragment", "husk_segment", "chorus_door", "coral_dust", "first_trinket",
            "brewer_residue", "chorus_saddle", "dragonwing_elytra", "rift_tether", "severed_tether", "broken_rift_gate", "void_tears_bottle", "void_tears_bucket",
            "domain_coral", "domain_coral_fan", "shelf_crystal_cluster", "upfall_cluster", "tuning_fork",
            "driftberries", "tendril_pods", "grove_sprout", "stable_grove_sprout", "unstable_grove_sprout");

    static void stops(VisualPassTour.Sink sink) {
        sink.add("textures-go", List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "effect clear @s", "clear @s",
                END + "tp @s " + (X + 14) + " " + (Y + 4) + " " + (Z - 9) + " 0 10"), 200, () -> Minecraft.getInstance().options.hideGui = true);
        for (int w = 0; w < WALLS.size(); w++) {
            List<String> build = new ArrayList<>(List.of(
                    END + "fill " + (X - 4) + " " + Y + " " + (Z - 8) + " " + (X + 32) + " " + Y + " " + (Z + 6) + " minecraft:end_stone",
                    END + "fill " + (X - 4) + " " + (Y + 1) + " " + (Z - 8) + " " + (X + 32) + " " + (Y + 6) + " " + (Z + 6) + " minecraft:air"));
            List<String> row = WALLS.get(w);
            for (int i = 0; i < row.size(); i++)
                build.add(END + "fill " + (X + i * 4) + " " + (Y + 1) + " " + Z + " " + (X + i * 4 + 2) + " " + (Y + 3) + " " + (Z + 2) + " " + row.get(i));
            sink.add("textures-build-" + w, build, 30, null);
            sink.add("textures-wall-" + w + "-east", List.of(at(X + 6, Y + 3.6, Z - 5.5, 0, 18)), 25, null);
            sink.add("textures-wall-" + w + "-west", List.of(at(X + 21, Y + 3.6, Z - 5.5, 0, 18)), 25, null);
        }
        List<String> build = new ArrayList<>(List.of(END + "fill " + (X - 4) + " " + (Y + 1) + " " + (Z - 8) + " " + (X + 32) + " " + (Y + 6) + " " + (Z + 6) + " minecraft:air"));
        for (int i = 0; i < SMALL.size(); i++) build.add(END + "setblock " + (X + i * 2) + " " + (Y + 1) + " " + Z + " " + SMALL.get(i));
        sink.add("textures-build-small", build, 30, null);
        sink.add("textures-small-east", List.of(at(X + 5.5, Y + 0.8, Z - 3.8, 0, 22)), 25, null);
        sink.add("textures-small-west", List.of(at(X + 15.5, Y + 0.8, Z - 3.8, 0, 22)), 25, null);
        List<String> fill = new ArrayList<>(List.of("gamemode survival @s", "effect give @s minecraft:slow_falling infinite 0 true"));
        for (int i = 0; i < ITEMS.size(); i++) fill.add("item replace entity @s inventory." + i + " with endoverhaul:" + ITEMS.get(i));
        sink.add("textures-fill", fill, 10, null);
        sink.add("textures-items", List.of(), 25, () -> screen(true));
        sink.add("textures-end", List.of("clear @s", "effect clear @s", "gamemode spectator @s"), 5, () -> screen(false));
    }

    private static void screen(boolean open) {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            mc.options.hideGui = false;
            mc.setScreen(open && mc.player != null ? new InventoryScreen(mc.player) : null);
        });
    }

    private static String at(double x, double y, double z, int yaw, int pitch) {
        return END + "tp @s " + x + " " + y + " " + z + " " + yaw + " " + pitch;
    }
}
