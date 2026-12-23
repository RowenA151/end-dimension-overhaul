package io.github.rowena151.endoverhaul.worldgen;

import io.github.rowena151.endoverhaul.config.TerrainShapeConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.registry.ModLith;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
import io.github.rowena151.endoverhaul.terrain.TallTerrain;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EndRodBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * What the First made of the End Wastes' arches (docs/23), the arches being there already: signs on the way to a well. Collars
 * of purpur round the rock at the crown and on both shoulders, a lamp hung in the opening, a paved strip through it with
 * an arrow in purpur that points at the well, the same arrow over the crown for whoever comes by air, and a bench with an urn in
 * the shelter of one leg. The paving is worn away toward its ends.
 *
 * <p>Every block is a matter of the arch, its own column and the rock there, and a chunk lays only its own columns, so chunks may
 * come in any order (an arch is up to 60 blocks wide).
 */
public final class WaymarkArchWork {
    public static final ResourceKey<LootTable> URN = ResourceKey.create(Registries.LOOT_TABLE, io.github.rowena151.endoverhaul.EndOverhaul.id("pots/waymark_arch"));

    /** Blocks round an arch where nothing tall roots. */
    private static final int CLEAR = 6;

    private final WorldGenLevel level;
    private final TallTerrain.Arch a;
    private final int x0, z0, mx, mz;
    private final double cos, sin;
    /** 1 if the well lies toward positive {@link #across}, else -1. */
    private final int toWell;
    private final List<BoundingBox> built;
    private final TallTerrain tall;
    private boolean placed;

    private WaymarkArchWork(WorldGenLevel level, TallTerrain.Arch a, int cx, int cz, List<BoundingBox> built) {
        this.level = level;
        this.a = a;
        this.built = built;
        tall = TallTerrain.of(level.getSeed(), TerrainShapeConfig.tallTerrain());
        x0 = cx << 4;
        z0 = cz << 4;
        mx = Mth.floor(a.x());
        mz = Mth.floor(a.z());
        cos = Math.cos(a.angle());
        sin = Math.sin(a.angle());
        toWell = a.pointsToWell() && across(a.wellX() - a.x(), a.wellZ() - a.z()) < 0 ? -1 : 1;
    }

    /** Lays chunk (cx, cz)'s part of the work on {@code a}; {@code built} the boxes of the structures by this chunk. */
    static boolean lay(WorldGenLevel level, TallTerrain.Arch a, int cx, int cz, List<BoundingBox> built) {
        WaymarkArchWork w = new WaymarkArchWork(level, a, cx, cz, built);
        double reach = Math.max(a.half() + a.thick() * 2, TerrainShapeConfig.waymarkPaving() + 2);
        for (int x = Math.max(w.x0, Mth.floor(a.x() - reach)); x <= Math.min(w.x0 + 15, Mth.ceil(a.x() + reach)); x++)
            for (int z = Math.max(w.z0, Mth.floor(a.z() - reach)); z <= Math.min(w.z0 + 15, Mth.ceil(a.z() + reach)); z++) w.column(x, z);
        return w.placed;
    }

    /** The Waymark Arches that reach End chunk (cx, cz). */
    public static List<TallTerrain.Arch> reaching(ClusterLattice l, int cx, int cz) {
        return TallTerrainDensity.featuresIn(l, cx, cz).stream().filter(o -> o instanceof TallTerrain.Arch a && a.waymark()).map(o -> (TallTerrain.Arch) o).toList();
    }

    /** Whether End column (x, z) is so near an arch that a tall growth there would stand on it or in its opening. */
    public static boolean near(List<TallTerrain.Arch> arches, int x, int z) {
        for (TallTerrain.Arch a : arches) {
            double dx = x - a.x(), dz = z - a.z(), c = Math.cos(a.angle()), s = Math.sin(a.angle());
            if (Math.abs(dx * c + dz * s) <= a.half() + a.thick() + CLEAR && Math.abs(-dx * s + dz * c) <= a.width() + CLEAR) return true;
        }
        return false;
    }

    private double along(double dx, double dz) {
        return dx * cos + dz * sin;
    }

    private double across(double dx, double dz) {
        return -dx * sin + dz * cos;
    }

    private void set(BlockPos p, BlockState s) {
        level.setBlock(p, s, Block.UPDATE_CLIENTS);
        placed = true;
    }

    private static boolean rock(BlockState s) {
        return s.is(Blocks.END_STONE) || s.is(ModLith.WORN_END_STONE.get());
    }

    /** A seeded share for block (x, y, z), the same whoever asks. */
    private double share(int x, int y, int z) {
        long h = level.getSeed() ^ BlockPos.asLong(x, y, z) * 0x9E3779B97F4A7C15L;
        h = (h ^ h >>> 30) * 0xBF58476D1CE4E5B9L;
        h = (h ^ h >>> 27) * 0x94D049BB133111EBL;
        return ((h ^ h >>> 31) >>> 11) * 0x1.0p-53;
    }

    private BlockState brick(int x, int y, int z) {
        return share(x, y, z) < 0.25 ? ModEndStone.CRACKED_END_STONE_BRICKS.get().defaultBlockState() : Blocks.END_STONE_BRICKS.defaultBlockState();
    }

    private void column(int x, int z) {
        for (BoundingBox b : built) if (x >= b.minX() - 2 && x <= b.maxX() + 2 && z >= b.minZ() - 2 && z <= b.maxZ() + 2) return;
        double u = along(x - mx, z - mz), p = across(x - mx, z - mz) * toWell;
        if (Math.abs(p) <= a.width() + 3 && Math.abs(u) <= a.half() + a.thick() * 2) bands(x, z, u);
        if (x == mx && z == mz) keystone(x, z);
        crownArrow(x, z, u, p);
        if (Math.abs(p) <= TerrainShapeConfig.waymarkPaving() && Math.abs(u) < a.half() - a.thick() - 1) floor(x, z, u, p);
    }

    /** Whether the arch's rock is at (x, y, z), by the maths alone: the chunks next door may or may not have been worked on yet. */
    private boolean arch(int x, int y, int z) {
        return tall.density(a, x, y, z) > 0;
    }

    /** Purpur collars round the rock, a block proud of it: one at the crown with a brick course down its middle, one on each shoulder. */
    private void bands(int x, int z, double u) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int y = Mth.floor(a.base() + a.rise() * 0.3); y <= Mth.ceil(a.maxY()) + 3; y++) {
            double v = Math.max(0, y - a.base());
            // how far round the arch: 0 at a foot, 90 degrees at the crown
            double round = Math.atan2(v / a.rise(), Math.abs(u) / a.half());
            boolean crown = Math.abs(u) < 1.6 && v > a.rise() * 0.5;
            if (!crown && Math.abs(round - Math.PI / 4) * a.half() > 1) continue;
            BlockState was = level.getBlockState(m.set(x, y, z));
            if (arch(x, y, z) ? !rock(was) : !was.isAir() || !(arch(x + 1, y, z) || arch(x - 1, y, z) || arch(x, y, z + 1) || arch(x, y, z - 1) || arch(x, y + 1, z) || arch(x, y - 1, z))) continue;
            set(m, crown && Math.abs(u) < 0.6 ? brick(x, y, z) : Blocks.PURPUR_BLOCK.defaultBlockState());
        }
    }

    /** The crown's middle column: an End Rod on top, the lamp hung on its chain below. */
    private void keystone(int x, int z) {
        BlockPos top = crown(x, z);
        if (top == null) return;
        set(top, ModEndStone.CHISELED_END_STONE_BRICKS.get().defaultBlockState());
        set(top.above(), Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, Direction.UP));
        BlockPos.MutableBlockPos m = top.mutable();
        while (m.getY() > a.base() && !level.getBlockState(m).isAir()) m.move(Direction.DOWN);
        // the chain runs on until the lamp is clear of the rough rock beside it
        int low = m.getY();
        for (int y = m.getY(), clear = 0; y > a.base() && clear < 2; y--) {
            boolean open = true;
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) open &= !arch(x + dx, y, z + dz);
            clear = open ? clear + 1 : 0;
            low = y;
        }
        int links = Math.max(2, m.getY() - low);
        if (m.getY() - links - 7 < a.base()) return; // hardly any opening
        // nor where a hill or an islet fills the opening
        for (int i = 0; i < links + 5; i++) if (!level.getBlockState(m.below(i)).isAir()) return;
        for (int i = links; i < links + 4; i++) for (Direction d : Direction.Plane.HORIZONTAL) if (rock(level.getBlockState(m.below(i).relative(d)))) return;
        set(m.above(), ModEndStone.CHISELED_END_STONE_BRICKS.get().defaultBlockState());
        for (int i = 0; i < links; i++, m.move(Direction.DOWN)) set(m, Blocks.CHAIN.defaultBlockState());
        set(m, ModEndStone.CHISELED_END_STONE_BRICKS.get().defaultBlockState());
        for (int i = 0; i < 2; i++) set(m.move(Direction.DOWN), ModTearPond.PALE_FROGLIGHT.get().defaultBlockState());
        set(m.move(Direction.DOWN), Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, Direction.DOWN));
    }

    /** The crown's top block at column (x, z); null if the arch isn't there. */
    private BlockPos crown(int x, int z) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos(x, Mth.ceil(a.maxY()) + 2, z);
        for (; m.getY() > a.base() + a.rise() * 0.5; m.move(Direction.DOWN)) if (!level.getBlockState(m).isAir()) return m.immutable();
        return null;
    }

    /** Whether column (u along, p across toward the well) is of an arrow {@code from} to {@code tip} long, its shaft {@code shaft} and its head {@code head} to a side. */
    private static boolean arrow(double u, double p, double from, double tip, double shaft, double head) {
        double w = Math.abs(u);
        return p >= from && p <= tip && (w < shaft || p >= tip - head && w <= tip - p + 0.4);
    }

    private void crownArrow(int x, int z, double u, double p) {
        if (!a.pointsToWell() || x == mx && z == mz || !arrow(u, p, -a.width(), a.width(), 0.6, 2)) return;
        BlockPos top = crown(x, z);
        if (top != null) set(top, Blocks.PURPUR_BLOCK.defaultBlockState());
    }

    /** The paved strip through the opening, and the bench and urn by the leg on its {@code +u} side. */
    private void floor(int x, int z, double u, double p) {
        double far = Math.abs(p) / TerrainShapeConfig.waymarkPaving(), leg = a.half() - a.thick() - 4;
        boolean strip = Math.abs(u) < 4.5, seat = Math.abs(u - leg) < 2.5 && Math.abs(p) < 3;
        if (!strip && !seat) return;
        BlockPos ground = ground(x, z);
        if (ground == null) return;
        if (strip) {
            boolean sign = a.pointsToWell() && arrow(u, p, -5, 8, 1.2, 4);
            if (sign || share(x, 0, z) > far * far * 1.1 + (Math.abs(u) > 3.5 ? 0.35 : 0)) set(ground, sign ? Blocks.PURPUR_BLOCK.defaultBlockState() : brick(x, ground.getY(), z));
            return;
        }
        if (!level.getBlockState(ground.above()).isAir()) return;
        // the leg's own frame on the grid: one column along the seat for each step across, so the bench has no doubles
        Direction back = Direction.getNearest(cos, 0, sin);
        BlockPos mid = BlockPos.containing(mx + cos * leg + 0.5, 0, mz + sin * leg + 0.5);
        int side = (x - mid.getX()) * back.getClockWise().getStepX() + (z - mid.getZ()) * back.getClockWise().getStepZ(),
                deep = (x - mid.getX()) * back.getStepX() + (z - mid.getZ()) * back.getStepZ();
        if (deep != 0) return;
        if (Math.abs(side) <= 1) set(ground.above(), Blocks.END_STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, back));
        else if (side == 2) {
            set(ground.above(), ModEndStone.FIRST_URN.get().defaultBlockState());
            RandomizableContainer.setBlockEntityLootTable(level, net.minecraft.util.RandomSource.create(level.getSeed() ^ ground.asLong()), ground.above(), URN);
        }
    }

    /** The open ground under the arch at column (x, z), or null. */
    private BlockPos ground(int x, int z) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos(x, Mth.floor(a.base() + a.rise() * 0.45), z);
        if (!level.getBlockState(m).isAir()) return null;
        for (; m.getY() > a.base() - 12; m.move(Direction.DOWN)) {
            BlockState s = level.getBlockState(m);
            if (!s.isAir()) return rock(s) ? m.immutable() : null;
        }
        return null;
    }
}
