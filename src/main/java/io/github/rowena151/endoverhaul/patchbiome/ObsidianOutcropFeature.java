package io.github.rowena151.endoverhaul.patchbiome;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.OpenLandConfig;
import io.github.rowena151.endoverhaul.ground.GroundMath;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModPatchBiomes;
import io.github.rowena151.endoverhaul.terrain.GlassWave;
import io.github.rowena151.endoverhaul.terrain.MeltedGlass;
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
 * The Obsidian Wastes' ground and formations (docs/11, V1-I). End Stone stays the most of the ground: obsidian lies
 * melted into it in sheets with burnt edges ({@code obsidian.groundShare}, {@link MeltedGlass}), low outcrops break it, now and then a jagged ridge runs across an
 * island, leaning shards stand on it and, rarely, the stump of a small obsidian spike. Crying obsidian is mixed in, more
 * of it where a dragon's seeded life is high ({@code obsidian.cryingQuiet} to {@code cryingAlive}, and the ground's veins on top of that); world gen never
 * reads the live state. That share is fixed once placed, deliberately: crying obsidian is a plain block that gives a
 * little light, so swapping it later would mean a light update per block over a whole patch. What follows the live
 * life instead is how hard it weeps ({@code obsidian.weepBoost}, client particles only, CryingObsidianLifeMixin). The ground patches are a pure function of seed and position, so chunks agree at their seams.
 * Formations stand on land at least 3 blocks inside the chunk and reach at most 8 past it, inside the area a feature
 * may write. Keeps clear of a structure's pieces ({@link PatchLand}).
 */
public class ObsidianOutcropFeature extends Feature<NoneFeatureConfiguration> {
    private static final long GROUND_SALT = 0x1F83D9ABFB41BD6BL, SPILL_SALT = 0x2B3E6C1F9B05688CL, CRACK_SALT = 0x1F9B05688C2B3E6CL, RIM_SALT = 0x7137449123EF65CDL, WAVE_SALT = 0x3956C25BF348B538L;
    private static final java.util.concurrent.ConcurrentHashMap<Long, io.github.rowena151.endoverhaul.terrain.Cracks> CRACKS = new java.util.concurrent.ConcurrentHashMap<>();

    /** The glowing veins over the glass, by seed. */
    private static final java.util.concurrent.ConcurrentHashMap<Long, io.github.rowena151.endoverhaul.terrain.Cracks> VEINS = new java.util.concurrent.ConcurrentHashMap<>();

    public ObsidianOutcropFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource r = ctx.random();
        int cx = ctx.origin().getX() >> 4, cz = ctx.origin().getZ() >> 4;
        long seed = level.getSeed();
        PatchLand land = PatchLand.withSpill(level, cx, cz, ModPatchBiomes.OBSIDIAN_WASTES, PatchLand.OBSIDIAN_HEADROOM);
        if (land.land == 0 && land.spilled == 0) return false;
        ClusterLattice l = EndLattice.forSeed(seed);
        if (!EyrieGen.clear(seed, land.x0 + 8, land.z0 + 8)) return false; // nothing in a nest's breath-cleared ground
        double[] depth = land.depths((x, z) -> EndBiomes.patchDepth(l, x, z, EndZones.Zone.OBSIDIAN));
        double life = EndBiomes.potential(l, land.x0 + 8, land.z0 + 8);
        double crying = EndOverhaulConfig.obsidianCryingQuiet() + (EndOverhaulConfig.obsidianCryingAlive() - EndOverhaulConfig.obsidianCryingQuiet()) * life;
        boolean changed = ground(level, land, seed, crying, life, depth);
        changed |= cracks(level, land, seed, crying, depth);
        java.util.List<Integer> feet = land.inner(3);
        if (feet.isEmpty()) return changed;
        double ramp = EndOverhaulConfig.obsidianEdgeRamp();
        if (wave(level, land, seed, depth, crying)) return true; // it has its chunk to itself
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
            if (r.nextDouble() < EndZones.patchFade(depth[i], ramp)) changed |= fan(level, r, land, i, seed, crying);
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
     * The glass of a formation, {@code up} of the way from its foot (0) to its top (1): it cooled from the tip down, so what
     * still weeps is gathered at the foot, {@code crying} of its height, and the rest is dark. Scattered all over, it only made
     * the shape harder to see.
     */
    private static BlockState cooled(RandomSource r, double crying, double up) {
        return pick(r, up < 0 ? 0 : Math.max(0, Math.min(1, (crying + 0.15 - up) / 0.15)));
    }

    /** Is this one of the chunks where a wave of glass may have frozen? Whether it did hangs on the ground there. */
    public static boolean mayWave(long seed, int cx, int cz) {
        return GroundMath.unit(seed ^ WAVE_SALT, cx, 0, cz) < EndOverhaulConfig.obsidianWaveChance();
    }

    /**
     * A wave of ground and glass that froze while it broke ({@link GlassWave}) in the middle of the chunk, on ground level enough for it, breaking the way
     * the fans near it lean. Its lip and the back of its hollow still weep. It lies whole inside this chunk.
     */
    private static boolean wave(WorldGenLevel level, PatchLand land, long seed, double[] depth, double crying) {
        int cx = land.x0 >> 4, cz = land.z0 >> 4, x = land.x0 + 8, z = land.z0 + 8;
        if (!mayWave(seed, cx, cz) || ShardCrown.chosen(seed, cx, cz, EndOverhaulConfig.obsidianCrownSpacing(), EndOverhaulConfig.obsidianCrownChance())) return false;
        if (GroundMath.unit(seed ^ WAVE_SALT, cx, 1, cz) >= EndZones.patchFade(depth[8 + 8 * 16], EndOverhaulConfig.obsidianEdgeRamp())) return false;
        int y = land.top(8, 8);
        if (y == Integer.MIN_VALUE) return false;
        GlassWave w = GlassWave.roll(seed ^ BlockPos.asLong(x, 0, z), BladeFan.flow(seed, x, z, OpenLandConfig.flowScale()), EndOverhaulConfig.obsidianWaveMinHeight(), EndOverhaulConfig.obsidianWaveMaxHeight());
        GlassWave.Part[][][] shape = w.shape();
        for (int dx = -GlassWave.REACH; dx <= GlassWave.REACH; dx++)
            for (int dz = -GlassWave.REACH; dz <= GlassWave.REACH; dz++) {
                GlassWave.Part[][] row = shape[dx + GlassWave.REACH];
                if (row[1][dz + GlassWave.REACH] == GlassWave.Part.NONE && row[0][dz + GlassWave.REACH] == GlassWave.Part.NONE) continue;
                int top = land.top(8 + dx, 8 + dz);
                if (top == Integer.MIN_VALUE || Math.abs(top - y) > 2 || land.crowded(8 + dx, 8 + dz)) return false;
            }
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dx = -GlassWave.REACH; dx <= GlassWave.REACH; dx++)
            for (int dz = -GlassWave.REACH; dz <= GlassWave.REACH; dz++) {
                int top = land.top(8 + dx, 8 + dz);
                GlassWave.Part[][] row = shape[dx + GlassWave.REACH];
                boolean stands = row[1][dz + GlassWave.REACH] != GlassWave.Part.NONE;
                for (int h = 0; h <= w.top(); h++) {
                    GlassWave.Part part = row[h][dz + GlassWave.REACH];
                    if (part == GlassWave.Part.NONE) continue;
                    if (part == GlassWave.Part.FLOOR) { // the ground's own top, wherever that is
                        put(level, m.set(x + dx, top, z + dz), glass(seed, x + dx, top, z + dz, crying));
                        continue;
                    }
                    put(level, m.set(x + dx, y + h, z + dz), (switch (part) {
                        case STONE -> Blocks.END_STONE;
                        case BURNT -> ModGround.SCORCHED_END_STONE.get();
                        case HOT -> Blocks.CRYING_OBSIDIAN;
                        default -> Blocks.OBSIDIAN;
                    }).defaultBlockState());
                }
                if (stands) for (int fill = top + 1; fill <= y; fill++) put(level, m.set(x + dx, fill, z + dz), Blocks.END_STONE.defaultBlockState());
            }
        return true;
    }

    /**
     * Sheets of glass melted into the End Stone ({@link MeltedGlass}), by a fine noise: a pure function of seed and position.
     * Burnt stone thins out round each, its rim stands up in broken arcs, its heart lies a block lower and veins of crying obsidian run over it. The share
     * ramps in from the patch's edge ({@code obsidian.edgeRamp}) and a little spills onto the End Wastes next door as
     * scattered specks ({@code edgeSpill}, {@code spillShare}), so the cover fades instead of stopping on the biome line.
     * Moves {@code land}'s tops with the ground, so what stands there later roots in it.
     */
    static boolean ground(WorldGenLevel level, PatchLand land, long seed, double crying, double life, double[] depth) {
        double share = EndOverhaulConfig.obsidianGroundShare();
        if (share <= 0) return false;
        double ramp = EndOverhaulConfig.obsidianEdgeRamp(), spill = EndOverhaulConfig.obsidianEdgeSpill(), spillShare = EndOverhaulConfig.obsidianSpillShare();
        MeltedGlass.Settings glass = EndOverhaulConfig.obsidianGlass();
        var veins = VEINS.computeIfAbsent(seed, k -> new io.github.rowena151.endoverhaul.terrain.Cracks(k ^ RIM_SALT, EndOverhaulConfig.obsidianVeinScale(), EndOverhaulConfig.obsidianVeinWidth()));
        double vein = EndOverhaulConfig.obsidianVeinQuiet() + (1 - EndOverhaulConfig.obsidianVeinQuiet()) * life;
        BlockState scorched = ModGround.SCORCHED_END_STONE.get().defaultBlockState();
        boolean changed = false;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int i = 0; i < 256; i++) {
            int x = land.x0 + (i & 15), z = land.z0 + (i >> 4);
            int y = land.tops[i];
            if (y == Integer.MIN_VALUE) {
                y = land.spill[i];
                if (y == Integer.MIN_VALUE) continue;
                double s = share * EndZones.coverShare(Math.min(0, depth[i]), ramp, spill, spillShare); // a Wastes quart over the noise's edge counts as the edge
                if (s <= 0 || GroundMath.unit(seed ^ SPILL_SALT, x, 0, z) >= s) continue;
                level.setBlock(m.set(x, y, z), glass(seed, x, y, z, crying), Block.UPDATE_CLIENTS);
                changed = true;
                continue;
            }
            double s = share * EndZones.coverShare(Math.max(1e-9, depth[i]), ramp, spill, spillShare);
            double rank = GroundMath.patchRank(seed ^ GROUND_SALT, x, z, 20);
            MeltedGlass.Part part = MeltedGlass.part(glass, rank, s, GroundMath.patchRank(seed ^ RIM_SALT, x, z, 7), GroundMath.unit(seed ^ RIM_SALT, x, 0, z));
            if (part == MeltedGlass.Part.NONE) continue;
            changed = true;
            if (part == MeltedGlass.Part.SCORCHED) {
                level.setBlock(m.set(x, y, z), scorched, Block.UPDATE_CLIENTS);
                continue;
            }
            double weeps = MeltedGlass.crying(crying, MeltedGlass.in(rank, s));
            if (part != MeltedGlass.Part.RIM && veins.at(x, z)) weeps = Math.max(weeps, vein);
            BlockState block = glass(seed, x, y, z, weeps);
            boolean sunk = part == MeltedGlass.Part.HEART && level.getBlockState(m.set(x, y - 1, z)).is(Blocks.END_STONE) && level.getBlockState(m.set(x, y - 2, z)).is(Blocks.END_STONE);
            level.setBlock(m.set(x, y, z), sunk ? Blocks.AIR.defaultBlockState() : block, Block.UPDATE_CLIENTS);
            if (sunk) level.setBlock(m.set(x, --land.tops[i], z), block, Block.UPDATE_CLIENTS);
            else if (part == MeltedGlass.Part.RIM && level.getBlockState(m.set(x, y + 1, z)).isAir()) level.setBlock(m.set(x, ++land.tops[i], z), Blocks.OBSIDIAN.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        return changed;
    }

    private static BlockState glass(long seed, int x, int y, int z, double crying) {
        return (GroundMath.unit(seed ^ GROUND_SALT, x, y, z) < crying ? Blocks.CRYING_OBSIDIAN : Blocks.OBSIDIAN).defaultBlockState();
    }

    /** Ground of any kind here: the stone, or the glass on it. */
    private static boolean ground(BlockState s) {
        return stone(s) || s.is(Blocks.OBSIDIAN) || s.is(Blocks.CRYING_OBSIDIAN);
    }

    /** The island's own ground, burnt or not: what a formation may stand in. */
    private static boolean stone(BlockState s) {
        return s.is(Blocks.END_STONE) || s.is(ModGround.SCORCHED_END_STONE.get());
    }

    /** Sets {@code at} if it is air or the island's own End Stone. */
    private static boolean put(WorldGenLevel level, BlockPos at, BlockState s) {
        BlockState was = level.getBlockState(at);
        if (!was.isAir() && !stone(was)) return false;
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
                for (int k = -1; k <= h; k++) placed |= put(level, new BlockPos(x + dx, y + k, z + dz), cooled(r, crying, (k - 1) / 3.0));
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
            for (int k = 0; k <= h; k++) placed |= put(level, new BlockPos(px, y + k, pz), cooled(r, crying, (k - 1) / 4.0));
            if (r.nextInt(3) == 0) { // a second, lower course on one side
                int sx = px + (int) Math.round(-uz), sz = pz + (int) Math.round(ux);
                for (int k = 0; k < h; k++) placed |= put(level, new BlockPos(sx, y + k, sz), cooled(r, crying, (k - 1) / 4.0));
            }
        }
        return placed;
    }

    /**
     * A fan of leaning shards (Dec 22; before, a single square post): a row of tapering blades, all leaning the way this
     * part of the patch flows, so neighbouring fans read as one broken sheet of glass.
     */
    private static boolean fan(WorldGenLevel level, RandomSource r, PatchLand land, int i, long seed, double crying) {
        int x = land.x0 + (i & 15), z = land.z0 + (i >> 4), y = land.tops[i];
        java.util.List<ShardCrown.Blade> blades = BladeFan.row(r.nextLong(), BladeFan.flow(seed, x, z, OpenLandConfig.flowScale()),
                OpenLandConfig.fanMinHeight(), OpenLandConfig.fanMaxHeight(), OpenLandConfig.fanMinBlades(), OpenLandConfig.fanMaxBlades(), OpenLandConfig.fanLean());
        if (BladeFan.reach(blades) > 15) return false; // stays inside the area a feature may write
        boolean placed = false;
        int[] tip = new int[2];
        for (ShardCrown.Blade b : blades)
            if (BladeFan.grounded(b, x, y, z, (gx, gy, gz) -> ground(level.getBlockState(new BlockPos(gx, gy, gz)))))
                placed |= BladeFan.draw(b, x, y, z, BladeFan.ROOT, tip, (bx, by, bz) -> put(level, new BlockPos(bx, by, bz), cooled(r, crying, (by - y - 1) / (double) b.height())));
        return placed;
    }

    /**
     * Cracks across the ground (Dec 22): a block deep and about a block wide, floored with obsidian that weeps more than
     * the rest, so the patch glows from its seams. Lowers {@code land}'s tops, so what stands there later roots in the
     * crack. A pure function of seed and position (the column's own blocks only), so chunks agree at their seams.
     */
    private static boolean cracks(WorldGenLevel level, PatchLand land, long seed, double crying, double[] depth) {
        double cover = OpenLandConfig.crackCover();
        if (cover <= 0) return false;
        var cracks = CRACKS.computeIfAbsent(seed, s -> new io.github.rowena151.endoverhaul.terrain.Cracks(s, OpenLandConfig.crackScale(), OpenLandConfig.crackWidth()));
        double ramp = EndOverhaulConfig.obsidianEdgeRamp(), glow = Math.min(1, crying * OpenLandConfig.crackGlow());
        boolean changed = false;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int i = 0; i < 256; i++) {
            int y = land.tops[i], x = land.x0 + (i & 15), z = land.z0 + (i >> 4);
            if (y == Integer.MIN_VALUE || !cracks.at(x, z)) continue;
            if (GroundMath.patchRank(seed ^ CRACK_SALT, x, z, 48) < 1 - cover * EndZones.patchFade(depth[i], ramp)) continue;
            if (!level.getBlockState(m.set(x, y - 1, z)).is(Blocks.END_STONE) || !level.getBlockState(m.set(x, y - 2, z)).is(Blocks.END_STONE)) continue;
            level.setBlock(m.set(x, y, z), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            level.setBlock(m.set(x, y - 1, z), (GroundMath.unit(seed ^ CRACK_SALT, x, y, z) < glow ? Blocks.CRYING_OBSIDIAN : Blocks.OBSIDIAN).defaultBlockState(), Block.UPDATE_CLIENTS);
            land.tops[i] = y - 1;
            changed = true;
        }
        return changed;
    }

    /**
     * The stump of a small obsidian spike: 3x3 tapering to one block, 8..15 high, its top broken off unevenly, each column
     * whole from the ground up. None where its foot would hang over an island's rim.
     */
    private static boolean spike(WorldGenLevel level, RandomSource r, PatchLand land, int i, double crying) {
        int x = land.x0 + (i & 15), z = land.z0 + (i >> 4), y = land.tops[i] - 1;
        int h = 8 + r.nextInt(8);
        int[] foot = new int[9];
        for (int n = 0; n < 9; n++) {
            int fx = x + n / 3 - 1, fz = z + n % 3 - 1;
            while (foot[n] < BladeFan.ROOT && !ground(level.getBlockState(new BlockPos(fx, y - foot[n], fz)))) foot[n]++;
            if (foot[n] == BladeFan.ROOT) return false;
        }
        boolean placed = false;
        for (int n = 0; n < 9; n++) {
            int dx = n / 3 - 1, dz = n % 3 - 1, top = 0;
            while (top < h && Math.sqrt(dx * dx + dz * dz) <= 1.6 * (1 - (top + 1) / (double) (h + 2)) + 0.3) top++;
            if (n != 4) top -= r.nextInt(3); // the break
            for (int k = -foot[n]; k <= top; k++) placed |= put(level, new BlockPos(x + dx, y + k, z + dz), cooled(r, crying, (k - 2) / (double) h));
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
            int[] top = {x, z};
            placed |= BladeFan.draw(b, x, y, z, 2, top, (bx, by, bz) -> put(level, new BlockPos(bx, by, bz), cooled(r, crying, (by - y - 1) / (double) b.height())));
            BlockPos tip = new BlockPos(top[0], y + 2 + b.height(), top[1]);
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
