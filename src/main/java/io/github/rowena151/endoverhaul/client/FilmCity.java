package io.github.rowena151.endoverhaul.client;

import static io.github.rowena151.endoverhaul.client.FilmTour.X;
import static io.github.rowena151.endoverhaul.client.FilmTour.Y;
import static io.github.rowena151.endoverhaul.client.FilmTour.Z;

import io.github.rowena151.endoverhaul.stilled.Stilled;
import io.github.rowena151.endoverhaul.stilled.StilledEvents;
import io.github.rowena151.endoverhaul.wick.Wick;
import io.github.rowena151.endoverhaul.yoked.Yoked;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.Blocks;

/** Dev-only films ({@link FilmTour}) of what the End Cities' people do besides walk and fight. */
final class FilmCity {
    private FilmCity() {}

    static void stops(ServerLevel end, List<String> onlys, VisualPassTour.Sink sink) {
        if (onlys.contains("film-stilled-work-")) stilledWork(end, sink);
        if (onlys.contains("film-wick-walk-")) wickWalk(end, sink);
        if (onlys.contains("film-stilled-irons-")) stilledIrons(end, sink);
        if (onlys.contains("film-wick-cower-")) wickCower(end, sink);
        if (onlys.contains("film-yoked-freed-")) yokedFreed(end, sink);
        if (onlys.contains("film-yoked-pack-")) yokedPack(end, sink);
        for (String mob : List.of("yoked", "wick", "stilled")) if (onlys.contains("film-" + mob + "-moods-")) moods(end, sink, mob);
        MOMENTS.forEach((mob, clips) -> {
            if (onlys.contains("film-" + mob + "-moments-")) moments(end, sink, mob, clips);
        });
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

    /** What falls off a Stilled (scripts/film.sh stilled-irons): the block out of its hands when it is struck, then its irons, one by one. */
    private static void stilledIrons(ServerLevel end, VisualPassTour.Sink sink) {
        String n = "film-stilled-irons";
        var s = new Stilled[1];
        sink.add(n + "-set", List.of("tick rate 20", FilmTour.END + "tp @s " + (X + 0.5) + " " + Y + " " + (Z - 3.5) + " 0 12"), 60, () -> {
            FilmTour.cut();
            FilmTour.strike(end);
            FilmTour.build(end, FilmTour.Set.FLOOR);
        });
        sink.add(n + "-roll", List.of("tick rate 10"), 10, () -> {
            s[0] = (Stilled) FilmTour.bring(end, "endoverhaul:stilled", "", X + 0.5, Z + 0.5, 200);
            s[0].setHome(s[0].blockPosition());
            s[0].setNoAi(true);
            s[0].setCarrying(true);
            FilmTour.follow(s[0]);
        });
        sink.add(n + "-carry", List.of(), 40, () -> FilmTour.roll("stilled-irons"));
        sink.add(n + "-struck", List.of(), 60, () -> {
            var husk = net.minecraft.world.entity.EntityType.HUSK.create(end);
            husk.moveTo(X + 0.5, Y, Z - 2);
            s[0].hurt(end.damageSources().mobAttack(husk), 3);
            s[0].setTarget(husk);
        });
        sink.add(n + "-freed", List.of(), 180, () -> s[0].release(end));
        sink.add(n + "-cut", List.of("tick rate 20"), 5, FilmTour::cut);
    }

    /** A Wick near a hunter (scripts/film.sh wick-cower): it folds up over its lamp and the light sinks, and comes back once the hunter is gone. */
    private static void wickCower(ServerLevel end, VisualPassTour.Sink sink) {
        String n = "film-wick-cower";
        var w = new Wick[1];
        var hunter = new net.minecraft.world.entity.Mob[1];
        sink.add(n + "-set", List.of("tick rate 20", FilmTour.END + "tp @s " + (X + 0.5) + " " + Y + " " + (Z - 3.5) + " 0 12"), 60, () -> {
            FilmTour.cut();
            FilmTour.strike(end);
            FilmTour.build(end, FilmTour.Set.FLOOR);
        });
        sink.add(n + "-roll", List.of("tick rate 10"), 10, () -> {
            w[0] = (Wick) FilmTour.bring(end, "endoverhaul:wick", "", X + 0.5, Z + 0.5, 200);
            w[0].setOpen();
            FilmTour.follow(w[0]);
        });
        sink.add(n + "-lit", List.of(), 50, () -> FilmTour.roll("wick-cower"));
        sink.add(n + "-hunted", List.of(), 90, () -> {
            var pig = FilmTour.bring(end, "minecraft:pig", "", X + 4.5, Z + 4.5, 0);
            hunter[0] = FilmTour.bring(end, "minecraft:husk", "", X + 3.5, Z + 1.5, 0);
            pig.setNoAi(true);
            hunter[0].setNoAi(true);
            hunter[0].setTarget(pig);
            FilmTour.follow(w[0]);
        });
        sink.add(n + "-safe", List.of(), 70, () -> hunter[0].discard());
        sink.add(n + "-cut", List.of("tick rate 20"), 5, FilmTour::cut);
    }

    private static ServerPlayer me(ServerLevel end) {
        return end.getServer().getPlayerList().getPlayers().get(0);
    }

    /** A Yoked's irons broken (scripts/film.sh yoked-freed): three strokes, the shackles, the muzzle, the purpur off its back; then it is struck, and draws itself in. */
    private static void yokedFreed(ServerLevel end, VisualPassTour.Sink sink) {
        String n = "film-yoked-freed";
        var y = new Yoked[1];
        sink.add(n + "-set", List.of("tick rate 20", "gamemode creative @s", "clear @s", "item replace entity @s weapon.mainhand with iron_pickaxe", FilmTour.END + "tp @s " + (X + 3.5) + " " + Y + " " + (Z - 5.0) + " 0 6"), 60, () -> {
            FilmTour.cut();
            FilmTour.strike(end);
            FilmTour.build(end, FilmTour.Set.FLOOR);
        });
        sink.add(n + "-roll", List.of("tick rate 10"), 10, () -> {
            y[0] = (Yoked) FilmTour.bring(end, "endoverhaul:yoked", "", X + 0.5, Z + 0.5, 215);
            y[0].setHome(y[0].blockPosition());
            FilmTour.follow(y[0]);
        });
        sink.add(n + "-held", List.of(), 70, () -> FilmTour.roll("yoked-freed"));
        for (int i = 0; i < 3; i++) sink.add(n + "-strike" + i, List.of(), i < 2 ? 14 : 150, () -> me(end).interactOn(y[0], InteractionHand.MAIN_HAND));
        sink.add(n + "-struck", List.of(), 110, () -> {
            var husk = net.minecraft.world.entity.EntityType.HUSK.create(end);
            y[0].hurt(end.damageSources().mobAttack(husk), 4);
        });
        sink.add(n + "-cut", List.of("tick rate 20", "gamemode spectator @s"), 5, FilmTour::cut);
    }

    /** A free one at its work (scripts/film.sh yoked-pack): loaded by hand, off at a trot after its friend, and down on its elbows beside a chest it empties itself into. */
    private static void yokedPack(ServerLevel end, VisualPassTour.Sink sink) {
        String n = "film-yoked-pack";
        var y = new Yoked[1];
        sink.add(n + "-set", List.of("tick rate 20", "gamemode creative @s", "clear @s", FilmTour.END + "tp @s " + (X - 4.5) + " " + Y + " " + (Z - 12.5) + " 0 6"), 60, () -> {
            FilmTour.cut();
            FilmTour.strike(end);
            FilmTour.build(end, FilmTour.Set.FLOOR);
            end.setBlock(new BlockPos(X + 2, Y, Z + 8), Blocks.BARREL.defaultBlockState(), 3);
        });
        sink.add(n + "-roll", List.of("tick rate 10"), 10, () -> {
            y[0] = (Yoked) FilmTour.bring(end, "endoverhaul:yoked", "", X + 0.5, Z - 10.0, 150);
            y[0].setOpen();
            me(end).interactOn(y[0], InteractionHand.MAIN_HAND);
            FilmTour.follow(y[0]);
            FilmTour.ease = 0.3;
        });
        sink.add(n + "-stand", List.of(), 40, () -> FilmTour.roll("yoked-pack"));
        for (int i = 0; i < 14; i++) sink.add(n + "-load" + i, List.of(), 8, () -> {
            me(end).setItemInHand(InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(Blocks.END_STONE, 64));
            me(end).interactOn(y[0], InteractionHand.MAIN_HAND);
            me(end).setItemInHand(InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
        });
        for (int i = 0; i < 40; i++) sink.add(n + "-step" + i, List.of(), 3, () -> {
            var p = me(end);
            if (p.getZ() > Z + 11) return;
            p.setDeltaMovement(0, 0, 0.3);
            p.hurtMarked = true;
        });
        sink.add(n + "-there", List.of(), 40, () -> {});
        sink.add(n + "-kneel", List.of(), 190, () -> {
            y[0].moveTo(X + 0.5, Y, Z + 6.5, y[0].getYRot(), 0);
            me(end).interactOn(y[0], InteractionHand.MAIN_HAND);
        });
        sink.add(n + "-up", List.of(), 70, () -> me(end).interactOn(y[0], InteractionHand.MAIN_HAND));
        sink.add(n + "-cut", List.of("tick rate 20", "gamemode spectator @s"), 5, () -> {
            FilmTour.ease = 0.08;
            FilmTour.cut();
        });
    }

    /** What one of them does about you, its dragon and the others (scripts/film.sh yoked-moods wick-moods stilled-moods): first in irons, then free, then told to wait. */
    private static void moods(ServerLevel end, VisualPassTour.Sink sink, String mob) {
        String n = "film-" + mob + "-moods";
        var m = new net.minecraft.world.entity.Mob[1];
        boolean kin = !mob.equals("stilled");
        double back = mob.equals("yoked") ? 7 : 4.5;
        sink.add(n + "-set", List.of("tick rate 20", FilmTour.END + "tp @s " + (X - 1.5) + " " + Y + " " + (Z - back) + " 0 8"), 60, () -> {
            FilmTour.cut();
            FilmTour.strike(end);
            FilmTour.build(end, FilmTour.Set.FLOOR);
        });
        sink.add(n + "-roll", List.of("tick rate 10"), 10, () -> {
            m[0] = FilmTour.bring(end, "endoverhaul:" + mob, "", X + 0.5, Z + 0.5, 180);
            m[0].goalSelector.removeAllGoals(g -> true);
            FilmTour.follow(m[0]);
        });
        sink.add(n + "-held", List.of(), 30, () -> FilmTour.roll(mob + "-moods"));
        for (String mood : List.of("perk", "greet", "cringe")) sink.add(n + "-" + mood, List.of(), 90, () -> mood(m[0], mood));
        sink.add(n + "-free", List.of(), 30, () -> {
            if (m[0] instanceof io.github.rowena151.endoverhaul.city.CityKin k) k.setOpen();
            else ((Stilled) m[0]).setFree();
        });
        for (String mood : List.of("free_perk", "free_greet", "free_look_up")) sink.add(n + "-" + mood, List.of(), 95, () -> mood(m[0], mood));
        if (kin) {
            sink.add(n + "-glad", List.of(), 90, () -> mood(m[0], "glad"));
            sink.add(n + "-hands", List.of("gamemode creative @s"), 5, () -> {});
            sink.add(n + "-wait", List.of(), 50, () -> {
                me(end).setItemInHand(InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
                me(end).interactOn(m[0], InteractionHand.MAIN_HAND);
                me(end).interactOn(m[0], InteractionHand.MAIN_HAND);
            });
            sink.add(n + "-waitglad", List.of("gamemode spectator @s"), 80, () -> mood(m[0], ((io.github.rowena151.endoverhaul.alive.FolkCompany.Folk) m[0]).waiting() + "_glad"));
        }
        sink.add(n + "-cut", List.of("tick rate 20"), 5, FilmTour::cut);
    }

    private static void mood(net.minecraft.world.entity.Mob m, String mood) {
        ((io.github.rowena151.endoverhaul.anim.SafeGeoEntity) m).triggerAnim(io.github.rowena151.endoverhaul.anim.Anims.MOOD, mood);
    }

    /** Those that keep no herd ({@link io.github.rowena151.endoverhaul.alive.Manners}), and the moments each has. */
    private static final java.util.Map<String, List<String>> MOMENTS = java.util.Map.of(
            "custodian", List.of("perk", "look_up", "greet"), "shellward", List.of("stir", "perk", "look_up", "greet"), "threshold_keeper", List.of("perk", "look_up"),
            "hollow", List.of("perk", "look_up", "greet"), "onlooker", List.of("perk", "look_up", "greet"), "peeled", List.of("perk", "look_up"),
            "the_first", List.of("perk", "look_up", "greet"));

    /** Each idle of one of them and then its moments (scripts/film.sh custodian-moments shellward-moments ...). A Shellward first as it sleeps, then awake. */
    private static void moments(ServerLevel end, VisualPassTour.Sink sink, String mob, List<String> clips) {
        String n = "film-" + mob + "-moments";
        var m = new net.minecraft.world.entity.Mob[1];
        boolean box = mob.equals("shellward");
        sink.add(n + "-set", List.of("tick rate 20", FilmTour.END + "tp @s " + (X - 1.0) + " " + Y + " " + (Z - (box ? 2.5 : 6.0)) + " 0 " + (box ? 20 : 0)), 60, () -> {
            FilmTour.cut();
            FilmTour.strike(end);
            FilmTour.build(end, FilmTour.Set.FLOOR);
        });
        sink.add(n + "-roll", List.of("tick rate 10"), 10, () -> {
            m[0] = FilmTour.bring(end, "endoverhaul:" + mob, mob.equals("threshold_keeper") ? ",Phase:1" : "", X + 0.5, Z + 0.5, 180);
            m[0].goalSelector.removeAllGoals(g -> true);
            m[0].targetSelector.removeAllGoals(g -> true);
            m[0].setNoAi(mob.equals("hollow")); // or it drifts off
            FilmTour.follow(m[0]);
        });
        sink.add(n + "-held", List.of(), 30, () -> FilmTour.roll(mob + "-moments"));
        int idles = box ? 3 : mob.equals("custodian") ? 5 : 0;
        for (int i = 1; i <= idles; i++) {
            int k = i;
            sink.add(n + "-idle" + i, List.of(), 175, () -> io.github.rowena151.endoverhaul.anim.Anims.forcedIdle = k);
        }
        sink.add(n + "-main", List.of(), 20, () -> io.github.rowena151.endoverhaul.anim.Anims.forcedIdle = 0);
        for (String clip : clips) {
            if (box && !clip.equals("stir")) sink.add(n + "-wake-" + clip, List.of(), 70, () -> ((io.github.rowena151.endoverhaul.entity.Shellward) m[0]).wake(null));
            sink.add(n + "-" + clip, List.of(), 75, () -> mood(m[0], clip));
        }
        sink.add(n + "-cut", List.of("tick rate 20"), 5, () -> {
            io.github.rowena151.endoverhaul.anim.Anims.forcedIdle = -1;
            FilmTour.cut();
        });
    }
}
