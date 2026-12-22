package io.github.rowena151.endoverhaul.under;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.registry.ModBloom;
import io.github.rowena151.endoverhaul.registry.ModChorusWood;
import io.github.rowena151.endoverhaul.registry.ModCoral;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import io.github.rowena151.endoverhaul.terrain.CaveSites;
import io.github.rowena151.endoverhaul.terrain.Simplex;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The skin of a cave biome's chamber (gallery finding 20, Dec 21): what its walls, floor and roof are faced with, each
 * kind its own way. A Heart Hollow is run through with Heartvein over coral and Breath Moss ledges, a Lantern Hollow
 * is loam gripped by chorus roots, a Crystal Hollow broken prisms of Calcite, Smooth Basalt and Amethyst with clusters
 * on them, a Weeping Grotto wet stone and moss. Only End Stone and Void Slate are faced, and most of it stays bare.
 *
 * <p>Each chunk faces only its own columns, from the site's pure shape: a wall is a block beside a column the plan
 * leaves open. Thread safe.
 */
public final class CaveWalls {
    private CaveWalls() {}

    private enum Side { FLOOR, ROOF, WALL }

    private static final Simplex NOISE = new Simplex(0xCA7E3A115L);

    /** Noise in about [-1, 1] at a block, {@code scale} blocks to a feature, each {@code layer} its own field. */
    static double n(CaveSites.Site s, int x, int y, int z, double scale, int layer) {
        double o = (s.seed() & 0xFFFF) + layer * 97.0;
        return NOISE.noise(x / scale + o, y / scale, z / scale - o);
    }

    /**
     * Crags round a way in on the island top, so it shows from afar (Rowen, Dec 22: the cave biomes were "way too rare",
     * and a three-block hole in flat ground is seen only from beside it): {@code mouthCragsMin..Max} jagged stubs of
     * {@code rock}, each a spike {@code mouthCragHeightMin..Max} tall with a lower shoulder, some tipped with {@code tip}
     * (null: none). Each column is worked out alone, so a crag crosses a chunk's edge without a seam.
     */
    static boolean crags(WorldGenLevel level, CaveSites.Site s, int x0, int z0, BlockState rock, BlockState tip) {
        double[] a = CaveSites.axis(s, s.top() + 20);
        double far = s.kind().mouthR() * 1.3 + 6;
        if (x0 + 16 < a[0] - far || x0 > a[0] + far || z0 + 16 < a[1] - far || z0 > a[1] + far) return false;
        java.util.SplittableRandom r = new java.util.SplittableRandom(s.seed() ^ 0x43524147L);
        int lo = UnderConfig.mouthCragsMin(), n = lo + r.nextInt(UnderConfig.mouthCragsMax() - lo + 1);
        int hlo = UnderConfig.mouthCragHeightMin(), hspan = UnderConfig.mouthCragHeightMax() - hlo + 1;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        boolean any = false;
        for (int i = 0; i < n; i++) {
            double t = (i + 0.7 * r.nextDouble()) * Math.PI * 2 / n + s.ph(), d = CaveSites.shaftRadius(s, s.top() + 20, t) + 2 + 1.5 * r.nextDouble();
            // the first is always the tallest: one spike of every mouth stands clear of the ground's own bumps
            int h = i == 0 ? hlo + hspan - 1 : hlo + r.nextInt(hspan), side = r.nextInt(4);
            boolean tipped = r.nextInt(3) != 0;
            int cx = (int) Math.floor(a[0] + Math.cos(t) * d), cz = (int) Math.floor(a[1] + Math.sin(t) * d);
            Direction q = Direction.from2DDataValue(side), w = q.getClockWise();
            int[][] cols = {{0, 0, h}, {q.getStepX(), q.getStepZ(), Math.max(1, h * 3 / 5)}, {w.getStepX(), w.getStepZ(), h / 3}};
            for (int[] c : cols) {
                int x = cx + c[0], z = cz + c[1];
                if (c[2] <= 0 || x < x0 || z < z0 || x >= x0 + 16 || z >= z0 + 16) continue;
                int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE_WG, x, z);
                if (y <= s.top() + 4 || CaveSites.inShaft(s, x, y - 1, z, 0) || !level.getBlockState(m.set(x, y - 1, z)).isSolidRender(level, m)) continue;
                // rooted one block down, so it grows out of the ground
                for (int k = -1; k < c[2]; k++) if (k < 0 || level.getBlockState(m.set(x, y + k, z)).canBeReplaced()) level.setBlock(m.set(x, y + k, z), rock, Block.UPDATE_CLIENTS);
                if (tip != null && tipped && level.getBlockState(m.set(x, y + c[2], z)).isAir()) level.setBlock(m, tip, Block.UPDATE_CLIENTS);
                any = true;
            }
        }
        return any;
    }

    /**
     * Rock under a room's floor where it has none, so no tree, stair or pool stands over a drop. Over the void the island's
     * underside hangs above the plan: Void Slate from the floor up to that underside, ragged below. Over a natural cave
     * (rock again further down) or a crack right through, the room itself is cut whole: only a floor across it. Before anything else is placed.
     */
    public static void footing(WorldGenLevel level, CaveSites.Site s, int x0, int z0) {
        BlockState slate = ModGround.VOID_SLATE.get().defaultBlockState();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int lowest = EndOverhaulConfig.cavesMinY() - EndOverhaulConfig.cavesFloor(); // the rock under the deepest natural cave
        for (int x = x0; x < x0 + 16; x++)
            for (int z = z0; z < z0 + 16; z++) {
                int roof = (int) Math.floor(CaveSites.roofAt(s, x, z));
                if (roof < s.floor() || !level.getBlockState(m.set(x, s.floor() - 1, z)).isAir()) continue;
                int under = s.floor(), down = s.floor() - 2;
                while (down >= lowest && level.getBlockState(m.set(x, down, z)).isAir()) down--;
                if (down < lowest) {
                    while (under <= roof && level.getBlockState(m.set(x, under, z)).isAir()) under++;
                    if (under > roof) under = s.floor(); // a crack right through to the void: only a floor across it too
                }
                int foot = s.floor() - 2 - (int) Math.round(1 + n(s, x, 0, z, 5, 7));
                for (int y = under - 1; y >= foot; y--) if (level.getBlockState(m.set(x, y, z)).isAir()) level.setBlock(m, slate, Block.UPDATE_CLIENTS);
            }
    }

    static void paint(WorldGenLevel level, CaveSites.Site s, int x0, int z0) {
        footing(level, s, x0, z0);
        double cover = UnderConfig.wallCover(s.kind().id());
        if (cover <= 0) return;
        int y0 = s.floor() - 1, y1 = s.top() + 1;
        // the planned open span of every column here and one beyond: {lowest, highest} open y
        int[][] spans = new int[18 * 18][];
        boolean any = false;
        for (int i = 0; i < 18; i++)
            for (int j = 0; j < 18; j++) {
                int x = x0 + i - 1, z = z0 + j - 1;
                double roof = CaveSites.roofAt(s, x, z);
                int lo = s.floor() + CaveSites.rise(s, x, z), hi = (int) Math.floor(roof - 0.5);
                if (hi < lo) continue;
                spans[i * 18 + j] = new int[] {lo, hi};
                any = true;
            }
        if (!any) return;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        BlockState[] col = new BlockState[y1 - y0 + 3];
        for (int i = 1; i <= 16; i++)
            for (int j = 1; j <= 16; j++) {
                int[] own = spans[i * 18 + j], w = spans[(i - 1) * 18 + j], e = spans[(i + 1) * 18 + j], no = spans[i * 18 + j - 1], so = spans[i * 18 + j + 1];
                if (own == null && w == null && e == null && no == null && so == null) continue;
                int x = x0 + i - 1, z = z0 + j - 1;
                for (int k = 0; k < col.length; k++) col[k] = level.getBlockState(m.set(x, y0 - 1 + k, z));
                for (int y = y0; y <= y1; y++) {
                    int k = y - y0 + 1;
                    if (col[k].isAir()) {
                        if (s.kind().form() == CaveSites.Form.SHARDS) cluster(level, s, x, y, z, w, e, no, so, cover, m);
                        continue;
                    }
                    if (!col[k].is(Blocks.END_STONE) && !col[k].is(ModGround.VOID_SLATE.get())) continue;
                    Side side = col[k + 1].isAir() ? Side.FLOOR : col[k - 1].isAir() && y > s.floor() + 2 ? Side.ROOF
                            : open(w, y) || open(e, y) || open(no, y) || open(so, y) ? Side.WALL : null;
                    if (side == null) continue;
                    BlockState b = face(s, side, x, y, z, cover, col[k].is(ModGround.VOID_SLATE.get()));
                    if (b != null) level.setBlock(m.set(x, y, z), b, Block.UPDATE_CLIENTS);
                }
            }
    }

    private static boolean open(int[] span, int y) {
        return span != null && y >= span[0] && y <= span[1];
    }

    /** What faces the block at (x, y, z), or null where the stone stays bare. {@code cover} scales every share; {@code slate}: the rock here is Void Slate. */
    private static BlockState face(CaveSites.Site s, Side side, int x, int y, int z, double cover, boolean slate) {
        return switch (s.kind().form()) {
            case BOWL -> heart(s, side, x, y, z, cover);
            case LOBES -> lantern(s, side, x, y, z, cover);
            case SHARDS -> crystal(s, x, y, z, cover);
            case PLAIN -> grotto(s, side, x, y, z, cover, slate);
        };
    }

    private static BlockState upright(Block b) {
        return b.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
    }

    /** Heartveins branching over the walls and gathering toward the crown, coral between them, moss on the ledges. */
    private static BlockState heart(CaveSites.Site s, Side side, int x, int y, int z, double cover) {
        double up = (y - s.floor()) / (double) s.h();
        if (side != Side.FLOOR) {
            double vein = Math.abs(NOISE.noise(x / 11.0 + (s.seed() & 0xFFFF), y / 26.0, z / 11.0)); // drawn out upright
            if (vein < (0.05 + 0.07 * up) * cover) return HeartveinBlock.living(ModUnder.HEARTVEIN.get()).setValue(RotatedPillarBlock.AXIS, side == Side.WALL ? Direction.Axis.Y : Direction.Axis.X);
            return n(s, x, y, z, 7, 1) > 1 - 0.4 * cover ? ModCoral.DOMAIN_CORAL_BLOCK.get().defaultBlockState() : null;
        }
        if (n(s, x, y, z, 6, 2) > (y >= s.floor() ? 0.95 - 1.15 * cover : 1 - 0.7 * cover)) return ModBloom.BREATH_MOSS.get().defaultBlockState();
        return null;
    }

    /** Chorus roots down the buttresses (the great ones stand free of the wall: LanternHollowFeature), loam banked against the walls and over the hummocks. */
    private static BlockState lantern(CaveSites.Site s, Side side, int x, int y, int z, double cover) {
        double up = (y - s.floor()) / (double) s.h();
        if (side == Side.FLOOR) {
            double soil = n(s, x, y, z, 8, 1) + 0.3 * n(s, x, y, z, 2.5, 2);
            if (soil < 0.75 - 1.1 * cover) return null;
            return n(s, x, y, z, 2, 3) > 0.45 ? ModGround.PEBBLED_LOAM.get().defaultBlockState() : ModGround.CHORUS_LOAM.get().defaultBlockState();
        }
        double t = Math.atan2(z + 0.5 - s.z(), x + 0.5 - s.x());
        double ridge = -Math.cos(CaveSites.lobes(s) * (t + 0.05 * Math.sin(y * 0.5 + s.ph())) + s.ph());
        if (side == Side.WALL && ridge > 1 - 0.1 * cover * (1.2 - up)) return upright(ModChorusWood.CHORUS_PITH.get());
        // loam banked against the foot of the walls, thinning upward in one ragged line, and in broad pockets under the roof
        double soil = n(s, x, y, z, 9, 4) + 0.25 * n(s, x, y, z, 3, 5);
        return soil > (side == Side.ROOF ? 0.95 : 0.3 + up * 2.2) - 0.6 * cover ? ModGround.CHORUS_LOAM.get().defaultBlockState() : null;
    }

    /** Each prism of one stone, its band tilting as it goes: most End Stone, then Calcite and Smooth Basalt; little Amethyst, so the great crystals stand out from the walls. */
    private static BlockState crystal(CaveSites.Site s, int x, int y, int z, double cover) {
        long h = CaveSites.prism(s, x, z);
        double v = ((h >>> 24 & 1023) / 1023.0 + 0.07 * Math.floorDiv(y + (int) (h >>> 8 & 7), 5)) % 1.0 / Math.max(0.01, cover);
        if (v < 0.24) return Blocks.CALCITE.defaultBlockState();
        if (v < 0.40) return Blocks.SMOOTH_BASALT.defaultBlockState();
        return v < 0.44 ? Blocks.AMETHYST_BLOCK.defaultBlockState() : null;
    }

    /** Now and then a cluster grows from an Amethyst wall into the room. */
    private static void cluster(WorldGenLevel level, CaveSites.Site s, int x, int y, int z, int[] w, int[] e, int[] no, int[] so, double cover, BlockPos.MutableBlockPos m) {
        if (y < s.floor() + 2) return;
        Direction to = !open(w, y) ? Direction.WEST : !open(e, y) ? Direction.EAST : !open(no, y) ? Direction.NORTH : !open(so, y) ? Direction.SOUTH : null;
        if (to == null) return;
        long h = mix(s.seed() ^ ((long) x << 40) ^ ((long) y << 20) ^ (z & 0xFFFFFL));
        if ((h & 1023) / 1024.0 >= UnderConfig.crystalWallClusters()) return;
        int nx = x + to.getStepX(), nz = z + to.getStepZ();
        BlockState behind = level.getBlockState(m.set(nx, y, nz));
        if (!behind.isFaceSturdy(level, m, to.getOpposite())) return;
        Block size = (h >>> 12 & 3) == 0 ? Blocks.MEDIUM_AMETHYST_BUD : (h >>> 12 & 3) == 1 ? Blocks.LARGE_AMETHYST_BUD : Blocks.AMETHYST_CLUSTER;
        level.setBlock(m.set(x, y, z), size.defaultBlockState().setValue(AmethystClusterBlock.FACING, to.getOpposite()), Block.UPDATE_CLIENTS);
    }

    /** How dry a grotto rim is at (x, y, z), 0..1 in long runs: Weeping Stone where it is under the share. */
    static double damp(CaveSites.Site s, int x, int y, int z) {
        return 0.5 + 0.62 * n(s, x, y, z, 8, 6);
    }

    /** Wet stone in broad streaks from the roof down, broken slate low down, sheets of moss where it is dampest; on slate the wet shows as moss, not as pale stone. */
    private static BlockState grotto(CaveSites.Site s, Side side, int x, int y, int z, double cover, boolean slate) {
        double up = (y - s.floor()) / (double) s.h();
        if (side == Side.FLOOR) return n(s, x, y, z, 5, 1) > 1 - 0.8 * cover ? ModUnder.ABYSS_MOSS.get().defaultBlockState() : null;
        double streak = NOISE.noise(x / 8.0 + (s.seed() & 0xFFFF), y / 60.0, z / 8.0);
        if (streak > (slate ? 0.95 : 0.8) - 0.45 * cover) {
            // a run thins as it comes down the wall
            if (streak - 0.25 * (1 - up) > (slate ? 0.95 : 0.8) - 0.5 * cover) return (slate ? ModUnder.ABYSS_MOSS : ModUnder.WEEPING_STONE).get().defaultBlockState();
        }
        double low = n(s, x, y, z, 7, 3) - up;
        if (low > 0.5 - 0.4 * cover) return ModUnder.ABYSS_MOSS.get().defaultBlockState();
        return slate && n(s, x, y, z, 7, 4) > 0.75 - 0.5 * cover ? ModGround.COBBLED_VOID_SLATE.get().defaultBlockState() : null;
    }

    private static long mix(long z) {
        z = (z ^ (z >>> 33)) * 0xFF51AFD7ED558CCDL;
        z = (z ^ (z >>> 33)) * 0xC4CEB9FE1A85EC53L;
        return z ^ (z >>> 33);
    }
}
