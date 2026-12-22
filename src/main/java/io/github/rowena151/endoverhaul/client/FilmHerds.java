package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.alive.Minds;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Films of creatures among their own kind (alive/), on {@link FilmTour}'s set: {@code scripts/film.sh herd-scutter ...}. A herd
 * goes about, greets, plays, hears a noise, holds still under a dragon, sleeps, wakes and bolts. {@code pov-vaulter} and
 * {@code pov-moth} film what comes to the player instead.
 */
final class FilmHerds {
    private FilmHerds() {}

    private record Herd(String name, String type, int size, double dist, double eye) {}

    private static final List<Herd> HERDS = List.of(
            new Herd("scutter", "endoverhaul:scutter", 5, 6, 1.9),
            new Herd("shardmole", "endoverhaul:shardmole", 4, 6, 1.9),
            new Herd("vaulter", "endoverhaul:vaulter", 4, 9, 2.4),
            new Herd("brewer", "endoverhaul:end_brewer", 3, 7, 1.9),
            new Herd("crawler", "endoverhaul:chorus_crawler", 4, 6, 1.9),
            new Herd("grazer", "endoverhaul:breath_grazer", 3, 10, 2.4),
            new Herd("puffwisp", "endoverhaul:puffwisp", 3, 8, 1.9));

    private static final List<PathfinderMob> cast = new ArrayList<>();

    static void stops(ServerLevel end, List<String> onlys, VisualPassTour.Sink sink) {
        for (Herd h : HERDS) if (wanted(onlys, "film-herd-" + h.name() + "-")) herd(end, h, sink);
        if (wanted(onlys, "film-pov-vaulter-")) pov(end, "vaulter", "endoverhaul:vaulter", 2, null, sink);
        if (wanted(onlys, "film-pov-moth-")) pov(end, "moth", "endoverhaul:chorus_moth", 4, "minecraft:lantern", sink);
    }

    private static boolean wanted(List<String> onlys, String name) {
        return onlys.stream().anyMatch(name::startsWith);
    }

    private static void herd(ServerLevel end, Herd h, VisualPassTour.Sink sink) {
        String n = "film-herd-" + h.name() + "-";
        int x = FilmTour.X, y = FilmTour.Y, z = FilmTour.Z;
        sink.add(n + "set", List.of("tick rate 20", "gamemode spectator @s", FilmTour.END + "tp @s " + (x + 0.5) + " " + (y + h.eye() - 1.62) + " " + (z + 0.5 - h.dist()) + " 0 8"), 30,
                () -> stage(end, 6));
        sink.add(n + "roll", List.of("tick rate 10"), 10, () -> {
            FilmTour.fixed = new Vec3(x + 0.5, y + 0.8, z + 2.0);
            cast.clear();
            for (int i = 0; i < h.size(); i++) {
                boolean young = i == h.size() - 1;
                cast.add((PathfinderMob) FilmTour.bring(end, h.type(), young ? ",Age:-24000" : "", x + 0.5 + (i - h.size() / 2.0) * 1.8, z + 1.0 + i % 2 * 2.5, i * 70));
            }
        });
        sink.add(n + "about", List.of(), 100, () -> FilmTour.roll("herd-" + h.name()));
        sink.add(n + "greet", List.of(), 140, () -> say("greet [" + Minds.of(cast.get(0)).about() + "] [" + Minds.of(cast.get(1)).about() + "]", Minds.of(cast.get(0)).meet(cast.get(1))));
        sink.add(n + "play", List.of(), 160, () -> say("play [" + Minds.of(cast.getLast()).about() + "] [" + Minds.of(cast.get(Math.min(2, cast.size() - 1))).about() + "]", cast.size() > 2 && Minds.of(cast.getLast()).romp(cast.get(2))));
        sink.add(n + "noise", List.of(), 100, () -> {
            end.playSound(null, x, y + 1, z + 7, net.minecraft.sounds.SoundEvents.STONE_BREAK, net.minecraft.sounds.SoundSource.BLOCKS, 1, 1);
            say("noise", Minds.hear(end, new Vec3(x - 7, y + 1, z + 3), 16) > 0);
        });
        sink.add(n + "sleep", List.of(), 260, () -> cast.forEach(m -> Minds.of(m).settle()));
        sink.add(n + "dragon", List.of(), 160, () -> {
            Entity d = EntityType.ENDER_DRAGON.create(end);
            d.moveTo(x + 0.5, y + 22, z + 4, 90, 0);
            ((net.minecraft.world.entity.Mob) d).setNoAi(true);
            end.addFreshEntity(d);
        });
        sink.add(n + "gone", List.of(), 80, () -> FilmTour.strikeDragons(end));
        sink.add(n + "bolt", List.of(), 90, () -> cast.get(1).hurt(end.damageSources().explosion(null, null), 0.5F));
        sink.add(n + "alarm", List.of(), 90, () -> Minds.of(cast.get(1)).spread(new Vec3(x + 0.5, y, z - 1)));
        sink.add(n + "cut", List.of("tick rate 20"), 5, () -> {
            FilmTour.fixed = null;
            FilmTour.cut();
        });
    }

    /** From a player's own eyes, standing still (with {@code held} in hand), while creatures come over. */
    private static void pov(ServerLevel end, String name, String type, int count, String held, VisualPassTour.Sink sink) {
        String n = "film-pov-" + name + "-";
        int x = FilmTour.X, y = FilmTour.Y, z = FilmTour.Z;
        sink.add(n + "set", List.of("tick rate 20", "gamemode creative @s", held == null ? "clear @s" : "item replace entity @s weapon.mainhand with " + held,
                FilmTour.END + "tp @s " + (x + 0.5) + " " + y + " " + (z - 0.5) + " 0 8"), 30, () -> stage(end, 9));
        sink.add(n + "roll", List.of("tick rate 10"), 10, () -> {
            FilmTour.fixed = new Vec3(x + 0.5, y + 1.0, z + 4.0);
            cast.clear();
            for (int i = 0; i < count; i++) cast.add((PathfinderMob) FilmTour.bring(end, type, "", x - 3 + i * 2, z + 7, 180));
        });
        sink.add(n + "come", List.of(), 560, () -> FilmTour.roll("pov-" + name));
        sink.add(n + "cut", List.of("tick rate 20", "gamemode spectator @s"), 5, () -> {
            FilmTour.fixed = null;
            FilmTour.cut();
        });
    }

    private static void say(String what, boolean worked) {
        EndOverhaul.LOGGER.info("FILM {}: {}", what, worked ? "began" : "DID NOT BEGIN");
    }

    /** The bare floor inside unseen walls {@code r} blocks out. */
    private static void stage(ServerLevel end, int r) {
        FilmTour.cut();
        FilmTour.strike(end);
        FilmTour.build(end, FilmTour.Set.FLOOR);
        int x = FilmTour.X, y = FilmTour.Y, z = FilmTour.Z + 2;
        for (BlockPos p : BlockPos.betweenClosed(x - r, y, z - r, x + r, y + 10, z + r))
            if (p.getX() == x - r || p.getX() == x + r || p.getZ() == z - r || p.getZ() == z + r) end.setBlock(p, Blocks.BARRIER.defaultBlockState(), 2);
    }
}
