package io.github.rowena151.endoverhaul.structure;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.FirstWellSites;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/**
 * A First well site (1.0.0, "The First"): a well of First Liquid round its Heart, the First's portal, with a few
 * weathered ruin fragments, one to three starter cairns, and round the court the shells of the houses the First once kept
 * ({@link FirstHouse}; 2026-12-22). They are ruins: "they live there but it cannot sustain them".
 * One stands at every site of {@link FirstWellSites} (the placement offers no other chunk): on the ground at the
 * ground's height (with a small islet filling under it where the ground is broken), and only over the void on an islet
 * raised at {@code firstWells.isletY}. Registered as {@code endoverhaul:first_village}.
 */
public class FirstWellStructure extends Structure {
    public static final MapCodec<FirstWellStructure> CODEC = simpleCodec(FirstWellStructure::new);

    public FirstWellStructure(StructureSettings settings) {
        super(settings);
    }

    /** True if End (x, z) and every point {@code clearance} around it lie outside every domain. Pure lattice maths. */
    public static boolean inWastes(ClusterLattice l, int x, int z, int clearance) {
        return FirstWellSites.inWastes(l, x, z, clearance);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        var site = EndLattice.wells(ctx.seed()).siteInChunk(ctx.chunkPos().x, ctx.chunkPos().z);
        if (site.isEmpty()) return Optional.empty();
        int x = site.get().x(), z = site.get().z();
        // The deep layer's slabs (deep_shelf, up to its biomeTop) are not ground: over the void a well stands on its
        // islet, not 90 blocks down on a slab (Dec 21: such wells were refused by their biome and never built).
        int floor = Math.max(Math.max(ctx.heightAccessor().getMinBuildHeight() + 2, ctx.chunkGenerator().getSeaLevel() + 1),
                io.github.rowena151.endoverhaul.config.UnderConfig.biomeTop() + 1);
        int y = ground(ctx, x, z);
        // The ground holds a well where it is dry and near level under the well and its court; else an islet carries it.
        boolean islet = y <= floor;
        if (!islet)
            for (int[] d : new int[][] {{-3, -3}, {-3, 3}, {3, -3}, {3, 3}, {0, 5}, {5, 0}, {0, -5}, {-5, 0}}) {
                int h = ground(ctx, x + d[0], z + d[1]);
                if (h <= floor || Math.abs(h - y) > 3) islet = true;
            }
        if (islet && y <= floor) {
            // Over the void: the islet stands at its configured height, but never inside what is there. Where there is
            // ground (only too broken round the well) the islet is raised level with it instead, at the ground's height.
            int top = ctx.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
            y = top > floor ? top : Math.max(EndOverhaulConfig.wellIsletY(), floor + 4);
            y = Math.min(y, ctx.heightAccessor().getMaxBuildHeight() - 20);
        }
        BlockPos centre = new BlockPos(x, y, z); // the well's surface, level with the ground (or the islet's top)
        long seed = ctx.seed();
        boolean isl = islet;
        // Its age (w5 ticket C): from the seed and lattice alone, so world gen, Offerings and Jade agree.
        var age = io.github.rowena151.endoverhaul.config.WellAgeConfig.age(seed, x, z);
        int sides = age == io.github.rowena151.endoverhaul.lattice.FirstWellSites.Age.OLD && !isl ? vaultSides(ctx, x, y, z, floor) : FirstWellPiece.ALL_SIDES;
        // Its houses (2026-12-22) are settled here, off the noise, and saved with the piece: every chunk builds the same ones.
        // Land that falls short is raised to the well's level by the piece (FirstWellPiece#raiseVillage), so it reads as such.
        int low = floor, at = y;
        var houses = FirstWellPiece.planHouses(centre, seed, isl, age, sides, (dx, dz) -> {
            int h = ground(ctx, x + dx, z + dz);
            return h <= low || h < at - FirstWellPiece.RAISE_UNDER ? 0 : h - at;
        });
        return Optional.of(new GenerationStub(centre, b -> b.addPiece(new FirstWellPiece(centre, seed, isl, age, sides, houses))));
    }

    /**
     * The axes (bit k: +x, +z, -x, -z) where an old well on natural ground has ground for its reliquary niche: dry
     * ground no more than 4 below the well's surface at the corners of the spots the niche may take (its radius, a
     * block or two in toward the Heart, two aside). Read from the noise (C2ME safe), so the niche never hangs over an
     * island's edge; with none, the well has no niche.
     */
    static int vaultSides(GenerationContext ctx, int x, int y, int z, int floor) {
        int r = io.github.rowena151.endoverhaul.config.WellAgeConfig.oldVaultRadius(), sides = 0;
        int[][] axes = {{1, 0}, {0, 1}, {-1, 0}, {0, -1}};
        for (int k = 0; k < 4; k++) {
            int ux = axes[k][0], uz = axes[k][1], px = -uz, pz = ux;
            boolean ok = true;
            for (int[] dl : new int[][] {{r + 1, -3}, {r + 1, 3}, {r + 1, 0}, {r - 3, -3}, {r - 3, 3}}) {
                int h = ground(ctx, x + ux * dl[0] + px * dl[1], z + uz * dl[0] + pz * dl[1]);
                if (h <= floor || h < y - 4) {
                    ok = false;
                    break;
                }
            }
            if (ok) sides |= 1 << k;
        }
        return sides;
    }

    /**
     * Whether a First well may start within {@code chunks} chunks of {@code pos}: other structures stay off a well's
     * ground. Pure site maths, no registry lookup.
     */
    public static boolean wellMayStartNear(GenerationContext ctx, net.minecraft.world.level.ChunkPos pos, int chunks) {
        return wellSiteNear(ctx.seed(), pos.x, pos.z, chunks);
    }

    /** Whether a well site lies within {@code chunks} chunks (square) of chunk (cx, cz), from the seed alone. Thread safe. */
    public static boolean wellSiteNear(long seed, int cx, int cz, int chunks) {
        var wells = EndLattice.wells(seed);
        for (var s : wells.near(cx * 16 + 8, cz * 16 + 8, (chunks + 1) * 16 * 1.5))
            if (Math.abs(s.chunkX() - cx) <= chunks && Math.abs(s.chunkZ() - cz) <= chunks) return true;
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
