package io.github.rowena151.endoverhaul.worldgen;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModBloom;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModLith;
import io.github.rowena151.endoverhaul.registry.ModWorldgen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * The breath zone's ground (T13; every nest's, the Eyrie's and each wild dragon's), once per chunk at the end of decoration: where the dragon's breath hangs too thick to
 * live, the open ground is burnt (weak spots 2026-12-18, {@link io.github.rowena151.endoverhaul.dragon.BurnPattern}): a dark
 * core of Scorched End Stone, burn fans streaked out from the perch fading through Crusted End Stone, and a bleached rim of
 * Worn End Stone that thins out across the zone's loose fringe, and any moss, sprout or litter a neighbour spilled over it withers. Only the natural ground (End Stone, the
 * Grove soils, Breath Moss, Tendril Mat) is touched, and never in a chunk another structure reaches into; the Roost
 * keeps its own ground as far as its hill's foot can reach and the Spire its footprint. In the fringe a column is
 * scoured only where the same per-block draw that keeps flora out says it is lifeless, so the edge stays ragged.
 *
 * <p>Uses only the chunk being decorated, the seed and pure lattice maths: thread safe, no ServerLevel.
 */
public class BreathScourFeature extends Feature<NoneFeatureConfiguration> {
    public BreathScourFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        long seed = level.getSeed();
        int x0 = (ctx.origin().getX() >> 4) << 4, z0 = (ctx.origin().getZ() >> 4) << 4;
        int max = EndOverhaulConfig.breathZoneMaxRadius(), edge = EndOverhaulConfig.breathZoneEdge();
        if (max <= 0) return false;
        // Every nest's zone: the Eyrie's perch (first) and each wild dragon's nest round it.
        java.util.List<int[]> nests = EyrieGen.nests(seed, x0 + 8, z0 + 8);
        int[] perch = nests.get(0);
        double reach = max + edge + 12; // 12 > half a chunk's diagonal
        boolean near = false;
        for (int[] p : nests) {
            double cdx = x0 + 8 - p[0], cdz = z0 + 8 - p[1];
            if (cdx * cdx + cdz * cdz <= reach * reach) near = true;
        }
        if (!near) return false;
        java.util.List<BoundingBox> built = built(level, x0 >> 4, z0 >> 4);
        if (built == null) return false;
        int nest = io.github.rowena151.endoverhaul.structure.EyrieArenaPiece.roost(); // its burn on the hill's own bands made a speckle of them
        BlockState scorched = ModGround.SCORCHED_END_STONE.get().defaultBlockState();
        BlockState worn = ModLith.WORN_END_STONE.get().defaultBlockState();
        BlockState crusted = ModGround.CRUSTED_END_STONE.get().defaultBlockState();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int changed = 0;
        for (int i = 0; i < 256; i++) {
            int x = x0 + (i & 15), z = z0 + (i >> 4);
            double dx = x - perch[0], dz = z - perch[1];
            if (dx * dx + dz * dz <= nest * nest) continue; // the Roost lays its own ground
            if (near(built, x, z)) continue;
            double t = EyrieGen.breathDepth(seed, x + 0.5, z + 0.5);
            // In the fringe a column lives or not by the same draw that lets flora root there.
            if (t <= 0 || EyrieGen.inSpire(seed, x + 0.5, z + 0.5, 2) || !EyrieGen.inNest(seed, x + 0.5, z + 0.5)) continue;
            int y = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, Heightmap.Types.WORLD_SURFACE, x, z) - 1;
            if (y <= level.getMinBuildHeight() + 1) continue;
            BlockState s = level.getBlockState(m.set(x, y, z));
            // Down through anything that lives on the ground: it withers.
            while (flora(s) && y > level.getMinBuildHeight() + 1) {
                level.setBlock(m, Blocks.AIR.defaultBlockState(), 2);
                s = level.getBlockState(m.set(x, --y, z));
            }
            if (!ground(s)) continue;
            BlockState above = level.getBlockState(m.set(x, y + 1, z));
            // A stray chorus keeps its root and a Breathbloom its moss (it is a point of interest).
            if (above.is(Blocks.CHORUS_PLANT) || above.is(Blocks.CHORUS_FLOWER) || above.getBlock() instanceof io.github.rowena151.endoverhaul.bloom.BreathbloomBlock) continue;
            // The burn (BurnPattern): a dark core, fans streaked out from the perch, a crusted middle, a bleached rim.
            BlockState to = switch (EyrieGen.burn(seed, nests, x, z)) {
                case SCORCHED -> scorched;
                case CRUSTED -> crusted;
                case BLEACHED -> worn;
                case NONE -> s.is(ModBloom.BREATH_MOSS.get()) || s.is(ModWorldgen.TENDRIL_MAT.get()) ? Blocks.END_STONE.defaultBlockState() : null;
            };
            if (above.isAir() && EyrieGen.furrow(seed, nests, x, z)) {
                // where a Ragwing drags to a stop before its nest: a block deep, down to pale stone in the burn and to dark, cracked stone past it
                BlockState below = level.getBlockState(m.set(x, y - 1, z));
                if (!ground(below)) continue;
                level.setBlock(m, to == null || to == worn ? crusted : worn, 2);
                level.setBlock(m.set(x, y, z), Blocks.AIR.defaultBlockState(), 2);
                changed++;
                continue;
            }
            if (to == null || s.is(to.getBlock())) continue;
            level.setBlock(m.set(x, y, z), to, 2);
            changed++;
            if (!above.isAir() && !above.canSurvive(level, m.set(x, y + 1, z))) level.setBlock(m, Blocks.AIR.defaultBlockState(), 2);
        }
        return changed > 0;
    }

    /** Blocks round a structure's pieces whose ground stays as it was built. */
    private static final int CLEAR = 2;

    /**
     * The boxes of the pieces in chunk (cx, cz) of every structure but the Roost (whose ground is its own business, and is
     * scorched too): the landing, the arrival room, a rift gate's half, a Relay. Their End Stone is built, not natural, so
     * the scour leaves it alone, but only there: a whole chunk left out cut the burn off along a straight line. Null when
     * a piece can't be known. Reads the starts from their own chunks, as vanilla's decoration does: thread safe.
     */
    @org.jetbrains.annotations.Nullable
    private static java.util.List<BoundingBox> built(WorldGenLevel level, int cx, int cz) {
        var refs = level.getChunk(cx, cz).getAllReferences();
        if (refs.isEmpty()) return java.util.List.of();
        var reg = level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
        BoundingBox area = new BoundingBox((cx << 4) - CLEAR, Integer.MIN_VALUE, (cz << 4) - CLEAR, (cx << 4) + 15 + CLEAR, Integer.MAX_VALUE, (cz << 4) + 15 + CLEAR);
        java.util.List<BoundingBox> out = new java.util.ArrayList<>();
        for (var e : refs.entrySet()) {
            var key = reg.getKey(e.getKey());
            if (key != null && key.getNamespace().equals(io.github.rowena151.endoverhaul.EndOverhaul.MODID) && ROOST.contains(key.getPath())) continue;
            for (long ref : e.getValue()) {
                var at = new net.minecraft.world.level.ChunkPos(ref);
                if (Math.max(Math.abs(at.x - cx), Math.abs(at.z - cz)) > 8) return null; // farther than decoration may read
                var start = level.getChunk(at.x, at.z, net.minecraft.world.level.chunk.status.ChunkStatus.STRUCTURE_STARTS).getStartForStructure(e.getKey());
                if (start == null) return null;
                if (start.isValid()) for (var piece : start.getPieces()) if (piece.getBoundingBox().intersects(area)) out.add(piece.getBoundingBox());
            }
        }
        return out;
    }

    private static boolean near(java.util.List<BoundingBox> built, int x, int z) {
        for (BoundingBox b : built)
            if (x >= b.minX() - CLEAR && x <= b.maxX() + CLEAR && z >= b.minZ() - CLEAR && z <= b.maxZ() + CLEAR) return true;
        return false;
    }

    private static final java.util.Set<String> ROOST = java.util.Set.of("eyrie_arena", "eyrie_spire");

    /** Natural open ground the breath scours: End Stone, the Grove soils, Breath Moss and Tendril Mat. */
    private static boolean ground(BlockState s) {
        return s.is(ModGround.END_GROUND) || s.is(ModBloom.BREATH_MOSS.get()) || s.is(ModWorldgen.TENDRIL_MAT.get());
    }

    /** Small life lying on the ground: moss carpet, sprouts and chorus litter (a Breathbloom is a point of interest: its root is kept out instead). */
    private static boolean flora(BlockState s) {
        return s.is(ModGround.BREATH_MOSS_CARPET.get()) || s.getBlock() instanceof io.github.rowena151.endoverhaul.chorus.GroveSproutBlock
                || s.getBlock() instanceof io.github.rowena151.endoverhaul.chorus.ChorusLitterBlock;
    }
}
