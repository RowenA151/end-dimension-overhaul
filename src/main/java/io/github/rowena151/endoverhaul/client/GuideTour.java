package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.item.TabSort;
import io.github.rowena151.endoverhaul.registry.ModCreativeTab;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.item.CreativeModeTab;

/**
 * Dev-only look at the guide book and the creative tabs ({@code scripts/tour.sh guide}): the contents spread, a search,
 * a chapter's list, a chapter's text, an item page, and each of the mod's seven creative tabs.
 */
final class GuideTour {
    private GuideTour() {}

    static void stops(VisualPassTour.Sink sink) {
        sink.add("guide-arrive", List.of("gamemode creative @s", "effect give @s minecraft:night_vision infinite 0 true"), 60, () -> hud());
        sink.add("guide-home", List.of(), 20, () -> open(-1, null, 0, ""));
        sink.add("guide-search", List.of(), 20, () -> open(-1, null, 0, "crystal"));
        sink.add("guide-start", List.of(), 20, () -> open(0, null, 0, ""));
        sink.add("guide-welcome", List.of(), 20, () -> open(0, "chapter/welcome", 0, ""));
        sink.add("guide-welcome-2", List.of(), 20, () -> open(0, "chapter/welcome", 1, ""));
        sink.add("guide-rift-gate", List.of(), 20, () -> open(1, "rift_gate", 0, ""));
        sink.add("guide-land-2", List.of(), 20, () -> open(6, null, 1, ""));
        for (int i = 0; i < 2; i++) {
            int spread = i;
            sink.add("guide-road-" + (i + 1), List.of(), 20, () -> open(0, "chapter/the_road", spread, ""));
            sink.add("guide-below-" + (i + 1), List.of(), 20, () -> open(6, "chapter/below", spread, ""));
            sink.add("guide-sky-" + (i + 1), List.of(), 20, () -> open(6, "chapter/the_sky", spread, ""));
        }
        sink.add("guide-reliquary", List.of(), 20, () -> open(1, "drowned_reliquary", 0, ""));
        sink.add("guide-dragon-fight", List.of(), 20, () -> open(2, "chapter/dragon_fight", 0, ""));
        for (String k : List.of("vaulter_spawn_egg", "tear_frog_spawn_egg", "void_drifter_spawn_egg", "wyrm_spawn_egg", "onlooker_spawn_egg", "young_dragon_spawn_egg", "custodian_spawn_egg", "shardmole_spawn_egg", "chorus_moth_spawn_egg", "peeled_spawn_egg", "the_first_spawn_egg", "breath_grazer_spawn_egg", "end_brewer_spawn_egg"))
            sink.add("guide-" + k.replace("_spawn_egg", "").replace('_', '-'), List.of(), 20, () -> open(5, k, 0, ""));
        for (String k : List.of("shard_crown", "waypost", "rookery_stack", "heart_hollow"))
            sink.add("guide-" + k.replace('_', '-'), List.of(), 20, () -> open(6, k, 0, ""));
        sink.add("guide-block", List.of(), 20, () -> open(8, "void_slate_bricks", 0, ""));
        sink.add("guide-creatures", List.of(), 20, () -> open(5, null, 0, ""));
        sink.add("guide-building-2", List.of(), 20, () -> open(8, null, 1, ""));
        sink.add("guide-enchant", List.of(), 20, () -> open(4, "enchantment.voidstep", 0, ""));
        for (TabSort.Tab t : TabSort.Tab.values())
            sink.add("guide-tab-" + t.id, List.of(), 25, () -> creative(ModCreativeTab.TABS_BY_KIND.get(t).get()));
        sink.add("guide-done", List.of("gamemode spectator @s", "effect clear @s"), 5, () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().setScreen(null)));
    }

    private static void hud() {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            mc.options.hideGui = false;
            mc.gui.getChat().clearMessages(false);
            mc.options.chatVisibility().set(net.minecraft.world.entity.player.ChatVisiblity.HIDDEN);
        });
    }

    private static void open(int category, String entry, int spread, String query) {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> GuideScreen.openAt(category, entry, spread, query));
    }

    private static void creative(CreativeModeTab tab) {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            if (mc.player == null) return;
            try {
                // The screen opens on its static selected tab (and the page that holds it).
                var f = CreativeModeInventoryScreen.class.getDeclaredField("selectedTab");
                f.setAccessible(true);
                f.set(null, tab);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
            mc.setScreen(new CreativeModeInventoryScreen(mc.player, mc.player.connection.enabledFeatures(), false));
        });
    }
}
