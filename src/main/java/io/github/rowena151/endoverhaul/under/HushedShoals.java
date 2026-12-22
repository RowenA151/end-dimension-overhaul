package io.github.rowena151.endoverhaul.under;

import io.github.rowena151.endoverhaul.config.HushedConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModHoard;
import io.github.rowena151.endoverhaul.terrain.MossPatches;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.SculkShriekerBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The sculk of the Hushed Shoals (Rowen 2026-12-22: "parts of the underground dark biomes where there's more sculk used"):
 * patches over every open face of the slate, veins creeping past their edges, and catalysts, sensors and shriekers on the
 * tops. The shriekers only shriek: like a player's own, they never call a Warden (that belongs to the Ancient City). Writes only
 * the column it is given. Thread safe.
 */
public final class HushedShoals {
    private HushedShoals() {}

    private static final ConcurrentHashMap<Long, MossPatches> PATCHES = new ConcurrentHashMap<>();

    private static final ConcurrentHashMap<Long, MossPatches> STRETCHES = new ConcurrentHashMap<>();

    /** Whether column (x, z) of the deep layer lies in the Hushed Shoals. Pure: the seed and the config. */
    public static boolean in(ClusterLattice l, int x, int z) {
        double share = HushedConfig.share();
        if (share <= 0) return false;
        if (STRETCHES.size() > 8) STRETCHES.clear();
        return STRETCHES.computeIfAbsent(l.seed(), k -> new MossPatches(k ^ 0x5C41CL, share, HushedConfig.scale(), share)).mossed(x, z, 0);
    }

    static MossPatches patches(long seed) {
        if (PATCHES.size() > 8) PATCHES.clear();
        return PATCHES.computeIfAbsent(seed, k -> new MossPatches(k ^ 0x5C41CDEEL, HushedConfig.sculkCover(), HushedConfig.sculkPatchScale(), 0.95));
    }

    /** Whether rock block (x, y, z) lies in a sculk patch: a slice through one noise that turns with height, so walls get patches too. */
    private static boolean patch(MossPatches p, int x, int y, int z) {
        return p.mossed(x + y, z - y, 0);
    }

    /**
     * Grows sculk on column (x, z)'s slate from y {@code lo} to {@code hi}.
     */
    static boolean grow(WorldGenLevel level, MossPatches p, int x, int z, int lo, int hi, RandomSource r) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos(), n = new BlockPos.MutableBlockPos();
        boolean any = false;
        lo = Math.max(lo, level.getMinBuildHeight() + 1);
        for (int y = hi; y >= lo; y--) {
            if (!level.getBlockState(m.set(x, y, z)).is(ModGround.VOID_SLATE.get())) continue;
            boolean open = false;
            for (Direction d : Direction.values()) {
                // open to anything but rock, so what a neighbour chunk has already grown or hung there never changes the answer
                BlockState side = level.getBlockState(n.setWithOffset(m, d));
                open |= !DeepLayerFeature.slate(side) && !side.is(ModHoard.HOARD_CRYSTAL.get());
            }
            if (!open) continue;
            if (patch(p, x, y, z)) {
                boolean top = level.getBlockState(n.set(x, y + 1, z)).isAir();
                double roll = r.nextDouble();
                level.setBlock(m, (top && roll < HushedConfig.catalystChance() ? Blocks.SCULK_CATALYST : Blocks.SCULK).defaultBlockState(), Block.UPDATE_CLIENTS);
                any = true;
                if (!top) continue;
                roll -= HushedConfig.catalystChance();
                if (roll < 0) continue;
                if (roll < HushedConfig.sensorChance()) level.setBlock(n, Blocks.SCULK_SENSOR.defaultBlockState(), Block.UPDATE_CLIENTS);
                else if (roll < HushedConfig.sensorChance() + HushedConfig.shriekerChance())
                    level.setBlock(n, Blocks.SCULK_SHRIEKER.defaultBlockState().setValue(SculkShriekerBlock.CAN_SUMMON, false), Block.UPDATE_CLIENTS);
                continue;
            }
            // veins on the bare rock just past a patch: found from the patches' own maths, never from a neighbour chunk's blocks
            boolean edge = false;
            for (int k = -2; k <= 2 && !edge; k++) edge = patch(p, x + k, y, z) || patch(p, x, y, z + k);
            if (!edge || r.nextDouble() >= HushedConfig.veinChance()) continue;
            for (Direction d : new Direction[] {Direction.UP, Direction.DOWN}) {
                if (!level.getBlockState(n.setWithOffset(m, d)).isAir()) continue;
                level.setBlock(n, Blocks.SCULK_VEIN.defaultBlockState().setValue(MultifaceBlock.getFaceProperty(d.getOpposite()), true), Block.UPDATE_CLIENTS);
                any = true;
            }
        }
        return any;
    }
}
