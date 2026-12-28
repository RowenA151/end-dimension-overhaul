package io.github.rowena151.endoverhaul.city;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.EndRodBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * One of a city's own rooms on paper: every block of it in the room's own coordinates (turned as it is built), and who and
 * what belongs in it. Drawn from the seed and the room's place alone, so world gen, its neighbours' chunks and the decay
 * of a standing city ({@link CityRuntimeDecay}) all read the same drawing. A room is drawn worn when its city is.
 */
public final class CityPlan {
    static final BlockState AIR = Blocks.AIR.defaultBlockState(), PURPUR = Blocks.PURPUR_BLOCK.defaultBlockState(), BRICK = Blocks.END_STONE_BRICKS.defaultBlockState(),
            GLASS = Blocks.MAGENTA_STAINED_GLASS.defaultBlockState();

    /** Someone who belongs in the room. {@code yaw}: as the room lies, 0 along its z. */
    public record Someone(Who who, BlockPos at, float yaw) {}

    public enum Who { SENTRY, STILLED, WICK, YOKED }

    private final long seed;
    private final BlockPos corner;
    /** Whether its city lies in ruins. */
    final boolean worn;
    private final Map<BlockPos, BlockState> cells = new LinkedHashMap<>();
    /** Cells the way through the room rests on: what age takes of them is put back, worn. */
    final Set<BlockPos> way = new LinkedHashSet<>();
    final java.util.List<Someone> folk = new java.util.ArrayList<>();
    /** The chest that becomes the city's top vault; null: none here. */
    @Nullable
    BlockPos topVault;

    CityPlan(long seed, BlockPos corner, boolean worn) {
        this.seed = seed;
        this.corner = corner;
        this.worn = worn;
    }

    public Map<BlockPos, BlockState> cells() {
        return cells;
    }

    /** A roll of the seed for the room as a whole. */
    double roll(int salt) {
        return CityState.roll(seed, corner.getX(), corner.getY(), corner.getZ(), salt);
    }

    /** One for a cell of it. */
    double roll(int x, int y, int z, int salt) {
        return CityState.roll(seed ^ corner.asLong(), x, y, z, salt);
    }

    /** What is drawn at a cell; null: nothing, whatever is there stays. */
    @Nullable
    BlockState at(int x, int y, int z) {
        return cells.get(new BlockPos(x, y, z));
    }

    /** All that stands in {@code b} belongs to the way through the room. */
    void way(net.minecraft.world.level.levelgen.structure.BoundingBox b) {
        for (BlockPos q : BlockPos.betweenClosed(b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ())) if (solid(q.getX(), q.getY(), q.getZ())) way.add(q.immutable());
    }

    boolean solid(int x, int y, int z) {
        BlockState s = at(x, y, z);
        return s != null && !s.isAir();
    }

    void set(int x, int y, int z, BlockState s) {
        cells.put(new BlockPos(x, y, z), s);
    }

    void fill(int x0, int y0, int z0, int x1, int y1, int z1, BlockState s) {
        for (int y = y0; y <= y1; y++) for (int z = z0; z <= z1; z++) for (int x = x0; x <= x1; x++) set(x, y, z, s);
    }

    /** The four sides of a box, one thick. */
    void walls(int x0, int y0, int z0, int x1, int y1, int z1, BlockState s) {
        fill(x0, y0, z0, x1, y1, z0, s);
        fill(x0, y0, z1, x1, y1, z1, s);
        fill(x0, y0, z0, x0, y1, z1, s);
        fill(x1, y0, z0, x1, y1, z1, s);
    }

    void up(int x, int y0, int y1, int z, BlockState s) {
        fill(x, y0, z, x, y1, z, s);
    }

    /** A ring of eaves: upside-down stairs whose backs are to the box they run round. */
    void eaves(int x0, int y, int z0, int x1, int z1) {
        for (int x = x0; x <= x1; x++) {
            set(x, y, z0, eave(Direction.SOUTH));
            set(x, y, z1, eave(Direction.NORTH));
        }
        for (int z = z0 + 1; z < z1; z++) {
            set(x0, y, z, eave(Direction.EAST));
            set(x1, y, z, eave(Direction.WEST));
        }
    }

    // ---- blocks ----

    static BlockState eave(Direction high) {
        return stairs(high).setValue(StairBlock.HALF, Half.TOP);
    }

    static BlockState stairs(Direction high) {
        return Blocks.PURPUR_STAIRS.defaultBlockState().setValue(StairBlock.FACING, high);
    }

    static BlockState brickStairs(Direction high) {
        return Blocks.END_STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, high);
    }

    static BlockState slab(boolean top) {
        return Blocks.PURPUR_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, top ? SlabType.TOP : SlabType.BOTTOM);
    }

    static BlockState brickSlab(boolean top) {
        return Blocks.END_STONE_BRICK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, top ? SlabType.TOP : SlabType.BOTTOM);
    }

    static BlockState pillar(Direction.Axis along) {
        return Blocks.PURPUR_PILLAR.defaultBlockState().setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, along);
    }

    static BlockState pillar() {
        return pillar(Direction.Axis.Y);
    }

    static BlockState chain(Direction.Axis along) {
        return Blocks.CHAIN.defaultBlockState().setValue(ChainBlock.AXIS, along);
    }

    static BlockState rod(Direction out) {
        return Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, out);
    }

    static BlockState of(net.neoforged.neoforge.registries.DeferredBlock<? extends Block> b) {
        return b.get().defaultBlockState();
    }

    static BlockState chest(Direction facing) {
        return Blocks.CHEST.defaultBlockState().setValue(net.minecraft.world.level.block.ChestBlock.FACING, facing);
    }

    // ---- what hangs and what stands ----

    /** How a small thing is held: 1 it stands on what is below, -1 it hangs from what is above, 0 it is stone that holds itself. */
    static int held(BlockState s) {
        if (s.is(Blocks.CHAIN)) return s.getValue(ChainBlock.AXIS) == Direction.Axis.Y ? -1 : 0;
        if (s.is(Blocks.END_ROD)) return s.getValue(EndRodBlock.FACING) == Direction.UP ? 1 : s.getValue(EndRodBlock.FACING) == Direction.DOWN ? -1 : 0;
        if (s.is(io.github.rowena151.endoverhaul.registry.ModEndStone.FIRST_URN.get()) || s.is(io.github.rowena151.endoverhaul.registry.ModWorldgen.TENDRIL_MAT.get())) return 1;
        return 0;
    }

    /** Whether it is held by something else: a chain, a lamp, an urn, a bale. */
    public static boolean small(BlockState s) {
        return held(s) != 0 || !leans(s).isEmpty();
    }

    /** What a lying chain or a rod on a wall leans on; empty for everything else. */
    static java.util.List<Direction> leans(BlockState s) {
        if (s.is(Blocks.END_ROD) && s.getValue(EndRodBlock.FACING).getAxis().isHorizontal()) return java.util.List.of(s.getValue(EndRodBlock.FACING).getOpposite());
        if (s.is(Blocks.CHAIN) && s.getValue(ChainBlock.AXIS).isHorizontal()) return java.util.List.of(Direction.fromAxisAndDirection(s.getValue(ChainBlock.AXIS), Direction.AxisDirection.POSITIVE),
                Direction.fromAxisAndDirection(s.getValue(ChainBlock.AXIS), Direction.AxisDirection.NEGATIVE));
        return java.util.List.of();
    }

    /**
     * What of {@code among} hangs in the air once the stone round it is gone: chains, lamps, urns and bales whose hold {@code has}
     * no block any more. Asked again and again until nothing more comes down, so a string of chain goes whole.
     */
    public static Set<BlockPos> loose(Set<BlockPos> among, java.util.function.Function<BlockPos, BlockState> has) {
        Set<BlockPos> down = new LinkedHashSet<>();
        for (boolean again = true; again; ) {
            again = false;
            for (BlockPos p : among) {
                if (down.contains(p)) continue;
                BlockState s = has.apply(p);
                int h = held(s);
                var leans = leans(s);
                boolean gone = h != 0 ? none(p.relative(h > 0 ? Direction.DOWN : Direction.UP), down, has)
                        : !leans.isEmpty() && leans.stream().anyMatch(d -> none(p.relative(d), down, has));
                if (gone) again |= down.add(p);
            }
        }
        return down;
    }

    private static boolean none(BlockPos p, Set<BlockPos> down, java.util.function.Function<BlockPos, BlockState> has) {
        return down.contains(p) || has.apply(p).isAir();
    }
}
