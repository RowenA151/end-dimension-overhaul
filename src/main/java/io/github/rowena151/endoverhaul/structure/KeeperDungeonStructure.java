package io.github.rowena151.endoverhaul.structure;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModStructures;
import io.github.rowena151.endoverhaul.worldgen.ClusterIslandsDensity;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.StructureType;

/**
 * The Keeper's dungeon (docs/03): far out in the Wastes, past every domain, cut into the stone of a big island. A shaft
 * from the island's top, a corridor (with a spawner alcove), the Keeper's hall and the reward room with its vault.
 * One may start per {@code keeper.dungeonSpacing} square ({@link io.github.rowena151.endoverhaul.worldgen.KeeperDungeonPlacement});
 * the start looks for island ground thick enough round the placement chunk and gives up where there is none.
 *
 * <p>Thread safe: reads only the immutable lattice, the island density and the generator's noise columns.
 *
 * <p>Hook for Rift Gates and anything else that wants to send a player here: the structure tag
 * {@link #TARGETS} ({@code #endoverhaul:rift_gate_targets}), {@link #KEY}, and {@link #arrival(StructureStart)}.
 */
public class KeeperDungeonStructure extends Structure {
    public static final MapCodec<KeeperDungeonStructure> CODEC = simpleCodec(KeeperDungeonStructure::new);
    public static final ResourceKey<Structure> KEY = ResourceKey.create(Registries.STRUCTURE, EndOverhaul.id("keeper_dungeon"));
    /** Structures an extra Rift Gate may lead to (the Keeper's dungeon is one). */
    public static final TagKey<Structure> TARGETS = TagKey.create(Registries.STRUCTURE, EndOverhaul.id("rift_gate_targets"));

    /** Search radius round the placement chunk for ground, in chunks (pieces must stay within reach of the start chunk). */
    private static final int SEARCH = 4;
    /** Footprint sample points (piece-local x, z): shaft, corridor, hall corners and middle, reward room. */
    private static final int[][] SAMPLES = {{11, 2}, {11, 10}, {1, 15}, {21, 15}, {11, 23}, {1, 31}, {21, 31}, {6, 39}, {16, 39}};

    public KeeperDungeonStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        int x0 = ctx.chunkPos().getMinBlockX(), z0 = ctx.chunkPos().getMinBlockZ();
        ClusterLattice l = EndLattice.forSeed(ctx.seed());
        if (!farFromDomains(l, x0 + 11, z0 + 20)) return Optional.empty();
        if (!EndLattice.gates(ctx.seed()).near(x0, z0, 192).isEmpty()) return Optional.empty();
        for (int r = 0; r <= SEARCH; r++)
            for (int dx = -r; dx <= r; dx++)
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.abs(dx) != r && Math.abs(dz) != r) continue;
                    int sx = x0 + dx * 16, sz = z0 + dz * 16 - 12; // the hall over the chunk's middle
                    if (nearWell(l.seed(), sx, sz)) continue;
                    int[] site = site(ctx, l, sx, sz);
                    if (site == null) continue;
                    BlockPos origin = new BlockPos(sx, site[0], sz);
                    long seed = ctx.seed();
                    int top = site[1];
                    int murals = ctx.random().nextInt(RuinBuild.MURALS.length);
                    return Optional.of(new GenerationStub(origin.offset(11, 1, 23), b -> b.addPiece(new KeeperDungeonPiece(origin, seed, top, murals))));
                }
        return Optional.empty();
    }

    /**
     * Whether a dungeon could start in the chunk at (cx, cz), from the seed alone (no chunk generated): far enough
     * from every domain and Lattice Gate, and an island under the footprint of at least one site the start would try, clear of every First well.
     * False means it surely does not start there; true still needs the start itself (noise columns) to agree.
     * Thread safe.
     */
    public static boolean mayStart(ClusterLattice l, int cx, int cz) {
        int x0 = cx << 4, z0 = cz << 4;
        if (!farFromDomains(l, x0 + 11, z0 + 20)) return false;
        if (!EndLattice.gates(l.seed()).near(x0, z0, 192).isEmpty()) return false;
        for (int dx = -SEARCH; dx <= SEARCH; dx++)
            sites:
            for (int dz = -SEARCH; dz <= SEARCH; dz++) {
                int sx = x0 + dx * 16, sz = z0 + dz * 16 - 12;
                if (nearWell(l.seed(), sx, sz)) continue;
                for (int[] p : SAMPLES) if (ClusterIslandsDensity.height(l, sx + p[0], sz + p[1]) <= 0) continue sites;
                return true;
            }
        return false;
    }

    /**
     * Whether a dungeon with its origin at (sx, sz) would come within {@code keeper.dungeonWellClearance} of a First
     * well's Heart (its footprint: the piece's box, x 0..22, z -2..40). From the seed alone; thread safe.
     */
    static boolean nearWell(long seed, int sx, int sz) {
        int c = EndOverhaulConfig.keeperDungeonWellClearance();
        if (c <= 0) return false;
        double mx = sx + 11, mz = sz + 19;
        for (var w : EndLattice.wells(seed).near(mx, mz, c + 32)) {
            double dx = Math.max(0, Math.max(sx - w.x(), w.x() - (sx + 22))), dz = Math.max(0, Math.max(sz - 2 - w.z(), w.z() - (sz + 40)));
            if (dx * dx + dz * dz < (double) c * c) return true;
        }
        return false;
    }

    /** Whether End block (x, z) lies at least {@code keeper.dungeonDomainDistance} past the nearest domain's edge. */
    public static boolean farFromDomains(ClusterLattice l, double x, double z) {
        int e = l.settings().endScale();
        Cluster c = l.nearestCluster(x / e, z / e);
        return (c.distance(x / e, z / e) - c.domainRadius()) * e >= EndOverhaulConfig.keeperDungeonDomainDistance();
    }

    /**
     * The floor y and the shaft's top (relative to the floor) for a dungeon with its origin at (sx, sz), or null where
     * the island isn't there or isn't thick enough: every footprint sample must have stone under the floor and at
     * least {@code keeper.dungeonCover} blocks of it over the hall's ceiling, under open air (not the void-tear sea).
     */
    private static int[] site(GenerationContext ctx, ClusterLattice l, int sx, int sz) {
        for (int[] p : SAMPLES) if (ClusterIslandsDensity.height(l, sx + p[0], sz + p[1]) <= 0) return null; // cheap first: no island here
        var gen = ctx.chunkGenerator();
        int min = ctx.heightAccessor().getMinBuildHeight(), max = ctx.heightAccessor().getMaxBuildHeight();
        NoiseColumn[] cols = new NoiseColumn[SAMPLES.length];
        int minTop = Integer.MAX_VALUE, shaftTop = 0;
        for (int i = 0; i < SAMPLES.length; i++) {
            cols[i] = gen.getBaseColumn(sx + SAMPLES[i][0], sz + SAMPLES[i][1], ctx.heightAccessor(), ctx.randomState());
            int top = Integer.MIN_VALUE;
            for (int y = max - 1; y > min; y--) {
                var s = cols[i].getBlock(y);
                if (!s.getFluidState().isEmpty()) return null; // the void-tear sea over it
                if (!s.isAir()) {
                    top = y;
                    break;
                }
            }
            if (top == Integer.MIN_VALUE) return null;
            minTop = Math.min(minTop, top);
            if (i == 0) shaftTop = top;
        }
        int floor = minTop - KeeperDungeonPiece.CEILING - EndOverhaulConfig.keeperDungeonCover();
        if (floor < min + 6) return null;
        for (NoiseColumn c : cols)
            for (int y : new int[] {floor - 3, floor - 1, floor + KeeperDungeonPiece.CEILING / 2}) {
                var s = c.getBlock(y);
                if (s.isAir() || !s.getFluidState().isEmpty()) return null;
            }
        return new int[] {floor, shaftTop + 1 - floor};
    }

    /** Where someone sent to a dungeon stands: the corridor floor at the shaft's foot. */
    public static Optional<BlockPos> arrival(StructureStart start) {
        if (start == null || !start.isValid()) return Optional.empty();
        return start.getPieces().stream().filter(p -> p instanceof KeeperDungeonPiece).map(p -> ((KeeperDungeonPiece) p).arrival()).findFirst();
    }

    /** The start of the dungeon nearest {@code from} in the End within {@code maxBlocks}, if any (generates structure starts). */
    public static Optional<BlockPos> nearest(ServerLevel end, BlockPos from, int maxBlocks) {
        var holder = end.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolder(KEY);
        if (holder.isEmpty()) return Optional.empty();
        var hits = io.github.rowena151.endoverhaul.command.LocateStructures.nearest(end, holder.get(), from, 1, maxBlocks);
        return hits.isEmpty() ? Optional.empty() : Optional.of(hits.get(0).pos());
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.KEEPER_DUNGEON.get();
    }
}
