package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.enhance.Charged;
import io.github.rowena151.endoverhaul.enhance.Charging;
import io.github.rowena151.endoverhaul.enhance.Enhancement;
import io.github.rowena151.endoverhaul.enhance.Enhancements;
import io.github.rowena151.endoverhaul.registry.ModEnhance;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntityTypeTest;

/** Prefix "enh": enhanced gear in the bag, in the hand, on armor stands, at the smithing table, and each creature at work on its material. */
final class EnhanceTour {
    private EnhanceTour() {}

    private static final String END = "execute in minecraft:the_end run ";
    /** A creature, extra data, and the material it charges. */
    private static final String[][] CREATURES = {
            {"stilled", "", "anchored"}, {"moonfish", "", "drift"}, {"storm_shardmole", "", "upfall"}, {"chainbound_crawler", "", "chained"},
            {"minecraft:enderman", "", "pinned"}, {"knucklebone", "", "rebound"}, {"hushed_scutter", "", "hushed"}};

    private static String gear(String item, String... on) {
        return (item.contains(":") ? "" : "minecraft:") + item + "[endoverhaul:enhancements=[" + String.join(",", java.util.Arrays.stream(on).map(s -> '"' + s + '"').toList()) + "]]";
    }

    static void stops(MinecraftServer server, VisualPassTour.Sink sink) {
        ServerLevel end = server.getLevel(Level.END);
        int x = 2000, y = 110, z = 2000;
        sink.add("enh-go", List.of("gamerule sendCommandFeedback false", "gamerule doMobSpawning false", "gamemode survival @s", "effect give @s minecraft:resistance infinite 4 true",
                "effect give @s minecraft:night_vision infinite 0 true", "clear @s", END + "tp @s " + (x + 0.5) + " " + (y + 1) + " " + (z + 0.5) + " 0 5", "gamemode spectator @s"), 160, () -> view(CameraType.FIRST_PERSON));
        sink.add("enh-floor", List.of(END + "fill " + (x - 12) + " " + y + " " + (z - 6) + " " + (x + 12) + " " + y + " " + (z + 26) + " minecraft:end_stone", "gamemode survival @s",
                END + "tp @s " + (x + 0.5) + " " + (y + 1) + " " + (z + 0.5) + " 0 0"), 40, null);
        // every picture as it lies in the bag, at level I and at level III, the plain item at the end of the row
        String[] tools = {"diamond_sword", "diamond_pickaxe", "iron_axe", "netherite_shovel", "golden_hoe", "mace"}, others = {"bow", "crossbow", "trident", "endoverhaul:slingshot", "shield", "elytra"},
                armor = {"diamond_helmet", "iron_chestplate", "netherite_leggings", "golden_boots", "shears", "endoverhaul:pith_slingshot"};
        page(server, end, sink, "enh-bag-tools", tools, 1);
        page(server, end, sink, "enh-bag-tools-3", tools, 3);
        page(server, end, sink, "enh-bag-others", others, 1);
        page(server, end, sink, "enh-bag-others-3", others, 3);
        page(server, end, sink, "enh-bag-armor", armor, 1);
        page(server, end, sink, "enh-bag-armor-trim", armor, 0);
        String[] held = {"diamond_sword", "diamond_pickaxe", "iron_axe", "netherite_shovel", "golden_hoe", "bow", "crossbow", "trident", "mace", "shield", "endoverhaul:slingshot"};
        Enhancement[] all = Enhancement.values();
        for (int i = 0; i < held.length; i++) {
            String e = all[i % all.length].getSerializedName(), it = gear(held[i], e, e, e);
            sink.add("enh-hand-" + i, List.of("item replace entity @s weapon.mainhand with " + it), 25, () -> view(CameraType.FIRST_PERSON));
            sink.add("enh-hand-" + i + "-3rd", List.of(), 15, () -> view(CameraType.THIRD_PERSON_FRONT));
        }
        // every kind of gear at level III in the round, turned so that its thickness shows; and the tools nobody drew a design for (other mods' too, if they are there)
        String[][] racks = {{"diamond_sword", "diamond_pickaxe", "iron_axe", "netherite_shovel", "golden_hoe", "bow"}, {"crossbow", "trident", "mace", "shield", "endoverhaul:slingshot", "endoverhaul:pith_slingshot"},
                net.neoforged.fml.ModList.get().isLoaded("farmersdelight") ? new String[] {"shears", "fishing_rod", "farmersdelight:diamond_knife"} : new String[] {"shears", "fishing_rod"}};
        for (int half = 0; half < racks.length; half++) for (int from = 0; from < all.length; from += 4) {
            List<String> rack = new ArrayList<>(List.of("kill @e[tag=enh]", "kill @e[type=minecraft:armor_stand]", "kill @e[type=minecraft:item]", END + "fill " + (x - 9) + " " + (y + 1) + " " + (z + 7) + " " + (x + 9) + " " + (y + 8) + " " + (z + 7) + " minecraft:light_blue_terracotta",
                    "item replace entity @s weapon.mainhand with minecraft:air", END + "tp @s " + (x + 0.5) + " " + (y + 1) + " " + (z + 2.5) + " 0 0"));
            for (int r = 0; r < Math.min(4, all.length - from); r++) for (int c = 0; c < racks[half].length; c++) {
                boolean small = racks[half][c].equals("trident") || racks[half][c].equals("shield");
                String on = '"' + all[from + r].getSerializedName() + '"';
                rack.add(END + "summon minecraft:item_display " + (x + 3.5 - c * 1.2) + " " + (y + 4.15 - r) + " " + (z + 5.6) + " {Tags:[\"enh\"],Rotation:[-35f,0f],brightness:{sky:15,block:15},transformation:{translation:[0f," + (small ? -0.35 : 0) + "f,0f],left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],scale:[" + (small ? "0.5f,0.5f,0.5f" : "1f,1f,1f") + "]},item:{id:\"" + (racks[half][c].contains(":") ? "" : "minecraft:") + racks[half][c]
                        + "\",count:1,components:{\"endoverhaul:enhancements\":[" + on + "," + on + "," + on + "]}}}");
            }
            sink.add("enh-rack-" + (half * 2 + from / 4), rack, 25, () -> { view(CameraType.FIRST_PERSON); Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = true); });
        }
        // the shields by themselves, near and from the side, then from behind
        for (boolean back : new boolean[] {false, true}) {
            List<String> shields = new ArrayList<>(List.of("kill @e[tag=enh]"));
            for (int i = 0; i < all.length; i++) {
                String on = '"' + all[i].getSerializedName() + '"';
                shields.add(END + "summon minecraft:item_display " + (x + 3.5 - i % 4 * 2) + " " + (y + 3.6 - i / 4 * 2) + " " + (z + 5.6) + " {Tags:[\"enh\"],Rotation:[" + (back ? 145 : -35) + "f,0f],brightness:{sky:15,block:15},item:{id:\"minecraft:shield\",count:1,components:{\"endoverhaul:enhancements\":["
                        + on + "," + on + "," + on + "]}}}");
            }
            sink.add("enh-rack-shields" + (back ? "-back" : ""), shields, 25, null);
        }
        sink.add("enh-rack-off", List.of("kill @e[tag=enh]", END + "fill " + (x - 9) + " " + (y + 1) + " " + (z + 7) + " " + (x + 9) + " " + (y + 8) + " " + (z + 7) + " minecraft:air"), 5, null);
        sink.add("enh-horn", List.of("item replace entity @s weapon.mainhand with endoverhaul:breath_horn[endoverhaul:breaths=8]"), 25, () -> use(true));
        sink.add("enh-horn-1st", List.of(), 12, () -> view(CameraType.FIRST_PERSON));
        // each set from the front and from behind, then with a trim, which leaves the band of its material
        for (int i = 0; i < all.length; i++) {
            String e = all[i].getSerializedName(), trim = ",\"minecraft:trim\":{material:\"minecraft:gold\",pattern:\"minecraft:silence\"}";
            sink.add("enh-stand-" + e, List.of("item replace entity @s weapon.mainhand with minecraft:air", "kill @e[type=minecraft:armor_stand]", END + "tp @s " + (x + 0.5) + " " + (y + 1) + " " + (z + 2.4) + " 0 7",
                    stand(x - 1.6, y + 1, z + 6.2, 180, e, ""), stand(x + 0.5, y + 1, z + 6.2, 20, e, ""), stand(x + 2.6, y + 1, z + 6.2, 215, e, trim)), 30, () -> { use(false); view(CameraType.FIRST_PERSON); Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = true); });
        }
        List<String> wings = new ArrayList<>(List.of("kill @e[type=minecraft:armor_stand]", END + "tp @s " + (x + 0.5) + " " + (y + 1) + " " + (z + 3.5) + " 0 8"));
        for (int i = 0; i < all.length; i++) wings.add(END + "summon minecraft:armor_stand " + (x - 4 + 1.5 * i) + " " + (y + 1) + " " + (z + 7.5) + " {ArmorItems:[{},{},{id:\"" + (i % 2 == 0 ? "endoverhaul:dragonwing_elytra" : "minecraft:elytra") + "\",count:1,components:{\"endoverhaul:enhancements\":[\"" + all[i].getSerializedName() + "\"]}},{}]}");
        sink.add("enh-wings", wings, 30, null);
        sink.add("enh-smith", List.of("kill @e[type=minecraft:armor_stand]"), 20, () -> server.execute(() -> {
            var p = server.getPlayerList().getPlayers().getFirst();
            p.openMenu(new SimpleMenuProvider((id, inv, who) -> new SmithingMenu(id, inv, ContainerLevelAccess.create(end, who.blockPosition())) {
                @Override
                public boolean stillValid(net.minecraft.world.entity.player.Player w) {
                    return true;
                }
            }, Component.translatable("container.upgrade")));
            p.containerMenu.getSlot(1).set(new ItemStack(Items.NETHERITE_SWORD));
            p.containerMenu.getSlot(2).set(Charged.of(Enhancement.UPFALL));
        }));
        for (String[] c : CREATURES) {
            String id = c[0].contains(":") ? c[0] : "endoverhaul:" + c[0], name = c[0].replaceAll(".*:", "");
            sink.add("enh-" + name + "-go", List.of("kill @e[tag=enh]", "kill @e[type=minecraft:item]", "gamerule sendCommandFeedback false", END + "tp @s " + (x + 0.5) + " " + (y + 1) + " " + (z + 3.5) + " 0 12",
                    END + "summon " + id + " " + (x + 0.5) + " " + (y + (name.equals("moonfish") ? 2.2 : 1)) + " " + (z + 7.0) + " {Tags:[\"enh\"],PersistenceRequired:1b,Rotation:[180f,0f]}",
                    name.equals("moonfish") ? END + "summon " + id + " " + (x + 2.5) + " " + (y + 2) + " " + (z + 8.0) + " {Tags:[\"enh2\"],PersistenceRequired:1b}" : "kill @e[tag=enh2]"), 3, () -> view(CameraType.FIRST_PERSON));
            sink.add("enh-" + name + "-a", List.of(), 30, () -> server.execute(() -> {
                for (Mob m : end.getEntities(EntityTypeTest.forClass(Mob.class), m -> m.getTags().contains("enh"))) {
                    if (m instanceof io.github.rowena151.endoverhaul.stilled.Stilled s) s.setFree();
                    Charging.begin(m, new ItemStack(material(c[2])), server.getPlayerList().getPlayers().getFirst());
                }
            }));
            sink.add("enh-" + name + "-b", List.of(), 30, null);
            sink.add("enh-" + name + "-c", List.of(), 35, null);
        }
        sink.add("enh-done", List.of("kill @e[tag=enh]", "kill @e[tag=enh2]", "clear @s", "effect clear @s", "gamemode spectator @s"), 5, () -> view(CameraType.FIRST_PERSON));
    }

    private static net.minecraft.world.item.Item material(String enhancement) {
        for (Enhancement e : Enhancement.values()) if (e.getSerializedName().equals(enhancement)) return e.material();
        return BuiltInRegistries.ITEM.get(io.github.rowena151.endoverhaul.EndOverhaul.id(enhancement));
    }

    private static String stand(double x, int y, double z, int turned, String on, String more) {
        String[] set = {"iron_boots", "netherite_leggings", "diamond_chestplate", "diamond_helmet"};
        List<String> items = new ArrayList<>();
        for (String s : set) items.add("{id:\"minecraft:" + s + "\",count:1,components:{\"endoverhaul:enhancements\":[\"" + on + "\"]" + more + "}}");
        return END + "summon minecraft:armor_stand " + x + " " + y + " " + z + " {Rotation:[" + turned + "f,0f],ShowArms:1b,ArmorItems:[" + String.join(",", items) + "]}";
    }

    /** A chest that shows {@code items}, a row each: every enhancement {@code level} times (0: once, and armor with a trim), then the plain one and one with three different ones. */
    private static void page(MinecraftServer server, ServerLevel end, VisualPassTour.Sink sink, String name, String[] items, int level) {
        sink.add(name, List.of(), 20, () -> server.execute(() -> {
            var box = new net.minecraft.world.SimpleContainer(54);
            for (int r = 0; r < items.length; r++) for (int c = 0; c < 9; c++) {
                ItemStack it = new ItemStack(BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(items[r])));
                Enhancement[] all = Enhancement.values();
                if (c < 7) it.set(ModEnhance.ENHANCEMENTS.get(), new Enhancements(java.util.Collections.nCopies(Math.max(1, level), all[c])));
                if (level == 0 && r < 4) {
                    var known = end.registryAccess();
                    it.set(net.minecraft.core.component.DataComponents.TRIM, new net.minecraft.world.item.armortrim.ArmorTrim(known.holderOrThrow(net.minecraft.world.item.armortrim.TrimMaterials.REDSTONE), known.holderOrThrow(net.minecraft.world.item.armortrim.TrimPatterns.SILENCE)));
                }
                if (c == 5) it.set(net.minecraft.core.component.DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
                if (c == 8) it.set(ModEnhance.ENHANCEMENTS.get(), new Enhancements(List.of(all[r], all[(r + 2) % 7], all[(r + 4) % 7])));
                box.setItem(r * 9 + c, it);
            }
            server.getPlayerList().getPlayers().getFirst().openMenu(new SimpleMenuProvider((id, inv, who) -> net.minecraft.world.inventory.ChestMenu.sixRows(id, inv, box), Component.literal(name)));
        }));
    }

    private static void use(boolean down) {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            if (down) KeyMapping.click(mc.options.keyUse.getKey());
            KeyMapping.set(mc.options.keyUse.getKey(), down);
        });
    }

    private static void view(CameraType type) {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            mc.setScreen(null);
            mc.options.hideGui = false;
            mc.options.setCameraType(type);
        });
    }
}
