package io.github.rowena151.endoverhaul.boneshoals;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.BoneShoalsConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModBoneShoals;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.terrain.DragonBones;
import io.github.rowena151.endoverhaul.terrain.Dragonfall;
import io.github.rowena151.endoverhaul.terrain.MossPatches;
import io.github.rowena151.endoverhaul.worldgen.DragonfallSource;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * Dresses the Bone Shoals (docs/21), one chunk at a time: pale End Stone dust and lumps on the shattered slate, the dragon's skeleton across it,
 * Bone Plumes on the bones and the find in its brain case. Everything comes from the fall's own maths and the chunk's own blocks, so
 * it writes only its own chunk and never hangs on the order chunks are made in. Thread safe.
 */
public final class BoneShoals {
    private BoneShoals() {}

    static final ResourceKey<LootTable> URN = ResourceKey.create(Registries.LOOT_TABLE, EndOverhaul.id("pots/dragonfall")),
            MARROW_URN = ResourceKey.create(Registries.LOOT_TABLE, EndOverhaul.id("pots/dragonfall_marrow"));

    private record Noise(MossPatches dust, MossPatches plumes, MossPatches broken) {}

    private static final ConcurrentHashMap<Long, Noise> NOISE = new ConcurrentHashMap<>();

    private static Noise noise(long seed) {
        if (NOISE.size() > 8) NOISE.clear();
        return NOISE.computeIfAbsent(seed, k -> new Noise(new MossPatches(k ^ 0xD057L, BoneShoalsConfig.dustCover(), 11), new MossPatches(k ^ 0x9107EL, BoneShoalsConfig.plumeCover(), 7),
                new MossPatches(k ^ 0xB40CEL, BoneShoalsConfig.brokenCover(), 5)));
    }

    /** The block a bone of the skeleton is. Breath Bones breathe upward. */
    public static BlockState block(byte what) {
        if ((what & DragonBones.BREATH) != 0) return ModBoneShoals.BREATH_BONE.get().defaultBlockState();
        BlockState s = ((what & DragonBones.MARROW) != 0 ? ModBoneShoals.MARROW_BONE.get() : Blocks.BONE_BLOCK).defaultBlockState();
        return s.setValue(RotatedPillarBlock.AXIS, switch (what & 3) {
            case DragonBones.X -> Direction.Axis.X;
            case DragonBones.Z -> Direction.Axis.Z;
            default -> Direction.Axis.Y;
        });
    }

    public static boolean dress(WorldGenLevel level, ClusterLattice l, int x0, int z0, RandomSource r) {
        Dragonfall.Site site = DragonfallSource.at(l, x0 + 8, z0 + 8, 12 + DragonBones.OVERHANG);
        if (site == null) return false;
        DragonBones bones = DragonfallSource.bones(l, site);
        if (!bones.in(x0 >> 4, z0 >> 4)) return true;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int x = x0; x < x0 + 16; x++)
            for (int z = z0; z < z0 + 16; z++)
                for (int y = DragonBones.BOTTOM; y <= DragonBones.TOP; y++) {
                    byte what = bones.at(x, y, z);
                    if (what != DragonBones.NONE) level.setBlock(m.set(x, y, z), block(what), Block.UPDATE_CLIENTS);
                }
        urns(level, bones, x0, z0);
        plumes(level, bones, noise(l.seed()).plumes(), x0, z0, r);
        return true;
    }

    /**
     * What settled last, after every other feature: were there End Stone here any sooner, the surface's coral and chorus would take root
     * on it.
     */
    public static final class Dust extends Feature<NoneFeatureConfiguration> {
        public Dust() {
            super(NoneFeatureConfiguration.CODEC);
        }

        @Override
        public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
            ClusterLattice l = EndLattice.activeOrNull();
            int x0 = ctx.origin().getX() & ~15, z0 = ctx.origin().getZ() & ~15;
            Dragonfall.Site site = l == null ? null : DragonfallSource.at(l, x0 + 8, z0 + 8, 12);
            if (site == null) return false;
            ground(ctx.level(), DragonfallSource.falls(l), site, noise(l.seed()), x0, z0, ctx.random());
            if (!DragonfallSource.bones(l, site).in(x0 >> 4, z0 >> 4)) splinter(ctx.level(), DragonfallSource.falls(l), site, x0, z0, ctx.random());
            return true;
        }
    }

    /** Dust in patches, rubble where the blow broke the rock (and the stone that came down), a loose scrap of bone here and there, and a lump of what came down with it. */
    private static void ground(WorldGenLevel level, Dragonfall falls, Dragonfall.Site site, Noise noise, int x0, int z0, RandomSource r) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        BlockState stone = Blocks.END_STONE.defaultBlockState();
        for (int x = x0; x < x0 + 16; x++)
            for (int z = z0; z < z0 + 16; z++) {
                int top = top(falls, site, x, z);
                if (top == Integer.MIN_VALUE || !level.getBlockState(m.set(x, top, z)).is(ModGround.VOID_SLATE.get()) || !level.getBlockState(m.setY(top + 1)).isAir()) continue;
                if (r.nextDouble() < BoneShoalsConfig.scrapChance())
                    level.setBlock(m, Blocks.BONE_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, r.nextBoolean() ? Direction.Axis.X : Direction.Axis.Z), Block.UPDATE_CLIENTS);
                else {
                    boolean dust = noise.dust.mossed(x, z, 0), broken = noise.broken.mossed(x, z, 0);
                    if (!dust && !broken) continue;
                    level.setBlock(m.setY(top), !broken ? stone : (dust ? ModEndStone.END_COBBLESTONE : ModGround.COBBLED_VOID_SLATE).get().defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        if (r.nextDouble() >= BoneShoalsConfig.boulderChance()) return;
        double rad = BoneShoalsConfig.boulderMin() + r.nextDouble() * (BoneShoalsConfig.boulderMax() - BoneShoalsConfig.boulderMin()), flat = 0.65 + r.nextDouble() * 0.3;
        int cx = x0 + 3 + r.nextInt(10), cz = z0 + 3 + r.nextInt(10), cy = top(falls, site, cx, cz);
        if (cy == Integer.MIN_VALUE) return;
        for (int dx = -3; dx <= 3; dx++)
            for (int dy = -2; dy <= 3; dy++)
                for (int dz = -3; dz <= 3; dz++)
                    if (dx * dx + dz * dz + dy * dy / (flat * flat) <= rad * rad + r.nextDouble() * 0.8 && level.getBlockState(m.set(cx + dx, cy + 1 + dy, cz + dz)).isAir())
                        level.setBlock(m, stone, Block.UPDATE_CLIENTS);
    }

    /**
     * Out where the skeleton doesn't reach, now and then the end of a rib that flew off when the dragon struck: it stands on its broken
     * end in the slate and curves away from the body, thick below and a point above. Never past its own chunk.
     */
    private static void splinter(WorldGenLevel level, Dragonfall falls, Dragonfall.Site site, int x0, int z0, RandomSource r) {
        if (r.nextDouble() >= BoneShoalsConfig.splinterChance()) return;
        int cx = 0, cz = 0, low = 0, high = 0;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        boolean stands = false;
        for (int t = 0; t < 6 && !stands; t++) {
            cx = x0 + 5 + r.nextInt(6);
            cz = z0 + 5 + r.nextInt(6);
            low = Integer.MAX_VALUE;
            high = Integer.MIN_VALUE;
            for (int dx = -1; dx <= 1; dx++)
                for (int dz = -1; dz <= 1; dz++) {
                    int top = top(falls, site, cx + dx, cz + dz);
                    // whole ground only: no crack, tear pool or Hoard Crystal under it
                    if (top != Integer.MIN_VALUE && !footing(level.getBlockState(m.set(cx + dx, top, cz + dz)))) top = Integer.MIN_VALUE;
                    low = Math.min(low, top);
                    high = Math.max(high, top);
                }
            stands = low != Integer.MIN_VALUE && high - low <= 2;
        }
        if (!stands) return;
        int tall = BoneShoalsConfig.splinterMin() + r.nextInt(Math.max(1, BoneShoalsConfig.splinterMax() - BoneShoalsConfig.splinterMin() + 1));
        double away = Math.atan2(cz + 0.5 - site.z(), cx + 0.5 - site.x()) + (r.nextDouble() - 0.5) * 1.6, lean = Math.min(4, tall * (0.25 + 0.2 * r.nextDouble()));
        BlockState bone = Blocks.BONE_BLOCK.defaultBlockState();
        Direction.Axis flat = Math.abs(Math.cos(away)) > Math.abs(Math.sin(away)) ? Direction.Axis.X : Direction.Axis.Z;
        int px = cx, pz = cz;
        for (int k = low - high - 1; k < tall; k++) {
            double t = Math.max(0, k / (double) tall), off = lean * t * t, thick = 1.5 - 1.05 * t;
            double ax = cx + 0.5 + Math.cos(away) * off, az = cz + 0.5 + Math.sin(away) * off;
            int nx = (int) Math.floor(ax), nz = (int) Math.floor(az);
            for (int x = (int) Math.floor(ax - 2); x <= ax + 2; x++)
                for (int z = (int) Math.floor(az - 2); z <= az + 2; z++) {
                    // where its middle steps aside, over the block below first, so it holds together to its tip
                    boolean core = z == nz && (x == nx || x == px) || x == px && z == pz;
                    if (!core && Math.hypot(x + 0.5 - ax, z + 0.5 - az) > thick - 0.35 || x < x0 || x > x0 + 15 || z < z0 || z > z0 + 15) continue;
                    BlockState there = level.getBlockState(m.set(x, high + 1 + k, z));
                    if (k >= 0 && !there.isAir()) continue;
                    level.setBlock(m, bone.setValue(RotatedPillarBlock.AXIS, t > 0.75 ? flat : Direction.Axis.Y), Block.UPDATE_CLIENTS);
                }
            px = nx;
            pz = nz;
        }
    }

    private static boolean footing(BlockState s) {
        return s.is(ModGround.VOID_SLATE.get()) || s.is(ModGround.COBBLED_VOID_SLATE.get()) || s.is(ModEndStone.END_COBBLESTONE.get()) || s.is(Blocks.END_STONE) || s.is(Blocks.BONE_BLOCK);
    }

    /** The topmost block of the ground in column (x, z), or {@link Integer#MIN_VALUE}. */
    private static int top(Dragonfall falls, Dragonfall.Site site, int x, int z) {
        if (site.outside(x + 0.5, z + 0.5) > 0) return Integer.MIN_VALUE;
        Dragonfall.Column c = DragonfallSource.column(falls, site, x, z);
        return c.rock() ? (int) Math.ceil(c.hi) - 1 : Integer.MIN_VALUE;
    }

    /** How many urns stand in the brain case: what a dragonfall's old chest held, a stack to an urn. */
    public static final int URNS = 6;

    /**
     * The urns in the brain case. The First kept urns for their own who faded; the ones who had served this dragon came down after it
     * and did the same for what was left of it, where its thoughts had been. The middle one holds its marrow.
     */
    private static void urns(WorldGenLevel level, DragonBones bones, int x0, int z0) {
        boolean first = true;
        for (int[] at : bones.urns(URNS)) {
            ResourceKey<LootTable> loot = first ? MARROW_URN : URN;
            first = false;
            if (at[0] >> 4 != x0 >> 4 || at[2] >> 4 != z0 >> 4) continue;
            BlockPos p = new BlockPos(at[0], at[1], at[2]);
            if (!level.getBlockState(p).isAir()) continue;
            long h = net.minecraft.util.Mth.getSeed(p) ^ level.getSeed();
            level.setBlock(p, ModEndStone.FIRST_URN.get().defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING,
                    Direction.from2DDataValue((int) (h >>> 7 & 3))), Block.UPDATE_CLIENTS);
            if (level.getBlockEntity(p) instanceof net.minecraft.world.level.block.entity.DecoratedPotBlockEntity urn) urn.setLootTable(loot, h);
        }
    }

    /** Bone Plumes on the bones' open faces, in colonies: tops and sides, never underneath. */
    private static void plumes(WorldGenLevel level, DragonBones bones, MossPatches where, int x0, int z0, RandomSource r) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        BlockState plume = ModBoneShoals.BONE_PLUME.get().defaultBlockState();
        for (int x = x0; x < x0 + 16; x++)
            for (int z = z0; z < z0 + 16; z++)
                for (int y = DragonBones.BOTTOM; y < DragonBones.TOP; y++) {
                    if (bones.at(x, y, z) == DragonBones.NONE || !where.mossed(x + y, z - y, 0)) continue;
                    for (Direction d : Direction.values()) {
                        if (d == Direction.DOWN || r.nextDouble() >= BoneShoalsConfig.plumeChance()) continue;
                        m.set(x, y, z).move(d);
                        if (m.getX() >> 4 != x0 >> 4 || m.getZ() >> 4 != z0 >> 4 || !level.getBlockState(m).isAir()) continue;
                        level.setBlock(m, plume.setValue(BonePlumeBlock.FACING, d), Block.UPDATE_CLIENTS);
                    }
                }
    }
}
