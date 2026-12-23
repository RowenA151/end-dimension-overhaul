package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.alive.FishCompany;
import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.anim.SafeGeoEntity;
import io.github.rowena151.endoverhaul.skylife.Skyfish;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Films of the fish (see {@link FilmTour}): {@code scripts/film.sh fish-<name>} holds one still and goes through its moods
 * and idles; {@code shoal-<name>} lets a few of them live, greeting each other and starting a game. The Hanging Waters'
 * kin swim in a glass tank.
 */
final class FilmFish {
    private FilmFish() {}

    /** One kind: whether it needs water, how far the camera stands, and its idles. */
    private record Fish(String name, boolean wet, double dist, List<String> idles) {}

    private static final List<Fish> ALL = List.of(
            new Fish("skyray", false, 4, List.of("glide_skim", "glide_shiver")),
            new Fish("skylance", false, 4, List.of("glide_fan", "glide_slash")),
            new Fish("gloamfish", false, 3.2, List.of("glide_angle", "glide_flicker", "glide_yawn")),
            new Fish("tideray", true, 4.5, List.of("glide_belly", "glide_scoop", "rest_bury", "rest_peek")),
            new Fish("bellfish", true, 3.5, List.of("glide_hiccup", "glide_polish", "glide_nod")),
            new Fish("deepwisp", true, 5, List.of("sink_gather", "sink_shimmer")),
            new Fish("reedlance", true, 4.5, List.of("glide_ripple", "glide_yawn", "lurk_peek", "lurk_gust")));

    private static final int X = FilmTour.X, Y = FilmTour.Y, Z = FilmTour.Z;

    static void stops(ServerLevel end, List<String> onlys, VisualPassTour.Sink sink) {
        for (Fish f : ALL) {
            if (onlys.stream().anyMatch(o -> ("film-fish-" + f.name + "-").startsWith(o))) alone(end, f, sink);
            if (onlys.stream().anyMatch(o -> ("film-shoal-" + f.name + "-").startsWith(o))) shoal(end, f, sink);
        }
    }

    private static void set(ServerLevel end, Fish f) {
        FilmTour.cut();
        FilmTour.strike(end);
        FilmTour.build(end, FilmTour.Set.FLOOR);
        if (f.wet) water(end);
    }

    /** The stage as a glass tank of water. */
    static void tank(ServerLevel end) {
        FilmTour.cut();
        FilmTour.strike(end);
        FilmTour.build(end, FilmTour.Set.FLOOR);
        water(end);
    }

    private static void water(ServerLevel end) {
        // the camera is in the water with them
        for (BlockPos p : BlockPos.betweenClosed(X - 7, Y, Z - 5, X + 7, Y + 8, Z + 9)) {
            boolean wall = p.getX() == X - 7 || p.getX() == X + 7 || p.getZ() == Z - 5 || p.getZ() == Z + 9;
            end.setBlock(p, (wall ? Blocks.GLASS : p.getY() < Y + 8 ? Blocks.WATER : Blocks.AIR).defaultBlockState(), 2);
        }
    }

    private static Mob put(ServerLevel end, Fish f, String nbt, double dx, double dy, double dz, float yaw) {
        Mob m = FilmTour.bring(end, "endoverhaul:" + f.name, nbt, X + 0.5 + dx, Z + 2.5 + dz, yaw);
        m.moveTo(X + 0.5 + dx, Y + 2.5 + dy, Z + 2.5 + dz, yaw, 0);
        return m;
    }

    private static String camera(double dist) {
        return FilmTour.END + "tp @s " + (X + 0.5) + " " + (Y + 1.4) + " " + (Z + 2.5 - dist) + " 0 0";
    }

    private static void alone(ServerLevel end, Fish f, VisualPassTour.Sink sink) {
        String n = "film-fish-" + f.name;
        Mob[] m = new Mob[1];
        sink.add(n + "-set", List.of("tick rate 20", "effect give @s night_vision infinite 0 true", camera(f.dist)), 30, () -> set(end, f));
        sink.add(n + "-roll", List.of("tick rate 10"), 10, () -> {
            m[0] = put(end, f, ",NoAI:1b", 0, 0, 0, 125);
            FilmTour.fixed = m[0].position().add(0, m[0].getBbHeight() / 2, 0);
        });
        boolean first = true;
        for (String mood : List.of("perk", "look_up", "greet", "play")) {
            boolean rolls = first;
            first = false;
            sink.add(n + "-" + mood, List.of(), mood.equals("perk") ? 36 : 72, () -> {
                if (rolls) FilmTour.roll("fish-" + f.name);
                ((SafeGeoEntity) m[0]).triggerAnim(Anims.MOOD, mood);
            });
        }
        for (String idle : f.idles) sink.add(n + "-" + idle, List.of(), 110, () -> m[0].setCustomName(Component.literal("anim:" + idle))); // Anims.tourPose
        sink.add(n + "-cut", List.of("tick rate 20", "effect clear @s"), 5, FilmFish::done);
    }

    private static void shoal(ServerLevel end, Fish f, VisualPassTour.Sink sink) {
        String n = "film-shoal-" + f.name;
        List<Mob> all = new ArrayList<>();
        sink.add(n + "-set", List.of("tick rate 20", "effect give @s night_vision infinite 0 true", f.wet ? camera(6) : FilmTour.END + "tp @s " + (X + 0.5) + " " + (Y + 4) + " " + (Z - 5) + " 0 0"), 30, () -> {
            set(end, f);
            all.clear();
        });
        sink.add(n + "-roll", List.of("tick rate 10"), 30, () -> {
            if (f.wet) for (int i = 0; i < 3; i++) all.add(put(end, f, "", (i - 1) * 2.2, i % 2, i, 90));
            else all.addAll(Skyfish.place(end, Skyfish.type(Skyfish.Species.valueOf(f.name.toUpperCase(java.util.Locale.ROOT))),
                    Skyfish.Species.valueOf(f.name.toUpperCase(java.util.Locale.ROOT)), new Vec3(X + 0.5, Y + 6, Z + 6), 5));
            FilmTour.follow(all.get(0));
        });
        sink.add(n + "-live", List.of(), 160, () -> {
            FilmTour.roll("shoal-" + f.name);
            beside(end, f, all);
        });
        sink.add(n + "-greet", List.of(), 80, () -> {
            beside(end, f, all);
            all.stream().anyMatch(m -> ((FishCompany.Shoaler) m).company().greet(end));
        });
        sink.add(n + "-play", List.of(), 120, () -> {
            beside(end, f, all);
            all.stream().anyMatch(m -> ((FishCompany.Shoaler) m).company().game(end) > 0);
        });
        sink.add(n + "-cut", List.of("tick rate 20", "effect clear @s"), 5, FilmFish::done);
    }

    /** A school of the sky swims off: the camera goes to where it is about to pass. */
    private static void beside(ServerLevel end, Fish f, List<Mob> all) {
        if (f.wet) return;
        Mob m = all.get(0);
        Vec3 way = m.getDeltaMovement().multiply(1, 0, 1).normalize();
        Vec3 at = m.position().add(way.scale(5)).add(-way.z * 5, 0.5, way.x * 5);
        for (var p : end.players()) p.teleportTo(end, at.x, at.y - 1.62, at.z, 0, 0);
    }

    private static void done() {
        FilmTour.fixed = null;
        FilmTour.cut();
    }
}
