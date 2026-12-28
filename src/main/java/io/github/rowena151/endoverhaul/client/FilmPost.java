package io.github.rowena151.endoverhaul.client;

import static io.github.rowena151.endoverhaul.client.FilmTour.X;
import static io.github.rowena151.endoverhaul.client.FilmTour.Y;
import static io.github.rowena151.endoverhaul.client.FilmTour.Z;

import io.github.rowena151.endoverhaul.domain.Grounding;
import io.github.rowena151.endoverhaul.registry.ModDomain;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.phys.Vec3;

/**
 * Dev-only films of a Chain Post ({@code scripts/film.sh post-walk post-glide}): somebody walks up to it and stands there,
 * somebody glides over and is pulled down. The world is made ten hours old first: motion that leans on the world's age goes
 * wrong only then.
 */
final class FilmPost {
    private FilmPost() {}

    private static final long OLD = 10 * 72_000L;
    private static final BlockPos POST = new BlockPos(X, Y, Z);

    static void stops(ServerLevel end, List<String> onlys, VisualPassTour.Sink sink) {
        if (onlys.stream().anyMatch(o -> "film-post-walk-".startsWith(o))) walk(end, sink);
        if (onlys.stream().anyMatch(o -> "film-post-glide-".startsWith(o))) glide(end, sink);
    }

    private static void set(ServerLevel end, VisualPassTour.Sink sink, String n, Vec3 camera, String player) {
        sink.add(n + "set", List.of("tick rate 20", "gamemode spectator @s", FilmTour.END + "tp @s " + (X + 0.5) + " " + (Y + 1) + " " + (Z - 5) + " 0 8"), 40, () -> {
            FilmTour.cut();
            for (BlockPos p : BlockPos.betweenClosed(X - 14, Y - 2, Z - 12, X + 14, Y + 12, Z + 14))
                end.setBlock(p, p.getY() < Y ? Blocks.END_STONE.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
            end.setBlock(POST, ModDomain.CHAIN_POST.get().defaultBlockState(), 3);
            ((ServerLevelData) end.getServer().overworld().getLevelData()).setGameTime(OLD);
        });
        sink.add(n + "camera", List.of(FilmTour.END + "summon minecraft:text_display " + camera.x + " " + camera.y + " " + camera.z + " {Tags:[\"postcam\"],teleport_duration:0}"), 20, () -> {});
        sink.add(n + "in", List.of("gamemode survival @s", "effect give @s minecraft:resistance 60 4 true", player), 30, () -> client(() -> {
            Minecraft mc = Minecraft.getInstance();
            for (var e : mc.level.entitiesForRendering()) if (e instanceof Display.TextDisplay) mc.setCameraEntity(e);
        }));
    }

    private static void end(VisualPassTour.Sink sink, String n) {
        FilmHerds.end(n, sink);
        sink.add(n + "letgo", List.of("clear @s", "gamemode spectator @s", FilmTour.END + "kill @e[type=minecraft:text_display]"), 2,
                () -> client(() -> Minecraft.getInstance().setCameraEntity(Minecraft.getInstance().player)));
    }

    private static void walk(ServerLevel end, VisualPassTour.Sink sink) {
        String n = "film-post-walk-";
        set(end, sink, n, new Vec3(X + 1.6, Y + 2.1, Z - 3.8), FilmTour.END + "tp @s " + (X + 12.5) + " " + Y + " " + (Z + 0.9) + " 90 10");
        sink.add(n + "roll", List.of("tick rate 10"), 40, () -> {
            FilmTour.fixed = new Vec3(X + 0.9, Y + 0.9, Z + 0.5);
            FilmTour.roll("post-walk");
        });
        for (int i = 0; i < 52; i++) sink.add(n + i, List.of(), 1, () -> client(() -> {
            var p = Minecraft.getInstance().player; // the camera isn't theirs, so no key moves them
            if (p.getX() > X + 2.4) p.setDeltaMovement(-0.215, p.getDeltaMovement().y, 0);
        }));
        sink.add(n + "stand", List.of(), 50, () -> {});
        for (int i = 0; i < 40; i++) sink.add(n + "off" + i, List.of(), 1, () -> client(() -> Minecraft.getInstance().player.setDeltaMovement(0.215, 0, 0)));
        end(sink, n);
    }

    private static void glide(ServerLevel end, VisualPassTour.Sink sink) {
        String n = "film-post-glide-";
        set(end, sink, n, new Vec3(X + 2.5, Y + 2.3, Z - 7.5), FilmTour.END + "tp @s " + (X + 13) + " " + (Y + 6) + " " + (Z + 2) + " 90 5");
        double[] at = new double[2]; // how far along, how far down
        sink.add(n + "roll", List.of("tick rate 10", "item replace entity @s armor.chest with minecraft:elytra"), 20, () -> {
            FilmTour.fixed = new Vec3(X + 0.8, Y + 2.4, Z + 0.5);
            at[0] = at[1] = 0;
            FilmTour.roll("post-glide");
        });
        for (int i = 0; i < 90; i++) {
            int tick = i;
            sink.add(n + i, List.of(), 1, () -> {
                ServerPlayer p = end.players().getFirst();
                if (tick == 26) Grounding.fireFrom(end, POST, p);
                boolean caught = Grounding.isFolded(p);
                if (caught) at[1] = Math.min(6, at[1] + 0.45);
                else if (at[1] == 0) at[0] += 0.28;
                if (at[1] < 6) p.teleportTo(end, X + 13 - at[0], Y + 6 - at[1], Z + 2, 90, 5);
                if (!caught && at[1] == 0) p.startFallFlying();
            });
        }
        end(sink, n);
    }

    private static void client(Runnable r) {
        Minecraft.getInstance().execute(r);
    }
}
