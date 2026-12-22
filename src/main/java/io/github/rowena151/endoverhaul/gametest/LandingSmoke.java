package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.command.Landing;
import io.github.rowena151.endoverhaul.command.LocateBiomes;
import io.github.rowena151.endoverhaul.command.LocateGoto;
import io.github.rowena151.endoverhaul.command.LocateStructures;
import io.github.rowena151.endoverhaul.config.LocateConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * The smoke test's look at where the [Teleport] buttons put you: the nearest of every End biome and structure is found
 * from the spawn Eyrie, landed in as {@code /endoverhaul locate goto} does, and the feet must be in it on solid ground.
 */
final class LandingSmoke {
    private LandingSmoke() {}

    /** The one biome that is all water: its surface will do. */
    private static final Set<String> WATER = Set.of("endoverhaul:hanging_waters", "minecraft:ocean", "minecraft:river", "minecraft:frozen_ocean");
    /** What hangs under islands, some of it with no ledge to stand on: the island over it will do. */
    private static final Set<String> LEDGES = Set.of("endoverhaul:inverted_shelf");
    /** What lies on a sea's floor: you are put on the water over it. */
    private static final Set<String> SUNK = Set.of("minecraft:shipwreck");
    /** Blocks a structure's landing may be from its box. */
    private static final int NEAR = 24;

    static void check(ServerLevel end, ClusterLattice l) {
        int e = l.settings().endScale();
        BlockPos from = new BlockPos(l.cluster(0, 0).centerX() * e, 64, l.cluster(0, 0).centerZ() * e);
        List<String> bad = new ArrayList<>();
        biomes(end, from, List.copyOf(end.getChunkSource().getGenerator().getBiomeSource().possibleBiomes()), bad);
        structures(end, from, LocateStructures.structuresIn(end).stream().map(s -> s.key().location().toString()).toList(), bad);
        if (!bad.isEmpty()) throw new IllegalStateException(String.join("; ", bad));
    }

    /** The same for a surface, a cave and a sea of the Overworld, and a surface, a buried and a big structure ({@code -PsmokeOnly="Overworld landings"}). */
    static void overworld(ServerLevel ow) {
        List<String> bad = new ArrayList<>();
        var known = ow.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.BIOME);
        biomes(ow, BlockPos.ZERO, java.util.stream.Stream.of(Biomes.PLAINS, Biomes.LUSH_CAVES, Biomes.OCEAN, Biomes.RIVER, Biomes.FROZEN_OCEAN)
                .<Holder<Biome>>map(known::getHolderOrThrow).toList(), bad);
        structures(ow, BlockPos.ZERO, List.of("endoverhaul:threshold_stronghold", "minecraft:trial_chambers", "minecraft:village_plains", "minecraft:shipwreck", "minecraft:igloo"), bad);
        if (!bad.isEmpty()) throw new IllegalStateException(String.join("; ", bad));
    }

    private static void biomes(ServerLevel level, BlockPos from, List<Holder<Biome>> all, List<String> bad) {
        var scan = new LocateBiomes.Scan(level, all, from, LocateConfig.biomeFar(), LocateConfig.biomeStepFar(), LocateConfig.biomeStepY());
        scan.run();
        if (scan.hits().size() < all.size()) EndOverhaul.LOGGER.info("SMOKE landing: {} of {} biomes found in reach", scan.hits().size(), all.size());
        for (LocateBiomes.BiomeHit hit : scan.hits()) {
            String id = hit.biome().getRegisteredName();
            long t0 = System.nanoTime();
            Landing.Plan plan = new Landing.Plan(level, hit.biome(), hit.pos().getX(), hit.pos().getZ());
            plan.run();
            long t1 = System.nanoTime();
            Landing.Visit visit = new Landing.Visit(plan);
            int looked = 1;
            while (!visit.step()) looked++;
            BlockPos at = visit.feet();
            EndOverhaul.LOGGER.info("SMOKE landing {}: found at {}, planned {} (score {}) in {} ms, {} looked at in {} ms, landed {} quality {} on {}{}", id, hit.pos().toShortString(),
                    plan.spots().isEmpty() ? "nothing" : plan.spots().getFirst().feet().toShortString(), plan.spots().isEmpty() ? 0 : plan.spots().getFirst().score(),
                    (t1 - t0) / 1_000_000, looked, (System.nanoTime() - t1) / 1_000_000, at == null ? "nowhere" : at.toShortString(),
                    visit.ground() == null ? "none" : visit.ground().quality(), at == null ? "" : level.getBlockState(at.below()).getBlock(), visit.outside() ? " (outside)" : "");
            if (at == null) bad.add("nowhere to land in " + id);
            else if (visit.outside() && LEDGES.contains(id)) continue;
            else if (!level.getBiome(at).equals(hit.biome())) bad.add(id + " lands in " + level.getBiome(at).getRegisteredName());
            else if (visit.ground() == null ? !WATER.contains(id) : !stands(level, at)) bad.add(id + " lands on no ground at " + at.toShortString());
        }
    }

    private static void structures(ServerLevel level, BlockPos from, List<String> ids, List<String> bad) {
        for (var s : LocateStructures.structuresIn(level)) {
            if (!ids.contains(s.key().location().toString())) continue;
            var hits = LocateStructures.nearest(level, s, from, 1, 12000);
            if (hits.isEmpty()) continue;
            BlockPos p = hits.getFirst().pos();
            ChunkAccess chunk = level.getChunk(p.getX() >> 4, p.getZ() >> 4, ChunkStatus.STRUCTURE_STARTS);
            var start = level.structureManager().getStartForStructure(SectionPos.bottomOf(chunk), s.value(), chunk);
            String id = s.key().location().toString();
            if (start == null || !start.isValid()) continue;
            long t0 = System.nanoTime();
            Landing.Stand stand = LocateGoto.by(level, start);
            BoundingBox box = LocateGoto.box(start);
            EndOverhaul.LOGGER.info("SMOKE landing {}: box {}, landed {} quality {} in {} ms", id, box, stand == null ? "nowhere" : stand.feet().toShortString(),
                    stand == null ? "none" : stand.quality(), (System.nanoTime() - t0) / 1_000_000);
            if (stand == null && SUNK.contains(id)) continue;
            if (stand == null) bad.add("nowhere to land at " + id);
            else if (!stands(level, stand.feet()) || !box.inflatedBy(NEAR).isInside(stand.feet())) bad.add(id + " lands at " + stand.feet().toShortString() + ", its box is " + box);
        }
    }

    private static boolean stands(ServerLevel level, BlockPos feet) {
        return level.getBlockState(feet.below()).isFaceSturdy(level, feet.below(), Direction.UP) && level.getFluidState(feet.below()).isEmpty() && level.getFluidState(feet).isEmpty()
                && level.getBlockState(feet).getCollisionShape(level, feet).isEmpty() && level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty();
    }
}
