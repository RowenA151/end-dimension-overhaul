package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.StarfallConfig;
import io.github.rowena151.endoverhaul.skylayer.SkyGround;
import io.github.rowena151.endoverhaul.starfall.FallingStar;
import io.github.rowena151.endoverhaul.starfall.Starfall;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.Vec3;

/** Screenshot stops for Starfall (docs/11), at eye height with no night vision: the sky, a star coming down, its trail and the star where it lies, from afar and near; the same from the sky. {@code scripts/tour.sh starfall}. */
final class StarfallTour {
    private StarfallTour() {}

    private static ServerLevel end;
    private static Vec3 eye, mark, edge;
    private static FallingStar star;

    static void stops(MinecraftServer server, VisualPassTour.Sink sink) {
        end = server.getLevel(Level.END);
        sink.add("starfall-go", List.of("gamerule sendCommandFeedback false", "gamerule doDaylightCycle false", "gamerule doMobSpawning false", "gamemode creative @s",
                "effect clear @s", "endoverhaul starfall start 600"), 20, () -> {
                    Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = true);
                    place(server);
                });
        sink.add("starfall-wait", List.of(), 340, () -> look(server, mark.add(0, 40, 0)));
        for (int i = 0; i < 4; i++) sink.add("starfall-sky-" + i, List.of(), 17, () -> look(server, mark.add(0, 40, 0)));
        for (int i = 0; i < 3; i++) {
            int t = i;
            sink.add("starfall-fall-" + i, List.of(), i == 0 ? 195 : 10, () -> {
                if (t == 0) star = Starfall.drop(end, mark.add(30, StarfallConfig.top() - mark.y, 30), mark);
                look(server, mark.add(0, 16, 0));
            });
        }
        sink.add("starfall-landed", List.of(), 40, () -> look(server, mark.add(0, 10, 0)));
        sink.add("starfall-lying", List.of(), 20, () -> {
            EndOverhaul.LOGGER.info("TOUR starfall star {} landed {} at {}", star, star.landed(), star.position());
            stand(server, star.position().add(-5, 0.6, -3), star.position());
        });
        sink.add("starfall-lying-later", List.of(), 140, () -> stand(server, eye, star.position().add(0, 4, 0)));
        for (int i = 0; i < 2; i++) {
            double y = i == 0 ? 404 : 14;
            sink.add("starfall-" + (i == 0 ? "up" : "deep"), List.of("gamemode spectator @s"), i == 0 ? 120 : 160, () -> {
                Vec3 from = new Vec3(edge.x, y, edge.z);
                stand(server, from, from.add(40, y > 100 ? -12 : 8, 40));
            });
            sink.add("starfall-" + (i == 0 ? "up" : "deep") + "-star", List.of(), 22, () -> {
                Vec3 to = new Vec3(edge.x + 34, y, edge.z + 34);
                Starfall.drop(end, to.add(6, 42, 0), to);
            });
        }
        sink.add("starfall-end", List.of("endoverhaul starfall stop"), 5, () -> {});
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().get(0);
    }

    /** Finds open, even ground out from the origin, and a spot 48 blocks off on the same ground for the star. */
    private static void place(MinecraftServer server) {
        for (int k = 0; k < 400; k++) {
            int x = 900 + k % 20 * 37, z = 300 + k / 20 * 41;
            int a = ground(x, z), b = ground(x + 34, z + 34);
            if (a < 40 || b < 40 || Math.abs(a - b) > 6) continue;
            eye = new Vec3(x + 0.5, a + 1.62, z + 0.5);
            mark = new Vec3(x + 34.5, b, z + 34.5);
            boolean clear = end.clip(new net.minecraft.world.level.ClipContext(eye, mark.add(0, 1, 0), net.minecraft.world.level.ClipContext.Block.COLLIDER,
                    net.minecraft.world.level.ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty())).getType() == net.minecraft.world.phys.HitResult.Type.MISS;
            if (clear) break;
        }
        edge = eye; // open void all round, for the views from the sky and the deep
        for (int k = 0; k < 400; k++) {
            int x = 900 + k % 20 * 37, z = 300 + k / 20 * 41;
            boolean open = true;
            for (int i = 0; i < 16 && open; i++) open = ground(x - 16 + i % 4 * 32, z - 16 + i / 4 * 32) < 0;
            if (!open) continue;
            edge = new Vec3(x + 0.5, 0, z + 0.5);
            break;
        }
        EndOverhaul.LOGGER.info("TOUR starfall eye {} mark {}", eye, mark);
        look(server, mark);
    }

    private static int ground(int x, int z) {
        end.getChunk(x >> 4, z >> 4, ChunkStatus.FULL, true);
        BlockPos p = new BlockPos(x, SkyGround.height(end, net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, x, z), z);
        return end.getBlockState(p.below()).isAir() ? -99 : p.getY();
    }

    private static void look(MinecraftServer server, Vec3 at) {
        stand(server, eye, at);
    }

    private static void stand(MinecraftServer server, Vec3 from, Vec3 at) {
        Vec3 d = at.subtract(from);
        player(server).teleportTo(end, from.x, from.y - 1.62, from.z, (float) Math.toDegrees(Math.atan2(-d.x, d.z)), (float) -Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z))));
    }
}
