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
    /** The Shelf Crystal's stages beside the Drift Crystal, working and still, and the other crystals. */
    private static final List<String> CRYSTALS = List.of("small_shelf_crystal_bud", "medium_shelf_crystal_bud", "large_shelf_crystal_bud", "shelf_crystal_cluster",
            "drift_crystal[natural=true]", "drift_crystal", "upfall_cluster");
    private static final List<String> SMALL = List.of("minecraft:amethyst_cluster", "endoverhaul:small_shelf_crystal_bud", "endoverhaul:medium_shelf_crystal_bud",
            "endoverhaul:large_shelf_crystal_bud", "endoverhaul:shelf_crystal_cluster", "endoverhaul:upfall_cluster", "endoverhaul:upfall_cluster[ripe=true]",
            "endoverhaul:spore_puff", "endoverhaul:spore_puff[charged=false]", "endoverhaul:fen_ash", "endoverhaul:lift_pad[powered=true]", "endoverhaul:chorus_trapdoor", "endoverhaul:grove_sprout");
    private static final List<String> ITEMS = List.of("drift_crystal", "shelf_crystal", "void_drifter_bucket", "upfall_shard", "architectural_fragment", "husk_segment", "first_trinket",
            "chorus_saddle", "dragonwing_elytra", "rift_tether", "severed_tether", "broken_rift_gate", "void_tears_bottle", "void_tears_bucket",
            "domain_coral", "domain_coral_fan", "shelf_crystal_cluster", "upfall_cluster", "tuning_fork",
            "driftberries", "tendril_pods", "grove_sprout", "stable_grove_sprout", "unstable_grove_sprout");

    static void stops(VisualPassTour.Sink sink) {
        sink.add("textures-go", List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "effect clear @s", "clear @s",
                END + "tp @s " + (X + 14) + " " + (Y + 4) + " " + (Z - 9) + " 0 10"), 200, () -> Minecraft.getInstance().options.hideGui = true);
        for (int w = 0; w < WALLS.size(); w++) {
            List<String> build = new ArrayList<>(List.of(
                    END + "fill " + (X - 4) + " " + Y + " " + (Z - 8) + " " + (X + 32) + " " + Y + " " + (Z + 6) + " minecraft:end_stone",
                    END + "fill " + (X - 4) + " " + (Y + 1) + " " + (Z - 8) + " " + (X + 32) + " " + (Y + 6) + " " + (Z + 6) + " minecraft:air"));
            List<String> wall = WALLS.get(w);
            for (int i = 0; i < wall.size(); i++)
                build.add(END + "fill " + (X + i * 4) + " " + (Y + 1) + " " + Z + " " + (X + i * 4 + 2) + " " + (Y + 3) + " " + (Z + 2) + " " + wall.get(i));
            sink.add("textures-build-" + w, build, 30, null);
            sink.add("textures-wall-" + w + "-east", List.of(at(X + 6, Y + 3.6, Z - 5.5, 0, 18)), 25, null);
            sink.add("textures-wall-" + w + "-west", List.of(at(X + 21, Y + 3.6, Z - 5.5, 0, 18)), 25, null);
        }
        List<String> build = new ArrayList<>(List.of(END + "fill " + (X - 4) + " " + (Y + 1) + " " + (Z - 8) + " " + (X + 32) + " " + (Y + 6) + " " + (Z + 6) + " minecraft:air"));
        for (int i = 0; i < SMALL.size(); i++) build.add(END + "setblock " + (X + i * 2) + " " + (Y + 1) + " " + Z + " " + SMALL.get(i));
        sink.add("textures-build-small", build, 30, null);
        sink.add("textures-small-east", List.of(at(X + 5.5, Y + 0.8, Z - 3.8, 0, 22)), 25, null);
        sink.add("textures-small-west", List.of(at(X + 15.5, Y + 0.8, Z - 3.8, 0, 22)), 25, null);
        // Prefix "textures-crystals": the row, then the two as they stand on the Shelf: on spires, a wall and a ceiling
        List<String> row = new ArrayList<>(List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "clear @s",
                END + "tp @s " + (X + 7) + " " + (Y + 4) + " " + (Z - 9) + " 0 10",
                END + "fill " + (X - 4) + " " + Y + " " + (Z - 8) + " " + (X + 32) + " " + Y + " " + (Z + 6) + " minecraft:end_stone",
                END + "fill " + (X - 4) + " " + (Y + 1) + " " + (Z - 8) + " " + (X + 32) + " " + (Y + 8) + " " + (Z + 6) + " minecraft:air"));
        for (int i = 0; i < CRYSTALS.size(); i++) row.add(END + "setblock " + (X + i * 2) + " " + (Y + 1) + " " + (Z - 3) + " endoverhaul:" + CRYSTALS.get(i));
        for (int i = 0; i < 4; i++) row.add(END + "fill " + (X + i * 4) + " " + (Y + 1) + " " + (Z + 4) + " " + (X + i * 4) + " " + (Y + 3 + i % 2) + " " + (Z + 4) + " endoverhaul:shelf_crystal");
        row.add(END + "setblock " + X + " " + (Y + 4) + " " + (Z + 4) + " endoverhaul:shelf_crystal_cluster");
        row.add(END + "setblock " + (X + 4) + " " + (Y + 5) + " " + (Z + 4) + " endoverhaul:drift_crystal[natural=true]");
        row.add(END + "setblock " + (X + 8) + " " + (Y + 3) + " " + (Z + 3) + " endoverhaul:drift_crystal[natural=true,facing=north]");
        row.add(END + "setblock " + (X + 12) + " " + (Y + 5) + " " + (Z + 4) + " endoverhaul:shelf_crystal_cluster");
        row.add(END + "setblock " + (X + 10) + " " + (Y + 5) + " " + (Z + 4) + " endoverhaul:shelf_crystal");
        row.add(END + "setblock " + (X + 10) + " " + (Y + 4) + " " + (Z + 4) + " endoverhaul:drift_crystal[natural=true,facing=down]");
        sink.add("textures-crystals-build", row, 200, () -> Minecraft.getInstance().options.hideGui = true);
        sink.add("textures-crystals-row", List.of(at(X + 7.5, Y + 1.2, Z - 9.5, 0, 14)), 25, null);
        sink.add("textures-crystals-close", List.of(at(X + 8, Y + 0.4, Z - 5.6, 0, 10)), 25, null);
        sink.add("textures-crystals-spires", List.of(at(X + 6.5, Y + 2, Z - 2.2, 0, -8)), 25, null);
        sink.add("textures-crystals-far", List.of(at(X + 6.5, Y + 6, Z - 38, 0, 6)), 25, null);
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
