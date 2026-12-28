package io.github.rowena151.endoverhaul.custodian;

import io.github.rowena151.endoverhaul.block.GuardedVaultBlock;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.stilled.Stilled;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.StainedGlassBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/**
 * The Custodian's round of the room it keeps: every {@code custodian.roundTicks} or so it goes to a wall of the city it
 * built and puts a piece back, to a window and looks out, or to its vault, where for a few breaths the First in it comes
 * back (2026-12-24; it did these wherever it stood). Where none of them is to be found it walks somewhere. A look from
 * anyone stops it: you hear it more than you see it.
 */
final class CustodianRound extends Goal {
    /** Ticks each clip takes, and the one of {@code idle_tend} at which it presses the piece home (custodian_anims.py). */
    static final int TEND = 150, WINDOW = 160, REMEMBER = 160, PRESS = 94;
    /** Spots it looks from, blocks it looks along the floor from each, and ticks it gives a stop. */
    private static final int LOOKS = 24, ALONG = 12, LONGEST = 500, WAIT = 60, TRIES = 3;
    private static final double PACE = 0.7, NEAR = 0.35;

    private final Custodian me;
    /** Where it goes to stand, the block it goes to see, and what it does there; no block: it only walks. */
    private Vec3 stand;
    @Nullable private BlockPos at;
    private String clip = "";
    private int walked, waited;
    /** The clip it is sent to do next, at once (tests); null: whatever comes. */
    @Nullable String wish;
    private boolean done;

    CustodianRound(Custodian me) {
        this.me = me;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    private boolean fit() {
        return me.getTarget() == null && !me.isVehicle() && me.phase() == Custodian.Phase.STILL;
    }

    @Override
    public boolean canUse() {
        if (!fit() || !me.onGround() || wish == null && me.getRandom().nextInt(reducedTickDelay(EndOverhaulConfig.custodianRoundTicks())) != 0) return false;
        Path way = null;
        for (int i = 0; i < TRIES && (way == null || !way.canReach()) && find(); i++) way = me.getNavigation().createPath(BlockPos.containing(stand), 0); // the far side of a wall is no stop
        if (way == null || !way.canReach()) {
            at = null;
            stand = DefaultRandomPos.getPos(me, 10, 7);
            if (stand == null) return false;
            way = me.getNavigation().createPath(BlockPos.containing(stand), 0);
        }
        return way != null && me.getNavigation().moveTo(way, PACE);
    }

    /** Picks its next stop. */
    private boolean find() {
        at = null;
        BlockPos home = me.home();
        if (home == null) return false;
        if (wish != null) return wish.equals("idle_remember") ? vault(home) : seek(home, wish.equals("idle_window"));
        int kind = me.getRandom().nextInt(3);
        if (kind == 0 && vault(home)) return true;
        return seek(home, kind == 1) || seek(home, kind != 1);
    }

    private boolean vault(BlockPos home) {
        if (!(me.level().getBlockState(home).getBlock() instanceof GuardedVaultBlock)) return false;
        for (Direction d : Direction.Plane.HORIZONTAL.shuffledCopy(me.getRandom())) {
            BlockPos p = home.relative(d, 2);
            if (stands(p) && open(home.relative(d))) return stop(p, home, "idle_remember");
        }
        return false;
    }

    /** Looks along its room for a window, or for a wall of the city's stone. */
    private boolean seek(BlockPos home, boolean window) {
        int r = EndOverhaulConfig.custodianHomeRadius();
        var room = me.room();
        if (room == null) return false;
        for (int i = 0; i < LOOKS; i++) {
            BlockPos p = new BlockPos(home.getX() + me.getRandom().nextInt(2 * r + 1) - r, me.getBlockY(), home.getZ() + me.getRandom().nextInt(2 * r + 1) - r);
            if (i % 2 == 1) p = p.atY(room.minY());
            if (!room.isInside(p)) continue;
            if (!open(p)) continue;
            Direction d = Direction.Plane.HORIZONTAL.getRandomDirection(me.getRandom());
            for (int j = 0; j < ALONG && open(p.relative(d)); j++) p = p.relative(d);
            BlockPos wall = p.relative(d).above(window ? 1 : 2); // where its hand comes to rest
            if (!here(wall) || !stands(p) || !me.isWithinRestriction(p)) continue;
            BlockState s = me.level().getBlockState(wall);
            if (window && s.isAir()) s = me.level().getBlockState(wall = wall.above());
            boolean glass = s.getBlock() instanceof IronBarsBlock || s.getBlock() instanceof StainedGlassBlock;
            if (window ? glass : !glass && s.is(Stilled.MENDS)) return stop(p, wall, window ? "idle_window" : "idle_tend");
        }
        return false;
    }

    private boolean stop(BlockPos stand, BlockPos at, String clip) {
        this.stand = Vec3.atBottomCenterOf(stand);
        this.at = at;
        this.clip = clip;
        return true;
    }

    /** Whether the chunk of {@code p} is there to be read: asking for one that isn't would hold up the tick. */
    private boolean here(BlockPos p) {
        return me.level().getChunkSource().getChunkNow(p.getX() >> 4, p.getZ() >> 4) != null;
    }

    private boolean open(BlockPos p) {
        return here(p) && me.level().isEmptyBlock(p) && me.level().isEmptyBlock(p.above());
    }

    private boolean stands(BlockPos p) {
        return open(p) && me.level().isEmptyBlock(p.above(2)) && (me.isStooped() || me.level().isEmptyBlock(p.above(3))) && me.level().getBlockState(p.below()).isFaceSturdy(me.level(), p.below(), Direction.UP);
    }

    @Override
    public boolean canContinueToUse() {
        return !done && fit() && walked < LONGEST;
    }

    @Override
    public void start() {
        walked = waited = 0;
        done = false;
    }

    @Override
    public void stop() {
        me.getNavigation().stop();
        at = null;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        walked++;
        if (!me.getNavigation().isDone()) return;
        if (at == null || me.position().distanceToSqr(stand) > 1.5 * 1.5 || waited++ > WAIT) {
            done = true;
            return;
        }
        if (waited < WAIT / 2 && me.position().subtract(stand).horizontalDistanceSqr() > NEAR * NEAR) { // its path ends a step short
            me.getMoveControl().setWantedPosition(stand.x, stand.y, stand.z, PACE);
            return;
        }
        Vec3 to = me.facingFor(clip, at);
        me.getLookControl().setLookAt(to.x, to.y, to.z);
        float yaw = (float) (Mth.atan2(to.z - me.getZ(), to.x - me.getX()) * Mth.RAD_TO_DEG) - 90F;
        me.setYRot(Mth.approachDegrees(me.getYRot(), yaw, 8F));
        me.yBodyRot = me.getYRot();
        done = Mth.degreesDifferenceAbs(me.getYRot(), yaw) < 5 && me.stopAt(clip, at); // from here on its manners hold it there
        if (done && clip.equals(wish)) wish = null;
    }
}
