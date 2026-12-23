package io.github.rowena151.endoverhaul.client;

import static io.github.rowena151.endoverhaul.client.FilmTour.X;
import static io.github.rowena151.endoverhaul.client.FilmTour.Y;
import static io.github.rowena151.endoverhaul.client.FilmTour.Z;

import io.github.rowena151.endoverhaul.variant.GaleScutter;
import io.github.rowena151.endoverhaul.variant.StormShardmole;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Dev-only films of what only the variants do ({@code scripts/film.sh variant-<scene>}): gale, under, storm, egg, alarm. */
final class FilmVariants {
    private FilmVariants() {}

    /** @param half how far its islets' middles are from the middle (0: one floor) */
    private record Scene(String name, double dist, double eye, double look, int half, Consumer<Mob[]> roll, List<Consumer<Mob[]>> beats, int beat) {}

    static void stops(ServerLevel end, List<String> onlys, VisualPassTour.Sink sink) {
        List<Scene> scenes = List.of(
                new Scene("gale", 19, 3.0, 2.0, 8, m -> {
                    for (int i = 0; i < 3; i++) m[i] = FilmTour.bring(end, "endoverhaul:gale_scutter", "", X - 9 + 1.4 * i, Z + 2.5 + (i % 2), -90);
                }, List.of(m -> ((GaleScutter) m[1]).blowAway(end, null), m -> {}, m -> {}), 90),
                new Scene("under", 5, -3.6, -2.4, 0, m -> m[0] = FilmTour.bring(end, "endoverhaul:storm_shardmole", "", X, Z + 2.5, 90),
                        List.of(m -> ((StormShardmole) m[0]).down(end), m -> {}, m -> ((StormShardmole) m[0]).up(end)), 90),
                new Scene("storm", 6, 1.8, 0.8, 0, m -> m[0] = FilmTour.bring(end, "endoverhaul:storm_shardmole", "", X, Z + 2.5, 90), List.of(m -> ((StormShardmole) m[0]).shed(end), m -> {
                    LightningBolt b = EntityType.LIGHTNING_BOLT.create(end);
                    b.moveTo(X + 6, Y, Z + 7);
                    end.addFreshEntity(b);
                }, m -> m[0].hurt(end.damageSources().mobAttack(FilmTour.bring(end, "minecraft:zombie", ",NoAI:1b", X + 1.3, Z + 2.5, 90)), 1)), 60),
                new Scene("egg", 7, 1.7, 0.9, 0, m -> {
                    m[0] = FilmTour.bring(end, "endoverhaul:eggshell_knucklebone", "", X, Z + 2.5, 160);
                    m[1] = FilmTour.bring(end, "endoverhaul:wyrm", ",NoGravity:1b", X - 5, Z + 9, 0);
                }, List.of(m -> {}, m -> m[0].hurt(end.damageSources().generic(), 1), m -> {}), 90),
                new Scene("alarm", 7, 1.7, 0.6, 0, m -> {
                    m[0] = FilmTour.bring(end, "endoverhaul:hushed_scutter", "", X - 1.5, Z + 2.5, -60);
                    m[1] = FilmTour.bring(end, "endoverhaul:hushed_scutter", "", X - 0.2, Z + 3.5, -100);
                }, List.of(m -> m[2] = FilmTour.bring(end, "endoverhaul:hushed_peeled", "", X + 3.5, Z + 3.5, 90), m -> {}, m -> {}), 80));
        for (Scene s : scenes) if (onlys.stream().anyMatch(o -> ("film-variant-" + s.name() + "-").startsWith(o))) scene(end, s, sink);
    }

    private static void scene(ServerLevel end, Scene s, VisualPassTour.Sink sink) {
        String n = "film-variant-" + s.name() + "-";
        Mob[] m = new Mob[4];
        sink.add(n + "set", List.of("tick rate 20", "difficulty normal", FilmTour.END + "tp @s " + (X + 0.5) + " " + (Y + s.eye() - 1.62) + " " + (Z + 2.5 - s.dist()) + " 0 8"), 30, () -> {
            FilmTour.cut();
            FilmTour.strike(end);
            for (BlockPos p : BlockPos.betweenClosed(X - 16, Y - 8, Z - 20, X + 16, Y + 14, Z + 14)) {
                int dx = s.half() == 0 ? Math.max(0, Math.abs(p.getX() - X) - 9) : Math.abs(Math.abs(p.getX() - X) - s.half()), dz = p.getZ() - Z - 3;
                boolean land = p.getY() < Y && p.getY() >= Y - 2 && (s.half() == 0 ? dx == 0 && dz >= -5 && dz < 9 : dx * dx + dz * dz <= 13);
                end.setBlock(p, land ? Blocks.END_STONE.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
            }
        });
        sink.add(n + "roll", List.of("tick rate 10"), 40, () -> {
            FilmTour.fixed = new Vec3(X + 0.5, Y + s.look(), Z + 2.5);
            s.roll().accept(m);
            FilmTour.roll("variant-" + s.name());
        });
        for (int i = 0; i < s.beats().size(); i++) {
            Consumer<Mob[]> b = s.beats().get(i);
            sink.add(n + "beat" + i, List.of(), s.beat() * 2, () -> b.accept(m));
        }
        FilmHerds.end(n, sink);
    }
}
