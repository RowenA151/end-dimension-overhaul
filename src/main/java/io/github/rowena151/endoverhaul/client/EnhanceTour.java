package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.enhance.Charged;
import io.github.rowena151.endoverhaul.enhance.Charging;
import io.github.rowena151.endoverhaul.enhance.Enhancement;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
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
        return "minecraft:" + item + "[endoverhaul:enhancements=[" + String.join(",", java.util.Arrays.stream(on).map(s -> '"' + s + '"').toList()) + "]]";
    }

    static void stops(MinecraftServer server, VisualPassTour.Sink sink) {
        ServerLevel end = server.getLevel(Level.END);
        int x = 2000, y = 110, z = 2000;
        sink.add("enh-go", List.of("gamerule sendCommandFeedback false", "gamerule doMobSpawning false", "gamemode survival @s", "effect give @s minecraft:resistance infinite 4 true",
                "effect give @s minecraft:night_vision infinite 0 true", "clear @s", END + "tp @s " + (x + 0.5) + " " + (y + 1) + " " + (z + 0.5) + " 0 5", "gamemode spectator @s"), 160, () -> view(CameraType.FIRST_PERSON));
        sink.add("enh-floor", List.of(END + "fill " + (x - 12) + " " + y + " " + (z - 6) + " " + (x + 12) + " " + y + " " + (z + 26) + " minecraft:end_stone", "gamemode survival @s",
                END + "tp @s " + (x + 0.5) + " " + (y + 1) + " " + (z + 0.5) + " 0 0"), 40, null);
        List<String> bag = new ArrayList<>();
        String[] kinds = {"diamond_sword", "bow", "shield", "diamond_chestplate"};
        int slot = 0;
        for (Enhancement e : Enhancement.values()) for (String k : kinds) if (slot < 27) bag.add("item replace entity @s inventory." + slot++ + " with " + gear(k, e.getSerializedName()));
        String[] all = {gear("netherite_sword", "upfall", "drift", "pinned"), gear("netherite_axe", "chained", "chained", "hushed"), gear("mace", "upfall", "upfall", "upfall"), gear("trident", "drift", "rebound", "pinned"),
                gear("crossbow", "chained", "anchored", "rebound"), gear("iron_pickaxe", "anchored", "anchored", "anchored"), gear("elytra", "upfall"), "endoverhaul:breath_horn[endoverhaul:breaths=8]",
                "endoverhaul:upfall_shard[endoverhaul:charged={},minecraft:enchantment_glint_override=true]"};
        for (int i = 0; i < all.length; i++) bag.add("item replace entity @s hotbar." + i + " with " + all[i]);
        sink.add("enh-bag", bag, 20, () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().setScreen(new InventoryScreen(Minecraft.getInstance().player))));
        String[] held = {all[0], all[1], all[2], all[3], gear("bow", "drift", "upfall", "hushed"), all[4], all[5], gear("shield", "rebound", "pinned", "chained"), all[7]};
        for (int i = 0; i < held.length; i++) {
            String it = held[i];
            sink.add("enh-hand-" + i, List.of("item replace entity @s weapon.mainhand with " + it), 25, () -> view(CameraType.FIRST_PERSON));
            sink.add("enh-hand-" + i + "-3rd", List.of(), 15, () -> view(CameraType.THIRD_PERSON_FRONT));
        }
        sink.add("enh-horn", List.of(), 12, () -> use(true));
        sink.add("enh-horn-1st", List.of(), 12, () -> view(CameraType.FIRST_PERSON));
        // seven sets, then one with a trim, which hides it
        List<String> stands = new ArrayList<>(List.of("clear @s", END + "tp @s " + (x + 0.5) + " " + (y + 1) + " " + (z + 2.5) + " 0 8"));
        int n = 0;
        for (Enhancement e : Enhancement.values()) stands.add(stand(x - 5.5 + 1.5 * n++, y + 1, z + 7.5, e.getSerializedName(), ""));
        stands.add(stand(x - 5.5 + 1.5 * n, y + 1, z + 7.5, "upfall", ",\"minecraft:trim\":{material:\"minecraft:gold\",pattern:\"minecraft:silence\"}"));
        sink.add("enh-stands", stands, 30, () -> { use(false); view(CameraType.FIRST_PERSON); });
        sink.add("enh-stands-l", List.of(END + "tp @s " + (x - 4) + " " + (y + 1) + " " + (z + 4.8) + " 0 10"), 15, null);
        sink.add("enh-stands-r", List.of(END + "tp @s " + (x + 2.5) + " " + (y + 1) + " " + (z + 4.8) + " 0 10"), 15, null);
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

    private static String stand(double x, int y, double z, String on, String more) {
        String[] set = {"boots", "leggings", "chestplate", "helmet"};
        List<String> items = new ArrayList<>();
        for (String s : set) items.add("{id:\"minecraft:diamond_" + s + "\",count:1,components:{\"endoverhaul:enhancements\":[\"" + on + "\"]" + more + "}}");
        return END + "summon minecraft:armor_stand " + x + " " + y + " " + z + " {Rotation:[180f,0f],ShowArms:1b,ArmorItems:[" + String.join(",", items) + "]}";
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
