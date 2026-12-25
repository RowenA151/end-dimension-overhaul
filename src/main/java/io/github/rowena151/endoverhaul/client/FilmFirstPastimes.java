package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.alive.Encounters;
import io.github.rowena151.endoverhaul.alive.antic.Antics;
import io.github.rowena151.endoverhaul.alive.antic.Pastime;
import io.github.rowena151.endoverhaul.alive.antic.Pastimes;
import io.github.rowena151.endoverhaul.alive.antic.Spot;
import io.github.rowena151.endoverhaul.entity.TheFirst;
import io.github.rowena151.endoverhaul.first.FirstRole;
import io.github.rowena151.endoverhaul.gametest.PastimeYard;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.phys.Vec3;

/**
 * {@code scripts/film.sh kin-<robe|hand_over|mark|echo|crew|ask|match>}: what the First and those that came of them do in twos (alive/FirstMeetings).
 * {@code spot-<entity id>}: what one of them does at a wall, a brink or a plant, from close by and from the side, put down on the very place; whether it gets there by itself is logged.
 */
final class FilmFirstPastimes {
    private FilmFirstPastimes() {}

    private static PathfinderMob one, two;

    static void stops(ServerLevel end, List<String> onlys, VisualPassTour.Sink sink) {
        spots(end, onlys, sink, "the_first", 5, "crack_press", "chorus_try", "brink_foot", "rock_listen");
        spots(end, onlys, sink, "hollow", 5, "wall_press");
        spots(end, onlys, sink, "peeled", 4.6, "brink_step", "back_rub", "pool_burn");
        spots(end, onlys, sink, "hushed_peeled", 4.6, "edge_feel", "wall_read", "sculk_listen");
        spots(end, onlys, sink, "threshold_keeper", 6, "door_try", "brink_plumb");
        pair(end, onlys, sink, "robe", "the_first", "the_first", 0, 6.6, 2.1);
        pair(end, onlys, sink, "hand_over", "the_first", "the_first", 0, 6.6, 2.1);
        pair(end, onlys, sink, "mark", "the_first", "the_first", 0, 6.6, 1.9);
        pair(end, onlys, sink, "echo", "peeled", "peeled", 0, 5, 1.4);
        pair(end, onlys, sink, "crew", "threshold_keeper", "shellless_shulker", 0, 5, 1);
        pair(end, onlys, sink, "ask", "hollow", "onlooker", 5, 6.5, 2.2);
        pair(end, onlys, sink, "match", "onlooker", "onlooker", 1.5, 6, 2);
    }

    private static void spots(ServerLevel end, List<String> onlys, VisualPassTour.Sink sink, String who, double far, String... clips) {
        String n = "film-spot-" + who + "-";
        if (onlys.stream().noneMatch(n::startsWith)) return;
        int x = FilmTour.X, y = FilmTour.Y, z = FilmTour.Z;
        for (String clip : clips) {
            boolean first = clip.equals(clips[0]);
            sink.add(n + clip + "-walk", List.of("tick rate 20", "gamemode spectator @s", FilmTour.END + "tp @s " + (x + 0.5) + " " + y + " " + (z - 5) + " 0 6"), 160, () -> {
                FilmTour.strike(end);
                if (first) PastimeYard.lay((p, s) -> end.setBlock(p.offset(x, y, z), s, 18));
                one = (PathfinderMob) FilmTour.bring(end, "endoverhaul:" + who, "", x + 0.5, z + 1.5, 160);
                PastimeYard.ready(one, clip);
                Pastimes.ask(one, clip);
            });
            sink.add(n + clip, List.of("tick rate 10"), 20, () -> {
                EndOverhaul.LOGGER.info("FILM spot {} {}: at {}, doing {}, {}", who, clip, Pastimes.at(one), Pastimes.doing(one), one.position());
                Pastime what = Pastimes.of(one.getType()).stream().filter(q -> q.clip().equals(clip)).findFirst().orElseThrow();
                FilmTour.strike(end);
                one = (PathfinderMob) FilmTour.bring(end, "endoverhaul:" + who, "", x + 0.5, z + 1.5, 160);
                PastimeYard.ready(one, clip);
                Spot.Place at = null;
                for (int i = 0; i < 60 && at == null; i++) at = what.spot().find(one);
                if (at == null) {
                    EndOverhaul.LOGGER.info("FILM spot {} {}: no place", who, clip);
                    return;
                }
                Vec3 way = at.look().subtract(at.stand()).multiply(1, 0, 1).normalize();
                float yaw = (float) Math.toDegrees(Math.atan2(way.z, way.x)) - 90;
                one.moveTo(at.stand().x, at.stand().y, at.stand().z, yaw, 0);
                one.yBodyRot = one.yBodyRotO = one.yHeadRot = one.yHeadRotO = yaw;
                one.setNoAi(true);
                // from the side that has open ground
                Vec3 side = new Vec3(-way.z, 0, way.x), eye = at.stand().add(way.scale(-0.6));
                Vec3 a = eye.add(side.scale(far)), b = eye.add(side.scale(-far)), middle = new Vec3(x + 1, y, z);
                Vec3 from = (a.distanceToSqr(middle) < b.distanceToSqr(middle) ? a : b).add(0, 0.4, 0);
                FilmTour.fixed = at.stand().add(way.scale(0.4)).add(0, one.getBbHeight() * 0.5, 0);
                for (var p : end.players()) p.teleportTo(end, from.x, from.y, from.z, 0, 0);
                if (first) FilmTour.roll("spot-" + who);
            });
            sink.add(n + clip + "-play", List.of(), 170, () -> Antics.play(one, clip, 170));
        }
        sink.add(n + "cut", List.of("tick rate 20"), 5, FilmTour::cut);
    }

    /** Where the two come together. */
    private static double mid(String who) {
        return who.equals("the_first") ? 2 : 0.8;
    }

    private static void pair(ServerLevel end, List<String> onlys, VisualPassTour.Sink sink, String name, String who, String whom, double up, double far, double eye) {
        String n = "film-kin-" + name + "-";
        if (onlys.stream().noneMatch(n::startsWith)) return;
        int x = FilmTour.X, y = FilmTour.Y, z = FilmTour.Z;
        sink.add(n + "set", List.of("tick rate 20", "gamemode spectator @s", FilmTour.END + "tp @s " + (x + mid(who)) + " " + (y + eye - 1.2) + " " + (z + 0.5 - far) + " 0 6"), 30, () -> {
            FilmTour.cut();
            FilmTour.strike(end);
            PastimeYard.lay((p, s) -> end.setBlock(p.offset(x, y, z), s, 18));
        });
        sink.add(n + "roll", List.of("tick rate 10"), 40, () -> {
            one = (PathfinderMob) FilmTour.bring(end, "endoverhaul:" + who, "", x - 1.4, z + 0.5, -90);
            two = (PathfinderMob) FilmTour.bring(end, "endoverhaul:" + whom, "", x + 2.4, z + 0.5, 90);
            PastimeYard.ready(one, "");
            PastimeYard.ready(two, "");
            if (two instanceof TheFirst f) f.setRole(FirstRole.MENDER);
            if (who.equals("onlooker")) one.setPos(one.getX(), y + up, one.getZ());
            two.setPos(two.getX(), y + up, two.getZ());
            FilmTour.fixed = new Vec3(x + mid(who), y + eye, z + 0.5);
            FilmTour.roll("kin-" + name);
            Encounters.ask(one, name, two);
        });
        for (int i = 0; i < 5; i++) sink.add(n + "on-" + i, List.of(), 50, () -> {
            EndOverhaul.LOGGER.info("FILM {}: at it {}, {} apart, {} and {}", name, Encounters.busy(one), one.distanceTo(two), one.position(), two.position());
            if (!Encounters.at(one, name) && one.tickCount < 100) Encounters.ask(one, name, two);
        });
        sink.add(n + "cut", List.of("tick rate 20"), 5, FilmTour::cut);
    }
}
