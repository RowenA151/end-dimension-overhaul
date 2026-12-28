package io.github.rowena151.endoverhaul.client;

import static io.github.rowena151.endoverhaul.client.FilmTour.X;
import static io.github.rowena151.endoverhaul.client.FilmTour.Y;
import static io.github.rowena151.endoverhaul.client.FilmTour.Z;

import io.github.rowena151.endoverhaul.custodian.Custodian;
import io.github.rowena151.endoverhaul.yoked.Yoked;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** How those of the End Cities fight, for scripts/film.sh: {@code custodian-hall}, {@code custodian-falls}, {@code yoked-answers}. */
final class FilmCityFights {
    private FilmCityFights() {}

    static void stops(ServerLevel end, List<String> onlys, VisualPassTour.Sink sink) {
        if (onlys.contains("film-custodian-hall-")) custodianHall(end, sink);
        if (onlys.contains("film-custodian-falls-")) custodianFalls(end, sink);
        if (onlys.contains("film-yoked-answers-")) yokedAnswers(end, sink);
    }

    private static Mob foe(ServerLevel end, double x, double z) {
        Mob f = FilmTour.bring(end, "minecraft:husk", ",NoAI:1b,Silent:1b", x, z, 180);
        f.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400);
        f.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
        f.setHealth(400);
        return f;
    }

    /** Asleep under a ceiling three blocks up, as in a city's top room; somebody comes in, and it wakes, stooped, and fights. */
    private static void custodianHall(ServerLevel end, VisualPassTour.Sink sink) {
        String n = "film-custodian-hall";
        var c = new Custodian[1];
        sink.add(n + "-set", List.of("tick rate 20", FilmTour.END + "tp @s " + (X + 0.5) + " " + Y + " " + (Z - 5.5) + " 0 4"), 60, () -> {
            FilmTour.cut();
            FilmTour.strike(end);
            FilmTour.build(end, FilmTour.Set.FLOOR);
            for (BlockPos p : BlockPos.betweenClosed(X - 7, Y - 1, Z - 7, X + 7, Y + 3, Z + 7)) {
                boolean wall = Math.abs(p.getX() - X) == 7 || Math.abs(p.getZ() - Z) == 7;
                if (p.getY() < Y || p.getY() == Y + 3) end.setBlock(p, Blocks.PURPUR_BLOCK.defaultBlockState(), 2);
                else if (wall) end.setBlock(p, Blocks.END_STONE_BRICKS.defaultBlockState(), 2);
            }
            for (int x : new int[] {-6, 6}) for (int z : new int[] {-6, 6}) end.setBlock(new BlockPos(X + x, Y, Z + z), Blocks.END_ROD.defaultBlockState(), 2);
        });
        sink.add(n + "-roll", List.of("tick rate 10"), 10, () -> {
            c[0] = (Custodian) FilmTour.bring(end, "endoverhaul:custodian", "", X + 0.5, Z + 2.5, 180);
            c[0].setRoom(new BoundingBox(X - 6, Y, Z - 6, X + 6, Y + 2, Z + 6));
            FilmTour.follow(c[0]);
        });
        sink.add(n + "-asleep", List.of(), 40, () -> FilmTour.roll("custodian-hall"));
        sink.add(n + "-wake", List.of(), 170, () -> {
            LivingEntity f = foe(end, X - 2.5, Z + 2.5);
            c[0].hurt(end.damageSources().mobAttack(f), 1);
        });
        sink.add(n + "-cut", List.of("tick rate 20"), 5, FilmTour::cut);
    }

    /** Its death: its plates drop one by one, light comes out of the gaps, it kneels and breaks, and they lie there. */
    private static void custodianFalls(ServerLevel end, VisualPassTour.Sink sink) {
        String n = "film-custodian-falls";
        var c = new Custodian[1];
        sink.add(n + "-set", List.of("tick rate 20", FilmTour.END + "tp @s " + (X + 0.5) + " " + Y + " " + (Z - 6.5) + " 0 4"), 60, () -> {
            FilmTour.cut();
            FilmTour.strike(end);
            FilmTour.build(end, FilmTour.Set.FLOOR);
        });
        sink.add(n + "-roll", List.of("tick rate 10"), 10, () -> {
            c[0] = (Custodian) FilmTour.bring(end, "endoverhaul:custodian", "", X + 0.5, Z + 0.5, 200);
            FilmTour.follow(c[0]);
        });
        sink.add(n + "-dies", List.of(), 150, () -> {
            FilmTour.roll("custodian-falls");
            c[0].hurt(end.damageSources().genericKill(), 10000);
        });
        sink.add(n + "-cut", List.of("tick rate 20"), 5, FilmTour::cut);
    }

    /** Struck in its irons: it swings its load, stamps, and draws itself in once it is badly hurt. */
    private static void yokedAnswers(ServerLevel end, VisualPassTour.Sink sink) {
        String n = "film-yoked-answers";
        var y = new Yoked[1];
        var f = new Mob[1];
        sink.add(n + "-set", List.of("tick rate 20", FilmTour.END + "tp @s " + (X - 4.5) + " " + Y + " " + (Z - 5.0) + " 0 4"), 60, () -> {
            FilmTour.cut();
            FilmTour.strike(end);
            FilmTour.build(end, FilmTour.Set.FLOOR);
        });
        sink.add(n + "-roll", List.of("tick rate 10"), 10, () -> {
            y[0] = (Yoked) FilmTour.bring(end, "endoverhaul:yoked", "", X + 0.5, Z + 0.5, 180);
            y[0].setHome(y[0].blockPosition());
            f[0] = foe(end, X + 0.5, Z - 3.2);
            FilmTour.follow(y[0]);
        });
        sink.add(n + "-stands", List.of(), 20, () -> FilmTour.roll("yoked-answers"));
        for (int i = 0; i < 2; i++) sink.add(n + "-struck" + i, List.of(), 110, () -> {
            f[0].moveTo(X + 0.5, Y, Z - 3.2);
            y[0].hurt(end.damageSources().mobAttack(f[0]), 2);
        });
        sink.add(n + "-hurt", List.of(), 80, () -> y[0].hurt(end.damageSources().mobAttack(f[0]), 60));
        sink.add(n + "-cut", List.of("tick rate 20"), 5, FilmTour::cut);
    }
}
