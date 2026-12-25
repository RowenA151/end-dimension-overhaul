package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.alive.antic.Pastime;
import io.github.rowena151.endoverhaul.alive.antic.Pastimes;
import io.github.rowena151.endoverhaul.entity.VoidDrifter;
import io.github.rowena151.endoverhaul.gametest.PastimeYard;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/**
 * What the {@link PastimeYard} is no place for: {@code scripts/film.sh mount-drifter} (a large Void Drifter's pastimes, on the tears;
 * {@code mount-drifter+spout_play}: only that one), {@code mount-drifters} (two at the wheel, and one that nips), {@code mount-pod}
 * (four left to themselves), {@code mount-calf} (a Vaulter calf's pastimes), {@code mount-idle} (the new idles of all three).
 */
final class FilmMountPastimes {
    private FilmMountPastimes() {}

    private static final int X = FilmTour.X, Y = FilmTour.Y, Z = FilmTour.Z;
    private static Mob actor;

    static void stops(ServerLevel end, List<String> onlys, VisualPassTour.Sink sink) {
        for (Pastime p : all("void_drifter")) if (wanted(onlys, "drifter+" + p.clip())) one(end, "drifter+" + p.clip(), List.of(p), sink);
        if (wanted(onlys, "drifter")) one(end, "drifter", all("void_drifter"), sink);
        if (wanted(onlys, "calf")) one(end, "calf", all("vaulter"), sink);
        if (wanted(onlys, "drifters")) two(end, sink);
        if (wanted(onlys, "pod")) pod(end, sink);
        if (wanted(onlys, "idle")) idle(end, sink);
    }

    private static boolean wanted(List<String> onlys, String name) {
        return onlys.stream().anyMatch(o -> o.startsWith("film-mount-" + name + "-"));
    }

    private static List<Pastime> all(String id) {
        return Pastimes.of(BuiltInRegistries.ENTITY_TYPE.get(EndOverhaul.id(id)));
    }

    private static void set(ServerLevel end, boolean sea) {
        FilmTour.cut();
        FilmTour.strike(end);
        if (sea) PastimeYard.sea((p, s) -> end.setBlock(p.offset(X, Y, Z), s, 18));
        else PastimeYard.lay((p, s) -> end.setBlock(p.offset(X, Y, Z), s, 18));
    }

    private static VoidDrifter drifter(ServerLevel end, double x, double z, float yaw) {
        var d = (VoidDrifter) FilmTour.bring(end, "endoverhaul:void_drifter", ",Large:1b", x, z, yaw);
        d.moveTo(d.getX(), Y - 0.45, d.getZ(), yaw, 0);
        d.swimTo(yaw, 60);
        return d;
    }

    private static void one(ServerLevel end, String name, List<Pastime> rows, VisualPassTour.Sink sink) {
        String n = "film-mount-" + name + "-";
        boolean sea = !name.equals("calf");
        sink.add(n + "set", List.of("tick rate 20", "gamemode spectator @s", FilmTour.END + "tp @s " + (X + 0.5) + " " + (Y + (sea ? 1.5 : -0.4)) + " " + (Z + (sea ? -6.5 : -2.6)) + " 0 12"), 30, () -> set(end, sea));
        for (int i = 0; i < rows.size(); i++) {
            Pastime p = rows.get(i);
            boolean first = i == 0;
            sink.add(n + p.clip(), List.of("tick rate 10"), 50, () -> {
                FilmTour.strike(end);
                actor = sea ? drifter(end, X - 2.5, Z + 1.5, p.clip().equals("fin_splash") ? 90 : -90) : FilmTour.bring(end, "endoverhaul:vaulter", ",Age:-24000", X + 0.5, Z + 1.5, 160);
                FilmTour.fixed = null;
                FilmTour.follow(actor);
                if (first) FilmTour.roll("mount-" + name);
                if (!sea || p.clip().equals("floe_sniff")) Pastimes.ask(actor, p.clip()); // one just put on the tears takes a moment to float
            });
            // a floe has to be swum to first
            for (int k = 0; k < (p.clip().equals("floe_sniff") ? 5 : 1); k++) sink.add(n + p.clip() + "-" + k, List.of(), p.clip().equals("floe_sniff") ? 56 : p.ticks() + 60, () -> {
                EndOverhaul.LOGGER.info("FILM {} is at {}, {}", p.clip(), Pastimes.at(actor), actor.position());
                if (Pastimes.at(actor) == null) Pastimes.ask(actor, p.clip());
            });
        }
        sink.add(n + "cut", List.of("tick rate 20"), 5, FilmTour::cut);
    }

    private static void two(ServerLevel end, VisualPassTour.Sink sink) {
        String n = "film-mount-drifters-";
        VoidDrifter[] d = new VoidDrifter[2];
        sink.add(n + "set", List.of("tick rate 20", "gamemode spectator @s", FilmTour.END + "tp @s " + (X - 2.5) + " " + (Y + 5) + " " + (Z - 7.5) + " 0 25"), 30, () -> set(end, true));
        sink.add(n + "wheel", List.of("tick rate 10"), 480, () -> {
            d[0] = drifter(end, X - 7, Z + 1, -90);
            d[1] = drifter(end, X + 3, Z + 1, 90);
            FilmTour.fixed = new Vec3(X - 2, Y, Z + 1);
            FilmTour.roll("mount-drifters");
            EndOverhaul.LOGGER.info("FILM wheel: {}", d[0].pod().wheel(d[1]));
        });
        sink.add(n + "nip-set", List.of(), 20, () -> {
            FilmTour.strike(end);
            d[0] = drifter(end, X - 9, Z + 1.3, -90);
            d[1] = drifter(end, X + 1, Z + 1, -90);
            FilmTour.fixed = new Vec3(X - 3, Y, Z + 1);
        });
        sink.add(n + "nip", List.of(), 260, () -> EndOverhaul.LOGGER.info("FILM nip: {}", d[0].pod().nip(d[1])));
        sink.add(n + "cut", List.of("tick rate 20"), 5, FilmTour::cut);
    }

    private static void pod(ServerLevel end, VisualPassTour.Sink sink) {
        String n = "film-mount-pod-";
        List<VoidDrifter> pod = new ArrayList<>();
        sink.add(n + "set", List.of("tick rate 20", "gamemode creative @s", "clear @s", FilmTour.END + "tp @s " + (X + 0.5) + " " + Y + " " + (Z - 12.5) + " 0 15"), 30, () -> set(end, true));
        sink.add(n + "roll", List.of("tick rate 10"), 300, () -> {
            pod.clear();
            for (int i = 0; i < 4; i++) {
                VoidDrifter d = drifter(end, X - 7 + 4 * i, Z + 4 - 5 * (i % 2), 90 * i);
                if (i == 3) d.setLarge(false);
                pod.add(d);
            }
            FilmTour.fixed = new Vec3(X + 0.5, Y, Z + 0.5);
            FilmTour.roll("mount-pod");
        });
        for (int i = 0; i < 12; i++) sink.add(n + "look-" + i, List.of(), 50, () -> {
            for (VoidDrifter d : pod) EndOverhaul.LOGGER.info("FILM pod: {} is at {}, {}, playing {}", d.getId(), Pastimes.at(d), d.position(), d.pod().playing());
        });
        sink.add(n + "cut", List.of("tick rate 20", "gamemode spectator @s"), 5, FilmTour::cut);
    }

    private static void idle(ServerLevel end, VisualPassTour.Sink sink) {
        String n = "film-mount-idle-";
        sink.add(n + "set", List.of("tick rate 20", "gamemode spectator @s", FilmTour.END + "tp @s " + (X + 0.5) + " " + (Y + 0.3) + " " + (Z - 3.5) + " 0 8"), 30, () -> set(end, false));
        String[][] all = {{"vaulter", "idle", "idle_itch", "idle_nod", "idle_listen"}, {"breath_grazer", "idle", "idle_nod", "idle_itch", "idle_sneeze"}, {"void_drifter", "drift_itch", "drift_nod", "drift_shiver"}};
        for (String[] a : all) for (int i = 1; i < a.length; i++) {
            String clip = a[i];
            boolean first = a == all[0] && i == 1, sea = a[0].equals("void_drifter");
            sink.add(n + a[0] + "-" + clip, List.of("tick rate 10"), 12, () -> {
                if (sea && clip.equals("drift_itch")) set(end, true); // which strikes the set, not the camera
                FilmTour.strike(end);
                actor = sea ? drifter(end, X - 1, Z + 2, -60) : FilmTour.bring(end, "endoverhaul:" + a[0], "", X + 0.5, Z + 1.5, 215);
                actor.setNoAi(true);
                FilmTour.fixed = new Vec3(X + 0.5, Y + 0.5, Z + 1.5);
                if (first || sea && clip.equals("drift_itch")) FilmTour.roll(sea ? "mount-idle2" : "mount-idle");
            });
            sink.add(n + a[0] + "-" + clip + "-go", List.of(), 176, () -> ((software.bernie.geckolib.animatable.GeoEntity) actor).triggerAnim(io.github.rowena151.endoverhaul.anim.Anims.MOOD, clip));
        }
        sink.add(n + "cut", List.of("tick rate 20"), 5, FilmTour::cut);
    }
}
