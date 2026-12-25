package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.alive.antic.Pastime;
import io.github.rowena151.endoverhaul.alive.antic.Pastimes;
import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.gametest.PastimeYard;
import io.github.rowena151.endoverhaul.prey.ChorusMoth;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;

/**
 * Creatures so small that {@link FilmPastimes} sees them as a dot: {@code scripts/film.sh small-<entity id>} films their pastimes from
 * three blocks off, beside and a little before them once they are there ({@code small-scutter+brink_feel}: only that one), and
 * {@code small-idles-<entity id>} their new idles.
 */
final class FilmSmallPastimes {
    private FilmSmallPastimes() {}

    private static final int X = FilmTour.X, Y = FilmTour.Y, Z = FilmTour.Z;
    private static final List<String> SMALL = List.of("scutter", "gale_scutter", "hushed_scutter", "shardmole", "storm_shardmole", "chorus_moth");
    private static Mob actor;
    private static boolean placed;

    static void stops(ServerLevel end, List<String> onlys, VisualPassTour.Sink sink) {
        for (String id : SMALL) {
            List<Pastime> all = Pastimes.of(BuiltInRegistries.ENTITY_TYPE.get(EndOverhaul.id(id)));
            if (wanted(onlys, id)) shoot(end, id, id, all, sink);
            for (Pastime p : all) if (wanted(onlys, id + "+" + p.clip())) shoot(end, id, id + "+" + p.clip(), List.of(p), sink);
            if (wanted(onlys, "idles-" + id)) idles(end, id, id.contains("moth") ? List.of("rest_nod", "rest_unfold", "rest_turn")
                    : id.contains("mole") ? List.of("idle_itch", "idle_nod", "idle_sneeze") : List.of("idle_itch", "idle_nod", "idle_hark", "idle_lick"), sink);
        }
    }

    private static boolean wanted(List<String> onlys, String name) {
        return onlys.stream().anyMatch(o -> o.startsWith("film-small-" + name + "-"));
    }

    /** Where it starts from: near the place for it. */
    private static double[] start(String clip) {
        return clip.startsWith("brink") ? new double[] {3.2, 0.5} : clip.equals("stem_reach") ? new double[] {3, 4.2} : clip.equals("polish_rub") ? new double[] {-3, -1.5}
                : clip.equals("shard_tap") ? new double[] {1.5, -1.5} : clip.equals("sculk_drum") ? new double[] {-1, -0.5} : clip.equals("air_visit") ? new double[] {1, 5}
                : clip.equals("air_waltz") ? new double[] {-2, -4.5} : new double[] {0.5, 1.5};
    }

    private static void set(ServerLevel end) {
        FilmTour.cut();
        FilmTour.strike(end);
        PastimeYard.lay((p, s) -> end.setBlock(p.offset(X, Y, Z), s, 18));
    }

    /** The camera goes to where it sees the actor from beside, a little before it. */
    private static void look(ServerLevel end, double far) {
        Vec3 at = actor.position().add(0, 0.3, 0);
        for (int a : new int[] {65, -65, 95, -95, 30, -30, 130, -130}) {
            Vec3 to = at.add(Vec3.directionFromRotation(0, actor.yBodyRot + a).scale(far)).add(0, 0.55, 0);
            Vec3 side = Vec3.directionFromRotation(0, actor.yBodyRot + a + 90).scale(0.5); // nor anything half before it
            boolean free = true;
            for (int i = -1; i <= 1; i++) {
                Vec3 off = side.scale(i);
                free &= end.clip(new ClipContext(at.add(off), to.add(off), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, actor)).getType() == HitResult.Type.MISS;
            }
            if (!free) continue;
            Vec3 way = at.subtract(to);
            float yaw = (float) Math.toDegrees(Math.atan2(way.z, way.x)) - 90, pitch = (float) -Math.toDegrees(Math.atan2(way.y, way.horizontalDistance()));
            for (ServerPlayer p : end.players()) p.teleportTo(end, to.x, to.y - p.getEyeHeight(), to.z, yaw, pitch);
            return;
        }
    }

    private static void shoot(ServerLevel end, String id, String name, List<Pastime> all, VisualPassTour.Sink sink) {
        String n = "film-small-" + name + "-";
        boolean moth = id.equals("chorus_moth");
        sink.add(n + "set", List.of("tick rate 20", "gamemode spectator @s", FilmTour.END + "tp @s " + (X + 0.5) + " " + Y + " " + (Z - 2) + " 0 8"), 30, () -> set(end));
        for (int i = 0; i < all.size(); i++) {
            Pastime p = all.get(i);
            boolean first = i == 0;
            sink.add(n + p.clip(), List.of("tick rate 10"), 12, () -> {
                FilmTour.strike(end);
                double[] at = start(p.clip());
                actor = FilmTour.bring(end, "endoverhaul:" + id, "", X + at[0], Z + at[1], 160);
                if (moth && !p.clip().equals("rest_turn")) actor.moveTo(actor.getX(), Y + 1.6, actor.getZ());
                if (p.clip().equals("rest_turn")) ((ChorusMoth) actor).setResting(true);
                placed = false;
                FilmTour.fixed = null;
                FilmTour.follow(actor);
                look(end, 3.4);
                if (first) FilmTour.roll("small-" + name);
                Pastimes.ask(actor, p.clip());
            });
            for (int k = 0; k < 45; k++) sink.add(n + p.clip() + "-" + k, List.of(), 4, () -> {
                if (Pastimes.at(actor) == null) Pastimes.ask(actor, p.clip());
                if (placed || Pastimes.doing(actor) == null) return;
                placed = true;
                look(end, moth ? 3.2 : 2.9);
                EndOverhaul.LOGGER.info("FILM {} {} at {}", id, p.clip(), actor.position());
            });
            sink.add(n + p.clip() + "-go", List.of(), Math.max(10, p.ticks() - 40), () -> {
                if (!placed) EndOverhaul.LOGGER.info("FILM {} {} NOT YET, is at {}, {}", id, p.clip(), Pastimes.at(actor), actor.position());
                if (!placed) look(end, 3.4);
            });
        }
        sink.add(n + "cut", List.of("tick rate 20"), 5, FilmTour::cut);
    }

    private static void idles(ServerLevel end, String id, List<String> clips, VisualPassTour.Sink sink) {
        String n = "film-small-idles-" + id + "-";
        sink.add(n + "set", List.of("tick rate 20", "gamemode spectator @s", FilmTour.END + "tp @s " + (X + 0.5) + " " + Y + " " + (Z - 2) + " 0 8"), 30, () -> set(end));
        List<String> all = new ArrayList<>(clips);
        all.addFirst("");
        for (int i = 0; i < all.size(); i++) {
            String clip = all.get(i);
            boolean first = i == 0;
            sink.add(n + "a" + clip, List.of("tick rate 10"), first ? 170 : 12, () -> {
                FilmTour.strike(end);
                actor = FilmTour.bring(end, "endoverhaul:" + id, "", X + 0.5, Z + 1.5, 215);
                actor.setNoAi(true);
                if (actor instanceof ChorusMoth m) m.setResting(true);
                FilmTour.fixed = null;
                FilmTour.follow(actor);
                look(end, 2.7);
                if (first) FilmTour.roll("small-idles-" + id);
            });
            if (!first) sink.add(n + "b" + clip, List.of(), 156, () -> ((GeoEntity) actor).triggerAnim(Anims.MOOD, clip));
        }
        sink.add(n + "cut", List.of("tick rate 20"), 5, FilmTour::cut);
    }
}
