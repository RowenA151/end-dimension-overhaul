package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.SkyConfig;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Dev-only stress flight for chunk mods ({@code scripts/dh-check.sh}): a creative-speed flight over End nobody has
 * generated yet, so Distant Horizons' distant generator and C2ME's parallel one both run our world gen round the player.
 */
final class DistantTour {
    private DistantTour() {}

    /** Blocks a tick, a rocket-boosted elytra's pace. */
    private static final double SPEED = 1.7;

    static void stops(MinecraftServer server, String only, VisualPassTour.Sink sink) {
        sink.add("distant-go", List.of("gamerule sendCommandFeedback false", "gamemode spectator @s",
                "effect give @s minecraft:night_vision infinite 0 true", "execute in minecraft:the_end run tp @s 0 160 0 -90 15"), 200, null);
        if (only.startsWith("distant-stand")) { // one long look: does the far land stand past the chunks?
            sink.add("distant-stand-go", List.of("gamerule sendCommandFeedback false", "gamemode spectator @s",
                    "execute in minecraft:the_end run tp @s 3850 150 3450 -45 12"), 1600, null);
            sink.add("distant-stand-out", List.of("execute in minecraft:the_end run tp @s 3850 150 3450 135 12"), 200, null);
            sink.add("distant-stand-sky", List.of("execute in minecraft:the_end run tp @s 3850 330 3450 -45 25"), 300, null);
            return;
        }
        if (only.startsWith("distant-shot")) { // the far land by eye: ground, open air, high, over the veil, deep
            String at = "execute in minecraft:the_end run tp @s 3850 ";
            sink.add("distant-shot-air", List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "effect clear @s", at + "150 3450 -45 8"), 500,
                    () -> net.minecraft.client.Minecraft.getInstance().execute(() -> net.minecraft.client.Minecraft.getInstance().options.hideGui = true));
            sink.add("distant-shot-west", List.of(at + "150 3450 90 8"), 60, null);
            sink.add("distant-shot-ground", List.of("execute in minecraft:the_end positioned 3960 0 3560 positioned over world_surface run tp @s ~ ~2 ~ 135 0"), 200, null);
            sink.add("distant-shot-ground-out", List.of("execute in minecraft:the_end positioned 3960 0 3560 positioned over world_surface run tp @s ~ ~2 ~ -45 0"), 60, null);
            sink.add("distant-shot-high", List.of(at + "240 3450 -45 22"), 160, null);
            sink.add("distant-shot-down", List.of(at + "240 3450 135 50"), 60, null);
            sink.add("distant-shot-sky", List.of(at + "420 3450 -45 12"), 200, null);
            sink.add("distant-shot-sky-west", List.of(at + "420 3450 90 12"), 60, null);
            sink.add("distant-shot-deep", List.of(at + "-30 3450 -45 0"), 200, null);
            return;
        }
        if (only.startsWith("distant-look")) { // the far land against our own effects: the void sea, the storm, both veils and the deep's fog
            String at = "execute in minecraft:the_end run tp @s 3850 ";
            sink.add("distant-look-go", List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "effect clear @s", at + "150 3450 -45 12"), 1500,
                    () -> net.minecraft.client.Minecraft.getInstance().execute(() -> net.minecraft.client.Minecraft.getInstance().options.hideGui = true));
            sink.add("distant-look-high", List.of(at + "240 3450 -45 22"), 100, null);
            sink.add("distant-look-out", List.of(at + "240 3450 135 22"), 100, null);
            sink.add("distant-look-up", List.of(at + "150 3450 -45 -30"), 100, null);
            sink.add("distant-look-band", List.of(at + (SkyConfig.veilY() - 6) + " 3450 -45 0"), 100, null);
            sink.add("distant-look-sky", List.of(at + "420 3450 -45 20"), 100, null);
            sink.add("distant-look-deep", List.of(at + "-30 3450 -45 0"), 160, null);
            sink.add("distant-look-deep-up", List.of(at + "-30 3450 135 -20"), 100, null);
            // sky islands past the loaded chunks, from the ground: none may show
            sink.add("distant-look-under", List.of("execute in minecraft:the_end run tp @s 3494 150 3350 180 -50"), 900, null);
            return;
        }
        if (only.startsWith("distant-spot")) { // the places a real card was slowest at, or saw our fog wrong under a pack (Rowen's desktop, 2026-12-23)
            String at = "execute in minecraft:the_end run tp @s ";
            sink.add("distant-spot-wastes", List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "effect clear @s", at + "3850 80 3450 -45 30"), 500,
                    () -> net.minecraft.client.Minecraft.getInstance().execute(() -> net.minecraft.client.Minecraft.getInstance().options.hideGui = true));
            sink.add("distant-spot-wastes-back", List.of(at + "3850 80 3450 135 30"), 60, null);
            sink.add("distant-spot-under", List.of(at + "3873 47 3499 0 15"), 120, null);
            sink.add("distant-spot-under-high", List.of(at + "3873 60 3499 0 15"), 60, null);
            sink.add("distant-spot-under-low", List.of(at + "3873 34 3499 0 15"), 60, null);
            sink.add("distant-spot-deep", List.of(at + "3850 20 3450 -45 30"), 120, null);
            return;
        }
        if (only.startsWith("distant-lamps")) { // each biome and structure once: how many lamps a tracing pack has there (LampCount)
            lamps(server, sink);
            return;
        }
        if (only.startsWith("distant-quit")) {
            quit(sink);
            return;
        }
        // The main island's edge, then two stretches far apart: each starts on fresh ground and flies on over more of it.
        int[][] from = {{1000, 0, 0}, {-9000, 5000, 90}, {21000, -17000, 180}};
        for (int i = 0; i < from.length; i++) {
            int[] f = from[i];
            double dx = -Math.sin(Math.toRadians(f[2])) * SPEED, dz = Math.cos(Math.toRadians(f[2])) * SPEED;
            sink.add("distant-start-" + i, List.of("execute in minecraft:the_end run tp @s " + f[0] + " 170 " + f[1] + " " + f[2] + " 20"), 200, null);
            sink.add("distant-fly-" + i, List.of(), 300, () -> ClientTour.eachTick(() -> {
                var p = server.getPlayerList().getPlayers().get(0);
                var end = server.getLevel(Level.END);
                p.teleportTo(end, p.getX() + dx, p.getY(), p.getZ() + dz, f[2], 20);
            }));
            sink.add("distant-rest-" + i, List.of(), 700, null);
        }
        quit(sink);
    }

    private static void lamps(MinecraftServer server, VisualPassTour.Sink sink) {
        var end = server.getLevel(Level.END);
        sink.add("distant-lamps-go", List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "effect clear @s"), 20, null);
        var biomes = end.getChunkSource().getGenerator().getBiomeSource().possibleBiomes();
        for (var biome : biomes) {
            var id = biome.unwrapKey().orElseThrow().location();
            if (id.getNamespace().equals(EndOverhaul.MODID)) spot(server, sink, id.getPath(), () -> {
                var at = end.findClosestBiome3d(b -> b.equals(biome), new BlockPos(3000, 60, 3000), 6400, 32, 32);
                return at == null ? null : at.getFirst();
            });
        }
        server.registryAccess().registryOrThrow(Registries.STRUCTURE).holders().forEach(s -> {
            var id = s.key().location();
            if (id.getNamespace().equals(EndOverhaul.MODID) || id.getPath().equals("end_city")) spot(server, sink, id.getPath(), () -> {
                var at = end.getChunkSource().getGenerator().findNearestMapStructure(end, HolderSet.direct(s), new BlockPos(3000, 60, 3000), 60, false);
                return at == null ? null : new BlockPos(at.getFirst().getX(), 90, at.getFirst().getZ());
            });
        });
    }

    private static void spot(MinecraftServer server, VisualPassTour.Sink sink, String name, Supplier<BlockPos> find) {
        sink.add("distant-lamps-" + name, List.of(), 240, () -> {
            BlockPos at = find.get();
            if (at == null) {
                EndOverhaul.LOGGER.info("TOUR LAMPS no {} near", name);
                return;
            }
            server.getPlayerList().getPlayers().get(0).teleportTo(server.getLevel(Level.END), at.getX() + 0.5, at.getY() + 6, at.getZ() + 0.5, -45, 25);
        });
        sink.add("distant-lamps-" + name + "-most", List.of(), 160, () -> { // and a look at where most of them stand
            BlockPos most = LampCount.thickest;
            if (most != null) lookAt(server.getPlayerList().getPlayers().get(0), Vec3.atCenterOf(most));
        });
    }

    /** Puts the player 26 blocks from a place, on the side with the most open air in between. */
    private static void lookAt(ServerPlayer p, Vec3 to) {
        Vec3 best = null;
        double open = -1;
        for (int i = 0; i < 48; i++) {
            Vec3 way = Vec3.directionFromRotation((i / 16) * 25, i % 16 * 22.5F).scale(-26);
            Vec3 from = to.add(way);
            var hit = p.level().clip(new ClipContext(from, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p));
            double free = p.level().getBlockState(BlockPos.containing(from)).isAir() ? hit.getLocation().distanceTo(from) : 0;
            if (free > open) {
                open = free;
                best = from;
            }
        }
        Vec3 d = to.subtract(best);
        float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z)), pitch = (float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance()));
        EndOverhaul.LOGGER.info("TOUR LAMPS look: /execute in minecraft:the_end run tp @s {} {} {} {} {}", (int) best.x, (int) best.y, (int) best.z, (int) yaw, (int) pitch);
        p.teleportTo((ServerLevel) p.level(), (int) best.x, (int) best.y, (int) best.z, (int) yaw, (int) pitch);
    }

    /** Leaves with the land round the player half made: the world must still save and close. Fails the run if it hasn't in 90 s. */
    private static void quit(VisualPassTour.Sink sink) {
        sink.add("distant-quit-go", List.of("gamemode spectator @s", "execute in minecraft:the_end run tp @s 30000 170 9000 0 20"), 60, null);
        sink.add("distant-quit-on", List.of("execute in minecraft:the_end run tp @s 34000 170 9000 0 20"), 30, () -> {
            Thread watch = new Thread(() -> {
                try {
                    Thread.sleep(90_000);
                } catch (InterruptedException e) {
                    return;
                }
                EndOverhaul.LOGGER.error("DISTANT the world never closed");
                Runtime.getRuntime().halt(1);
            }, "distant-quit-watch");
            watch.setDaemon(true); // a clean exit doesn't wait for it
            watch.start();
        });
    }
}
