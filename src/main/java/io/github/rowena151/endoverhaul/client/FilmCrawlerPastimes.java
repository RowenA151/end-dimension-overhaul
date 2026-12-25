package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.alive.Encounters;
import io.github.rowena151.endoverhaul.alive.antic.Antics;
import io.github.rowena151.endoverhaul.alive.antic.Pastimes;
import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.crawler.SeamCrawler;
import io.github.rowena151.endoverhaul.gametest.PastimeYard;
import io.github.rowena151.endoverhaul.rasp.Rasp;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.phys.Vec3;

/** {@code scripts/film.sh pair-<spar|tend|tread|antennae|tug|nod>}: two Crawlers, Knuckleboneses or Rasps at one another (alive/CrawlerMeetings, RaspCompany); {@code young-all}, {@code stand-<entity id>}. */
final class FilmCrawlerPastimes {
    private FilmCrawlerPastimes() {}

    private static final int X = FilmTour.X, Y = FilmTour.Y, Z = FilmTour.Z;
    private static PathfinderMob one, two;

    static void stops(ServerLevel end, List<String> onlys, VisualPassTour.Sink sink) {
        pair(end, onlys, sink, "spar", "seam_crawler", 4.2);
        pair(end, onlys, sink, "tend", "chime_crawler", 4.4);
        pair(end, onlys, sink, "tread", "chainbound_crawler", 4.6);
        pair(end, onlys, sink, "antennae", "chorus_crawler", 3);
        pair(end, onlys, sink, "tug", "knucklebone", 3.6);
        pair(end, onlys, sink, "nod", "rasp", 3);
        alone(end, onlys, sink, "young", new String[][] {{"seam_crawler", "", "tail_round", "2.6"}, {"chorus_crawler", ",Age:-24000", "trip", "1.8"}});
        for (String[] a : new String[][] {{"seam_crawler", "8", "4"}, {"chime_crawler", "8", "4"}, {"chainbound_crawler", "8", "4"}, {"chorus_crawler", "6", "2.8"}, {"rasp", "7", "2.6"}, {"knucklebone", "6", "3.2"}}) idles(end, onlys, sink, a[0], Integer.parseInt(a[1]), Double.parseDouble(a[2]));
    }

    /** {@code young-all}: what only the young do. */
    private static void alone(ServerLevel end, List<String> onlys, VisualPassTour.Sink sink, String name, String[][] rows) {
        String n = "film-" + name + "-all-";
        if (onlys.stream().noneMatch(n::startsWith)) return;
        for (int i = 0; i < rows.length; i++) {
            String[] r = rows[i];
            boolean first = i == 0;
            sink.add(n + r[2] + "-set", List.of("tick rate 20", "gamemode spectator @s", FilmTour.END + "tp @s " + (X + 0.5) + " " + Y + " " + (Z + 1.5 - Double.parseDouble(r[3])) + " 0 14"), 30, () -> {
                if (first) stage(end);
                FilmTour.strike(end);
                one = (PathfinderMob) FilmTour.bring(end, "endoverhaul:" + r[0], r[1], X + 0.5, Z + 1.5, 160);
                if (one instanceof SeamCrawler c) c.setHatchling(true);
                FilmTour.fixed = null;
                FilmTour.follow(one);
            });
            sink.add(n + r[2], List.of("tick rate 10"), 190, () -> {
                if (first) FilmTour.roll(name + "-all");
                Pastimes.ask(one, r[2]);
            });
        }
        sink.add(n + "cut", List.of("tick rate 20"), 5, FilmTour::cut);
    }

    /** {@code stand-<entity id>}: its main idle and the newest variations of it, one after the other. */
    private static void idles(ServerLevel end, List<String> onlys, VisualPassTour.Sink sink, String who, int count, double far) {
        String n = "film-stand-" + who + "-";
        if (onlys.stream().noneMatch(n::startsWith)) return;
        sink.add(n + "set", List.of("tick rate 20", "gamemode spectator @s", FilmTour.END + "tp @s " + (X + 0.5) + " " + Y + " " + (Z + 1.5 - far) + " 0 12"), 30, () -> stage(end));
        for (int i = 0; i < 4; i++) {
            int k = i == 0 ? 0 : count - 4 + i;
            boolean first = i == 0;
            sink.add(n + k, List.of("tick rate 10"), first ? 200 : 150, () -> {
                if (first) {
                    one = (PathfinderMob) FilmTour.bring(end, "endoverhaul:" + who, "", X + 0.5, Z + 1.5, 215);
                    one.setNoAi(true);
                    FilmTour.fixed = new Vec3(X + 0.5, Y + 0.4, Z + 1.5);
                    FilmTour.roll("stand-" + who);
                }
                Anims.forcedIdle = k;
            });
        }
        sink.add(n + "cut", List.of("tick rate 20"), 5, () -> {
            Anims.forcedIdle = -1;
            FilmTour.cut();
        });
    }

    private static void stage(ServerLevel end) {
        FilmTour.cut();
        FilmTour.strike(end);
        PastimeYard.lay((p, s) -> end.setBlock(p.offset(X, Y, Z), s, 18));
    }

    private static void pair(ServerLevel end, List<String> onlys, VisualPassTour.Sink sink, String name, String who, double far) {
        String n = "film-pair-" + name + "-";
        if (onlys.stream().noneMatch(n::startsWith)) return;
        sink.add(n + "set", List.of("tick rate 20", "gamemode spectator @s", FilmTour.END + "tp @s " + (X + 0.5) + " " + (Y + 0.2) + " " + (Z + 1.5 - far) + " 0 14"), 30, () -> stage(end));
        sink.add(n + "roll", List.of("tick rate 10"), 40, () -> {
            one = (PathfinderMob) FilmTour.bring(end, "endoverhaul:" + who, "", X - 1.6, Z + 1.5, -90);
            two = (PathfinderMob) FilmTour.bring(end, "endoverhaul:" + who, "", X + 2.6, Z + 1.5, 90);
            FilmTour.fixed = new Vec3(X + 0.7, Y + 0.5, Z + 1.5);
            FilmTour.roll("pair-" + name);
            ask(name);
        });
        for (int i = 0; i < 5; i++) sink.add(n + "on-" + i, List.of(), 50, () -> {
            EndOverhaul.LOGGER.info("FILM {}: at it {}, {} apart", name, Encounters.busy(one), one.distanceTo(two));
            if (!(one instanceof Rasp) && Antics.at(one) == null && !Encounters.at(one, name) && one.tickCount < 100) ask(name);
        });
        sink.add(n + "cut", List.of("tick rate 20"), 5, FilmTour::cut);
    }

    private static void ask(String name) {
        if (one instanceof Rasp a && (LivingEntity) two instanceof Rasp b) a.company().nod(b);
        else Encounters.ask(one, name, two);
    }
}
