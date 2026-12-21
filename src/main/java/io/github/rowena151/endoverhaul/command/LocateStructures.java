package io.github.rowena151.endoverhaul.command;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureCheckResult;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.placement.ConcentricRingsStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;

/**
 * The structure half of {@code /endoverhaul locate} (the command tree is in {@link Locate}): which structures can generate
 * in a level, a nearest-first search that can run a slice at a time ({@link Search}), and finding safe ground for the
 * [Teleport] button.
 */
public final class LocateStructures {
    /** Default for how far {@code goto} looks for ground round a spot (the command reads locateCommand.groundRadius). */
    public static final int GROUND_RADIUS = 32;
    /** Limits of the all-at-once {@link #nearest}: vanilla /locate's 100 rings, and checks enough for it. */
    static final int LEGACY_CHECKS = 6000, LEGACY_RINGS = 100;

    /** The two dimensions players may pick from (Rowen 2026-12-17: Overworld and End only). */
    public enum Dim {
        OVERWORLD("overworld", Level.OVERWORLD, "the Overworld"),
        END("end", Level.END, "the End");

        final String id;
        final ResourceKey<Level> key;
        final String label;

        Dim(String id, ResourceKey<Level> key, String label) {
            this.id = id;
            this.key = key;
            this.label = label;
        }

        @Nullable
        static Dim of(ResourceKey<Level> key) {
            for (Dim d : values()) if (d.key.equals(key)) return d;
            return null;
        }
    }

    /** One found structure: its locate position (start chunk, like vanilla /locate) and horizontal distance. */
    public record Hit(Holder<Structure> structure, BlockPos pos, double distance) {}

    private LocateStructures() {}

    /** Every structure that has a placement in this level, which is exactly what can generate there. */
    public static List<Holder.Reference<Structure>> structuresIn(ServerLevel level) {
        var state = level.getChunkSource().getGeneratorState();
        return level.registryAccess().registryOrThrow(Registries.STRUCTURE).holders()
                .filter(h -> !state.getPlacementsForStructure(h).isEmpty())
                .sorted(Comparator.comparing(h -> h.key().location().toString()))
                .toList();
    }

    /**
     * The nearest {@code count} starts of a structure within {@code maxBlocks} (horizontally) of {@code origin}, nearest
     * first, all at once. Same checks as vanilla's nearest-structure search, but it keeps going past the first hit.
     */
    public static List<Hit> nearest(ServerLevel level, Holder<Structure> structure, BlockPos origin, int count, int maxBlocks) {
        // Callers outside the command (world features, smoke checks) keep the limits they were written against.
        Search s = new Search(level, structure, origin, count, maxBlocks, new int[] {LEGACY_CHECKS}, LEGACY_RINGS);
        s.step(Long.MAX_VALUE);
        return s.result();
    }

    /**
     * A nearest-first search for one structure that can stop at any check and carry on later ({@link #step}). Random-spread
     * structures are walked ring by ring of placement cells, each ring nearest cell first, and the walk stops once the next
     * ring cannot hold anything nearer than the count-th hit. Presence checks go through the level's structure cache, so a
     * second search over the same ground is nearly free. Server thread only.
     */
    public static final class Search {
        private final ServerLevel level;
        private final Holder<Structure> structure;
        private final BlockPos origin;
        private final int count, maxBlocks, maxRings;
        private final int[] budget;
        private final StructureManager sm;
        private final List<Hit> hits = new ArrayList<>();
        private final Set<Long> seen = new HashSet<>();
        private final Iterator<StructurePlacement> placements;
        private final ArrayDeque<ChunkPos> pending = new ArrayDeque<>();
        @Nullable private StructurePlacement current;
        private int ring, rings;
        private boolean done, cut, walking;
        private int walkRings;

        Search(ServerLevel level, Holder<Structure> structure, BlockPos origin, int count, int maxBlocks, int[] budget, int maxRings) {
            this.maxRings = maxRings;
            this.level = level;
            this.structure = structure;
            this.origin = origin;
            this.count = count;
            this.maxBlocks = maxBlocks;
            this.budget = budget;
            this.sm = level.structureManager();
            this.placements = level.getChunkSource().getGeneratorState().getPlacementsForStructure(structure).iterator();
        }

        public Holder<Structure> structure() {
            return structure;
        }

        /** Rough share done, 0..1. */
        double progress() {
            if (done) return 1;
            return rings <= 0 ? 0 : Math.min(1, ring / (double) rings);
        }

        /** Checks spots until {@code deadline} (System.nanoTime); true once finished. */
        public boolean step(long deadline) {
            var state = level.getChunkSource().getGeneratorState();
            while (!done) {
                if (!pending.isEmpty()) {
                    if (budget[0] <= 0) {
                        done = true;
                        cut = true;
                        break;
                    }
                    check(current, pending.poll());
                    if (System.nanoTime() > deadline) return done;
                    continue;
                }
                if (walking && ring <= walkRings) {
                    // An unusual placement: every chunk of this ring that its own rule picks. Chunks of ring r are at
                    // least (r - 1) * 16 blocks away.
                    if (ring > 1 && enough((ring - 1) * 16.0)) {
                        walking = false;
                        continue;
                    }
                    int cx = origin.getX() >> 4, cz = origin.getZ() >> 4, sides = Math.max(1, 8 * ring);
                    for (int i = 0; i < sides; i++) {
                        int[] o = LocateLoaded.ringOffset(ring, i);
                        if (current.isStructureChunk(state, cx + o[0], cz + o[1])) pending.add(new ChunkPos(cx + o[0], cz + o[1]));
                    }
                    ring++;
                    continue;
                }
                if (walking) {
                    walking = false;
                    if (maxBlocks > io.github.rowena151.endoverhaul.config.LocateConfig.unusualPlacementReach()) cut = hits.size() < count;
                }
                if (current instanceof RandomSpreadStructurePlacement spread && ring <= rings) {
                    // Ring r+1 starts at least (r * spacing) chunks away, less one cell for lattice satellites that sit
                    // outside their own cluster's cell: once that is past the count-th hit, stop.
                    if (ring > 0 && enough(Math.max(0, ring - 2) * spread.spacing() * 16.0)) {
                        current = null;
                        continue;
                    }
                    if (ring == rings && rings == maxRings && (double) rings * spread.spacing() * 16 < maxBlocks) cut = hits.size() < count;
                    fillRing(spread, state.getLevelSeed());
                    ring++;
                    continue;
                }
                if (!placements.hasNext()) {
                    done = true;
                    break;
                }
                current = placements.next();
                ring = 0;
                rings = 0;
                if (current instanceof ConcentricRingsStructurePlacement concentric) {
                    List<ChunkPos> positions = state.getRingPositionsFor(concentric);
                    if (positions == null) continue;
                    positions.stream()
                            .filter(cp -> horizontal(origin, cp.getMiddleBlockX(), cp.getMiddleBlockZ()) <= maxBlocks + 16)
                            .sorted(Comparator.comparingDouble(cp -> horizontal(origin, cp.getMiddleBlockX(), cp.getMiddleBlockZ())))
                            .limit(count * 4L)
                            .forEach(pending::add);
                } else if (current instanceof RandomSpreadStructurePlacement spread) {
                    rings = Math.min(maxRings, Math.max(1, (int) Math.ceil(maxBlocks / (spread.spacing() * 16.0)) + 1));
                } else {
                    // Any other placement type (the Eyrie's pillars, other mods'): vanilla's search can't walk these, so
                    // walk chunk rings asking the placement itself, out to a capped reach.
                    walking = true;
                    walkRings = (Math.min(maxBlocks, io.github.rowena151.endoverhaul.config.LocateConfig.unusualPlacementReach()) >> 4) + 1;
                }
            }
            return true;
        }

        /** Whether it stopped before covering its whole reach (out of checks, or past its ring cap) short of its count. */
        public boolean cut() {
            return cut;
        }

        /** The hits so far, nearest first, at most {@code count}. */
        public List<Hit> result() {
            List<Hit> sorted = new ArrayList<>(hits);
            sorted.sort(Comparator.comparingDouble(Hit::distance));
            return sorted.size() > count ? List.copyOf(sorted.subList(0, count)) : sorted;
        }

        private void fillRing(RandomSpreadStructurePlacement spread, long seed) {
            int spacing = spread.spacing();
            int ox = SectionPos.blockToSectionCoord(origin.getX()), oz = SectionPos.blockToSectionCoord(origin.getZ());
            List<ChunkPos> cells = new ArrayList<>(Math.max(1, 8 * ring));
            int r = ring;
            for (int dx = -r; dx <= r; dx++)
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.abs(dx) != r && Math.abs(dz) != r) continue;
                    ChunkPos cp = spread.getPotentialStructureChunk(seed, ox + spacing * dx, oz + spacing * dz);
                    // Cells whose spot is past the reach cost nothing: skip them before they queue.
                    if (horizontal(origin, cp.getMiddleBlockX(), cp.getMiddleBlockZ()) <= maxBlocks + 16) cells.add(cp);
                }
            cells.sort(Comparator.comparingDouble(cp -> horizontal(origin, cp.getMiddleBlockX(), cp.getMiddleBlockZ())));
            pending.addAll(cells);
        }

        private boolean enough(double nextRingMin) {
            if (hits.size() < count) return false;
            double kth = hits.stream().mapToDouble(Hit::distance).sorted().skip(count - 1).findFirst().orElse(Double.MAX_VALUE);
            return kth <= nextRingMin;
        }

        private void check(StructurePlacement placement, ChunkPos cp) {
            if (!seen.add(cp.toLong())) return;
            BlockPos at = placement.getLocatePos(cp);
            double dist = horizontal(origin, at.getX(), at.getZ());
            if (dist > maxBlocks) return;
            budget[0]--;
            StructureCheckResult r = sm.checkStructurePresence(cp, structure.value(), placement, false);
            if (r == StructureCheckResult.START_NOT_PRESENT) return;
            if (r != StructureCheckResult.START_PRESENT) {
                ChunkAccess chunk = level.getChunk(cp.x, cp.z, ChunkStatus.STRUCTURE_STARTS);
                StructureStart start = sm.getStartForStructure(SectionPos.bottomOf(chunk), structure.value(), chunk);
                if (start == null || !start.isValid()) return;
            }
            hits.add(new Hit(structure, at, dist));
        }
    }

    static double horizontal(BlockPos a, int x, int z) {
        double dx = a.getX() - x, dz = a.getZ() - z;
        return Math.sqrt(dx * dx + dz * dz);
    }

    /** {@code minecraft:village_plains} -> "Village Plains"; other mods' things keep their namespace. */
    static String pretty(ResourceLocation id) {
        StringBuilder sb = new StringBuilder();
        for (String w : id.getPath().replace('/', '_').split("_")) {
            if (w.isEmpty()) continue;
            if (!sb.isEmpty()) sb.append(' ');
            sb.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
        }
        String ns = id.getNamespace();
        return ns.equals("minecraft") || ns.equals("endoverhaul") ? sb.toString() : sb + " (" + ns + ")";
    }

    /**
     * Standing room on solid, non-liquid ground nearest to (x, z): the column itself, then rings every 8 blocks out to
     * {@code radius}. Loads (generates) the chunks it looks at.
     */
    public static Optional<BlockPos> findGround(ServerLevel level, int x, int z, int radius) {
        for (int r = 0; r <= radius; r += 8) {
            BlockPos best = null;
            double bestD = Double.MAX_VALUE;
            for (int dx = -r; dx <= r; dx += 8)
                for (int dz = -r; dz <= r; dz += 8) {
                    if (Math.abs(dx) != r && Math.abs(dz) != r) continue;
                    BlockPos p = standAt(level, x + dx, z + dz);
                    if (p != null && dx * dx + dz * dz < bestD) {
                        best = p;
                        bestD = dx * dx + dz * dz;
                    }
                }
            if (best != null) return Optional.of(best);
        }
        return Optional.empty();
    }

    /**
     * Room to stand nearest to (x, y, z) underground or in a cave: the column first, up and down to {@code reach}, then
     * the columns round it. Empty when the spot is above the ground there (then the surface is the place) or no room is found.
     */
    public static Optional<BlockPos> findRoomNear(ServerLevel level, int x, int y, int z, int reach) {
        level.getChunk(x >> 4, z >> 4);
        if (y >= io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z)) return Optional.empty();
        int[][] columns = {{0, 0}, {2, 0}, {-2, 0}, {0, 2}, {0, -2}, {4, 4}, {-4, 4}, {4, -4}, {-4, -4}, {6, 0}, {-6, 0}, {0, 6}, {0, -6}};
        for (int dy = 0; dy <= reach; dy++)
            for (int[] c : columns)
                for (int s : dy == 0 ? new int[] {0} : new int[] {dy, -dy}) {
                    BlockPos feet = new BlockPos(x + c[0], y + s, z + c[1]);
                    if (feet.getY() <= level.getMinBuildHeight() || feet.getY() >= level.getMaxBuildHeight() - 2) continue;
                    if (canStand(level, feet)) return Optional.of(feet);
                }
        return Optional.empty();
    }

    @Nullable
    private static BlockPos standAt(ServerLevel level, int x, int z) {
        level.getChunk(x >> 4, z >> 4); // generates it, so the heightmap is real
        int y = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        if (y <= level.getMinBuildHeight() || y >= level.getMaxBuildHeight() - 2) return null;
        BlockPos feet = new BlockPos(x, y, z);
        return canStand(level, feet) ? feet : null;
    }

    private static boolean canStand(ServerLevel level, BlockPos feet) {
        var below = level.getBlockState(feet.below());
        if (!below.getFluidState().isEmpty() || !below.isFaceSturdy(level, feet.below(), Direction.UP)) return false;
        return level.getBlockState(feet).getCollisionShape(level, feet).isEmpty() && level.getBlockState(feet).getFluidState().isEmpty()
                && level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty();
    }
}
