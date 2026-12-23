package io.github.rowena151.endoverhaul.shelf;

import io.github.rowena151.endoverhaul.config.CathedralConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModShelf;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * The Crystal Cathedral (Dec 21), the Crystal Shelf's landmark: zero or one per patch ({@link CathedralSites}). On the
 * patch's thickest island: the Undercroft, a Void Slate room with crystal-veined walls, a crystal ceiling, budding
 * inner walls under its own grown Drift Crystal (a guaranteed bud farm start) and an urn holding the prize; over it the
 * central abyss-cyan spire crowned with a grown Drift Crystal; splayed spires round it (none before the door); and a
 * spiral of steps up to the crown, crystal below and Suspended End Stone inside the crown's field. The crystals never
 * read the dragons' life. Built by the chunk holding the middle, which sits 6-9 blocks into it, so every write stays in
 * the chunks next door (reach 10).
 */
public class CrystalCathedralFeature extends Feature<NoneFeatureConfiguration> {
    public static final ResourceKey<LootTable> URN_LOOT = ResourceKey.create(Registries.LOOT_TABLE, io.github.rowena151.endoverhaul.EndOverhaul.id("pots/crystal_cathedral"));
    /** Farthest the Cathedral writes from its middle, sideways. */
    public static final int REACH = 10;

    public CrystalCathedralFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        long seed = level.getSeed();
        ClusterLattice l = EndLattice.forSeed(seed);
        int cx = ctx.origin().getX() >> 4, cz = ctx.origin().getZ() >> 4;
        var site = CathedralSites.inChunk(l, cx, cz);
        if (site.isEmpty()) return false;
        int x = site.get()[0], z = site.get()[1];
        int top = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, Heightmap.Types.WORLD_SURFACE, x, z) - 1;
        if (top <= level.getMinBuildHeight() + 8 || top + 48 >= level.getMaxBuildHeight()) return false;
        BlockState ground = level.getBlockState(new BlockPos(x, top, z));
        if (!ground.is(Blocks.END_STONE) && !ground.is(ModShelf.SHELF_CRYSTAL.get())) return false;
        // nor into anything that already has its place there
        var built = io.github.rowena151.endoverhaul.patchbiome.PatchLand.built(level, cx, cz);
        var room = new net.minecraft.world.level.levelgen.structure.BoundingBox(x - REACH, top - 6, z - REACH, x + REACH, top + 48, z + REACH);
        if (built == null || built.stream().anyMatch(room::intersects)) return false;
        build(level, RandomSource.create(seed ^ BlockPos.asLong(x, top, z)), new BlockPos(x, top, z));
        return true;
    }

    /** Builds the Cathedral with its Undercroft's floor level with {@code at} (the island's top block). Public for tests. */
    public static void build(WorldGenLevel level, RandomSource r, BlockPos at) {
        int x = at.getX(), top = at.getY(), z = at.getZ();
        BlockState crystal = ModShelf.SHELF_CRYSTAL.get().defaultBlockState();
        // the door faces the way the ground falls away soonest (the open side)
        Direction door = Direction.NORTH;
        int lowest = Integer.MAX_VALUE;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int g = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, Heightmap.Types.WORLD_SURFACE, x + d.getStepX() * 9, z + d.getStepZ() * 9);
            if (g < lowest) {
                lowest = g;
                door = d;
            }
        }
        undercroft(level, r, x, top, z, door, crystal);
        // the central spire on the Undercroft's roof, leaning a little
        int h = CathedralConfig.spireMin() + r.nextInt(CathedralConfig.spireMax() - CathedralConfig.spireMin() + 1);
        double lean = 0.06 * r.nextDouble(), la = r.nextDouble() * Math.PI * 2;
        int base = top + 5;
        BlockPos tip = spire(level, x + 0.5, base, z + 0.5, h, 2.4, Math.cos(la) * lean, Math.sin(la) * lean, crystal);
        level.setBlock(tip.above(), ModShelf.DRIFT_CRYSTAL.get().defaultBlockState().setValue(DriftCrystalBlock.NATURAL, true), Block.UPDATE_CLIENTS);
        BlockPos crown = tip.above();
        // splayed spires round it, none before the door
        int n = CathedralConfig.splayMin() + r.nextInt(CathedralConfig.splayMax() - CathedralConfig.splayMin() + 1);
        double doorAngle = Math.atan2(door.getStepZ(), door.getStepX()), start = r.nextDouble() * Math.PI * 2;
        for (int i = 0; i < n; i++) {
            double a = start + i * Math.PI * 2 / Math.max(1, n);
            if (Math.abs(Mth.wrapDegrees(Math.toDegrees(a - doorAngle))) < 40) continue;
            int sh = 9 + r.nextInt(6);
            double fx = x + 0.5 + Math.cos(a) * 4, fz = z + 0.5 + Math.sin(a) * 4;
            int fy = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, Heightmap.Types.WORLD_SURFACE, Mth.floor(fx), Mth.floor(fz));
            if (fy < top - 3) continue; // off the island's edge
            spire(level, fx, Math.min(fy, top + 1), fz, sh, 1.3, Math.cos(a) * 0.32, Math.sin(a) * 0.32, crystal);
        }
        // the spiral of steps up toward the crown, starting beside the door
        int steps = CathedralConfig.stairSteps();
        double field = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.shelfRadius() - 1;
        BlockState stone = ModShelf.SUSPENDED_END_STONE.get().defaultBlockState();
        for (int s = 0; s < steps; s++) {
            double a = doorAngle + 0.9 + s * 0.75;
            int sy = top + 2 + (int) Math.round(s * 2.1);
            for (int k = 0; k < 3; k++) {
                double ak = a + (k - 1) * 0.11;
                int px = Mth.floor(x + 0.5 + Math.cos(ak) * 7.5), pz = Mth.floor(z + 0.5 + Math.sin(ak) * 7.5);
                BlockPos p = new BlockPos(px, sy, pz);
                if (!level.getBlockState(p).isAir()) continue;
                level.setBlock(p, p.distSqr(crown) <= field * field ? stone : crystal, Block.UPDATE_CLIENTS);
            }
        }
        java.util.List<BlockPos> all = new java.util.ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(x - REACH, top - 6, z - REACH, x + REACH, crown.getY(), z + REACH))
            if (level.getBlockState(p).is(ModShelf.SHELF_CRYSTAL.get())) all.add(p.immutable());
        CrystalShelfFeature.fit(level, all);
    }

    /**
     * A tapered crystal spire from (x, y, z), {@code h} high, its half width easing from {@code r0} to under half a
     * block, leaning {@code lx}, {@code lz} per block up; joined face to face where the lean steps over. Returns the top block.
     */
    static BlockPos spire(WorldGenLevel level, double x, int y, double z, int h, double r0, double lx, double lz, BlockState crystal) {
        int lastX = Integer.MIN_VALUE, lastZ = 0;
        BlockPos topBlock = new BlockPos(Mth.floor(x), y, Mth.floor(z));
        for (int k = 0; k < h; k++) {
            double cx = x + lx * k, cz = z + lz * k, w = 0.45 + (r0 - 0.45) * Math.pow(1 - k / (double) h, 1.3);
            int px = Mth.floor(cx), pz = Mth.floor(cz);
            if (lastX != Integer.MIN_VALUE && (px != lastX || pz != lastZ)) {
                put(level, new BlockPos(px, y + k - 1, pz), crystal);
                put(level, new BlockPos(px, y + k - 1, lastZ), crystal);
            }
            lastX = px;
            lastZ = pz;
            int reach = (int) Math.ceil(w) + 1;
            for (int dx = -reach; dx <= reach; dx++)
                for (int dz = -reach; dz <= reach; dz++) {
                    double ox = px + dx + 0.5 - cx, oz = pz + dz + 0.5 - cz;
                    if ((dx != 0 || dz != 0) && ox * ox + oz * oz > w * w) continue;
                    put(level, new BlockPos(px + dx, y + k, pz + dz), crystal);
                }
            topBlock = new BlockPos(px, y + k, pz);
        }
        return topBlock;
    }

    private static void put(WorldGenLevel level, BlockPos p, BlockState s) {
        BlockState was = level.getBlockState(p);
        if (was.isAir() || was.is(Blocks.END_STONE) || was.is(ModShelf.SHELF_CRYSTAL.get())) level.setBlock(p, s, Block.UPDATE_CLIENTS);
    }

    /**
     * The Undercroft: a 7x7 room standing on the island (floor a block down), Void Slate walls veined with crystal, a
     * crystal ceiling with a grown Drift Crystal hanging from it (its field grows the buds) and two lamps, budding inner
     * walls, a door on the open side and the urn in the far corner.
     */
    private static void undercroft(WorldGenLevel level, RandomSource r, int x, int top, int z, Direction door, BlockState crystal) {
        BlockState slate = ModGround.VOID_SLATE.get().defaultBlockState(), polished = ModGround.POLISHED_VOID_SLATE.get().defaultBlockState();
        for (int dx = -3; dx <= 3; dx++)
            for (int dz = -3; dz <= 3; dz++) {
                boolean wall = Math.abs(dx) == 3 || Math.abs(dz) == 3;
                // footing down to the island so the room never hangs over a dip
                for (int y = top - 1; y > top - 6; y--) {
                    BlockPos p = new BlockPos(x + dx, y, z + dz);
                    if (!level.getBlockState(p).isAir() && y < top - 1) break;
                    level.setBlock(p, y == top - 1 && !wall ? polished : slate, Block.UPDATE_CLIENTS);
                }
                for (int y = top; y <= top + 3; y++)
                    level.setBlock(new BlockPos(x + dx, y, z + dz), wall ? (r.nextFloat() < 0.2F ? crystal : slate) : Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                level.setBlock(new BlockPos(x + dx, top + 4, z + dz), crystal, Block.UPDATE_CLIENTS);
            }
        // the door, and a step out to the ground before it
        for (int y = top; y <= top + 1; y++) level.setBlock(new BlockPos(x + door.getStepX() * 3, y, z + door.getStepZ() * 3), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        // light: a grown crystal hangs from the ceiling's middle (its field grows the buds) and two lamps in its corners
        level.setBlock(new BlockPos(x, top + 3, z), ModShelf.DRIFT_CRYSTAL.get().defaultBlockState().setValue(DriftCrystalBlock.NATURAL, true)
                .setValue(DriftCrystalBlock.FACING, Direction.DOWN), Block.UPDATE_CLIENTS);
        level.setBlock(new BlockPos(x - 2, top + 4, z - 2), ModTearPond.PALE_FROGLIGHT.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(new BlockPos(x + 2, top + 4, z + 2), ModTearPond.PALE_FROGLIGHT.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        // buds on the inner wall faces
        double bud = CathedralConfig.undercroftBudChance();
        for (int dx = -2; dx <= 2; dx++)
            for (int dz = -2; dz <= 2; dz++)
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    int wx = dx + d.getStepX(), wz = dz + d.getStepZ();
                    if (Math.abs(wx) != 3 && Math.abs(wz) != 3) continue;
                    for (int y = top; y <= top + 2; y++) {
                        BlockPos p = new BlockPos(x + dx, y, z + dz);
                        if (r.nextDouble() >= bud || !level.getBlockState(p).isAir()) continue;
                        if (!level.getBlockState(p.relative(d)).isFaceSturdy(level, p.relative(d), d.getOpposite())) continue;
                        level.setBlock(p, ModShelf.SMALL_SHELF_CRYSTAL_BUD.get().defaultBlockState().setValue(AmethystClusterBlock.FACING, d.getOpposite()), Block.UPDATE_CLIENTS);
                    }
                }
        // the urn in the corner farthest from the door
        BlockPos urn = new BlockPos(x - door.getStepX() * 2 + (door.getStepZ() != 0 ? 2 : 0), top, z - door.getStepZ() * 2 + (door.getStepX() != 0 ? 2 : 0));
        level.setBlock(urn, io.github.rowena151.endoverhaul.registry.ModEndStone.FIRST_URN.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        net.minecraft.world.RandomizableContainer.setBlockEntityLootTable(level, r, urn, URN_LOOT);
    }
}
