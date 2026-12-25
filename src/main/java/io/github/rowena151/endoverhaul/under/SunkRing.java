package io.github.rowena151.endoverhaul.under;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.HushedConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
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
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * The sunk rings of the Hushed Shoals: where the First who went down with the oldest islands last stood together. They set
 * a stone each round the well that had sunk with them, laid the last of the pale stone from above round its mouth, and stood
 * there until they faded: before each stone the sculk is what is left of one of them, facing the well, with what they
 * carried set down beside it. One went away. That place is bare, its stone has come down across the ring, and an urn stands
 * outside, dropped on the way. From there pale slabs lie a stride apart as far as the shoal's edge, and end. In the dry well a Sculk Catalyst has grown; the sculk round carries noise to it
 * ({@link HushCharge}).
 *
 * <p>Where they stand is pure (the seed and the config), so a chunk builds its own share without asking its neighbours, and
 * the running game finds them the same way. Thread safe.
 */
public final class SunkRing {
    private SunkRing() {}

    static final ResourceKey<LootTable> LOOT = ResourceKey.create(Registries.LOOT_TABLE, EndOverhaul.id("pots/sunk_ring")), WENT = ResourceKey.create(Registries.LOOT_TABLE, EndOverhaul.id("pots/sunk_ring_went"));
    /** How far from its middle a ring's fangs stand, how far it changes the ground, how deep its floor lies under the shoal's top. */
    private static final double FANGS_AT = 6, WIDE = 6.6;
    public static final int REACH = 8;
    private static final int SUNK = 2;
    /** The most the ground may rise or fall from the ring's middle to its edge. */
    private static final double SLOPE = 3;
    /** How many of them there were, and how far from the well they stood. */
    private static final int STOOD = 7;
    private static final double PLACE = 4.1;

    /** From where, and how far apart, the slabs lie that lead away from the empty place. */
    private static final double TRAIL_AT = 9, STRIDE = 2.4;
    /** With fewer slabs than this to lead away, another of the places is the empty one. */
    private static final int LED = 4;

    /** One ring: its middle, its floor's y, its own seed, and where the slabs of the one that went away lie. */
    public record Site(int x, int floor, int z, long seed, List<BlockPos> trail) {
        /** Where a charge goes: the catalyst in the well. */
        public BlockPos heart() {
            return new BlockPos(x, floor, z);
        }

        /** The bearing of the {@code k}th place from the well. */
        private double bearing(int k) {
            return (seed & 1023) / 1024.0 * Math.PI * 2 + k * Math.PI * 2 / STOOD + ((mix(seed + k * 31L) & 255) / 255.0 - 0.5) * 0.35;
        }

        /** The one of them that went away. */
        private int went() {
            return (int) (seed >>> 44 & 0xFFFF) % STOOD;
        }

        /** The bearing of the gap that one left, from the well. */
        public double gap() {
            return bearing(went());
        }

        private int x(int k, double out) {
            return (int) Math.floor(x + 0.5 + Math.cos(bearing(k)) * out);
        }

        private int z(int k, double out) {
            return (int) Math.floor(z + 0.5 + Math.sin(bearing(k)) * out);
        }

        /** Over the heads of the seven, round from the first: the empty place too. */
        public List<BlockPos> places() {
            List<BlockPos> all = new ArrayList<>();
            for (int k = 0; k < STOOD; k++) all.add(on(x(k, PLACE), z(k, PLACE)).above(k == went() ? 1 : 3));
            return all;
        }

        /** The urns beside those who stayed, and last the one outside. */
        public List<BlockPos> urns() {
            List<BlockPos> all = new ArrayList<>();
            for (int k = 0; k < STOOD; k++) {
                if (k == went() || (mix(seed + k * 57L) & 7) == 0) continue;
                // at their right hand, a step nearer the well
                double a = bearing(k) + 0.42;
                BlockPos at = on((int) Math.floor(x + 0.5 + Math.cos(a) * 3.1), (int) Math.floor(z + 0.5 + Math.sin(a) * 3.1));
                if (!all.contains(at) && !fallen(at)) all.add(at);
            }
            all.add(on(x(went(), 7.4), z(went(), 7.4)));
            return all;
        }

        /** The block over the ring's own floor at (bx, bz). */
        private BlockPos on(int bx, int bz) {
            return new BlockPos(bx, want(Math.hypot(bx - x, bz - z)) + 1, bz);
        }

        private int want(double d) {
            return floor + (d < 3.4 ? 0 : d < 5 ? 1 : SUNK);
        }

        /** Whether the stone that came down lies at {@code at}: from the empty place's edge in toward the well, propped on the steps. */
        private boolean fallen(BlockPos at) {
            double a = bearing(went()), dx = at.getX() - x, dz = at.getZ() - z, s = dx * Math.cos(a) + dz * Math.sin(a), c = Math.abs(dx * Math.sin(a) - dz * Math.cos(a));
            if (s < 1.9 || s > 6.9) return false;
            double t = (s - 1.9) / 5;
            return c < 0.6 + 0.55 * t && Math.abs(at.getY() - (floor + 1 + 2.4 * t)) <= 0.55 + 0.4 * t;
        }

        List<Fang> fangs() {
            List<Fang> all = new ArrayList<>();
            for (int k = 0; k < STOOD; k++) {
                if (k == went()) continue;
                long h = mix(seed + k * 31L);
                double a = bearing(k), whole = 8 + (h >>> 8 & 3);
                // at most every other one is broken off short
                boolean broken = (k & 1) == 1 && (h >>> 12 & 3) != 0;
                double tall = broken ? 2 + (h >>> 16 & 3) : whole, lean = 3.2 * (tall / whole) * (tall / whole);
                all.add(new Fang(x + 0.5 + Math.cos(a) * FANGS_AT, z + 0.5 + Math.sin(a) * FANGS_AT, (int) tall, 1.35, broken ? 1.1 : 0.72, -Math.cos(a) * lean, -Math.sin(a) * lean));
            }
            return all;
        }
    }

    private static final Site NONE = new Site(0, 0, 0, 0, List.of());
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
        // the one that went away went where there was ground to go over; these bits of the seed choose which one it was
        Site best = null;
        for (int k = 0; k < STOOD && (best == null || best.trail.size() < LED); k++) {
            Site s = new Site(x, floor, z, seed + ((long) k << 44), List.of());
            List<BlockPos> trail = trail(l, layer, s);
            if (best == null || trail.size() > best.trail.size()) best = new Site(x, floor, z, s.seed, trail);
        }
        return best;
    }

    /** The slabs from the empty place out to the shoal's edge, left and right like steps, the last one right at the edge. */
    private static List<BlockPos> trail(ClusterLattice l, DeepLayer layer, Site s) {
        List<BlockPos> out = new ArrayList<>();
        DeepLayer.Column c = new DeepLayer.Column();
        double a = s.gap(), px = s.x + 0.5 + Math.cos(a) * TRAIL_AT, pz = s.z + 0.5 + Math.sin(a) * TRAIL_AT, near = s.floor + SUNK + 1, since = STRIDE;
        BlockPos last = null;
        for (double gone = 0; gone < HushedConfig.ringTrail(); gone += 0.4, since += 0.4) {
            // never quite straight
            double turn = a + 0.35 * Math.sin(gone * 0.13 + (s.seed & 63) / 10.0) * Math.min(1, gone / 6), side = (out.size() & 1) == 0 ? 0.6 : -0.6;
            px += Math.cos(turn) * 0.4;
            pz += Math.sin(turn) * 0.4;
            int bx = (int) Math.floor(px - Math.sin(turn) * side), bz = (int) Math.floor(pz + Math.cos(turn) * side);
            layer.column(bx, bz, c);
            double top = Double.NaN;
            for (int i = 0; i < c.n; i++) if (Math.abs(c.hi[i] - near) <= 2.5) top = c.hi[i];
            if (Double.isNaN(top) || HangingWatersSource.wet(l, bx, bz)) break;
            near = top;
            last = new BlockPos(bx, (int) Math.ceil(top), bz);
            if (since < STRIDE) continue;
            since = 0;
            out.add(last);
        }
        if (last != null && !out.contains(last)) out.add(last);
        return List.copyOf(out);
    }

    /** This chunk's slabs of every ring near it. */
    static boolean trails(WorldGenLevel level, ClusterLattice l, int x0, int z0) {
        boolean any = false;
        for (Site s : led(l, x0, z0, x0 + 15, z0 + 15))
            for (BlockPos at : s.trail) if (at.getX() >= x0 && at.getX() <= x0 + 15 && at.getZ() >= z0 && at.getZ() <= z0 + 15) {
                BlockPos on = top(level, at.getX(), at.getY() + 2, at.getY() - 3, at.getZ());
                if (on == null) continue;
                level.setBlock(on, Blocks.END_STONE_BRICK_SLAB.defaultBlockState(), Block.UPDATE_CLIENTS);
                any = true;
            }
        return any;
    }

    /** The rings whose slabs may reach into the box of blocks (x0, z0) to (x1, z1). */
    static List<Site> led(ClusterLattice l, int x0, int z0, int x1, int z1) {
        int far = (int) (TRAIL_AT + HushedConfig.ringTrail()) + 2;
        return in(l, x0 - far, z0 - far, x1 + far, z1 + far);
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
                tile = ModGround.VOID_SLATE_TILES.get().defaultBlockState(), pale = Blocks.END_STONE_BRICKS.defaultBlockState(),
                cracked = ModEndStone.CRACKED_END_STONE_BRICKS.get().defaultBlockState(), sculk = Blocks.SCULK.defaultBlockState(), air = Blocks.AIR.defaultBlockState();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int dx = x - s.x, dz = z - s.z;
        double d = Math.sqrt(dx * dx + dz * dz);
        long h = mix(s.seed ^ (long) x << 32 ^ z & 0xFFFFFFFFL);
        if (d < WIDE) {
            // two worn steps down to the floor; the sculk has spread from where they stood, and left the way out alone
            int want = s.want(d);
            for (int y = s.floor + SUNK + (int) SLOPE + 3; y > want; y--) if (!level.getBlockState(m.set(x, y, z)).isAir()) level.setBlock(m, air, Block.UPDATE_CLIENTS);
            int roll = (int) (h & 15);
            double near = Double.MAX_VALUE;
            for (int k = 0; k < STOOD; k++) if (k != s.went()) near = Math.min(near, Math.hypot(x - s.x(k, PLACE), z - s.z(k, PLACE)));
            BlockState top = d < 2.4 ? roll < 4 ? cracked : pale : near < 0.7 + roll / 15.0 ? sculk : roll < 4 ? cobble : d < 3.4 ? tile : brick;
            level.setBlock(m.set(x, want, z), top, Block.UPDATE_CLIENTS);
            for (int y = want - 1; y > want - 6 && !DeepLayerFeature.slate(level.getBlockState(m.set(x, y, z))); y--) level.setBlock(m, ModGround.VOID_SLATE.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        for (Fang f : fangs)
            for (int k = -SUNK - (int) SLOPE; k < f.height(); k++) {
                if (!f.in(x, Math.max(0, k), z)) continue;
                int y = s.floor + SUNK + 1 + k;
                if (!level.getBlockState(m.set(x, y, z)).isAir()) continue;
                // the sculk climbs them from the ground, each side to its own height
                level.setBlock(m, k < (h >>> 20 & 1) ? sculk : (mix(h + y) & 7) == 0 ? cobble : brick, Block.UPDATE_CLIENTS);
            }
        for (int y = s.floor + 1; y <= s.floor + 5; y++)
            if (s.fallen(m.set(x, y, z)) && level.getBlockState(m).isAir()) level.setBlock(m, (mix(h + y) & 3) == 0 ? cobble : brick, Block.UPDATE_CLIENTS);
        // the well's mouth: a low rim, open toward whoever stood there last, and the catalyst grown where its heart was
        if (dx == 0 && dz == 0) level.setBlock(m.set(x, s.floor, z), Blocks.SCULK_CATALYST.defaultBlockState(), Block.UPDATE_CLIENTS);
        else if (Math.abs(dx) + Math.abs(dz) == 1) level.setBlock(m.set(x, s.floor, z), sculk, Block.UPDATE_CLIENTS);
        else if (d > 1.9 && d < 2.4 && (h & 7) != 0 && level.getBlockState(m.set(x, s.floor + 1, z)).isAir()) level.setBlock(m, Blocks.END_STONE_BRICK_SLAB.defaultBlockState(), Block.UPDATE_CLIENTS);
        for (int k = 0; k < STOOD; k++) {
            if (k == s.went() || x != s.x(k, PLACE) || z != s.z(k, PLACE)) continue;
            // what is left of one of them, some sunk lower than others
            int feet = s.want(d) + 1, tall = (mix(s.seed + k * 91L) & 3) == 0 ? 1 : 2;
            for (int y = 0; y < tall; y++) level.setBlock(m.set(x, feet + y, z), sculk, Block.UPDATE_CLIENTS);
            if (level.getBlockState(m.set(x, feet + tall, z)).isAir()) level.setBlock(m, k % 3 == 1 ? Blocks.SCULK_SENSOR.defaultBlockState()
                    : Blocks.SCULK_VEIN.defaultBlockState().setValue(MultifaceBlock.getFaceProperty(Direction.DOWN), true), Block.UPDATE_CLIENTS);
        }
        List<BlockPos> urns = s.urns();
        for (int i = 0; i < urns.size(); i++) {
            BlockPos at = urns.get(i);
            if (at.getX() != x || at.getZ() != z) continue;
            boolean went = i == urns.size() - 1;
            // the one outside stands on the shoal as it lies
            if (went) at = ground(level, s, x, z);
            if (at == null || !free(level.getBlockState(at))) continue;
            level.getChunk(at).removeBlockEntity(at); // a ProtoChunk keeps stale block entities
            level.setBlock(at, ModEndStone.FIRST_URN.get().defaultBlockState(), Block.UPDATE_CLIENTS);
            RandomizableContainer.setBlockEntityLootTable(level, RandomSource.create(h), at, went ? WENT : LOOT);
        }
    }

    /** The block over the shoal's own top outside the ring, or null if there is none near the floor's height. */
    @Nullable
    private static BlockPos ground(WorldGenLevel level, Site s, int x, int z) {
        return top(level, x, s.floor + SUNK + (int) SLOPE + 1, s.floor - 1, z);
    }

    /** Whether something may be set down here: sculk's thin veins don't count as replaceable in the game. */
    private static boolean free(BlockState there) {
        return there.canBeReplaced() || there.is(Blocks.SCULK_VEIN);
    }

    /** The free block over the highest ground between two heights, or null. */
    @Nullable
    private static BlockPos top(WorldGenLevel level, int x, int from, int to, int z) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int y = from; y >= to; y--)
            if (level.getBlockState(m.set(x, y, z)).isSolidRender(level, m) && free(level.getBlockState(m.above()))) return new BlockPos(x, y + 1, z);
        return null;
    }
}
