package io.github.rowena151.endoverhaul.city;

import io.github.rowena151.endoverhaul.registry.ModCities;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * What happens after a Decaying City's stone has worn (see {@link CityRuin}): what lost its support follows it down,
 * what fell lies in heaps on the floor below, and where light gets in the End's plants have taken the floors and
 * hang from the broken ceilings. Works on a plain map of one piece's blocks (generation) or one chunk's slice of a
 * piece (runtime decay), with every roll seeded from the world seed and the position. No level access: thread safe.
 */
public final class CitySettle {
    private CitySettle() {}

    /** Shares for one settle: how much sags, how much of what fell is left lying, how overgrown. */
    public record Params(long seed, int baseY, double sag, double debris, double overgrowth) {}

    private static final BlockState AIR = Blocks.AIR.defaultBlockState();

    /** Purpur in any shape, whole or crumbled, and a Domain City's amethyst pillars: what decays and falls. */
    public static boolean decayable(BlockState s) {
        return s.is(Blocks.PURPUR_BLOCK) || s.is(Blocks.PURPUR_PILLAR) || s.is(Blocks.PURPUR_STAIRS) || s.is(Blocks.PURPUR_SLAB)
                || s.is(Blocks.AMETHYST_BLOCK) || ModCities.isCrumbled(s);
    }

    /** What may go when it is left hanging in the air: the city's stone and its lights, never furniture. */
    private static boolean cosmetic(BlockState s) {
        return decayable(s) || s.is(Blocks.END_ROD) || s.is(Blocks.END_STONE_BRICKS) || s.is(Blocks.END_STONE_BRICK_STAIRS)
                || s.is(Blocks.END_STONE_BRICK_SLAB) || s.is(io.github.rowena151.endoverhaul.registry.ModEndStone.CHISELED_END_STONE_BRICKS.get())
                || s.is(Blocks.OBSIDIAN) || s.is(Blocks.CRYING_OBSIDIAN)
                || s.is(Blocks.MAGENTA_STAINED_GLASS) || s.is(Blocks.MAGENTA_STAINED_GLASS_PANE)
                || s.is(Blocks.PURPLE_STAINED_GLASS) || s.is(Blocks.PURPLE_STAINED_GLASS_PANE) || s.is(Blocks.SCULK_VEIN)
                || s.is(ModCities.FRAGMENT_RUBBLE.get());
    }

    /** Driftvine, as it grows from a ruin's broken ceilings. */
    static boolean vine(BlockState s) {
        return s.is(io.github.rowena151.endoverhaul.registry.ModChorus.DRIFTVINE.get()) || s.is(io.github.rowena151.endoverhaul.registry.ModChorus.DRIFTVINE_PLANT.get());
    }

    /** What a city is built of (its stone, lights, banners and ladders), as against the land it stands on. */
    public static boolean built(BlockState s) {
        return cosmetic(s) || s.is(net.minecraft.tags.BlockTags.BANNERS) || s.getBlock() instanceof net.minecraft.world.level.block.LadderBlock;
    }

    private static boolean solid(BlockState s) {
        return !s.isAir() && s.getFluidState().isEmpty();
    }

    /** A whole block to land or grow on. */
    private static boolean fullBlock(BlockState s) {
        return solid(s) && s.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
    }

    private static boolean floorStone(BlockState s) {
        return fullBlock(s) && (decayable(s) || FirstGrowth.stone(s) || s.is(Blocks.END_STONE));
    }

    private static double roll(Params p, BlockPos q, int salt) {
        return CityState.roll(p.seed(), q.getX(), q.getY(), q.getZ(), salt);
    }

    /**
     * Settles {@code blocks} in place. {@code removed} holds the positions decay just emptied (it grows as more falls);
     * {@code protect} the positions nothing may touch (furniture, what it stands on, the altar's spot). The region is
     * the box round every key; what touches its sides may lean on stone beyond it and is never taken as hanging.
     */
    public static void settle(Map<BlockPos, BlockState> blocks, Set<BlockPos> removed, Set<BlockPos> protect, Params p) {
        settle(blocks, removed, protect, p, null);
    }

    /**
     * Where something falling out of the bottom of the region lands: the open spot over solid ground under (x, y, z),
     * or null where it can't be told (another chunk) or it falls into the void.
     */
    @FunctionalInterface
    public interface Ground {
        @javax.annotation.Nullable
        BlockPos land(int x, int y, int z);
    }

    /** As {@link #settle(Map, Set, Set, Params)}; what falls out of the region lands on {@code ground} (heaps round a tower's foot), and is added to {@code blocks}. */
    public static void settle(Map<BlockPos, BlockState> blocks, Set<BlockPos> removed, Set<BlockPos> protect, Params p, @javax.annotation.Nullable Ground ground) {
        if (blocks.isEmpty()) return;
        int[] box = bounds(blocks.keySet());
        if (p.sag() > 0) sag(blocks, removed, protect, p);
        hanging(blocks, removed, protect, box);
        if (p.debris() > 0) debris(blocks, removed, protect, p, ground);
        if (p.overgrowth() > 0) overgrow(blocks, removed, protect, p, box[4]);
    }

    private static int[] bounds(Set<BlockPos> keys) {
        int[] b = {Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE};
        for (BlockPos q : keys) {
            b[0] = Math.min(b[0], q.getX());
            b[1] = Math.min(b[1], q.getY());
            b[2] = Math.min(b[2], q.getZ());
            b[3] = Math.max(b[3], q.getX());
            b[4] = Math.max(b[4], q.getY());
            b[5] = Math.max(b[5], q.getZ());
        }
        return b;
    }

    /** Stone over a hole follows it down, the weaker (higher, more ruined, trim) the likelier, so breaches open like fallen masonry. */
    private static void sag(Map<BlockPos, BlockState> blocks, Set<BlockPos> removed, Set<BlockPos> protect, Params p) {
        List<BlockPos> order = new ArrayList<>(removed);
        order.sort(Comparator.comparingInt(BlockPos::getY));
        ArrayDeque<BlockPos> queue = new ArrayDeque<>(order);
        while (!queue.isEmpty()) {
            BlockPos q = queue.poll().above();
            BlockState s = blocks.get(q);
            if (s == null || !decayable(s) || protect.contains(q) || removed.contains(q)) continue;
            double w = CityRuin.wear(p.seed(), p.baseY(), q.getX(), q.getY(), q.getZ());
            double chance = p.sag() * (0.3 + 0.7 * Math.min(1.2, w)) + (s.getBlock() instanceof SlabBlock || s.getBlock() instanceof StairBlock ? 0.3 : 0);
            if (roll(p, q, 31) >= chance) continue;
            blocks.put(q, AIR);
            removed.add(q);
            queue.add(q);
        }
    }

    /**
     * Small clumps left with no hold on anything (a lintel whose wall fell, a lamp on a lost ceiling) come down: a
     * connected clump of the city's stone and lights that touches neither the region's sides nor anything else.
     */
    private static void hanging(Map<BlockPos, BlockState> blocks, Set<BlockPos> removed, Set<BlockPos> protect, int[] box) {
        Set<BlockPos> seen = new HashSet<>();
        for (var e : blocks.entrySet()) {
            BlockPos start = e.getKey();
            if (seen.contains(start) || !solid(e.getValue())) continue;
            List<BlockPos> clump = new ArrayList<>();
            // Only what decay laid bare: a clump held by a neighbouring piece (blocks this map doesn't hold) and untouched by decay stays.
            boolean anchored = false, bared = false;
            ArrayDeque<BlockPos> queue = new ArrayDeque<>();
            queue.add(start);
            seen.add(start);
            while (!queue.isEmpty()) {
                BlockPos q = queue.poll();
                clump.add(q);
                BlockState s = blocks.get(q);
                if (!cosmetic(s) || protect.contains(q) || clump.size() > 64) anchored = true;
                if (q.getX() == box[0] || q.getY() == box[1] || q.getZ() == box[2] || q.getX() == box[3] || q.getY() == box[4] || q.getZ() == box[5]) anchored = true;
                for (Direction d : Direction.values()) {
                    BlockPos n = q.relative(d);
                    if (removed.contains(n)) bared = true;
                    BlockState ns = blocks.get(n);
                    if (ns == null || !solid(ns) || !seen.add(n)) continue;
                    queue.add(n);
                }
            }
            if (anchored || !bared) continue;
            for (BlockPos q : clump) {
                if (decayable(blocks.get(q))) removed.add(q);
                blocks.put(q, AIR);
            }
        }
    }

    /** What fell lies where it landed: heaps of Crumbled Purpur, slabs and stairs, with Fragment Rubble, under each hole. */
    private static void debris(Map<BlockPos, BlockState> blocks, Set<BlockPos> removed, Set<BlockPos> protect, Params p, @javax.annotation.Nullable Ground ground) {
        Map<BlockPos, Integer> landed = new HashMap<>(), outside = new HashMap<>();
        for (BlockPos q : removed) {
            BlockPos at = fall(blocks, q), column = q;
            // A wall's stone, held up by the wall under it, tumbles off to one side or the other.
            if (at == q || (at != null && removed.contains(at))) {
                int turn = (int) (roll(p, q, 36) * 4);
                BlockPos side = null;
                for (int i = 0; i < 4 && side == null; i++) {
                    BlockPos n = q.relative(Direction.from2DDataValue((turn + i) & 3));
                    if (!blocks.containsKey(n) || air(blocks, n) && !removed.contains(n)) side = n;
                }
                if (side == null) continue;
                if (!blocks.containsKey(side)) { // off the piece's side: onto the ground below, if it can be told
                    BlockPos g = ground == null ? null : ground.land(side.getX(), side.getY(), side.getZ());
                    if (g != null) outside.merge(g.immutable(), 1, Integer::sum);
                    continue;
                }
                at = fall(blocks, side);
                if (at != null && removed.contains(at)) continue;
                column = side;
            }
            if (at == null) { // out of the region's bottom: onto the ground, if it can be told
                BlockPos g = ground == null ? null : ground.land(column.getX(), bottom(blocks, column), column.getZ());
                if (g != null) outside.merge(g.immutable(), 1, Integer::sum);
                continue;
            }
            // Only onto a floor that was open before: what fell from a wall's top lands out of it, not back into its gap.
            if (removed.contains(at) || !blocks.get(at).isAir() || !fullBlock(blocks.get(at.below()))) continue;
            landed.merge(at.immutable(), 1, Integer::sum);
        }
        BlockState block = ModCities.CRUMBLED_PURPUR.get().defaultBlockState();
        BlockState slab = ModCities.CRUMBLED_PURPUR_SLAB.get().defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
        BlockState rubble = ModCities.FRAGMENT_RUBBLE.get().defaultBlockState();
        for (var e : outside.entrySet()) { // a skirt of fallen stone round the city's feet
            BlockPos at = e.getKey();
            if (blocks.containsKey(at)) continue;
            double a = Math.min(6, e.getValue()) * p.debris() * (0.6 + 0.8 * roll(p, at, 37));
            double r = roll(p, at, 38);
            if (a >= 2.2) blocks.put(at, r < 0.55 ? block : slab);
            else if (a >= 0.8) blocks.put(at, r < 0.5 ? slab : r < 0.75 ? stairs(p, at) : rubble);
        }
        List<Map.Entry<BlockPos, Integer>> heaps = new ArrayList<>(landed.entrySet());
        heaps.sort(Map.Entry.<BlockPos, Integer>comparingByValue().reversed().thenComparing(e -> e.getKey().asLong()));
        for (var heap : heaps) {
            BlockPos at = heap.getKey();
            if (protect.contains(at) || !air(blocks, at)) continue;
            double a = Math.min(12, heap.getValue()) * p.debris() * (0.6 + 0.8 * roll(p, at, 32));
            if (a >= 3.2) {
                // A heap: a block or a small stack of them (the more that fell here, the higher), capped with loose stone.
                int layers = a >= 7.5 ? 3 : a >= 4.6 ? 2 : 1;
                BlockPos up = at;
                for (int i = 0; i < layers; i++, up = up.above()) {
                    if (!air(blocks, up) || protect.contains(up)) break;
                    boolean last = i == layers - 1;
                    blocks.put(up, !last || layers == 1 ? block : roll(p, up, 33) < 0.35 ? rubble : roll(p, up, 39) < 0.5 ? slab : stairs(p, up));
                }
            } else if (a >= 1.5) blocks.put(at, roll(p, at, 33) < 0.6 ? slab : stairs(p, at));
            else if (a >= 0.75) {
                double r = roll(p, at, 33);
                if (r < 0.45) blocks.put(at, slab);
                else if (r < 0.75) blocks.put(at, rubble);
            }
            if (a < 2.2) continue;
            // The heap spreads: a skirt round it, two rings wide for a big one, sloping down away from its middle.
            int reach = a >= 4.6 ? 2 : 1;
            for (int dx = -reach; dx <= reach; dx++)
                for (int dz = -reach; dz <= reach; dz++) {
                    int ring = Math.max(Math.abs(dx), Math.abs(dz));
                    if (ring == 0) continue;
                    BlockPos n = at.offset(dx, 0, dz);
                    if (protect.contains(n) || !air(blocks, n) || !fullBlock(blocks.getOrDefault(n.below(), AIR))) continue;
                    double r = roll(p, n, 34);
                    if (ring == 1) {
                        if (a >= 4.6 && r < 0.2) blocks.put(n, block);
                        else if (r < 0.55) blocks.put(n, slab);
                        else if (r < 0.7) blocks.put(n, rubble);
                        else if (r < 0.78) blocks.put(n, stairs(p, n));
                    } else if (r < 0.3) blocks.put(n, slab);
                    else if (r < 0.38) blocks.put(n, rubble);
                }
        }
    }

    /**
     * The ground under (x, y, z) in a level, looked for only inside {@code box}: the open spot over the first whole,
     * dry block within a couple of dozen blocks down, or null (outside the box, over the void, or onto a plant or the like).
     */
    @javax.annotation.Nullable
    public static BlockPos ground(net.minecraft.world.level.LevelReader level, net.minecraft.world.level.levelgen.structure.BoundingBox box, int x, int y, int z) {
        BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos(x, y, z);
        if (!box.isInside(q) || !level.getBlockState(q).isAir()) return null;
        for (int i = 0; i < 24; i++) {
            q.move(Direction.DOWN);
            if (!box.isInside(q)) return null;
            BlockState s = level.getBlockState(q);
            if (s.isAir()) continue;
            // Only onto the land itself, never into the city's own rooms (another piece's floor, the altar's).
            boolean city = decayable(s) || FirstGrowth.stone(s) || s.is(Blocks.END_STONE_BRICKS) || s.is(Blocks.OBSIDIAN);
            return fullBlock(s) && !city ? q.above() : null;
        }
        return null;
    }

    /** The lowest open spot a block let go at {@code q} falls to; null if it falls out of the region's bottom. */
    @javax.annotation.Nullable
    private static BlockPos fall(Map<BlockPos, BlockState> blocks, BlockPos q) {
        BlockPos at = q;
        while (true) {
            BlockState s = blocks.get(at.below());
            if (s == null) return null;
            if (!s.isAir()) return at;
            at = at.below();
        }
    }

    /** The lowest y of the region's column under {@code q}. */
    private static int bottom(Map<BlockPos, BlockState> blocks, BlockPos q) {
        BlockPos at = q;
        while (blocks.containsKey(at.below())) at = at.below();
        return at.getY();
    }

    private static BlockState stairs(Params p, BlockPos at) {
        Direction facing = Direction.from2DDataValue((int) (roll(p, at, 35) * 4));
        return ModCities.CRUMBLED_PURPUR_STAIRS.get().defaultBlockState().setValue(StairBlock.FACING, facing);
    }

    private static boolean air(Map<BlockPos, BlockState> blocks, BlockPos q) {
        BlockState s = blocks.get(q);
        return s != null && s.isAir();
    }

    /**
     * Where light gets in (open to the sky over the piece, or beside a breach) Breath Moss and Chorus Litter have taken
     * the floor, a Grove Sprout here and there, and Driftvine hangs from the broken ceilings. More the more ruined.
     */
    private static void overgrow(Map<BlockPos, BlockState> blocks, Set<BlockPos> removed, Set<BlockPos> protect, Params p, int top) {
        Set<BlockPos> lit = new HashSet<>();
        for (BlockPos q : removed) {
            // Only a hole's edge lets light in: the inside of a fallen tower top is open sky, handled below.
            boolean edge = false;
            for (Direction d : Direction.values()) edge |= solid(blocks.getOrDefault(q.relative(d), AIR));
            if (edge) for (BlockPos n : BlockPos.betweenClosed(q.offset(-2, -3, -2), q.offset(2, 1, 2))) lit.add(n.immutable());
        }
        Map<Long, Integer> roof = new HashMap<>();
        for (var e : blocks.entrySet())
            if (solid(e.getValue())) roof.merge(colKey(e.getKey()), e.getKey().getY(), Math::max);
        BlockState moss = io.github.rowena151.endoverhaul.registry.ModGround.BREATH_MOSS_CARPET.get().defaultBlockState();
        BlockState mossBlock = io.github.rowena151.endoverhaul.registry.ModBloom.BREATH_MOSS.get().defaultBlockState();
        BlockState sprout = io.github.rowena151.endoverhaul.registry.ModBloom.GROVE_SPROUT.get().defaultBlockState();
        BlockState litter = io.github.rowena151.endoverhaul.registry.ModChorusWood.CHORUS_LITTER.get().defaultBlockState();
        BlockState vine = io.github.rowena151.endoverhaul.registry.ModChorus.DRIFTVINE.get().defaultBlockState();
        BlockState vinePlant = io.github.rowena151.endoverhaul.registry.ModChorus.DRIFTVINE_PLANT.get().defaultBlockState();
        List<BlockPos> open = new ArrayList<>();
        for (var e : blocks.entrySet()) if (e.getValue().isAir()) open.add(e.getKey());
        open.sort(Comparator.comparingLong(BlockPos::asLong)); // a fixed order: the vines below claim cells
        for (BlockPos q : open) {
            if (protect.contains(q) || !air(blocks, q)) continue;
            // Open to the sky: nothing over it in the piece, and near the piece's top (a floor deep inside is under the next piece).
            boolean sky = q.getY() > roof.getOrDefault(colKey(q), Integer.MIN_VALUE) && q.getY() >= top - 2;
            if (!sky && !lit.contains(q)) continue;
            double w = Math.min(1.2, CityRuin.wear(p.seed(), p.baseY(), q.getX(), q.getY(), q.getZ()));
            BlockPos down = q.below();
            BlockState below = blocks.get(down);
            if (below != null && floorStone(below)) {
                if (CityRuin.patch(p.seed(), q.getX(), q.getY(), q.getZ(), 4.5, p.overgrowth() * 0.75 * (0.35 + w), 40)) {
                    double r = roll(p, q, 41);
                    if (r < 0.14 && decayable(below) && !protect.contains(down)) {
                        blocks.put(down, mossBlock);
                        if (r < 0.07) blocks.put(q, sprout);
                    } else blocks.put(q, moss);
                } else if (CityRuin.patch(p.seed(), q.getX(), q.getY(), q.getZ(), 3.0, p.overgrowth() * 0.35 * (0.35 + w), 42)) blocks.put(q, litter);
                continue;
            }
            BlockState above = blocks.get(q.above());
            if (above == null || !fullBlock(above) || !lit.contains(q)) continue;
            if (!CityRuin.patch(p.seed(), q.getX(), q.getY(), q.getZ(), 3.0, p.overgrowth() * 0.9 * w, 44)) continue;
            int length = 1 + (int) (roll(p, q, 45) * 4);
            BlockPos at = q;
            List<BlockPos> run = new ArrayList<>();
            for (int i = 0; i < length && air(blocks, at) && !protect.contains(at); i++, at = at.below()) run.add(at);
            for (int i = 0; i < run.size(); i++) blocks.put(run.get(i), i == run.size() - 1 ? vine : vinePlant);
        }
    }

    private static long colKey(BlockPos q) {
        return ((long) q.getX() << 32) ^ (q.getZ() & 0xFFFFFFFFL);
    }
}
