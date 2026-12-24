package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.alive.antic.Antic;
import io.github.rowena151.endoverhaul.alive.antic.Antics;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;

/** {@code scripts/film.sh antic-<entity id>}: everything one creature does about a player ({@code alive/antic}), one after the other, done to the camera. */
final class FilmAntics {
    private FilmAntics() {}

    private static Mob actor;

    static void stops(ServerLevel end, List<String> onlys, VisualPassTour.Sink sink) {
        for (EntityType<?> type : Antics.kinds()) {
            String id = BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath(), n = "film-antic-" + id + "-";
            if (onlys.stream().anyMatch(n::startsWith)) shoot(end, type, id, n, sink);
        }
    }

    private static void shoot(ServerLevel end, EntityType<?> type, String id, String n, VisualPassTour.Sink sink) {
        int x = FilmTour.X, y = FilmTour.Y, z = FilmTour.Z;
        double back = 2.2 + 1.6 * Math.max(type.getWidth(), type.getHeight());
        // a creative player on the ground, for a creature takes no notice of a spectator
        sink.add(n + "set", List.of("tick rate 20", "gamemode creative @s", "clear @s", FilmTour.END + "tp @s " + (x + 0.5) + " " + y + " " + (z + 1.0 - back) + " 0 8"), 30, () -> FilmHerds.stage(end, 14));
        sink.add(n + "roll", List.of("tick rate 10"), 30, () -> {
            actor = FilmTour.bring(end, "endoverhaul:" + id, "", x + 0.5, z + 1.5, 160);
            FilmTour.fixed = null;
            FilmTour.follow(actor);
            FilmTour.roll("antic-" + id);
        });
        for (Antic a : Antics.of(type)) sink.add(n + a.clip(), List.of(), a.ticks() + 45, () -> {
            actor.getNavigation().stop();
            actor.moveTo(x + 0.5, actor.isNoGravity() ? Math.min(actor.getY(), y + 2.5) : y, z + 1.5, 160, 0);
            FilmHerds.say(id + " " + a.clip() + " (" + a.cue() + ")", Antics.ask(actor, a.clip()));
        });
        sink.add(n + "cut", List.of("tick rate 20", "gamemode spectator @s"), 5, () -> {
            EndOverhaul.LOGGER.info("FILM antic {}: ended {}", id, actor.position());
            FilmTour.cut();
        });
    }
}
