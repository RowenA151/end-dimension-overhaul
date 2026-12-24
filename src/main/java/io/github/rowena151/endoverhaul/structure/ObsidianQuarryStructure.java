package io.github.rowena151.endoverhaul.structure;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.DungeonConfig;
import io.github.rowena151.endoverhaul.config.QuarryConfig;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.registry.ModQuarry;
import io.github.rowena151.endoverhaul.rift.RiftExtraGates;
import io.github.rowena151.endoverhaul.worldgen.ClusterIslandsDensity;
import io.github.rowena151.endoverhaul.worldgen.EndBiomes;
import io.github.rowena151.endoverhaul.worldgen.EyrieGen;
import io.github.rowena151.endoverhaul.worldgen.LandColumns;
import io.github.rowena151.endoverhaul.worldgen.StructureSpots;
import io.github.rowena151.endoverhaul.worldgen.WildDungeonSites;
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
 * thick ground, clear of wells, Eyries, satellites, trial dungeons, rift outposts, End City and Ender Relay sites, and gives up where there is none.
 *
 * <p>Thread safe: reads only the immutable lattice, the seed, startup config, the biome source and the generator's
 * noise columns.
 */
public class ObsidianQuarryStructure extends Structure {
    public static final MapCodec<ObsidianQuarryStructure> CODEC = simpleCodec(ObsidianQuarryStructure::new);
    public static final ResourceKey<Structure> KEY = ResourceKey.create(Registries.STRUCTURE, EndOverhaul.id("obsidian_quarry"));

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

    /** Clear of First wells, the Eyries' ground, the satellites' arrival rooms and waystones, trial dungeons, rift outposts, and every spot an End City or Ender Relay shrine could start. Seed maths only. */
    static boolean clearOfOthers(ClusterLattice l, long seed, int x, int z, int cx, int cz) {
        if (!EndLattice.wells(seed).near(x, z, QuarryConfig.wellClearance()).isEmpty()) return false;
        if (!EyrieGen.clear(seed, x, z)) return false;
        int e = l.settings().endScale();
        Cluster c = l.nearestCluster((double) x / e, (double) z / e);
        if (c.distance((double) x / e, (double) z / e) * e < QuarryConfig.eyrieClearance()) return false;
        var s = l.nearestSatellite((double) x / e, (double) z / e);
        if (s != null && Math.hypot(s.x() * (double) e - x, s.z() * (double) e - z) < QuarryConfig.satelliteClearance()) return false;
        if (relayNear(seed, cx, cz, 2) || StructureSpots.nearEndCity(seed, cx, cz, QuarryConfig.cityClearance())) return false;
        // The quarry gives way, not the dungeon's site: that asks for Big Spires, which ask mayStandNear, so mayStandNear must never ask for dungeons.
        return !RiftExtraGates.meets(seed, List.of(ObsidianQuarryPiece.box(new BlockPos(x, 0, z))))
                && WildDungeonSites.near(l, x, z, dungeonClearance()).isEmpty();
    }

    /** Blocks between a quarry's middle and a free-standing dungeon's: the config's, but at least both their boxes, corner to corner. */
    private static int dungeonClearance() {
        int both = DungeonIslandPiece.reach(DungeonConfig.islandRadius()) + ObsidianQuarryPiece.reach();
        return Math.max(QuarryConfig.dungeonClearance(), (int) Math.ceil(both * Math.sqrt(2)));
    }

    /** Whether an Ender Relay set's potential start chunk lies within {@code chunks} of chunk (cx, cz). */
    static boolean relayNear(long seed, int cx, int cz, int chunks) {
        return StructureSpots.nearRelay(seed, cx, cz, chunks);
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
        LandColumns land = new LandColumns(ctx.chunkGenerator(), ctx.heightAccessor(), ctx.randomState());
        for (int[] d : new int[][] {{0, 0}, {q, 0}, {-q, 0}, {0, q}, {0, -q}})
            for (int k = deepest + 1; k <= deepest + 3; k++)
                if (!land.solid(x + d[0], y - k, z + d[1])) return null; // the cut would break through the island's underside
        // Every floor the pit lays must meet the island within its foundation's reach: on a thin island's edge the
        // terraces' outer floors would hang over the void (seed 77). Checked on a 2-block grid of the plan.
        QuarryLayout plan = new QuarryLayout(ctx.seed() ^ new BlockPos(x, y, z).asLong(), r, QuarryConfig.tiersMin(), QuarryConfig.tiersMax(), QuarryConfig.stepHeight());
        for (int dx = -plan.span(); dx <= plan.span(); dx += 2)
            for (int dz = -plan.span(); dz <= plan.span(); dz += 2) {
                int d = plan.depth(dx, dz);
                if (d == 0) continue;
                if (!land.solid(x + dx, y - d - ObsidianQuarryPiece.FOUNDATION - 1, z + dz)) return null;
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
                r.setLargeFeatureWithSalt(seed, i, j, StructureSpots.quarrySalt());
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
