package io.github.rowena151.endoverhaul.client;

import java.util.ArrayList;
import java.util.List;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.anim.GaitController;
import io.github.rowena151.endoverhaul.brewer.EndBrewer;
import io.github.rowena151.endoverhaul.brewer.Overfull;
import io.github.rowena151.endoverhaul.registry.ModSling;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Films walkers where their legs find no ground (anim/GaitController): knocked back, lifted and dropped, in a tank of water, sat in boats; then dazzled. */
final class FilmFooting {
    private FilmFooting() {}

    private record Lot(String name, double dist, List<String> mobs) {}

    private static final List<Lot> LOTS = List.of(
            new Lot("footing-small", 8, List.of("scutter", "shardmole", "shellless_shulker", "knucklebone")),
            new Lot("footing-folk", 11, List.of("stilled", "wick", "custodian", "peeled")),
            new Lot("footing-first", 8, List.of("the_first")),
            new Lot("footing-beasts", 12, List.of("yoked", "shellward", "end_brewer", "ingestor")),
            new Lot("footing-crawlers", 8, List.of("seam_crawler", "chainbound_crawler", "chime_crawler", "chorus_crawler")),
            new Lot("footing-odd", 8, List.of("end_brewer", "vaulter", "tear_frog")),
            new Lot("footing-steps", 12, List.of("scutter", "wick", "stilled", "peeled")));

    static void stops(ServerLevel end, List<String> onlys, VisualPassTour.Sink sink) {
        if (onlys.stream().anyMatch(o -> "film-throws-".startsWith(o))) throwsOf(end, sink);
        if (onlys.stream().anyMatch(o -> "film-tosses-".startsWith(o))) tossesOf(end, sink);
        for (Lot l : LOTS) if (onlys.stream().anyMatch(o -> ("film-" + l.name() + "-").startsWith(o))) film(end, l, sink);
    }

    private static String hardSturdy(String blow, boolean sturdy) {
        return sturdy && blow.equals("a hard hit") ? "a hard hit (Knockback II)" : blow;
    }

    private static final List<String> THROWN = List.of("peeled", "wick", "the_first", "stilled", "end_brewer", "overfull", "shellless_shulker", "shardmole", "scutter",
            "knucklebone", "tear_frog", "vaulter", "seam_crawler", "chainbound_crawler", "chime_crawler", "chorus_crawler", "yoked", "custodian", "ingestor", "shellward");

    /** Each walker alone, its name in the log by the frame ("FILM LABEL"): a plain hit, a sprinting one, one from behind; the heavy ones, a sprinting one with an axe. */
    private static void throwsOf(ServerLevel end, VisualPassTour.Sink sink) {
        int x = FilmTour.X, y = FilmTour.Y, z = FilmTour.Z;
        Mob[] it = new Mob[1];
        sink.add("film-throws-set", List.of("tick rate 20", "gamemode spectator @s"), 30, () -> {
            FilmTour.cut();
            FilmTour.strike(end);
            FilmTour.build(end, FilmTour.Set.FLOOR);
            FilmTour.roll("throws");
        });
        for (String mob : THROWN) {
            boolean heavy = GaitController.HEAVY.contains(mob), sturdy = mob.equals("stilled") || mob.equals("vaulter");
            double close = switch (mob) {
                case "ingestor" -> 9;
                case "yoked", "vaulter", "custodian", "the_first" -> 7;
                case "peeled", "stilled" -> 6;
                case "scutter", "chorus_crawler", "tear_frog", "shardmole", "knucklebone" -> 3;
                case "shellless_shulker", "end_brewer" -> 3.6;
                default -> 4.6;
            };
            for (String blow : heavy ? List.of("a hard hit") : List.of("a plain hit", "a hard hit", "from behind")) {
                double size = !heavy && blow.equals("a hard hit") ? Math.max(close, 4.4) : close, start = x + 0.5 + size * (heavy ? 0 : blow.equals("a hard hit") ? 0.62 : 0.3);
                String n = "film-throws-" + mob + "-" + blow.replace(' ', '_');
                sink.add(n, List.of("tick rate 10", FilmTour.END + "tp @s " + (x + 0.5) + " " + (y + 0.3 + size * 0.25) + " " + (z + 3 - size) + " 0 6"), 14, () -> {
                    if (it[0] != null) it[0].discard();
                    FilmTour.fixed = new Vec3(x + 0.5, y + size * 0.3, z + 3);
                    boolean behind = blow.equals("from behind");
                    it[0] = FilmTour.bring(end, "endoverhaul:" + (mob.equals("overfull") ? "end_brewer" : mob), "", start, FilmTour.Z + 3, behind ? 85 : -85);
                    if (it[0] instanceof EndBrewer b && mob.equals("overfull")) Overfull.wild(b, b.getRandom());
                    EndOverhaul.LOGGER.info("FILM LABEL {} {}: {}", FilmTour.frames, mob.equals("overfull") ? "Overfull Brewer" : it[0].getType().getDescription().getString(), hardSturdy(blow, sturdy));
                    it[0].goalSelector.removeAllGoals(g -> true);
                });
                sink.add(n + "-hit", List.of(), blow.equals("a hard hit") ? 46 : 30, () -> {
                    if (Math.abs(it[0].getX() - start) > 0.5) it[0].moveTo(start, y, z + 3, it[0].yBodyRot, 0); // one that wandered off
                    boolean hard = blow.equals("a hard hit"), behind = blow.equals("from behind");
                    Vec3 f = Vec3.directionFromRotation(0, it[0].yBodyRot).scale(behind ? -1 : 1);
                    it[0].hurt(end.damageSources().generic(), heavy ? 24 : hard ? 5 : 1);
                    it[0].knockback(0.4, f.x, f.z);
                    if (hard) it[0].knockback(sturdy ? 1.0 : 0.5, f.x, f.z);
                    it[0].hurtMarked = true;
                });
            }
        }
        sink.add("film-throws-cut", List.of("tick rate 20"), 5, () -> {
            FilmTour.fixed = null;
            FilmTour.cut();
        });
    }

    /** As {@link #throwsOf}, for those that fly, swim or cling; the last four in water. */
    private static final List<String> TOSSED = List.of("breath_grazer", "chorus_moth", "puffwisp", "onlooker", "void_drifter", "rasp", "skylance", "skyray", "moonfish", "gloamfish",
            "bellfish", "reedlance", "tideray", "deepwisp");

    private static void tossesOf(ServerLevel end, VisualPassTour.Sink sink) {
        int x = FilmTour.X, y = FilmTour.Y, z = FilmTour.Z;
        Mob[] it = new Mob[1];
        sink.add("film-tosses-set", List.of("tick rate 20", "gamemode spectator @s"), 80, () -> {
            FilmTour.cut();
            FilmTour.strike(end);
            FilmTour.build(end, FilmTour.Set.FLOOR);
            FilmTour.roll("tosses");
        });
        for (String mob : TOSSED) {
            boolean wet = TOSSED.indexOf(mob) >= TOSSED.indexOf("bellfish"), rasp = mob.equals("rasp");
            if (mob.equals("bellfish")) sink.add("film-tosses-pool", List.of("effect give @s night_vision infinite 0 true"), 20, () -> {
                if (it[0] != null) it[0].discard();
                for (BlockPos p : BlockPos.betweenClosed(x - 10, y, z - 5, x + 10, y + 5, z + 7)) {
                    boolean wall = p.getX() == x - 10 || p.getX() == x + 10 || p.getZ() == z - 5 || p.getZ() == z + 7;
                    end.setBlock(p, (wall ? Blocks.BARRIER : Blocks.WATER).defaultBlockState(), 2);
                }
            });
            double size = switch (mob) {
                case "void_drifter" -> 7;
                case "chorus_moth" -> 4;
                case "onlooker", "breath_grazer", "tideray", "reedlance", "rasp" -> 5.5;
                default -> 4.6;
            }, high = y + (rasp ? 0 : 2);
            for (String blow : List.of("a plain hit", "a hard hit", "from behind")) {
                double start = x + 0.5 + size * (blow.equals("a hard hit") ? 0.6 : 0.35);
                String n = "film-tosses-" + mob + "-" + blow.replace(' ', '_');
                boolean behind = blow.equals("from behind"), hard = blow.equals("a hard hit");
                sink.add(n, List.of("tick rate 10", FilmTour.END + "tp @s " + (x + 0.5) + " " + (high + 0.4) + " " + (z + 3 - size) + " 0 3"), 14, () -> {
                    if (it[0] != null) it[0].discard();
                    FilmTour.fixed = new Vec3(x + 0.5, high + 0.4, z + 3);
                    it[0] = FilmTour.bring(end, "endoverhaul:" + mob, "", start, z + 3, behind ? 85 : -85);
                    it[0].goalSelector.removeAllGoals(g -> true);
                    if (!rasp) it[0].moveTo(start, high, z + 3, behind ? 85 : -85, 0);
                    EndOverhaul.LOGGER.info("FILM LABEL {} {}: {}", FilmTour.frames, it[0].getType().getDescription().getString(), blow);
                });
                sink.add(n + "-hit", List.of(), hard ? 46 : 32, () -> {
                    if (!rasp) it[0].moveTo(start, high, z + 3, behind ? 85 : -85, 0);
                    it[0].yBodyRot = it[0].getYRot();
                    Vec3 f = Vec3.directionFromRotation(0, it[0].yBodyRot).scale(behind ? -1 : 1);
                    it[0].setDeltaMovement(Vec3.ZERO);
                    it[0].hurt(end.damageSources().generic(), 1);
                    it[0].knockback(0.4, f.x, f.z);
                    if (hard) it[0].knockback(0.5, f.x, f.z);
                    it[0].hurtMarked = true;
                });
            }
        }
        sink.add("film-tosses-cut", List.of("tick rate 20"), 5, () -> {
            FilmTour.fixed = null;
            FilmTour.cut();
        });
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
        if (l.name().equals("footing-steps")) {
            steps(end, l, sink, n, cast);
            return;
        }
        sink.add(n + "roll", List.of("tick rate 10"), 20, () -> {
            FilmTour.fixed = new Vec3(x + 0.5, y + 1.8, z + 3);
            line(end, l, cast, 95); // side on: the blow throws it back
        });
        for (int i = 0; i < 2; i++) {
            boolean first = i == 0;
            sink.add(n + "hit" + i, List.of(), 45, () -> {
                if (first) FilmTour.roll(l.name());
                for (Mob m : cast) {
                    m.invulnerableTime = 0;
                    m.hurt(end.damageSources().generic(), 1);
                    m.setDeltaMovement(m.getForward().scale(-0.32).add(0, 0.42, 0));
                    m.hurtMarked = true;
                }
            });
        }
        sink.add(n + "lift", List.of(), 110, () -> {
            for (Mob m : cast) m.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 45, 1));
        });
        sink.add(n + "wet", List.of(), 160, () -> {
            cast.forEach(Mob::discard);
            for (BlockPos p : BlockPos.betweenClosed(x - 9, y, z, x + 9, y + 5, z + 6)) {
                boolean wall = p.getX() == x - 9 || p.getX() == x + 9 || p.getZ() == z || p.getZ() == z + 6;
                if (wall || p.getY() < y + 3) end.setBlock(p, (wall ? Blocks.BARRIER : Blocks.WATER).defaultBlockState(), 2);
            }
            line(end, l, cast, 150);
        });
        sink.add(n + "boats", List.of(), 100, () -> {
            cast.forEach(Mob::discard);
            FilmTour.build(end, FilmTour.Set.FLOOR);
            line(end, l, cast, 150);
            for (Mob m : cast) {
                Boat b = new Boat(EntityType.BOAT, end);
                b.moveTo(m.getX(), y, m.getZ(), 180, 0);
                end.addFreshEntity(b);
                m.startRiding(b, true);
            }
        });
        sink.add(n + "dazzle", List.of(), 110, () -> {
            cast.forEach(m -> {
                if (m.getVehicle() != null) m.getVehicle().discard();
                m.discard();
            });
            line(end, l, cast, 150);
            for (Mob m : cast) m.addEffect(new MobEffectInstance(ModSling.DAZZLED, 80));
        });
        sink.add(n + "cut", List.of("tick rate 20"), 5, () -> {
            FilmTour.fixed = null;
            FilmTour.cut();
        });
    }

    /** They run down a flight of steps, off a wall at its foot (nobody falls on the steps, everybody does off the wall). */
    private static void steps(ServerLevel end, Lot l, VisualPassTour.Sink sink, String n, List<Mob> cast) {
        int x = FilmTour.X, y = FilmTour.Y, z = FilmTour.Z;
        sink.add(n + "roll", List.of("tick rate 10"), 10, () -> {
            FilmTour.fixed = new Vec3(x + 0.5, y + 2.5, z + 3);
            for (BlockPos p : BlockPos.betweenClosed(x - 9, y, z + 1, x + 4, y + 7, z + 8))
                if (p.getY() - y < Math.max(3, Math.min(8, x - 1 - p.getX()))) end.setBlock(p, Blocks.END_STONE_BRICKS.defaultBlockState(), 2);
            line(end, l, cast, -90);
            for (int i = 0; i < cast.size(); i++) {
                Mob m = cast.get(i);
                m.moveTo(x - 7.5 - i * 0.4, y + 8, z + 2 + i * 1.6, -90, 0);
            }
            FilmTour.roll(l.name());
        });
        for (int i = 0; i < 30; i++)
            sink.add(n + "run" + i, List.of(), 5, () -> cast.forEach(m -> m.getMoveControl().setWantedPosition(m.getX() + 4, m.getY(), m.getZ(), 1.3)));
        sink.add(n + "cut", List.of("tick rate 20"), 5, () -> {
            FilmTour.fixed = null;
            FilmTour.cut();
        });
    }

    private static void line(ServerLevel end, Lot l, List<Mob> cast, float yaw) {
        cast.clear();
        int k = l.mobs().size();
        double gap = l.dist() * 0.31;
        for (int i = 0; i < k; i++) {
            cast.add(FilmTour.bring(end, "endoverhaul:" + l.mobs().get(i), "", FilmTour.X + 0.5 + (i - (k - 1) / 2.0) * gap, FilmTour.Z + 3.5, yaw));
            if (l.name().equals("footing-odd") && cast.get(i) instanceof EndBrewer b) Overfull.wild(b, b.getRandom());
        }
    }
}
