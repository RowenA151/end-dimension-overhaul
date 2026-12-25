package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.alive.antic.Antics;
import io.github.rowena151.endoverhaul.alive.antic.Pastime;
import io.github.rowena151.endoverhaul.alive.antic.Pastimes;
import io.github.rowena151.endoverhaul.gametest.PastimeYard;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/**
 * {@code scripts/film.sh past-<entity id>}: everything one creature does with itself ({@link Pastimes}), one after the other, on
 * the {@link PastimeYard}. {@code yard-<entity id>}: three of them left to themselves there for 40 seconds, nothing asked.
 */
final class FilmPastimes {
    private FilmPastimes() {}

    private static Mob actor;

    static void stops(ServerLevel end, List<String> onlys, VisualPassTour.Sink sink) {
        FilmGreatPastimes.stops(end, onlys, sink);
        FilmSmallPastimes.stops(end, onlys, sink);
        FilmWaterPastimes.stops(end, onlys, sink);
        FilmMountPastimes.stops(end, onlys, sink);
        FilmCrawlerPastimes.stops(end, onlys, sink);
        FilmFirstPastimes.stops(end, onlys, sink);
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            var key = BuiltInRegistries.ENTITY_TYPE.getKey(type);
            if (!key.getNamespace().equals(EndOverhaul.MODID)) continue;
            String id = key.getPath();
            if (Antics.potterers().contains(type) && onlys.stream().anyMatch(("film-past-" + id + "-")::startsWith)) shoot(end, type, id, sink);
            if (onlys.stream().anyMatch(("film-yard-" + id + "-")::startsWith)) yard(end, type, id, sink);
        }
    }

    private static void set(ServerLevel end) {
        FilmTour.cut();
        FilmTour.strike(end);
        PastimeYard.lay((p, s) -> end.setBlock(p.offset(FilmTour.X, FilmTour.Y, FilmTour.Z), s, 18));
    }

    private static double back(EntityType<?> type) {
        return 3.2 + 1.7 * Math.max(type.getWidth(), type.getHeight());
    }

    private static void shoot(ServerLevel end, EntityType<?> type, String id, VisualPassTour.Sink sink) {
        String n = "film-past-" + id + "-";
        int x = FilmTour.X, y = FilmTour.Y, z = FilmTour.Z;
        sink.add(n + "set", List.of("tick rate 20", "gamemode spectator @s", FilmTour.END + "tp @s " + (x + 0.5) + " " + y + " " + (z + 1.5 - back(type)) + " 0 8"), 30, () -> set(end));
        List<Pastime> all = Pastimes.of(type);
        for (int i = 0; i < all.size(); i++) {
            Pastime p = all.get(i);
            boolean first = i == 0;
            // it is done when it is done: the walk there is as long as it is
            sink.add(n + p.clip(), List.of("tick rate 10"), 50, () -> {
                FilmTour.strike(end);
                actor = FilmTour.bring(end, "endoverhaul:" + id, "", x + 0.5, z + 1.5, 160);
                PastimeYard.ready(actor, p.clip());
                FilmTour.fixed = null;
                FilmTour.follow(actor);
                if (first) FilmTour.roll("past-" + id);
                FilmHerds.say(id + " " + p.clip(), Pastimes.ask(actor, p.clip()));
            });
            sink.add(n + p.clip() + "-2", List.of(), p.ticks() + 70, () -> {
                EndOverhaul.LOGGER.info("FILM {} is at {}, {}", id, Pastimes.at(actor), actor.position());
                if (Pastimes.at(actor) == null) Pastimes.ask(actor, p.clip()); // it had something else on
            });
        }
        sink.add(n + "cut", List.of("tick rate 20"), 5, FilmTour::cut);
    }

    private static void yard(ServerLevel end, EntityType<?> type, String id, VisualPassTour.Sink sink) {
        String n = "film-yard-" + id + "-";
        int x = FilmTour.X, y = FilmTour.Y, z = FilmTour.Z;
        List<Mob> cast = new ArrayList<>();
        // a player out of the way, or they would do nothing
        sink.add(n + "set", List.of("tick rate 20", "gamemode creative @s", "clear @s", FilmTour.END + "tp @s " + (x + 0.5) + " " + y + " " + (z - 6.5) + " 0 8"), 30, () -> set(end));
        sink.add(n + "roll", List.of("tick rate 10"), 400, () -> {
            cast.clear();
            for (int i = 0; i < 3; i++) {
                cast.add(FilmTour.bring(end, "endoverhaul:" + id, "", x - 1.5 + 2 * i, z + 2 + i % 2, 120 * i));
                PastimeYard.ready(cast.get(i), i == 0 ? "" : "free_"); // one in irons, two without
            }
            FilmTour.fixed = new Vec3(x + 0.5, y + 0.6, z + 2.5);
            FilmTour.roll("yard-" + id);
        });
        for (int i = 0; i < 8; i++) sink.add(n + "look-" + i, List.of(), 50, () -> {
            for (Mob m : cast) EndOverhaul.LOGGER.info("FILM yard {}: {} is at {}, {}", id, m.getId(), Pastimes.at(m), m.position());
        });
        sink.add(n + "cut", List.of("tick rate 20", "gamemode spectator @s"), 5, FilmTour::cut);
    }
}
