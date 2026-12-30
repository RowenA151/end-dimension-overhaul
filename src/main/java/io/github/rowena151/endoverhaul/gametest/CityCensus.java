package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.city.CityState;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.BuiltinStructureSets;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;

/**
 * How common End Cities are, inside living domains and outside them (Rowen 2026-12-22: "somewhat reasonable spawn
 * counts in domain. Actually more than outside one"). Lays cities out from the seed without generating a chunk, on an
 * even sample of the placement's regions round the first clusters, and checks that none stands in another structure.
 */
final class CityCensus {
    private CityCensus() {}

    /** Regions looked at in each cluster's band. */
    private static final int SAMPLE = 500;

    static void run(ServerLevel end, ClusterLattice l, Cluster spawn) {
        int e = l.settings().endScale();
        long seed = end.getSeed();
        var sets = end.registryAccess().registryOrThrow(Registries.STRUCTURE_SET);
        StructureSet cities = sets.getOrThrow(BuiltinStructureSets.END_CITIES);
        if (!(cities.placement() instanceof RandomSpreadStructurePlacement spread)) throw new IllegalStateException("another mod places End Cities");
        Structure city = cities.structures().get(0).structure().value();
        double regionArea = Math.pow(spread.spacing() * 16.0, 2);
        int[] tried = new int[12], stood = new int[12];
        List<StructureStart> inside = new ArrayList<>();
        for (int[] cell : new int[][] {{0, 0}, {0, 1}, {1, 0}}) {
            Cluster c = l.cluster(spawn.cell().i() + cell[0], spawn.cell().j() + cell[1]);
            double r = c.domainRadius() * (double) e;
            for (int band = 0; band < tried.length; band++) {
                double from = band * 0.2 * r, to = (band + 1) * 0.2 * r;
                int n = SAMPLE / tried.length;
                for (int k = 0; k < n; k++) {
                    double angle = 2 * Math.PI * CityState.roll(seed, k, band, c.centerX(), 701);
                    double d = Math.sqrt(from * from + (to * to - from * from) * (k + 0.5) / n);
                    int x = (int) Math.round(c.centerX() * (double) e + d * Math.cos(angle)) >> 4, z = (int) Math.round(c.centerZ() * (double) e + d * Math.sin(angle)) >> 4;
                    if (l.nearestCluster(x * 16.0 / e, z * 16.0 / e) != c && !l.nearestCluster(x * 16.0 / e, z * 16.0 / e).cell().equals(c.cell())) continue;
                    ChunkPos at = spread.getPotentialStructureChunk(seed, x, z);
                    tried[band]++;
                    StructureStart s = start(end, city, at, spread);
                    if (s == null) continue;
                    stood[band]++;
                    if (band < 5) inside.add(s);
                }
            }
        }
        StringBuilder line = new StringBuilder();
        int inTried = 0, inStood = 0, outTried = 0, outStood = 0;
        double inShare = 0, outShare = 0;
        for (int b = 0; b < tried.length; b++) {
            double share = tried[b] == 0 ? 0 : stood[b] / (double) tried[b], weight = 2 * b + 1; // a ring's area
            line.append(String.format(java.util.Locale.ROOT, " %.1f-%.1fr %d/%d", b * 0.2, (b + 1) * 0.2, stood[b], tried[b]));
            if (b < 5) {
                inShare += share * weight / 25;
                inTried += tried[b];
                inStood += stood[b];
            } else {
                outShare += share * weight / (144 - 25);
                outTried += tried[b];
                outStood += stood[b];
            }
        }
        double inPer = inShare / regionArea * 1e6, outPer = outShare / regionArea * 1e6;
        EndOverhaul.LOGGER.info("SMOKE city census (seed {}):{}", seed, line);
        EndOverhaul.LOGGER.info("SMOKE city census: {} per 1000x1000 blocks in domains ({} of {} regions), {} outside ({} of {})",
                String.format(java.util.Locale.ROOT, "%.2f", inPer), inStood, inTried, String.format(java.util.Locale.ROOT, "%.2f", outPer), outStood, outTried);
        int ships = 0, toShip = 0, up = 0;
        List<String> cut = new java.util.ArrayList<>();
        for (StructureStart c : inside) {
            if (!io.github.rowena151.endoverhaul.city.EndCities.withinReach(c.getChunkPos(), c.getPieces())) cut.add(c.getChunkPos().toString());
            for (var p : c.getPieces()) {
                if (p instanceof io.github.rowena151.endoverhaul.city.CityLiftPiece lift) {
                    if (lift.toShip()) toShip++;
                    else up++;
                    EndOverhaul.LOGGER.info("SMOKE city lift {} at {}, {} to {}", lift.toShip() ? "to the ship" : "up the tower", lift.foot().toShortString(), lift.way(), lift.end());
                } else if (p.createTag(net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext.fromLevel(end)).getString("Template").equals("ship")) ships++;
            }
        }
        EndOverhaul.LOGGER.info("SMOKE city census: of {} domain cities {} have a ship; {} have a lift out to it, {} one up the altar's tower", inside.size(), ships, toShip, up);
        EndOverhaul.LOGGER.info("SMOKE city census: {} of {} domain cities reach further than world gen builds them", cut.size(), inside.size());
        Map<String, Integer> clashes = clashes(end, sets, inside, spread);
        EndOverhaul.LOGGER.info("SMOKE city census: {} domain cities looked over, standing in another structure: {}", inside.size(), clashes);
        // Sparse Structures or a data pack may have thinned the set out: then fewer are due, too few of them to compare in with out.
        double due = Math.min(1, Math.pow(28.0 / spread.spacing(), 2));
        if (inPer < 0.25 * due || due == 1 && inPer < 1.5 * outPer) throw new IllegalStateException(String.format(java.util.Locale.ROOT, "End Cities per 1000x1000 blocks: %.2f in domains, %.2f outside", inPer, outPer));
        if (!cut.isEmpty()) throw new IllegalStateException("End Cities that will be cut off: " + cut);
        if (up == 0 || toShip == 0) throw new IllegalStateException("no city has a gravity lift " + (up == 0 ? "up its tower" : "to its ship"));
        if (!clashes.isEmpty()) throw new IllegalStateException("End Cities stand in other structures: " + clashes);
    }

    private static StructureStart start(ServerLevel end, Structure s, ChunkPos at, net.minecraft.world.level.levelgen.structure.placement.StructurePlacement placement) {
        if (!placement.isStructureChunk(end.getChunkSource().getGeneratorState(), at.x, at.z)) return null;
        var gen = end.getChunkSource().getGenerator();
        StructureStart start = s.generate(end.registryAccess(), gen, gen.getBiomeSource(), end.getChunkSource().randomState(), end.getStructureManager(), end.getSeed(), at, 0, end,
                h -> s.biomes().contains(h));
        return start.isValid() ? start : null;
    }

    /** By structure set, how many of {@code cities} have a piece inside a piece of one of its structures. */
    private static Map<String, Integer> clashes(ServerLevel end, net.minecraft.core.Registry<StructureSet> sets, List<StructureStart> cities, RandomSpreadStructurePlacement own) {
        Map<String, Integer> out = new TreeMap<>();
        for (Holder.Reference<StructureSet> set : sets.holders().toList()) {
            if (set.is(BuiltinStructureSets.END_CITIES)) continue;
            var placement = set.value().placement();
            for (StructureStart c : cities) {
                BoundingBox box = c.getBoundingBox();
                boolean hit = false;
                for (int x = (box.minX() >> 4) - 6; x <= (box.maxX() >> 4) + 6 && !hit; x++)
                    for (int z = (box.minZ() >> 4) - 6; z <= (box.maxZ() >> 4) + 6 && !hit; z++) {
                        if (!placement.isStructureChunk(end.getChunkSource().getGeneratorState(), x, z)) continue;
                        for (var entry : set.value().structures()) {
                            StructureStart o = start(end, entry.structure().value(), new ChunkPos(x, z), placement);
                            if (o != null && box.intersects(o.getBoundingBox()))
                                hit |= o.getPieces().stream().anyMatch(p -> c.getPieces().stream().anyMatch(q -> q.getBoundingBox().intersects(p.getBoundingBox())));
                        }
                    }
                if (hit) out.merge(set.key().location().toString(), 1, Integer::sum);
            }
        }
        return out;
    }
}
