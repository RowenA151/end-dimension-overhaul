package io.github.rowena151.endoverhaul.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Films walkers where their legs find no ground (anim/GaitController): lifted and dropped, in a tank of water, sat in boats. */
final class FilmFooting {
    private FilmFooting() {}

    private record Lot(String name, double dist, List<String> mobs) {}

    private static final List<Lot> LOTS = List.of(
            new Lot("footing-small", 8, List.of("scutter", "shardmole", "shellless_shulker", "knucklebone")),
            new Lot("footing-folk", 11, List.of("stilled", "wick", "custodian", "peeled")),
            new Lot("footing-first", 8, List.of("the_first")),
            new Lot("footing-beasts", 12, List.of("yoked", "shellward", "end_brewer", "ingestor")),
            new Lot("footing-crawlers", 8, List.of("seam_crawler", "chainbound_crawler", "chime_crawler", "chorus_crawler")));

    static void stops(ServerLevel end, List<String> onlys, VisualPassTour.Sink sink) {
        for (Lot l : LOTS) if (onlys.stream().anyMatch(o -> ("film-" + l.name() + "-").startsWith(o))) film(end, l, sink);
    }

    private static void film(ServerLevel end, Lot l, VisualPassTour.Sink sink) {
        int x = FilmTour.X, y = FilmTour.Y, z = FilmTour.Z;
        String n = "film-" + l.name() + "-";
        List<Mob> cast = new ArrayList<>();
        sink.add(n + "set", List.of("tick rate 20", "gamemode spectator @s", FilmTour.END + "tp @s " + (x + 0.5) + " " + (y + 0.4) + " " + (z + 3 - l.dist()) + " 0 5"), 30, () -> {
            FilmTour.cut();
            FilmTour.strike(end);
            FilmTour.build(end, FilmTour.Set.FLOOR);
        });
        sink.add(n + "roll", List.of("tick rate 10"), 20, () -> {
            FilmTour.fixed = new Vec3(x + 0.5, y + 1.8, z + 3);
            line(end, l, cast);
        });
        sink.add(n + "lift", List.of(), 110, () -> {
            FilmTour.roll(l.name());
            for (Mob m : cast) m.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 45, 1));
        });
        sink.add(n + "wet", List.of(), 160, () -> {
            cast.forEach(Mob::discard);
            for (BlockPos p : BlockPos.betweenClosed(x - 9, y, z, x + 9, y + 5, z + 6)) {
                boolean wall = p.getX() == x - 9 || p.getX() == x + 9 || p.getZ() == z || p.getZ() == z + 6;
                if (wall || p.getY() < y + 3) end.setBlock(p, (wall ? Blocks.BARRIER : Blocks.WATER).defaultBlockState(), 2);
            }
            line(end, l, cast);
        });
        sink.add(n + "boats", List.of(), 100, () -> {
            cast.forEach(Mob::discard);
            FilmTour.build(end, FilmTour.Set.FLOOR);
            line(end, l, cast);
            for (Mob m : cast) {
                Boat b = new Boat(EntityType.BOAT, end);
                b.moveTo(m.getX(), y, m.getZ(), 180, 0);
                end.addFreshEntity(b);
                m.startRiding(b, true);
            }
        });
        sink.add(n + "cut", List.of("tick rate 20"), 5, () -> {
            FilmTour.fixed = null;
            FilmTour.cut();
        });
    }

    private static void line(ServerLevel end, Lot l, List<Mob> cast) {
        cast.clear();
        int k = l.mobs().size();
        double gap = l.dist() * 0.31;
        for (int i = 0; i < k; i++)
            cast.add(FilmTour.bring(end, "endoverhaul:" + l.mobs().get(i), "", FilmTour.X + 0.5 + (i - (k - 1) / 2.0) * gap, FilmTour.Z + 3.5, 150));
    }
}
