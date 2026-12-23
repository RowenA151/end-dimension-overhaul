package io.github.rowena151.endoverhaul.patchbiome;

import io.github.rowena151.endoverhaul.config.DuskcapConfig;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.ground.GroundMath;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.worldgen.CaveBiomeDensity;
import io.github.rowena151.endoverhaul.worldgen.EndBiomes;
import io.github.rowena151.endoverhaul.registry.ModPatchBiomes;
import io.github.rowena151.endoverhaul.worldgen.EyrieGen;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * The Duskcap Forest's growth (docs/11, V1-I): now and then a giant Duskcap (a pale stalk 15..28 blocks high, leaning
 * as it rises, under a broad shallow cap with a drooping rim), a few small Duskcap stalks, and mycelium in patches over
 * the End Stone ({@code mushroom.groundShare}). Every cap grows lit or dim by the seeded life; life catch-up ({@link DuskcapGlow}) switches a whole cap at once by
 * the live life once its chunk loads (world gen never reads the live state). A giant's stalk roots at least
 * 5 blocks inside the chunk and its cap reaches at most 8 past it, inside the area a feature may write. Keeps
 * clear of a structure's pieces ({@link PatchLand}).
 */
public class DuskcapFeature extends Feature<NoneFeatureConfiguration> {
    private static final long GROUND_SALT = 0x5BE0CD19137E2179L, SPILL_SALT = 0x7137449123EF65CDL;

    public DuskcapFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        ClusterLattice l = EndLattice.forSeed(ctx.level().getSeed());
        int x = (ctx.origin().getX() & ~15) + 8, z = (ctx.origin().getZ() & ~15) + 8;
        LIT_NOW.set(io.github.rowena151.endoverhaul.life.LifeLook.glows(EndBiomes.potential(l, x, z), EndOverhaulConfig.mushroomGlowLife()));
        try {
            return grow(ctx);
        } finally {
            LIT_NOW.set(Boolean.FALSE);
        }
    }

    /** Blocks a giant's cap may reach from its foot, about: its lean and its cap. */
    private static final int GIANT_REACH = 10;

    private boolean grow(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource r = ctx.random();
        int cx = ctx.origin().getX() >> 4, cz = ctx.origin().getZ() >> 4;
        long seed = level.getSeed();
        PatchLand land = PatchLand.withSpill(level, cx, cz, ModPatchBiomes.DUSKCAP_FOREST, headroom());
        if (land.land == 0 && land.spilled == 0) return false;
        if (!EyrieGen.clear(seed, land.x0 + 8, land.z0 + 8)) return false; // nothing in a nest's breath-cleared ground
        ClusterLattice l = EndLattice.forSeed(seed);
        double[] depth = land.depths((x, z) -> EndBiomes.patchDepth(l, x, z, EndZones.Zone.MUSHROOM));
        boolean changed = ground(level, land, seed, depth);
        double ramp = EndOverhaulConfig.mushroomEdgeRamp();
        java.util.List<BlockPos> feet = new java.util.ArrayList<>();
        // the patch's Elder Duskcap (change plan Dec 20), in place of this chunk's giants
        boolean elder = ElderDuskcap.holdsElder(l, cx, cz);
        if (elder) {
            BlockPos foot = elderFoot(level, land, seed, cx, cz);
            if (foot != null) {
                changed |= ElderDuskcap.grow(level, r, foot) != null;
                feet.add(foot);
            }
        }
        // a fallen giant or a fairy ring, in place of this chunk's giants, so the caps open over it
        double low = r.nextDouble(), fallen = DuskcapConfig.fallenChance();
        boolean open = !elder && depth[136] >= DuskcapConfig.groveMinDepth()
                && (low < fallen ? DuskcapFloor.fallen(level, r, land) : low < fallen + DuskcapConfig.fairyRingChance() && DuskcapFloor.ring(level, r, land));
        // the rolls keep their draws whatever the depth, then thin by the patch's fade at the foot: the forest's middle stays dense
        if (r.nextDouble() < EndOverhaulConfig.mushroomGiantChance()) {
            java.util.List<Integer> mid = land.inner(5);
            if (!mid.isEmpty()) {
                int i = mid.get(r.nextInt(mid.size()));
                int min = EndOverhaulConfig.mushroomGiantMinHeight(), max = EndOverhaulConfig.mushroomGiantMaxHeight();
                int h = min + r.nextInt(max - min + 1);
                BlockPos foot = new BlockPos(land.x0 + (i & 15), land.tops[i] + 1, land.z0 + (i >> 4));
                if (!elder && !open && r.nextDouble() < EndZones.patchFade(depth[i], ramp) && !CaveBiomeDensity.roofsMouth(l, foot.getX(), foot.getZ(), GIANT_REACH)) {
                    changed |= giant(level, r, foot, h);
                    feet.add(foot);
                }
            }
        }
        if (!elder && !open) changed |= grove(level, l, r, land, depth, feet);
        java.util.List<Integer> stalkFeet = land.inner(2);
        int stalks = open ? 0 : r.nextInt(EndOverhaulConfig.mushroomStalks() + 1);
        for (int n = 0; n < stalks && !stalkFeet.isEmpty(); n++) {
            int i = stalkFeet.remove(r.nextInt(stalkFeet.size()));
            if (r.nextDouble() < EndZones.patchFade(depth[i], ramp))
                changed |= stalk(level, r, new BlockPos(land.x0 + (i & 15), land.tops[i] + 1, land.z0 + (i >> 4)));
        }
        changed |= puffs(level, r, land);
        if (!open) changed |= sprouts(level, r, land, depth, ramp);
        return changed || open;
    }

    /** The Elder's foot: the land column nearest its aim, at least 4 inside the chunk with room over it, or null. */
    private static BlockPos elderFoot(WorldGenLevel level, PatchLand land, long seed, int cx, int cz) {
        int[] aim = ElderDuskcap.aim(seed, cx, cz);
        int best = -1, bestD = Integer.MAX_VALUE, room = ElderDuskcap.headroom();
        for (int i : land.inner(4)) {
            if (land.tops[i] + 1 + room >= level.getMaxBuildHeight()) continue;
            int d = Math.abs((i & 15) - aim[0]) + Math.abs((i >> 4) - aim[1]);
            if (d < bestD) {
                bestD = d;
                best = i;
            }
        }
        return best < 0 ? null : new BlockPos(land.x0 + (best & 15), land.tops[best] + 1, land.z0 + (best >> 4));
    }

    /**
     * Dense staggered groves (change plan Dec 20): deeper than {@code duskcapForest.groveMinDepth} into a patch, up to
     * {@code groveGiants} more giants a chunk, each {@code groveSpacing} from any other, their heights staggered
     * ({@code groveHeightMin..Max}) so caps step up and down and you can bounce through cap to cap.
     */
    private static boolean grove(WorldGenLevel level, ClusterLattice l, RandomSource r, PatchLand land, double[] depth, java.util.List<BlockPos> feet) {
        int n = DuskcapConfig.groveGiants();
        if (n <= 0) return false;
        double minDepth = DuskcapConfig.groveMinDepth(), chance = DuskcapConfig.groveGiantChance();
        int spacing = DuskcapConfig.groveSpacing(), hMin = DuskcapConfig.groveHeightMin(), hMax = DuskcapConfig.groveHeightMax();
        java.util.List<Integer> spots = new java.util.ArrayList<>();
        for (int i : land.inner(3)) if (depth[i] >= minDepth) spots.add(i);
        boolean changed = false;
        for (int k = 0; k < n && !spots.isEmpty(); k++) {
            if (r.nextDouble() >= chance) continue;
            for (int tries = 0; tries < 6; tries++) {
                int i = spots.get(r.nextInt(spots.size()));
                BlockPos foot = new BlockPos(land.x0 + (i & 15), land.tops[i] + 1, land.z0 + (i >> 4));
                boolean near = false;
                for (BlockPos f : feet) near |= Math.abs(f.getX() - foot.getX()) < spacing && Math.abs(f.getZ() - foot.getZ()) < spacing;
                if (near || CaveBiomeDensity.roofsMouth(l, foot.getX(), foot.getZ(), GIANT_REACH)) continue;
                changed |= giant(level, r, foot, hMin + r.nextInt(hMax - hMin + 1));
                feet.add(foot);
                break;
            }
        }
        return changed;
    }

    /** Spore Puffs ({@code duskcapForest.puffsMin..Max} a chunk) on open mycelium tops with air over them. */
    private static boolean puffs(WorldGenLevel level, RandomSource r, PatchLand land) {
        int lo = DuskcapConfig.puffsMin(), hi = DuskcapConfig.puffsMax();
        int n = lo + r.nextInt(hi - lo + 1);
        if (n <= 0) return false;
        java.util.List<BlockPos> open = new java.util.ArrayList<>();
        for (int i = 0; i < 256; i++) {
            if (land.tops[i] == Integer.MIN_VALUE) continue;
            BlockPos at = new BlockPos(land.x0 + (i & 15), land.tops[i] + 1, land.z0 + (i >> 4));
            if (level.getBlockState(at.below()).is(Blocks.MYCELIUM) && level.getBlockState(at).isAir()) open.add(at);
        }
        boolean changed = false;
        for (int k = 0; k < n && !open.isEmpty(); k++) {
            level.setBlock(open.remove(r.nextInt(open.size())), ModPatchBiomes.SPORE_PUFF.get().defaultBlockState(), Block.UPDATE_CLIENTS);
            changed = true;
        }
        return changed;
    }

    /**
     * Blocks a Duskcap needs over its island top: the tallest giant's stalk ({@code mushroom.giantMaxHeight}) from the air
     * block over the ground, plus its cap's rise (at most 3 at the cap's widest, radius 9) and the block itself; a small
     * stalk needs 9. So a giant's cap never meets the build limit, whatever the config says.
     */
    static int headroom() {
        return Math.max(EndOverhaulConfig.mushroomGiantMaxHeight() + 1 + CAP_RISE + 1, 9);
    }

    /** The most a giant's cap rises over its stalk's top: round(max(1.5, 9 / 2.6)). */
    static final int CAP_RISE = 3;

    /**
     * Mycelium in patches over the End Stone, by a fine noise: a pure function of seed and position. The share ramps in
     * from the patch's edge ({@code mushroom.edgeRamp}) and a little spills onto the End Wastes next door as scattered
     * specks ({@code edgeSpill}, {@code spillShare}), so the forest floor fades out instead of stopping on the biome line.
     */
    private static boolean ground(WorldGenLevel level, PatchLand land, long seed, double[] depth) {
        double share = EndOverhaulConfig.mushroomGroundShare();
        if (share <= 0) return false;
        double ramp = EndOverhaulConfig.mushroomEdgeRamp(), spill = EndOverhaulConfig.mushroomEdgeSpill(), spillShare = EndOverhaulConfig.mushroomSpillShare();
        boolean changed = false;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int i = 0; i < 256; i++) {
            int x = land.x0 + (i & 15), z = land.z0 + (i >> 4);
            int y = land.tops[i];
            if (y != Integer.MIN_VALUE) {
                double s = share * EndZones.coverShare(Math.max(1e-9, depth[i]), ramp, spill, spillShare);
                if (GroundMath.patchRank(seed ^ GROUND_SALT, x, z, 20) <= 1 - s) continue;
            } else {
                y = land.spill[i];
                if (y == Integer.MIN_VALUE) continue;
                double s = share * EndZones.coverShare(Math.min(0, depth[i]), ramp, spill, spillShare); // a Wastes quart over the noise's edge counts as the edge
                if (s <= 0 || GroundMath.unit(seed ^ SPILL_SALT, x, 0, z) >= s) continue;
            }
            if (stepped(level, x, y, z)) continue;
            level.setBlock(m.set(x, y, z), Blocks.MYCELIUM.defaultBlockState(), Block.UPDATE_CLIENTS);
            changed = true;
        }
        return changed;
    }

    /** Whether the top at (x, y, z) has a lower neighbour in its own chunk (the next chunk's heights depend on which was grown first): mycelium there shows its brown side as a band along the step. */
    static boolean stepped(WorldGenLevel level, int x, int y, int z) {
        for (var d : net.minecraft.core.Direction.Plane.HORIZONTAL)
            if ((x + d.getStepX()) >> 4 == x >> 4 && (z + d.getStepZ()) >> 4 == z >> 4
                    && io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE_WG, x + d.getStepX(), z + d.getStepZ()) - 1 < y)
                return true;
        return false;
    }

    /**
     * Whether the caps this thread is growing now are lit: set by {@link #place} from the seeded life over the chunk (every
     * dragon alive, as life catch-up's gen look reads it), so a forest is born with the glow the live life will ask of it
     * and new chunks need no catch-up. Per thread, as C2ME grows chunks in parallel; off (dim) outside {@link #place}.
     */
    private static final ThreadLocal<Boolean> LIT_NOW = ThreadLocal.withInitial(() -> Boolean.FALSE);

    /** A cap as world gen grows it: lit or dim by the seeded life ({@link #LIT_NOW}); life catch-up keeps it with the live life after. */
    static BlockState cap() {
        return ModPatchBiomes.DUSKCAP.get().defaultBlockState().setValue(DuskcapBlock.LIT, LIT_NOW.get());
    }

    static BlockState stem() {
        return ModPatchBiomes.DUSKCAP_STEM.get().defaultBlockState();
    }

    /** Sets {@code at} if it is air (or replaceable plant growth, or sprouts: a stalk grows through them). */
    static boolean put(WorldGenLevel level, BlockPos at, BlockState s) {
        BlockState was = level.getBlockState(at);
        if (!open(was)) return false;
        level.setBlock(at, s, Block.UPDATE_CLIENTS);
        // a cap or a fallen stem shades the wild ground as a stalk does; the mycelium round a giant somebody grew is theirs
        if (s.canOcclude() && level instanceof net.minecraft.server.level.WorldGenRegion) root(level, at);
        return true;
    }

    /** Whether a Duskcap may grow into this block. */
    static boolean open(BlockState was) {
        return was.isAir() || was.canBeReplaced() || was.is(ModPatchBiomes.DUSKCAP_SPROUTS.get());
    }

    /** The ground under a stalk stays End Stone (mycelium under a block would turn to dirt). */
    static void root(WorldGenLevel level, BlockPos foot) {
        BlockPos under = foot.below();
        if (level.getBlockState(under).is(Blocks.MYCELIUM)) level.setBlock(under, Blocks.END_STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
    }

    /**
     * A giant Duskcap rooted at {@code foot} (the air block over the ground), its stalk {@code h} blocks high: 2x2 when
     * tall, flared at the foot, leaning up to 3 blocks over its upper half, a wild one bowed on the way; then its cap: broad and
     * shallow (radius 5..9) with a drooping rim, or, on some wild ones, a bell or a cup. Public for game tests. Writes within 3 + 10 blocks of the foot sideways and h + 4 up.
     */
    public static boolean giant(WorldGenLevel level, RandomSource r, BlockPos foot, int h) {
        return giant(level, r, foot, h, true);
    }

    /** Most a giant grown from sprouts leans, blocks: less than a wild one, so it stays over the room it was given. */
    private static final int GROWN_LEAN = 1;

    /** A giant grown by hand: nearly straight, with a thin ring of sprouts and no young ones. */
    static boolean grown(WorldGenLevel level, RandomSource r, BlockPos foot, int h) {
        return giant(level, r, foot, h, false);
    }

    /** Whether a grown giant {@code h} high has room at {@code foot}: its stalk's way up, and every block its cap may fill. */
    static boolean roomToGrow(net.minecraft.world.level.LevelReader level, BlockPos foot, int h) {
        if (level.isOutsideBuildHeight(foot.above(h + CAP_RISE))) return false;
        for (int k = 1; k < h; k++) if (!open(level.getBlockState(foot.above(k)))) return false;
        int reach = (int) Math.ceil(capRadius(h, 1)) + 1 + GROWN_LEAN;
        for (BlockPos p : BlockPos.betweenClosed(foot.offset(-reach, h - 2, -reach), foot.offset(reach, h + CAP_RISE, reach))) {
            if (Math.hypot(p.getX() - foot.getX(), p.getZ() - foot.getZ()) > reach) continue;
            BlockState s = level.getBlockState(p);
            if (!open(s) && !s.is(net.minecraft.tags.BlockTags.LEAVES)) return false;
        }
        return true;
    }

    private static double capRadius(int h, double roll) {
        return Math.min(9, 3.0 + h / 4.0 + roll);
    }

    private static boolean giant(WorldGenLevel level, RandomSource r, BlockPos foot, int h, boolean wild) {
        int thick = h >= 16 ? 2 : 1;
        double a = r.nextDouble() * Math.PI * 2, lean = r.nextDouble() * (wild ? 3.0 : GROWN_LEAN);
        double lx = Math.cos(a) * lean, lz = Math.sin(a) * lean;
        double bow = wild && thick == 2 ? (r.nextDouble() - 0.5) * 3.6 : 0;
        Bow way = new Bow(lx, lz, -Math.sin(a) * bow, Math.cos(a) * bow);
        boolean placed = false;
        int tx = foot.getX(), tz = foot.getZ();
        for (int k = 0; k < h; k++) {
            double t = k / (double) h;
            tx = foot.getX() + way.x(t);
            tz = foot.getZ() + way.z(t);
            for (int dx = 0; dx < thick; dx++)
                for (int dz = 0; dz < thick; dz++) placed |= put(level, new BlockPos(tx + dx, foot.getY() + k, tz + dz), stem());
            // keep the stalk joined face to face where the lean steps over
            if (k > 0) {
                int px = foot.getX() + way.x((k - 1) / (double) h), pz = foot.getZ() + way.z((k - 1) / (double) h);
                if (px != tx || pz != tz) placed |= put(level, new BlockPos(px, foot.getY() + k, tz), stem());
            }
        }
        // the foot flares: a ring of stem round the base, on a tall wild one in ribs that run up its sides to uneven heights
        for (int dx = -1; dx <= thick; dx++)
            for (int dz = -1; dz <= thick; dz++) {
                boolean corner = (dx == -1 || dx == thick) && (dz == -1 || dz == thick);
                if (corner) continue;
                int rib = thick == 1 ? 1 : wild ? 1 + r.nextInt(Math.max(2, h / 4)) : 2;
                for (int k = 0; k < rib; k++) placed |= put(level, foot.offset(dx, k, dz), stem());
                if (wild || level.getLevel().dimension() == net.minecraft.world.level.Level.END) root(level, foot.offset(dx, 0, dz)); // a player's ground elsewhere is left alone
            }
        if (thick == 2) dress(level, r, foot, h, way);
        cluster(level, r, foot, wild);
        double rad = capRadius(h, r.nextDouble());
        double mx = tx + (thick - 1) / 2.0, mz = tz + (thick - 1) / 2.0, look = wild ? r.nextDouble() : 1;
        if (look < DuskcapConfig.bellShare()) placed |= bell(level, r, mx, mz, foot.getY() + h, rad, Math.min(h / 3, 5));
        else if (look < DuskcapConfig.bellShare() + DuskcapConfig.cupShare()) placed |= cup(level, mx, mz, foot.getY() + h, rad);
        else placed |= dome(level, r, mx, mz, foot.getY() + h, rad) != Integer.MIN_VALUE;
        for (int dx = 0; dx < thick; dx++) for (int dz = 0; dz < thick; dz++) meet(level, tx + dx, foot.getY() + h, tz + dz);
        return placed;
    }

    /** Carries a stem's column on from {@code y} up into the hollow of its cap, until it meets it. */
    static void meet(WorldGenLevel level, int x, int y, int z) {
        BlockPos p = new BlockPos(x, y, z);
        int gap = 0;
        while (gap < 6 && !level.getBlockState(p.above(gap)).is(ModPatchBiomes.DUSKCAP.get())) gap++;
        if (gap < 6) for (int k = 0; k < gap; k++) put(level, p.above(k), stem());
    }

    /** How a stem strays from upright over its height's share t: leaning ({@code lx, lz}) toward its top, bowed ({@code bx, bz}) in its middle. */
    private record Bow(double lx, double lz, double bx, double bz) {
        int x(double t) {
            return (int) Math.round(lx * t * t + bx * Math.sin(Math.PI * t));
        }

        int z(double t) {
            return (int) Math.round(lz * t * t + bz * Math.sin(Math.PI * t));
        }
    }

    /** A bell: a narrow dome whose sides hang {@code hang} blocks down round the stem and flare at the hem. */
    private static boolean bell(WorldGenLevel level, RandomSource r, double cxm, double czm, int top, double rad, int hang) {
        double side = Math.max(2.6, rad * 0.62);
        boolean placed = dome(level, r, cxm, czm, top, side) != Integer.MIN_VALUE;
        int span = (int) Math.ceil(side) + 2;
        for (int dx = -span; dx <= span; dx++)
            for (int dz = -span; dz <= span; dz++) {
                double px = Math.floor(cxm) + dx, pz = Math.floor(czm) + dz, d = Math.hypot(px - cxm, pz - czm);
                for (int k = 1; k <= hang; k++) {
                    double out = d - side - (k == hang ? 0.9 : 0);
                    if (out > 0.3 || out < -0.9 || k == hang && r.nextInt(5) == 0) continue;
                    placed |= put(level, BlockPos.containing(px, top - k, pz), cap());
                }
            }
        return placed;
    }

    /** A cup: the cap turned up into a shallow bowl. */
    private static boolean cup(WorldGenLevel level, double cxm, double czm, int top, double rad) {
        boolean placed = false;
        double wide = rad * 0.85;
        int span = (int) Math.ceil(wide) + 1;
        for (int dx = -span; dx <= span; dx++)
            for (int dz = -span; dz <= span; dz++) {
                double px = Math.floor(cxm) + dx, pz = Math.floor(czm) + dz, d = Math.hypot(px - cxm, pz - czm);
                if (d > wide + 0.3) continue;
                double f = Math.min(1, d / wide), in = Math.max(0, d - 1) / wide;
                int y = (int) Math.round(CAP_RISE * f * f), low = (int) Math.round(CAP_RISE * in * in);
                for (int k = low; k <= y; k++) placed |= put(level, BlockPos.containing(px, top + k, pz), cap());
            }
        return placed;
    }

    /** What a tall giant's 2x2 stem wears (2026-12-22): small bracket caps up its sides and often a ragged pale veil under its cap. */
    private static void dress(WorldGenLevel level, RandomSource r, BlockPos foot, int h, Bow way) {
        int n = r.nextInt(DuskcapConfig.giantBrackets() + 1), side = r.nextInt(4);
        for (int b = 0; b < n; b++) {
            int k = 4 + (int) ((h - 9) * (b + r.nextDouble()) / n);
            double t = k / (double) h;
            var d = net.minecraft.core.Direction.from2DDataValue(side + b * 2 + r.nextInt(2));
            int out = d.getAxisDirection() == net.minecraft.core.Direction.AxisDirection.POSITIVE ? 2 : 1;
            ElderDuskcap.bracket(level, foot.getX() + way.x(t), foot.getY() + k, foot.getZ() + way.z(t), d, out, 1 + r.nextInt(2));
        }
        if (r.nextDouble() >= DuskcapConfig.giantVeil()) return;
        int k = h - 4 - r.nextInt(2);
        double t = k / (double) h;
        int x = foot.getX() + way.x(t), z = foot.getZ() + way.z(t);
        for (int dx = -1; dx <= 2; dx++)
            for (int dz = -1; dz <= 2; dz++) {
                boolean cx = dx == -1 || dx == 2, cz = dz == -1 || dz == 2;
                if (cx == cz) continue; // the stem itself, and the corners
                put(level, new BlockPos(x + dx, foot.getY() + k, z + dz), stem());
                if (r.nextInt(3) == 0) put(level, new BlockPos(x + dx, foot.getY() + k - 1, z + dz), stem());
            }
    }

    /** Young Duskcaps close round a giant's foot, and a ring of sprouts outside them, broken here and there; one grown by hand gets only a few sprouts. */
    private static void cluster(WorldGenLevel level, RandomSource r, BlockPos foot, boolean wild) {
        int most = DuskcapConfig.giantCluster(), n = most == 0 || !wild ? 0 : r.nextInt(most + 1);
        for (int i = 0; i < n; i++) {
            double a = r.nextDouble() * Math.PI * 2, d = 3 + r.nextDouble() * 1.5;
            BlockPos at = floor(level, foot.offset((int) Math.round(Math.cos(a) * d), 2, (int) Math.round(Math.sin(a) * d)));
            if (at == null) continue;
            put(level, at, stem());
            root(level, at);
            crown(level, at.above());
        }
        double closed = wild ? DuskcapConfig.sproutRing() : DuskcapConfig.sproutRingGrown(), rad = 4 + r.nextDouble() * 2;
        if (closed <= 0) return;
        BlockPos last = null;
        for (int i = 0; i < 48; i++) {
            double a = i / 48.0 * Math.PI * 2;
            BlockPos over = foot.offset((int) Math.round(Math.cos(a) * rad), 2, (int) Math.round(Math.sin(a) * rad));
            if (over.equals(last)) continue;
            last = over;
            if (r.nextDouble() >= closed) continue;
            BlockPos at = floor(level, over);
            if (at != null) level.setBlock(at, sprout(1 + r.nextInt(3)), Block.UPDATE_CLIENTS);
        }
    }

    /** The open block on the forest's floor at most a few blocks under {@code at}, or null. */
    private static BlockPos floor(WorldGenLevel level, BlockPos at) {
        for (int k = 0; k < 5 && level.getBlockState(at.below()).isAir(); k++) at = at.below();
        var ground = level.getBlockState(at.below());
        return level.getBlockState(at).isAir() && (ground.is(Blocks.END_STONE) || ground.is(Blocks.MYCELIUM)) ? at : null;
    }

    static BlockState sprout(int n) {
        return ModPatchBiomes.DUSKCAP_SPROUTS.get().defaultBlockState().setValue(DuskcapSproutBlock.SPROUTS, n).setValue(DuskcapSproutBlock.LIT, LIT_NOW.get());
    }

    /** Clumps of sprouts on the floor ({@code duskcapForest.sproutPatches}), full in the middle and thin at the rim, fading out with the patch. */
    private static boolean sprouts(WorldGenLevel level, RandomSource r, PatchLand land, double[] depth, double ramp) {
        boolean changed = false;
        for (int k = 0; k < DuskcapConfig.sproutPatches(); k++) {
            int cx = r.nextInt(16), cz = r.nextInt(16), n = 1 + r.nextInt(DuskcapConfig.sproutPatchSize());
            for (int j = 0; j < n; j++) {
                int dx = r.nextInt(3) - r.nextInt(3), dz = r.nextInt(3) - r.nextInt(3), x = cx + dx, z = cz + dz;
                double keep = r.nextDouble();
                int size = Math.max(1, 3 - Math.max(Math.abs(dx), Math.abs(dz)) + r.nextInt(2) - r.nextInt(2));
                if (x < 0 || x > 15 || z < 0 || z > 15) continue;
                int i = z << 4 | x;
                if (land.tops[i] == Integer.MIN_VALUE || keep >= EndZones.patchFade(depth[i], ramp)) continue;
                BlockPos at = floor(level, new BlockPos(land.x0 + x, land.tops[i] + 1, land.z0 + z));
                if (at == null) continue;
                level.setBlock(at, sprout(Math.min(3, size)), Block.UPDATE_CLIENTS);
                changed = true;
            }
        }
        return changed;
    }

    /** A small cap: one block, and four a step lower round it. */
    private static boolean crown(WorldGenLevel level, BlockPos top) {
        boolean placed = put(level, top, cap());
        for (var d : net.minecraft.core.Direction.Plane.HORIZONTAL) placed |= put(level, top.relative(d).below(), cap());
        return placed;
    }

    /**
     * A broad shallow cap over {@code (cxm, czm)} (the stem's middle, in whole or half blocks) at {@code top}, radius
     * {@code rad}, rising rad / 2.6 (at least 1.5) to its crown, its rim drooping a block or two. Returns the crown's y,
     * or {@link Integer#MIN_VALUE} if nothing was placed.
     */
    static int dome(WorldGenLevel level, RandomSource r, double cxm, double czm, int top, double rad) {
        boolean placed = false;
        double rise = Math.max(1.5, rad / 2.6);
        int span = (int) Math.ceil(rad) + 1;
        for (int dx = -span; dx <= span; dx++)
            for (int dz = -span; dz <= span; dz++) {
                double px = Math.floor(cxm) + dx, pz = Math.floor(czm) + dz;
                double d = Math.hypot(px + 0.5 - (cxm + 0.5), pz + 0.5 - (czm + 0.5));
                if (d > rad + 0.3) continue;
                double f = Math.min(1, d / rad);
                int y = top + (int) Math.round(rise * (1 - f * f));
                // the shell, filled down to its neighbours' height so a steep part has no holes
                double fo = Math.min(1, (d + 1) / rad);
                int below = top + (int) Math.round(rise * (1 - fo * fo));
                for (int yy = Math.min(y, below); yy <= y; yy++) placed |= put(level, BlockPos.containing(px, yy, pz), cap());
                if (d > rad - 1.2) { // the rim droops a block or two
                    int droop = d > rad - 0.5 && r.nextInt(3) == 0 ? 2 : 1;
                    for (int k = 1; k <= droop; k++) placed |= put(level, BlockPos.containing(px, y - k, pz), cap());
                }
            }
        return placed ? top + (int) Math.round(rise) : Integer.MIN_VALUE;
    }

    /** A small Duskcap: a pale stalk 3..7 high under a little cap ({@link #crown}). */
    public static boolean stalk(WorldGenLevel level, RandomSource r, BlockPos foot) {
        int h = 3 + r.nextInt(5);
        boolean placed = false;
        for (int k = 0; k < h; k++) placed |= put(level, foot.above(k), stem());
        root(level, foot);
        BlockPos top = foot.above(h);
        placed |= crown(level, top);
        return placed;
    }
}
