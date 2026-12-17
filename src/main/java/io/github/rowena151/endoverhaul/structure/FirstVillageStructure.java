package io.github.rowena151.endoverhaul.structure;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/**
 * A First village (docs/07): a Void Well with its Heart on a Wastes island, never inside or near a domain, a few
 * standing stones and sculk around it. The First themselves arrive when the Heart first ticks.
 */
public class FirstVillageStructure extends Structure {
    public static final MapCodec<FirstVillageStructure> CODEC = simpleCodec(FirstVillageStructure::new);

    public FirstVillageStructure(StructureSettings settings) {
        super(settings);
    }

    /** True if End (x, z) and every point {@code clearance} around it lie outside every domain. Pure lattice maths. */
    public static boolean inWastes(ClusterLattice l, int x, int z, int clearance) {
        double e = l.settings().endScale();
        for (int[] d : new int[][] {{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}}) {
            double px = (x + d[0] * clearance * (d[0] != 0 && d[1] != 0 ? 0.7071 : 1)) / e, pz = (z + d[1] * clearance * (d[0] != 0 && d[1] != 0 ? 0.7071 : 1)) / e;
            if (l.domainAt(px, pz).isPresent()) return false; // never in any dragon's domain, a wild one's included
        }
        return true;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        int x = ctx.chunkPos().getMiddleBlockX(), z = ctx.chunkPos().getMiddleBlockZ();
        ClusterLattice l = EndLattice.forSeed(ctx.seed());
        if (!inWastes(l, x, z, EndOverhaulConfig.villageClearance())) return Optional.empty();
        if (!EndLattice.gates(ctx.seed()).near(x, z, 96).isEmpty()) return Optional.empty();
        // Dry land above the void-tear ocean: solid ground with nothing liquid over it, everywhere under the camp.
        int floor = Math.max(ctx.heightAccessor().getMinBuildHeight() + 2, ctx.chunkGenerator().getSeaLevel() + 1);
        int y = ground(ctx, x, z);
        if (y <= floor) return Optional.empty();
        for (int[] d : new int[][] {{-4, -4}, {-4, 4}, {4, -4}, {4, 4}, {0, 6}, {6, 0}, {0, -6}, {-6, 0}}) {
            int h = ground(ctx, x + d[0], z + d[1]);
            if (h <= floor || Math.abs(h - y) > 3) return Optional.empty();
        }
        BlockPos center = new BlockPos(x, y, z); // the well's surface is level with the ground
        // The role sites: a side has one where the ground under its whole footprint is dry and near the well's level.
        // A site's level is the ground at its door (the column just outside it, toward the well), so the building's
        // floor meets the ground there; the rest of its footprint may fall away up to 3 (a foundation fills under it)
        // but rise no more than 1 (it is never dug into a slope).
        int[] sites = new int[4];
        int[][] out = FirstVillagePiece.OUT;
        for (int k = 0; k < 4; k++) {
            int cx = x + out[k][0] * FirstVillagePiece.SITE, cz = z + out[k][1] * FirstVillagePiece.SITE;
            int h = ground(ctx, cx - out[k][0] * 3, cz - out[k][1] * 3);
            boolean ok = h > floor && Math.abs(h - y) <= 3;
            // The whole footprint (2 in front of the centre to 3 behind it, 3 either side) and its eaves.
            for (int[] d : new int[][] {{0, 0}, {-2, -3}, {-2, 3}, {3, -3}, {3, 3}, {3, 0}, {0, -3}, {0, 3}}) {
                int hh = ground(ctx, cx + out[k][0] * d[0] - out[k][1] * d[1], cz + out[k][1] * d[0] + out[k][0] * d[1]);
                if (hh <= floor || hh - h > 1 || h - hh > 3) ok = false;
            }
            sites[k] = ok ? h - y + 1 : FirstVillagePiece.NO_SITE; // the first air over the ground at the door, relative to the well's surface
        }
        int[] camps = new int[4], gateways = new int[4];
        for (int q = 0; q < 4; q++) {
            // A small camp on each diagonal where the ground is dry and near level under its 5x5.
            int cx = x + FirstVillagePiece.DIAG[q][0] * FirstVillagePiece.CAMP, cz = z + FirstVillagePiece.DIAG[q][1] * FirstVillagePiece.CAMP;
            int h = ground(ctx, cx, cz);
            boolean ok = h > floor && Math.abs(h - y) <= 3;
            for (int[] d : new int[][] {{-2, -2}, {-2, 2}, {2, -2}, {2, 2}})
                if (Math.abs(ground(ctx, cx + d[0], cz + d[1]) - h) > 1) ok = false;
            camps[q] = ok ? h - y + 1 : FirstVillagePiece.NO_SITE;
            // A gateway across each cardinal path: two posts either side of it, on dry ground near level.
            int gx = x + out[q][0] * FirstVillagePiece.GATE, gz = z + out[q][1] * FirstVillagePiece.GATE;
            int h1 = ground(ctx, gx - out[q][1] * 2, gz + out[q][0] * 2), h2 = ground(ctx, gx + out[q][1] * 2, gz - out[q][0] * 2);
            // ...and with ground beyond it, so it doesn't open onto the void.
            int beyond = ground(ctx, gx + out[q][0] * 4, gz + out[q][1] * 4);
            gateways[q] = h1 > floor && h2 > floor && beyond > floor && Math.abs(h1 - h2) <= 1 && Math.abs(h1 - y) <= 3 && Math.abs(h2 - y) <= 3
                    && Math.abs(beyond - y) <= 4 ? Math.max(h1, h2) - y + 1 : FirstVillagePiece.NO_SITE;
        }
        // A yard (a garden, a store, a shrine, a workyard) on each cardinal side and diagonal, where its 5x5 is dry and
        // near level; the piece builds those whose side has no house or camp.
        int[] yards = new int[8];
        for (int i = 0; i < 8; i++) {
            int[] d = i < 4 ? out[i] : FirstVillagePiece.DIAG[i - 4];
            int dist = i < 4 ? FirstVillagePiece.YARD : FirstVillagePiece.CAMP;
            yards[i] = yardLevel(ctx, x + d[0] * dist, z + d[1] * dist, y, floor);
        }
        // The Wayfinder points to the nearest Lattice Gate within wayfinderRange, by its larger axis.
        int gateDir = -1;
        var gates = EndLattice.gates(ctx.seed()).near(x, z, EndOverhaulConfig.wayfinderRange());
        if (!gates.isEmpty()) {
            var nearest = java.util.Collections.min(gates, java.util.Comparator.comparingDouble(g -> g.distance(x, z)));
            gateDir = io.github.rowena151.endoverhaul.first.Wayfinder.pointing(nearest.x() - x, nearest.z() - z).get2DDataValue();
        }
        long seed = ctx.seed();
        int gate = gateDir;
        return Optional.of(new GenerationStub(center, b -> b.addPiece(new FirstVillagePiece(center, seed, sites, gate, camps, gateways, yards))));
    }

    /** A yard's first air over its ground at (cx, cz), relative to the well's surface y, or NO_SITE where its 5x5 is wet, void or uneven. */
    private static int yardLevel(GenerationContext ctx, int cx, int cz, int y, int floor) {
        int h = ground(ctx, cx, cz);
        if (h <= floor || Math.abs(h - y) > 3) return FirstVillagePiece.NO_SITE;
        for (int[] d : new int[][] {{-2, -2}, {-2, 2}, {2, -2}, {2, 2}, {0, 2}, {2, 0}, {0, -2}, {-2, 0}}) {
            int hh = ground(ctx, cx + d[0], cz + d[1]);
            if (hh <= floor || hh - h > 1 || h - hh > 2) return FirstVillagePiece.NO_SITE;
        }
        return h - y + 1;
    }

    /**
     * Whether a First village may start within {@code chunks} chunks of {@code pos}: a chunk its spread placement would
     * try (whether or not the ground there then takes it). Other structures stay off a village's wider footprint.
     */
    public static boolean villageMayStartNear(GenerationContext ctx, net.minecraft.world.level.ChunkPos pos, int chunks) {
        var set = ctx.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE_SET)
                .get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(io.github.rowena151.endoverhaul.EndOverhaul.MODID, "first_village"));
        if (set == null || !(set.placement() instanceof net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement spread)) return false;
        for (int dx = -chunks; dx <= chunks; dx++)
            for (int dz = -chunks; dz <= chunks; dz++) {
                var c = spread.getPotentialStructureChunk(ctx.seed(), pos.x + dx, pos.z + dz);
                if (c.x == pos.x + dx && c.z == pos.z + dz) return true;
            }
        return false;
    }

    /** Solid ground height, or the minimum build height where the column ends in the void-tear ocean. Public for the Relay. */
    public static int ground(GenerationContext ctx, int x, int z) {
        int solid = ctx.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, ctx.heightAccessor(), ctx.randomState());
        int surface = ctx.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
        return solid == surface ? solid : ctx.heightAccessor().getMinBuildHeight();
    }

    @Override
    public StructureType<?> type() {
        return ModFirst.VILLAGE_STRUCTURE.get();
    }
}
