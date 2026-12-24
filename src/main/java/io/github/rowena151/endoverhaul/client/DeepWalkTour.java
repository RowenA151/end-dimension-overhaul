package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import java.util.List;
import java.util.Random;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.Vec3;

/**
 * What a player on foot sees at spots nobody picked: random standing places in each deep and cave biome, at eye height, without
 * night vision. The other tours go to the best of a biome; this one shows what most of it is like. Run with
 * {@code scripts/tour.sh deepwalk} or {@code deepwalk-<biome>} ({@code deepwalk-hushed_shoals}); {@code ENDOVERHAUL_WALK_SPOTS} a
 * biome (4), {@code ENDOVERHAUL_WALK_ROLL} for other spots of the same world.
 */
final class DeepWalkTour {
    private DeepWalkTour() {}

    private static final List<String> BIOMES = List.of("deep_shelf", "hushed_shoals", "hanging_waters", "bone_shoals", "inverted_shelf",
            "weeping_grotto", "lantern_hollow", "crystal_hollow", "deep_breach", "heart_hollow");

    static void stops(MinecraftServer server, List<String> onlys, VisualPassTour.Sink sink) {
        ServerLevel end = server.getLevel(Level.END);
        int spots = Integer.parseInt(System.getenv().getOrDefault("ENDOVERHAUL_WALK_SPOTS", "4"));
        long roll = Long.parseLong(System.getenv().getOrDefault("ENDOVERHAUL_WALK_ROLL", "1"));
        // every stop name starts with one of the prefixes asked for, or the tour skips it
        sink.add("deepwalk-go", List.of("gamerule doDaylightCycle false", "gamemode spectator @s", "effect clear @s"), 40, () -> Minecraft.getInstance().execute(() -> {
            Minecraft.getInstance().options.hideGui = true;
            Minecraft.getInstance().options.setCameraType(CameraType.FIRST_PERSON);
        }));
        for (String biome : BIOMES) {
            String name = "deepwalk-" + biome;
            if (onlys.stream().noneMatch(o -> name.startsWith(o) || o.startsWith(name))) continue;
            Random r = new Random(end.getSeed() * 31 + roll * 7919 + biome.hashCode());
            for (int i = 0; i < spots; i++) sink.add(name + "-" + i, List.of(), 260, () -> stand(server, end, biome, r));
        }
    }

    /** Puts the player on a random floor of the biome, turned to the most open of eight ways. */
    private static void stand(MinecraftServer server, ServerLevel end, String biome, Random r) {
        var l = EndLattice.get(server);
        Cluster c0 = l.cluster(0, 0);
        int e = l.settings().endScale();
        var source = end.getChunkSource().getGenerator().getBiomeSource();
        var sampler = end.getChunkSource().randomState().sampler();
        boolean deep = BIOMES.indexOf(biome) < 4;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int loaded = 0;
        for (int t = 0; t < 400000 && loaded < 600; t++) {
            int x = c0.centerX() * e + r.nextInt(8000) - 4000, z = c0.centerZ() * e + r.nextInt(8000) - 4000;
            int y = deep ? -44 + r.nextInt(36) : biome.equals("inverted_shelf") ? -14 + r.nextInt(24) : -10 + r.nextInt(60);
            if (!source.getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(y), QuartPos.fromBlock(z), sampler).unwrapKey()
                    .map(k -> k.location().getPath().equals(biome)).orElse(false)) continue;
            ChunkAccess chunk = end.getChunk(x >> 4, z >> 4, ChunkStatus.CARVERS); // cheap; the few that will do are finished below
            loaded++;
            for (int k = 0; k < 24; k++) {
                int bx = (x & ~15) + r.nextInt(16), bz = (z & ~15) + r.nextInt(16), by = y;
                while (by > end.getMinBuildHeight() + 8 && !chunk.getBlockState(m.set(bx, by, bz)).blocksMotion()) by--;
                if (by <= end.getMinBuildHeight() + 8) continue;
                if (chunk.getBlockState(m.set(bx, by + 1, bz)).blocksMotion() || chunk.getBlockState(m.set(bx, by + 2, bz)).blocksMotion()) continue;
                if (!source.getNoiseBiome(QuartPos.fromBlock(bx), QuartPos.fromBlock(by + 2), QuartPos.fromBlock(bz), sampler).unwrapKey().map(key -> key.location().getPath().equals(biome)).orElse(false)) continue;
                if (y - by > 20) continue; // the biome's own ground, not what lies far under it
                for (int cx = -4; cx <= 4; cx++) for (int cz = -4; cz <= 4; cz++) end.getChunk((x >> 4) + cx, (z >> 4) + cz);
                if (end.getBlockState(m.set(bx, by + 1, bz)).blocksMotion() || end.getBlockState(m.set(bx, by + 2, bz)).blocksMotion()) continue;
                Vec3 eye = new Vec3(bx + 0.5, by + 1 + 1.62, bz + 0.5);
                float yaw = open(end, eye, r);
                server.getPlayerList().getPlayers().get(0).teleportTo(end, eye.x, by + 1, eye.z, yaw, 4);
                EndOverhaul.LOGGER.info("TOUR deepwalk {} at {} {} {} yaw {} ({} chunks tried)", biome, bx, by + 1, bz, yaw, loaded);
                return;
            }
        }
        EndOverhaul.LOGGER.warn("TOUR deepwalk found nowhere to stand in {}", biome);
    }

    private static float open(ServerLevel end, Vec3 eye, Random r) {
        float best = 0;
        double far = -1;
        int from = r.nextInt(8);
        for (int k = 0; k < 8; k++) {
            float yaw = ((from + k) & 7) * 45;
            Vec3 d = Vec3.directionFromRotation(4, yaw);
            double free = 0;
            while (free < 24 && !end.getBlockState(BlockPos.containing(eye.add(d.scale(free)))).blocksMotion()) free++;
            if (free > far) {
                far = free;
                best = yaw;
            }
        }
        return best;
    }
}
