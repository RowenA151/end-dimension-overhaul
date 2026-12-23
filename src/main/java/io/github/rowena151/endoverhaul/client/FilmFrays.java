package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.combat.SwingGoal;
import io.github.rowena151.endoverhaul.custodian.Custodian;
import io.github.rowena151.endoverhaul.crawler.SeamCrawler;
import io.github.rowena151.endoverhaul.fray.Feuds;
import io.github.rowena151.endoverhaul.fray.Frays;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.entity.projectile.ShulkerBullet;
import net.minecraft.world.phys.Vec3;

/**
 * The End's creatures turned on each other (fray/Frays), a player's set-ups with a villager in the player's place:
 * {@code scripts/film.sh fray-bullet fray-dodge fray-bowl fray-herd fray-custodian fray-side fray-quarrel fray-cube fray-house}.
 */
final class FilmFrays {
    private FilmFrays() {}

    private static final int X = FilmTour.X, Y = FilmTour.Y, Z = FilmTour.Z;
    private static final String STURDY = ",Health:300f,attributes:[{id:\"minecraft:generic.max_health\",base:300}]", YOU = ",NoAI:1b,Health:1000f,attributes:[{id:\"minecraft:generic.max_health\",base:1000}]";

    /** @param roll puts the creatures there  @param when from {@code beat} ticks later it waits for this (40 ticks at most)  @param act then "you" do this  @param ticks how long it films from there */
    private record Scene(String name, double dist, double eye, Consumer<Mob[]> roll, int beat, Predicate<Mob[]> when, Consumer<Mob[]> act, int ticks) {
        Scene(String name, double dist, double eye, Consumer<Mob[]> roll, int beat, Consumer<Mob[]> act, int ticks) {
            this(name, dist, eye, roll, beat, m -> true, act, ticks);
        }
    }

    static void stops(ServerLevel end, List<String> onlys, VisualPassTour.Sink sink) {
        List<Scene> scenes = List.of(
                // A bullet on its way to you finds the Crawler behind you.
                new Scene("bullet", 9, 2.2, m -> {
                    m[0] = FilmTour.bring(end, "minecraft:shulker", STURDY, X + 5.5, Z + 2.5, 0);
                    m[1] = FilmTour.bring(end, "endoverhaul:seam_crawler", STURDY, X - 1.5, Z + 2.5, -90);
                    m[2] = FilmTour.bring(end, "minecraft:villager", YOU, X + 0.8, Z + 2.5, -90);
                }, 6, m -> {
                    m[2].moveTo(X + 0.8, Y, Z + 7.5, 180, 0);
                    ShulkerBullet b = new ShulkerBullet(end, (Shulker) m[0], m[1], Direction.Axis.Y);
                    b.moveTo(m[0].getX() - 1.2, Y + 0.6, m[0].getZ(), 0, 0);
                    end.addFreshEntity(b);
                }, 560),
                // A Peeled's blow at you, and you step out from in front of a Stilled.
                new Scene("dodge", 8, 1.9, m -> {
                    m[0] = FilmTour.bring(end, "endoverhaul:peeled", STURDY, X - 1.9, Z + 2.5, -90);
                    m[1] = FilmTour.bring(end, "endoverhaul:stilled", STURDY.replace(",Health", ",Domain:1L,Health"), X + 0.6, Z + 2.5, 90);
                    m[2] = FilmTour.bring(end, "minecraft:villager", YOU, X - 0.6, Z + 2.5, 90);
                    m[0].setTarget(m[2]);
                }, 2, m -> m[0].goalSelector.getAvailableGoals().stream().anyMatch(g -> g.getGoal() instanceof SwingGoal s && s.committed()),
                        m -> m[2].moveTo(X - 0.6, Y, Z + 7.5, 180, 0), 420),
                // A Shellless Shulker knocked into a Peeled.
                new Scene("bowl", 9, 1.9, m -> {
                    m[0] = FilmTour.bring(end, "endoverhaul:shellless_shulker", STURDY, X - 2.5, Z + 2.5, -90);
                    m[1] = FilmTour.bring(end, "endoverhaul:peeled", STURDY, X + 0.6, Z + 2.5, 90);
                    m[2] = FilmTour.bring(end, "minecraft:villager", YOU, X - 4.5, Z + 2.5, -90);
                }, 5, m -> {
                    m[2].swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                    m[0].hurt(end.damageSources().generic(), 1);
                    m[0].knockback(1.5, -1, 0);
                }, 360),
                // A Crawler that bit a Grazer has the herd on it.
                new Scene("herd", 12, 2.6, m -> {
                    for (int i = 0; i < 3; i++) m[i] = FilmTour.bring(end, "endoverhaul:breath_grazer", "", X - 3.5, Z + 0.5 + 2.2 * i, -90);
                    m[3] = FilmTour.bring(end, "endoverhaul:peeled", STURDY, X + 3.5, Z + 2.5, 90);
                }, 20, m -> m[1].hurt(end.damageSources().mobAttack(m[3]), 1), 460),
                // A Custodian with a Peeled on its hands.
                new Scene("custodian", 10, 2.4, m -> {
                    m[0] = FilmTour.bring(end, "endoverhaul:custodian", "", X - 2.5, Z + 2.5, -90);
                    ((Custodian) m[0]).setHome(m[0].blockPosition());
                    m[1] = FilmTour.bring(end, "endoverhaul:peeled", STURDY, X + 2.5, Z + 2.5, 90);
                }, 14, m -> Frays.setOn(m[1], m[0], null), 460),
                // A Peeled struck a Crawler, and has its fellows on it.
                new Scene("side", 11, 2.6, m -> {
                    m[0] = FilmTour.bring(end, "endoverhaul:peeled", STURDY, X + 3.0, Z + 2.5, 90);
                    m[1] = FilmTour.bring(end, "endoverhaul:chime_crawler", STURDY, X - 0.5, Z + 2.5, -90);
                    m[2] = FilmTour.bring(end, "endoverhaul:seam_crawler", STURDY, X - 4.0, Z + 5.0, -90);
                    m[3] = FilmTour.bring(end, "endoverhaul:chainbound_crawler", STURDY, X - 4.0, Z + 0.5, -90);
                }, 20, m -> m[1].hurt(end.damageSources().mobAttack(m[0]), 1), 460),
                // Quarrels: they face each other, fight, and one gives way.
                quarrel(end, "quarrel", "endoverhaul:shellless_shulker", "", "minecraft:enderman", ""),
                quarrel(end, "cube", "minecraft:enderman", "", "endoverhaul:tear_cube", ",Size:3"),
                quarrel(end, "house", "endoverhaul:knucklebone", "", "minecraft:enderman", ""));
        for (Scene s : scenes) if (onlys.stream().anyMatch(o -> ("film-fray-" + s.name() + "-").startsWith(o))) scene(end, s, sink);
    }

    private static Scene quarrel(ServerLevel end, String name, String one, String nbt, String other, String nbtToo) {
        return new Scene(name, 9, 2.0, m -> {
            m[0] = FilmTour.bring(end, one, nbt, X - 1.8, Z + 2.5, -90);
            m[1] = FilmTour.bring(end, other, nbtToo, X + 2.2, Z + 2.5, 90);
        }, 14, m -> Feuds.square((net.minecraft.world.entity.PathfinderMob) m[0], m[1]), 620);
    }

    private static void scene(ServerLevel end, Scene s, VisualPassTour.Sink sink) {
        String n = "film-fray-" + s.name() + "-";
        Mob[] m = new Mob[4];
        sink.add(n + "set", List.of("tick rate 20", "difficulty normal", FilmTour.END + "tp @s " + (X + 0.5) + " " + (Y + s.eye() - 1.62 + 1) + " " + (Z + 2.5 - s.dist()) + " 0 8"), 30, () -> FilmHerds.stage(end, 9));
        sink.add(n + "roll", List.of("tick rate 10"), s.beat(), () -> {
            FilmTour.fixed = new Vec3(X + 0.5, Y + 1.0, Z + 2.5);
            s.roll().accept(m);
            if (m[1] instanceof SeamCrawler c) c.setPounceCooldown(s.beat() + 40);
            FilmTour.roll("fray-" + s.name());
        });
        boolean[] done = {false};
        for (int i = 0; i <= 40; i++) {
            boolean last = i == 40;
            sink.add(n + "act" + i, List.of(), last ? s.ticks() : 1, () -> {
                if (done[0] || !last && !s.when().test(m)) return;
                done[0] = true;
                s.act().accept(m);
            });
        }
        FilmHerds.end(n, sink);
    }
}
