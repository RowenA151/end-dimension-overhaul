package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.under.ChimeCrawler;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * A pack of Chime Crawlers round a Villager that stands still ({@code scripts/film.sh chimes-notice chimes-ring chimes-note
 * chimes-far}): it is noticed, circled and bitten, and the note of one that rings is broken by a blow, by a wall and on open ground.
 */
final class FilmChimes {
    private FilmChimes() {}

    private static final String PREY = ",NoAI:1b,Silent:1b,Health:900f,attributes:[{id:\"minecraft:generic.max_health\",base:900d},{id:\"minecraft:generic.knockback_resistance\",base:1d}]";
    private static final List<ChimeCrawler> PACK = new ArrayList<>();
    private static LivingEntity prey;

    static void add(ServerLevel end, List<String> onlys, VisualPassTour.Sink sink) {
        film(end, onlys, "notice", FilmTour.Set.WALL, 3.6, 8.5, -3.5, sink);
        film(end, onlys, "ring", FilmTour.Set.WALL, 5.2, 9.2, 1.2, sink);
        film(end, onlys, "note", FilmTour.Set.WALL, 4.6, 10.5, 2.0, sink);
        film(end, onlys, "far", FilmTour.Set.FLOOR, 5.2, 9.5, 1.2, sink);
    }

    private static void film(ServerLevel end, List<String> onlys, String name, FilmTour.Set set, double eye, double back, double at, VisualPassTour.Sink sink) {
        String n = "film-chimes-" + name + "-";
        if (onlys.stream().noneMatch(n::startsWith)) return;
        int x = FilmTour.X, y = FilmTour.Y, z = FilmTour.Z;
        boolean notice = name.equals("notice"), rings = name.equals("note") || name.equals("far");
        sink.add(n + "set", List.of("tick rate 20", "gamemode spectator @s", FilmTour.END + "tp @s " + (x + 0.5) + " " + (y + eye) + " " + (z + 1.5 - back) + " 0 20"), 30, () -> {
            FilmTour.cut();
            FilmTour.strike(end);
            FilmTour.build(end, set);
        });
        sink.add(n + "roll", List.of("tick rate 10"), notice ? 25 : 60, () -> {
            FilmTour.fixed = new Vec3(x + 0.5, y + 0.4, z + (notice ? 2.2 : 1.4));
            PACK.clear();
            prey = FilmTour.bring(end, "minecraft:villager", PREY, x + 0.5, z + at, 0);
            double[][] places = notice ? new double[][] {{-3, 2, 60}, {0.6, 4.6, 200}, {3.4, 1.4, 300}, {-1.2, 0.6, 120}} : new double[][] {{-4, 2, -90}, {0.5, 5.6, 180}, {4.4, 2, 90}, {-2.6, -2, -40}};
            for (double[] p : places) PACK.add((ChimeCrawler) FilmTour.bring(end, "endoverhaul:chime_crawler", rings ? ",Health:80f,attributes:[{id:\"minecraft:generic.max_health\",base:80d}]" : "", x + 0.5 + p[0], z + p[1], (float) p[2]));
            for (ChimeCrawler c : PACK) c.setBurstCooldown(rings ? 10_000 : 90);
            FilmTour.roll("chimes-" + name);
            if (!notice) PACK.forEach(c -> c.setTarget(prey));
        });
        if (notice) sink.add(n + "seen", List.of(), 130, () -> PACK.get(0).notice(prey));
        else if (!rings) sink.add(n + "on", List.of(), 260, () -> {});
        else {
            // whoever is nearest rings, and is struck in the middle of it
            sink.add(n + "hum", List.of(), 32, () -> nearest().setBurstCooldown(0));
            sink.add(n + "blow", List.of(), 170, () -> {
                ChimeCrawler c = PACK.stream().filter(ChimeCrawler::isHumming).findFirst().orElse(nearest());
                c.hurt(end.damageSources().mobAttack(prey), 6);
            });
        }
        sink.add(n + "cut", List.of("tick rate 20"), 5, () -> {
            FilmTour.cut();
            FilmTour.strike(end);
        });
    }

    private static ChimeCrawler nearest() {
        return PACK.stream().min(java.util.Comparator.comparingDouble(c -> c.distanceToSqr(prey))).orElseThrow();
    }
}
