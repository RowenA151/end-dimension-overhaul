package io.github.rowena151.endoverhaul.pond;

import io.github.rowena151.endoverhaul.config.TearCubeConfig;
import io.github.rowena151.endoverhaul.mixin.SlimeMoveControlAccessor;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A Tear Cube hops to the nearest cube it can join, or, hunting nobody, to liquid it can drink. In a fight it turns to
 * another cube only when that one is nearer than its prey, so the pieces of a burst cube gather again while you watch.
 */
public class TearCubeSeekGoal extends Goal {
    private final TearCube cube;
    @Nullable
    private TearCube mate;
    @Nullable
    private BlockPos liquid;
    private int nextLook, until;

    TearCubeSeekGoal(TearCube cube) {
        this.cube = cube;
        setFlags(EnumSet.of(Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (cube.tickCount < nextLook || cube.company().busy() || !(cube.getMoveControl() instanceof SlimeMoveControlAccessor)) return false;
        nextLook = cube.tickCount + TearCubeConfig.seekRest();
        mate = findMate();
        liquid = mate == null && cube.getTarget() == null ? findLiquid() : null;
        return mate != null || liquid != null;
    }

    @Override
    public void start() {
        until = cube.tickCount + TearCubeConfig.seekTicks();
    }

    @Override
    public boolean canContinueToUse() {
        if (cube.tickCount >= until) return false;
        if (mate != null) return cube.canJoin(mate) && cube.distanceToSqr(mate) <= Mth.square(TearCubeConfig.seekRange() * 1.5) && nearerThanPrey(mate);
        return liquid != null && cube.getTarget() == null && cube.wantsToDrink() && cube.drinkable(liquid);
    }

    @Override
    public void stop() {
        if (cube.tickCount >= until) nextLook = cube.tickCount + TearCubeConfig.seekTicks(); // it can't get there: let it wander off first
        mate = null;
        liquid = null;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        Vec3 to = mate != null ? mate.position() : Vec3.atCenterOf(liquid);
        float yaw = (float) (Mth.atan2(to.z - cube.getZ(), to.x - cube.getX()) * Mth.RAD_TO_DEG) - 90.0F;
        ((SlimeMoveControlAccessor) cube.getMoveControl()).endoverhaul$setDirection(yaw, true);
    }

    @Nullable
    private TearCube findMate() {
        int range = TearCubeConfig.seekRange();
        if (range <= 0 || !cube.readyToJoin()) return null;
        List<TearCube> near = cube.level().getEntitiesOfClass(TearCube.class, cube.getBoundingBox().inflate(range, 4, range),
                c -> cube.canJoin(c) && nearerThanPrey(c));
        near.sort(Comparator.comparingDouble(cube::distanceToSqr));
        for (TearCube c : near) if (cube.hasLineOfSight(c) && footing(cube.level(), cube.position(), c.position())) return c;
        return null;
    }

    private boolean nearerThanPrey(TearCube c) {
        LivingEntity prey = cube.getTarget();
        return prey == null || cube.distanceToSqr(c) < cube.distanceToSqr(prey);
    }

    @Nullable
    private BlockPos findLiquid() {
        int range = TearCubeConfig.drinkRange();
        if (range <= 0 || !cube.wantsToDrink()) return null;
        int tries = 8; // of liquid it finds but can't reach
        for (BlockPos p : BlockPos.withinManhattan(cube.blockPosition(), range, 2, range)) {
            if (!cube.drinkable(p) || !cube.level().getBlockState(p.above()).getCollisionShape(cube.level(), p.above()).isEmpty()) continue;
            if (footing(cube.level(), cube.position(), Vec3.atBottomCenterOf(p))) return p.immutable();
            if (--tries == 0) return null;
        }
        return null;
    }

    /** Whether there is ground, or liquid to land on, all along the straight way: cubes don't call each other off an island. */
    public static boolean footing(Level level, Vec3 from, Vec3 to) {
        int steps = Math.max(1, Mth.ceil(Math.max(Math.abs(to.x - from.x), Math.abs(to.z - from.z))));
        int top = Mth.floor(Math.max(from.y, to.y)) + 1, bottom = Mth.floor(Math.min(from.y, to.y)) - 3;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int i = 0; i <= steps; i++) {
            Vec3 at = from.lerp(to, i / (double) steps);
            boolean held = false;
            for (int y = top; y >= bottom && !held; y--) {
                m.set(Mth.floor(at.x), y, Mth.floor(at.z));
                var s = level.getBlockState(m);
                held = !s.getFluidState().isEmpty() || !s.getCollisionShape(level, m).isEmpty();
            }
            if (!held) return false;
        }
        return true;
    }
}
