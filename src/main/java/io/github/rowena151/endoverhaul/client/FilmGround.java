package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * {@code scripts/film.sh edge-<entity id>}: a walker where the ground is uneven ({@link GroundFollow}): standing half over a brink with its face out,
 * aslant, along it and with its tail out, then walking up and down blocks and over slabs. {@code edgeplain-<entity id>}: the same with only its clips.
 * (The crawlers' films go up walls instead: {@link FilmTour}, {@code edge-seam}.)
 */
final class FilmGround {
    private FilmGround() {}

    private static Mob actor;
    /** Where it walks, or null to stand. */
    @Nullable private static Vec3 course;
    /** The top of the ledge. */
    private static final int HIGH = 2;

    static void stops(ServerLevel end, List<String> onlys, VisualPassTour.Sink sink) {
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            var key = BuiltInRegistries.ENTITY_TYPE.getKey(type);
            if (!key.getNamespace().equals(EndOverhaul.MODID)) continue;
            for (String kind : List.of("edge-", "edgeplain-"))
                if (onlys.stream().anyMatch(("film-" + kind + key.getPath() + "-")::startsWith))
                    if (key.getPath().equals("cluster_dragon") || key.getPath().equals("sky_dragon")) dragon(end, key.toString(), kind + key.getPath(), kind.equals("edge-"), sink);
                    else film(end, type, kind + key.getPath(), kind.equals("edge-"), sink);
        }
    }

    private static void film(ServerLevel end, EntityType<?> type, String name, boolean follows, VisualPassTour.Sink sink) {
        int x = FilmTour.X, y = FilmTour.Y, z = FilmTour.Z;
        String n = "film-" + name + "-", id = BuiltInRegistries.ENTITY_TYPE.getKey(type).toString();
        double w = type.getWidth() * (id.endsWith("tear_cube") ? 2 : 1), big = Math.max(w, type.getHeight()), back = 1.6 + 1.9 * big, out = 0.3 * w;
        sink.add(n + "set", List.of("tick rate 20", "gamemode spectator @s", at(x + 1, y + HIGH + 0.45 * big - 1.2, z + 0.5 - back)), 30, () -> {
            GroundFollow.shown = follows;
            FilmTour.cut();
            FilmTour.strike(end);
            FilmTour.build(end, FilmTour.Set.FLOOR);
            for (BlockPos p : BlockPos.betweenClosed(x - 10, y, z, x, y + HIGH - 1, z + 8)) end.setBlock(p, Blocks.END_STONE.defaultBlockState(), 2);
        });
        sink.add(n + "roll", List.of("tick rate 10"), 10, () -> {
            actor = FilmTour.bring(end, id, switch (id.substring(id.indexOf(':') + 1)) {
                case "tear_cube" -> ",Size:3,MergeCooldown:9999,DrinkCooldown:9999";
                case "threshold_keeper" -> ",Phase:1";
                case "stilled" -> ",Domain:1L";
                case "rasp" -> ",NoAI:1b,Face:1"; // it would swim or glide off
                case "shellward" -> ",Awake:1b";
                default -> "";
            }, x - 4.5, z + 1, -90);
            actor.goalSelector.removeAllGoals(g -> true);
            actor.targetSelector.removeAllGoals(g -> true);
            actor.getBrain().removeAllBehaviors();
            course = null;
            Mob walker = actor;
            walker.goalSelector.addGoal(0, new net.minecraft.world.entity.ai.goal.Goal() {
                @Override
                public boolean canUse() {
                    return course != null;
                }

                @Override
                public boolean requiresUpdateEveryTick() {
                    return true;
                }

                @Override
                public void tick() {
                    if (course == null) return;
                    if (walker instanceof net.minecraft.world.entity.animal.frog.Frog) walker.getNavigation().moveTo(course.x, course.y, course.z, 1); // it swims or follows a path
                    else walker.getMoveControl().setWantedPosition(course.x, walker.getY(), course.z, 1);
                    if (walker.horizontalCollision && walker.onGround()) walker.getJumpControl().jump();
                }
            });
            FilmTour.follow(actor);
            FilmTour.fixed = new Vec3(x + 1, y + HIGH + 0.35 * big, z + 1);
            stand(x + 1 + out, y + HIGH, z + 0.5 + 0.5 * w, -90);
        });
        sink.add(n + "out", List.of(), 80, () -> FilmTour.roll(name));
        sink.add(n + "aslant", List.of(), 50, () -> stand(x + 1 + out, y + HIGH, z + 0.5 + 0.5 * w, -130));
        sink.add(n + "along", List.of(), 50, () -> stand(x + 1 + out, y + HIGH, z + 0.5 + 0.5 * w, 180));
        sink.add(n + "tail", List.of(), 50, () -> stand(x + 1 + 0.5 * out, y + HIGH, z + 0.5 + 0.5 * w, 90));
        // over blocks one high, then slabs
        sink.add(n + "steps", List.of(at(x + 1.5, y + 1.3 + 0.6 * big - 1.2, z - 0.8 - back)), 8, () -> {
            for (BlockPos p : BlockPos.betweenClosed(x - 10, y, z, x + 10, y + HIGH - 1, z + 8)) {
                int dx = p.getX() - x, dy = p.getY() - y;
                end.setBlock(p, (dy == 0 && dx >= -2 && dx <= 0 ? Blocks.END_STONE : dy == 0 && dx >= 3 && dx <= 5 || dy == 1 && dx == -1 ? Blocks.PURPUR_SLAB : Blocks.AIR).defaultBlockState(), 2);
            }
            stand(x - 2.6 - 0.6 * w, y, z + 0.5 + 0.5 * w, -90);
            FilmTour.follow(actor);
        });
        sink.add(n + "over", List.of(), 170, () -> course = new Vec3(x + 6.5 + w, y, z + 0.5 + 0.5 * w));
        sink.add(n + "sideslab", List.of(), 50, () -> stand(x + 3 - 0.25 * w, y + 0.5, z + 1, 180));
        sink.add(n + "cut", List.of("tick rate 20"), 5, () -> {
            FilmTour.cut();
            FilmTour.fixed = null;
            GroundFollow.shown = true;
        });
    }

    private static Vec3 perch;
    private static float faces;
    private static boolean held;

    /** A grown dragon at rest: its forefeet over a ledge two high, that ledge under one side, and on ground with steps and holes. */
    private static void dragon(ServerLevel end, String id, String name, boolean follows, VisualPassTour.Sink sink) {
        int x = FilmTour.X, y = FilmTour.Y, z = FilmTour.Z + 8;
        String n = "film-" + name + "-";
        Runnable flat = () -> {
            for (BlockPos p : BlockPos.betweenClosed(x - 14, y, z - 9, x + 14, y + 12, z + 14)) end.setBlock(p, (p.getX() <= x && p.getY() < y + HIGH ? Blocks.END_STONE : Blocks.AIR).defaultBlockState(), 2);
        };
        sink.add(n + "set", List.of("tick rate 20", "gamemode spectator @s", at(x + 2, y + 2, z - 13)), 40, () -> {
            GroundFollow.shown = follows;
            FilmTour.cut();
            FilmTour.strike(end);
            FilmTour.build(end, FilmTour.Set.FLOOR);
            flat.run();
        });
        sink.add(n + "roll", List.of("tick rate 10"), 60, () -> {
            actor = FilmTour.bring(end, id, id.endsWith("cluster_dragon") ? ",Cell:987654321L,AgeStep:-1" : "", x + 1, z, -90);
            perch = new Vec3(x + 1, y + HIGH, z);
            faces = -90;
            if (actor instanceof io.github.rowena151.endoverhaul.skylife.SkyDragon d) {
                d.keepTo(BlockPos.containing(perch), 0);
                d.sitForTests();
            }
            if (!held) net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.tick.LevelTickEvent.Post e) -> {
                if (perch == null || actor.isRemoved() || e.getLevel() != actor.level()) return;
                actor.setPos(perch);
                actor.setYRot(actor instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragon ? faces + 180 : faces);
                actor.yBodyRot = actor.getYRot();
                actor.setDeltaMovement(Vec3.ZERO);
                var sits = net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.SITTING_SCANNING;
                if (actor instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragon d && d.getPhaseManager().getCurrentPhase().getPhase() != sits) d.getPhaseManager().setPhase(sits);
            });
            held = true;
            FilmTour.follow(actor);
            FilmTour.fixed = new Vec3(x + 1, y + HIGH + 1.5, z);
        });
        sink.add(n + "out", List.of(), 70, () -> FilmTour.roll(name));
        sink.add(n + "along", List.of(), 70, () -> faces = 180);
        sink.add(n + "rough", List.of(), 70, () -> {
            for (BlockPos p : BlockPos.betweenClosed(x - 14, y, z - 9, x + 14, y + HIGH, z + 14)) {
                int up = p.getY() - y, h = Math.floorMod(p.getX() / 2 * 5 + p.getZ() / 2 * 3, 7);
                end.setBlock(p, (up < HIGH - (h == 0 ? 1 : 0) ? Blocks.END_STONE : up == HIGH && h == 3 ? Blocks.PURPUR_SLAB : Blocks.AIR).defaultBlockState(), 2);
            }
            faces = -120;
        });
        sink.add(n + "cut", List.of("tick rate 20"), 5, () -> {
            perch = null;
            FilmTour.cut();
            FilmTour.fixed = null;
            GroundFollow.shown = true;
            flat.run();
            actor.discard();
        });
    }

    private static String at(double x, double y, double z) {
        return FilmTour.END + "tp @s " + x + " " + y + " " + z + " 0 6";
    }

    private static void stand(double x, double y, double z, float yaw) {
        course = null;
        actor.getNavigation().stop();
        actor.getMoveControl().setWantedPosition(x, y, z, 0);
        actor.setDeltaMovement(Vec3.ZERO);
        actor.moveTo(x, y, z, yaw, 0);
        actor.setYBodyRot(yaw);
        actor.setYHeadRot(yaw);
    }
}
