package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.config.KeeperCombatConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;

/**
 * Finds the Keeper's dungeons a Keeper's Survey marks (audit 2026-12-19, "the Keeper hunt"), without generating or
 * loading a chunk: the candidate chunks of the dungeons' random spread come from the seed, {@link KeeperDungeonStructure#mayStart}
 * thins them from the seed alone, and only the nearest {@code keeperHunt.surveyChecks} left run the start's own ground
 * test on the generator's noise columns (what /locate's structure check does), which also gives the hall's exact spot.
 * Answers are cached per seed and chunk. Reads only immutable world-gen state, so it is safe off the main thread too.
 */
public final class KeeperSurvey {
    private KeeperSurvey() {}

    private record Key(long seed, int cx, int cz) {}

    /** A dungeon found: its hall and the chunk its structure start belongs to. */
    public record Found(BlockPos hall, ChunkPos start) {}

    private static final ConcurrentHashMap<Key, Optional<BlockPos>> STARTS = new ConcurrentHashMap<>();
    /** Forgets what is cached ({@link io.github.rowena151.endoverhaul.worldgen.WorldGenCaches}). */
    public static void clearCaches() {
        STARTS.clear();
        MAY_START.clear();
    }

    /** {@link KeeperDungeonStructure#mayStart} per seed and chunk: each call walks a chunk's 81 sites, so repeat surveys reuse it. */
    private static final ConcurrentHashMap<Key, Boolean> MAY_START = new ConcurrentHashMap<>();

    private static boolean mayStart(ClusterLattice l, ChunkPos cp) {
        if (MAY_START.size() > 8192) MAY_START.clear();
        return MAY_START.computeIfAbsent(new Key(l.seed(), cp.x, cp.z), k -> KeeperDungeonStructure.mayStart(l, k.cx(), k.cz()));
    }

    /**
     * The hall of the dungeon nearest End block (x, z) within {@code keeperHunt.surveySearch}, skipping any within
     * {@code skip} blocks of it (a vault's own dungeon), or empty.
     */
    public static Optional<Found> nearest(ServerLevel end, double x, double z, double skip) {
        var holder = end.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolder(KeeperDungeonStructure.KEY);
        if (holder.isEmpty()) return Optional.empty();
        var state = end.getChunkSource().getGeneratorState();
        ClusterLattice l = EndLattice.get(end.getServer());
        int max = KeeperCombatConfig.surveySearch();
        record Cand(ChunkPos cp, double d) {}
        List<Cand> cands = new ArrayList<>();
        RandomSpreadStructurePlacement spread = null;
        for (var pl : state.getPlacementsForStructure(holder.get()))
            if (pl instanceof RandomSpreadStructurePlacement s) {
                spread = s;
                int spacing = s.spacing(), r = (int) Math.ceil(max / (spacing * 16.0)) + 1;
                int ox = ((int) Math.floor(x)) >> 4, oz = ((int) Math.floor(z)) >> 4;
                Set<Long> seen = new HashSet<>();
                for (int dx = -r; dx <= r; dx++)
                    for (int dz = -r; dz <= r; dz++) {
                        ChunkPos cp = s.getPotentialStructureChunk(state.getLevelSeed(), ox + spacing * dx, oz + spacing * dz);
                        if (!seen.add(cp.toLong())) continue;
                        double d = Math.hypot(cp.getMiddleBlockX() - x, cp.getMiddleBlockZ() - z);
                        if (d <= max + 128) cands.add(new Cand(cp, d));
                    }
            }
        if (spread == null) return Optional.empty();
        cands.sort(java.util.Comparator.comparingDouble(Cand::d));
        int checks = KeeperCombatConfig.surveyChecks();
        Found best = null;
        double bestD = Double.MAX_VALUE;
        for (Cand c : cands) {
            if (checks <= 0) break;
            if (best != null && c.d() - 160 > bestD) break; // sorted: no later candidate can beat it
            if (!spread.isStructureChunk(state, c.cp().x, c.cp().z)) continue; // cheap: the seed's spread and exclusion zone
            if (!mayStart(l, c.cp())) continue;
            checks--;
            Optional<BlockPos> hall = start(end, holder.get(), c.cp());
            if (hall.isEmpty()) continue;
            double d = Math.hypot(hall.get().getX() - x, hall.get().getZ() - z);
            if (d < skip || d > max) continue;
            if (d < bestD) {
                best = new Found(hall.get(), c.cp());
                bestD = d;
            }
        }
        return Optional.ofNullable(best);
    }

    /** Where the dungeon of placement chunk {@code cp} stands (its hall), from the noise; empty where it doesn't start. */
    static Optional<BlockPos> start(ServerLevel end, Holder<Structure> structure, ChunkPos cp) {
        long seed = end.getSeed();
        Key key = new Key(seed, cp.x, cp.z);
        Optional<BlockPos> known = STARTS.get(key);
        if (known != null) return known;
        var gen = end.getChunkSource().getGenerator();
        var ctx = new Structure.GenerationContext(end.registryAccess(), gen, gen.getBiomeSource(), end.getChunkSource().randomState(),
                end.getStructureManager(), seed, cp, end, b -> structure.value().biomes().contains(b));
        Optional<BlockPos> hall = structure.value().findValidGenerationPoint(ctx).map(Structure.GenerationStub::position);
        if (STARTS.size() > 1024) STARTS.clear();
        STARTS.put(key, hall);
        return hall;
    }
}
