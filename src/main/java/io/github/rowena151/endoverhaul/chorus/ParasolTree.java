package io.github.rowena151.endoverhaul.chorus;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.GroveConfig;
import io.github.rowena151.endoverhaul.registry.ModChorusWood;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Parasol (Rowen's pick, 2026-12-22, from four mock-ups): bent or straight Pith trunks whose thin limbs step out and
 * up to broad flat tiers of Chorus Fronds, a few in bloom, with a little Driftvine at the rims. Three builds:
 * {@link #slim} (one-wide, leaning), {@link #great} (straight, over an amethyst geode) and {@link #elder} (the pocket's
 * landmark). A slim or great tree reaches at most 13 blocks from its trunk and an Elder 15 (at the config's largest), so world gen may grow them
 * from anywhere in a chunk (the Elder from its middle). Never cuts into anything but air, plants and other crowns.
 */
public final class ParasolTree {
    private ParasolTree() {}

    /** Most blocks a slim or great tree (lean, limb and crown) and an Elder reach sideways. */
    public static final int REACH = 13, ELDER_REACH = 15;
    /** No tree of any shape stands taller than this, whatever the config says. */
    static final int TALLEST = 64;

    private static BlockState pith() {
        return ModChorusWood.CHORUS_PITH.get().defaultBlockState();
    }

    private static int between(RandomSource r, int lo, int hi) {
        return lo + r.nextInt(Math.max(1, hi - lo + 1));
    }

    /** Whether the trunk's column has {@code height} blocks of room over {@code base}, and one more. */
    private static boolean room(LevelAccessor level, BlockPos base, int height) {
        for (int dy = 1; dy <= height; dy++) if (!ChorusTreeFeature.open(level.getBlockState(base.above(dy)))) return false;
        return true;
    }

    private static void wood(LevelAccessor level, BlockPos at, BlockState s) {
        if (ChorusTreeFeature.trunkSpace(level.getBlockState(at))) level.setBlock(at, s, 2);
    }

    /** The slim Parasol: a one-wide trunk that leans over as it rises, two or three limbs at its top, a crown on each. */
    public static boolean slim(LevelAccessor level, BlockPos base, RandomSource r, ChorusType type) {
        int h = between(r, GroveConfig.slimTrunkMin(), GroveConfig.slimTrunkMax());
        if (!room(level, base, h + 2)) return false;
        double a0 = r.nextDouble() * Mth.TWO_PI, lx = Math.cos(a0), lz = Math.sin(a0), lean = GroveConfig.slimLean();
        BlockState pith = pith();
        if (level.getBlockState(base).is(Blocks.END_STONE)) level.setBlock(base, pith, 2);
        int cx = 0, cz = 0;
        for (int i = 0; i < h; i++) {
            double t = Math.sin(Math.min(i * 2.6 / h, Mth.HALF_PI)) * lean;
            int x = (int) Math.round(lx * t), z = (int) Math.round(lz * t);
            // One sideways step a layer, on wood already there, so the trunk stays joined and never looks snapped.
            if (x != cx) z = cz;
            if (x != cx || z != cz) wood(level, base.offset(x, i - 1, z), pith);
            cx = x;
            cz = z;
            wood(level, base.offset(cx, i, cz), pith);
        }
        ChorusTreeFeature.fillUnder(level, base, 0, pith);
        roots(level, base, r, 1, 3);
        limbs(level, base.offset(cx, h - 1, cz), r, type, between(r, GroveConfig.limbsMin(), GroveConfig.limbsMax()), a0 + 3.6, GroveConfig.limbReachMin(), GroveConfig.limbReachMax(), false);
        ChorusTreeFeature.litter(level, base, r, type, 5, EndOverhaulConfig.treeLitter() / 2);
        return true;
    }

    /**
     * The great Parasol, {@code height} tall (ground to its topmost Pith): a cross-shaped trunk round the geode, then a
     * one-wide leader up through a crown of its own; with {@code crown} limbs and their crowns too.
     */
    public static boolean great(LevelAccessor level, BlockPos base, RandomSource r, int height, boolean crown, ChorusType type) {
        if (!room(level, base, height + 1)) return false;
        int core = ChorusTreeFeature.coreHeight(height);
        BlockState pith = pith();
        for (int dy = 0; dy < height; dy++) {
            int reach = dy == 0 ? 2 : dy <= core ? 1 : 0;
            layer(level, base, dy, reach, core, pith, r);
        }
        seam(level, base, r);
        ChorusTreeFeature.fillUnder(level, base, 2, pith);
        if (!crown) return true;
        roots(level, base, r, 2, 4);
        BlockPos top = base.above(height - 1);
        limbs(level, top.below(3), r, type, between(r, GroveConfig.limbsMin(), GroveConfig.limbsMax()), r.nextDouble() * Mth.TWO_PI, GroveConfig.limbReachMin(), GroveConfig.limbReachMax(), false);
        crown(level, top.below(), r, type, GroveConfig.crownRadiusMax());
        openTop(level, top);
        ChorusTreeFeature.litter(level, base, r, type, 6, EndOverhaulConfig.treeLitter());
        return true;
    }

    /** The Elder Pith, {@code height} tall: a flared foot round the geode, a two-wide trunk, five long limbs and a wide crown over them all. */
    public static boolean elder(LevelAccessor level, BlockPos base, RandomSource r, int height, ChorusType type) {
        if (!room(level, base, height + 1)) return false;
        int core = Math.min(EndOverhaulConfig.treeCoreHeight() + 1, Math.max(3, height / 3));
        BlockState pith = pith();
        for (int dy = 0; dy < height; dy++) {
            int reach = dy == 0 ? 8 : dy == 1 ? 5 : dy <= core ? 2 : 0;
            layer(level, base, dy, reach, core, pith, r);
            if (dy > core && dy < height - 1)
                for (int k = 1; k < 4; k++) wood(level, base.offset(k & 1, dy, k >> 1), pith);
        }
        // Buttresses of uneven height up the 3x3, so the foot narrows into the trunk.
        for (Direction d : Direction.Plane.HORIZONTAL)
            for (int side = -1; side <= 1; side++) {
                BlockPos foot = base.relative(d, 2).relative(d.getClockWise(), side);
                for (int dy = 1, up = 1 + r.nextInt(4); dy <= up; dy++) wood(level, foot.above(dy), pith);
            }
        seam(level, base, r);
        ChorusTreeFeature.fillUnder(level, base, 8, pith);
        roots(level, base, r, 3, 4);
        limbs(level, base.above(height - 9), r, type, GroveConfig.elderLimbs(), r.nextDouble() * Mth.TWO_PI, GroveConfig.elderLimbReachMin(), GroveConfig.elderLimbReachMax(), true);
        crown(level, base.above(height - 2), r, type, GroveConfig.elderTopRadius());
        openTop(level, base.above(height - 1));
        ChorusTreeFeature.litter(level, base, r, type, 7, EndOverhaulConfig.treeLitter() * 2);
        return true;
    }

    /** One trunk layer out to {@code reach} (squared), with the geode up its middle: amethyst floor and roof, a cluster, a hollow. */
    private static void layer(LevelAccessor level, BlockPos base, int dy, int reach, int core, BlockState pith, RandomSource r) {
        for (int dx = -2; dx <= 2; dx++)
            for (int dz = -2; dz <= 2; dz++) {
                int d2 = dx * dx + dz * dz;
                if (d2 > reach) continue;
                BlockState s = pith;
                if (dy >= 1 && dy <= core) {
                    if (d2 == 0) s = dy == 1 || dy == core ? Blocks.AMETHYST_BLOCK.defaultBlockState()
                            : dy == 2 ? Blocks.AMETHYST_CLUSTER.defaultBlockState().setValue(AmethystClusterBlock.FACING, Direction.UP) : Blocks.AIR.defaultBlockState();
                    else if (d2 == 1 && dy > 1 && dy < core && r.nextDouble() < EndOverhaulConfig.treeBuddingChance()) s = Blocks.BUDDING_AMETHYST.defaultBlockState();
                }
                BlockPos at = base.offset(dx, dy, dz);
                BlockState cur = level.getBlockState(at);
                if (ChorusTreeFeature.trunkSpace(cur) || dy == 0 && cur.is(Blocks.END_STONE)) level.setBlock(at, s, 2);
            }
    }

    /** At least one budding wall faces the hollow, so a geode tree is always a renewable seam. */
    private static void seam(LevelAccessor level, BlockPos base, RandomSource r) {
        level.setBlock(base.above(2).relative(Direction.Plane.HORIZONTAL.getRandomDirection(r)), Blocks.BUDDING_AMETHYST.defaultBlockState(), 2);
    }

    /** Pith roots lying out from the foot from {@code from} blocks off, on most sides, where there is ground to lie on. */
    private static void roots(LevelAccessor level, BlockPos base, RandomSource r, int from, int sides) {
        List<Direction> dirs = new ArrayList<>(Direction.Plane.HORIZONTAL.stream().toList());
        net.minecraft.Util.shuffle(dirs, r);
        for (Direction d : dirs.subList(0, Math.min(sides, dirs.size())))
            for (int k = from; k <= from + 1; k++) {
                BlockPos root = base.relative(d, k);
                if (k > from && r.nextInt(5) < 2) break;
                if (!ChorusTreeFeature.trunkSpace(level.getBlockState(root)) || ChorusTreeFeature.open(level.getBlockState(root.below()))) break;
                level.setBlock(root, k == 1 ? pith() : pith().setValue(RotatedPillarBlock.AXIS, d.getAxis()), 2);
            }
    }

    /** {@code n} limbs spread round the trunk at {@code top}, every other one a little lower, each ending under a crown. */
    private static void limbs(LevelAccessor level, BlockPos top, RandomSource r, ChorusType type, int n, double a0, int reachMin, int reachMax, boolean elder) {
        List<BlockPos> thin = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            double a = a0 + i * Mth.TWO_PI / n + r.nextDouble() * 0.5, rise = elder ? 0.6 + r.nextInt(6) * 0.1 : 0.8;
            BlockPos start = top.below(i % 2 == 0 ? 0 : between(r, 2, elder ? 5 : 3));
            BlockPos tip = limb(level, start, Math.cos(a), Math.sin(a), between(r, reachMin, reachMax), rise, elder, thin);
            if (tip.distManhattan(start) < 2) continue; // walled in at once
            BlockPos up = tip.above();
            if (ChorusTreeFeature.trunkSpace(level.getBlockState(up))) put(level, up, Direction.Axis.Y, elder, thin);
            crown(level, up.above(), r, type, elder ? between(r, GroveConfig.elderCrownRadiusMin(), GroveConfig.elderCrownRadiusMax())
                    : between(r, GroveConfig.crownRadiusMin(), GroveConfig.crownRadiusMax()));
        }
        // The arms last, once everything a limb may join stands.
        for (BlockPos p : thin) {
            BlockState s = level.getBlockState(p);
            if (s.getBlock() instanceof PithLimbBlock) level.setBlock(p, PithLimbBlock.joined(level, p, s), 2);
        }
    }

    /** One limb from {@code from} toward (dx, dz), rising {@code rise} a block, one face-joined step at a time; stops at anything solid. Returns its last block. */
    private static BlockPos limb(LevelAccessor level, BlockPos from, double dx, double dz, int len, double rise, boolean elder, List<BlockPos> thin) {
        BlockPos at = from;
        for (int i = 1; i <= len; i++) {
            BlockPos want = from.offset((int) Math.round(dx * i), (int) Math.round(rise * i), (int) Math.round(dz * i));
            while (!at.equals(want)) {
                Direction d = at.getX() != want.getX() ? want.getX() > at.getX() ? Direction.EAST : Direction.WEST
                        : at.getZ() != want.getZ() ? want.getZ() > at.getZ() ? Direction.SOUTH : Direction.NORTH
                        : want.getY() > at.getY() ? Direction.UP : Direction.DOWN;
                BlockPos next = at.relative(d);
                BlockState cur = level.getBlockState(next);
                boolean own = cur.is(ModChorusWood.CHORUS_PITH.get()) || cur.is(ModChorusWood.PITH_LIMB.get());
                if (!own && !ChorusTreeFeature.trunkSpace(cur)) return at;
                if (!own) put(level, next, d.getAxis(), elder, thin);
                at = next;
            }
        }
        return at;
    }

    private static void put(LevelAccessor level, BlockPos at, Direction.Axis axis, boolean elder, List<BlockPos> thin) {
        if (elder) level.setBlock(at, pith().setValue(RotatedPillarBlock.AXIS, axis), 2);
        else {
            level.setBlock(at, ModChorusWood.PITH_LIMB.get().defaultBlockState(), 2);
            thin.add(at);
        }
    }

    /**
     * A crown: a flat, uneven disk of fronds about {@code radius} across from {@code at}, a smaller tier on top of it, a
     * ragged rim hanging one lower and Driftvine under some of the rim. Fills only air; Pith already there shows through.
     */
    static void crown(LevelAccessor level, BlockPos at, RandomSource r, ChorusType type, int radius) {
        BlockState frond = ModChorusWood.CHORUS_FRONDS.get().defaultBlockState().setValue(ChorusFrondsBlock.TYPE, type), bloom = frond.setValue(ChorusFrondsBlock.BLOOM, true);
        double p1 = r.nextDouble() * 6, p2 = r.nextDouble() * 6, under = GroveConfig.crownBloom(), over = GroveConfig.crownTopBloom();
        double inset = radius >= 6 ? 2.4 : 1.9;
        List<BlockPos> hangers = new ArrayList<>();
        for (int a = -radius - 1; a <= radius + 1; a++)
            for (int b = -radius - 1; b <= radius + 1; b++) {
                double d = Math.sqrt(a * a + b * b), ang = Math.atan2(b, a);
                double edge = radius + 0.45 * Math.sin(ang * 3 + p1) + 0.35 * Math.sin(ang * 5 + p2);
                if (d > edge) continue;
                BlockPos q = at.offset(a, 0, b);
                fill(level, q, r.nextDouble() < under ? bloom : frond);
                if (d > edge - 1.15 && r.nextDouble() < GroveConfig.crownRim() && fill(level, q.below(), frond) && r.nextDouble() < GroveConfig.crownVine())
                    hangers.add(q.below());
                if (d <= edge - inset && radius > 2) fill(level, q.above(), r.nextDouble() < over ? bloom : frond);
            }
        for (BlockPos q : hangers) Driftvine.hang(level, q, 1 + r.nextInt(EndOverhaulConfig.treeVineLength()), r);
    }

    /**
     * Clears whatever a limb's crown laid over the trunk's {@code top}: Wyrms lay their egg there (WyrmNests.nestSpot).
     * Fronds that hung on by the cleared ones alone go with them, so nothing is left floating.
     */
    private static void openTop(LevelAccessor level, BlockPos top) {
        for (BlockPos p : new BlockPos[] {top.above(2), top.above()}) {
            if (!ChorusTreeFeature.overhead(level.getBlockState(p))) continue;
            clear(level, p);
            for (Direction d : Direction.values()) stranded(level, p.relative(d)).forEach(q -> clear(level, q));
        }
    }

    /** Clears what a small crown round {@code at} left hanging on nothing: its uneven edge may keep a corner and drop the blocks that held it. */
    static void trim(LevelAccessor level, BlockPos at, int radius) {
        int n = radius + 1;
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-n, -1, -n), at.offset(n, 0, n))) stranded(level, p.immutable()).forEach(q -> clear(level, q));
    }

    /** Most blocks a scrap of crown cut off by {@link #openTop} or {@link #trim} can hold; anything larger is a crown. */
    private static final int SCRAP = 8;

    /** The fronds and vines joined to {@code from}, if they are a scrap that touches no wood; otherwise none. */
    private static Set<BlockPos> stranded(LevelAccessor level, BlockPos from) {
        if (!ChorusTreeFeature.overhead(level.getBlockState(from))) return Set.of();
        Set<BlockPos> scrap = new LinkedHashSet<>(Set.of(from));
        Deque<BlockPos> todo = new ArrayDeque<>(scrap);
        while (!todo.isEmpty()) {
            BlockPos at = todo.poll();
            BlockState s = level.getBlockState(at);
            if (s.is(ModChorusWood.PITH_LIMB.get()) || s.is(ModChorusWood.CHORUS_PITH.get()) || scrap.size() > SCRAP) return Set.of();
            for (Direction d : Direction.values()) {
                BlockPos o = at.relative(d);
                BlockState next = level.getBlockState(o);
                if ((ChorusTreeFeature.overhead(next) || next.is(ModChorusWood.CHORUS_PITH.get())) && scrap.add(o)) todo.add(o);
            }
        }
        return scrap.size() > SCRAP ? Set.of() : scrap;
    }

    private static void clear(LevelAccessor level, BlockPos at) {
        level.setBlock(at, Blocks.AIR.defaultBlockState(), 2);
        rejoin(level, at);
    }

    private static boolean fill(LevelAccessor level, BlockPos at, BlockState s) {
        if (!level.isEmptyBlock(at) || !level.setBlock(at, s, 2)) return false;
        rejoin(level, at);
        return true;
    }

    /** World gen sends no shape updates, so the limbs beside a changed block (this tree's or a neighbour's) fix their arms here. */
    private static void rejoin(LevelAccessor level, BlockPos at) {
        for (Direction d : Direction.values()) {
            BlockPos p = at.relative(d);
            BlockState limb = level.getBlockState(p);
            if (limb.getBlock() instanceof PithLimbBlock) level.setBlock(p, PithLimbBlock.joined(level, p, limb), 2);
        }
    }
}
