package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * Dev-only stops for the End Cities: a Domain City, and three Decaying ones near domains marked long dead (clusters no smoke
 * check touches, so their chunks generate fresh with the current code), each from a wide angle, the far side, the
 * ground looking up, the base floor's interior and down onto the highest piece. Run with
 * {@code ENDOVERHAUL_TOUR_ONLY=st-cities} (see scripts/tour.sh).
 */
final class StructTourCities {
    private StructTourCities() {}

    private static final String END = "execute in minecraft:the_end run ";

    static void stops(MinecraftServer server, ClusterLattice l, Cluster spawn, VisualPassTour.Sink sink) {
        ServerLevel the = server.getLevel(Level.END);
        int e = l.settings().endScale();
        var city = the.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE)
                .getHolderOrThrow(net.minecraft.world.level.levelgen.structure.BuiltinStructures.END_CITY);
        int[][] cells = {{3, 0, 1}, {0, 3, 0}, {-3, -1, 0}, {2, -3, 0}};
        Set<BlockPos> seen = new HashSet<>();
        List<String> base = List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "time set noon",
                "effect give @s minecraft:night_vision infinite 0 true");
        int n = 0;
        for (int[] d : cells) {
            Cluster dead = l.cluster(spawn.cell().i() + d[0], spawn.cell().j() + d[1]);
            if (d[2] == 0) server.submit(() -> io.github.rowena151.endoverhaul.domain.DomainRegistry.get(server).setState(dead.cell(),
                    io.github.rowena151.endoverhaul.domain.DomainState.SLAIN,
                    the.getGameTime() - (io.github.rowena151.endoverhaul.config.EndOverhaulConfig.cityDecayDays() + 1) * 24000L)).join();
            var found = the.getChunkSource().getGenerator().findNearestMapStructure(the, net.minecraft.core.HolderSet.direct(city),
                    new BlockPos(dead.centerX() * e, 64, dead.centerZ() * e), 64, false);
            if (found == null || !seen.add(found.getFirst())) continue;
            var start = the.structureManager().getStartForStructure(net.minecraft.core.SectionPos.of(found.getFirst()), city.value(),
                    the.getChunk(found.getFirst().getX() >> 4, found.getFirst().getZ() >> 4, ChunkStatus.STRUCTURE_STARTS));
            if (start == null || !start.isValid()) continue;
            BoundingBox box = start.getBoundingBox();
            BlockPos mid = box.getCenter();
            int r = Math.max(box.getXSpan(), box.getZSpan());
            String name = "st-cities-" + (++n);
            EndOverhaul.LOGGER.info("TOUR {}: city at {} box {}", name, found.getFirst(), box);
            String look = " facing " + mid.getX() + " " + (box.minY() + box.getYSpan() / 3) + " " + mid.getZ();
            List<String> go = new ArrayList<>(base);
            go.add(END + "tp @s " + (mid.getX() - r * 0.5) + " " + (box.maxY() + 4) + " " + (mid.getZ() - r * 0.5) + look);
            sink.add(name + "-wide", go, n == 1 ? 600 : 450, null);
            sink.add(name + "-far", List.of(END + "tp @s " + (mid.getX() + r * 0.8) + " " + (box.minY() + box.getYSpan() * 0.6) + " " + (mid.getZ() + r * 0.6) + look), 200, null);
            sink.add(name + "-low", List.of(END + "tp @s " + (mid.getX() + r * 0.55) + " " + (box.minY() + 3) + " " + (mid.getZ() - r * 0.5)
                    + " facing " + mid.getX() + " " + (box.minY() + box.getYSpan() * 0.45) + " " + mid.getZ()), 160, null);
            // Inside the base floor (the start's first piece), looking along its length.
            BoundingBox b0 = start.getPieces().get(0).getBoundingBox();
            BlockPos c0 = b0.getCenter();
            sink.add(name + "-inside", List.of(END + "tp @s " + (b0.minX() + 1.5) + " " + (b0.minY() + 2.2) + " " + (b0.minZ() + 1.5)
                    + " facing " + (b0.maxX() - 1) + " " + (b0.minY() + 1.5) + " " + (b0.maxZ() - 1)), 120, null);
            sink.add(name + "-inside2", List.of(END + "tp @s " + (c0.getX() + 0.5) + " " + (b0.minY() + 2.2) + " " + (c0.getZ() + 0.5) + " 135 10"), 80, null);
            // Close on the heart of the city (the base floor and what rises from it), from two sides.
            String heart = " facing " + c0.getX() + " " + (b0.minY() + 14) + " " + c0.getZ();
            sink.add(name + "-mid", List.of(END + "tp @s " + (c0.getX() - 22.5) + " " + (b0.minY() + 16) + " " + (c0.getZ() - 18.5) + heart), 120, null);
            sink.add(name + "-mid2", List.of(END + "tp @s " + (c0.getX() + 20.5) + " " + (b0.minY() + 26) + " " + (c0.getZ() + 22.5) + heart), 100, null);
            // Down onto the highest piece: a tower's broken top.
            var top = start.getPieces().stream().max(java.util.Comparator.comparingInt(p -> p.getBoundingBox().maxY())).orElseThrow().getBoundingBox();
            BlockPos ct = top.getCenter();
            sink.add(name + "-top", List.of(END + "tp @s " + (ct.getX() - 10.5) + " " + (top.maxY() + 6) + " " + (ct.getZ() - 10.5)
                    + " facing " + ct.getX() + " " + (top.minY() - 6) + " " + ct.getZ()), 120, () -> census(the, box, name));
            // The altar on its tallest tower: from beside it, from the air, and from the room under it, up the ladder.
            var spot = io.github.rowena151.endoverhaul.city.CityTops.find(start.getPieces());
            if (spot != null) {
                BlockPos a = spot.altar(), foot = spot.ladder().get(0);
                String at = " facing " + (a.getX() + 0.5) + " " + (a.getY() + 0.5) + " " + (a.getZ() + 0.5);
                sink.add(name + "-altar", List.of(END + "tp @s " + (a.getX() - 6.5) + " " + (a.getY() + 4) + " " + (a.getZ() - 7.5) + at), 120, null);
                sink.add(name + "-altarfar", List.of(END + "tp @s " + (a.getX() + 26.5) + " " + (a.getY() - 6) + " " + (a.getZ() + 22.5) + at), 160, null);
                sink.add(name + "-altarladder", List.of(END + "tp @s " + (a.getX() + 0.5) + " " + (foot.getY()) + " " + (a.getZ() + 0.5)
                        + " facing " + (foot.getX() + 0.5) + " " + (foot.getY() + 3) + " " + (foot.getZ() + 0.5)), 100, null);
            }
            // Down onto the base floor's roof and in through its breaches: heaps and overgrowth.
            sink.add(name + "-roof", List.of(END + "tp @s " + (c0.getX() - 7.5) + " " + (b0.maxY() + 9) + " " + (c0.getZ() - 7.5)
                    + " facing " + c0.getX() + " " + b0.maxY() + " " + c0.getZ()), 80, null);
            if (n >= 3) break;
        }
    }

    /** Logs what the city is made of now (its loaded chunks): how worn, how fallen, how overgrown. */
    private static void census(ServerLevel the, BoundingBox box, String name) {
        java.util.Map<String, Integer> n = new java.util.TreeMap<>();
        for (BlockPos q : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
            if (!the.hasChunk(q.getX() >> 4, q.getZ() >> 4)) continue;
            var s = the.getBlockState(q);
            if (s.isAir() || s.is(net.minecraft.world.level.block.Blocks.END_STONE)) continue;
            n.merge(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath(), 1, Integer::sum);
        }
        EndOverhaul.LOGGER.info("TOUR {} census: {}", name, n);
    }
}
