package io.github.rowena151.endoverhaul.under;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.HushedConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.terrain.DeepLayer;
import io.github.rowena151.endoverhaul.terrain.Fang;
import io.github.rowena151.endoverhaul.worldgen.DeepLayerDensity;
import io.github.rowena151.endoverhaul.worldgen.HangingWatersSource;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.SculkShriekerBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * The sunk rings of the Hushed Shoals: where the First who went down with the oldest islands last stood together. A stepped
 * hollow in a shoal's top, tall fangs of Void Slate Brick leaning in over it, some of them broken off, and in the middle a
 * chest on a Sculk Catalyst. The sculk round one carries noise to it ({@link HushCharge}).
 *
 * <p>Where they stand is pure (the seed and the config), so a chunk builds its own share without asking its neighbours, and
 * the running game finds them the same way. Thread safe.
 */
public final class SunkRing {
    private SunkRing() {}

    static final ResourceKey<LootTable> LOOT = ResourceKey.create(Registries.LOOT_TABLE, EndOverhaul.id("chests/sunk_ring"));
    /** How far from its middle a ring's fangs stand, how far it changes the ground, how deep its floor lies under the shoal's top. */
    private static final double FANGS_AT = 6, WIDE = 6.6;
    public static final int REACH = 8;
    private static final int SUNK = 2;
    /** The most the ground may rise or fall from the ring's middle to its edge. */
    private static final double SLOPE = 3;

    /** One ring: its middle, its floor's y and its own seed. */
    public record Site(int x, int floor, int z, long seed) {
        /** Where a charge goes: the catalyst under the chest. */
        public BlockPos heart() {
            return new BlockPos(x, floor, z);
        }

        List<Fang> fangs() {
            List<Fang> all = new ArrayList<>();
            int n = 7;
            double turn = (seed & 1023) / 1024.0 * Math.PI * 2;
            for (int k = 0; k < n; k++) {
                long h = mix(seed + k * 31L);
                double a = turn + k * Math.PI * 2 / n + ((h & 255) / 255.0 - 0.5) * 0.35, whole = 8 + (h >>> 8 & 3);
                // at most every other one is broken off short
                boolean broken = (k & 1) == 1 && (h >>> 12 & 3) != 0;
                double tall = broken ? 2 + (h >>> 16 & 3) : whole, lean = 3.2 * (tall / whole) * (tall / whole);
                all.add(new Fang(x + 0.5 + Math.cos(a) * FANGS_AT, z + 0.5 + Math.sin(a) * FANGS_AT, (int) tall, 1.35, broken ? 1.1 : 0.72, -Math.cos(a) * lean, -Math.sin(a) * lean));
            }
            return all;
        }
    }

    private static final Site NONE = new Site(0, 0, 0, 0);
    private static final ConcurrentHashMap<ClusterLattice, ConcurrentHashMap<Long, Site>> SITES = new ConcurrentHashMap<>();

    /** Forgets what is cached ({@link io.github.rowena151.endoverhaul.worldgen.WorldGenCaches}). */
    public static void clearCaches() {
        SITES.clear();
    }

    private static long mix(long z) {
        z = (z ^ (z >>> 33)) * 0xFF51AFD7ED558CCDL;
        z = (z ^ (z >>> 33)) * 0xC4CEB9FE1A85EC53L;
        return z ^ (z >>> 33);
    }

    /** The ring on the shoal of the deep layer's grid cell (cx, cz), or null. */
    @Nullable
    public static Site at(ClusterLattice l, int cx, int cz) {
        if (HushedConfig.ringChance() <= 0 || HushedConfig.share() <= 0) return null;
        if (SITES.size() > 8) SITES.clear();
        var cells = SITES.computeIfAbsent(l, k -> new ConcurrentHashMap<>());
        if (cells.size() > 16384) cells.clear();
        long key = (long) cx << 32 ^ cz & 0xFFFFFFFFL;
        Site s = cells.get(key);
        if (s == null) cells.put(key, s = find(l, cx, cz)); // worked out outside the map's lock: the same answer whoever is first
        return s == NONE ? null : s;
    }

    private static Site find(ClusterLattice l, int cx, int cz) {
        DeepLayer layer = DeepLayerDensity.layer(l);
        DeepLayer.Slab shoal = layer.slab(cx, cz);
        if (shoal == null || shoal.hasSpout() || shoal.r() < HushedConfig.ringShoal()) return NONE;
        long h = mix(l.seed() ^ 0x51C4A1L ^ mix((long) cx << 32 ^ cz & 0xFFFFFFFFL));
        if ((h >>> 11) * 0x1.0p-53 >= HushedConfig.ringChance()) return NONE;
        // the middle of the shoal, or the first of a few spots round it that is level enough
        for (int t = 0; t < 9; t++) {
            double a = t * Math.PI / 4, d = t == 0 ? 0 : shoal.r() * 0.35;
            Site s = level(l, layer, (int) Math.floor(shoal.x() + Math.cos(a) * d), (int) Math.floor(shoal.z() + Math.sin(a) * d), h);
            if (s != null) return s;
        }
        return NONE;
    }

    /** A ring round (x, z) if the shoal there is level, thick and dry, and the sculk has it. */
    @Nullable
    private static Site level(ClusterLattice l, DeepLayer layer, int x, int z, long seed) {
        if (!HushedShoals.in(l, x, z)) return null;
        DeepLayer.Column c = new DeepLayer.Column();
        layer.column(x, z, c);
        double top = c.top();
        if (Double.isNaN(top)) return null;
        int floor = (int) Math.ceil(top) - 1 - SUNK;
        for (int ring = 0; ring <= 2; ring++)
            for (int k = 0; k < (ring == 0 ? 1 : 8); k++) {
                double a = k * Math.PI / 4, d = ring * REACH / 2.0;
                int px = (int) Math.floor(x + Math.cos(a) * d), pz = (int) Math.floor(z + Math.sin(a) * d);
                layer.column(px, pz, c);
                boolean ground = false;
                for (int i = 0; i < c.n; i++) ground |= Math.abs(c.hi[i] - top) <= SLOPE && c.lo[i] < floor - 1;
                if (!ground || HangingWatersSource.wet(l, px, pz)) return null;
            }
        return new Site(x, floor, z, seed);
    }

    /** The rings that touch the box of blocks (x0, z0) to (x1, z1). */
    static List<Site> in(ClusterLattice l, int x0, int z0, int x1, int z1) {
        int cell = DeepLayerDensity.layer(l).settings().cell();
        // a ring lies within a third of its shoal's radius from the middle, and the middle in its own cell
        int far = REACH + cell / 2;
        List<Site> out = List.of();
        for (int cx = Math.floorDiv(x0 - far, cell); cx <= Math.floorDiv(x1 + far, cell); cx++)
            for (int cz = Math.floorDiv(z0 - far, cell); cz <= Math.floorDiv(z1 + far, cell); cz++) {
                Site s = at(l, cx, cz);
                if (s == null || s.x + REACH < x0 || s.x - REACH > x1 || s.z + REACH < z0 || s.z - REACH > z1) continue;
                if (out.isEmpty()) out = new ArrayList<>();
                out.add(s);
            }
        return out;
    }

    /** The ring nearest (x, z) within {@code reach} blocks, or null. */
    @Nullable
    public static Site nearest(ClusterLattice l, int x, int z, int reach) {
        Site best = null;
        double least = (double) reach * reach;
        for (Site s : in(l, x - reach, z - reach, x + reach, z + reach)) {
            double d = (double) (s.x - x) * (s.x - x) + (double) (s.z - z) * (s.z - z);
            if (d > least) continue;
            least = d;
            best = s;
        }
        return best;
    }

    /** This chunk's share of every ring that reaches into it. */
    static boolean build(WorldGenLevel level, List<Site> sites, int x0, int z0) {
        for (Site s : sites) {
            List<Fang> fangs = s.fangs();
            for (int x = Math.max(x0, s.x - REACH); x <= Math.min(x0 + 15, s.x + REACH); x++)
                for (int z = Math.max(z0, s.z - REACH); z <= Math.min(z0 + 15, s.z + REACH); z++) column(level, s, fangs, x, z);
        }
        return !sites.isEmpty();
    }

    private static void column(WorldGenLevel level, Site s, List<Fang> fangs, int x, int z) {
        BlockState brick = ModGround.VOID_SLATE_BRICKS.get().defaultBlockState(), cobble = ModGround.COBBLED_VOID_SLATE.get().defaultBlockState(),
                tile = ModGround.VOID_SLATE_TILES.get().defaultBlockState(), sculk = Blocks.SCULK.defaultBlockState(), air = Blocks.AIR.defaultBlockState();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int dx = x - s.x, dz = z - s.z;
        double d = Math.sqrt(dx * dx + dz * dz);
        long h = mix(s.seed ^ (long) x << 32 ^ z & 0xFFFFFFFFL);
        if (d < WIDE) {
            // two worn steps down to the floor; sculk has crept over most of them
            int want = s.floor + (d < 3.4 ? 0 : d < 5 ? 1 : SUNK);
            for (int y = s.floor + SUNK + (int) SLOPE + 3; y > want; y--) if (!level.getBlockState(m.set(x, y, z)).isAir()) level.setBlock(m, air, Block.UPDATE_CLIENTS);
            int roll = (int) (h & 15);
            BlockState top = d < 1.6 ? tile : d < 3.4 ? roll < 4 ? sculk : roll < 7 ? cobble : tile : roll < 8 ? sculk : roll < 11 ? cobble : brick;
            level.setBlock(m.set(x, want, z), top, Block.UPDATE_CLIENTS);
            for (int y = want - 1; y > want - 6 && !DeepLayerFeature.slate(level.getBlockState(m.set(x, y, z))); y--) level.setBlock(m, ModGround.VOID_SLATE.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        for (Fang f : fangs)
            for (int k = -SUNK - (int) SLOPE; k < f.height(); k++) {
                if (!f.in(x, Math.max(0, k), z)) continue;
                int y = s.floor + SUNK + 1 + k;
                if (!level.getBlockState(m.set(x, y, z)).isAir()) continue;
                // the sculk climbs them from the ground, each side to its own height
                level.setBlock(m, k < (h >>> 20 & 3) ? sculk : (mix(h + y) & 7) == 0 ? cobble : brick, Block.UPDATE_CLIENTS);
            }
        BlockPos on = new BlockPos(x, s.floor + 1, z);
        if (dx == 0 && dz == 0) {
            level.setBlock(on.below(), Blocks.SCULK_CATALYST.defaultBlockState(), Block.UPDATE_CLIENTS);
            level.getChunk(on).removeBlockEntity(on); // a ProtoChunk keeps stale block entities
            level.setBlock(on, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.from2DDataValue((int) (s.seed >>> 40 & 3))), Block.UPDATE_CLIENTS);
            if (level.getBlockEntity(on) instanceof RandomizableContainerBlockEntity be) be.setLootTable(LOOT, h);
        } else if (dx == 2 && dz == 1 || dx == -2 && dz == 1) level.setBlock(on, Blocks.SCULK_SENSOR.defaultBlockState(), Block.UPDATE_CLIENTS);
        else if (dx == 0 && dz == -2) level.setBlock(on, Blocks.SCULK_SHRIEKER.defaultBlockState().setValue(SculkShriekerBlock.CAN_SUMMON, false), Block.UPDATE_CLIENTS);
    }
}
