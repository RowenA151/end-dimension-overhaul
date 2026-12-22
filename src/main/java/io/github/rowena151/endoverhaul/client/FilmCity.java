package io.github.rowena151.endoverhaul.client;

import static io.github.rowena151.endoverhaul.client.FilmTour.X;
import static io.github.rowena151.endoverhaul.client.FilmTour.Y;
import static io.github.rowena151.endoverhaul.client.FilmTour.Z;

import io.github.rowena151.endoverhaul.stilled.Stilled;
import io.github.rowena151.endoverhaul.stilled.StilledEvents;
import io.github.rowena151.endoverhaul.wick.Wick;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.Blocks;

/** Dev-only films ({@link FilmTour}) of what the End Cities' people do besides walk and fight. */
final class FilmCity {
    private FilmCity() {}

    static void stops(ServerLevel end, List<String> onlys, VisualPassTour.Sink sink) {
        if (onlys.contains("film-stilled-work-")) stilledWork(end, sink);
        if (onlys.contains("film-wick-walk-")) wickWalk(end, sink);
    }

    /** One of the Stilled in a city room (scripts/film.sh stilled-work): it carries a block to the wall and sets it, then its irons fall. */
    private static void stilledWork(ServerLevel end, VisualPassTour.Sink sink) {
        String n = "film-stilled-work";
        var s = new Stilled[1];
        sink.add(n + "-set", List.of("tick rate 20", FilmTour.END + "tp @s " + (X + 0.5) + " " + Y + " " + (Z - 4.5) + " 0 6"), 60, () -> {
            FilmTour.cut();
            FilmTour.strike(end);
            FilmTour.build(end, FilmTour.Set.FLOOR);
            for (BlockPos p : BlockPos.betweenClosed(X - 5, Y - 1, Z - 5, X + 5, Y + 4, Z + 5)) {
                boolean wall = Math.abs(p.getX() - X) == 5 || p.getZ() == Z + 5;
                if (p.getY() < Y || p.getY() == Y + 4) end.setBlock(p, Blocks.PURPUR_BLOCK.defaultBlockState(), 2);
                else if (wall) end.setBlock(p, (p.getY() == Y + 1 && p.getX() == X + 2 ? Blocks.AIR : Blocks.END_STONE_BRICKS).defaultBlockState(), 2);
            }
            for (int x : new int[] {-4, 4}) end.setBlock(new BlockPos(X + x, Y + 2, Z + 4), Blocks.END_ROD.defaultBlockState(), 2);
        });
        sink.add(n + "-roll", List.of("tick rate 10"), 10, () -> {
            s[0] = (Stilled) FilmTour.bring(end, "endoverhaul:stilled", ",Domain:1L", X - 1.5, Z + 1.5, 200);
            FilmTour.follow(s[0]);
            s[0].setHome(s[0].blockPosition());
            StilledEvents.remember(end, new BlockPos(X + 2, Y + 1, Z + 5), Blocks.PURPUR_BLOCK.defaultBlockState());
            s[0].hurryUp();
        });
        sink.add(n + "-work", List.of(), 260, () -> FilmTour.roll("stilled-work"));
        sink.add(n + "-freed", List.of(), 150, () -> s[0].release(end));
        sink.add(n + "-free", List.of(), 80, () -> FilmTour.go(-2, 0.5, 0.6));
        sink.add(n + "-cut", List.of("tick rate 20"), 5, FilmTour::cut);
    }

    /** A Wick from its friend's own eyes (scripts/film.sh wick-walk): the cage opened, a walk behind its lamp, the edge, and sat down to wait. */
    private static void wickWalk(ServerLevel end, VisualPassTour.Sink sink) {
        String n = "film-wick-walk";
        var w = new Wick[1];
        sink.add(n + "-set", List.of("tick rate 20", "gamemode creative @s", "clear @s", FilmTour.END + "tp @s " + (X + 0.5) + " " + Y + " " + (Z - 13.5) + " 0 6"), 60, () -> {
            FilmTour.cut();
            FilmTour.strike(end);
            FilmTour.build(end, FilmTour.Set.FLOOR);
        });
        sink.add(n + "-roll", List.of("tick rate 10"), 10, () -> {
            w[0] = (Wick) FilmTour.bring(end, "endoverhaul:wick", "", X + 0.5, Z - 10.0, 180);
            FilmTour.follow(w[0]);
            FilmTour.ease = 0.5; // the camera walks too
        });
        sink.add(n + "-caged", List.of(), 90, () -> FilmTour.roll("wick-walk"));
        sink.add(n + "-opened", List.of(), 120, () -> end.getServer().getPlayerList().getPlayers().get(0).interactOn(w[0], InteractionHand.MAIN_HAND));
        for (int i = 0; i < 46; i++) sink.add(n + "-step" + i, List.of(), 3, () -> {
            var p = end.getServer().getPlayerList().getPlayers().get(0);
            if (p.getZ() > Z + 9) return;
            p.setDeltaMovement(0, 0, 0.27);
            p.hurtMarked = true;
        });
        sink.add(n + "-edge", List.of(), 130, () -> {});
        sink.add(n + "-back", List.of(FilmTour.END + "tp @s " + (X + 2.5) + " " + Y + " " + (Z + 4.5)), 40, () -> {});
        sink.add(n + "-sit", List.of(), 120, () -> end.getServer().getPlayerList().getPlayers().get(0).interactOn(w[0], InteractionHand.MAIN_HAND));
        sink.add(n + "-cut", List.of("tick rate 20", "gamemode spectator @s"), 5, () -> {
            FilmTour.ease = 0.08;
            FilmTour.cut();
        });
    }
}
