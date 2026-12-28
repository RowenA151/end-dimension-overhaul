package io.github.rowena151.endoverhaul.under;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.VoidTendrilBlock;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.HangingWatersConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.life.LifeRules;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.hoard.HoardCrystalBlock;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import io.github.rowena151.endoverhaul.registry.ModWorldgen;
import io.github.rowena151.endoverhaul.terrain.HangingWaters;
import io.github.rowena151.endoverhaul.terrain.MossPatches;
import io.github.rowena151.endoverhaul.worldgen.EndBiomes;
import io.github.rowena151.endoverhaul.worldgen.HangingWatersSource;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.DecoratedPotBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * Dresses the Hanging Waters, one chunk at a time: their falls, moss and froglights on the rock they cover (the only light in
 * there), Void Tendrils on every side, Hoard Crystal under the reefs, the air bells' insides, and the drowned cairns of the First.
 * Writes only its own chunk, and asks a neighbour only for the standing water of its shape. Thread safe.
 */
public final class HangingWatersDressing {
    private HangingWatersDressing() {}

    static final ResourceKey<LootTable> CAIRN_URN = ResourceKey.create(Registries.LOOT_TABLE, EndOverhaul.id("pots/drowned_cairn"));
    static final ResourceKey<LootTable> BELL_URN = ResourceKey.create(Registries.LOOT_TABLE, EndOverhaul.id("pots/air_bell"));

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
            if (c.bell != null) bell(level, l, noise, moss, c, x, z, r);
        }
        return any | cairns(level, waters, x0, z0) | urns(level, waters, x0, z0) | lamps(level, l, x0, z0, r);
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
                else if (reef && below && !above && r.nextDouble() < HangingWatersConfig.reefHoardChance()) level.setBlock(m, HoardCrystalBlock.natural(level.getSeed(), m), Block.UPDATE_CLIENTS);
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

    // ---- the air bells ----

    /** The rock round a bell's air in one column: lights and Hoard Crystal overhead, moss on its walls and ledge and on the crown outside. */
    private static void bell(WorldGenLevel level, ClusterLattice l, Noise noise, BlockState moss, HangingWaters.Column c, int x, int z, RandomSource r) {
        HangingWaters.Bell b = c.bell;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int y = b.air() - 1; y <= b.crown(); y++) {
            if (!level.getBlockState(m.set(x, y, z)).is(ModGround.VOID_SLATE.get())) continue;
            boolean over = c.air(y - 1), wall = c.air(y + 1), out = y == b.crown() || level.getBlockState(m.set(x, y + 1, z)).isAir();
            for (Direction d : Direction.Plane.HORIZONTAL) if (!wall) wall = HangingWatersSource.column(l, x + d.getStepX(), z + d.getStepZ()).air(y);
            if (!over && !wall && !out && y != b.air() - 1) continue;
            BlockState st = null;
            if (over && (x == b.x() && z == b.z() || r.nextDouble() < HangingWatersConfig.bellGlowChance())) st = ModTearPond.TEAL_FROGLIGHT.get().defaultBlockState();
            else if (over && r.nextDouble() < HangingWatersConfig.reefHoardChance() * 2) st = HoardCrystalBlock.natural(level.getSeed(), x, y, z);
            else if (noise.reefMoss().mossed(x + y, z - y, 0)) st = moss;
            // the lamp over the door, for whoever swims by
            if (y == b.air() - 1 && c.bellD > b.r() - 2.5 && Math.abs(Math.IEEEremainder(Math.atan2(z - b.z(), x - b.x()) - b.door(), Math.PI * 2)) < 0.1)
                st = ModTearPond.TEAL_FROGLIGHT.get().defaultBlockState();
            if (st != null) level.setBlock(m.set(x, y, z), st, Block.UPDATE_CLIENTS);
        }
    }

    /** Some bells have had a visitor: an urn of the First on the ledge, across from the door. */
    private static boolean urns(WorldGenLevel level, HangingWaters waters, int x0, int z0) {
        int q = waters.settings().bellCell();
        boolean any = false;
        // a bell never leaves its own cell
        for (int i = Math.floorDiv(x0, q); i <= Math.floorDiv(x0 + 15, q); i++)
            for (int j = Math.floorDiv(z0, q); j <= Math.floorDiv(z0 + 15, q); j++) {
                HangingWaters.Bell b = waters.bell(i, j);
                if (b == null || (b.seed() >>> 20 & 0xFFFF) / 65536.0 >= HangingWatersConfig.bellUrnChance()) continue;
                HangingWaters.Column c = new HangingWaters.Column();
                for (double d = b.r() - 1; d > 1; d -= 0.5) {
                    int x = (int) Math.round(b.x() - Math.cos(b.door()) * d), z = (int) Math.round(b.z() - Math.sin(b.door()) * d);
                    waters.column(x, z, c);
                    if (c.airTop - c.airBottom < 2 || !waters.rock(c, x, b.air() - 1, z)) continue;
                    if (x < x0 || x > x0 + 15 || z < z0 || z > z0 + 15) break;
                    BlockPos on = new BlockPos(x, b.air(), z);
                    level.getChunk(on).removeBlockEntity(on); // a ProtoChunk keeps stale block entities
                    level.setBlock(on, ModEndStone.FIRST_URN.get().defaultBlockState(), Block.UPDATE_CLIENTS);
                    if (level.getBlockEntity(on) instanceof DecoratedPotBlockEntity pot) pot.setLootTable(BELL_URN, mix(b.seed()));
                    any = true;
                    break;
                }
            }
        return any;
    }

    /** Now and then a few froglights adrift on deep water, away from bells and cairns: their light falls down through it ({@code client/WaterShafts}). */
    private static boolean lamps(WorldGenLevel level, ClusterLattice l, int x0, int z0, RandomSource r) {
        if (r.nextDouble() >= HangingWatersConfig.driftLampChance()) return false;
        int x = x0 + 2 + r.nextInt(12), z = z0 + 2 + r.nextInt(12), n = 1 + r.nextInt(3);
        boolean any = false;
        for (int k = 0; k < n; k++) {
            HangingWaters.Column c = HangingWatersSource.column(l, x, z);
            BlockPos at = new BlockPos(x, c.top - 1, z);
            if (c.depth < 8 || c.bell != null || c.cairn != null || !level.getBlockState(at).is(Blocks.WATER) || !level.getBlockState(at.below()).is(Blocks.WATER)
                    || !level.getBlockState(at.above()).isAir()) break;
            level.setBlock(at, ModTearPond.TEAL_FROGLIGHT.get().defaultBlockState(), Block.UPDATE_CLIENTS);
            any = true;
            if (r.nextBoolean()) x += r.nextBoolean() ? 1 : -1;
            else z += r.nextBoolean() ? 1 : -1;
        }
        return any;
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

    /** How many urns stand in this cairn: five or six, what a chest there would hold at a stack to an urn. */
    public static int urns(HangingWaters.Cairn b) {
        return 5 + (int) (b.seed() >>> 21 & 1);
    }

    /** Where a cairn's urns stand, from its middle: a pair in the well's mouth, set down together, and one at the foot of each stone somebody kept, never the gate's or the fallen one's. */
    public static List<int[]> urnsOf(HangingWaters.Cairn b) {
        List<int[]> out = new ArrayList<>();
        out.add(new int[] {0, 0});
        int side = (int) (b.seed() >>> 24 & 3), gate = gate(b), fallen = fallen(b);
        out.add(new int[][] {{1, 1}, {1, -1}, {-1, 1}, {-1, -1}}[side]);
        for (int i = 0, from = (int) (b.seed() >>> 27 & 7); i < STONES && out.size() < urns(b); i++) {
            int k = (from + i * 3) % STONES;
            if (k == gate || k == (gate + 1) % STONES || k == fallen) continue;
            // a little to one side, as something is set down
            double a = (k + ((b.seed() >>> 30 + k & 1) == 0 ? 0.16 : -0.16)) * Math.PI * 2 / STONES;
            out.add(new int[] {(int) Math.round(Math.cos(a) * 3.7), (int) Math.round(Math.sin(a) * 3.7)});
        }
        return out;
    }

    private static int gate(HangingWaters.Cairn b) {
        return (int) Math.floorMod(b.seed() >>> 9, (long) STONES);
    }

    private static int fallen(HangingWaters.Cairn b) {
        return (gate(b) + 3 + (int) (b.seed() >>> 14 & 1)) % STONES;
    }

    /** How far out a cairn's standing stones are, and how many there were. */
    private static final double STONES_R = 5;
    private static final int STONES = 8;

    /**
     * This chunk's share of a cairn: the marker stones of a First well, gone down with their island. A worn round floor, the
     * well's low curb, a ring of tall stones with an urn before some of them, some broken and one fallen inward, and a gate of
     * two that still carry their lintel, where whoever stayed behind keeps a lantern burning.
     */
    private static boolean cairn(WorldGenLevel level, HangingWaters.Cairn b, int x0, int z0) {
        BlockState brick = ModGround.VOID_SLATE_BRICKS.get().defaultBlockState(), tile = ModGround.VOID_SLATE_TILES.get().defaultBlockState(),
                cobble = ModGround.COBBLED_VOID_SLATE.get().defaultBlockState(), polished = ModGround.POLISHED_VOID_SLATE.get().defaultBlockState(),
                slate = ModGround.VOID_SLATE.get().defaultBlockState(), lamp = ModTearPond.TEAL_FROGLIGHT.get().defaultBlockState(), water = Blocks.WATER.defaultBlockState();
        int floor = b.floor(), gate = gate(b), fallen = fallen(b);
        List<int[]> urns = urnsOf(b);
        double step = Math.PI * 2 / STONES;
        int lx = (int) Math.round(Math.cos((gate + 0.5) * step) * STONES_R), lz = (int) Math.round(Math.sin((gate + 0.5) * step) * STONES_R);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        boolean any = false;
        for (int dx = -7; dx <= 7; dx++)
            for (int dz = -7; dz <= 7; dz++) {
                int x = b.x() + dx, z = b.z() + dz;
                if (x < x0 || x > x0 + 15 || z < z0 || z > z0 + 15) continue;
                double d = Math.sqrt(dx * dx + dz * dz), turn = Math.atan2(dz, dx) / step;
                if (d > 6.2) continue;
                long h = mix(b.seed() ^ ((long) x << 32) ^ (z & 0xFFFFFFFFL));
                int k = Math.floorMod((int) Math.round(turn), STONES);
                // a stone is two or three blocks wide along the ring, one or two thick
                double off = Math.abs(turn - Math.round(turn)) * step * d;
                boolean stone = off < 1.1 && d > 4.4 && d < 5.7, over = d > 4.4 && d < 5.7 && net.minecraft.util.Mth.positiveModulo(turn - gate, (double) STONES) <= 1;
                boolean worn = d > 3 && (h & 7) < 3;
                if (d <= 4.4 || stone || !worn) level.setBlock(m.set(x, floor, z), d < 1.5 ? polished : worn ? cobble : d < 3.2 ? tile : brick, Block.UPDATE_CLIENTS);
                // clear of the tendrils that came first, up to the surface
                for (int y = floor + 1; y < floor + HangingWaters.CAIRN_UNDER; y++) if (!level.getBlockState(m.set(x, y, z)).isAir()) level.setBlock(m, water, Block.UPDATE_CLIENTS);
                any = true;
                boolean post = k == gate || k == (gate + 1) % STONES;
                int high = 0;
                if (stone && k != fallen) high = post ? 5 : 2 + (int) (mix(b.seed() + k) >>> 7 & 3) - (off > 0.6 ? 1 : 0);
                // the fallen one lies toward the well, its stump behind it
                else if (k == fallen && off < 1.1 && d > 2.8 && d < 5.7) high = 1;
                for (int y = 1; y <= high; y++) level.setBlock(m.set(x, floor + y, z), y == high && !post && (h >>> 9 & 1) == 0 ? cobble : y == 1 && post ? brick : slate, Block.UPDATE_CLIENTS);
                if (over) level.setBlock(m.set(x, floor + 6, z), polished, Block.UPDATE_CLIENTS);
                if (dx == lx && dz == lz) {
                    level.setBlock(m.set(x, floor + 6, z), polished, Block.UPDATE_CLIENTS);
                    level.setBlock(m.set(x, floor + 5, z), Blocks.SOUL_LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true)
                            .setValue(BlockStateProperties.WATERLOGGED, true), Block.UPDATE_CLIENTS);
                }
                // the well's curb, open toward the gate, with a light let into the floor at each corner
                if (Math.abs(dx) == 2 && Math.abs(dz) == 2) level.setBlock(m.set(x, floor, z), lamp, Block.UPDATE_CLIENTS);
                else if (Math.max(Math.abs(dx), Math.abs(dz)) == 2 && dx * lx + dz * lz < 6)
                    level.setBlock(m.set(x, floor + 1, z), ModGround.VOID_SLATE_BRICK_SLAB.get().defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, true), Block.UPDATE_CLIENTS);
                // the urns of those who stayed
                int ux = dx, uz = dz;
                if (urns.stream().anyMatch(u -> u[0] == ux && u[1] == uz)) {
                    BlockPos urn = new BlockPos(x, floor + 1, z);
                    level.getChunk(urn).removeBlockEntity(urn); // a ProtoChunk keeps stale block entities
                    level.setBlock(urn, ModEndStone.FIRST_URN.get().defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, true)
                            .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.from2DDataValue((int) (h >>> 13 & 3))), Block.UPDATE_CLIENTS);
                    if (level.getBlockEntity(urn) instanceof DecoratedPotBlockEntity pot) pot.setLootTable(CAIRN_URN, h);
                }
            }
        return any;
    }
}
