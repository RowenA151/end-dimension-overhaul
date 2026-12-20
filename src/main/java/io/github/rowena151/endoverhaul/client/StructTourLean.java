package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.city.CityLeanPiece;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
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
 * Dev-only stops for the leaning and fallen tower tops of Decaying Cities (round 2, agent "cities2"): cities near
 * domains marked long dead, {@code ENDOVERHAUL_ST_FAR_CELLS} cells (default 6) out from spawn so their chunks are
 * fresh, each tipped top seen side on (the lean in profile) and from above. Run with {@code scripts/tour.sh st-lean}.
 */
final class StructTourLean {
    private StructTourLean() {}

    private static final String END = "execute in minecraft:the_end run ";

    static void stops(MinecraftServer server, ClusterLattice l, Cluster spawn, VisualPassTour.Sink sink) {
        ServerLevel the = server.getLevel(Level.END);
        int e = l.settings().endScale();
        int k = 6;
        try {
            k = Integer.parseInt(System.getenv().getOrDefault("ENDOVERHAUL_ST_FAR_CELLS", "6"));
        } catch (NumberFormatException ignored) {}
        var city = the.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE)
                .getHolderOrThrow(net.minecraft.world.level.levelgen.structure.BuiltinStructures.END_CITY);
        int j = k + 1;
        int[][] cells = {{k, 0}, {0, k}, {-k, 0}, {0, -k}, {k, k}, {-k, k}, {k, -k}, {-k, -k},
                {j, 0}, {0, j}, {-j, 0}, {0, -j}, {j, j}, {-j, j}, {j, -j}, {-j, -j}};
        sink.add("st-lean-setup", List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "time set noon",
                "effect give @s minecraft:night_vision infinite 0 true"), 20, null);
        Set<BlockPos> seen = new HashSet<>();
        int n = 0, shots = 0;
        for (int[] d : cells) {
            Cluster dead = l.cluster(spawn.cell().i() + d[0], spawn.cell().j() + d[1]);
            server.submit(() -> io.github.rowena151.endoverhaul.domain.DomainRegistry.get(server).setState(dead.cell(),
                    io.github.rowena151.endoverhaul.domain.DomainState.SLAIN,
                    the.getGameTime() - (io.github.rowena151.endoverhaul.config.EndOverhaulConfig.cityDecayDays() + 1) * 24000L)).join();
            var found = the.getChunkSource().getGenerator().findNearestMapStructure(the, net.minecraft.core.HolderSet.direct(city),
                    new BlockPos(dead.centerX() * e, 64, dead.centerZ() * e), 64, false);
            if (found == null || !seen.add(found.getFirst())) continue;
            var start = the.structureManager().getStartForStructure(net.minecraft.core.SectionPos.of(found.getFirst()), city.value(),
                    the.getChunk(found.getFirst().getX() >> 4, found.getFirst().getZ() >> 4, ChunkStatus.STRUCTURE_STARTS));
            if (start == null || !start.isValid()) continue;
            n++;
            BoundingBox all = start.getBoundingBox();
            BlockPos mid = all.getCenter();
            int r = Math.max(all.getXSpan(), all.getZSpan());
            long leans = start.getPieces().stream().filter(p -> p instanceof CityLeanPiece).count();
            EndOverhaul.LOGGER.info("TOUR st-lean city {} at {}: {} tipped tops", n, found.getFirst(), leans);
            if (leans == 0) continue;
            sink.add("st-lean-" + n + "-city", List.of(END + "tp @s " + (mid.getX() - r * 0.55) + " " + (all.maxY() + 2) + " " + (mid.getZ() - r * 0.55)
                    + " facing " + mid.getX() + " " + (all.minY() + all.getYSpan() / 3) + " " + mid.getZ()), shots == 0 ? 600 : 450, null);
            int t = 0;
            for (var p : start.getPieces()) {
                if (!(p instanceof CityLeanPiece lp)) continue;
                BoundingBox b = lp.getBoundingBox();
                BlockPos c = b.getCenter();
                var lean = lp.lean();
                // Side on: across the fall, so the tilt shows in profile.
                int px = -lean.dz(), pz = lean.dx();
                // Out past the city's edge on that side, so nothing of it stands between.
                double edge = px != 0 ? (px > 0 ? all.maxX() - c.getX() : c.getX() - all.minX()) : (pz > 0 ? all.maxZ() - c.getZ() : c.getZ() - all.minZ());
                double dist = Math.max(Math.max(b.getXSpan(), Math.max(b.getYSpan(), b.getZSpan())) * 0.9 + 10, Math.min(edge + 6, 60));
                String name = "st-lean-" + n + "-" + (++t) + (lp.fallen() ? "-fallen" : "-leaning");
                sink.add(name + "-side", List.of(END + "tp @s " + (c.getX() + px * dist + 0.5) + " " + (c.getY() + 4) + " " + (c.getZ() + pz * dist + 0.5)
                        + " facing " + c.getX() + " " + c.getY() + " " + c.getZ()), 220, null);
                sink.add(name + "-high", List.of(END + "tp @s " + (c.getX() - px * dist * 0.6 - lean.dx() * dist * 0.5) + " " + (b.maxY() + dist * 0.5)
                        + " " + (c.getZ() - pz * dist * 0.6 - lean.dz() * dist * 0.5) + " facing " + c.getX() + " " + b.minY() + " " + c.getZ()), 120, null);
                // From the ground beside it, looking up at the stump and its top.
                sink.add(name + "-low", List.of(END + "tp @s " + (c.getX() + px * dist * 0.55 + lean.dx() * 4 + 0.5) + " " + (b.minY() + 2) + " "
                        + (c.getZ() + pz * dist * 0.55 + lean.dz() * 4 + 0.5) + " facing " + c.getX() + " " + (c.getY() + 3) + " " + c.getZ()), 100, null);
                shots++;
                if (t >= 3) break;
            }
            if (shots >= 10) break;
        }
    }
}
