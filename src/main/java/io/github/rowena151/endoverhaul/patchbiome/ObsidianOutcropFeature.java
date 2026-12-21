package io.github.rowena151.endoverhaul.patchbiome;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.ground.GroundMath;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.registry.ModPatchBiomes;
import io.github.rowena151.endoverhaul.worldgen.EndBiomes;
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
 * The Obsidian Wastes' ground and formations (docs/11, V1-I). End Stone stays the most of the ground: obsidian lies on
 * it in patches ({@code obsidian.groundShare}), low outcrops break it, now and then a jagged ridge runs across an
 * island, leaning shards stand on it and, rarely, the stump of a small obsidian spike. Crying obsidian is mixed in, more
 * of it where a dragon's seeded life is high ({@code obsidian.cryingQuiet} to {@code cryingAlive}); world gen never
 * reads the live state. That share is fixed once placed, deliberately: crying obsidian is a plain block that gives a
 * little light, so swapping it later would mean a light update per block over a whole patch. What follows the live
 * life instead is how hard it weeps ({@code obsidian.weepBoost}, client particles only, CryingObsidianLifeMixin). The ground patches are a pure function of seed and position, so chunks agree at their seams.
 * Formations stand on land at least 3 blocks inside the chunk and reach at most 8 past it, inside the area a feature
 * may write. Leaves chunks with a structure on or by them alone.
 */
public class ObsidianOutcropFeature extends Feature<NoneFeatureConfiguration> {
    private static final long GROUND_SALT = 0x1F83D9ABFB41BD6BL, SPILL_SALT = 0x2B3E6C1F9B05688CL;

    public ObsidianOutcropFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource r = ctx.random();
        int cx = ctx.origin().getX() >> 4, cz = ctx.origin().getZ() >> 4;
        long seed = level.getSeed();
        if (!PatchLand.free(level, cx, cz)) return false;
        PatchLand land = PatchLand.withSpill(level, cx, cz, ModPatchBiomes.OBSIDIAN_WASTES, PatchLand.OBSIDIAN_HEADROOM);
        if (land.land == 0 && land.spilled == 0) return false;
        ClusterLattice l = EndLattice.forSeed(seed);
        if (!EyrieGen.clear(seed, land.x0 + 8, land.z0 + 8)) return false; // nothing in a nest's breath-cleared ground
        double[] depth = land.depths((x, z) -> EndBiomes.patchDepth(l, x, z, EndZones.Zone.OBSIDIAN));
        double life = EndBiomes.potential(l, land.x0 + 8, land.z0 + 8);
        double crying = EndOverhaulConfig.obsidianCryingQuiet() + (EndOverhaulConfig.obsidianCryingAlive() - EndOverhaulConfig.obsidianCryingQuiet()) * life;
        boolean changed = ground(level, land, seed, crying, depth);
        java.util.List<Integer> feet = land.inner(3);
        if (feet.isEmpty()) return changed;
        double ramp = EndOverhaulConfig.obsidianEdgeRamp();
        // every roll keeps its draws whatever the depth, then thins by the patch's fade at its foot (the middle stays dense)
        int outcrops = r.nextInt(EndOverhaulConfig.obsidianOutcrops() + 1);
        for (int n = 0; n < outcrops; n++) {
            int i = feet.get(r.nextInt(feet.size()));
            if (r.nextDouble() < EndZones.patchFade(depth[i], ramp)) changed |= outcrop(level, r, land, i, crying);
        }
        if (r.nextDouble() < EndOverhaulConfig.obsidianRidgeChance()) {
            int i = feet.get(r.nextInt(feet.size()));
            if (r.nextDouble() < EndZones.patchFade(depth[i], ramp)) changed |= ridge(level, r, land, i, crying);
        }
        int shards = r.nextInt(EndOverhaulConfig.obsidianShards() + 1);
        for (int n = 0; n < shards; n++) {
            int i = feet.get(r.nextInt(feet.size()));
            if (r.nextDouble() < EndZones.patchFade(depth[i], ramp)) changed |= shard(level, r, land, i, crying);
        }
        // The Shard Crown (Dec 21): one seeded chunk per crownSpacing square, deep in a patch, off any quarry. Rolled from
        // the seed, not the feature's random, so a crown never hangs on what else this chunk drew.
        if (ShardCrown.chosen(seed, cx, cz, EndOverhaulConfig.obsidianCrownSpacing(), EndOverhaulConfig.obsidianCrownChance()))
            changed |= crown(level, land, l, seed, depth, crying);
        if (r.nextDouble() < EndOverhaulConfig.obsidianSpikeChance()) {
            java.util.List<Integer> mid = land.inner(5);
            if (!mid.isEmpty()) {
                int i = mid.get(r.nextInt(mid.size()));
                if (r.nextDouble() < EndZones.patchFade(depth[i], ramp)) changed |= spike(level, r, land, i, crying);
            }
        }
        return changed;
    }

    /** Obsidian or crying obsidian, the share of crying given. */
    private static BlockState pick(RandomSource r, double crying) {
        return (r.nextDouble() < crying ? Blocks.CRYING_OBSIDIAN : Blocks.OBSIDIAN).defaultBlockState();
    }

    /**
     * Patches of obsidian ground over the End Stone, by a fine noise: a pure function of seed and position. The share
     * ramps in from the patch's edge ({@code obsidian.edgeRamp}) and a little spills onto the End Wastes next door as
     * scattered specks ({@code edgeSpill}, {@code spillShare}), so the cover fades instead of stopping on the biome line.
     */
    static boolean ground(WorldGenLevel level, PatchLand land, long seed, double crying, double[] depth) {
        double share = EndOverhaulConfig.obsidianGroundShare();
        if (share <= 0) return false;
        double ramp = EndOverhaulConfig.obsidianEdgeRamp(), spill = EndOverhaulConfig.obsidianEdgeSpill(), spillShare = EndOverhaulConfig.obsidianSpillShare();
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
            boolean cry = GroundMath.unit(seed ^ GROUND_SALT, x, y, z) < crying;
            level.setBlock(m.set(x, y, z), (cry ? Blocks.CRYING_OBSIDIAN : Blocks.OBSIDIAN).defaultBlockState(), Block.UPDATE_CLIENTS);
            changed = true;
        }
        return changed;
    }

    /** Sets {@code at} if it is air or the island's own End Stone. */
    private static boolean put(WorldGenLevel level, BlockPos at, BlockState s) {
        BlockState was = level.getBlockState(at);
        if (!was.isAir() && !was.is(Blocks.END_STONE)) return false;
        level.setBlock(at, s, Block.UPDATE_CLIENTS);
        return true;
    }

    /** A low lump breaking the ground: 2..5 across, up to 3 high, rooted a block down. */
    private static boolean outcrop(WorldGenLevel level, RandomSource r, PatchLand land, int i, double crying) {
        int x = land.x0 + (i & 15), z = land.z0 + (i >> 4), y = land.tops[i];
        double rad = 1.0 + r.nextDouble() * 1.6, peak = 1 + r.nextInt(3);
        boolean placed = false;
        for (int dx = -3; dx <= 3; dx++)
            for (int dz = -3; dz <= 3; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz) + r.nextDouble() * 0.5;
                if (d > rad) continue;
                int h = (int) Math.round(peak * (1 - d / (rad + 0.5)));
                for (int k = -1; k <= h; k++) placed |= put(level, new BlockPos(x + dx, y + k, z + dz), pick(r, crying));
            }
        return placed;
    }

    /** A jagged wall a block or two wide running 8..14 blocks across the island, following its ground. */
    private static boolean ridge(WorldGenLevel level, RandomSource r, PatchLand land, int i, double crying) {
        int x = land.x0 + (i & 15), z = land.z0 + (i >> 4);
        double a = r.nextDouble() * Math.PI, len = 8 + r.nextInt(7);
        double ux = Math.cos(a), uz = Math.sin(a);
        boolean placed = false;
        for (int s = (int) -len / 2; s <= len / 2; s++) {
            int px = x + (int) Math.round(ux * s), pz = z + (int) Math.round(uz * s);
            int lx = px - land.x0, lz = pz - land.z0;
            int y = lx >= 0 && lx < 16 && lz >= 0 && lz < 16 ? land.top(lx, lz) : Integer.MIN_VALUE;
            if (y == Integer.MIN_VALUE) continue; // the ridge stays on this chunk's land in the biome
            double fall = 1 - Math.abs(s) / (len / 2 + 1);
            int h = 1 + (int) Math.round(fall * (1 + r.nextInt(3)));
            for (int k = 0; k <= h; k++) placed |= put(level, new BlockPos(px, y + k, pz), pick(r, crying));
            if (r.nextInt(3) == 0) { // a second, lower course on one side
                int sx = px + (int) Math.round(-uz), sz = pz + (int) Math.round(ux);
                for (int k = 0; k < h; k++) placed |= put(level, new BlockPos(sx, y + k, sz), pick(r, crying));
            }
        }
        return placed;
    }

    /** A leaning shard: a 2x2 foot then a single column, 4..9 high, leaning at most 2 blocks. */
    private static boolean shard(WorldGenLevel level, RandomSource r, PatchLand land, int i, double crying) {
        int x = land.x0 + (i & 15), z = land.z0 + (i >> 4), y = land.tops[i] + 1;
        int h = 4 + r.nextInt(6);
        double lx = (r.nextDouble() * 2 - 1) * 2.0 / h, lz = (r.nextDouble() * 2 - 1) * 2.0 / h;
        boolean placed = false;
        int lastX = x, lastZ = z;
        for (int k = 0; k < h; k++) {
            int px = x + (int) Math.round(lx * k), pz = z + (int) Math.round(lz * k);
            if (k > 0 && (px != lastX || pz != lastZ)) placed |= put(level, new BlockPos(px, y + k - 1, pz), pick(r, crying));
            lastX = px;
            lastZ = pz;
            int w = k < h / 3 ? 1 : 0;
            for (int dx = 0; dx <= w; dx++)
                for (int dz = 0; dz <= w; dz++) placed |= put(level, new BlockPos(px + dx, y + k, pz + dz), pick(r, crying));
        }
        return placed;
    }

    /** The stump of a small obsidian spike: 3x3 tapering to one block, 8..15 high, its top broken off unevenly. */
    private static boolean spike(WorldGenLevel level, RandomSource r, PatchLand land, int i, double crying) {
        int x = land.x0 + (i & 15), z = land.z0 + (i >> 4), y = land.tops[i] - 1;
        int h = 8 + r.nextInt(8);
        boolean placed = false;
        for (int k = 0; k <= h; k++) {
            double rad = 1.6 * (1 - k / (double) (h + 2)) + 0.3;
            for (int dx = -2; dx <= 2; dx++)
                for (int dz = -2; dz <= 2; dz++) {
                    if (dx * dx + dz * dz > rad * rad) continue;
                    if (k > h - 3 && r.nextInt(3) == 0) continue; // the broken top
                    placed |= put(level, new BlockPos(x + dx, y + k, z + dz), pick(r, crying));
                }
        }
        return placed;
    }

    /**
     * A Shard Crown on this chunk's deepest level ground: a mound, a near-upright tallest blade topped with a grown Drift
     * Crystal (a natural low-gravity field, so the blade's tip buds regrow; a Shelf Crystal Cluster instead inside a
     * domain, where grown fields never work), and leaning blades round it, each tipped with a Small Shelf Crystal Bud.
     */
    private static boolean crown(WorldGenLevel level, PatchLand land, ClusterLattice l, long seed, double[] depth, double crying) {
        double need = EndOverhaulConfig.obsidianEdgeRamp() / 2;
        int best = -1;
        double bestD = Double.MAX_VALUE;
        for (int i : land.inner(5)) {
            if (depth[i] < need) continue;
            double d = Math.hypot((i & 15) - 7.5, (i >> 4) - 7.5);
            if (d < bestD) {
                bestD = d;
                best = i;
            }
        }
        if (best < 0) return false;
        int x = land.x0 + (best & 15), z = land.z0 + (best >> 4), y = land.tops[best];
        // level enough: the mound's ring of ground stays within 3 blocks of the middle
        for (int i = 0; i < 256; i++) {
            if (land.tops[i] == Integer.MIN_VALUE) continue;
            double d = Math.hypot(land.x0 + (i & 15) - x, land.z0 + (i >> 4) - z);
            if (d <= ShardCrown.MOUND_RADIUS && Math.abs(land.tops[i] - y) > 3) return false;
        }
        if (io.github.rowena151.endoverhaul.structure.ObsidianQuarryStructure.mayStandNear(l, x, z, 8)) return false;
        java.util.List<ShardCrown.Blade> blades = ShardCrown.blades(seed, x, z, EndOverhaulConfig.obsidianCrownMinHeight(),
                EndOverhaulConfig.obsidianCrownMaxHeight(), EndOverhaulConfig.obsidianCrownBladesMin(), EndOverhaulConfig.obsidianCrownBladesMax(),
                EndOverhaulConfig.obsidianCrownLean());
        if (ShardCrown.reach(blades) > 15) return false; // stays inside the area a feature may write
        RandomSource r = RandomSource.create(seed ^ BlockPos.asLong(x, y, z));
        boolean placed = false;
        double mr = ShardCrown.MOUND_RADIUS;
        for (int dx = -4; dx <= 4; dx++)
            for (int dz = -4; dz <= 4; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz) + r.nextDouble() * 0.6;
                if (d > mr) continue;
                int h = (int) Math.round(2 * (1 - d / (mr + 0.5)));
                for (int k = -1; k <= h; k++) placed |= put(level, new BlockPos(x + dx, y + k, z + dz), pick(r, crying));
            }
        double e = l.settings().endScale();
        boolean field = EndZones.pastAnyEdge(l, (x + 0.5) / e, (z + 0.5) / e) > 0; // grown fields work only past every domain
        for (int n = 0; n < blades.size(); n++) {
            ShardCrown.Blade b = blades.get(n);
            int lastX = Integer.MIN_VALUE, lastZ = 0, topX = x, topZ = z;
            for (int k = -2; k <= b.height(); k++) {
                double bx = x + 0.5 + b.x(Math.max(k, 0)), bz = z + 0.5 + b.z(Math.max(k, 0)), w = b.halfWidth(Math.max(k, 0));
                int px = net.minecraft.util.Mth.floor(bx), pz = net.minecraft.util.Mth.floor(bz);
                // where the lean steps over, fill under the new column so the blade stays joined face to face
                if (lastX != Integer.MIN_VALUE && (px != lastX || pz != lastZ)) {
                    placed |= put(level, new BlockPos(px, y + k, pz), pick(r, crying));
                    placed |= put(level, new BlockPos(px, y + k, lastZ), pick(r, crying));
                }
                lastX = px;
                lastZ = pz;
                int reach = (int) Math.ceil(w) + 1;
                for (int dx = -reach; dx <= reach; dx++)
                    for (int dz = -reach; dz <= reach; dz++) {
                        double cx = px + dx + 0.5 - bx, cz = pz + dz + 0.5 - bz;
                        if ((dx != 0 || dz != 0) && cx * cx + cz * cz > w * w) continue;
                        placed |= put(level, new BlockPos(px + dx, y + 1 + k, pz + dz), pick(r, crying));
                    }
                topX = px;
                topZ = pz;
            }
            BlockPos tip = new BlockPos(topX, y + 2 + b.height(), topZ);
            if (!level.getBlockState(tip).isAir()) continue;
            BlockState cap;
            if (n == 0) cap = field
                    ? io.github.rowena151.endoverhaul.registry.ModShelf.DRIFT_CRYSTAL.get().defaultBlockState()
                            .setValue(io.github.rowena151.endoverhaul.shelf.DriftCrystalBlock.NATURAL, true)
                    : io.github.rowena151.endoverhaul.registry.ModShelf.SHELF_CRYSTAL_CLUSTER.get().defaultBlockState();
            else cap = io.github.rowena151.endoverhaul.registry.ModShelf.SMALL_SHELF_CRYSTAL_BUD.get().defaultBlockState();
            level.setBlock(tip, cap, Block.UPDATE_CLIENTS);
            placed = true;
        }
        return placed;
    }
}
