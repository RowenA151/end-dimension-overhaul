package io.github.rowena151.endoverhaul.structure;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.QuarryConfig;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.registry.ModQuarry;
import io.github.rowena151.endoverhaul.worldgen.ClusterIslandsDensity;
import io.github.rowena151.endoverhaul.worldgen.EndBiomes;
import io.github.rowena151.endoverhaul.worldgen.EyrieGen;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;

/**
 * A First quarry (w4 ticket C): an old terraced pit the First cut into an Obsidian Wastes island for their cut blocks,
 * with a Cracked Vault in its bottom face and a Peeled holding it. One may start per {@code quarry.spacing} square
 * ({@link io.github.rowena151.endoverhaul.worldgen.QuarryPlacement}); the start looks up to {@code quarry.searchChunks}
 * out for a spot in a biome of {@code #endoverhaul:has_structure/obsidian_quarry} (the patches are small) with level,
 * thick ground, clear of wells, Eyries and Ender Relay sites, and gives up where there is none.
 *
 * <p>Thread safe: reads only the immutable lattice, the seed, startup config, the biome source and the generator's
 * noise columns.
 */
public class ObsidianQuarryStructure extends Structure {
    public static final MapCodec<ObsidianQuarryStructure> CODEC = simpleCodec(ObsidianQuarryStructure::new);
    public static final ResourceKey<Structure> KEY = ResourceKey.create(Registries.STRUCTURE, EndOverhaul.id("obsidian_quarry"));
    /** The structure set's salt (its JSON): {@link io.github.rowena151.endoverhaul.worldgen.BigSpireDensity} keeps spires off the sites. */
    public static final int SALT = 74125963;
    /** The Ender Relay set (its JSON): a quarry never cuts into a spot a shrine could start on. */
    private static final int RELAY_SPACING = 20, RELAY_SEPARATION = 8, RELAY_SALT = 52817361;

    public ObsidianQuarryStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        if (!QuarryConfig.enabled()) return Optional.empty();
        long seed = ctx.seed();
        ClusterLattice l = EndLattice.forSeed(seed);
        int cx0 = ctx.chunkPos().x, cz0 = ctx.chunkPos().z;
        int tries = 0;
        for (int[] d : candidates(QuarryConfig.searchChunks())) {
            int cx = cx0 + d[0], cz = cz0 + d[1];
            int x = (cx << 4) + 8, z = (cz << 4) + 8;
            if (!inBiome(ctx, x, z)) continue;
            if (!clearOfOthers(l, seed, x, z, cx, cz)) continue;
            if (++tries > QuarryConfig.maxTries()) break;
            Integer y = site(ctx, x, z);
            if (y == null) continue;
            BlockPos origin = new BlockPos(x, y, z);
            return Optional.of(new GenerationStub(origin, b -> b.addPiece(new ObsidianQuarryPiece(origin, seed))));
        }
        return Optional.empty();
    }

    /** Chunk offsets within {@code r} of the start chunk, nearest first (a fixed order, so every thread agrees). */
    static List<int[]> candidates(int r) {
        List<int[]> out = new ArrayList<>();
        for (int dx = -r; dx <= r; dx++)
            for (int dz = -r; dz <= r; dz++) out.add(new int[] {dx, dz});
        out.sort(Comparator.<int[]>comparingInt(a -> a[0] * a[0] + a[1] * a[1]).thenComparingInt(a -> a[0]).thenComparingInt(a -> a[1]));
        return out;
    }

    /** Whether the middle and four points out toward the footprint's corners lie in the structure's biomes. */
    private boolean inBiome(GenerationContext ctx, int x, int z) {
        int r = (int) Math.round(QuarryConfig.radius() * 0.8);
        for (int[] p : new int[][] {{0, 0}, {r, r}, {-r, r}, {r, -r}, {-r, -r}}) {
            var b = ctx.biomeSource().getNoiseBiome(QuartPos.fromBlock(x + p[0]), QuartPos.fromBlock(64), QuartPos.fromBlock(z + p[1]), ctx.randomState().sampler());
            if (!biomes().contains(b)) return false;
        }
        return true;
    }

    /** Clear of First wells, the Eyries' ground and every spot an Ender Relay shrine could start. Seed maths only. */
    static boolean clearOfOthers(ClusterLattice l, long seed, int x, int z, int cx, int cz) {
        if (!EndLattice.wells(seed).near(x, z, QuarryConfig.wellClearance()).isEmpty()) return false;
        if (!EyrieGen.clear(seed, x, z)) return false;
        int e = l.settings().endScale();
        Cluster c = l.nearestCluster((double) x / e, (double) z / e);
        if (c.distance((double) x / e, (double) z / e) * e < QuarryConfig.eyrieClearance()) return false;
        return !relayNear(seed, cx, cz, 2);
    }

    /** Whether an Ender Relay set's potential start chunk lies within {@code chunks} of chunk (cx, cz). */
    static boolean relayNear(long seed, int cx, int cz, int chunks) {
        WorldgenRandom r = new WorldgenRandom(new LegacyRandomSource(0L));
        for (int i = Math.floorDiv(cx - chunks, RELAY_SPACING); i <= Math.floorDiv(cx + chunks, RELAY_SPACING); i++)
            for (int j = Math.floorDiv(cz - chunks, RELAY_SPACING); j <= Math.floorDiv(cz + chunks, RELAY_SPACING); j++) {
                r.setLargeFeatureWithSalt(seed, i, j, RELAY_SALT);
                int span = RELAY_SPACING - RELAY_SEPARATION;
                int sx = i * RELAY_SPACING + RandomSpreadType.LINEAR.evaluate(r, span), sz = j * RELAY_SPACING + RandomSpreadType.LINEAR.evaluate(r, span);
                if (Math.abs(sx - cx) <= chunks && Math.abs(sz - cz) <= chunks) return true;
            }
        return false;
    }

    /**
     * The ground's top y at the pit's middle (x, z), or null where the footprint isn't dry ground level to within
     * {@code quarry.maxStep}, or the island isn't thick enough under the deepest cut a pit may have.
     */
    private static Integer site(GenerationContext ctx, int x, int z) {
        // the deep layer's slabs are not ground (see FirstWellStructure)
        int floor = Math.max(Math.max(ctx.heightAccessor().getMinBuildHeight() + 2, ctx.chunkGenerator().getSeaLevel() + 1),
                io.github.rowena151.endoverhaul.config.UnderConfig.biomeTop() + 1);
        int y = FirstWellStructure.ground(ctx, x, z);
        if (y <= floor) return null;
        int r = QuarryConfig.radius(), h = (int) Math.round(r * 0.7), q = r / 2, step = QuarryConfig.maxStep();
        for (int[] d : new int[][] {{r, 0}, {-r, 0}, {0, r}, {0, -r}, {h, h}, {-h, h}, {h, -h}, {-h, -h}, {q, 0}, {-q, 0}, {0, q}, {0, -q}}) {
            int g = FirstWellStructure.ground(ctx, x + d[0], z + d[1]);
            if (g <= floor || Math.abs(g - y) > step) return null;
        }
        int deepest = QuarryConfig.tiersMax() * QuarryConfig.stepHeight();
        if (y - deepest - 3 <= ctx.heightAccessor().getMinBuildHeight() + 1) return null;
        for (int[] d : new int[][] {{0, 0}, {q, 0}, {-q, 0}, {0, q}, {0, -q}}) {
            var col = ctx.chunkGenerator().getBaseColumn(x + d[0], z + d[1], ctx.heightAccessor(), ctx.randomState());
            for (int k = deepest + 1; k <= deepest + 3; k++) {
                var s = col.getBlock(y - k);
                if (s.isAir() || !s.getFluidState().isEmpty()) return null; // the cut would break through the island's underside
            }
        }
        // Every floor the pit lays must meet the island within its foundation's reach: on a thin island's edge the
        // terraces' outer floors would hang over the void (seed 77). Checked on a 2-block grid of the plan.
        QuarryLayout plan = new QuarryLayout(ctx.seed() ^ new BlockPos(x, y, z).asLong(), r, QuarryConfig.tiersMin(), QuarryConfig.tiersMax(), QuarryConfig.stepHeight());
        for (int dx = -plan.span(); dx <= plan.span(); dx += 2)
            for (int dz = -plan.span(); dz <= plan.span(); dz += 2) {
                int d = plan.depth(dx, dz);
                if (d == 0) continue;
                var s = ctx.chunkGenerator().getBaseColumn(x + dx, z + dz, ctx.heightAccessor(), ctx.randomState()).getBlock(y - d - ObsidianQuarryPiece.FOUNDATION - 1);
                if (s.isAir() || !s.getFluidState().isEmpty()) return null;
            }
        return y;
    }

    /**
     * Whether a quarry could stand within {@code clear} blocks of End (x, z), from the seed alone (no chunk
     * generated): a potential start chunk round there whose search reaches Obsidian Wastes land. A bound: true may
     * still find no quarry. For {@link io.github.rowena151.endoverhaul.worldgen.BigSpireDensity}. Thread safe.
     */
    public static boolean mayStandNear(ClusterLattice l, int x, int z, int clear) {
        if (!QuarryConfig.enabled()) return false;
        int spacing = QuarryConfig.spacing(), sep = QuarryConfig.separation(), search = QuarryConfig.searchChunks();
        int reach = clear + QuarryConfig.radius() + 3;
        int c0x = (x - reach) >> 4, c1x = (x + reach) >> 4, c0z = (z - reach) >> 4, c1z = (z + reach) >> 4;
        WorldgenRandom r = new WorldgenRandom(new LegacyRandomSource(0L));
        long seed = l.seed();
        for (int i = Math.floorDiv(c0x - search, spacing); i <= Math.floorDiv(c1x + search, spacing); i++)
            for (int j = Math.floorDiv(c0z - search, spacing); j <= Math.floorDiv(c1z + search, spacing); j++) {
                r.setLargeFeatureWithSalt(seed, i, j, SALT);
                int sx = i * spacing + RandomSpreadType.LINEAR.evaluate(r, spacing - sep), sz = j * spacing + RandomSpreadType.LINEAR.evaluate(r, spacing - sep);
                for (int[] d : candidates(search)) {
                    int cx = sx + d[0], cz = sz + d[1];
                    if (cx < c0x || cx > c1x || cz < c0z || cz > c1z) continue;
                    int bx = (cx << 4) + 8, bz = (cz << 4) + 8;
                    if (Math.hypot(bx - x, bz - z) > reach) continue;
                    if (EndBiomes.zone(l, bx, bz) == EndZones.Zone.OBSIDIAN && ClusterIslandsDensity.height(l, bx, bz) > 0) return true;
                }
            }
        return false;
    }

    @Override
    public StructureType<?> type() {
        return ModQuarry.QUARRY_STRUCTURE.get();
    }
}
