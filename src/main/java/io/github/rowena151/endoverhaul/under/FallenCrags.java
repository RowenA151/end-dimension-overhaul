package io.github.rowena151.endoverhaul.under;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.CragConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.hoard.HoardCrystalBlock;
import io.github.rowena151.endoverhaul.terrain.Crag;
import io.github.rowena151.endoverhaul.terrain.DeepLayer;
import io.github.rowena151.endoverhaul.worldgen.ClusterIslandsDensity;
import io.github.rowena151.endoverhaul.worldgen.DeepLayerDensity;
import io.github.rowena151.endoverhaul.worldgen.HangingWatersSource;
import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChorusFlowerBlock;
import net.minecraft.world.level.block.entity.DecoratedPotBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * The fallen crags of the deep layer's ordinary shoals: pale pieces of the islands above, lying where they ploughed into the
 * dark slate, each with what it carried: chorus still growing, the corner of a hall of the First and its urns, or a split heart of
 * Hoard Crystal. The shape is {@link Crag}'s.
 *
 * <p>Where they lie is pure (the seed and the config), and a column's ground is moved from its own height alone, so a chunk
 * builds its own share without asking its neighbours. Thread safe.
 */
public final class FallenCrags {
    private FallenCrags() {}

    static final ResourceKey<LootTable> URN = ResourceKey.create(Registries.LOOT_TABLE, EndOverhaul.id("pots/fallen_crag"));
    /** The most the ground may rise or fall under the crag itself, and the least rock it needs under it. */
    private static final double SLOPE = 2.5, ROCK = 4;
    /** How far a chorus plant spreads from its foot, blocks. */
    private static final int SPREAD = 4;

    /** One crag and the y of the first block over the ground it lies on. */
    public record Site(Crag crag, int y) {}

    private static final ConcurrentHashMap<ClusterLattice, ConcurrentHashMap<Long, List<Site>>> SITES = new ConcurrentHashMap<>();

    private static long mix(long z) {
        z = (z ^ (z >>> 33)) * 0xFF51AFD7ED558CCDL;
        z = (z ^ (z >>> 33)) * 0xC4CEB9FE1A85EC53L;
        return z ^ (z >>> 33);
    }

    /** The crags on the shoal of the deep layer's grid cell (cx, cz). */
    public static List<Site> at(ClusterLattice l, int cx, int cz) {
        if (CragConfig.chance() <= 0) return List.of();
        if (SITES.size() > 8) SITES.clear();
        var cells = SITES.computeIfAbsent(l, k -> new ConcurrentHashMap<>());
        if (cells.size() > 16384) cells.clear();
        long key = (long) cx << 32 ^ cz & 0xFFFFFFFFL;
        List<Site> s = cells.get(key);
        if (s == null) cells.put(key, s = find(l, cx, cz)); // worked out outside the map's lock: the same answer whoever is first
        return s;
    }

    private static List<Site> find(ClusterLattice l, int cx, int cz) {
        DeepLayer layer = DeepLayerDensity.layer(l);
        DeepLayer.Slab shoal = layer.slab(cx, cz);
        if (shoal == null || shoal.r() < CragConfig.shoalMin()) return List.of();
        SplittableRandom r = new SplittableRandom(mix(l.seed() ^ 0x0FA11E4C4A65L ^ mix((long) cx << 32 ^ cz & 0xFFFFFFFFL)));
        List<Site> out = new ArrayList<>();
        for (int n = shoal.great() ? CragConfig.greatMost() : 1; n > 0; n--) {
            if (r.nextDouble() >= CragConfig.chance()) continue;
            for (int t = 0; t < 12; t++) {
                double a = r.nextDouble() * Math.PI * 2, d = shoal.r() * 0.75 * Math.sqrt(r.nextDouble());
                Site s = site(l, layer, shoal.x() + Math.cos(a) * d, shoal.z() + Math.sin(a) * d, r);
                if (s == null || out.stream().anyMatch(o -> Math.hypot(o.crag.x() - s.crag.x(), o.crag.z() - s.crag.z()) < CragConfig.apart())) continue;
                out.add(s);
                break;
            }
        }
        return List.copyOf(out);
    }

    /** A crag at (x, z) if the shoal there is level, thick, dry and free of sculk and spouts. */
    @Nullable
    private static Site site(ClusterLattice l, DeepLayer layer, double x, double z, SplittableRandom r) {
        double a = r.nextDouble() * Math.PI * 2, size = r.nextDouble(), tilt = 0.28 + 0.34 * r.nextDouble(), what = r.nextDouble();
        long seed = r.nextLong();
        int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
        double most = ClusterIslandsDensity.height(l, bx, bz) > 0 ? CragConfig.radiusMaxUnder() : CragConfig.radiusMax();
        Crag.Kind kind = what < CragConfig.ruinShare() ? Crag.Kind.RUIN : what < CragConfig.ruinShare() + CragConfig.splitShare() ? Crag.Kind.SPLIT : Crag.Kind.WILD;
        if (kind == Crag.Kind.RUIN) size = 0.5 + size / 2; // a wall needs ground to stand on
        Crag c = new Crag(x, z, CragConfig.radiusMin() + size * (most - CragConfig.radiusMin()), Math.cos(a), Math.sin(a), tilt, kind, seed);
        if (layer.nearSpout(x, z, c.reach() + layer.settings().spoutRadius() + 2) || SunkRing.nearest(l, bx, bz, c.reach() + SunkRing.REACH) != null) return null;
        // nor on the slabs that lead away from one
        int far = c.reach() + 1;
        for (SunkRing.Site ring : SunkRing.led(l, bx - far, bz - far, bx + far, bz + far)) for (BlockPos at : ring.trail()) if (c.near(at.getX(), at.getZ(), 1)) return null;
        DeepLayer.Column col = new DeepLayer.Column();
        layer.column(bx, bz, col);
        double top = col.top();
        if (Double.isNaN(top)) return null;
        for (int ring = 0; ring <= 2; ring++)
            for (int k = 0; k < (ring == 0 ? 1 : 8); k++) {
                int px = (int) Math.floor(x + Math.cos(k * Math.PI / 4) * ring * c.r() / 2), pz = (int) Math.floor(z + Math.sin(k * Math.PI / 4) * ring * c.r() / 2);
                layer.column(px, pz, col);
                if (Double.isNaN(ground(col, top, SLOPE)) || HangingWatersSource.wet(l, px, pz) || HushedShoals.in(l, px, pz)) return null;
            }
        // no lake over the furrow either
        for (double back = c.r(); back <= c.furrow() + 1; back += 2)
            for (int side = -1; side <= 1; side++)
                if (HangingWatersSource.wet(l, (int) Math.floor(x - c.dirX() * back - c.dirZ() * side * c.r()), (int) Math.floor(z - c.dirZ() * back + c.dirX() * side * c.r()))) return null;
        return new Site(c, (int) Math.ceil(top));
    }

    /** The top of the column's rock within {@code slope} of {@code near} that is thick enough to dig in; NaN if none. */
    private static double ground(DeepLayer.Column col, double near, double slope) {
        for (int i = 0; i < col.n; i++) if (Math.abs(col.hi[i] - near) <= slope && col.hi[i] - col.lo[i] >= ROCK) return col.hi[i];
        return Double.NaN;
    }

    /** The crags that touch the box of blocks (x0, z0) to (x1, z1). */
    public static List<Site> in(ClusterLattice l, int x0, int z0, int x1, int z1) {
        DeepLayer layer = DeepLayerDensity.layer(l);
        DeepLayer.Settings s = layer.settings();
        int cell = s.cell(), far = 24 + (int) (s.widthMax() / 2.0 * Math.max(1, layer.forms().greatShoalScale()) * 0.75);
        List<Site> out = List.of();
        for (int cx = Math.floorDiv(x0 - far, cell); cx <= Math.floorDiv(x1 + far, cell); cx++)
            for (int cz = Math.floorDiv(z0 - far, cell); cz <= Math.floorDiv(z1 + far, cell); cz++)
                for (Site at : at(l, cx, cz)) {
                    int reach = at.crag.reach() + 1;
                    if (at.crag.x() + reach < x0 || at.crag.x() - reach > x1 + 1 || at.crag.z() + reach < z0 || at.crag.z() - reach > z1 + 1) continue;
                    if (out.isEmpty()) out = new ArrayList<>();
                    out.add(at);
                }
        return out;
    }

    /** The crag of this kind (any, if null) nearest (x, z) within {@code reach} blocks, or null. */
    @Nullable
    public static Site nearest(ClusterLattice l, int x, int z, int reach, @Nullable Crag.Kind kind) {
        Site best = null;
        double least = reach;
        for (Site s : in(l, x - reach, z - reach, x + reach, z + reach)) {
            double d = Math.hypot(s.crag.x() - x, s.crag.z() - z);
            if (d > least || kind != null && s.crag.kind() != kind) continue;
            least = d;
            best = s;
        }
        return best;
    }

    /** This chunk's share of every crag that reaches into it. */
    static boolean build(WorldGenLevel level, ClusterLattice l, List<Site> sites, int x0, int z0) {
        for (Site s : sites) {
            Crag c = s.crag;
            DeepLayer layer = DeepLayerDensity.layer(l);
            DeepLayer.Column col = new DeepLayer.Column();
            int reach = c.reach(), cx = (int) Math.floor(c.x()), cz = (int) Math.floor(c.z());
            for (int x = Math.max(x0, cx - reach); x <= Math.min(x0 + 15, cx + reach); x++)
                for (int z = Math.max(z0, cz - reach); z <= Math.min(z0 + 15, cz + reach); z++) {
                    layer.column(x, z, col);
                    if (!HushedShoals.in(l, x, z) && (c.shift(x, z) >= 0 || !byWater(l, x, z))) floor(level, s, ground(col, s.y, SLOPE + 2), x, z);
                    body(level, s, x, z);
                }
            carried(level, s, x0, z0);
        }
        return !sites.isEmpty();
    }

    /** Whether a lake hangs over column (x, z) or beside it: its bed must stay whole. */
    private static boolean byWater(ClusterLattice l, int x, int z) {
        return HangingWatersSource.wet(l, x, z) || HangingWatersSource.wet(l, x + 1, z) || HangingWatersSource.wet(l, x - 1, z)
                || HangingWatersSource.wet(l, x, z + 1) || HangingWatersSource.wet(l, x, z - 1);
    }

    /** Moves the ground of one column: the furrow behind the crag, the broken slate at its sides and in front, chips of it strewn about. */
    private static void floor(WorldGenLevel level, Site s, double ground, int x, int z) {
        int shift = s.crag.shift(x, z);
        if (Double.isNaN(ground) || shift == 0) return;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int top = (int) Math.ceil(ground) - 1;
        if (!DeepLayerFeature.slate(level.getBlockState(m.set(x, top, z)))) return;
        long h = s.crag.hash(x, 99, z);
        BlockState rubble = (h & 3) == 0 ? ModGround.VOID_SLATE.get().defaultBlockState() : ModGround.COBBLED_VOID_SLATE.get().defaultBlockState();
        for (int y = top; y > top + shift; y--) level.setBlock(m.set(x, y, z), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        for (int y = Math.min(top, top + shift); y <= top + shift; y++) if (y <= top || level.getBlockState(m.set(x, y, z)).isAir()) level.setBlock(m.set(x, y, z), rubble, Block.UPDATE_CLIENTS);
        if ((h >>> 8 & 15) != 0 || s.crag.at(x, top + shift + 1 - s.y, z) != Crag.Part.NONE || !level.getBlockState(m.set(x, top + shift + 1, z)).isAir()) return;
        level.setBlock(m, ((h & 16) == 0 ? ModEndStone.END_COBBLESTONE : ModEndStone.END_COBBLESTONE_SLAB).get().defaultBlockState(), Block.UPDATE_CLIENTS);
    }

    /** What a crag lands on and crushes: the sculk's small growth at the edge of the Hushed Shoals, chips of an overlapping crag. */
    private static boolean loose(BlockState st) {
        return st.is(Blocks.SCULK_VEIN) || st.is(Blocks.SCULK_SENSOR) || st.is(Blocks.SCULK_SHRIEKER) || st.is(ModEndStone.END_COBBLESTONE.get()) || st.is(ModEndStone.END_COBBLESTONE_SLAB.get());
    }

    private static void body(WorldGenLevel level, Site s, int x, int z) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int k = -Crag.SUNK, top = s.crag.top(x, z); k <= top; k++) {
            Crag.Part part = s.crag.at(x, k, z);
            if (part == Crag.Part.NONE) continue;
            BlockState old = level.getBlockState(m.set(x, s.y + k, z));
            // into the air or the slate it broke, never down through the shoal
            if (!DeepLayerFeature.slate(old) && !old.is(ModGround.COBBLED_VOID_SLATE.get()) && (k < 0 || !old.isAir() && !loose(old))) continue;
            level.setBlock(m, switch (part) {
                case BRICK -> (s.crag.hash(x, k + 50, z) & 3) == 0 ? ModEndStone.CRACKED_END_STONE_BRICKS.get().defaultBlockState() : Blocks.END_STONE_BRICKS.defaultBlockState();
                case TRIM -> ModGround.POLISHED_VOID_SLATE.get().defaultBlockState();
                case CRYSTAL -> HoardCrystalBlock.natural(level.getSeed(), m);
                case SEAM -> ModEndStone.END_COBBLESTONE.get().defaultBlockState();
                case TURF -> ((s.crag.hash(x, k + 51, z) & 7) < 5 ? ModGround.CHORUS_LOAM : ModGround.CRUSTED_END_STONE).get().defaultBlockState();
                default -> Blocks.END_STONE.defaultBlockState();
            }, Block.UPDATE_CLIENTS);
        }
    }

    /** What the crag carries in this chunk: chorus on its old top, or urns by its wall. */
    private static void carried(WorldGenLevel level, Site s, int x0, int z0) {
        Crag c = s.crag;
        if (c.kind() == Crag.Kind.SPLIT) return;
        for (int n = 0; n < 3; n++) {
            long h = c.hash(n, 7, n);
            if (c.kind() == Crag.Kind.WILD && n == 2) break; // two plants, not a thicket
            // urns in the lee of the wall, up on the crag; chorus anywhere on it
            boolean ruin = c.kind() == Crag.Kind.RUIN;
            double u = ruin ? c.wall() + 1.8 : c.r() * 0.5 * ((h & 255) / 127.5 - 1);
            double v = !ruin ? c.r() * 0.45 * (n - 1) : n == 2 ? c.r() * 0.25 : -c.r() * 0.7 + 1.6 * n; // two together, one across the door
            int x = (int) Math.floor(c.x() + c.dirX() * u - c.dirZ() * v), z = (int) Math.floor(c.z() + c.dirZ() * u + c.dirX() * v);
            if (x < x0 || x > x0 + 15 || z < z0 || z > z0 + 15) continue;
            BlockPos on = new BlockPos(x, s.y + c.top(x, z) + 1, z);
            if (!level.getBlockState(on).isAir() || !level.getBlockState(on.below()).isSolidRender(level, on.below())) continue;
            if (c.kind() == Crag.Kind.WILD) {
                level.setBlock(on.below(), Blocks.END_STONE.defaultBlockState(), Block.UPDATE_CLIENTS); // what a wild plant holds on to
                ChorusFlowerBlock.generatePlant(level, on, RandomSource.create(h), SPREAD);
                continue;
            }
            level.getChunk(on).removeBlockEntity(on); // a ProtoChunk keeps stale block entities
            level.setBlock(on, ModEndStone.FIRST_URN.get().defaultBlockState(), Block.UPDATE_CLIENTS);
            if (level.getBlockEntity(on) instanceof DecoratedPotBlockEntity pot) pot.setLootTable(URN, h);
        }
    }
}
