package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.command.LocateDoorways;
import io.github.rowena151.endoverhaul.config.DungeonConfig;
import io.github.rowena151.endoverhaul.dungeon.TrialCoreBlockEntity;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModDeadLattice;
import io.github.rowena151.endoverhaul.registry.ModStray;
import io.github.rowena151.endoverhaul.stray.StrayHalls;
import io.github.rowena151.endoverhaul.stray.StrayLayout;
import io.github.rowena151.endoverhaul.worldgen.CaveBiomeDensity;
import java.util.List;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;

/** The stray doorways and the halls behind them, without night vision ({@code scripts/tour.sh stray}, or {@code stray-grotto}, {@code stray-crystal} ...). */
final class StrayTour {
    private StrayTour() {}

    private static LocateDoorways.Place place;
    private static BlockPos foot, middle;
    private static StrayLayout.Plan plan;

    static void stops(MinecraftServer server, List<String> onlys, VisualPassTour.Sink sink) {
        ServerLevel end = server.getLevel(Level.END), dl = server.getLevel(ModDeadLattice.DEAD_LATTICE);
        ClusterLattice lat = EndLattice.get(server);
        sink.add("stray-go", List.of("tick unfreeze", "gamerule sendCommandFeedback false", "gamerule doMobSpawning false", "gamemode spectator @s", "effect clear @s"), 40, () -> Minecraft.getInstance().execute(() -> {
            Minecraft.getInstance().options.hideGui = true;
            Minecraft.getInstance().options.setCameraType(CameraType.FIRST_PERSON);
        }));
        for (String kind : List.of("grotto", "crystal", "lantern", "heart", "breach")) {
            String n = "stray-" + kind;
            if (onlys.stream().noneMatch(o -> o.startsWith(n) || n.startsWith(o))) continue;
            sink.add(n + "-find", List.of(), 200, () -> {
                Cluster c0 = lat.cluster(0, 0);
                int e = lat.settings().endScale();
                place = LocateDoorways.find(CaveBiomeDensity.sites(lat), new BlockPos(c0.centerX() * e, 80, c0.centerZ() * e), 16000, Integer.MAX_VALUE).stream()
                        .filter(p -> p.site().kind().id().contains(kind)).findFirst().orElse(null);
                foot = null;
                if (place == null) return;
                end.getChunk(place.pos());
                for (int y = place.pos().getY() - 7; y <= place.pos().getY() + 7 && foot == null; y++) if (end.getBlockState(place.pos().atY(y)).is(ModStray.STRAY_DOOR.get())) foot = place.pos().atY(y);
                EndOverhaul.LOGGER.info("TOUR stray {} doorway at {}", kind, foot);
                if (foot != null) before(server, end, 7, 0.8, 1.5);
            });
            sink.add(n + "-door", List.of(), 60, () -> {
                if (foot != null) before(server, end, 5.5, 0.6, 1.2);
            });
            sink.add(n + "-side", List.of(), 60, () -> {
                if (foot != null) before(server, end, 6, 2.5, 4);
            });
            sink.add(n + "-start", List.of(), 160, () -> {
                if (foot == null) return;
                StrayHalls.enter(end, player(server), foot);
                StrayHalls.Halls halls = StrayHalls.halls(server);
                for (int i = 0; i < halls.count(); i++) if (halls.hall(i).door().equals(foot)) {
                    middle = halls.middle(i);
                    plan = halls.hall(i).plan();
                    EndOverhaul.LOGGER.info("TOUR stray {} hall {}", kind, plan.rooms());
                }
                StrayLayout.Spot s = plan.arrival(0);
                eye(server, dl, s.x(), s.y() + 1.62, s.z() - 0.5, 0.5, 1.8, 6);
            });
            for (int i = 1; i <= 2; i++) {
                int way = i;
                sink.add(n + "-room" + i, List.of(), 60, () -> {
                    if (foot != null && way < plan.arena()) room(server, dl, way, 3);
                });
                sink.add(n + "-in" + i, List.of(), 60, () -> {
                    if (foot != null && way < plan.arena()) from(server, dl, way);
                });
                sink.add(n + "-store" + i, List.of(), 60, () -> {
                    if (foot != null && plan.lastArena() + way < plan.rooms().size()) inside(server, dl, plan.rooms().get(plan.lastArena() + way));
                });
            }
            sink.add(n + "-edge", List.of(), 60, () -> {
                if (foot == null) return;
                StrayLayout.Room r = plan.rooms().get(plan.arena() - 1);
                BlockPos c = middle.offset(r.x(), r.y(), r.z());
                for (BlockPos q : BlockPos.betweenClosed(c.offset(-r.r(), 2, -r.r()), c.offset(r.r(), 5, r.r())))
                    if (dl.getBlockState(q).is(net.minecraft.world.level.block.Blocks.SCULK)) {
                        double x = q.getX() - middle.getX(), y = q.getY() - middle.getY(), z = q.getZ() - middle.getZ(), d = Math.hypot(x - r.x(), z - r.z());
                        eye(server, dl, x - (x - r.x()) / d * 5, y + 1.2, z - (z - r.z()) / d * 5, x + 0.5, y, z + 0.5);
                        return;
                    }
            });
            sink.add(n + "-over", List.of(), 100, () -> eye(server, dl, -40, 34, -30, 4, -6, 48));
            sink.add(n + "-arena", List.of(), 100, () -> {
                if (foot != null) room(server, dl, plan.arena(), 6);
            });
            sink.add(n + "-inarena", List.of(), 60, () -> {
                if (foot != null) from(server, dl, plan.arena());
            });
            sink.add(n + "-fight", List.of(), DungeonConfig.arriveWarnTicks() + 70, () -> {
                if (foot == null) return;
                StrayLayout.Room a = plan.rooms().get(plan.arena());
                player(server).setGameMode(GameType.CREATIVE);
                player(server).getAbilities().flying = true;
                player(server).onUpdateAbilities();
                eye(server, dl, a.x() + 7, a.y() + 5, a.z() - 7.5, a.x(), a.y() + 1, a.z() + 1);
                if (dl.getBlockEntity(middle.offset(a.x(), a.y() + 1, a.z())) instanceof TrialCoreBlockEntity be)
                    EndOverhaul.LOGGER.info("TOUR stray fight started {}", be.tryStart(player(server), ItemStack.EMPTY));
            });
            sink.add(n + "-done", List.of("gamemode spectator @s"), 5, () -> {
                if (foot == null) return;
                StrayLayout.Room a = plan.rooms().get(plan.arena());
                if (dl.getBlockEntity(middle.offset(a.x(), a.y() + 1, a.z())) instanceof TrialCoreBlockEntity be) be.liveMobs().forEach(net.minecraft.world.entity.Entity::discard);
            });
        }
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().get(0);
    }

    /** From in front of the doorway, looking at it. */
    private static void before(MinecraftServer server, ServerLevel end, double out, double up, double side) {
        var f = place.door().face();
        var r = f.getClockWise();
        aim(server, end, foot.getX() + 0.5 + f.getStepX() * out + r.getStepX() * side, foot.getY() + 1 + up, foot.getZ() + 0.5 + f.getStepZ() * out + r.getStepZ() * side,
                foot.getX() + 0.5, foot.getY() + 1.6, foot.getZ() + 0.5);
    }

    private static void room(MinecraftServer server, ServerLevel dl, int i, double back) {
        if (foot == null) return;
        StrayLayout.Room r = plan.rooms().get(i);
        eye(server, dl, r.x() + 2.5, r.y() + (r.kind() == StrayLayout.Kind.ARENA ? 4.5 : 7), r.z() - r.r() - back, r.x() + 0.5, r.y() + 1, r.z() + 2);
    }

    /** What someone who has just come into a room sees. */
    private static void from(MinecraftServer server, ServerLevel dl, int i) {
        StrayLayout.Spot s = plan.arrival(i);
        eye(server, dl, s.x(), s.y() + 1.62, s.z(), s.x(), s.y() + 3.4, s.z() + 8);
    }

    /** A side room, from beside the door it is entered by. */
    private static void inside(MinecraftServer server, ServerLevel dl, StrayLayout.Room r) {
        eye(server, dl, r.x() + 0.5, r.y() + 3.2, r.z() - 2.5, r.x() + 0.5, r.y() + 0.8, r.z() + 3);
    }

    /** As {@link #aim}, from the hall's middle. */
    private static void eye(MinecraftServer server, ServerLevel dl, double x, double y, double z, double fx, double fy, double fz) {
        if (foot != null) aim(server, dl, middle.getX() + x, middle.getY() + y, middle.getZ() + z, middle.getX() + fx, middle.getY() + fy, middle.getZ() + fz);
    }

    private static void aim(MinecraftServer server, ServerLevel level, double x, double y, double z, double fx, double fy, double fz) {
        double dx = fx - x, dy = fy - y, dz = fz - z;
        player(server).teleportTo(level, x, y - 1.62, z, (float) Math.toDegrees(Math.atan2(-dx, dz)), (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))));
    }
}
