package io.github.rowena151.endoverhaul.worldgen;

import io.github.rowena151.endoverhaul.biomelife.WayfarerUrnFeature;
import io.github.rowena151.endoverhaul.chorus.ChorusType;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.OpenLandConfig;
import io.github.rowena151.endoverhaul.ground.GroundMath;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.registry.ModLith;
import io.github.rowena151.endoverhaul.terrain.RibbonCurl;
import io.github.rowena151.endoverhaul.terrain.RibbonField;
import io.github.rowena151.endoverhaul.terrain.Ribbons;
import io.github.rowena151.endoverhaul.terrain.WindFin;
import io.github.rowena151.endoverhaul.terrain.WindStack;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * What the wind has done to the Ribbons (Dec 22): their windward edge curls up in long stretches ({@link RibbonCurl})
 * that the walk sweeps up into, and a scoured track of Worn End Stone wanders down the middle, where
 * Scutters dig well, and here and there a wind fin ({@link WindFin}) stands on it, with a drift
 * of dropped stone and chorus litter in its lee. All from the strips' own maths ({@link Ribbons}) at each column of this chunk, so neighbouring chunks
 * agree; it reads this chunk's blocks and writes only inside it (C2ME safe), and leaves structures alone.
 */
public class RibbonEdgeFeature extends Feature<NoneFeatureConfiguration> {
    private static final long TRACK_SALT = 0x1F83D9ABFB41BD6BL, FIN_SALT = 0x428A2F98D728AE22L, DRIFT_SALT = 0x7137449123EF65CDL;

    public RibbonEdgeFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        long seed = level.getSeed();
        ClusterLattice l = EndLattice.forSeed(seed);
        Ribbons ribbons = EndBiomes.ribbons(l);
        if (ribbons == null) return false;
        int cx = ctx.origin().getX() >> 4, cz = ctx.origin().getZ() >> 4, x0 = cx << 4, z0 = cz << 4;
        double e = l.settings().endScale(), wind = Math.toRadians(OpenLandConfig.windDegrees()), wx = Math.cos(wind), wz = Math.sin(wind);
        RibbonCurl curl = new RibbonCurl(seed, OpenLandConfig.curlHeight(), OpenLandConfig.curlLength(), OpenLandConfig.curlCover());
        BlockState stone = Blocks.END_STONE.defaultBlockState(), worn = ModLith.WORN_END_STONE.get().defaultBlockState();
        Ribbons.Column c = new Ribbons.Column();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        // the fins look out for structures themselves: a chunk that skipped its slice would leave a fin cut
        boolean placed = fins(level, l, seed, x0, z0, wind, c, m, stone, worn);
        RibbonField field = WayfarerUrnFeature.free(level, cx, cz) ? field(ribbons, l, e, x0, z0, c) : null;
        if (field == null) return placed;
        for (int i = 0; i < 256; i++) {
            int x = x0 + (i & 15), z = z0 + (i >> 4);
            if (!ribbons.mayHold(x, z)) continue;
            double past = EndZones.pastAnyEdge(l, x / e, z / e);
            ribbons.column(x, z, past, c);
            for (int k = 0; k < c.layers; k++) {
                if (c.loose[k]) continue;
                int y = walk(level, m, x, z, (int) Math.floor(c.top[k]));
                if (y == Integer.MIN_VALUE) continue; // thinned away by a well's clearing, or under an island
                double in = c.body[k], mid = c.bodyHalf[k] - in;
                if (mid < OpenLandConfig.trackWidth() && GroundMath.patchRank(seed ^ TRACK_SALT, x, z, 36) > 1 - OpenLandConfig.trackCover()) {
                    level.setBlock(m.set(x, y, z), worn, Block.UPDATE_CLIENTS);
                    placed = true;
                }
                int rise = (int) Math.round(field.rise(curl, x0, z0, i & 15, i >> 4, c.midTop[k], wx, wz));
                if (rise <= 0) continue;
                for (int up = 1; up <= rise && level.getBlockState(m.set(x, y + up, z)).isAir(); up++) {
                    level.setBlock(m, stone, Block.UPDATE_CLIENTS);
                    placed = true;
                }
            }
        }
        return placed;
    }

    /**
     * The wind fins that reach into this chunk. A fin belongs to the chunk its middle lies in and stands at the strip's
     * height there by the strips' own maths, so every chunk it crosses draws its own part of the same fin.
     */
    private static boolean fins(WorldGenLevel level, ClusterLattice l, long seed, int x0, int z0, double wind, Ribbons.Column c,
            BlockPos.MutableBlockPos m, BlockState stone, BlockState worn) {
        double beds = OpenLandConfig.stackBedShare();
        boolean placed = false;
        for (int i = -1; i <= 1; i++)
            for (int j = -1; j <= 1; j++) {
                Fin at = finIn(l, seed, x0 + i * 16, z0 + j * 16, wind, c);
                if (at == null || built(level, at)) continue;
                WindFin fin = at.shape();
                int x = at.x(), y = at.y(), z = at.z();
                for (int bx = x0; bx < x0 + 16; bx++)
                    for (int bz = z0; bz < z0 + 16; bz++)
                        for (int k = -WindFin.ROOT; k < fin.height; k++) {
                            if (!fin.rock(bx - x, k, bz - z)) continue;
                            if (k < 0 && !rooted(level, m, bx, y, bz)) continue; // past the strip's edge the blade hangs free
                            if (!level.getBlockState(m.set(bx, y + 1 + k, bz)).isAir()) continue;
                            level.setBlock(m, k > 0 && (fin.rim(bx - x, k, bz - z) || WindStack.bed(seed, bx, y + 1 + k, bz, beds)) ? worn : stone, Block.UPDATE_CLIENTS);
                            placed = true;
                        }
                for (int bx = x0; bx < x0 + 16; bx++) for (int bz = z0; bz < z0 + 16; bz++) placed |= drift(level, seed, at, bx, bz, m);
            }
        return placed;
    }

    /** What the wind has dropped at (x, z) in the lee of a fin: stone in half blocks, and chorus litter blown in from the stands. */
    private static boolean drift(WorldGenLevel level, long seed, Fin fin, int x, int z, BlockPos.MutableBlockPos m) {
        int halves = OpenLandConfig.finDrifts() ? fin.shape().drift(x - fin.x(), z - fin.z()) : -1;
        if (halves < 0) return false;
        int y = fin.y() + 2;
        while (y > fin.y() - 3 && level.getBlockState(m.set(x, y, z)).isAir()) y--;
        BlockState ground = level.getBlockState(m.set(x, y, z));
        if (!ground.is(Blocks.END_STONE) && !ground.is(ModLith.WORN_END_STONE.get()) || !level.getBlockState(m.set(x, y + 1, z)).isAir()) return false;
        for (int k = 0; k < halves / 2; k++) level.setBlock(m.set(x, ++y, z), Blocks.END_STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        if ((halves & 1) == 1) level.setBlock(m.set(x, y + 1, z), ModEndStone.END_STONE_SLAB.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        else if (GroundMath.unit(seed ^ DRIFT_SALT, x, 0, z) < OpenLandConfig.driftLitter()) level.setBlock(m.set(x, y + 1, z), ChorusType.PLAIN.litter().defaultBlockState(), Block.UPDATE_CLIENTS);
        return true;
    }

    /** A wind fin whose middle stands on the walk block (x, y, z). */
    public record Fin(int x, int y, int z, WindFin shape) {}

    /** The fin whose middle lies in the chunk with corner (cx, cz), from the seed alone, or null; {@code c} is scratch. */
    private static Fin finIn(ClusterLattice l, long seed, int cx, int cz, double wind, Ribbons.Column c) {
        RandomSource r = RandomSource.create(GroundMath.hash(seed ^ FIN_SALT, cx, 0, cz));
        if (r.nextDouble() >= OpenLandConfig.finChance()) return null;
        int x = cx + r.nextInt(16), z = cz + r.nextInt(16), y = Integer.MIN_VALUE;
        // a strip that runs on under a Grove or a Margin is that biome's there, and nothing would draw the fin
        if (EndBiomes.zone(l, x, z) != EndZones.Zone.RIBBON) return null;
        TallTerrainDensity.ribbonColumn(l, x, z, c);
        double wide = 0;
        for (int k = 0; k < c.layers; k++)
            if (!c.loose[k] && c.body[k] >= 4) {
                y = (int) Math.floor(c.top[k]);
                wide = c.bodyHalf[k];
            }
        if (y == Integer.MIN_VALUE) return null;
        // a narrow strip carries a smaller fin
        int most = OpenLandConfig.finMinHeight() + r.nextInt(OpenLandConfig.finMaxHeight() - OpenLandConfig.finMinHeight() + 1);
        WindFin shape = new WindFin(r.nextLong(), Math.max(4, (int) Math.min(most, wide * 1.3)), wind, OpenLandConfig.finEyes());
        // none where a structure or well has thinned the strip under any of it
        int reach = (int) Math.ceil(shape.reach());
        for (int dx = -reach; dx <= reach; dx += reach)
            for (int dz = -reach; dz <= reach; dz += reach) if (TallTerrainDensity.ribbonClearance(l, x + dx, z + dz) < 1) return null;
        // and both ends of its foot stand on the strip, or it would hang out over the edge
        for (int[] end : shape.footEnds()) {
            TallTerrainDensity.ribbonColumn(l, x + end[0], z + end[1], c);
            boolean stands = false;
            for (int k = 0; k < c.layers; k++) stands |= !c.loose[k] && Math.abs(c.top[k] - y) <= WindFin.ROOT - 1;
            if (!stands) return null;
        }
        return new Fin(x, y, z, shape);
    }

    /**
     * Whether a structure stands on or by a fin. It asks the structure starts round the fin's own chunk, which every
     * chunk the fin crosses can see, so they all agree. Public for the smoke test.
     */
    public static boolean built(LevelReader level, Fin at) {
        return built(level, at.x(), at.z(), (int) Math.ceil(at.shape().reach()) + 4);
    }

    /** The same for anything that reaches {@code reach} blocks from (x, z), the chunk of which decides. */
    static boolean built(LevelReader level, int x, int z, int reach) {
        int cx = x >> 4, cz = z >> 4;
        for (int i = -6; i <= 6; i++)
            for (int j = -6; j <= 6; j++) {
                if (!(level instanceof net.minecraft.server.level.ServerLevel) && !level.hasChunk(cx + i, cz + j)) continue; // a check on the made world loads them
                for (var start : level.getChunk(cx + i, cz + j, ChunkStatus.STRUCTURE_STARTS).getAllStarts().values())
                    if (start.isValid() && start.getBoundingBox().intersects(x - reach, z - reach, x + reach, z + reach)) return true;
            }
        return false;
    }

    /** The fins within {@code chunks} chunks of (x, z), nearest first, from the seed alone: a structure may still keep one off (the tour and the smoke test). */
    public static List<Fin> fins(ClusterLattice l, int x, int z, int chunks) {
        List<Fin> out = new ArrayList<>();
        if (EndBiomes.ribbons(l) == null) return out;
        Ribbons.Column c = new Ribbons.Column();
        double wind = Math.toRadians(OpenLandConfig.windDegrees());
        for (int i = -chunks; i <= chunks; i++)
            for (int j = -chunks; j <= chunks; j++) {
                Fin f = finIn(l, l.seed(), (x >> 4) + i << 4, (z >> 4) + j << 4, wind, c);
                if (f != null) out.add(f);
            }
        out.sort(Comparator.comparingDouble(f -> Math.hypot(f.x() - x, f.z() - z)));
        return out;
    }

    /** Whether column (x, z) has rock for a fin's foot at walk height {@code y} to stand on. */
    private static boolean rooted(WorldGenLevel level, BlockPos.MutableBlockPos m, int x, int y, int z) {
        for (int k = 0; k <= WindFin.ROOT; k++) if (!level.getBlockState(m.set(x, y - k, z)).isAir()) return true;
        return false;
    }

    /** The strip's top block at (x, z), looked for round its maths' height (a shear may have lifted it), open above; or MIN_VALUE. */
    private static int walk(WorldGenLevel level, BlockPos.MutableBlockPos m, int x, int z, int about) {
        for (int y = about + Math.max(3, EndOverhaulConfig.roughShearMax() + 1); y >= about - 3; y--)
            if (level.getBlockState(m.set(x, y, z)).is(Blocks.END_STONE)) return level.getBlockState(m.set(x, y + 1, z)).isAir() ? y : Integer.MIN_VALUE;
        return Integer.MIN_VALUE;
    }

    /** The strips of this chunk and a margin round it, or null where there are none. */
    private static RibbonField field(Ribbons ribbons, ClusterLattice l, double e, int x0, int z0, Ribbons.Column c) {
        boolean any = false;
        for (int i = 0; i < 256 && !any; i++) any = ribbons.mayHold(x0 + (i & 15), z0 + (i >> 4));
        if (!any) return null;
        RibbonField field = new RibbonField();
        for (int dx = -RibbonField.MARGIN; dx < 16 + RibbonField.MARGIN; dx++)
            for (int dz = -RibbonField.MARGIN; dz < 16 + RibbonField.MARGIN; dz++) {
                if (!ribbons.mayHold(x0 + dx, z0 + dz)) continue;
                ribbons.column(x0 + dx, z0 + dz, EndZones.pastAnyEdge(l, (x0 + dx) / e, (z0 + dz) / e), c);
                field.set(dx, dz, c);
            }
        return field;
    }
}
