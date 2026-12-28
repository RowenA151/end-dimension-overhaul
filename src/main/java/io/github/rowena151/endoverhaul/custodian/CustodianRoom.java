package io.github.rowena151.endoverhaul.custodian;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * The room a Custodian keeps, measured once from its vault: everything one can walk to from there at the vault's own
 * height without going through a wall or a door, and up to the ceiling. So it knows its hall whatever size that is, and
 * whoever passes on the other side of a wall, on the floor below or outside the tower is none of its business. Where
 * there are no walls it is a square of {@code custodian.homeRadius} round the vault.
 */
public final class CustodianRoom {
    private CustodianRoom() {}

    /** How far below the vault's own height its floor may lie: it may stand on a step or a table of stone. */
    private static final int STEP = 3;

    /** The room round {@code vault}, or null while part of where it may reach is not loaded. */
    @Nullable
    public static BoundingBox measure(LevelReader level, BlockPos vault, int radius, int above) {
        if (!level.hasChunksAt(vault.getX() - radius, vault.getZ() - radius, vault.getX() + radius, vault.getZ() + radius)) return null;
        BoundingBox room = new BoundingBox(vault);
        Set<Long> seen = new HashSet<>();
        ArrayDeque<BlockPos> next = new ArrayDeque<>();
        seen.add(vault.asLong());
        next.add(vault);
        while (!next.isEmpty()) {
            BlockPos p = next.poll();
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos q = p.relative(d);
                if (Math.abs(q.getX() - vault.getX()) > radius || Math.abs(q.getZ() - vault.getZ()) > radius || !seen.add(q.asLong()) || !open(level, q)) continue;
                int floor = floor(level, q);
                if (floor > STEP) continue; // out over a drop: a balcony's edge, a stairwell
                int up = 0;
                while (up < above && open(level, q.above(up + 1))) up++;
                room.encapsulate(new BoundingBox(q.getX(), q.getY() - floor, q.getZ(), q.getX(), q.getY() + up, q.getZ()));
                next.add(q);
            }
        }
        return room;
    }

    /** Blocks of air under {@code p} down to its floor, counted no farther than one past {@link #STEP}. */
    private static int floor(BlockGetter level, BlockPos p) {
        int n = 0;
        while (n <= STEP && open(level, p.below(n + 1))) n++;
        return n;
    }

    private static boolean open(BlockGetter level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        return !(s.getBlock() instanceof DoorBlock) && s.getCollisionShape(level, p).isEmpty();
    }
}
