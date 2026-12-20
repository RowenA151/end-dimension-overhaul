package io.github.rowena151.endoverhaul.structure;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.registry.ModRift;
import java.util.Arrays;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/**
 * The XP Altar: a ruined shrine ringed with the sculk it burns to repair Rift Gates. It no longer generates on its
 * own (Rowen, 2026-12-18: not in the Overworld): its biome tag {@code #endoverhaul:has_structure/xp_altar} is empty,
 * so the altar is crafted. A datapack that adds biomes to that tag brings the shrine back there.
 * The site's floor sits at the median ground height under it, so on a slope it cuts into the high side and stands
 * on footings, piers and arches on the low side. The ground is sampled across the whole site, and a site over a
 * ravine or cliff edge moves a few steps aside or is skipped, as are sites in water.
 */
public class XpAltarStructure extends Structure {
    public static final MapCodec<XpAltarStructure> CODEC = simpleCodec(XpAltarStructure::new);
    /** Ground rise across the site past which no altar is placed. */
    private static final int STEEPEST = 12;

    public XpAltarStructure(StructureSettings settings) {
        super(settings);
    }

    /** Deepest drop below the floor, anywhere under the site, that footings, piers and arches may bridge. */
    private static final int DEEPEST = 7;

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        int x0 = ctx.chunkPos().getMiddleBlockX(), z0 = ctx.chunkPos().getMiddleBlockZ();
        // The chunk's middle first; if the ground there is broken (a ravine, a cliff edge), a few steps aside.
        int[][] tries = {{0, 0}, {6, 0}, {-6, 0}, {0, 6}, {0, -6}};
        Site best = null;
        for (int[] t : tries) {
            Site s = survey(ctx, x0 + t[0], z0 + t[1]);
            if (s != null && (best == null || s.score() < best.score())) best = s;
            if (best != null && best.score() <= 4) break;
        }
        if (best == null) return Optional.empty();
        BlockPos center = best.center();
        long seed = ctx.seed();
        int pick = ctx.random().nextInt(XpAltarPiece.VARIANTS * 4);
        return Optional.of(new GenerationStub(center, b -> b.addPiece(new XpAltarPiece(center, seed, pick % XpAltarPiece.VARIANTS, pick / XpAltarPiece.VARIANTS))));
    }

    /** A place the site could stand: its centre (the floor's standing level) and how badly the ground fits it. */
    private record Site(BlockPos center, int score) {}

    /**
     * The ground under a site centred on (x, z), sampled on three rings out to the site's edge so a ravine or cliff
     * under it shows: null where it can't stand (in water, too steep, or over a drop deeper than footings bridge).
     */
    private static Site survey(GenerationContext ctx, int x, int z) {
        var gen = ctx.chunkGenerator();
        int sea = gen.getSeaLevel();
        // Three rings round the middle (8, 8 and 12 points at 3, 6 and 9 blocks): out past the chapel's porch.
        int n = 29;
        int[] h = new int[n];
        int wet = 0;
        for (int i = 0; i < n; i++) {
            int sx = x, sz = z;
            if (i > 0) {
                int ring = i <= 8 ? 0 : i <= 16 ? 1 : 2, k = ring == 0 ? i - 1 : ring == 1 ? i - 9 : i - 17, per = ring == 2 ? 12 : 8;
                double a = k * 2 * Math.PI / per + ring * Math.PI / 8;
                double r = 3 + 3 * ring;
                sx += (int) Math.round(Math.cos(a) * r);
                sz += (int) Math.round(Math.sin(a) * r);
            }
            int floor = gen.getFirstOccupiedHeight(sx, sz, Heightmap.Types.OCEAN_FLOOR_WG, ctx.heightAccessor(), ctx.randomState());
            int top = gen.getFirstOccupiedHeight(sx, sz, Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
            if (top > floor || floor <= sea) {
                if (i == 0) return null; // not in water
                wet++;
            }
            h[i] = floor;
        }
        if (wet > 3) return null;
        int[] sorted = h.clone();
        Arrays.sort(sorted);
        int median = Math.max(sorted[n / 2], sea);
        if (sorted[n - 1] - sorted[0] > STEEPEST) return null;
        // A drop under any of it deeper than footings and piers bridge, and it's off.
        int drop = 0, rise = 0;
        for (int i = 0; i < n; i++) {
            drop = Math.max(drop, median - h[i]);
            rise = Math.max(rise, h[i] - median);
        }
        if (drop > DEEPEST) return null;
        // The floor's top face is the median ground; the piece's origin is where one stands on it.
        return new Site(new BlockPos(x, median + 1, z), 2 * drop + rise + (sorted[n - 1] - sorted[0]) / 2);
    }

    /**
     * Whether a tree starting at {@code pos} would stand in an XP Altar's clearing ({@link XpAltarPiece#CLEARING} of its
     * centre). Reads the structure references of the tree's own chunk and the starts they name: world-gen safe.
     */
    public static boolean inClearing(net.minecraft.world.level.WorldGenLevel level, BlockPos pos) {
        var structure = level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE).get(KEY);
        // No biome takes the shrine (its tag is empty unless a datapack fills it): nothing to clear round, so a tree
        // asks no chunks at all.
        if (structure == null || structure.biomes().size() == 0) return false;
        // A site's box reaches every chunk its floor touches; the clearing goes a few blocks past it, so the chunks
        // round the tree's are asked too (all inside the region a feature may read).
        int tx = pos.getX() >> 4, tz = pos.getZ() >> 4;
        java.util.Set<Long> seen = new java.util.HashSet<>();
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) {
                if (!level.hasChunk(tx + dx, tz + dz)) continue;
                for (long ref : level.getChunk(tx + dx, tz + dz, net.minecraft.world.level.chunk.status.ChunkStatus.STRUCTURE_REFERENCES)
                        .getReferencesForStructure(structure)) {
                    if (!seen.add(ref)) continue;
                    int cx = net.minecraft.world.level.ChunkPos.getX(ref), cz = net.minecraft.world.level.ChunkPos.getZ(ref);
                    if (!level.hasChunk(cx, cz)) {
                        // Its start's chunk is past what this feature may read: the site stands within a few steps
                        // of that chunk's middle, so go by the middle.
                        double ddx = pos.getX() - (cx * 16 + 8), ddz = pos.getZ() - (cz * 16 + 8);
                        if (ddx * ddx + ddz * ddz <= (XpAltarPiece.CLEARING - 2) * (XpAltarPiece.CLEARING - 2)) return true;
                        continue;
                    }
                    var start = level.getChunk(cx, cz, net.minecraft.world.level.chunk.status.ChunkStatus.STRUCTURE_STARTS).getStartForStructure(structure);
                    if (start == null || !start.isValid()) continue;
                    for (var piece : start.getPieces()) {
                        if (!(piece instanceof XpAltarPiece altar)) continue;
                        BlockPos c = altar.center();
                        double ddx = pos.getX() - c.getX(), ddz = pos.getZ() - c.getZ();
                        if (ddx * ddx + ddz * ddz <= XpAltarPiece.CLEARING * XpAltarPiece.CLEARING) return true;
                    }
                }
            }
        return false;
    }

    public static final net.minecraft.resources.ResourceKey<Structure> KEY = net.minecraft.resources.ResourceKey.create(
            net.minecraft.core.registries.Registries.STRUCTURE, io.github.rowena151.endoverhaul.EndOverhaul.id("xp_altar"));

    @Override
    public StructureType<?> type() {
        return ModRift.XP_ALTAR_STRUCTURE.get();
    }
}
