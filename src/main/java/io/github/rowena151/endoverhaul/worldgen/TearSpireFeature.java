package io.github.rowena151.endoverhaul.worldgen;

import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.terrain.CrystalReef;
import io.github.rowena151.endoverhaul.under.CaveShapes;
import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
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
 * A stand of the tear sea's crystals (Rowen: the void-tear sea "should look more alien"): six-sided amethyst leaning out of one
 * foot of obsidian on the sea floor, up through the tears. They grow in beds ({@link CrystalReef}), tall in the middle and low at the
 * edge, with bare black sea between. A little of a stand is budding on its open faces, so it is a renewable amethyst source in the
 * End, and some of its points carry clusters. It only fills tears and air, so it never cuts into an island. The origin gives the column.
 */
public class TearSpireFeature extends Feature<TearSpireFeature.Config> {
    /** Every number of a stand, set in configured_feature/tear_spire.json (rarity is in the placed feature). */
    public record Config(float bedScale, float bedShare, int riseMin, int riseMax, float thickMin, float thickMax, int others, float spread,
                         int buddingOnTop, float crying, int headroom, int spoutClear, float crowned) implements FeatureConfiguration {
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.floatRange(16f, 2000f).fieldOf("bed_scale").forGetter(Config::bedScale),
                Codec.floatRange(0f, 1f).fieldOf("bed_share").forGetter(Config::bedShare),
                Codec.intRange(1, 32).fieldOf("rise_min").forGetter(Config::riseMin),
                Codec.intRange(1, 32).fieldOf("rise_max").forGetter(Config::riseMax),
                Codec.floatRange(0.5f, 4f).fieldOf("thick_min").forGetter(Config::thickMin),
                Codec.floatRange(0.5f, 4f).fieldOf("thick_max").forGetter(Config::thickMax),
                Codec.intRange(0, 8).fieldOf("others").forGetter(Config::others),
                Codec.floatRange(0.05f, 1.2f).fieldOf("spread").forGetter(Config::spread),
                Codec.intRange(0, 16).fieldOf("budding_on_top").forGetter(Config::buddingOnTop),
                Codec.floatRange(0f, 1f).fieldOf("crying").forGetter(Config::crying),
                Codec.intRange(0, 32).fieldOf("headroom").forGetter(Config::headroom),
                Codec.intRange(0, 32).fieldOf("spout_clear").forGetter(Config::spoutClear),
                Codec.floatRange(0f, 1f).fieldOf("crowned").forGetter(Config::crowned)).apply(i, Config::new));
    }

    /** How far under the tears' surface a stand's foot lies: about on the sea floor. */
    private static final int FOOT = 7;

    /** The most blocks a crystal leans out from its foot: with its own thickness it stays in the chunks round its own. */
    private static final int REACH = 10;

    private static final java.util.function.Supplier<? extends net.minecraft.world.level.block.Block> TEARS = io.github.rowena151.endoverhaul.registry.ModFluids.VOID_TEARS_BLOCK;

    public TearSpireFeature(Codec<Config> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource r = ctx.random();
        Config c = ctx.config();
        ClusterLattice l = EndLattice.activeOrNull();
        double bed = l == null ? 1 : new CrystalReef(l.seed(), c.bedScale(), c.bedShare()).depth(ctx.origin().getX(), ctx.origin().getZ());
        if (bed <= 0) return false;
        // The placement gives the column alone (a heightmap would stop at the shoal or the lake over it). The foot stands at one height, down
        // where the sea floor lies, and what is under the floor is never set: a neighbour chunk's stand already in this column changes nothing.
        int sea = io.github.rowena151.endoverhaul.fluid.VoidTearsBlock.SEA_LEVEL;
        BlockPos.MutableBlockPos w = ctx.origin().mutable().setY(sea - 1);
        if (!level.getBlockState(w).is(TEARS.get()) && !own(level.getBlockState(w))) return false;
        BlockPos o = w.setY(sea - FOOT).immutable();
        double size = bed * (0.55 + 0.45 * r.nextDouble()); // the middle has small ones too
        int top = sea + 1 + c.riseMin() + (int) Math.round(size * Math.max(0, c.riseMax() - c.riseMin()));
        double thick = c.thickMin() + size * Math.max(0, c.thickMax() - c.thickMin());
        int reach = REACH + (int) Math.ceil(thick);
        if (l != null && DeepLayerDensity.layer(l).spoutWithin(o.getX(), o.getZ(), reach + c.spoutClear())) return false;
        // Keep clear of rock, water and anything built over the sea: a stand under a shoal or a hanging lake (they roof much of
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
        double height = top - o.getY();
        List<CaveShapes.Crystal> stand = CrystalReef.stand(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, height, Math.min(thick, height / 5),
                (int) Math.round(c.others() * (0.5 + 0.5 * size)), c.spread(), REACH, new java.util.SplittableRandom(r.nextLong()));
        BlockState obsidian = Blocks.OBSIDIAN.defaultBlockState(), crying = Blocks.CRYING_OBSIDIAN.defaultBlockState(),
                amethyst = Blocks.AMETHYST_BLOCK.defaultBlockState(), budding = Blocks.BUDDING_AMETHYST.defaultBlockState();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        List<BlockPos> open = new ArrayList<>();
        int[] placed = {0};
        for (CaveShapes.Crystal k : stand)
            for (int cx = (o.getX() - reach) >> 4; cx <= (o.getX() + reach) >> 4; cx++)
                for (int cz = (o.getZ() - reach) >> 4; cz <= (o.getZ() + reach) >> 4; cz++)
                    k.visit(0, cx << 4, cz << 4, (x, y, z, t, d) -> {
                        // every roll is drawn whether the block is set or not, so what a neighbour chunk left here shifts none of the others
                        boolean root = y < sea - 1 + r.nextInt(3), weeps = r.nextFloat() < c.crying(); // dark rock to the surface, ragged where the crystal breaks out of it
                        if (!root && y > sea && d > -1) open.add(new BlockPos(x, y, z));
                        if (!replaceable(level.getBlockState(p.set(x, y, z)))) return;
                        level.setBlock(p, root ? weeps ? crying : obsidian : amethyst, 2);
                        placed[0]++;
                    });
        for (int i = 0; i < c.buddingOnTop() && !open.isEmpty(); i++) {
            BlockPos b = open.remove(r.nextInt(open.size()));
            if (level.getBlockState(b).is(Blocks.AMETHYST_BLOCK)) level.setBlock(b, budding, 2);
        }
        // a cluster on some of the points that end in the open
        for (CaveShapes.Crystal k : stand) {
            if (r.nextFloat() >= c.crowned()) continue;
            p.set(Math.floor(k.x() + k.ux() * k.length()), Math.floor(k.y() + k.uy() * k.length()) + 1, Math.floor(k.z() + k.uz() * k.length()));
            for (int i = 0; i < 3 && level.getBlockState(p.below()).isAir(); i++) p.move(Direction.DOWN);
            if (p.getY() > sea && level.getBlockState(p).isAir() && crystal(level.getBlockState(p.below())))
                level.setBlock(p, Blocks.AMETHYST_CLUSTER.defaultBlockState().setValue(AmethystClusterBlock.FACING, Direction.UP), 2);
        }
        return placed[0] > 0;
    }

    /** The nearest spot to (x, z) well inside a bed that is {@code ok}, for the smoke test and the tour, or null with none in 4,000 blocks. */
    @javax.annotation.Nullable
    public static int[] nearestBed(net.minecraft.core.RegistryAccess registries, ClusterLattice l, int x, int z, java.util.function.BiPredicate<Integer, Integer> ok) {
        Config c = registries.registryOrThrow(net.minecraft.core.registries.Registries.CONFIGURED_FEATURE).stream().map(f -> f.config())
                .filter(Config.class::isInstance).map(Config.class::cast).findFirst().orElse(null);
        if (c == null) return null;
        CrystalReef reef = new CrystalReef(l.seed(), c.bedScale(), c.bedShare());
        for (int r = 0; r <= 4000; r += 16)
            for (int k = 0, n = Math.max(1, r / 4); k < n; k++) {
                int bx = x + (int) (r * Math.cos(k * Math.PI * 2 / n)), bz = z + (int) (r * Math.sin(k * Math.PI * 2 / n));
                if (reef.depth(bx, bz) > 0.7 && ok.test(bx, bz)) return new int[] {bx, bz};
            }
        return null;
    }

    /**
     * Whether a block over the sea bars a spire: whole blocks and fluids, which stand before any chunk is dressed. What a
     * neighbour chunk may already have hung or grown there (vines, rods, crystals, another spire) never counts, so the answer
     * doesn't hang on the order chunks are made in.
     */
    private static boolean bars(WorldGenLevel level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        if (s.isAir() || own(s)) return false;
        return !s.getFluidState().isEmpty() || s.isCollisionShapeFullBlock(level, p);
    }

    /** What the stands are built of. */
    private static boolean own(BlockState s) {
        return s.is(Blocks.OBSIDIAN) || s.is(Blocks.CRYING_OBSIDIAN) || crystal(s);
    }

    private static boolean crystal(BlockState s) {
        return s.is(Blocks.AMETHYST_BLOCK) || s.is(Blocks.BUDDING_AMETHYST);
    }

    private static boolean replaceable(BlockState s) {
        return s.isAir() || s.is(TEARS.get());
    }
}
