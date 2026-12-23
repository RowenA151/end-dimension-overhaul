package io.github.rowena151.endoverhaul.pathing;

import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;

/**
 * A small place nobody can walk to: the blocks one can stand on that are joined to each other, with no step up, jump or
 * drop onto any of them from outside. Found from the inside out, and it errs on the side of "there is a way".
 */
final class Perch {
    /** Blocks a creature may drop onto it from, at most. One that would drop further is not asked about perches. */
    static final int DROP = 40;
    /** A jump goes up one block and an eighth, from the top of a slab too. */
    private static final int JUMP = 2;

    /** Creatures that look all round for a way up to a spot before the rest go by what they found, and how many finds are kept. */
    private static final int ENOUGH = 4, FEET = 64;
    /** Blocks further from its foe than need be that a creature may be sent. */
    static final double SLACK = 0.5;

    final long made;
    private final LongOpenHashSet blocks;
    /** Where a changed block could open a way to it, or null if this is no perch: only the block asked about. */
    @Nullable private final BoundingBox watched;
    private final List<BlockPos> feet = new ArrayList<>();
    /** How near to a foe on it one can come. */
    private double gap = Double.MAX_VALUE;
    private boolean broken;

    private Perch(LongOpenHashSet blocks, @Nullable BoundingBox watched, long made) {
        this.blocks = blocks;
        this.watched = watched;
        this.made = made;
    }

    /** Cut off from all else, as far as anyone knows. */
    boolean stands() {
        return watched != null && !broken;
    }

    boolean holds(BlockPos p) {
        return blocks.contains(p.asLong());
    }

    LongOpenHashSet blocks() {
        return blocks;
    }

    /** Whether a change at {@code p} ends it: what was cut off may be no longer, or what was open may be shut. */
    boolean changed(BlockPos p) {
        if (watched == null ? !near(p) : !watched.isInside(p)) return false;
        shatter();
        return true;
    }

    private boolean near(BlockPos p) {
        return BlockPos.of(blocks.iterator().nextLong()).closerThan(p, 8);
    }

    /**
     * Of the places others found below it that are as near to {@code to} as one can come, the closest to {@code at}; null
     * until {@link #ENOUGH} are known round that spot, so that a crowd follows a foe who walks along up there.
     */
    @Nullable
    BlockPos foot(BlockPos at, BlockPos to) {
        BlockPos best = null;
        int near = 0;
        for (BlockPos p : feet) {
            if (Math.sqrt(p.distSqr(to)) > gap + SLACK) continue;
            near++;
            if (best == null || p.distSqr(at) < best.distSqr(at)) best = p;
        }
        return near >= ENOUGH && best.closerThan(at, 48) ? best : null;
    }

    void addFoot(BlockPos p, BlockPos to) {
        gap = Math.min(gap, Math.sqrt(p.distSqr(to)));
        if (feet.size() >= FEET) feet.remove(0);
        feet.add(p);
    }

    /** Does {@code mob} stand on it, be it with one corner? */
    boolean carries(Mob mob) {
        AABB box = mob.getBoundingBox();
        for (int y : new int[] {mob.getBlockY(), Mth.floor(mob.getY() + 0.5)})
            for (double x : new double[] {box.minX, mob.getX(), box.maxX}) for (double z : new double[] {box.minZ, mob.getZ(), box.maxZ})
                if (blocks.contains(BlockPos.asLong(Mth.floor(x), y, Mth.floor(z)))) return true;
        return false;
    }

    void shatter() {
        broken = true;
    }

    static Perch round(ServerLevel level, BlockPos at, int most, long made) {
        LongOpenHashSet found = new LongOpenHashSet();
        found.add(at.asLong());
        // first its own level, which ends soon on open land; only then the long look up for ledges over it
        BoundingBox box = spread(level, found, most, 2);
        if (box != null) box = spread(level, found, most, DROP);
        return box != null ? new Perch(found, box, made) : new Perch(new LongOpenHashSet(new long[] {at.asLong()}), null, made);
    }

    /** Adds all that leads onto {@code found}, looking {@code up} blocks up; the box looked through, or null if it is too much or not loaded. */
    @Nullable
    private static BoundingBox spread(ServerLevel level, LongOpenHashSet found, int most, int up) {
        LongArrayFIFOQueue next = new LongArrayFIFOQueue();
        for (long p : found) next.enqueue(p);
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        BoundingBox box = new BoundingBox(BlockPos.of(next.firstLong()));
        while (!next.isEmpty()) {
            long here = next.dequeueLong();
            int x = BlockPos.getX(here), y = BlockPos.getY(here), z = BlockPos.getZ(here);
            if (!level.hasChunksAt(x - 1, z - 1, x + 1, z + 1)) return null;
            int top = y;
            while (top < y + up && !fills(level, at.set(x, top + 1, z))) top++; // nothing drops through a roof
            box.encapsulate(new BoundingBox(x - 1, y - JUMP - 1, z - 1, x + 1, y + DROP + 1, z + 1));
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                boolean floor = !level.getBlockState(at.set(x + dx, y - JUMP - 1, z + dz)).isAir();
                for (int ny = y - JUMP; ny <= top; ny++) {
                    BlockState s = level.getBlockState(at.set(x + dx, ny, z + dz));
                    boolean solid = !s.isAir();
                    if ((solid || floor) && !fills(level, at) && found.add(at.asLong())) {
                        if (found.size() > most) return null;
                        next.enqueue(at.asLong());
                    }
                    floor = solid;
                }
            }
        }
        return box;
    }

    private static boolean fills(ServerLevel level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        return !s.isAir() && s.isCollisionShapeFullBlock(level, p);
    }
}
