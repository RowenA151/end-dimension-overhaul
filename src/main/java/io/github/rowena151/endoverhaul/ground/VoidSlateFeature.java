package io.github.rowena151.endoverhaul.ground;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.worldgen.BigSpireDensity;
import io.github.rowena151.endoverhaul.worldgen.SpireShape;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ImposterProtoChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Void Slate, the End's deepslate: every End Stone block with more than {@code ground.slateDepth} (give or take
 * {@code slateJitter}) blocks of rock over it, counted down from the last open air, becomes Void Slate. So island cores
 * and undersides are slate, while tops, cave floors and thin islands stay End Stone. The big spires keep their End
 * Stone (their rock is left alone). The few blocks of a Hoard Crystal vein ({@link GroundMath#hoardVein}) that fall
 * in the slate become Hoard Crystal instead. Runs last (top-layer step), after every feature that looks for End Stone.
 * Reads and writes only its own chunk, with the seed and the lattice's pure maths: thread safe.
 */
public class VoidSlateFeature extends Feature<NoneFeatureConfiguration> {
    public VoidSlateFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        if (!EndOverhaulConfig.voidSlate()) return false;
        WorldGenLevel level = ctx.level();
        BlockPos o = ctx.origin();
        int x0 = o.getX() & ~15, z0 = o.getZ() & ~15;
        ChunkAccess chunk = level.getChunk(x0 >> 4, z0 >> 4);
        long seed = level.getSeed();
        ClusterLattice lattice = EndOverhaulConfig.bigSpires() ? EndLattice.forSeed(seed) : null;
        BlockState slate = ModGround.VOID_SLATE.get().defaultBlockState();
        // Hoard Crystal veins (Rowen 2026-12-18): only where the rock is deep enough to be slate, so only in island cores.
        BlockState hoard = io.github.rowena151.endoverhaul.registry.ModHoard.HOARD_CRYSTAL.get().defaultBlockState();
        double hoardChance = EndOverhaulConfig.hoardCrystalChance();
        int hoardCell = EndOverhaulConfig.hoardCrystalCell();
        double hoardRadius = EndOverhaulConfig.hoardCrystalVeinRadius(), hoardFill = EndOverhaulConfig.hoardCrystalVeinFill();
        int depth = EndOverhaulConfig.slateDepth(), jitter = EndOverhaulConfig.slateJitter(), min = level.getMinBuildHeight();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        // a chunk still being generated; one already in the world (/place) must hear of every change
        boolean fresh = chunk instanceof ProtoChunk && !(chunk instanceof ImposterProtoChunk);
        int placed = 0;
        // V1-J: the Ribbons are thin strips and stay End Stone through (slate on them shows as a comb from the side)
        ClusterLattice tl = EndLattice.forSeed(seed);
        var ribbons = io.github.rowena151.endoverhaul.worldgen.EndBiomes.ribbons(tl);
        io.github.rowena151.endoverhaul.terrain.Ribbons.Column strip = new io.github.rowena151.endoverhaul.terrain.Ribbons.Column();
        // V1-J: a lifted island's cliffs stay End Stone (the vanilla look), its keel below still turns to slate
        var ts = io.github.rowena151.endoverhaul.config.TerrainShapeConfig.tallTerrain();
        var tt = io.github.rowena151.endoverhaul.terrain.TallTerrain.of(seed, ts);
        var scratch = new io.github.rowena151.endoverhaul.terrain.TallTerrain.Column();
        boolean lifted = io.github.rowena151.endoverhaul.worldgen.TallTerrainDensity.liftedIn(tl, x0 >> 4, z0 >> 4);
        // and so do the stacked islands' tops and the arches
        java.util.List<Object> features = io.github.rowena151.endoverhaul.worldgen.TallTerrainDensity.featuresIn(tl, x0 >> 4, z0 >> 4);
        // 1.0.0: the Inverted Shelf's hanging range stays End Stone below the island's vanilla bottom (pale spires under a dark core)
        boolean hanging = io.github.rowena151.endoverhaul.worldgen.TallTerrainDensity.hangingIn(tl, x0 >> 4, z0 >> 4);
        var hang = new io.github.rowena151.endoverhaul.terrain.InvertedShelf.Column();
        // a Breath Fen's Rookery Stack stays pale End Stone down to the hollow's floor, not banded with slate
        int stackFloor = io.github.rowena151.endoverhaul.fen.Rookery.holds(tl, x0 >> 4, z0 >> 4)
                ? Math.min(Math.min(chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, 0, 8), chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, 15, 8)),
                        Math.min(chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, 8, 0), chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, 8, 15))) - depth
                : Integer.MAX_VALUE;
        for (int lx = 0; lx < 16; lx++)
            for (int lz = 0; lz < 16; lz++) {
                int x = x0 + lx, z = z0 + lz;
                int top = chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, lx, lz);
                if (top <= min + depth) continue;
                SpireShape spire = lattice == null ? null : BigSpireDensity.spireFor(lattice, x, z);
                double ribbonLo = Double.POSITIVE_INFINITY, ribbonHi = Double.NEGATIVE_INFINITY;
                double liftFloor = lifted ? io.github.rowena151.endoverhaul.worldgen.TallTerrainDensity.liftFloor(tl, ts, tt, scratch, x, z) - 3 : Double.POSITIVE_INFINITY;
                if (ribbons != null && ribbons.mayHold(x, z)) {
                    io.github.rowena151.endoverhaul.worldgen.TallTerrainDensity.ribbonColumn(tl, x, z, strip);
                    if (strip.layers > 0) {
                        ribbonLo = strip.minY() - 1;
                        ribbonHi = strip.maxY() + 1;
                    }
                }
                double hangTop = Double.NEGATIVE_INFINITY;
                if (hanging) {
                    double f = io.github.rowena151.endoverhaul.worldgen.TallTerrainDensity.hangingColumn(tl, x, z, hang);
                    if (hang.any() || hang.shelves > 0) hangTop = io.github.rowena151.endoverhaul.terrain.TallTerrain.vanillaBottom(f)
                            - io.github.rowena151.endoverhaul.config.InvertedShelfConfig.slateGap();
                }
                int limit = GroundMath.slateDepth(seed, x, z, depth, jitter);
                int run = 0;
                LevelChunkSection section = null;
                for (int y = top; y >= min; y--) {
                    if (section == null || (y & 15) == 15) {
                        section = chunk.getSection(chunk.getSectionIndex(y));
                        if (section.hasOnlyAir()) { // sixteen blocks of open air
                            run = 0;
                            y &= ~15;
                            section = null;
                            continue;
                        }
                    }
                    BlockState s = section.getBlockState(lx, y & 15, lz);
                    if (s.isAir() || !s.getFluidState().isEmpty()) {
                        run = 0;
                        continue;
                    }
                    run++;
                    if (run <= limit || !s.is(Blocks.END_STONE)) continue;
                    // A ragged line, not a flat one: the first block past the limit is slate half the time.
                    if (run == limit + 1 && GroundMath.unit(seed, x, y, z) < 0.5) continue;
                    if (spire != null && spire.density(x, y, z) > 0) continue;
                    if (y >= ribbonLo && y <= ribbonHi) continue;
                    if (y >= liftFloor) continue;
                    if (y < hangTop) continue;
                    if (y >= stackFloor && Math.abs(lx - 8) <= 7 && Math.abs(lz - 8) <= 7) continue;
                    if (!features.isEmpty() && io.github.rowena151.endoverhaul.worldgen.TallTerrainDensity.inFeature(tt, features, x, y, z)) continue;
                    if (GroundMath.hoardVein(seed, x, y, z, hoardCell, hoardChance, hoardRadius, hoardFill)) chunk.setBlockState(m.set(x, y, z), hoard, false);
                    // Slate for End Stone changes no height map and no light, so it skips the chunk's own bookkeeping for both.
                    else if (fresh) section.setBlockState(lx, y & 15, lz, slate);
                    else chunk.setBlockState(m.set(x, y, z), slate, false);
                    placed++;
                }
            }
        return placed > 0;
    }
}
