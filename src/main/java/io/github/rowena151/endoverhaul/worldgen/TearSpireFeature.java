package io.github.rowena151.endoverhaul.worldgen;

import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

/**
 * A tear spire (Rowen: the void-tear sea "should look more alien"): a squat cone of obsidian, banded with amethyst and
 * veined with crying obsidian, rising from the sea floor out through the tears. Its top is amethyst, a little of it
 * budding on its open shell, so a spire is a renewable amethyst source in the End, and it is crowned with a cluster. It only fills tears and air, so it never cuts into an island. The origin gives
 * the column; the spire stands on the sea floor there.
 */
public class TearSpireFeature extends Feature<TearSpireFeature.Config> {
    /** Every number of a spire, set in configured_feature/tear_spire.json (rarity is in the placed feature). */
    public record Config(int riseMin, int riseMax, float baseMin, float baseMax, float lean, float crystalShare, int buddingOnTop,
                         float crying, int headroom, int spoutClear) implements FeatureConfiguration {
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.intRange(1, 64).fieldOf("rise_min").forGetter(Config::riseMin),
                Codec.intRange(1, 64).fieldOf("rise_max").forGetter(Config::riseMax),
                Codec.floatRange(0.5f, 6f).fieldOf("base_min").forGetter(Config::baseMin),
                Codec.floatRange(0.5f, 6f).fieldOf("base_max").forGetter(Config::baseMax),
                Codec.floatRange(0f, 0.3f).fieldOf("lean").forGetter(Config::lean),
                Codec.floatRange(0f, 1f).fieldOf("crystal_share").forGetter(Config::crystalShare),
                Codec.intRange(0, 8).fieldOf("budding_on_top").forGetter(Config::buddingOnTop),
                Codec.floatRange(0f, 1f).fieldOf("crying").forGetter(Config::crying),
                Codec.intRange(0, 32).fieldOf("headroom").forGetter(Config::headroom),
                Codec.intRange(0, 32).fieldOf("spout_clear").forGetter(Config::spoutClear)).apply(i, Config::new));
    }

    private static final java.util.function.Supplier<? extends net.minecraft.world.level.block.Block> TEARS = io.github.rowena151.endoverhaul.registry.ModFluids.VOID_TEARS_BLOCK;

    public TearSpireFeature(Codec<Config> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource r = ctx.random();
        // The placement gives the column alone (a heightmap would stop at the shoal or the lake over it): down through the
        // tears from their surface to the sea floor.
        int sea = io.github.rowena151.endoverhaul.fluid.VoidTearsBlock.SEA_LEVEL;
        BlockPos.MutableBlockPos w = ctx.origin().mutable().setY(sea);
        while (w.getY() > level.getMinBuildHeight() && !level.getBlockState(w).is(TEARS.get())) w.move(Direction.DOWN);
        sea = w.getY() + 1;
        while (w.getY() > level.getMinBuildHeight() && level.getBlockState(w).is(TEARS.get())) w.move(Direction.DOWN);
        BlockState bed = level.getBlockState(w);
        if (!bed.is(Blocks.OBSIDIAN) && !bed.is(Blocks.AMETHYST_BLOCK) && !bed.is(Blocks.CRYING_OBSIDIAN)) return false;
        BlockPos o = w.above();
        Config c = ctx.config();
        int top = sea + 1 + c.riseMin() + r.nextInt(Math.max(1, c.riseMax() - c.riseMin() + 1)); // tip rises riseMin..riseMax above the tears
        int height = top - o.getY();
        if (height < 6) return false;
        double base = c.baseMin() + r.nextDouble() * Math.max(0, c.baseMax() - c.baseMin()); // squat cones, unlike the thin Void Tendrils
        double leanX = (r.nextDouble() - 0.5) * c.lean(), leanZ = (r.nextDouble() - 0.5) * c.lean();
        int reach = (int) Math.ceil(base + Math.max(Math.abs(leanX), Math.abs(leanZ)) * height) + 2;
        ClusterLattice l = EndLattice.activeOrNull();
        if (l != null && DeepLayerDensity.layer(l).spoutWithin(o.getX(), o.getZ(), reach + c.spoutClear())) return false;
        // Keep clear of rock, water and anything built over the sea: a spire under a shoal or a hanging lake (they roof much of
        // the void) stays short enough to leave open air over its tip, and where not even the shortest fits there is none.
        int lowest = sea + 1 + c.riseMin();
        for (int x = -reach; x <= reach; x += 2)
            for (int z = -reach; z <= reach; z += 2)
                if (level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, o.getX() + x, o.getZ() + z) > sea + 1)
                    for (int y = sea + 1; y <= top + c.headroom(); y++)
                        if (bars(level, w.set(o.getX() + x, y, o.getZ() + z))) {
                            top = y - 1 - c.headroom();
                            if (top < lowest) return false;
                        }
        height = top - o.getY();
        if (height < 6) return false;
        int band = 4 + r.nextInt(3);
        int crystalFrom = o.getY() + (int) (height * (1 - c.crystalShare())); // the top of the cone is amethyst
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        BlockState obsidian = Blocks.OBSIDIAN.defaultBlockState(), crying = Blocks.CRYING_OBSIDIAN.defaultBlockState(),
                amethyst = Blocks.AMETHYST_BLOCK.defaultBlockState(), budding = Blocks.BUDDING_AMETHYST.defaultBlockState();
        int placed = 0;
        java.util.List<BlockPos> shell = new java.util.ArrayList<>();
        for (int dy = 0; dy < height; dy++) {
            double t = dy / (double) height;
            double radius = Math.max(0.5, base * Math.pow(1 - t, 0.8));
            double cx = o.getX() + 0.5 + leanX * dy, cz = o.getZ() + 0.5 + leanZ * dy;
            int ri = (int) Math.ceil(radius);
            for (int x = -ri - 1; x <= ri + 1; x++)
                for (int z = -ri - 1; z <= ri + 1; z++) {
                    int bx = (int) Math.floor(cx) + x, bz = (int) Math.floor(cz) + z;
                    double ddx = bx + 0.5 - cx, ddz = bz + 0.5 - cz;
                    double d2 = ddx * ddx + ddz * ddz;
                    if (d2 > radius * radius + 0.25) continue;
                    p.set(bx, o.getY() + dy, bz);
                    if (!replaceable(level.getBlockState(p))) continue;
                    int y = o.getY() + dy;
                    BlockState s = y >= crystalFrom ? amethyst
                            : y % band == 0 && r.nextFloat() < 0.7 ? amethyst : r.nextFloat() < c.crying() ? crying : obsidian;
                    level.setBlock(p, s, 2);
                    placed++;
                    // Outer ring of the amethyst part above the tears: where budding amethyst can grow buds into air.
                    if (y >= crystalFrom && y > sea && d2 > (radius - 1) * (radius - 1)) shell.add(p.immutable());
                }
        }
        // A few budding blocks on the open shell make the spire a renewable amethyst source.
        for (int i = 0; i < c.buddingOnTop() && !shell.isEmpty(); i++)
            level.setBlock(shell.remove(r.nextInt(shell.size())), budding, 2);
        // The crown: an amethyst cluster on the needle's tip, if it ends in the open.
        p.set((int) Math.floor(o.getX() + 0.5 + leanX * (height - 1)), top, (int) Math.floor(o.getZ() + 0.5 + leanZ * (height - 1)));
        for (int i = 0; i < 4 && !level.getBlockState(p.below()).isSolid(); i++) p.move(Direction.DOWN);
        if (level.getBlockState(p).isAir() && level.getBlockState(p.below()).isSolid())
            level.setBlock(p, Blocks.AMETHYST_CLUSTER.defaultBlockState().setValue(AmethystClusterBlock.FACING, Direction.UP), 2);
        return placed > 0;
    }

    /**
     * Whether a block over the sea bars a spire: whole blocks and fluids, which stand before any chunk is dressed. What a
     * neighbour chunk may already have hung or grown there (vines, rods, crystals, another spire) never counts, so the answer
     * doesn't hang on the order chunks are made in.
     */
    private static boolean bars(WorldGenLevel level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        if (s.isAir() || s.is(Blocks.OBSIDIAN) || s.is(Blocks.CRYING_OBSIDIAN) || s.is(Blocks.AMETHYST_BLOCK) || s.is(Blocks.BUDDING_AMETHYST)) return false;
        return !s.getFluidState().isEmpty() || s.isCollisionShapeFullBlock(level, p);
    }

    private static boolean replaceable(BlockState s) {
        return s.isAir() || s.is(TEARS.get());
    }
}
