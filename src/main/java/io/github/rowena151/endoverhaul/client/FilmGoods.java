package io.github.rowena151.endoverhaul.client;

import static io.github.rowena151.endoverhaul.client.FilmTour.X;
import static io.github.rowena151.endoverhaul.client.FilmTour.Y;
import static io.github.rowena151.endoverhaul.client.FilmTour.Z;

import io.github.rowena151.endoverhaul.crawler.ChorusHiveBlockEntity;
import io.github.rowena151.endoverhaul.prey.DustCakeBlock;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Dev-only films of what the common goods do ({@code scripts/film.sh goods-<scene>}): lift, scutter, hive, cake; {@code scripts/tour.sh film-go,goods-lineup} photographs them all. */
final class FilmGoods {
    private FilmGoods() {}

    private static final List<List<String>> LINEUP = List.of(
            List.of("vaulter_husk", "void_tendrils", "moth_dust", "dust_cake"),
            List.of("shellmeat", "skyfin", "knucklebone_claw", "cooked_shellmeat", "cooked_skyfin", "cooked_knucklebone_claw"),
            List.of("shellmeat_skewer", "claw_boil", "skyfin_roll", "voidfish_soup", "smoked_fillet"));

    static void stops(ServerLevel end, List<String> onlys, VisualPassTour.Sink sink) {
        if (wanted(onlys, "lift")) lift(end, sink);
        if (wanted(onlys, "scutter")) scutter(end, sink);
        if (wanted(onlys, "hive")) hive(end, sink);
        if (wanted(onlys, "cake")) cake(end, sink);
        if (onlys.stream().anyMatch(o -> "goods-lineup".startsWith(o))) lineup(sink);
    }

    private static boolean wanted(List<String> onlys, String scene) {
        return onlys.stream().anyMatch(o -> ("film-goods-" + scene + "-").startsWith(o));
    }

    /** Clears the stage, lays its floor and stands the camera; {@code dress} builds on it. */
    private static void set(ServerLevel end, VisualPassTour.Sink sink, String n, double dist, double eye, Runnable dress) {
        sink.add(n + "set", List.of("tick rate 20", "difficulty normal", FilmTour.END + "tp @s " + (X + 0.5) + " " + (Y + eye - 1.62) + " " + (Z + 2.5 - dist) + " 0 8"), 40, () -> {
            FilmTour.cut();
            FilmTour.strike(end);
            for (BlockPos p : BlockPos.betweenClosed(X - 16, Y - 8, Z - 20, X + 16, Y + 14, Z + 14)) {
                boolean land = p.getY() < Y && p.getY() >= Y - 2 && Math.abs(p.getX() - X) <= 9 && p.getZ() >= Z - 4 && p.getZ() <= Z + 11;
                end.setBlock(p, land ? Blocks.END_STONE.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
            }
            dress.run();
        });
    }

    private static void roll(VisualPassTour.Sink sink, String n, String film, double look, int ticks, Runnable first) {
        sink.add(n + "roll", List.of("tick rate 10"), ticks * 2, () -> {
            FilmTour.fixed = new Vec3(X + 0.5, Y + look, Z + 2.5);
            FilmTour.roll(film);
            first.run();
        });
    }

    private static Block of(String id) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("endoverhaul", id));
    }

    private static void toss(ServerLevel end, String item, int count) {
        ItemEntity e = new ItemEntity(end, X - 1.6, Y + 1.2, Z + 0.8, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(item)), count), 0.115, 0.12, 0.09);
        e.setPickUpDelay(400);
        end.addFreshEntity(e);
    }

    /** Things thrown into a strand of tendrils climb into the chest above; a redstone block lets one go, and it climbs again. */
    private static void lift(ServerLevel end, VisualPassTour.Sink sink) {
        String n = "film-goods-lift-";
        BlockPos chest = new BlockPos(X, Y + 4, Z + 2), signal = new BlockPos(X + 1, Y + 1, Z + 2);
        set(end, sink, n, 7.5, 2.6, () -> {
            for (BlockPos p : BlockPos.betweenClosed(X - 2, Y, Z + 4, X + 2, Y + 4, Z + 4)) end.setBlock(p, of("chorus_planks").defaultBlockState(), 2);
            for (BlockPos p : BlockPos.betweenClosed(X - 2, Y + 4, Z + 3, X + 2, Y + 4, Z + 3)) end.setBlock(p, of("chorus_planks").defaultBlockState(), 2);
            end.setBlock(chest, Blocks.CHEST.defaultBlockState(), 3);
            for (int i = 1; i <= 4; i++) end.setBlock(chest.below(i), of("void_tendril").defaultBlockState(), 3);
        });
        roll(sink, n, "goods-lift", 2.2, 30, () -> toss(end, "minecraft:ender_pearl", 3));
        for (String item : List.of("minecraft:chorus_fruit", "endoverhaul:vaulter_husk", "minecraft:diamond"))
            sink.add(n + item.substring(item.indexOf(':') + 1), List.of(), 60, () -> toss(end, item, 1));
        sink.add(n + "last", List.of(), 36, () -> toss(end, "minecraft:golden_apple", 1));
        sink.add(n + "signal", List.of(), 100, () -> end.setBlock(signal, Blocks.REDSTONE_BLOCK.defaultBlockState(), 3));
        sink.add(n + "again", List.of(), 140, () -> end.setBlock(signal, Blocks.AIR.defaultBlockState(), 3));
        FilmHerds.end(n, sink);
    }

    /** A Scutter eats a husk out of the hand, then digs a find up. */
    private static void scutter(ServerLevel end, VisualPassTour.Sink sink) {
        String n = "film-goods-scutter-";
        Mob[] m = new Mob[2];
        set(end, sink, n, 5.5, 1.5, () -> {
            m[0] = FilmTour.bring(end, "endoverhaul:scutter", "", X - 2.5, Z + 2.5, 150);
            m[1] = FilmTour.bring(end, "endoverhaul:scutter", "", X - 4, Z + 5, 120);
        });
        guest(end, sink, n, 5.5, 1.5, X + 2.0, Z + 2.8, 90);
        roll(sink, n, "goods-scutter", 0.8, 110, () -> {});
        sink.add(n + "feed", List.of(), 120, () -> {
            ServerPlayer p = player(end);
            (m[0].distanceToSqr(p) <= m[1].distanceToSqr(p) ? m[0] : m[1]).interact(p, InteractionHand.MAIN_HAND);
            p.swing(InteractionHand.MAIN_HAND, true);
        });
        // The husks away, so that it stops begging and goes digging.
        sink.add(n + "dig", List.of("clear @s"), 500, () -> {});
        letGo(end, sink, n);
        FilmHerds.end(n, sink);
    }

    /** A husk fed to a hive: a Crawler comes out, eats it by the hive and weaves the nearest chorus at once. */
    private static void hive(ServerLevel end, VisualPassTour.Sink sink) {
        String n = "film-goods-hive-";
        BlockPos hive = new BlockPos(X - 2, Y, Z + 2), plant = new BlockPos(X + 2, Y, Z + 3);
        set(end, sink, n, 6.5, 2.0, () -> {
            end.setBlock(hive, of("chorus_hive").defaultBlockState(), 3);
            for (int i = 0; i < 2; i++) {
                BlockPos at = plant.offset(i * 2, 0, i);
                BlockState stalk = Blocks.CHORUS_PLANT.defaultBlockState().setValue(BlockStateProperties.DOWN, true).setValue(BlockStateProperties.UP, true);
                end.setBlock(at, stalk, 2);
                end.setBlock(at.above(), stalk, 2);
                end.setBlock(at.above(2), Blocks.CHORUS_FLOWER.defaultBlockState().setValue(BlockStateProperties.AGE_5, 5), 2);
            }
            ((ChorusHiveBlockEntity) end.getBlockEntity(hive)).storeNew(0);
        });
        guest(end, sink, n, 6.5, 2.0, X - 3.3, Z + 2.0, -80);
        roll(sink, n, "goods-hive", 0.9, 40, () -> {});
        sink.add(n + "feed", List.of(), 340, () -> {
            ServerPlayer p = player(end);
            p.gameMode.useItemOn(p, end, p.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(hive.getCenter(), Direction.NORTH, hive, false));
            p.swing(InteractionHand.MAIN_HAND, true);
        });
        letGo(end, sink, n);
        FilmHerds.end(n, sink);
    }

    /** A Dust Cake over a small field: a layer at a time comes down on the wheat (a layer every 2 s here, every 30 s in play). */
    private static void cake(ServerLevel end, VisualPassTour.Sink sink) {
        String n = "film-goods-cake-";
        BlockPos cake = new BlockPos(X, Y + 3, Z + 2);
        set(end, sink, n, 9.0, 2.6, () -> {
            for (int dx = -2; dx <= 2; dx++) for (int dz = 0; dz <= 4; dz++) {
                BlockPos soil = new BlockPos(X + dx, Y - 1, Z + dz);
                boolean water = dx == 0 && dz == 2;
                end.setBlock(soil, water ? Blocks.WATER.defaultBlockState() : Blocks.FARMLAND.defaultBlockState().setValue(BlockStateProperties.MOISTURE, 7), 2);
                if (dx == -2 || dx == 2) end.setBlock(soil.above(7), Blocks.LIGHT.defaultBlockState(), 2);
            }
            for (int dx = -3; dx <= 3; dx += 6) for (int y = 0; y < 4; y++) end.setBlock(new BlockPos(X + dx, Y + y, Z + 2), Blocks.CHAIN.defaultBlockState(), 2);
            for (int dx = -3; dx <= 3; dx++) end.setBlock(new BlockPos(X + dx, Y + 4, Z + 2), of("chorus_planks").defaultBlockState(), 2);
            end.setBlock(cake, of("dust_cake").defaultBlockState().setValue(DustCakeBlock.LAYERS, 8), 2);
        });
        // Wheat pops off in the dark: the light has to be there first.
        sink.add(n + "sow", List.of(), 20, () -> {
            for (int dx = -2; dx <= 2; dx++) for (int dz = 0; dz <= 4; dz++) if (dx != 0 || dz != 2) end.setBlock(new BlockPos(X + dx, Y, Z + dz), Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, 0), 2);
        });
        roll(sink, n, "goods-cake", 1.9, 30, () -> {});
        for (int i = 0; i < 7; i++) sink.add(n + "layer" + i, List.of(), 80, () -> {
            BlockState s = end.getBlockState(cake);
            if (s.getBlock() instanceof DustCakeBlock b) b.sift(s, end, cake, end.random);
        });
        FilmHerds.end(n, sink);
    }

    private static ServerPlayer player(ServerLevel end) {
        return end.players().getFirst();
    }

    /** The player steps into the picture with husks in hand; an unseen marker holds the camera where they stood. */
    private static void guest(ServerLevel end, VisualPassTour.Sink sink, String n, double dist, double eye, double x, double z, float yaw) {
        sink.add(n + "marker", List.of(FilmTour.END + "summon minecraft:text_display " + (X + 0.5) + " " + (Y + eye) + " " + (Z + 2.5 - dist) + " {Tags:[\"goodscam\"],teleport_duration:0}"), 20, () -> {});
        sink.add(n + "guest", List.of("gamemode creative @s", "item replace entity @s weapon.mainhand with endoverhaul:vaulter_husk 8",
                FilmTour.END + "tp @s " + x + " " + Y + " " + z + " " + yaw + " 25"), 30, () -> Minecraft.getInstance().execute(() -> {
                    Minecraft mc = Minecraft.getInstance();
                    for (var e : mc.level.entitiesForRendering()) if (e instanceof net.minecraft.world.entity.Display.TextDisplay) mc.setCameraEntity(e);
                }));
    }

    private static void letGo(ServerLevel end, VisualPassTour.Sink sink, String n) {
        sink.add(n + "letgo", List.of("clear @s", "gamemode spectator @s", FilmTour.END + "kill @e[type=minecraft:text_display]"), 2,
                () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().setCameraEntity(Minecraft.getInstance().player)));
    }

    /** Every good in three rows with its name under it. */
    private static void lineup(VisualPassTour.Sink sink) {
        List<String> build = new ArrayList<>(List.of("tick rate 20", FilmTour.END + "kill @e[type=!minecraft:player,x=" + X + ",y=" + Y + ",z=" + Z + ",distance=..60]",
                FilmTour.END + "fill " + (X - 9) + " " + Y + " " + (Z - 12) + " " + (X + 9) + " " + (Y + 9) + " " + (Z + 6) + " minecraft:air",
                FilmTour.END + "fill " + (X - 9) + " " + (Y - 1) + " " + (Z + 3) + " " + (X + 9) + " " + (Y + 9) + " " + (Z + 3) + " endoverhaul:void_slate_bricks"));
        String lit = "brightness:{sky:15,block:15},Rotation:[180f,0f]";
        for (int r = 0; r < LINEUP.size(); r++) {
            List<String> row = LINEUP.get(r);
            for (int i = 0; i < row.size(); i++) {
                String id = "endoverhaul:" + row.get(i), at = (X + 0.5 + ((row.size() - 1) / 2.0 - i) * 1.9) + " ";
                double y = Y + 5.6 - r * 2.2;
                build.add(FilmTour.END + "summon minecraft:item_display " + at + y + " " + (Z + 2.4) + " {item:{id:\"" + id + "\",count:1},item_display:\"gui\"," + lit
                        + ",transformation:{left_rotation:[0f,1f,0f,0f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[1.2f,1.2f,1.2f]}}");
                String key = BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)).getDescriptionId();
                build.add(FilmTour.END + "summon minecraft:text_display " + at + (y - 1.02) + " " + (Z + 2.4) + " {text:'{\"translate\":\"" + key + "\"}',background:0," + lit
                        + ",transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[0.85f,0.85f,0.85f]}}");
            }
        }
        sink.add("goods-lineup-build", build, 60, () -> FilmTour.fixed = new Vec3(X + 0.5, Y + 3.2, Z + 2.5));
        sink.add("goods-lineup", List.of(FilmTour.END + "tp @s " + (X + 0.5) + " " + (Y + 1.6) + " " + (Z - 7.5) + " 0 0"), 40, null);
        sink.add("goods-lineup-end", List.of(), 5, () -> FilmTour.fixed = null);
    }
}
