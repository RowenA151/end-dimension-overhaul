package io.github.rowena151.endoverhaul.under;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.VoidTendrilBlock;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.HangingWatersConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.life.LifeRules;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModHoard;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import io.github.rowena151.endoverhaul.registry.ModWorldgen;
import io.github.rowena151.endoverhaul.terrain.HangingWaters;
import io.github.rowena151.endoverhaul.terrain.MossPatches;
import io.github.rowena151.endoverhaul.worldgen.EndBiomes;
import io.github.rowena151.endoverhaul.worldgen.HangingWatersSource;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * Dresses the Hanging Waters, one chunk at a time: their falls, moss and froglights on the rock they cover (the only light in
 * there), Void Tendrils on every side, Hoard Crystal under the reefs, and the drowned cairns of the First.
 * Writes only its own chunk, and asks a neighbour only for the standing water of its shape. Thread safe.
 */
public final class HangingWatersDressing {
    private HangingWatersDressing() {}

    static final ResourceKey<LootTable> CAIRN_LOOT = ResourceKey.create(Registries.LOOT_TABLE, EndOverhaul.id("chests/drowned_cairn"));
    /** Cairns built so far, by their chest (smoke diagnostics; never read by world gen). */
    public static final ConcurrentLinkedDeque<BlockPos> CAIRNS = new ConcurrentLinkedDeque<>();

    private record Noise(MossPatches moss, MossPatches reefMoss, MossPatches tendrils) {}

    private static final ConcurrentHashMap<Long, Noise> NOISE = new ConcurrentHashMap<>();

    private static Noise noise(long seed) {
        if (NOISE.size() > 8) NOISE.clear();
        return NOISE.computeIfAbsent(seed, k -> new Noise(new MossPatches(k ^ 0x57111L, HangingWatersConfig.mossCover(), 8),
                new MossPatches(k ^ 0x57111L, Math.min(1, HangingWatersConfig.mossCover() * 2), 8), new MossPatches(k ^ 0x3E19L, HangingWatersConfig.tendrilStands(), 15)));
    }

    static boolean dress(WorldGenLevel level, ClusterLattice l, int x0, int z0, RandomSource r) {
        HangingWaters waters = HangingWatersSource.waters(l);
        if (!waters.settings().enabled()) return false;
        Noise noise = noise(l.seed());
        BlockState moss = LifeRules.deepLook(ModUnder.ABYSS_MOSS.get().defaultBlockState(), EndBiomes.potential(l, x0 + 8, z0 + 8)),
                falling = Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 8);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        boolean any = false;
        for (int i = 0; i < 256; i++) {
            int x = x0 + (i & 15), z = z0 + (i >> 4);
            HangingWaters.Column c = HangingWatersSource.column(l, x, z);
            if (!c.wet()) continue;
            any = true;
            if (c.falls() && water(level, m.set(x, c.fallTop, z)))
                for (int y = c.fallTop - 1; y >= c.fallBottom && level.getBlockState(m.set(x, y, z)).isAir(); y--) level.setBlock(m, falling, Block.UPDATE_CLIENTS);
            if (c.upperDepth > 0) rock(level, l, waters, noise, moss, c, x, z, c.upperBottom, c.upperTop, r);
            if (c.depth > 0) rock(level, l, waters, noise, moss, c, x, z, c.bottom, c.top, r);
        }
        return any | cairns(level, waters, x0, z0);
    }

    private static boolean water(WorldGenLevel level, BlockPos at) {
        return level.getFluidState(at).is(FluidTags.WATER);
    }

    /** Whether a standing body has water at {@code at}, the same whatever the next chunk has added so far (its falls, a cairn's bricks). */
    private static boolean beside(WorldGenLevel level, ClusterLattice l, HangingWaters waters, BlockPos at) {
        if (at.getY() < waters.settings().bottomMin()) return false;
        HangingWaters.Column c = HangingWatersSource.column(l, at.getX(), at.getZ());
        return c.body(at.getY()) && (c.cairn != null ? !waters.rock(c, at.getX(), at.getY(), at.getZ()) : water(level, at));
    }

    /** The rock of one column between a body's bottom and top: moss, light and crystal on its wet faces, plants on its tops. */
    private static void rock(WorldGenLevel level, ClusterLattice l, HangingWaters waters, Noise noise, BlockState moss, HangingWaters.Column c, int x, int z, int bottom, int top, RandomSource r) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos(), n = new BlockPos.MutableBlockPos();
        for (int y = bottom - 1; y <= top; y++) {
            BlockState st = level.getBlockState(m.set(x, y, z));
            if (!DeepLayerFeature.slate(st)) continue;
            boolean above = water(level, n.set(x, y + 1, z)), below = water(level, n.set(x, y - 1, z)), wet = above || below;
            for (Direction d : Direction.Plane.HORIZONTAL) if (!wet) wet = beside(level, l, waters, n.setWithOffset(m, d));
            if (!wet) continue;
            boolean reef = waters.rock(c, x, y, z);
            if (st.is(ModGround.VOID_SLATE.get())) {
                double roll = r.nextDouble();
                // cut through one noise that turns with height, so walls get patches too
                boolean mossy = (reef ? noise.reefMoss() : noise.moss()).mossed(x + y, z - y, 0);
                if (roll < HangingWatersConfig.froglightChance()) level.setBlock(m, ModTearPond.TEAL_FROGLIGHT.get().defaultBlockState(), Block.UPDATE_CLIENTS);
                else if (reef && below && !above && r.nextDouble() < HangingWatersConfig.reefHoardChance()) level.setBlock(m, ModHoard.HOARD_CRYSTAL.get().defaultBlockState(), Block.UPDATE_CLIENTS);
                else if (mossy) level.setBlock(m, moss, Block.UPDATE_CLIENTS);
            }
            if (above && level.getBlockState(n.set(x, y + 1, z)).is(Blocks.WATER)) plant(level, noise, x, y, z, top, r);
            if (below && noise.tendrils().mossed(x, z, 0) && r.nextDouble() < HangingWatersConfig.hangingChance())
                strand(level, x, y - 1, z, -1, bottom + 1, 2 + r.nextInt(Math.max(1, HangingWatersConfig.tendrilMax() - 1)), r);
        }
    }

    /** Void Tendrils on a rock top: tall ones in stands, short tufts between. */
    private static void plant(WorldGenLevel level, Noise noise, int x, int floor, int z, int top, RandomSource r) {
        boolean stand = noise.tendrils().mossed(x, z, 0);
        double roll = r.nextDouble();
        if (roll < (stand ? HangingWatersConfig.tendrilChance() : 0)) strand(level, x, floor + 1, z, 1, top - 2, 2 + r.nextInt(Math.max(1, HangingWatersConfig.tendrilMax() - 1)), r);
        else if (r.nextDouble() < HangingWatersConfig.tuftChance()) strand(level, x, floor + 1, z, 1, top - 2, 1 + r.nextInt(2), r);
    }

    /** A strand of up to {@code length} Void Tendrils in still water from (x, y, z) up or down ({@code step}), not past y {@code last}. */
    private static void strand(WorldGenLevel level, int x, int y, int z, int step, int last, int length, RandomSource r) {
        BlockState t = ModWorldgen.VOID_TENDRIL.get().defaultBlockState().setValue(VoidTendrilBlock.WATERLOGGED, true).setValue(VoidTendrilBlock.RISING, step > 0);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int k = 0; k < length && (last - y) * step >= 0 && level.getBlockState(m.set(x, y, z)).is(Blocks.WATER); k++, y += step)
            level.setBlock(m, t.setValue(VoidTendrilBlock.PODS, r.nextDouble() < EndOverhaulConfig.kelpPodChance()), Block.UPDATE_CLIENTS);
    }

    // ---- the drowned cairns ----

    private static long mix(long z) {
        z = (z ^ (z >>> 33)) * 0xFF51AFD7ED558CCDL;
        z = (z ^ (z >>> 33)) * 0xC4CEB9FE1A85EC53L;
        return z ^ (z >>> 33);
    }

    private static boolean cairns(WorldGenLevel level, HangingWaters waters, int x0, int z0) {
        int q = waters.settings().cairnCell();
        boolean any = false;
        for (int i = Math.floorDiv(x0 - 8, q); i <= Math.floorDiv(x0 + 23, q); i++)
            for (int j = Math.floorDiv(z0 - 8, q); j <= Math.floorDiv(z0 + 23, q); j++) {
                HangingWaters.Cairn b = waters.cairn(i, j);
                if (b != null && b.x() + 7 >= x0 && b.x() - 7 <= x0 + 15 && b.z() + 7 >= z0 && b.z() - 7 <= z0 + 15) any |= cairn(level, b, x0, z0);
            }
        return any;
    }

    /** This chunk's share of a cairn: a worn round floor, a broken ring of pillars, one still standing with its light, and the chest. */
    private static boolean cairn(WorldGenLevel level, HangingWaters.Cairn b, int x0, int z0) {
        BlockState brick = ModGround.VOID_SLATE_BRICKS.get().defaultBlockState(), tile = ModGround.VOID_SLATE_TILES.get().defaultBlockState(),
                cobble = ModGround.COBBLED_VOID_SLATE.get().defaultBlockState(), polished = ModGround.POLISHED_VOID_SLATE.get().defaultBlockState(),
                water = Blocks.WATER.defaultBlockState();
        int floor = b.floor(), tall = (int) Math.floorMod(b.seed() >>> 9, 8L);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        boolean any = false;
        for (int dx = -6; dx <= 6; dx++)
            for (int dz = -6; dz <= 6; dz++) {
                int x = b.x() + dx, z = b.z() + dz;
                if (x < x0 || x > x0 + 15 || z < z0 || z > z0 + 15) continue;
                double d = Math.sqrt(dx * dx + dz * dz);
                long h = mix(b.seed() ^ ((long) x << 32) ^ (z & 0xFFFFFFFFL));
                int pillar = -1;
                for (int k = 0; k < 8; k++) if (dx == (int) Math.round(Math.cos(k * Math.PI / 4) * 5) && dz == (int) Math.round(Math.sin(k * Math.PI / 4) * 5)) pillar = k;
                if (d > 4.4 && pillar < 0) continue;
                boolean worn = d > 2 && (h & 7) < 2;
                level.setBlock(m.set(x, floor, z), d < 1.5 ? polished : worn ? cobble : d < 3.2 ? tile : brick, Block.UPDATE_CLIENTS);
                // clear of the tendrils that came first, up to the surface
                for (int y = floor + 1; y < floor + HangingWaters.CAIRN_UNDER; y++) if (!level.getBlockState(m.set(x, y, z)).isAir()) level.setBlock(m, water, Block.UPDATE_CLIENTS);
                if (pillar >= 0) {
                    int high = pillar == tall ? 6 : 1 + (int) (h >>> 5 & 3);
                    for (int y = 1; y <= high; y++) level.setBlock(m.set(x, floor + y, z), y == high && pillar != tall ? cobble : brick, Block.UPDATE_CLIENTS);
                    if (pillar == tall) level.setBlock(m.set(x, floor + high, z), ModTearPond.TEAL_FROGLIGHT.get().defaultBlockState(), Block.UPDATE_CLIENTS);
                } else if (dx == 0 && dz == 0) {
                    BlockPos chest = new BlockPos(x, floor + 1, z);
                    level.getChunk(chest).removeBlockEntity(chest); // a ProtoChunk keeps stale block entities
                    level.setBlock(chest, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.WATERLOGGED, true)
                            .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.from2DDataValue((int) (b.seed() & 3))), Block.UPDATE_CLIENTS);
                    if (level.getBlockEntity(chest) instanceof net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity be) be.setLootTable(CAIRN_LOOT, h);
                    CAIRNS.addFirst(chest);
                    while (CAIRNS.size() > 32) CAIRNS.pollLast();
                }
                any = true;
            }
        return any;
    }
}
