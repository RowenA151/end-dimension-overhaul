package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.gear.GearChain;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntityTypeTest;

/**
 * Dev-only look at the ranged gear and shields: every item in the inventory and in both hands, then a cow and a phantom on
 * Chained Arrows, a cow reeled in by the Chain Crossbow, and an arrow sent back off a Shell Shield. {@code scripts/tour.sh gear}.
 */
final class GearTour {
    private GearTour() {}

    private static final String END = "execute in minecraft:the_end run ", MOD = "endoverhaul:";
    private static final String BANNER = "minecraft:base_color=\"purple\",minecraft:banner_patterns=[{pattern:\"minecraft:creeper\",color:\"white\"}]";
    private static final String LOADED = "minecraft:crossbow[endoverhaul:enhancements=[\"chained\"],minecraft:charged_projectiles=[{id:\"minecraft:arrow\"}]]",
            CHAINED = "minecraft:crossbow[endoverhaul:enhancements=[\"chained\"]]", SHIELD = "minecraft:shield[endoverhaul:enhancements=[\"rebound\"]]";

    static void stops(MinecraftServer server, VisualPassTour.Sink sink) {
        ServerLevel end = server.getLevel(Level.END);
        int x = 2000, y = 110, z = 2000;
        String kill = "kill @e[tag=gear]";
        sink.add("gear-go", List.of("gamerule sendCommandFeedback false", "gamerule doMobSpawning false", "gamemode survival @s",
                "effect give @s minecraft:resistance infinite 4 true", "effect give @s minecraft:night_vision infinite 0 true", "clear @s",
                END + "tp @s " + (x + 0.5) + " " + (y + 1) + " " + (z + 0.5) + " 0 5",
                "gamemode spectator @s"), 160, () -> view(CameraType.FIRST_PERSON));
        // Clear of storm clouds: a floor, and air over it.
        sink.add("gear-floor", List.of(END + "fill " + (x - 12) + " " + y + " " + (z - 6) + " " + (x + 12) + " " + y + " " + (z + 26) + " minecraft:end_stone", "gamemode survival @s",
                END + "tp @s " + (x + 0.5) + " " + (y + 1) + " " + (z + 0.5) + " 0 0"), 40, null);
        List<String> bag = new ArrayList<>();
        String[] all = {MOD + "chained_arrow 16", CHAINED, LOADED, "minecraft:bow[endoverhaul:enhancements=[\"drift\"]]",
                SHIELD, "minecraft:shield[endoverhaul:enhancements=[\"rebound\"]," + BANNER + "]", "minecraft:shield", "minecraft:crossbow", "minecraft:arrow",
                "minecraft:tipped_arrow[minecraft:potion_contents=\"" + MOD + "pinning\"]", "minecraft:potion[minecraft:potion_contents=\"" + MOD + "pinning\"]"};
        for (int i = 0; i < all.length; i++) bag.add("item replace entity @s " + (i < 9 ? "hotbar." + i : "inventory." + (i - 9)) + " with " + all[i]);
        sink.add("gear-bag", bag, 20, () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().setScreen(new InventoryScreen(Minecraft.getInstance().player))));
        sink.add("gear-hand-crossbow", held(CHAINED, MOD + "chained_arrow"), 25, () -> view(CameraType.FIRST_PERSON));
        sink.add("gear-hand-loaded", held(LOADED, null), 25, null);
        sink.add("gear-hand-loaded-3rd", List.of(), 15, () -> view(CameraType.THIRD_PERSON_FRONT));
        sink.add("gear-hand-draw-3rd", held(CHAINED, "minecraft:arrow"), 25, () -> use(true));
        sink.add("gear-hand-draw", List.of(), 10, () -> { use(false); view(CameraType.FIRST_PERSON); });
        sink.add("gear-shield", held(SHIELD, "minecraft:shield[endoverhaul:enhancements=[\"rebound\"]," + BANNER + "]"), 25, null);
        sink.add("gear-shield-3rd", List.of(), 15, () -> view(CameraType.THIRD_PERSON_FRONT));
        sink.add("gear-shield-up-3rd", List.of(), 15, () -> use(true));
        sink.add("gear-shield-up", List.of(), 15, () -> view(CameraType.FIRST_PERSON));
        // Chained Arrows: a cow that runs against its chain, and a phantom wound down to the ground.
        sink.add("gear-stake-go", List.of("clear @s", END + "summon minecraft:cow " + (x - 2.5) + " " + (y + 1) + " " + (z + 6.5) + " {Tags:[\"gear\"],NoAI:1b,PersistenceRequired:1b,Rotation:[60f,0f]}",
                END + "summon minecraft:phantom " + (x + 4.5) + " " + (y + 11) + " " + (z + 12.5) + " {Tags:[\"gear\"],NoAI:1b,PersistenceRequired:1b}"), 10, () -> use(false));
        sink.add("gear-stake-a", List.of(), 4, () -> stake(end));
        sink.add("gear-stake-b", List.of(), 12, null);
        sink.add("gear-stake-c", List.of(), 40, () -> server.execute(() -> gear(end).forEach(m -> { if (m.getY() < 113) m.move(net.minecraft.world.entity.MoverType.SELF, new net.minecraft.world.phys.Vec3(-1.7, 0, 0.4)); })));
        sink.add("gear-hang-go", List.of(kill, END + "tp @s " + (x + 11.5) + " " + (y + 1) + " " + (z + 6.5) + " -90 25",
                END + "summon minecraft:phantom " + (x + 19.5) + " " + (y + 2) + " " + (z + 7.5) + " {Tags:[\"gear\"],PersistenceRequired:1b}"), 10, null);
        sink.add("gear-hang", List.of(), 12, () -> stake(end));
        // The Chained crossbow, fired with the real key.
        sink.add("gear-reel-go", with(held(LOADED, null), "tick rate 5", kill, END + "tp @s " + (x + 0.5) + " " + (y + 1) + " " + (z + 0.5) + " 0 0",
                END + "summon minecraft:cow " + (x + 0.5) + " " + (y + 1) + " " + (z + 16.5) + " {Tags:[\"gear\"],PersistenceRequired:1b,Health:60f,attributes:[{id:\"minecraft:generic.max_health\",base:60}],Rotation:[90f,0f]}"), 25, null);
        sink.add("gear-reel-shot", List.of(), 2, () -> use(true));
        for (int i = 0; i < 6; i++) sink.add("gear-reel-" + i, List.of(), 4, () -> use(false));
        sink.add("gear-reel3-go", with(held(LOADED, null), kill, END + "summon minecraft:cow " + (x + 0.5) + " " + (y + 1) + " " + (z + 16.5)
                + " {Tags:[\"gear\"],PersistenceRequired:1b,Health:60f,attributes:[{id:\"minecraft:generic.max_health\",base:60}],Rotation:[90f,0f]}"), 25, () -> view(CameraType.THIRD_PERSON_BACK));
        sink.add("gear-reel3-shot", List.of(), 2, () -> use(true));
        for (int i = 0; i < 3; i++) sink.add("gear-reel3-" + i, List.of(), 5, () -> use(false));
        // Rebound: the shield goes up as the arrow comes in.
        sink.add("gear-rebound-go", with(held(SHIELD, null), kill, END + "summon minecraft:zombie " + (x + 0.5) + " " + (y + 1) + " " + (z + 12.5)
                + " {Tags:[\"gear\"],NoAI:1b,PersistenceRequired:1b,Rotation:[180f,0f]}"), 25, () -> view(CameraType.FIRST_PERSON));
        sink.add("gear-rebound-in", List.of(), 3, () -> {
            use(true);
            server.execute(() -> {
                var arrow = new net.minecraft.world.entity.projectile.Arrow(net.minecraft.world.entity.EntityType.ARROW, end);
                arrow.setPos(x + 0.5, y + 2.4, z + 10.5);
                gear(end).forEach(arrow::setOwner);
                arrow.shoot(0, 0.02, -1, 1.6F, 0);
                end.addFreshEntity(arrow);
            });
        });
        for (int i = 0; i < 9; i++) sink.add("gear-rebound-" + i, List.of(), 1, null);
        sink.add("gear-done", List.of("tick rate 20", kill, "clear @s", "effect clear @s", "gamemode spectator @s"), 5, () -> { use(false); view(CameraType.FIRST_PERSON); });
    }

    private static List<? extends Mob> gear(ServerLevel end) {
        return end.getEntities(EntityTypeTest.forClass(Mob.class), m -> m.getTags().contains("gear"));
    }

    private static void stake(ServerLevel end) {
        end.getServer().execute(() -> gear(end).forEach(m -> GearChain.stake(end, (LivingEntity) m)));
    }

    private static List<String> held(String main, String off) {
        return List.of("item replace entity @s weapon.mainhand with " + main, "item replace entity @s weapon.offhand with " + (off == null ? "minecraft:air" : off));
    }

    private static List<String> with(List<String> a, String... more) {
        List<String> all = new ArrayList<>(a);
        all.addAll(List.of(more));
        return all;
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
