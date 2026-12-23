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
                    "endoverhaul:moth_roost[moths=2]", "minecraft:bee_nest"),
            List.of("minecraft:deepslate", "endoverhaul:void_slate", "endoverhaul:cobbled_void_slate", "endoverhaul:polished_void_slate",
                    "endoverhaul:void_slate_bricks", "endoverhaul:void_slate_tiles", "minecraft:deepslate_tiles"),
            List.of("minecraft:bone_block", "endoverhaul:marrow_bone[marrow=0]", "endoverhaul:marrow_bone[marrow=1]", "endoverhaul:marrow_bone[marrow=2]",
                    "endoverhaul:marrow_bone[axis=x,marrow=1]", "endoverhaul:dragon_slough", "endoverhaul:scale_pile[layers=3]"),
            List.of("minecraft:coarse_dirt", "endoverhaul:chorus_loam", "endoverhaul:pebbled_loam", "endoverhaul:breathing_slate", "endoverhaul:crawler_sac[eggs=0]",
                    "endoverhaul:crawler_sac", "endoverhaul:chime_nest"));
    /** The Shelf Crystal's stages beside the Drift Crystal, working and still, and the other crystals. */
    private static final List<String> CRYSTALS = List.of("small_shelf_crystal_bud", "medium_shelf_crystal_bud", "large_shelf_crystal_bud", "shelf_crystal_cluster",
            "drift_crystal[natural=true]", "drift_crystal", "upfall_cluster");
    private static final List<String> SMALL = List.of("minecraft:amethyst_cluster", "endoverhaul:small_shelf_crystal_bud", "endoverhaul:medium_shelf_crystal_bud",
            "endoverhaul:large_shelf_crystal_bud", "endoverhaul:shelf_crystal_cluster", "endoverhaul:upfall_cluster", "endoverhaul:upfall_cluster[ripe=true]",
            "endoverhaul:spore_puff", "endoverhaul:spore_puff[charged=false]", "endoverhaul:fen_ash", "endoverhaul:lift_pad[powered=true]", "endoverhaul:chorus_trapdoor", "endoverhaul:grove_sprout");
    private static final List<String> ITEMS = List.of("drift_crystal", "shelf_crystal", "void_drifter_bucket", "upfall_shard", "architectural_fragment", "husk_segment", "first_trinket",
            "chorus_saddle", "dragonwing_elytra", "rift_tether", "severed_tether", "broken_rift_gate", "void_tears_bottle", "void_tears_bucket",
            "domain_coral", "shelf_crystal_cluster", "upfall_cluster", "tuning_fork", "tether_lead",
            "driftberries", "tendril_pods", "grove_sprout", "stable_grove_sprout", "unstable_grove_sprout", "trial_key", "anchored_upgrade_smithing_template",
            // the item command counts inventory slots to 26, so no more fit
            "dragon_marrow");

    /** Prefix "textures-workstations", with -PwithWorkstations=compat: the chorus table and chest Every Compat paints, beside theirs. */
    private static void workstations(VisualPassTour.Sink sink) {
        List<String> made = new ArrayList<>(List.of("minecraft:crafting_table", "endoverhaul:chorus_planks", "endoverhaul:chorus_pith[axis=y]"));
        for (var id : net.minecraft.core.registries.BuiltInRegistries.BLOCK.keySet())
            if (id.getNamespace().equals("everycomp") && id.getPath().contains("endoverhaul/")) made.add(id.toString());
        if (made.size() == 3) return;
        // There first: nothing can be built before the land has loaded.
        sink.add("textures-workstations-go", List.of("gamerule sendCommandFeedback false", "gamemode spectator @s",
                END + "tp @s " + (X + 4) + " " + (Y + 4) + " " + (Z - 9) + " 0 10"), 200, () -> Minecraft.getInstance().options.hideGui = true);
        List<String> build = new ArrayList<>(List.of(
                END + "fill " + (X - 4) + " " + Y + " " + (Z - 8) + " " + (X + 32) + " " + Y + " " + (Z + 6) + " minecraft:end_stone",
                END + "fill " + (X - 4) + " " + (Y + 1) + " " + (Z - 8) + " " + (X + 32) + " " + (Y + 8) + " " + (Z + 6) + " minecraft:air"));
        for (int i = 0; i < made.size(); i++) build.add(END + "setblock " + (X + i * 2) + " " + (Y + 1) + " " + Z + " " + made.get(i));
        sink.add("textures-workstations-build", build, 30, null);
        sink.add("textures-workstations-row", List.of(at(X + made.size() - 0.5, Y + 1.2, Z - 5.5, 0, 20)), 25, null);
    }

    /** Prefix "textures-chorus": stable and unstable chorus, a ripe bud beside a charged one, with the fruits in the bar. */
    private static void chorus(VisualPassTour.Sink sink) {
        sink.add("textures-chorus-go", List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", END + "tp @s " + (X + 4) + " " + (Y + 4) + " " + (Z - 9) + " 0 10"), 200, null);
        List<String> build = new ArrayList<>(List.of(
                END + "fill " + (X - 4) + " " + Y + " " + (Z - 8) + " " + (X + 12) + " " + Y + " " + (Z + 6) + " minecraft:end_stone",
                END + "fill " + (X - 4) + " " + (Y + 1) + " " + (Z - 8) + " " + (X + 12) + " " + (Y + 8) + " " + (Z + 6) + " minecraft:air"));
        String[] types = {"stabilised", "unstable"};
        for (int i = 0; i < 4; i++) {
            String at = (X + i * 2) + " ", type = "endoverhaul:" + types[i / 2] + "_chorus_";
            build.add(END + "setblock " + at + (Y + 1) + " " + Z + " " + type + "plant[down=true,up=true]");
            build.add(END + "setblock " + at + (Y + 2) + " " + Z + " " + type + "flower[age=5,charged=" + (i % 2 == 1) + "]");
        }
        String[] fruits = {"stabilised", "charged_stabilised", "unstable", "charged_unstable"};
        for (int i = 0; i < 4; i++) build.add("item replace entity @s hotbar." + i + " with endoverhaul:" + fruits[i] + "_chorus_fruit");
        sink.add("textures-chorus-build", build, 30, null);
        sink.add("textures-chorus-near", List.of("gamemode creative @s", at(X + 3.5, Y + 1.0, Z - 3.2, 0, 14)), 30, null);
        sink.add("textures-chorus-far", List.of("gamemode spectator @s", at(X + 3.5, Y + 3, Z - 14, 0, 12)), 30, null);
        sink.add("textures-chorus-end", List.of("clear @s"), 5, null);
    }

    static void stops(VisualPassTour.Sink sink) {
        chorus(sink);
        sink.add("textures-go", List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "effect clear @s", "clear @s",
                END + "tp @s " + (X + 14) + " " + (Y + 4) + " " + (Z - 9) + " 0 10"), 200, () -> Minecraft.getInstance().options.hideGui = true);
        for (int w = 0; w < WALLS.size(); w++) {
            List<String> build = new ArrayList<>(List.of(END + "kill @e[type=!minecraft:player,x=" + X + ",y=" + Y + ",z=" + Z + ",distance=..80]", // what the smoke run left there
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
        relays(sink);
        trims(sink);
        workstations(sink);
        List<String> fill = new ArrayList<>(List.of("gamemode survival @s", "effect give @s minecraft:slow_falling infinite 0 true"));
        for (int i = 0; i < ITEMS.size(); i++) fill.add("item replace entity @s inventory." + i + " with endoverhaul:" + ITEMS.get(i));
        sink.add("textures-fill", fill, 10, null);
        sink.add("textures-items", List.of(), 25, () -> screen(true));
        sink.add("textures-end", List.of("clear @s", "effect clear @s", "gamemode spectator @s"), 5, () -> screen(false));
    }

    /** Prefix "textures-relay": the Ender Relay between vanilla's ender chest and vault while the viewer's own store fills up. */
    private static void relays(VisualPassTour.Sink sink) {
        List<String> row = new ArrayList<>(List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "clear @s",
                END + "tp @s " + (X + 7) + " " + (Y + 4) + " " + (Z - 9) + " 0 10",
                END + "fill " + (X - 4) + " " + Y + " " + (Z - 8) + " " + (X + 32) + " " + Y + " " + (Z + 6) + " minecraft:end_stone",
                END + "fill " + (X - 4) + " " + (Y + 1) + " " + (Z - 8) + " " + (X + 32) + " " + (Y + 8) + " " + (Z + 6) + " minecraft:air"));
        List<String> blocks = List.of("minecraft:ender_chest", "endoverhaul:ender_relay", "minecraft:vault", "endoverhaul:crafted_ender_relay[facing=west]", "endoverhaul:trial_vault");
        for (int i = 0; i < blocks.size(); i++) row.add(END + "setblock " + (X + i * 2) + " " + (Y + 1) + " " + Z + " " + blocks.get(i));
        sink.add("textures-relay-build", row, 200, () -> Minecraft.getInstance().options.hideGui = true);
        for (int percent : new int[] {0, 3, 30, 75, 100}) {
            sink.add("textures-relay-fill-" + percent, List.of(at(X + 4.5, Y + 0.9, Z - 3.6, 0, 20)), 60, () -> store(percent));
            sink.add("textures-relay-near-" + percent, List.of(at(X + 2.1, Y + 0.7, Z - 1.3, -10, 38)), 25, null);
        }
        sink.add("textures-relay-far", List.of(at(X + 4.5, Y + 4, Z - 20, 0, 10)), 25, null);
        sink.add("textures-relay-shared", List.of(at(X + 4.5, Y + 0.9, Z - 3.6, 0, 20)), 60, () -> shared(600));
        sink.add("textures-relay-shared-near", List.of(at(X + 2.1, Y + 0.7, Z - 1.3, -10, 38)), 25, null);
        sink.add("textures-relay-items", List.of("gamemode survival @s", "item replace entity @s inventory.1 with minecraft:ender_chest", "item replace entity @s inventory.2 with endoverhaul:ender_relay",
                "item replace entity @s inventory.3 with endoverhaul:crafted_ender_relay", "item replace entity @s inventory.4 with minecraft:stone"), 25, () -> screen(true));
        sink.add("textures-relay-end", List.of("clear @s", "gamemode spectator @s"), 5, () -> {
            store(0);
            screen(false);
        });
    }

    /** Prefix "textures-trim": armor trimmed with Upfall Shards beside amethyst and diamond trims, worn and as icons. */
    private static void trims(VisualPassTour.Sink sink) {
        List<String> metals = List.of("netherite", "diamond", "iron", "golden", "chainmail", "leather"), patterns = List.of("silence", "sentry", "flow", "eye", "spire", "ward");
        // On its own first: a fresh world has to load the place before anything can stand there.
        sink.add("textures-trim-go", List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "clear @s",
                END + "tp @s " + (X + 7) + " " + (Y + 4) + " " + (Z - 9) + " 0 10"), 200, null);
        List<String> row = new ArrayList<>(List.of(END + "kill @e[type=armor_stand]",
                END + "fill " + (X - 4) + " " + Y + " " + (Z - 8) + " " + (X + 32) + " " + Y + " " + (Z + 6) + " minecraft:end_stone",
                END + "fill " + (X - 4) + " " + (Y + 1) + " " + (Z - 8) + " " + (X + 32) + " " + (Y + 8) + " " + (Z + 6) + " minecraft:air"));
        for (int i = 0; i < 8; i++) {
            String metal = i < 6 ? metals.get(i) : "netherite", pattern = i < 6 ? patterns.get(i) : "silence", material = i < 6 ? "endoverhaul:upfall" : i == 6 ? "minecraft:amethyst" : "minecraft:diamond";
            List<String> worn = new ArrayList<>();
            for (String piece : List.of("boots", "leggings", "chestplate", "helmet"))
                worn.add("{id:\"minecraft:" + metal + "_" + piece + "\",count:1,components:{\"minecraft:trim\":{pattern:\"minecraft:" + pattern + "\",material:\"" + material + "\"}}}");
            row.add(END + "summon minecraft:armor_stand " + (X + i * 1.6) + " " + (Y + 1) + " " + (Z + 0.5) + " {Rotation:[180f,0f],ArmorItems:[" + String.join(",", worn) + "]}");
        }
        sink.add("textures-trim-build", row, 60, () -> Minecraft.getInstance().options.hideGui = true);
        sink.add("textures-trim-left", List.of(at(X + 2.4, Y + 0.6, Z - 3.4, 0, 8)), 25, null);
        sink.add("textures-trim-right", List.of(at(X + 8.8, Y + 0.6, Z - 3.4, 0, 8)), 25, null);
        List<String> fill = new ArrayList<>(List.of("gamemode survival @s", "effect give @s minecraft:slow_falling infinite 0 true"));
        int slot = 0;
        for (String metal : List.of("netherite", "diamond", "leather", "iron", "golden", "turtle"))
            for (String piece : metal.equals("turtle") ? List.of("helmet") : List.of("helmet", "chestplate", "leggings", "boots"))
                fill.add("item replace entity @s inventory." + slot++ + " with minecraft:" + metal + "_" + piece + "[trim={pattern:\"minecraft:silence\",material:\"endoverhaul:upfall\"}]");
        fill.add("item replace entity @s inventory." + slot++ + " with minecraft:iron_chestplate[trim={pattern:\"minecraft:silence\",material:\"minecraft:amethyst\"}]");
        fill.add("item replace entity @s inventory." + slot + " with minecraft:iron_chestplate");
        sink.add("textures-trim-fill", fill, 10, null);
        sink.add("textures-trim-icons", List.of(), 25, () -> screen(true));
        sink.add("textures-trim-end", List.of("clear @s", "effect clear @s", "gamemode spectator @s"), 5, () -> screen(false));
    }

    /** Shows the row's Relays as a living domain's: on this client only, {@code fill} thousandths of a store everybody shares. */
    private static void shared(int fill) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        var tag = new net.minecraft.nbt.CompoundTag();
        tag.putInt("shared", fill);
        for (int i = 0; i < 5; i++)
            if (level.getBlockEntity(new net.minecraft.core.BlockPos(X + i * 2, Y + 1, Z)) instanceof io.github.rowena151.endoverhaul.block.EnderRelayBlockEntity be) be.handleUpdateTag(tag, level.registryAccess());
    }

    /** Fills the viewer's own Relay store to {@code percent} of what it holds. */
    private static void store(int percent) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        if (server == null) return;
        server.execute(() -> {
            for (var p : server.getPlayerList().getPlayers()) {
                var s = io.github.rowena151.endoverhaul.relay.EnderRelays.personal(p);
                s.clear();
                long cap = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.relayPersonalItems();
                s.giveBack(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ENDER_PEARL, (int) (cap * percent / 100)));
            }
        });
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
